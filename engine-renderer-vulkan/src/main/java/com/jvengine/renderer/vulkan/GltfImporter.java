package com.jvengine.renderer.vulkan;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.jvengine.core.Logger;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public final class GltfImporter {

    private static final Logger LOG = Logger.create(GltfImporter.class);

    public record ImportResult(List<MeshEntry> meshes, List<MaterialEntry> materials) {}
    public record MeshEntry(String name, Mesh mesh) {}
    public record MaterialEntry(String name, Material material) {}

    public static ImportResult load(Path file, VulkanRenderer renderer) {
        String filename = file.getFileName().toString().toLowerCase();
        if (filename.endsWith(".glb")) {
            return loadGlb(file, renderer);
        } else {
            return loadGltf(file, renderer);
        }
    }

    private static ImportResult loadGltf(Path file, VulkanRenderer renderer) {
        try {
            String json = Files.readString(file);
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            Path baseDir = file.getParent();

            List<byte[]> buffers = loadBuffers(root, baseDir);
            return parseGltf(root, buffers, baseDir, renderer);
        } catch (Exception e) {
            LOG.error("Failed to load glTF: {}", e.getMessage());
            throw new RuntimeException("Failed to load glTF: " + file, e);
        }
    }

    private static ImportResult loadGlb(Path file, VulkanRenderer renderer) {
        try {
            byte[] data = Files.readAllBytes(file);
            ByteBuffer buf = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);

            int magic = buf.getInt();
            if (magic != 0x46546C67) throw new RuntimeException("Invalid GLB magic");
            int version = buf.getInt();
            int totalLength = buf.getInt();

            int jsonLength = buf.getInt();
            int jsonType = buf.getInt();
            byte[] jsonBytes = new byte[jsonLength];
            buf.get(jsonBytes);
            JsonObject root = JsonParser.parseString(new String(jsonBytes)).getAsJsonObject();

            List<byte[]> buffers = new ArrayList<>();
            if (buf.remaining() >= 8) {
                int binLength = buf.getInt();
                int binType = buf.getInt();
                byte[] binData = new byte[binLength];
                buf.get(binData);
                buffers.add(binData);
            }

            return parseGltf(root, buffers, file.getParent(), renderer);
        } catch (IOException e) {
            throw new RuntimeException("Failed to load GLB: " + file, e);
        }
    }

    private static List<byte[]> loadBuffers(JsonObject root, Path baseDir) throws IOException {
        List<byte[]> buffers = new ArrayList<>();
        if (!root.has("buffers")) return buffers;

        for (JsonElement elem : root.getAsJsonArray("buffers")) {
            JsonObject bufObj = elem.getAsJsonObject();
            if (bufObj.has("uri")) {
                String uri = bufObj.get("uri").getAsString();
                if (uri.startsWith("data:")) {
                    int commaIdx = uri.indexOf(',');
                    String b64 = uri.substring(commaIdx + 1);
                    buffers.add(Base64.getDecoder().decode(b64));
                } else {
                    buffers.add(Files.readAllBytes(baseDir.resolve(uri)));
                }
            }
        }
        return buffers;
    }

    private static ImportResult parseGltf(JsonObject root, List<byte[]> buffers,
                                          Path baseDir, VulkanRenderer renderer) {
        List<MeshEntry> meshEntries = new ArrayList<>();
        List<MaterialEntry> materialEntries = new ArrayList<>();

        JsonArray accessors = root.has("accessors") ? root.getAsJsonArray("accessors") : new JsonArray();
        JsonArray bufferViews = root.has("bufferViews") ? root.getAsJsonArray("bufferViews") : new JsonArray();
        JsonArray images = root.has("images") ? root.getAsJsonArray("images") : new JsonArray();
        JsonArray textures = root.has("textures") ? root.getAsJsonArray("textures") : new JsonArray();
        JsonArray materials = root.has("materials") ? root.getAsJsonArray("materials") : new JsonArray();

        Map<Integer, Texture> loadedTextures = new HashMap<>();

        for (int i = 0; i < materials.size(); i++) {
            JsonObject mat = materials.get(i).getAsJsonObject();
            String matName = mat.has("name") ? mat.get("name").getAsString() : "material_" + i;

            Texture tex = null;
            if (mat.has("pbrMetallicRoughness")) {
                JsonObject pbr = mat.getAsJsonObject("pbrMetallicRoughness");
                if (pbr.has("baseColorTexture")) {
                    int texIndex = pbr.getAsJsonObject("baseColorTexture").get("index").getAsInt();
                    tex = getOrLoadTexture(texIndex, textures, images, bufferViews,
                            buffers, baseDir, renderer, loadedTextures);
                }
            }

            if (tex == null) {
                tex = renderer.createWhiteTexture();
            }

            Material material = renderer.createMaterial(tex);
            renderer.registerMaterial(matName, material);
            materialEntries.add(new MaterialEntry(matName, material));
        }

        if (!root.has("meshes")) return new ImportResult(meshEntries, materialEntries);

        for (int mi = 0; mi < root.getAsJsonArray("meshes").size(); mi++) {
            JsonObject meshObj = root.getAsJsonArray("meshes").get(mi).getAsJsonObject();
            String meshName = meshObj.has("name") ? meshObj.get("name").getAsString() : "mesh_" + mi;

            JsonArray primitives = meshObj.getAsJsonArray("primitives");
            for (int pi = 0; pi < primitives.size(); pi++) {
                JsonObject prim = primitives.get(pi).getAsJsonObject();
                JsonObject attributes = prim.getAsJsonObject("attributes");

                String primName = primitives.size() > 1 ? meshName + "_" + pi : meshName;

                float[] positions = readAccessorFloat(
                        attributes.get("POSITION").getAsInt(), accessors, bufferViews, buffers);

                float[] normals = attributes.has("NORMAL")
                        ? readAccessorFloat(attributes.get("NORMAL").getAsInt(), accessors, bufferViews, buffers)
                        : null;

                float[] texcoords = attributes.has("TEXCOORD_0")
                        ? readAccessorFloat(attributes.get("TEXCOORD_0").getAsInt(), accessors, bufferViews, buffers)
                        : null;

                int[] indices = prim.has("indices")
                        ? readAccessorInt(prim.get("indices").getAsInt(), accessors, bufferViews, buffers)
                        : generateSequentialIndices(positions.length / 3);

                int vertexCount = positions.length / 3;
                float[] vertices = new float[vertexCount * 11];
                for (int v = 0; v < vertexCount; v++) {
                    int o = v * 11;
                    vertices[o]     = positions[v * 3];
                    vertices[o + 1] = positions[v * 3 + 1];
                    vertices[o + 2] = positions[v * 3 + 2];

                    if (normals != null && normals.length > v * 3 + 2) {
                        vertices[o + 3] = normals[v * 3];
                        vertices[o + 4] = normals[v * 3 + 1];
                        vertices[o + 5] = normals[v * 3 + 2];
                    } else {
                        vertices[o + 3] = 0f;
                        vertices[o + 4] = 1f;
                        vertices[o + 5] = 0f;
                    }

                    vertices[o + 6] = 0.8f;
                    vertices[o + 7] = 0.8f;
                    vertices[o + 8] = 0.8f;

                    if (texcoords != null && texcoords.length > v * 2 + 1) {
                        vertices[o + 9]  = texcoords[v * 2];
                        vertices[o + 10] = texcoords[v * 2 + 1];
                    } else {
                        vertices[o + 9]  = 0f;
                        vertices[o + 10] = 0f;
                    }
                }

                Mesh mesh = Mesh.create(renderer.device().logical(), renderer.device().physical(),
                        renderer.commandBuffers(), renderer.device().graphicsQueue(),
                        vertices, indices);
                renderer.registerMesh(primName, mesh);

                String matName = "builtin:white";
                if (prim.has("material")) {
                    int matIdx = prim.get("material").getAsInt();
                    if (matIdx < materialEntries.size()) {
                        matName = materialEntries.get(matIdx).name();
                    }
                }

                meshEntries.add(new MeshEntry(primName, mesh));
                LOG.info("Imported mesh '{}' ({} vertices, {} triangles, material={})",
                        primName, vertexCount, indices.length / 3, matName);
            }
        }

        return new ImportResult(meshEntries, materialEntries);
    }

    private static Texture getOrLoadTexture(int texIndex, JsonArray textures, JsonArray images,
                                            JsonArray bufferViews, List<byte[]> buffers,
                                            Path baseDir, VulkanRenderer renderer,
                                            Map<Integer, Texture> cache) {
        if (cache.containsKey(texIndex)) return cache.get(texIndex);
        if (texIndex >= textures.size()) return null;

        JsonObject texObj = textures.get(texIndex).getAsJsonObject();
        if (!texObj.has("source")) return null;

        int imageIndex = texObj.get("source").getAsInt();
        if (imageIndex >= images.size()) return null;

        JsonObject imgObj = images.get(imageIndex).getAsJsonObject();
        Texture tex = null;

        if (imgObj.has("uri")) {
            String uri = imgObj.get("uri").getAsString();
            if (uri.startsWith("data:")) {
                int commaIdx = uri.indexOf(',');
                byte[] data = Base64.getDecoder().decode(uri.substring(commaIdx + 1));
                tex = loadTextureFromMemory(data, renderer);
            } else {
                Path imagePath = baseDir.resolve(uri);
                if (Files.exists(imagePath)) {
                    tex = Texture.createFromFile(
                            renderer.device().logical(), renderer.device().physical(),
                            renderer.commandBuffers(), renderer.device().graphicsQueue(),
                            imagePath.toString());
                }
            }
        } else if (imgObj.has("bufferView")) {
            int bvIndex = imgObj.get("bufferView").getAsInt();
            byte[] data = readBufferViewBytes(bvIndex, bufferViews, buffers);
            tex = loadTextureFromMemory(data, renderer);
        }

        if (tex != null) cache.put(texIndex, tex);
        return tex;
    }

    private static Texture loadTextureFromMemory(byte[] data, VulkanRenderer renderer) {
        ByteBuffer buf = MemoryUtil.memAlloc(data.length);
        buf.put(data).flip();
        try (var stack = org.lwjgl.system.MemoryStack.stackPush()) {
            var pWidth = stack.mallocInt(1);
            var pHeight = stack.mallocInt(1);
            var pChannels = stack.mallocInt(1);

            ByteBuffer pixels = org.lwjgl.stb.STBImage.stbi_load_from_memory(
                    buf, pWidth, pHeight, pChannels, org.lwjgl.stb.STBImage.STBI_rgb_alpha);
            MemoryUtil.memFree(buf);

            if (pixels == null) return null;

            Texture tex = Texture.createFromPixels(
                    renderer.device().logical(), renderer.device().physical(),
                    renderer.commandBuffers(), renderer.device().graphicsQueue(),
                    pixels, pWidth.get(0), pHeight.get(0));
            org.lwjgl.stb.STBImage.stbi_image_free(pixels);
            return tex;
        }
    }

    private static float[] readAccessorFloat(int accessorIndex, JsonArray accessors,
                                              JsonArray bufferViews, List<byte[]> buffers) {
        JsonObject acc = accessors.get(accessorIndex).getAsJsonObject();
        int bvIndex = acc.get("bufferView").getAsInt();
        int count = acc.get("count").getAsInt();
        int componentType = acc.get("componentType").getAsInt();
        String type = acc.get("type").getAsString();
        int offset = acc.has("byteOffset") ? acc.get("byteOffset").getAsInt() : 0;

        int components = switch (type) {
            case "SCALAR" -> 1;
            case "VEC2" -> 2;
            case "VEC3" -> 3;
            case "VEC4" -> 4;
            default -> {
                LOG.warn("Skipping unsupported accessor type: {}", type);
                yield -1;
            }
        };
        if (components < 0) return new float[0];

        byte[] bvData = readBufferViewBytes(bvIndex, bufferViews, buffers);
        ByteBuffer bb = ByteBuffer.wrap(bvData).order(ByteOrder.LITTLE_ENDIAN);
        bb.position(offset);

        float[] result = new float[count * components];
        for (int i = 0; i < count * components; i++) {
            result[i] = switch (componentType) {
                case 5126 -> bb.getFloat();
                case 5123 -> (float) (bb.getShort() & 0xFFFF);
                case 5121 -> (float) (bb.get() & 0xFF);
                default -> {
                    LOG.warn("Skipping unsupported float component type: {}", componentType);
                    yield 0f;
                }
            };
        }
        return result;
    }

    private static int[] readAccessorInt(int accessorIndex, JsonArray accessors,
                                          JsonArray bufferViews, List<byte[]> buffers) {
        JsonObject acc = accessors.get(accessorIndex).getAsJsonObject();
        int bvIndex = acc.get("bufferView").getAsInt();
        int count = acc.get("count").getAsInt();
        int componentType = acc.get("componentType").getAsInt();
        int offset = acc.has("byteOffset") ? acc.get("byteOffset").getAsInt() : 0;

        byte[] bvData = readBufferViewBytes(bvIndex, bufferViews, buffers);
        ByteBuffer bb = ByteBuffer.wrap(bvData).order(ByteOrder.LITTLE_ENDIAN);
        bb.position(offset);

        int[] result = new int[count];
        for (int i = 0; i < count; i++) {
            result[i] = switch (componentType) {
                case 5125 -> bb.getInt();
                case 5123 -> bb.getShort() & 0xFFFF;
                case 5121 -> bb.get() & 0xFF;
                default -> {
                    LOG.warn("Skipping unsupported index component type: {}", componentType);
                    yield 0;
                }
            };
        }
        return result;
    }

    private static byte[] readBufferViewBytes(int bvIndex, JsonArray bufferViews, List<byte[]> buffers) {
        JsonObject bv = bufferViews.get(bvIndex).getAsJsonObject();
        int bufferIndex = bv.get("buffer").getAsInt();
        int byteOffset = bv.has("byteOffset") ? bv.get("byteOffset").getAsInt() : 0;
        int byteLength = bv.get("byteLength").getAsInt();

        byte[] buffer = buffers.get(bufferIndex);
        byte[] result = new byte[byteLength];
        System.arraycopy(buffer, byteOffset, result, 0, byteLength);
        return result;
    }

    private static int[] generateSequentialIndices(int vertexCount) {
        int[] indices = new int[vertexCount];
        for (int i = 0; i < vertexCount; i++) indices[i] = i;
        return indices;
    }
}

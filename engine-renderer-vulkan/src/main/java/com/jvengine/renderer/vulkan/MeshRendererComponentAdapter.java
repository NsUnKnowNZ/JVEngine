package com.jvengine.renderer.vulkan;

import com.google.gson.JsonObject;
import com.jvengine.core.serialization.ComponentAdapter;

public final class MeshRendererComponentAdapter implements ComponentAdapter<MeshRendererComponent> {

    private final VulkanRenderer renderer;

    public MeshRendererComponentAdapter(VulkanRenderer renderer) {
        this.renderer = renderer;
    }

    @Override
    public String componentType() { return "MeshRenderer"; }

    @Override
    public Class<MeshRendererComponent> componentClass() { return MeshRendererComponent.class; }

    @Override
    public JsonObject toJson(MeshRendererComponent component) {
        JsonObject obj = new JsonObject();

        String meshName = renderer.getMeshName(component.mesh());
        obj.addProperty("mesh", meshName != null ? meshName : "builtin:cube");

        String matName = renderer.getMaterialName(component.material());
        obj.addProperty("material", matName != null ? matName : "builtin:white");

        if (component.modelFile() != null && !component.modelFile().isEmpty()) {
            obj.addProperty("modelFile", component.modelFile());
        }

        return obj;
    }

    public void setProjectDir(java.nio.file.Path projectDir) {
        this.projectDir = projectDir;
    }

    private java.nio.file.Path projectDir;

    @Override
    public MeshRendererComponent fromJson(JsonObject json) {
        String meshName = json.has("mesh") ? json.get("mesh").getAsString() : "builtin:cube";
        String matName = json.has("material") ? json.get("material").getAsString() : "builtin:white";

        Mesh mesh = renderer.getMesh(meshName);
        Material material = renderer.getMaterial(matName);

        if (mesh == null && projectDir != null) {
            java.nio.file.Path modelFile = null;
            if (json.has("modelFile")) {
                modelFile = projectDir.resolve(json.get("modelFile").getAsString());
            } else {
                java.nio.file.Path modelsDir = projectDir.resolve("assets/models");
                for (String ext : new String[]{".glb", ".gltf"}) {
                    java.nio.file.Path candidate = modelsDir.resolve(meshName + ext);
                    if (java.nio.file.Files.exists(candidate)) {
                        modelFile = candidate;
                        break;
                    }
                }
            }
            if (modelFile != null && java.nio.file.Files.exists(modelFile)) {
                GltfImporter.ImportResult result = GltfImporter.load(modelFile, renderer);
                if (!result.meshes().isEmpty()) {
                    mesh = result.meshes().getFirst().mesh();
                    if (matName.equals("builtin:white") && !result.materials().isEmpty()) {
                        material = result.materials().getFirst().material();
                        matName = result.materials().getFirst().name();
                    }
                }
            }
        }

        if (mesh == null) {
            mesh = renderer.getMesh("builtin:cube");
        }
        if (material == null && !matName.startsWith("builtin:") && projectDir != null) {
            java.nio.file.Path texPath = projectDir.resolve(matName);
            if (java.nio.file.Files.exists(texPath)) {
                Texture tex = Texture.createFromFile(
                        renderer.device().logical(), renderer.device().physical(),
                        renderer.commandBuffers(), renderer.device().graphicsQueue(),
                        texPath.toString());
                material = renderer.createMaterial(tex);
                renderer.registerMaterial(matName, material);
            }
        }
        if (material == null) {
            material = renderer.getMaterial("builtin:white");
        }

        MeshRendererComponent component = new MeshRendererComponent(mesh, material);
        if (json.has("modelFile")) {
            component.setModelFile(json.get("modelFile").getAsString());
        }
        return component;
    }
}

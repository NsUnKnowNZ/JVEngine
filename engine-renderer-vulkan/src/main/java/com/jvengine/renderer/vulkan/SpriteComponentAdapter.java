package com.jvengine.renderer.vulkan;

import com.google.gson.JsonObject;
import com.jvengine.core.serialization.ComponentAdapter;

public final class SpriteComponentAdapter implements ComponentAdapter<SpriteComponent> {

    private final VulkanRenderer renderer;

    public SpriteComponentAdapter(VulkanRenderer renderer) {
        this.renderer = renderer;
    }

    @Override
    public String componentType() { return "Sprite"; }

    @Override
    public Class<SpriteComponent> componentClass() { return SpriteComponent.class; }

    @Override
    public JsonObject toJson(SpriteComponent c) {
        JsonObject obj = new JsonObject();
        String matName = renderer.getMaterialName(c.material());
        obj.addProperty("material", matName != null ? matName : "builtin:white");
        obj.addProperty("r", c.r());
        obj.addProperty("g", c.g());
        obj.addProperty("b", c.b());
        obj.addProperty("a", c.a());
        obj.addProperty("uvX", c.uvX());
        obj.addProperty("uvY", c.uvY());
        obj.addProperty("uvW", c.uvW());
        obj.addProperty("uvH", c.uvH());
        obj.addProperty("flipX", c.flipX());
        obj.addProperty("flipY", c.flipY());
        obj.addProperty("layer", c.layer());
        return obj;
    }

    public void setProjectDir(java.nio.file.Path projectDir) {
        this.projectDir = projectDir;
    }

    private java.nio.file.Path projectDir;

    @Override
    public SpriteComponent fromJson(JsonObject json) {
        String matName = json.has("material") ? json.get("material").getAsString() : "builtin:white";
        Material material = renderer.getMaterial(matName);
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

        SpriteComponent sc = new SpriteComponent(material);
        if (json.has("r")) {
            sc.setColor(
                    json.get("r").getAsFloat(),
                    json.get("g").getAsFloat(),
                    json.get("b").getAsFloat(),
                    json.get("a").getAsFloat()
            );
        }
        if (json.has("uvX")) {
            sc.setUVRegion(
                    json.get("uvX").getAsFloat(),
                    json.get("uvY").getAsFloat(),
                    json.get("uvW").getAsFloat(),
                    json.get("uvH").getAsFloat()
            );
        }
        if (json.has("flipX")) sc.setFlipX(json.get("flipX").getAsBoolean());
        if (json.has("flipY")) sc.setFlipY(json.get("flipY").getAsBoolean());
        if (json.has("layer")) sc.setLayer(json.get("layer").getAsInt());
        return sc;
    }
}

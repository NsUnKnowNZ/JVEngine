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

        return obj;
    }

    @Override
    public MeshRendererComponent fromJson(JsonObject json) {
        String meshName = json.has("mesh") ? json.get("mesh").getAsString() : "builtin:cube";
        String matName = json.has("material") ? json.get("material").getAsString() : "builtin:white";

        Mesh mesh = renderer.getMesh(meshName);
        Material material = renderer.getMaterial(matName);

        if (mesh == null) {
            throw new RuntimeException("Unknown mesh: " + meshName);
        }
        if (material == null) {
            throw new RuntimeException("Unknown material: " + matName);
        }

        return new MeshRendererComponent(mesh, material);
    }
}

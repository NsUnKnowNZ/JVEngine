package com.jvengine.renderer.vulkan;

import com.jvengine.core.ecs.Component;

public final class MeshRendererComponent implements Component {

    private Mesh mesh;
    private Material material;
    private String modelFile;

    public MeshRendererComponent(Mesh mesh, Material material) {
        this.mesh = mesh;
        this.material = material;
    }

    public Mesh mesh() { return mesh; }
    public Material material() { return material; }
    public String modelFile() { return modelFile; }

    public void setMesh(Mesh mesh) { this.mesh = mesh; }
    public void setMaterial(Material material) { this.material = material; }
    public void setModelFile(String modelFile) { this.modelFile = modelFile; }
}

package com.jvengine.renderer.vulkan;

public final class Material {

    private final Texture texture;

    public Material(Texture texture) {
        this.texture = texture;
    }

    public Texture texture() {
        return texture;
    }
}

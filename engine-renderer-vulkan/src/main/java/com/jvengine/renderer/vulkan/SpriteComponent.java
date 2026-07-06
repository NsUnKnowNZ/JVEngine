package com.jvengine.renderer.vulkan;

import com.jvengine.core.ecs.Component;

public final class SpriteComponent implements Component {

    private Material material;
    private float r = 1f, g = 1f, b = 1f, a = 1f;
    private float uvX, uvY, uvW = 1f, uvH = 1f;
    private boolean flipX, flipY;
    private int layer;

    public SpriteComponent(Material material) {
        this.material = material;
    }

    public Material material() { return material; }
    public void setMaterial(Material material) { this.material = material; }

    public float r() { return r; }
    public float g() { return g; }
    public float b() { return b; }
    public float a() { return a; }

    public SpriteComponent setColor(float r, float g, float b, float a) {
        this.r = r; this.g = g; this.b = b; this.a = a;
        return this;
    }

    public float uvX() { return uvX; }
    public float uvY() { return uvY; }
    public float uvW() { return uvW; }
    public float uvH() { return uvH; }

    public SpriteComponent setUVRegion(float x, float y, float w, float h) {
        this.uvX = x; this.uvY = y; this.uvW = w; this.uvH = h;
        return this;
    }

    public boolean flipX() { return flipX; }
    public boolean flipY() { return flipY; }
    public SpriteComponent setFlipX(boolean flip) { this.flipX = flip; return this; }
    public SpriteComponent setFlipY(boolean flip) { this.flipY = flip; return this; }

    public int layer() { return layer; }
    public SpriteComponent setLayer(int layer) { this.layer = layer; return this; }
}

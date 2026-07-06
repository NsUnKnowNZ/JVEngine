package com.jvengine.core.ui;

import com.jvengine.core.ecs.Component;

public final class UIImageComponent implements Component {

    private float x, y, width, height;
    private float r = 0.2f, g = 0.2f, b = 0.2f, a = 0.8f;
    private int layer;

    public UIImageComponent() {}

    public UIImageComponent(float x, float y, float width, float height) {
        this.x = x; this.y = y; this.width = width; this.height = height;
    }

    public float x() { return x; }
    public float y() { return y; }
    public float width() { return width; }
    public float height() { return height; }

    public UIImageComponent setRect(float x, float y, float w, float h) {
        this.x = x; this.y = y; this.width = w; this.height = h; return this;
    }

    public float r() { return r; }
    public float g() { return g; }
    public float b() { return b; }
    public float a() { return a; }

    public UIImageComponent setColor(float r, float g, float b, float a) {
        this.r = r; this.g = g; this.b = b; this.a = a; return this;
    }

    public int layer() { return layer; }
    public UIImageComponent setLayer(int layer) { this.layer = layer; return this; }
}

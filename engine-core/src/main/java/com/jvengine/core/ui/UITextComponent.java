package com.jvengine.core.ui;

import com.jvengine.core.ecs.Component;

public final class UITextComponent implements Component {

    private String text = "";
    private float x, y;
    private float fontSize = 24f;
    private float r = 1f, g = 1f, b = 1f, a = 1f;
    private int layer = 1;

    public UITextComponent() {}

    public UITextComponent(String text, float x, float y) {
        this.text = text; this.x = x; this.y = y;
    }

    public String text() { return text; }
    public UITextComponent setText(String text) { this.text = text; return this; }

    public float x() { return x; }
    public float y() { return y; }
    public UITextComponent setPosition(float x, float y) { this.x = x; this.y = y; return this; }

    public float fontSize() { return fontSize; }
    public UITextComponent setFontSize(float size) { this.fontSize = size; return this; }

    public float r() { return r; }
    public float g() { return g; }
    public float b() { return b; }
    public float a() { return a; }
    public UITextComponent setColor(float r, float g, float b, float a) {
        this.r = r; this.g = g; this.b = b; this.a = a; return this;
    }

    public int layer() { return layer; }
    public UITextComponent setLayer(int layer) { this.layer = layer; return this; }
}

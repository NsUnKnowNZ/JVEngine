package com.jvengine.core.ui;

import com.jvengine.core.ecs.Component;

public final class UIButtonComponent implements Component {

    private float x, y, width, height;
    private float normalR = 0.3f, normalG = 0.3f, normalB = 0.3f, normalA = 0.9f;
    private float hoverR = 0.4f, hoverG = 0.4f, hoverB = 0.5f, hoverA = 0.95f;
    private float pressR = 0.2f, pressG = 0.2f, pressB = 0.35f, pressA = 1f;
    private String label = "";
    private float textR = 1f, textG = 1f, textB = 1f;
    private float fontSize = 20f;
    private int layer = 2;

    private boolean hovered;
    private boolean pressed;
    private boolean clicked;

    public UIButtonComponent() {}

    public UIButtonComponent(String label, float x, float y, float width, float height) {
        this.label = label; this.x = x; this.y = y; this.width = width; this.height = height;
    }

    public float x() { return x; }
    public float y() { return y; }
    public float width() { return width; }
    public float height() { return height; }
    public UIButtonComponent setRect(float x, float y, float w, float h) {
        this.x = x; this.y = y; this.width = w; this.height = h; return this;
    }

    public float normalR() { return normalR; }
    public float normalG() { return normalG; }
    public float normalB() { return normalB; }
    public float normalA() { return normalA; }
    public UIButtonComponent setNormalColor(float r, float g, float b, float a) {
        normalR = r; normalG = g; normalB = b; normalA = a; return this;
    }

    public float hoverR() { return hoverR; }
    public float hoverG() { return hoverG; }
    public float hoverB() { return hoverB; }
    public float hoverA() { return hoverA; }
    public UIButtonComponent setHoverColor(float r, float g, float b, float a) {
        hoverR = r; hoverG = g; hoverB = b; hoverA = a; return this;
    }

    public float pressR() { return pressR; }
    public float pressG() { return pressG; }
    public float pressB() { return pressB; }
    public float pressA() { return pressA; }
    public UIButtonComponent setPressColor(float r, float g, float b, float a) {
        pressR = r; pressG = g; pressB = b; pressA = a; return this;
    }

    public String label() { return label; }
    public UIButtonComponent setLabel(String label) { this.label = label; return this; }

    public float textR() { return textR; }
    public float textG() { return textG; }
    public float textB() { return textB; }
    public UIButtonComponent setTextColor(float r, float g, float b) {
        textR = r; textG = g; textB = b; return this;
    }

    public float fontSize() { return fontSize; }
    public UIButtonComponent setFontSize(float size) { this.fontSize = size; return this; }

    public int layer() { return layer; }
    public UIButtonComponent setLayer(int layer) { this.layer = layer; return this; }

    public boolean isHovered() { return hovered; }
    public boolean isPressed() { return pressed; }
    public boolean isClicked() { return clicked; }

    public void updateState(boolean hovered, boolean pressed, boolean clicked) {
        this.hovered = hovered;
        this.pressed = pressed;
        this.clicked = clicked;
    }

    public float currentR() { return pressed ? pressR : hovered ? hoverR : normalR; }
    public float currentG() { return pressed ? pressG : hovered ? hoverG : normalG; }
    public float currentB() { return pressed ? pressB : hovered ? hoverB : normalB; }
    public float currentA() { return pressed ? pressA : hovered ? hoverA : normalA; }
}

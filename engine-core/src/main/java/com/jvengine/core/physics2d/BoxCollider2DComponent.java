package com.jvengine.core.physics2d;

import com.jvengine.core.ecs.Component;

public final class BoxCollider2DComponent implements Component {

    private float halfWidth = 0.5f;
    private float halfHeight = 0.5f;
    private float offsetX, offsetY;
    private boolean trigger;

    public float halfWidth() { return halfWidth; }
    public float halfHeight() { return halfHeight; }
    public float offsetX() { return offsetX; }
    public float offsetY() { return offsetY; }
    public boolean isTrigger() { return trigger; }

    public BoxCollider2DComponent setSize(float halfW, float halfH) {
        this.halfWidth = halfW;
        this.halfHeight = halfH;
        return this;
    }

    public BoxCollider2DComponent setOffset(float x, float y) {
        this.offsetX = x;
        this.offsetY = y;
        return this;
    }

    public BoxCollider2DComponent setTrigger(boolean trigger) {
        this.trigger = trigger;
        return this;
    }
}

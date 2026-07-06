package com.jvengine.core.ecs;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class TransformComponent implements Component {

    private final Vector3f position = new Vector3f();
    private final Quaternionf rotation = new Quaternionf();
    private final Vector3f scale = new Vector3f(1, 1, 1);
    private final Matrix4f localMatrix = new Matrix4f();
    private final Matrix4f worldMatrix = new Matrix4f();
    private boolean dirty = true;

    public Vector3f position() { return position; }
    public Quaternionf rotation() { return rotation; }
    public Vector3f scale() { return scale; }

    public TransformComponent setPosition(float x, float y, float z) {
        position.set(x, y, z);
        dirty = true;
        return this;
    }

    public TransformComponent setScale(float x, float y, float z) {
        scale.set(x, y, z);
        dirty = true;
        return this;
    }

    public TransformComponent setScale(float uniform) {
        scale.set(uniform, uniform, uniform);
        dirty = true;
        return this;
    }

    public void computeLocalMatrix() {
        localMatrix.identity()
                .translate(position)
                .rotate(rotation)
                .scale(scale);
        dirty = false;
    }

    public Matrix4f localMatrix() { return localMatrix; }
    public Matrix4f worldMatrix() { return worldMatrix; }
    public boolean isDirty() { return dirty; }
    public void markDirty() { dirty = true; }
}

package com.jvengine.core;

import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class Camera {

    public enum Mode { PERSPECTIVE, ORTHOGRAPHIC }

    private final Vector3f position = new Vector3f(0, 1, 4);
    private final Vector3f front = new Vector3f(0, 0, -1);
    private final Vector3f right = new Vector3f(1, 0, 0);
    private final Vector3f up = new Vector3f(0, 1, 0);
    private static final Vector3f WORLD_UP = new Vector3f(0, 1, 0);

    private Mode mode = Mode.PERSPECTIVE;
    private float yaw = -90f;
    private float pitch = 0f;
    private float fov = 45f;
    private float near = 0.1f;
    private float far = 100f;
    private float orthoSize = 5f;

    private final Matrix4f viewMatrix = new Matrix4f();
    private final Matrix4f projectionMatrix = new Matrix4f();
    private final Vector3f tmpVec = new Vector3f();

    public void update(float aspectRatio) {
        float yawRad = (float) Math.toRadians(yaw);
        float pitchRad = (float) Math.toRadians(pitch);
        front.x = (float) (Math.cos(yawRad) * Math.cos(pitchRad));
        front.y = (float) Math.sin(pitchRad);
        front.z = (float) (Math.sin(yawRad) * Math.cos(pitchRad));
        front.normalize();

        front.cross(WORLD_UP, right).normalize();
        right.cross(front, up).normalize();

        viewMatrix.setLookAt(position, tmpVec.set(position).add(front), up);

        if (mode == Mode.PERSPECTIVE) {
            float fovRad = (float) Math.toRadians(fov);
            projectionMatrix.setPerspective(fovRad, aspectRatio, near, far, true);
        } else {
            float halfH = orthoSize;
            float halfW = halfH * aspectRatio;
            projectionMatrix.setOrtho(-halfW, halfW, -halfH, halfH, near, far, true);
        }
        projectionMatrix.m11(-projectionMatrix.m11());
    }

    public void moveForward(float distance) {
        position.add(tmpVec.set(front).mul(distance));
    }

    public void moveRight(float distance) {
        position.add(tmpVec.set(right).mul(distance));
    }

    public void moveUp(float distance) {
        position.y += distance;
    }

    public void rotate(float deltaYaw, float deltaPitch) {
        yaw += deltaYaw;
        pitch = Math.clamp(pitch + deltaPitch, -89f, 89f);
    }

    public Mode mode() { return mode; }
    public Camera setMode(Mode mode) { this.mode = mode; return this; }
    public float fov() { return fov; }
    public Camera setFov(float fov) { this.fov = fov; return this; }
    public float orthoSize() { return orthoSize; }
    public Camera setOrthoSize(float size) { this.orthoSize = size; return this; }
    public Camera setNear(float near) { this.near = near; return this; }
    public Camera setFar(float far) { this.far = far; return this; }
    public float yaw() { return yaw; }
    public Camera setYaw(float yaw) { this.yaw = yaw; return this; }
    public float pitch() { return pitch; }
    public Camera setPitch(float pitch) { this.pitch = Math.clamp(pitch, -89f, 89f); return this; }

    public Matrix4f viewMatrix() { return viewMatrix; }
    public Matrix4f projectionMatrix() { return projectionMatrix; }
    public Vector3f position() { return position; }
}

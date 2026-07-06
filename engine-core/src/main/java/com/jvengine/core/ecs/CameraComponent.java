package com.jvengine.core.ecs;

import com.jvengine.core.Camera;

public final class CameraComponent implements Component {

    private Camera.Mode mode = Camera.Mode.PERSPECTIVE;
    private float fov = 45f;
    private float orthoSize = 5f;
    private float near = 0.1f;
    private float far = 100f;
    private float yaw = -90f;
    private float pitch = 0f;

    public Camera.Mode mode() { return mode; }
    public CameraComponent setMode(Camera.Mode mode) { this.mode = mode; return this; }

    public float fov() { return fov; }
    public CameraComponent setFov(float fov) { this.fov = fov; return this; }

    public float orthoSize() { return orthoSize; }
    public CameraComponent setOrthoSize(float size) { this.orthoSize = size; return this; }

    public float near() { return near; }
    public CameraComponent setNear(float near) { this.near = near; return this; }

    public float far() { return far; }
    public CameraComponent setFar(float far) { this.far = far; return this; }

    public float yaw() { return yaw; }
    public CameraComponent setYaw(float yaw) { this.yaw = yaw; return this; }

    public float pitch() { return pitch; }
    public CameraComponent setPitch(float pitch) { this.pitch = Math.clamp(pitch, -89f, 89f); return this; }

    public void applyTo(Camera camera) {
        camera.setMode(mode);
        camera.setFov(fov);
        camera.setOrthoSize(orthoSize);
        camera.setNear(near);
        camera.setFar(far);
        camera.setYaw(yaw);
        camera.setPitch(pitch);
    }
}

package com.jvengine.core.serialization;

import com.google.gson.JsonObject;
import com.jvengine.core.Camera;
import com.jvengine.core.ecs.CameraComponent;

public final class CameraComponentAdapter implements ComponentAdapter<CameraComponent> {

    @Override
    public String componentType() { return "Camera"; }

    @Override
    public Class<CameraComponent> componentClass() { return CameraComponent.class; }

    @Override
    public JsonObject toJson(CameraComponent c) {
        JsonObject obj = new JsonObject();
        obj.addProperty("mode", c.mode().name());
        obj.addProperty("fov", c.fov());
        obj.addProperty("orthoSize", c.orthoSize());
        obj.addProperty("near", c.near());
        obj.addProperty("far", c.far());
        obj.addProperty("yaw", c.yaw());
        obj.addProperty("pitch", c.pitch());
        return obj;
    }

    @Override
    public CameraComponent fromJson(JsonObject json) {
        CameraComponent cc = new CameraComponent();
        if (json.has("mode")) {
            String mode = json.get("mode").getAsString();
            cc.setMode("ORTHOGRAPHIC".equals(mode) ? Camera.Mode.ORTHOGRAPHIC : Camera.Mode.PERSPECTIVE);
        }
        if (json.has("fov")) cc.setFov(json.get("fov").getAsFloat());
        if (json.has("orthoSize")) cc.setOrthoSize(json.get("orthoSize").getAsFloat());
        if (json.has("near")) cc.setNear(json.get("near").getAsFloat());
        if (json.has("far")) cc.setFar(json.get("far").getAsFloat());
        if (json.has("yaw")) cc.setYaw(json.get("yaw").getAsFloat());
        if (json.has("pitch")) cc.setPitch(json.get("pitch").getAsFloat());
        return cc;
    }
}

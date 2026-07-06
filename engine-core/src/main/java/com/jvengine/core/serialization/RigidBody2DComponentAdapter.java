package com.jvengine.core.serialization;

import com.google.gson.JsonObject;
import com.jvengine.core.physics2d.RigidBody2DComponent;

public final class RigidBody2DComponentAdapter implements ComponentAdapter<RigidBody2DComponent> {

    @Override
    public String componentType() { return "RigidBody2D"; }

    @Override
    public Class<RigidBody2DComponent> componentClass() { return RigidBody2DComponent.class; }

    @Override
    public JsonObject toJson(RigidBody2DComponent c) {
        JsonObject obj = new JsonObject();
        obj.addProperty("velocityX", c.velocity().x);
        obj.addProperty("velocityY", c.velocity().y);
        obj.addProperty("gravityScale", c.gravityScale());
        obj.addProperty("kinematic", c.isKinematic());
        return obj;
    }

    @Override
    public RigidBody2DComponent fromJson(JsonObject json) {
        RigidBody2DComponent c = new RigidBody2DComponent();
        if (json.has("velocityX")) c.velocity().x = json.get("velocityX").getAsFloat();
        if (json.has("velocityY")) c.velocity().y = json.get("velocityY").getAsFloat();
        if (json.has("gravityScale")) c.setGravityScale(json.get("gravityScale").getAsFloat());
        if (json.has("kinematic")) c.setKinematic(json.get("kinematic").getAsBoolean());
        return c;
    }
}

package com.jvengine.core.serialization;

import com.google.gson.JsonObject;
import com.jvengine.core.physics2d.BoxCollider2DComponent;

public final class BoxCollider2DComponentAdapter implements ComponentAdapter<BoxCollider2DComponent> {

    @Override
    public String componentType() { return "BoxCollider2D"; }

    @Override
    public Class<BoxCollider2DComponent> componentClass() { return BoxCollider2DComponent.class; }

    @Override
    public JsonObject toJson(BoxCollider2DComponent c) {
        JsonObject obj = new JsonObject();
        obj.addProperty("halfWidth", c.halfWidth());
        obj.addProperty("halfHeight", c.halfHeight());
        obj.addProperty("offsetX", c.offsetX());
        obj.addProperty("offsetY", c.offsetY());
        obj.addProperty("trigger", c.isTrigger());
        return obj;
    }

    @Override
    public BoxCollider2DComponent fromJson(JsonObject json) {
        BoxCollider2DComponent c = new BoxCollider2DComponent();
        float hw = json.has("halfWidth") ? json.get("halfWidth").getAsFloat() : 0.5f;
        float hh = json.has("halfHeight") ? json.get("halfHeight").getAsFloat() : 0.5f;
        c.setSize(hw, hh);
        if (json.has("offsetX")) c.setOffset(json.get("offsetX").getAsFloat(), json.get("offsetY").getAsFloat());
        if (json.has("trigger")) c.setTrigger(json.get("trigger").getAsBoolean());
        return c;
    }
}

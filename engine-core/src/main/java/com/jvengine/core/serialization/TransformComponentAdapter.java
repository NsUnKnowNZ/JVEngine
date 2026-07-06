package com.jvengine.core.serialization;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.jvengine.core.ecs.TransformComponent;

public final class TransformComponentAdapter implements ComponentAdapter<TransformComponent> {

    @Override
    public String componentType() { return "Transform"; }

    @Override
    public Class<TransformComponent> componentClass() { return TransformComponent.class; }

    @Override
    public JsonObject toJson(TransformComponent c) {
        JsonObject obj = new JsonObject();

        JsonArray pos = new JsonArray();
        pos.add(c.position().x());
        pos.add(c.position().y());
        pos.add(c.position().z());
        obj.add("position", pos);

        JsonArray rot = new JsonArray();
        rot.add(c.rotation().x);
        rot.add(c.rotation().y);
        rot.add(c.rotation().z);
        rot.add(c.rotation().w);
        obj.add("rotation", rot);

        JsonArray scl = new JsonArray();
        scl.add(c.scale().x());
        scl.add(c.scale().y());
        scl.add(c.scale().z());
        obj.add("scale", scl);

        return obj;
    }

    @Override
    public TransformComponent fromJson(JsonObject json) {
        TransformComponent tc = new TransformComponent();

        if (json.has("position")) {
            JsonArray pos = json.getAsJsonArray("position");
            tc.setPosition(pos.get(0).getAsFloat(), pos.get(1).getAsFloat(), pos.get(2).getAsFloat());
        }

        if (json.has("rotation")) {
            JsonArray rot = json.getAsJsonArray("rotation");
            tc.rotation().set(rot.get(0).getAsFloat(), rot.get(1).getAsFloat(),
                    rot.get(2).getAsFloat(), rot.get(3).getAsFloat());
        }

        if (json.has("scale")) {
            JsonArray scl = json.getAsJsonArray("scale");
            tc.scale().set(scl.get(0).getAsFloat(), scl.get(1).getAsFloat(), scl.get(2).getAsFloat());
        }

        return tc;
    }
}

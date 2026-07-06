package com.jvengine.core.serialization;

import com.google.gson.JsonObject;
import com.jvengine.core.scripting.ScriptComponent;

public final class ScriptComponentAdapter implements ComponentAdapter<ScriptComponent> {

    @Override
    public String componentType() { return "Script"; }

    @Override
    public Class<ScriptComponent> componentClass() { return ScriptComponent.class; }

    @Override
    public JsonObject toJson(ScriptComponent component) {
        JsonObject obj = new JsonObject();
        obj.addProperty("className", component.scriptClassName());
        return obj;
    }

    @Override
    public ScriptComponent fromJson(JsonObject json) {
        String className = json.has("className") ? json.get("className").getAsString() : "";
        return new ScriptComponent(className);
    }
}

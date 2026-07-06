package com.jvengine.core.serialization;

import com.google.gson.JsonObject;
import com.jvengine.core.ecs.SceneTransitionComponent;

public final class SceneTransitionComponentAdapter implements ComponentAdapter<SceneTransitionComponent> {

    @Override
    public String componentType() { return "SceneTransition"; }

    @Override
    public Class<SceneTransitionComponent> componentClass() { return SceneTransitionComponent.class; }

    @Override
    public JsonObject toJson(SceneTransitionComponent component) {
        JsonObject obj = new JsonObject();
        obj.addProperty("targetSceneId", component.targetSceneId());
        obj.addProperty("triggerMode", component.triggerMode());
        return obj;
    }

    @Override
    public SceneTransitionComponent fromJson(JsonObject json) {
        String targetSceneId = json.has("targetSceneId") ? json.get("targetSceneId").getAsString() : "";
        String triggerMode = json.has("triggerMode") ? json.get("triggerMode").getAsString() : "ON_TRIGGER_ENTER";
        return new SceneTransitionComponent(targetSceneId, triggerMode);
    }
}

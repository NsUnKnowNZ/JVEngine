package com.jvengine.core.ecs;

import com.google.gson.JsonObject;
import com.jvengine.core.serialization.SceneTransitionComponentAdapter;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SceneTransitionComponentTest {

    @Test
    void defaultConstructor_setsDefaults() {
        SceneTransitionComponent tc = new SceneTransitionComponent();
        assertEquals("", tc.targetSceneId());
        assertEquals("ON_TRIGGER_ENTER", tc.triggerMode());
    }

    @Test
    void constructor_setsValues() {
        SceneTransitionComponent tc = new SceneTransitionComponent("scene-123", "ON_COLLISION_ENTER");
        assertEquals("scene-123", tc.targetSceneId());
        assertEquals("ON_COLLISION_ENTER", tc.triggerMode());
    }

    @Test
    void setters_updateValues() {
        SceneTransitionComponent tc = new SceneTransitionComponent();
        tc.setTargetSceneId("new-scene");
        tc.setTriggerMode("ON_TRIGGER_EXIT");
        assertEquals("new-scene", tc.targetSceneId());
        assertEquals("ON_TRIGGER_EXIT", tc.triggerMode());
    }

    @Test
    void adapter_roundTrip() {
        SceneTransitionComponentAdapter adapter = new SceneTransitionComponentAdapter();
        assertEquals("SceneTransition", adapter.componentType());
        assertEquals(SceneTransitionComponent.class, adapter.componentClass());

        SceneTransitionComponent original = new SceneTransitionComponent("target-id", "ON_COLLISION_EXIT");
        JsonObject json = adapter.toJson(original);

        assertEquals("target-id", json.get("targetSceneId").getAsString());
        assertEquals("ON_COLLISION_EXIT", json.get("triggerMode").getAsString());

        SceneTransitionComponent restored = adapter.fromJson(json);
        assertEquals("target-id", restored.targetSceneId());
        assertEquals("ON_COLLISION_EXIT", restored.triggerMode());
    }

    @Test
    void adapter_fromJson_handlesDefaults() {
        SceneTransitionComponentAdapter adapter = new SceneTransitionComponentAdapter();
        JsonObject json = new JsonObject();
        SceneTransitionComponent restored = adapter.fromJson(json);
        assertEquals("", restored.targetSceneId());
        assertEquals("ON_TRIGGER_ENTER", restored.triggerMode());
    }
}

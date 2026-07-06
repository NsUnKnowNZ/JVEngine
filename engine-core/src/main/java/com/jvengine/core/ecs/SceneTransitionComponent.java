package com.jvengine.core.ecs;

public final class SceneTransitionComponent implements Component {

    private String targetSceneId;
    private String triggerMode;

    public SceneTransitionComponent() {
        this.targetSceneId = "";
        this.triggerMode = "ON_TRIGGER_ENTER";
    }

    public SceneTransitionComponent(String targetSceneId, String triggerMode) {
        this.targetSceneId = targetSceneId;
        this.triggerMode = triggerMode;
    }

    public String targetSceneId() { return targetSceneId; }
    public void setTargetSceneId(String targetSceneId) { this.targetSceneId = targetSceneId; }

    public String triggerMode() { return triggerMode; }
    public void setTriggerMode(String triggerMode) { this.triggerMode = triggerMode; }
}

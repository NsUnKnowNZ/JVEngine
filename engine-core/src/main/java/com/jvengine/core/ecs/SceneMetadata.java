package com.jvengine.core.ecs;

import java.util.UUID;

public final class SceneMetadata {

    private String id;
    private String displayName;

    public SceneMetadata() {
        this.id = UUID.randomUUID().toString();
        this.displayName = "Untitled Scene";
    }

    public SceneMetadata(String id, String displayName) {
        this.id = id;
        this.displayName = displayName;
    }

    public String id() { return id; }
    public String displayName() { return displayName; }

    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public void setId(String id) { this.id = id; }

    public static SceneMetadata withName(String name) {
        SceneMetadata meta = new SceneMetadata();
        meta.displayName = name;
        return meta;
    }
}

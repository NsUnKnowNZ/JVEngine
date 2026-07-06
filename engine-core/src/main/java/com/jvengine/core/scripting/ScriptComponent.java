package com.jvengine.core.scripting;

import com.jvengine.core.ecs.Component;

public final class ScriptComponent implements Component {

    private final String scriptClassName;
    private GameScript instance;
    private String error;

    public ScriptComponent(String scriptClassName) {
        this.scriptClassName = scriptClassName;
    }

    public String scriptClassName() { return scriptClassName; }
    public GameScript instance() { return instance; }
    public String error() { return error; }

    public void setInstance(GameScript instance) { this.instance = instance; }
    public void setError(String error) { this.error = error; }
}

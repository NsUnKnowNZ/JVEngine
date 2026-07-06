package com.jvengine.core.plugin;

public interface EnginePlugin {

    void onLoad(PluginContext context);

    default void onEnable() {}

    default void onDisable() {}
}

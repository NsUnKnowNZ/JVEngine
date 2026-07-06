package com.jvengine.example.plugin;

import com.jvengine.core.plugin.EnginePlugin;
import com.jvengine.core.plugin.PluginContext;

public final class HealthPlugin implements EnginePlugin {

    private PluginContext context;

    @Override
    public void onLoad(PluginContext context) {
        this.context = context;
        context.registerSystem(new HealthSystem());
        context.registerAdapter(new HealthComponentAdapter());
        context.logger().info("Health plugin loaded");
    }

    @Override
    public void onEnable() {
        context.logger().info("Health plugin enabled");
    }

    @Override
    public void onDisable() {
        context.logger().info("Health plugin disabled");
    }
}

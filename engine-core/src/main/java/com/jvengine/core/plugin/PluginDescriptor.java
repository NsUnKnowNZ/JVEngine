package com.jvengine.core.plugin;

public record PluginDescriptor(
        String id,
        String name,
        String version,
        String author,
        String description,
        String mainClass,
        String type
) {
    public boolean isRuntime() {
        return "runtime".equalsIgnoreCase(type) || "both".equalsIgnoreCase(type);
    }

    public boolean isEditor() {
        return "editor".equalsIgnoreCase(type) || "both".equalsIgnoreCase(type);
    }
}

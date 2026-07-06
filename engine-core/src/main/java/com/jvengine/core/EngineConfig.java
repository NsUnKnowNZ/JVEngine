package com.jvengine.core;

public record EngineConfig(
        String title,
        int width,
        int height,
        boolean debug
) {
    public static final EngineConfig DEFAULT =
            new EngineConfig("JVEngine", 1280, 720, true);
}

package com.jvengine.core.project;

import java.util.List;

public record ProjectTemplate(
        String id,
        String name,
        String description,
        String mode,
        List<String> tags
) {
    public static final ProjectTemplate EMPTY_3D = new ProjectTemplate(
            "empty-3d", "Empty 3D Project",
            "A blank 3D project with a camera and no objects.",
            "3D", List.of("3D", "Starter")
    );

    public static final ProjectTemplate BASIC_3D = new ProjectTemplate(
            "basic-3d", "Basic 3D Scene",
            "A 3D scene with a cube, triangle, and example script.",
            "3D", List.of("3D", "Example")
    );

    public static final ProjectTemplate PLATFORMER_2D = new ProjectTemplate(
            "platformer-2d", "2D Platformer",
            "A side-scrolling platformer with physics, platforms, and particles.",
            "2D", List.of("2D", "Game", "Physics")
    );

    public static final ProjectTemplate FPS_3D = new ProjectTemplate(
            "fps-3d", "First Person 3D",
            "A first-person 3D scene with WASD camera movement.",
            "3D", List.of("3D", "Game", "FPS")
    );

    public static final List<ProjectTemplate> ALL = List.of(
            BASIC_3D, PLATFORMER_2D, FPS_3D, EMPTY_3D
    );

    public boolean is2D() { return "2D".equals(mode); }
}

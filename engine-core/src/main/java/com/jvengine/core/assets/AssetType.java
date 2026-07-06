package com.jvengine.core.assets;

import java.util.Locale;

public enum AssetType {
    TEXTURE,
    MESH,
    SHADER,
    SCENE,
    UNKNOWN;

    public static AssetType fromExtension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot < 0) return UNKNOWN;

        String ext = fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
        return switch (ext) {
            case "png", "jpg", "jpeg", "bmp", "tga", "hdr" -> TEXTURE;
            case "gltf", "glb", "obj", "fbx" -> MESH;
            case "vert", "frag", "glsl", "spv" -> SHADER;
            case "json" -> {
                if (fileName.endsWith(".scene.json")) yield SCENE;
                yield UNKNOWN;
            }
            default -> UNKNOWN;
        };
    }
}

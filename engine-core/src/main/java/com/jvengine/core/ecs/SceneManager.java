package com.jvengine.core.ecs;

import com.jvengine.core.Logger;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public final class SceneManager {

    private static final Logger LOG = Logger.create(SceneManager.class);

    public interface SceneLoader {
        Scene loadScene(Path sceneFile);
    }

    public interface SceneChangeListener {
        void onSceneChanged(Scene newScene, SceneMetadata metadata);
    }

    private final Map<String, Path> sceneRegistry = new LinkedHashMap<>();
    private SceneLoader loader;
    private Scene activeScene;
    private SceneMetadata activeMetadata;
    private String pendingSceneId;
    private final List<SceneChangeListener> listeners = new ArrayList<>();

    public void setLoader(SceneLoader loader) {
        this.loader = loader;
    }

    public void registerScene(String sceneId, Path sceneFile) {
        sceneRegistry.put(sceneId, sceneFile);
    }

    public void addListener(SceneChangeListener listener) {
        listeners.add(listener);
    }

    public void scanScenesDir(Path scenesDir) {
        if (!Files.isDirectory(scenesDir)) return;

        try (var stream = Files.walk(scenesDir)) {
            stream.filter(p -> p.toString().endsWith(".scene.json"))
                    .forEach(p -> {
                        SceneMetadata meta = readMetadataQuick(p);
                        if (meta != null) {
                            sceneRegistry.put(meta.id(), p);
                        }
                    });
        } catch (Exception e) {
            LOG.warn("Failed to scan scenes directory: {}", e.getMessage());
        }
    }

    private SceneMetadata readMetadataQuick(Path file) {
        try {
            String content = Files.readString(file);
            int metaIdx = content.indexOf("\"metadata\"");
            if (metaIdx < 0) {
                String name = file.getFileName().toString().replace(".scene.json", "");
                return SceneMetadata.withName(name);
            }
            com.google.gson.JsonObject root = new com.google.gson.Gson().fromJson(content, com.google.gson.JsonObject.class);
            com.google.gson.JsonObject meta = root.getAsJsonObject("metadata");
            String id = meta.has("id") ? meta.get("id").getAsString() : UUID.randomUUID().toString();
            String displayName = meta.has("displayName") ? meta.get("displayName").getAsString()
                    : file.getFileName().toString().replace(".scene.json", "");
            return new SceneMetadata(id, displayName);
        } catch (Exception e) {
            LOG.warn("Could not read metadata from {}: {}", file, e.getMessage());
            return null;
        }
    }

    public void requestLoadScene(String sceneId) {
        this.pendingSceneId = sceneId;
    }

    public void requestReloadCurrentScene() {
        if (activeMetadata != null) {
            this.pendingSceneId = activeMetadata.id();
        }
    }

    public boolean hasPendingLoad() {
        return pendingSceneId != null;
    }

    public Scene processPendingLoad() {
        if (pendingSceneId == null) return null;

        String sceneId = pendingSceneId;
        pendingSceneId = null;

        if (loader == null) {
            LOG.error("No scene loader set");
            return null;
        }

        Path sceneFile = sceneRegistry.get(sceneId);
        if (sceneFile == null) {
            LOG.error("Scene not found in registry: {}", sceneId);
            return null;
        }

        if (!Files.exists(sceneFile)) {
            LOG.error("Scene file missing: {} (id: {})", sceneFile, sceneId);
            return null;
        }

        try {
            Scene newScene = loader.loadScene(sceneFile);
            SceneMetadata meta = readMetadataQuick(sceneFile);
            this.activeScene = newScene;
            this.activeMetadata = meta;

            for (SceneChangeListener listener : listeners) {
                try {
                    listener.onSceneChanged(newScene, meta);
                } catch (Exception e) {
                    LOG.error("Scene change listener error: {}", e.getMessage());
                }
            }

            LOG.info("Loaded scene: {} ({})", meta != null ? meta.displayName() : sceneId, sceneId);
            return newScene;
        } catch (Exception e) {
            LOG.error("Failed to load scene {}: {}", sceneId, e.getMessage());
            return null;
        }
    }

    public Scene activeScene() { return activeScene; }
    public SceneMetadata activeMetadata() { return activeMetadata; }

    public void setActiveScene(Scene scene, SceneMetadata metadata) {
        this.activeScene = scene;
        this.activeMetadata = metadata;
    }

    public Map<String, Path> sceneRegistry() {
        return Collections.unmodifiableMap(sceneRegistry);
    }

    public Path getScenePath(String sceneId) {
        return sceneRegistry.get(sceneId);
    }

    public String findSceneIdByName(String displayName) {
        for (var entry : sceneRegistry.entrySet()) {
            SceneMetadata meta = readMetadataQuick(entry.getValue());
            if (meta != null && displayName.equals(meta.displayName())) {
                return entry.getKey();
            }
        }
        return null;
    }

    public List<SceneMetadata> listScenes() {
        List<SceneMetadata> list = new ArrayList<>();
        for (var entry : sceneRegistry.entrySet()) {
            Path path = entry.getValue();
            if (Files.exists(path)) {
                SceneMetadata meta = readMetadataQuick(path);
                if (meta != null) list.add(meta);
            }
        }
        return list;
    }
}

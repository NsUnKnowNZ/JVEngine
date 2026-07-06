package com.jvengine.core.serialization;

import com.google.gson.*;
import com.jvengine.core.Logger;
import com.jvengine.core.ecs.Component;
import com.jvengine.core.ecs.NameComponent;
import com.jvengine.core.ecs.Scene;

import com.jvengine.core.ecs.SceneMetadata;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public final class SceneSerializer {

    private static final Logger LOG = Logger.create(SceneSerializer.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Map<String, ComponentAdapter<?>> adapters = new LinkedHashMap<>();

    public <T extends Component> void registerAdapter(ComponentAdapter<T> adapter) {
        adapters.put(adapter.componentType(), adapter);
    }

    public void save(Scene scene, Path file) {
        save(scene, file, null);
    }

    public void save(Scene scene, Path file, SceneMetadata metadata) {
        JsonObject root = new JsonObject();

        if (metadata != null) {
            JsonObject meta = new JsonObject();
            meta.addProperty("id", metadata.id());
            meta.addProperty("displayName", metadata.displayName());
            root.add("metadata", meta);
        }

        JsonArray entities = new JsonArray();

        List<Integer> entityIds = new ArrayList<>(scene.entities());
        Map<Integer, Integer> idToIndex = new HashMap<>();
        for (int i = 0; i < entityIds.size(); i++) {
            idToIndex.put(entityIds.get(i), i);
        }

        for (int entityId : entityIds) {
            JsonObject entityObj = new JsonObject();

            NameComponent nameComp = scene.getComponent(entityId, NameComponent.class);
            entityObj.addProperty("name", nameComp != null ? nameComp.name() : "Entity");

            int parent = scene.getParent(entityId);
            entityObj.addProperty("parentIndex", parent == 0 ? -1 : idToIndex.getOrDefault(parent, -1));

            JsonObject components = new JsonObject();
            for (ComponentAdapter<?> adapter : adapters.values()) {
                Component comp = scene.getComponent(entityId, adapter.componentClass());
                if (comp != null) {
                    @SuppressWarnings("unchecked")
                    ComponentAdapter<Component> typedAdapter = (ComponentAdapter<Component>) adapter;
                    components.add(adapter.componentType(), typedAdapter.toJson(comp));
                }
            }
            entityObj.add("components", components);

            entities.add(entityObj);
        }

        root.add("entities", entities);

        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, GSON.toJson(root));
            LOG.info("Scene saved: {} ({} entities)", file, entityIds.size());
        } catch (IOException e) {
            throw new RuntimeException("Failed to save scene: " + file, e);
        }
    }

    public record LoadResult(Scene scene, SceneMetadata metadata) {}

    public static SceneMetadata readMetadata(Path file) {
        try {
            String json = Files.readString(file);
            JsonObject root = GSON.fromJson(json, JsonObject.class);
            return parseMetadata(root, file);
        } catch (IOException e) {
            return null;
        }
    }

    public LoadResult loadWithMetadata(Path file) {
        String json;
        try {
            json = Files.readString(file);
        } catch (IOException e) {
            throw new RuntimeException("Failed to read scene file: " + file, e);
        }

        JsonObject root = GSON.fromJson(json, JsonObject.class);
        SceneMetadata metadata = parseMetadata(root, file);
        Scene scene = parseScene(root);
        return new LoadResult(scene, metadata);
    }

    private static SceneMetadata parseMetadata(JsonObject root, Path file) {
        if (root.has("metadata")) {
            JsonObject meta = root.getAsJsonObject("metadata");
            String id = meta.has("id") ? meta.get("id").getAsString() : java.util.UUID.randomUUID().toString();
            String name = meta.has("displayName") ? meta.get("displayName").getAsString()
                    : file.getFileName().toString().replace(".scene.json", "");
            return new SceneMetadata(id, name);
        }
        String name = file.getFileName().toString().replace(".scene.json", "");
        return SceneMetadata.withName(name);
    }

    public Scene load(Path file) {
        String json;
        try {
            json = Files.readString(file);
        } catch (IOException e) {
            throw new RuntimeException("Failed to read scene file: " + file, e);
        }

        JsonObject root = GSON.fromJson(json, JsonObject.class);
        Scene scene = parseScene(root);
        LOG.info("Scene loaded: {} ({} entities)", file, scene.entityCount());
        return scene;
    }

    private Scene parseScene(JsonObject root) {
        JsonArray entitiesArr = root.getAsJsonArray("entities");
        if (entitiesArr == null) return new Scene();

        Scene scene = new Scene();
        int[] createdIds = new int[entitiesArr.size()];

        for (int i = 0; i < entitiesArr.size(); i++) {
            JsonObject entityObj = entitiesArr.get(i).getAsJsonObject();
            String name = entityObj.has("name") ? entityObj.get("name").getAsString() : "Entity";
            createdIds[i] = scene.createEntity(name);
        }

        for (int i = 0; i < entitiesArr.size(); i++) {
            JsonObject entityObj = entitiesArr.get(i).getAsJsonObject();

            int parentIndex = entityObj.has("parentIndex") ? entityObj.get("parentIndex").getAsInt() : -1;
            if (parentIndex >= 0 && parentIndex < createdIds.length) {
                scene.setParent(createdIds[i], createdIds[parentIndex]);
            }

            JsonObject components = entityObj.getAsJsonObject("components");
            if (components == null) continue;

            for (Map.Entry<String, JsonElement> entry : components.entrySet()) {
                ComponentAdapter<?> adapter = adapters.get(entry.getKey());
                if (adapter == null) {
                    LOG.warn("Unknown component type: {}", entry.getKey());
                    continue;
                }
                Component comp = adapter.fromJson(entry.getValue().getAsJsonObject());
                scene.addComponent(createdIds[i], comp);
            }
        }

        return scene;
    }
}

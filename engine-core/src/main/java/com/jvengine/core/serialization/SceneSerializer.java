package com.jvengine.core.serialization;

import com.google.gson.*;
import com.jvengine.core.Logger;
import com.jvengine.core.ecs.Component;
import com.jvengine.core.ecs.NameComponent;
import com.jvengine.core.ecs.Scene;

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
        JsonObject root = new JsonObject();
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

    public Scene load(Path file) {
        String json;
        try {
            json = Files.readString(file);
        } catch (IOException e) {
            throw new RuntimeException("Failed to read scene file: " + file, e);
        }

        JsonObject root = GSON.fromJson(json, JsonObject.class);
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

        LOG.info("Scene loaded: {} ({} entities)", file, createdIds.length);
        return scene;
    }
}

package com.jvengine.editor;

import com.google.gson.*;
import com.jvengine.core.ecs.SceneMetadata;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public final class EditorScene {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private SceneMetadata metadata;
    private final List<EntityData> entities = new ArrayList<>();

    public EditorScene() {
        this.metadata = new SceneMetadata();
    }

    public SceneMetadata metadata() { return metadata; }
    public void setMetadata(SceneMetadata metadata) { this.metadata = metadata; }

    public static class EntityData {
        public String name;
        public int parentIndex = -1;
        public final Map<String, JsonObject> components = new LinkedHashMap<>();

        public EntityData(String name) {
            this.name = name;
        }
    }

    public int entityCount() { return entities.size(); }
    public EntityData getEntity(int index) { return entities.get(index); }
    public List<EntityData> entities() { return Collections.unmodifiableList(entities); }
    List<EntityData> entitiesMutable() { return entities; }

    public int addEntity(String name) {
        EntityData entity = new EntityData(name);
        entity.components.put("Transform", defaultTransform());
        entities.add(entity);
        return entities.size() - 1;
    }

    public int addEntityWithMesh(String name, String meshName, String materialName) {
        int index = addEntity(name);
        EntityData entity = entities.get(index);
        entity.components.put("MeshRenderer", defaultMeshRenderer(meshName, materialName));
        return index;
    }

    public void removeEntity(int index) {
        if (index < 0 || index >= entities.size()) return;

        Set<Integer> toRemove = new LinkedHashSet<>();
        collectDescendants(index, toRemove);

        List<EntityData> newEntities = new ArrayList<>();
        int[] indexMap = new int[entities.size()];
        Arrays.fill(indexMap, -1);

        int newIndex = 0;
        for (int i = 0; i < entities.size(); i++) {
            if (!toRemove.contains(i)) {
                indexMap[i] = newIndex++;
                newEntities.add(entities.get(i));
            }
        }

        for (EntityData entity : newEntities) {
            if (entity.parentIndex >= 0) {
                entity.parentIndex = indexMap[entity.parentIndex];
            }
        }

        entities.clear();
        entities.addAll(newEntities);
    }

    private void collectDescendants(int index, Set<Integer> result) {
        result.add(index);
        for (int i = 0; i < entities.size(); i++) {
            if (entities.get(i).parentIndex == index && !result.contains(i)) {
                collectDescendants(i, result);
            }
        }
    }

    public static EditorScene load(Path file) {
        EditorScene scene = new EditorScene();
        String json;
        try {
            json = Files.readString(file);
        } catch (IOException e) {
            throw new RuntimeException("Failed to load scene: " + file, e);
        }

        JsonObject root = GSON.fromJson(json, JsonObject.class);

        if (root.has("metadata")) {
            JsonObject meta = root.getAsJsonObject("metadata");
            String id = meta.has("id") ? meta.get("id").getAsString() : scene.metadata.id();
            String displayName = meta.has("displayName") ? meta.get("displayName").getAsString()
                    : file.getFileName().toString().replace(".scene.json", "");
            scene.metadata = new SceneMetadata(id, displayName);
        } else {
            String name = file.getFileName().toString().replace(".scene.json", "");
            scene.metadata = SceneMetadata.withName(name);
        }

        JsonArray entitiesArr = root.getAsJsonArray("entities");
        if (entitiesArr == null) return scene;

        for (JsonElement elem : entitiesArr) {
            JsonObject entityObj = elem.getAsJsonObject();
            String name = entityObj.has("name") ? entityObj.get("name").getAsString() : "Entity";
            EntityData entity = new EntityData(name);
            entity.parentIndex = entityObj.has("parentIndex") ? entityObj.get("parentIndex").getAsInt() : -1;

            JsonObject components = entityObj.getAsJsonObject("components");
            if (components != null) {
                for (Map.Entry<String, JsonElement> entry : components.entrySet()) {
                    entity.components.put(entry.getKey(), entry.getValue().getAsJsonObject().deepCopy());
                }
            }

            scene.entities.add(entity);
        }

        return scene;
    }

    public void save(Path file) {
        JsonObject root = new JsonObject();

        if (metadata != null) {
            JsonObject meta = new JsonObject();
            meta.addProperty("id", metadata.id());
            meta.addProperty("displayName", metadata.displayName());
            root.add("metadata", meta);
        }

        JsonArray entitiesArr = new JsonArray();

        for (EntityData entity : entities) {
            JsonObject entityObj = new JsonObject();
            entityObj.addProperty("name", entity.name);
            entityObj.addProperty("parentIndex", entity.parentIndex);

            JsonObject components = new JsonObject();
            for (Map.Entry<String, JsonObject> entry : entity.components.entrySet()) {
                components.add(entry.getKey(), entry.getValue().deepCopy());
            }
            entityObj.add("components", components);

            entitiesArr.add(entityObj);
        }

        root.add("entities", entitiesArr);

        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, GSON.toJson(root));
        } catch (IOException e) {
            throw new RuntimeException("Failed to save scene: " + file, e);
        }
    }

    public static JsonObject defaultTransform() {
        JsonObject t = new JsonObject();
        JsonArray pos = new JsonArray(); pos.add(0f); pos.add(0f); pos.add(0f);
        JsonArray rot = new JsonArray(); rot.add(0f); rot.add(0f); rot.add(0f); rot.add(1f);
        JsonArray scl = new JsonArray(); scl.add(1f); scl.add(1f); scl.add(1f);
        t.add("position", pos);
        t.add("rotation", rot);
        t.add("scale", scl);
        return t;
    }

    public static JsonObject defaultMeshRenderer(String mesh, String material) {
        JsonObject mr = new JsonObject();
        mr.addProperty("mesh", mesh);
        mr.addProperty("material", material);
        return mr;
    }

    public static JsonObject defaultScript(String className) {
        JsonObject s = new JsonObject();
        s.addProperty("className", className);
        return s;
    }

    public static JsonObject defaultSprite(String material) {
        JsonObject s = new JsonObject();
        s.addProperty("material", material);
        s.addProperty("r", 1f);
        s.addProperty("g", 1f);
        s.addProperty("b", 1f);
        s.addProperty("a", 1f);
        s.addProperty("uvX", 0f);
        s.addProperty("uvY", 0f);
        s.addProperty("uvW", 1f);
        s.addProperty("uvH", 1f);
        s.addProperty("flipX", false);
        s.addProperty("flipY", false);
        s.addProperty("layer", 0);
        return s;
    }

    public static JsonObject defaultRigidBody2D() {
        JsonObject rb = new JsonObject();
        rb.addProperty("velocityX", 0f);
        rb.addProperty("velocityY", 0f);
        rb.addProperty("gravityScale", 1f);
        rb.addProperty("kinematic", false);
        return rb;
    }

    public static JsonObject defaultBoxCollider2D() {
        JsonObject bc = new JsonObject();
        bc.addProperty("halfWidth", 0.5f);
        bc.addProperty("halfHeight", 0.5f);
        bc.addProperty("offsetX", 0f);
        bc.addProperty("offsetY", 0f);
        bc.addProperty("trigger", false);
        return bc;
    }

    public static JsonObject defaultAudioSource(String clipName) {
        JsonObject as = new JsonObject();
        as.addProperty("clip", clipName);
        as.addProperty("volume", 1f);
        as.addProperty("pitch", 1f);
        as.addProperty("loop", false);
        as.addProperty("spatial", true);
        as.addProperty("playOnStart", false);
        return as;
    }

    public static JsonObject defaultAnimation() {
        JsonObject obj = new JsonObject();
        obj.addProperty("speed", 1f);
        obj.addProperty("loop", true);
        obj.addProperty("pingPong", false);
        obj.addProperty("playing", true);

        JsonObject clip = new JsonObject();
        clip.addProperty("name", "clip");

        JsonArray tracks = new JsonArray();
        JsonObject track = new JsonObject();
        track.addProperty("property", "POSITION_Y");
        track.addProperty("interpolation", "SMOOTH");
        JsonArray keyframes = new JsonArray();
        JsonObject kf0 = new JsonObject(); kf0.addProperty("time", 0f); kf0.addProperty("value", 0f);
        JsonObject kf1 = new JsonObject(); kf1.addProperty("time", 1f); kf1.addProperty("value", 1f);
        JsonObject kf2 = new JsonObject(); kf2.addProperty("time", 2f); kf2.addProperty("value", 0f);
        keyframes.add(kf0); keyframes.add(kf1); keyframes.add(kf2);
        track.add("keyframes", keyframes);
        tracks.add(track);

        clip.add("tracks", tracks);
        clip.addProperty("duration", 2f);
        obj.add("clip", clip);

        return obj;
    }

    public static JsonObject defaultSpriteAnimation() {
        JsonObject obj = new JsonObject();
        obj.addProperty("frameDuration", 0.1f);
        obj.addProperty("loop", true);
        obj.add("frames", new JsonArray());
        return obj;
    }

    public static JsonObject defaultParticleEmitter() {
        JsonObject obj = new JsonObject();
        obj.addProperty("emissionRate", 10f);
        obj.addProperty("maxParticles", 100);
        obj.addProperty("lifetimeMin", 1f);
        obj.addProperty("lifetimeMax", 2f);
        obj.addProperty("speedMin", 1f);
        obj.addProperty("speedMax", 3f);
        obj.addProperty("startR", 1f);
        obj.addProperty("startG", 1f);
        obj.addProperty("startB", 0f);
        obj.addProperty("startA", 1f);
        obj.addProperty("endR", 1f);
        obj.addProperty("endG", 0f);
        obj.addProperty("endB", 0f);
        obj.addProperty("endA", 0f);
        obj.addProperty("startSize", 0.2f);
        obj.addProperty("endSize", 0.05f);
        obj.addProperty("gravityModifier", 0f);
        obj.addProperty("shape", "POINT");
        obj.addProperty("shapeRadius", 0.5f);
        obj.addProperty("angleMin", 0f);
        obj.addProperty("angleMax", 360f);
        obj.addProperty("playing", true);
        return obj;
    }

    public static JsonObject defaultUIImage() {
        JsonObject obj = new JsonObject();
        obj.addProperty("x", 10f);
        obj.addProperty("y", 10f);
        obj.addProperty("width", 200f);
        obj.addProperty("height", 40f);
        obj.addProperty("r", 0.2f);
        obj.addProperty("g", 0.2f);
        obj.addProperty("b", 0.2f);
        obj.addProperty("a", 0.8f);
        obj.addProperty("layer", 0);
        return obj;
    }

    public static JsonObject defaultUIText() {
        JsonObject obj = new JsonObject();
        obj.addProperty("text", "Text");
        obj.addProperty("x", 10f);
        obj.addProperty("y", 10f);
        obj.addProperty("fontSize", 24f);
        obj.addProperty("r", 1f);
        obj.addProperty("g", 1f);
        obj.addProperty("b", 1f);
        obj.addProperty("a", 1f);
        obj.addProperty("layer", 1);
        return obj;
    }

    public static JsonObject defaultUIButton() {
        JsonObject obj = new JsonObject();
        obj.addProperty("label", "Button");
        obj.addProperty("x", 10f);
        obj.addProperty("y", 10f);
        obj.addProperty("width", 150f);
        obj.addProperty("height", 40f);
        obj.addProperty("fontSize", 20f);
        obj.addProperty("layer", 2);
        return obj;
    }

    public int addSpriteEntity(String name, String material) {
        int index = addEntity(name);
        EntityData entity = entities.get(index);
        entity.components.put("Sprite", defaultSprite(material));
        return index;
    }

    public static JsonObject defaultSceneTransition() {
        JsonObject obj = new JsonObject();
        obj.addProperty("targetSceneId", "");
        obj.addProperty("triggerMode", "ON_TRIGGER_ENTER");
        return obj;
    }

    public static JsonObject defaultCamera() {
        JsonObject cam = new JsonObject();
        cam.addProperty("mode", "PERSPECTIVE");
        cam.addProperty("fov", 45f);
        cam.addProperty("orthoSize", 5f);
        cam.addProperty("near", 0.1f);
        cam.addProperty("far", 100f);
        cam.addProperty("yaw", -90f);
        cam.addProperty("pitch", 0f);
        return cam;
    }
}

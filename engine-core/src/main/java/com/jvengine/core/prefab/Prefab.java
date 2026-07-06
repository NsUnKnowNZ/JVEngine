package com.jvengine.core.prefab;

import com.google.gson.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public final class Prefab {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private String name;
    private final Map<String, JsonObject> components = new LinkedHashMap<>();
    private final List<Prefab> children = new ArrayList<>();

    public Prefab(String name) {
        this.name = name;
    }

    public String name() { return name; }
    public void setName(String name) { this.name = name; }
    public Map<String, JsonObject> components() { return components; }
    public List<Prefab> children() { return children; }

    public void addComponent(String type, JsonObject data) {
        components.put(type, data.deepCopy());
    }

    public void addChild(Prefab child) {
        children.add(child);
    }

    public JsonObject toJson() {
        JsonObject obj = new JsonObject();
        obj.addProperty("name", name);

        JsonObject comps = new JsonObject();
        for (Map.Entry<String, JsonObject> entry : components.entrySet()) {
            comps.add(entry.getKey(), entry.getValue().deepCopy());
        }
        obj.add("components", comps);

        if (!children.isEmpty()) {
            JsonArray childArr = new JsonArray();
            for (Prefab child : children) {
                childArr.add(child.toJson());
            }
            obj.add("children", childArr);
        }

        return obj;
    }

    public static Prefab fromJson(JsonObject obj) {
        Prefab prefab = new Prefab(
                obj.has("name") ? obj.get("name").getAsString() : "Prefab"
        );

        JsonObject comps = obj.getAsJsonObject("components");
        if (comps != null) {
            for (Map.Entry<String, JsonElement> entry : comps.entrySet()) {
                prefab.components.put(entry.getKey(), entry.getValue().getAsJsonObject().deepCopy());
            }
        }

        JsonArray childArr = obj.getAsJsonArray("children");
        if (childArr != null) {
            for (JsonElement elem : childArr) {
                prefab.children.add(fromJson(elem.getAsJsonObject()));
            }
        }

        return prefab;
    }

    public void save(Path file) {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, GSON.toJson(toJson()));
        } catch (IOException e) {
            throw new RuntimeException("Failed to save prefab: " + file, e);
        }
    }

    public static Prefab load(Path file) {
        try {
            String json = Files.readString(file);
            return fromJson(GSON.fromJson(json, JsonObject.class));
        } catch (IOException e) {
            throw new RuntimeException("Failed to load prefab: " + file, e);
        }
    }
}

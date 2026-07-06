package com.jvengine.core.scene;

import com.google.gson.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public final class SceneDiffer {

    private static final Gson GSON = new Gson();

    public record DiffEntry(Type type, String path, String details) {
        public enum Type { ADDED, REMOVED, MODIFIED }
    }

    public static List<DiffEntry> diff(Path fileA, Path fileB) {
        try {
            JsonObject a = GSON.fromJson(Files.readString(fileA), JsonObject.class);
            JsonObject b = GSON.fromJson(Files.readString(fileB), JsonObject.class);
            return diff(a, b);
        } catch (IOException e) {
            throw new RuntimeException("Failed to read scene files for diff", e);
        }
    }

    public static List<DiffEntry> diff(JsonObject sceneA, JsonObject sceneB) {
        List<DiffEntry> diffs = new ArrayList<>();

        JsonArray entitiesA = sceneA.getAsJsonArray("entities");
        JsonArray entitiesB = sceneB.getAsJsonArray("entities");
        if (entitiesA == null) entitiesA = new JsonArray();
        if (entitiesB == null) entitiesB = new JsonArray();

        Map<String, JsonObject> mapA = indexByName(entitiesA);
        Map<String, JsonObject> mapB = indexByName(entitiesB);

        Set<String> allNames = new LinkedHashSet<>();
        allNames.addAll(mapA.keySet());
        allNames.addAll(mapB.keySet());

        for (String name : allNames) {
            JsonObject entityA = mapA.get(name);
            JsonObject entityB = mapB.get(name);

            if (entityA == null) {
                diffs.add(new DiffEntry(DiffEntry.Type.ADDED, name, "Entity added"));
                continue;
            }
            if (entityB == null) {
                diffs.add(new DiffEntry(DiffEntry.Type.REMOVED, name, "Entity removed"));
                continue;
            }

            diffComponents(name, entityA, entityB, diffs);
        }

        if (entitiesA.size() != entitiesB.size()) {
            diffs.add(new DiffEntry(DiffEntry.Type.MODIFIED, "<scene>",
                    "Entity count: " + entitiesA.size() + " → " + entitiesB.size()));
        }

        return diffs;
    }

    private static void diffComponents(String entityName, JsonObject entityA, JsonObject entityB,
                                        List<DiffEntry> diffs) {
        JsonObject compsA = entityA.getAsJsonObject("components");
        JsonObject compsB = entityB.getAsJsonObject("components");
        if (compsA == null) compsA = new JsonObject();
        if (compsB == null) compsB = new JsonObject();

        Set<String> allKeys = new LinkedHashSet<>();
        allKeys.addAll(compsA.keySet());
        allKeys.addAll(compsB.keySet());

        for (String compType : allKeys) {
            String path = entityName + "." + compType;
            JsonElement a = compsA.get(compType);
            JsonElement b = compsB.get(compType);

            if (a == null) {
                diffs.add(new DiffEntry(DiffEntry.Type.ADDED, path, "Component added"));
            } else if (b == null) {
                diffs.add(new DiffEntry(DiffEntry.Type.REMOVED, path, "Component removed"));
            } else if (!a.equals(b)) {
                String detail = diffFields(a.getAsJsonObject(), b.getAsJsonObject());
                diffs.add(new DiffEntry(DiffEntry.Type.MODIFIED, path, detail));
            }
        }
    }

    private static String diffFields(JsonObject a, JsonObject b) {
        StringBuilder sb = new StringBuilder();
        Set<String> allKeys = new LinkedHashSet<>();
        allKeys.addAll(a.keySet());
        allKeys.addAll(b.keySet());

        for (String key : allKeys) {
            JsonElement va = a.get(key);
            JsonElement vb = b.get(key);
            if (va == null) {
                sb.append(key).append(": + ").append(vb).append("; ");
            } else if (vb == null) {
                sb.append(key).append(": - ").append(va).append("; ");
            } else if (!va.equals(vb)) {
                sb.append(key).append(": ").append(va).append(" → ").append(vb).append("; ");
            }
        }

        return sb.length() > 0 ? sb.substring(0, sb.length() - 2) : "values changed";
    }

    private static Map<String, JsonObject> indexByName(JsonArray entities) {
        Map<String, JsonObject> map = new LinkedHashMap<>();
        int unnamed = 0;
        for (JsonElement elem : entities) {
            JsonObject obj = elem.getAsJsonObject();
            String name = obj.has("name") ? obj.get("name").getAsString() : ("Entity_" + unnamed++);
            if (map.containsKey(name)) {
                name = name + "_" + unnamed++;
            }
            map.put(name, obj);
        }
        return map;
    }
}

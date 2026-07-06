package com.jvengine.editor;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;

import java.util.ArrayDeque;
import java.util.Deque;

public final class UndoManager {

    private static final int MAX_HISTORY = 100;
    private static final Gson GSON = new GsonBuilder().create();

    private final Deque<Snapshot> undoStack = new ArrayDeque<>();
    private final Deque<Snapshot> redoStack = new ArrayDeque<>();
    private final BooleanProperty canUndo = new SimpleBooleanProperty(false);
    private final BooleanProperty canRedo = new SimpleBooleanProperty(false);

    private record Snapshot(String description, String sceneJson, int selectedEntity) {}

    public void recordState(EditorState state, String description) {
        if (state.scene() == null) return;

        String json = serializeScene(state.scene());
        undoStack.push(new Snapshot(description, json, state.selectedEntity()));
        redoStack.clear();

        while (undoStack.size() > MAX_HISTORY) {
            undoStack.removeLast();
        }

        updateProperties();
    }

    public void undo(EditorState state) {
        if (undoStack.isEmpty() || state.scene() == null) return;

        String currentJson = serializeScene(state.scene());
        redoStack.push(new Snapshot("redo", currentJson, state.selectedEntity()));

        Snapshot snapshot = undoStack.pop();
        restoreScene(state, snapshot);
        updateProperties();
    }

    public void redo(EditorState state) {
        if (redoStack.isEmpty() || state.scene() == null) return;

        String currentJson = serializeScene(state.scene());
        undoStack.push(new Snapshot("undo", currentJson, state.selectedEntity()));

        Snapshot snapshot = redoStack.pop();
        restoreScene(state, snapshot);
        updateProperties();
    }

    public void clear() {
        undoStack.clear();
        redoStack.clear();
        updateProperties();
    }

    public BooleanProperty canUndoProperty() { return canUndo; }
    public BooleanProperty canRedoProperty() { return canRedo; }

    private void updateProperties() {
        canUndo.set(!undoStack.isEmpty());
        canRedo.set(!redoStack.isEmpty());
    }

    private String serializeScene(EditorScene scene) {
        return GSON.toJson(sceneToSnapshot(scene));
    }

    private void restoreScene(EditorState state, Snapshot snapshot) {
        SceneSnapshot data = GSON.fromJson(snapshot.sceneJson, SceneSnapshot.class);
        EditorScene scene = state.scene();

        scene.entitiesMutable().clear();
        if (data.entities != null) {
            for (EntitySnapshot es : data.entities) {
                EditorScene.EntityData entity = new EditorScene.EntityData(es.name);
                entity.parentIndex = es.parentIndex;
                if (es.components != null) {
                    for (var entry : es.components.entrySet()) {
                        entity.components.put(entry.getKey(),
                                GSON.fromJson(GSON.toJson(entry.getValue()),
                                        com.google.gson.JsonObject.class));
                    }
                }
                scene.entitiesMutable().add(entity);
            }
        }

        state.selectEntity(snapshot.selectedEntity);
        state.markDirty();
    }

    private SceneSnapshot sceneToSnapshot(EditorScene scene) {
        SceneSnapshot ss = new SceneSnapshot();
        ss.entities = new EntitySnapshot[scene.entityCount()];
        for (int i = 0; i < scene.entityCount(); i++) {
            EditorScene.EntityData ed = scene.getEntity(i);
            EntitySnapshot es = new EntitySnapshot();
            es.name = ed.name;
            es.parentIndex = ed.parentIndex;
            es.components = new java.util.LinkedHashMap<>();
            for (var entry : ed.components.entrySet()) {
                es.components.put(entry.getKey(),
                        GSON.fromJson(entry.getValue().deepCopy().toString(), Object.class));
            }
            ss.entities[i] = es;
        }
        return ss;
    }

    private static class SceneSnapshot {
        EntitySnapshot[] entities;
    }

    private static class EntitySnapshot {
        String name;
        int parentIndex;
        java.util.Map<String, Object> components;
    }
}

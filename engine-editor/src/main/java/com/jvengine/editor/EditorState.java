package com.jvengine.editor;

import com.google.gson.JsonObject;
import com.jvengine.core.project.Project;
import javafx.beans.property.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class EditorState {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private Project project;
    private EditorScene scene;
    private Path sceneFile;

    private final IntegerProperty selectedEntity = new SimpleIntegerProperty(-1);
    private final ObservableList<Integer> selectedEntities = FXCollections.observableArrayList();
    private final BooleanProperty previewRunning = new SimpleBooleanProperty(false);
    private final BooleanProperty sceneDirty = new SimpleBooleanProperty(false);
    private final ObservableList<String> logMessages = FXCollections.observableArrayList();

    private String clipboardComponentName;
    private JsonObject clipboardComponentData;

    public Project project() { return project; }
    public void setProject(Project project) { this.project = project; }

    public EditorScene scene() { return scene; }
    public void setScene(EditorScene scene) { this.scene = scene; }

    public Path sceneFile() { return sceneFile; }
    public void setSceneFile(Path sceneFile) { this.sceneFile = sceneFile; }

    public IntegerProperty selectedEntityProperty() { return selectedEntity; }
    public int selectedEntity() { return selectedEntity.get(); }

    public void selectEntity(int index) {
        selectedEntities.setAll(index >= 0 ? List.of(index) : List.of());
        selectedEntity.set(index);
    }

    public ObservableList<Integer> selectedEntities() { return selectedEntities; }

    public void selectEntities(List<Integer> indices) {
        selectedEntities.setAll(indices);
        selectedEntity.set(indices.isEmpty() ? -1 : indices.get(0));
    }

    public BooleanProperty previewRunningProperty() { return previewRunning; }
    public boolean isPreviewRunning() { return previewRunning.get(); }
    public void setPreviewRunning(boolean running) { previewRunning.set(running); }

    public BooleanProperty sceneDirtyProperty() { return sceneDirty; }
    public void markDirty() { sceneDirty.set(true); }
    public void markClean() { sceneDirty.set(false); }

    public ObservableList<String> logMessages() { return logMessages; }

    public void log(String message) {
        String timestamped = "[" + LocalTime.now().format(TIME_FMT) + "] " + message;
        logMessages.add(timestamped);
    }

    public String clipboardComponentName() { return clipboardComponentName; }
    public JsonObject clipboardComponentData() { return clipboardComponentData; }

    public void copyComponent(String name, JsonObject data) {
        this.clipboardComponentName = name;
        this.clipboardComponentData = data.deepCopy();
    }

    public boolean hasClipboardComponent() {
        return clipboardComponentName != null && clipboardComponentData != null;
    }
}

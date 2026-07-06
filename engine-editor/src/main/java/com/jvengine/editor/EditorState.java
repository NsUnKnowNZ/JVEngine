package com.jvengine.editor;

import com.jvengine.core.project.Project;
import javafx.beans.property.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public final class EditorState {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private Project project;
    private EditorScene scene;
    private Path sceneFile;

    private final IntegerProperty selectedEntity = new SimpleIntegerProperty(-1);
    private final BooleanProperty previewRunning = new SimpleBooleanProperty(false);
    private final BooleanProperty sceneDirty = new SimpleBooleanProperty(false);
    private final ObservableList<String> logMessages = FXCollections.observableArrayList();

    public Project project() { return project; }
    public void setProject(Project project) { this.project = project; }

    public EditorScene scene() { return scene; }
    public void setScene(EditorScene scene) { this.scene = scene; }

    public Path sceneFile() { return sceneFile; }
    public void setSceneFile(Path sceneFile) { this.sceneFile = sceneFile; }

    public IntegerProperty selectedEntityProperty() { return selectedEntity; }
    public int selectedEntity() { return selectedEntity.get(); }
    public void selectEntity(int index) { selectedEntity.set(index); }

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
}

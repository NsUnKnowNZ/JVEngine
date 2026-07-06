package com.jvengine.editor.componenteditors;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.jvengine.editor.EditorScene;
import com.jvengine.editor.EditorState;
import javafx.geometry.Insets;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

public final class TransformEditor extends ComponentEditorBase {

    public TransformEditor(EditorState state, Runnable onSceneChanged,
                           Consumer<String> recordUndo, Runnable refreshInspector) {
        super(state, onSceneChanged, recordUndo, refreshInspector);
    }

    @Override
    public String componentName() { return "Transform"; }

    @Override
    public TitledPane createUI(JsonObject transform, EditorScene.EntityData entity) {
        VBox section = new VBox(6);
        section.setPadding(new Insets(4));

        JsonArray pos = transform.getAsJsonArray("position");
        JsonArray rot = transform.getAsJsonArray("rotation");
        JsonArray scl = transform.getAsJsonArray("scale");

        section.getChildren().add(createCopyPasteButtons(transform));
        section.getChildren().add(createVec3Editor("Position", pos));
        section.getChildren().add(createVec4Editor("Rotation", rot));
        section.getChildren().add(createVec3Editor("Scale", scl));

        TitledPane pane = new TitledPane("Transform", section);
        pane.setExpanded(true);
        return pane;
    }
}

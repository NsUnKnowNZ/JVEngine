package com.jvengine.editor.componenteditors;

import com.google.gson.JsonObject;
import com.jvengine.editor.EditorScene;
import com.jvengine.editor.EditorState;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

public final class SceneTransitionEditor extends ComponentEditorBase {

    public SceneTransitionEditor(EditorState state, Runnable onSceneChanged,
                                 Consumer<String> recordUndo, Runnable refreshInspector) {
        super(state, onSceneChanged, recordUndo, refreshInspector);
    }

    @Override
    public String componentName() { return "SceneTransition"; }

    @Override
    public TitledPane createUI(JsonObject data, EditorScene.EntityData entity) {
        VBox section = new VBox(6);
        section.setPadding(new Insets(4));

        section.getChildren().add(createCopyPasteButtons(data));

        TextField targetField = new TextField(
                data.has("targetSceneId") ? data.get("targetSceneId").getAsString() : "");
        targetField.setPromptText("Target Scene ID (UUID)");
        targetField.setMaxWidth(Double.MAX_VALUE);
        targetField.focusedProperty().addListener((obs, w, f) -> {
            if (!f) {
                data.addProperty("targetSceneId", targetField.getText());
                state.markDirty();
            }
        });

        ComboBox<String> modeCombo = new ComboBox<>();
        modeCombo.getItems().addAll(
                "ON_TRIGGER_ENTER", "ON_TRIGGER_EXIT",
                "ON_COLLISION_ENTER", "ON_COLLISION_EXIT");
        modeCombo.setValue(data.has("triggerMode")
                ? data.get("triggerMode").getAsString() : "ON_TRIGGER_ENTER");
        modeCombo.setMaxWidth(Double.MAX_VALUE);
        modeCombo.setOnAction(e -> {
            data.addProperty("triggerMode", modeCombo.getValue());
            state.markDirty();
        });

        section.getChildren().addAll(
                labeledField("Target Scene", targetField),
                labeledField("Trigger", modeCombo),
                createRemoveButton(entity)
        );

        TitledPane pane = new TitledPane("Scene Transition", section);
        pane.setExpanded(true);
        return pane;
    }
}

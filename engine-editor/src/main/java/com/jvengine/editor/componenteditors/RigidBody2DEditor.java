package com.jvengine.editor.componenteditors;

import com.google.gson.JsonObject;
import com.jvengine.editor.EditorScene;
import com.jvengine.editor.EditorState;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

public final class RigidBody2DEditor extends ComponentEditorBase {

    public RigidBody2DEditor(EditorState state, Runnable onSceneChanged,
                             Consumer<String> recordUndo, Runnable refreshInspector) {
        super(state, onSceneChanged, recordUndo, refreshInspector);
    }

    @Override
    public String componentName() { return "RigidBody2D"; }

    @Override
    public TitledPane createUI(JsonObject rb, EditorScene.EntityData entity) {
        VBox section = new VBox(6);
        section.setPadding(new Insets(4));

        section.getChildren().add(createCopyPasteButtons(rb));

        TextField gravField = new TextField(formatFloat(
                rb.has("gravityScale") ? rb.get("gravityScale").getAsFloat() : 1f));
        gravField.setPrefWidth(60);
        gravField.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            if (!isFocused) {
                try {
                    rb.addProperty("gravityScale", Float.parseFloat(gravField.getText()));
                    state.markDirty();
                } catch (NumberFormatException ex) {
                    gravField.setText(formatFloat(rb.get("gravityScale").getAsFloat()));
                }
            }
        });

        CheckBox kinematicBox = new CheckBox("Kinematic");
        kinematicBox.setSelected(rb.has("kinematic") && rb.get("kinematic").getAsBoolean());
        kinematicBox.setOnAction(e -> {
            rb.addProperty("kinematic", kinematicBox.isSelected());
            state.markDirty();
        });

        section.getChildren().addAll(
                labeledField("Gravity", gravField),
                kinematicBox,
                createRemoveButton(entity)
        );

        TitledPane pane = new TitledPane("RigidBody2D", section);
        pane.setExpanded(true);
        return pane;
    }
}

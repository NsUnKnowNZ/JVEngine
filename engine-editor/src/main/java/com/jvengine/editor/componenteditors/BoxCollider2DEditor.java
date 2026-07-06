package com.jvengine.editor.componenteditors;

import com.google.gson.JsonObject;
import com.jvengine.editor.EditorScene;
import com.jvengine.editor.EditorState;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

public final class BoxCollider2DEditor extends ComponentEditorBase {

    public BoxCollider2DEditor(EditorState state, Runnable onSceneChanged,
                               Consumer<String> recordUndo, Runnable refreshInspector) {
        super(state, onSceneChanged, recordUndo, refreshInspector);
    }

    @Override
    public String componentName() { return "BoxCollider2D"; }

    @Override
    public TitledPane createUI(JsonObject bc, EditorScene.EntityData entity) {
        VBox section = new VBox(6);
        section.setPadding(new Insets(4));

        section.getChildren().add(createCopyPasteButtons(bc));

        TextField hwField = new TextField(formatFloat(
                bc.has("halfWidth") ? bc.get("halfWidth").getAsFloat() : 0.5f));
        hwField.setPrefWidth(60);
        hwField.focusedProperty().addListener((obs, w, f) -> {
            if (!f) {
                try {
                    bc.addProperty("halfWidth", Float.parseFloat(hwField.getText()));
                    state.markDirty();
                } catch (NumberFormatException ex) {
                    hwField.setText(formatFloat(bc.get("halfWidth").getAsFloat()));
                }
            }
        });

        TextField hhField = new TextField(formatFloat(
                bc.has("halfHeight") ? bc.get("halfHeight").getAsFloat() : 0.5f));
        hhField.setPrefWidth(60);
        hhField.focusedProperty().addListener((obs, w, f) -> {
            if (!f) {
                try {
                    bc.addProperty("halfHeight", Float.parseFloat(hhField.getText()));
                    state.markDirty();
                } catch (NumberFormatException ex) {
                    hhField.setText(formatFloat(bc.get("halfHeight").getAsFloat()));
                }
            }
        });

        CheckBox triggerBox = new CheckBox("Trigger");
        triggerBox.setSelected(bc.has("trigger") && bc.get("trigger").getAsBoolean());
        triggerBox.setOnAction(e -> {
            bc.addProperty("trigger", triggerBox.isSelected());
            state.markDirty();
        });

        section.getChildren().addAll(
                labeledField("Half W", hwField),
                labeledField("Half H", hhField),
                triggerBox,
                createRemoveButton(entity)
        );

        TitledPane pane = new TitledPane("BoxCollider2D", section);
        pane.setExpanded(true);
        return pane;
    }
}

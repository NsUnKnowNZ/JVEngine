package com.jvengine.editor.componenteditors;

import com.google.gson.JsonObject;
import com.jvengine.editor.EditorScene;
import com.jvengine.editor.EditorState;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

public final class UIButtonEditor extends ComponentEditorBase {

    public UIButtonEditor(EditorState state, Runnable onSceneChanged,
                          Consumer<String> recordUndo, Runnable refreshInspector) {
        super(state, onSceneChanged, recordUndo, refreshInspector);
    }

    @Override
    public String componentName() { return "UIButton"; }

    @Override
    public TitledPane createUI(JsonObject ui, EditorScene.EntityData entity) {
        VBox section = new VBox(6);
        section.setPadding(new Insets(4));

        section.getChildren().add(createCopyPasteButtons(ui));

        TextField labelField = new TextField(ui.has("label") ? ui.get("label").getAsString() : "");
        labelField.setPromptText("Button label");
        labelField.setMaxWidth(Double.MAX_VALUE);
        labelField.focusedProperty().addListener((obs, w, f) -> {
            if (!f) { ui.addProperty("label", labelField.getText()); state.markDirty(); }
        });

        section.getChildren().addAll(
                labeledField("Label", labelField),
                createFloatRow("X", ui, "x"),
                createFloatRow("Y", ui, "y"),
                createFloatRow("Width", ui, "width"),
                createFloatRow("Height", ui, "height"),
                createRemoveButton(entity)
        );

        TitledPane pane = new TitledPane("UIButton", section);
        pane.setExpanded(true);
        return pane;
    }
}

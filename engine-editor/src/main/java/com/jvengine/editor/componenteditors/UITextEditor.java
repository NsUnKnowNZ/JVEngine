package com.jvengine.editor.componenteditors;

import com.google.gson.JsonObject;
import com.jvengine.editor.EditorScene;
import com.jvengine.editor.EditorState;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

public final class UITextEditor extends ComponentEditorBase {

    public UITextEditor(EditorState state, Runnable onSceneChanged,
                        Consumer<String> recordUndo, Runnable refreshInspector) {
        super(state, onSceneChanged, recordUndo, refreshInspector);
    }

    @Override
    public String componentName() { return "UIText"; }

    @Override
    public TitledPane createUI(JsonObject ui, EditorScene.EntityData entity) {
        VBox section = new VBox(6);
        section.setPadding(new Insets(4));

        section.getChildren().add(createCopyPasteButtons(ui));

        TextField textField = new TextField(ui.has("text") ? ui.get("text").getAsString() : "");
        textField.setPromptText("Text content");
        textField.setMaxWidth(Double.MAX_VALUE);
        textField.focusedProperty().addListener((obs, w, f) -> {
            if (!f) { ui.addProperty("text", textField.getText()); state.markDirty(); }
        });

        section.getChildren().addAll(
                labeledField("Text", textField),
                createFloatRow("X", ui, "x"),
                createFloatRow("Y", ui, "y"),
                createFloatRow("Size", ui, "fontSize"),
                createRemoveButton(entity)
        );

        TitledPane pane = new TitledPane("UIText", section);
        pane.setExpanded(true);
        return pane;
    }
}

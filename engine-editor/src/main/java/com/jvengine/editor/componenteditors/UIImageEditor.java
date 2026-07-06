package com.jvengine.editor.componenteditors;

import com.google.gson.JsonObject;
import com.jvengine.editor.EditorScene;
import com.jvengine.editor.EditorState;
import javafx.geometry.Insets;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

public final class UIImageEditor extends ComponentEditorBase {

    public UIImageEditor(EditorState state, Runnable onSceneChanged,
                         Consumer<String> recordUndo, Runnable refreshInspector) {
        super(state, onSceneChanged, recordUndo, refreshInspector);
    }

    @Override
    public String componentName() { return "UIImage"; }

    @Override
    public TitledPane createUI(JsonObject ui, EditorScene.EntityData entity) {
        VBox section = new VBox(6);
        section.setPadding(new Insets(4));

        section.getChildren().add(createCopyPasteButtons(ui));
        section.getChildren().addAll(
                createFloatRow("X", ui, "x"),
                createFloatRow("Y", ui, "y"),
                createFloatRow("Width", ui, "width"),
                createFloatRow("Height", ui, "height"),
                createRemoveButton(entity)
        );

        TitledPane pane = new TitledPane("UIImage", section);
        pane.setExpanded(true);
        return pane;
    }
}

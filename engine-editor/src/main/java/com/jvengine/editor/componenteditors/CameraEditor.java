package com.jvengine.editor.componenteditors;

import com.google.gson.JsonObject;
import com.jvengine.editor.EditorScene;
import com.jvengine.editor.EditorState;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

public final class CameraEditor extends ComponentEditorBase {

    public CameraEditor(EditorState state, Runnable onSceneChanged,
                        Consumer<String> recordUndo, Runnable refreshInspector) {
        super(state, onSceneChanged, recordUndo, refreshInspector);
    }

    @Override
    public String componentName() { return "Camera"; }

    @Override
    public TitledPane createUI(JsonObject camera, EditorScene.EntityData entity) {
        VBox section = new VBox(6);
        section.setPadding(new Insets(4));

        section.getChildren().add(createCopyPasteButtons(camera));

        ComboBox<String> modeCombo = new ComboBox<>();
        modeCombo.getItems().addAll("PERSPECTIVE", "ORTHOGRAPHIC");
        modeCombo.setValue(camera.has("mode") ? camera.get("mode").getAsString() : "PERSPECTIVE");
        modeCombo.setMaxWidth(Double.MAX_VALUE);
        modeCombo.setOnAction(e -> {
            camera.addProperty("mode", modeCombo.getValue());
            state.markDirty();
            onSceneChanged.run();
        });

        section.getChildren().add(labeledField("Mode", modeCombo));
        section.getChildren().add(createFloatRow("FOV", camera, "fov"));
        section.getChildren().add(createFloatRow("Ortho Size", camera, "orthoSize"));
        section.getChildren().add(createFloatRow("Near", camera, "near"));
        section.getChildren().add(createFloatRow("Far", camera, "far"));
        section.getChildren().add(createFloatRow("Yaw", camera, "yaw"));
        section.getChildren().add(createFloatRow("Pitch", camera, "pitch"));

        section.getChildren().add(createRemoveButton(entity));

        TitledPane pane = new TitledPane("Camera", section);
        pane.setExpanded(true);
        return pane;
    }
}

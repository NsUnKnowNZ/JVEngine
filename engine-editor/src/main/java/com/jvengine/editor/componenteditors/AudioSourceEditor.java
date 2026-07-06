package com.jvengine.editor.componenteditors;

import com.google.gson.JsonObject;
import com.jvengine.editor.EditorScene;
import com.jvengine.editor.EditorState;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

public final class AudioSourceEditor extends ComponentEditorBase {

    public AudioSourceEditor(EditorState state, Runnable onSceneChanged,
                             Consumer<String> recordUndo, Runnable refreshInspector) {
        super(state, onSceneChanged, recordUndo, refreshInspector);
    }

    @Override
    public String componentName() { return "AudioSource"; }

    @Override
    public TitledPane createUI(JsonObject audio, EditorScene.EntityData entity) {
        VBox section = new VBox(6);
        section.setPadding(new Insets(4));

        section.getChildren().add(createCopyPasteButtons(audio));

        TextField clipField = new TextField(audio.has("clip") ? audio.get("clip").getAsString() : "");
        clipField.setPromptText("Clip name");
        clipField.setMaxWidth(Double.MAX_VALUE);
        clipField.focusedProperty().addListener((obs, w, f) -> {
            if (!f) { audio.addProperty("clip", clipField.getText()); state.markDirty(); }
        });

        TextField volField = new TextField(formatFloat(
                audio.has("volume") ? audio.get("volume").getAsFloat() : 1f));
        volField.setPrefWidth(60);
        volField.focusedProperty().addListener((obs, w, f) -> {
            if (!f) {
                try {
                    audio.addProperty("volume", Float.parseFloat(volField.getText()));
                    state.markDirty();
                } catch (NumberFormatException ex) {
                    volField.setText(formatFloat(audio.get("volume").getAsFloat()));
                }
            }
        });

        CheckBox loopBox = new CheckBox("Loop");
        loopBox.setSelected(audio.has("loop") && audio.get("loop").getAsBoolean());
        loopBox.setOnAction(e -> { audio.addProperty("loop", loopBox.isSelected()); state.markDirty(); });

        CheckBox playOnStartBox = new CheckBox("Play on Start");
        playOnStartBox.setSelected(audio.has("playOnStart") && audio.get("playOnStart").getAsBoolean());
        playOnStartBox.setOnAction(e -> { audio.addProperty("playOnStart", playOnStartBox.isSelected()); state.markDirty(); });

        section.getChildren().addAll(
                labeledField("Clip", clipField),
                labeledField("Volume", volField),
                loopBox, playOnStartBox,
                createRemoveButton(entity)
        );

        TitledPane pane = new TitledPane("AudioSource", section);
        pane.setExpanded(true);
        return pane;
    }
}

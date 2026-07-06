package com.jvengine.editor.componenteditors;

import com.google.gson.JsonObject;
import com.jvengine.editor.EditorScene;
import com.jvengine.editor.EditorState;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

public final class ParticleEmitterEditor extends ComponentEditorBase {

    public ParticleEmitterEditor(EditorState state, Runnable onSceneChanged,
                                 Consumer<String> recordUndo, Runnable refreshInspector) {
        super(state, onSceneChanged, recordUndo, refreshInspector);
    }

    @Override
    public String componentName() { return "ParticleEmitter"; }

    @Override
    public TitledPane createUI(JsonObject pe, EditorScene.EntityData entity) {
        VBox section = new VBox(6);
        section.setPadding(new Insets(4));

        section.getChildren().add(createCopyPasteButtons(pe));

        TextField rateField = new TextField(formatFloat(
                pe.has("emissionRate") ? pe.get("emissionRate").getAsFloat() : 10f));
        rateField.setPrefWidth(60);
        rateField.focusedProperty().addListener((obs, w, f) -> {
            if (!f) {
                try {
                    pe.addProperty("emissionRate", Float.parseFloat(rateField.getText()));
                    state.markDirty();
                } catch (NumberFormatException ex) {
                    rateField.setText(formatFloat(pe.get("emissionRate").getAsFloat()));
                }
            }
        });

        TextField maxField = new TextField(String.valueOf(
                pe.has("maxParticles") ? pe.get("maxParticles").getAsInt() : 100));
        maxField.setPrefWidth(60);
        maxField.focusedProperty().addListener((obs, w, f) -> {
            if (!f) {
                try {
                    pe.addProperty("maxParticles", Integer.parseInt(maxField.getText()));
                    state.markDirty();
                } catch (NumberFormatException ex) {
                    maxField.setText(String.valueOf(pe.get("maxParticles").getAsInt()));
                }
            }
        });

        TextField gravField = new TextField(formatFloat(
                pe.has("gravityModifier") ? pe.get("gravityModifier").getAsFloat() : 0f));
        gravField.setPrefWidth(60);
        gravField.focusedProperty().addListener((obs, w, f) -> {
            if (!f) {
                try {
                    pe.addProperty("gravityModifier", Float.parseFloat(gravField.getText()));
                    state.markDirty();
                } catch (NumberFormatException ex) {
                    gravField.setText(formatFloat(pe.get("gravityModifier").getAsFloat()));
                }
            }
        });

        section.getChildren().addAll(
                labeledField("Rate", rateField),
                labeledField("Max", maxField),
                labeledField("Gravity", gravField),
                createRemoveButton(entity)
        );

        TitledPane pane = new TitledPane("ParticleEmitter", section);
        pane.setExpanded(true);
        return pane;
    }
}

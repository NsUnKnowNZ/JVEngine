package com.jvengine.editor.componenteditors;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.jvengine.editor.EditorScene;
import com.jvengine.editor.EditorState;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

public final class SpriteAnimationEditor extends ComponentEditorBase {

    public SpriteAnimationEditor(EditorState state, Runnable onSceneChanged,
                                 Consumer<String> recordUndo, Runnable refreshInspector) {
        super(state, onSceneChanged, recordUndo, refreshInspector);
    }

    @Override
    public String componentName() { return "SpriteAnimation"; }

    @Override
    public TitledPane createUI(JsonObject spriteAnim, EditorScene.EntityData entity) {
        VBox section = new VBox(6);
        section.setPadding(new Insets(4));

        section.getChildren().add(createCopyPasteButtons(spriteAnim));

        TextField durationField = new TextField(
                formatFloat(spriteAnim.has("frameDuration")
                        ? spriteAnim.get("frameDuration").getAsFloat() : 0.1f));
        durationField.setPrefWidth(60);
        durationField.focusedProperty().addListener((obs, w, f) -> {
            if (!f) {
                try {
                    spriteAnim.addProperty("frameDuration",
                            Float.parseFloat(durationField.getText()));
                    state.markDirty();
                } catch (NumberFormatException ex) {
                    durationField.setText(formatFloat(
                            spriteAnim.get("frameDuration").getAsFloat()));
                }
            }
        });
        section.getChildren().add(labeledField("Frame Time", durationField));

        CheckBox loopBox = new CheckBox("Loop");
        loopBox.setSelected(!spriteAnim.has("loop") || spriteAnim.get("loop").getAsBoolean());
        loopBox.setOnAction(e -> {
            spriteAnim.addProperty("loop", loopBox.isSelected());
            state.markDirty();
        });
        section.getChildren().add(loopBox);

        section.getChildren().add(new Separator());

        JsonArray frames = spriteAnim.has("frames")
                ? spriteAnim.getAsJsonArray("frames") : new JsonArray();
        if (!spriteAnim.has("frames")) spriteAnim.add("frames", frames);

        Label framesHeader = new Label("Frames (" + frames.size() + ")");
        framesHeader.setStyle("-fx-font-weight: bold;");
        section.getChildren().add(framesHeader);

        for (int i = 0; i < frames.size(); i++) {
            final int frameIndex = i;
            JsonObject frame = frames.get(i).getAsJsonObject();

            VBox frameBox = new VBox(2);
            frameBox.setStyle("-fx-border-color: #444; -fx-border-radius: 3; -fx-padding: 4;");

            Label frameLabel = new Label("Frame " + (i + 1));
            frameLabel.setStyle("-fx-font-size: 11; -fx-text-fill: #8ac;");

            Button removeFrame = new Button("x");
            removeFrame.setStyle("-fx-padding: 0 4; -fx-font-size: 10;");
            removeFrame.setOnAction(e -> {
                recordUndo.accept("Remove Sprite Frame");
                frames.remove(frameIndex);
                state.markDirty();
                refreshInspector.run();
                onSceneChanged.run();
            });

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            HBox frameHeader = new HBox(4, frameLabel, spacer, removeFrame);
            frameBox.getChildren().add(frameHeader);

            frameBox.getChildren().add(createFloatRow("U", frame, "uvX"));
            frameBox.getChildren().add(createFloatRow("V", frame, "uvY"));
            frameBox.getChildren().add(createFloatRow("W", frame, "uvW"));
            frameBox.getChildren().add(createFloatRow("H", frame, "uvH"));

            section.getChildren().add(frameBox);
        }

        Button addFrame = new Button("+ Add Frame");
        addFrame.setMaxWidth(Double.MAX_VALUE);
        addFrame.setOnAction(e -> {
            recordUndo.accept("Add Sprite Frame");
            JsonObject frame = new JsonObject();
            frame.addProperty("uvX", 0f);
            frame.addProperty("uvY", 0f);
            frame.addProperty("uvW", 1f);
            frame.addProperty("uvH", 1f);
            frames.add(frame);
            state.markDirty();
            refreshInspector.run();
            onSceneChanged.run();
        });
        section.getChildren().add(addFrame);

        section.getChildren().add(new Separator());

        Label stripLabel = new Label("Frame Strip Helper");
        stripLabel.setStyle("-fx-font-size: 11; -fx-text-fill: #888;");
        section.getChildren().add(stripLabel);

        TextField countField = new TextField("4");
        countField.setPrefWidth(40);
        TextField widthField = new TextField("0.25");
        widthField.setPrefWidth(55);
        TextField heightField = new TextField("1.0");
        heightField.setPrefWidth(55);

        Button generateStrip = new Button("Generate");
        generateStrip.setOnAction(e -> {
            try {
                int count = Integer.parseInt(countField.getText());
                float fw = Float.parseFloat(widthField.getText());
                float fh = Float.parseFloat(heightField.getText());
                recordUndo.accept("Generate Frame Strip");
                for (int i = 0; i < count; i++) {
                    JsonObject frame = new JsonObject();
                    frame.addProperty("uvX", i * fw);
                    frame.addProperty("uvY", 0f);
                    frame.addProperty("uvW", fw);
                    frame.addProperty("uvH", fh);
                    frames.add(frame);
                }
                state.markDirty();
                refreshInspector.run();
                onSceneChanged.run();
            } catch (NumberFormatException ignored) {}
        });

        HBox stripRow = new HBox(4,
                new Label("#"), countField,
                new Label("W"), widthField,
                new Label("H"), heightField,
                generateStrip);
        section.getChildren().add(stripRow);

        section.getChildren().add(new Separator());
        section.getChildren().add(createRemoveButton(entity));

        TitledPane pane = new TitledPane("Sprite Animation", section);
        pane.setExpanded(true);
        return pane;
    }
}

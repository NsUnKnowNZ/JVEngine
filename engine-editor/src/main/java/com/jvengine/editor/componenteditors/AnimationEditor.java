package com.jvengine.editor.componenteditors;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.jvengine.editor.EditorScene;
import com.jvengine.editor.EditorState;
import javafx.geometry.Insets;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class AnimationEditor extends ComponentEditorBase {

    private static final List<String> ANIM_PROPERTIES = List.of(
            "POSITION_X", "POSITION_Y", "POSITION_Z",
            "SCALE_X", "SCALE_Y", "SCALE_Z",
            "ROTATION_X", "ROTATION_Y", "ROTATION_Z", "ROTATION_W");

    private final Supplier<javafx.stage.Window> windowSupplier;

    public AnimationEditor(EditorState state, Runnable onSceneChanged,
                           Consumer<String> recordUndo, Runnable refreshInspector,
                           Supplier<javafx.stage.Window> windowSupplier) {
        super(state, onSceneChanged, recordUndo, refreshInspector);
        this.windowSupplier = windowSupplier;
    }

    @Override
    public String componentName() { return "Animation"; }

    @Override
    public TitledPane createUI(JsonObject anim, EditorScene.EntityData entity) {
        VBox section = new VBox(6);
        section.setPadding(new Insets(4));

        section.getChildren().add(createCopyPasteButtons(anim));

        if (!anim.has("clip")) {
            JsonObject clip = new JsonObject();
            clip.addProperty("name", "clip");
            clip.add("tracks", new JsonArray());
            anim.add("clip", clip);
        }
        JsonObject clip = anim.getAsJsonObject("clip");

        ComboBox<String> clipCombo = new ComboBox<>();
        clipCombo.setEditable(true);
        clipCombo.setMaxWidth(Double.MAX_VALUE);
        String currentClipName = clip.has("name") ? clip.get("name").getAsString() : "clip";
        List<String> availableClips = listAnimationClips();
        clipCombo.getItems().add(currentClipName);
        for (String c : availableClips) {
            if (!c.equals(currentClipName)) clipCombo.getItems().add(c);
        }
        clipCombo.setValue(currentClipName);
        clipCombo.setOnAction(e -> {
            String selected = clipCombo.getValue();
            if (selected == null || selected.equals(currentClipName)) return;
            JsonObject loaded = loadAnimationClip(selected);
            if (loaded != null) {
                recordUndo.accept("Load Clip: " + selected);
                anim.add("clip", loaded);
                state.markDirty();
                refreshInspector.run();
                onSceneChanged.run();
            } else {
                clip.addProperty("name", selected);
                state.markDirty();
            }
        });

        Button importBtn = new Button("Import...");
        importBtn.setOnAction(e -> importClip(anim));

        Button exportBtn = new Button("Export");
        exportBtn.setOnAction(e -> exportClip(clip));

        HBox clipRow = new HBox(4, clipCombo, importBtn, exportBtn);
        HBox.setHgrow(clipCombo, Priority.ALWAYS);
        section.getChildren().add(labeledField("Clip", clipRow));

        Label durationLabel = new Label(String.format("%.2fs", computeClipDuration(clip)));
        section.getChildren().add(labeledField("Duration", durationLabel));

        TextField speedField = new TextField(
                formatFloat(anim.has("speed") ? anim.get("speed").getAsFloat() : 1f));
        speedField.setPrefWidth(60);
        speedField.focusedProperty().addListener((obs, w, f) -> {
            if (!f) {
                try {
                    anim.addProperty("speed", Float.parseFloat(speedField.getText()));
                    state.markDirty();
                } catch (NumberFormatException ex) {
                    speedField.setText(formatFloat(anim.get("speed").getAsFloat()));
                }
            }
        });
        section.getChildren().add(labeledField("Speed", speedField));

        CheckBox loopBox = new CheckBox("Loop");
        loopBox.setSelected(!anim.has("loop") || anim.get("loop").getAsBoolean());
        loopBox.setOnAction(e -> { anim.addProperty("loop", loopBox.isSelected()); state.markDirty(); });

        CheckBox pingPongBox = new CheckBox("Ping Pong");
        pingPongBox.setSelected(anim.has("pingPong") && anim.get("pingPong").getAsBoolean());
        pingPongBox.setOnAction(e -> { anim.addProperty("pingPong", pingPongBox.isSelected()); state.markDirty(); });

        HBox flagsRow = new HBox(12, loopBox, pingPongBox);
        section.getChildren().add(flagsRow);

        section.getChildren().add(new Separator());

        Label tracksHeader = new Label("Tracks");
        tracksHeader.setStyle("-fx-font-weight: bold;");
        section.getChildren().add(tracksHeader);

        JsonArray tracks = clip.has("tracks") ? clip.getAsJsonArray("tracks") : new JsonArray();
        if (!clip.has("tracks")) clip.add("tracks", tracks);

        for (int i = 0; i < tracks.size(); i++) {
            JsonObject track = tracks.get(i).getAsJsonObject();
            section.getChildren().add(createTrackEditor(track, tracks, i, clip, durationLabel));
        }

        ComboBox<String> propCombo = new ComboBox<>();
        propCombo.getItems().addAll(ANIM_PROPERTIES);
        propCombo.setValue("POSITION_Y");
        propCombo.setMaxWidth(Double.MAX_VALUE);

        Button addTrackBtn = new Button("+ Add Track");
        addTrackBtn.setOnAction(e -> {
            recordUndo.accept("Add Animation Track");
            JsonObject newTrack = new JsonObject();
            newTrack.addProperty("property", propCombo.getValue());
            newTrack.addProperty("interpolation", "LINEAR");
            newTrack.add("keyframes", new JsonArray());
            tracks.add(newTrack);
            state.markDirty();
            refreshInspector.run();
            onSceneChanged.run();
        });

        HBox addTrackRow = new HBox(6, propCombo, addTrackBtn);
        HBox.setHgrow(propCombo, Priority.ALWAYS);
        section.getChildren().add(addTrackRow);

        section.getChildren().add(new Separator());
        section.getChildren().add(createRemoveButton(entity));

        TitledPane pane = new TitledPane("Animation", section);
        pane.setExpanded(true);
        return pane;
    }

    private VBox createTrackEditor(JsonObject track, JsonArray tracks, int trackIndex,
                                   JsonObject clip, Label durationLabel) {
        VBox trackBox = new VBox(4);
        trackBox.setStyle("-fx-border-color: #444; -fx-border-radius: 4; -fx-padding: 6;");

        String property = track.get("property").getAsString();
        String interpolation = track.has("interpolation")
                ? track.get("interpolation").getAsString() : "LINEAR";

        Label propLabel = new Label(property);
        propLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #8ac;");

        ComboBox<String> interpCombo = new ComboBox<>();
        interpCombo.getItems().addAll("LINEAR", "STEP", "SMOOTH");
        interpCombo.setValue(interpolation);
        interpCombo.setPrefWidth(90);
        interpCombo.setOnAction(e -> {
            track.addProperty("interpolation", interpCombo.getValue());
            state.markDirty();
        });

        Button removeTrack = new Button("x");
        removeTrack.setStyle("-fx-background-color: #633; -fx-text-fill: white; -fx-padding: 1 6;");
        removeTrack.setOnAction(e -> {
            recordUndo.accept("Remove Animation Track");
            tracks.remove(trackIndex);
            updateClipDuration(clip);
            durationLabel.setText(String.format("%.2fs", computeClipDuration(clip)));
            state.markDirty();
            refreshInspector.run();
            onSceneChanged.run();
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox headerRow = new HBox(6, propLabel, spacer, interpCombo, removeTrack);
        trackBox.getChildren().add(headerRow);

        JsonArray keyframes = track.has("keyframes")
                ? track.getAsJsonArray("keyframes") : new JsonArray();
        if (!track.has("keyframes")) track.add("keyframes", keyframes);

        float timelineEnd = Math.max(computeClipDuration(clip), 1f);

        Canvas timeline = new Canvas(230, 32);
        drawTimeline(timeline, keyframes, timelineEnd);

        timeline.setOnMouseClicked(me -> {
            double x = me.getX();
            float time = Math.round((float) (x / timeline.getWidth()) * timelineEnd * 100f) / 100f;
            recordUndo.accept("Add Keyframe");
            JsonObject kf = new JsonObject();
            kf.addProperty("time", time);
            kf.addProperty("value", 0f);
            keyframes.add(kf);
            sortKeyframes(keyframes);
            updateClipDuration(clip);
            durationLabel.setText(String.format("%.2fs", computeClipDuration(clip)));
            state.markDirty();
            refreshInspector.run();
            onSceneChanged.run();
        });
        trackBox.getChildren().add(timeline);

        for (int k = 0; k < keyframes.size(); k++) {
            final int kfIndex = k;
            JsonObject kf = keyframes.get(k).getAsJsonObject();

            TextField timeField = new TextField(formatFloat(kf.get("time").getAsFloat()));
            timeField.setPrefWidth(55);
            timeField.focusedProperty().addListener((obs, w, f) -> {
                if (!f) {
                    try {
                        kf.addProperty("time", Float.parseFloat(timeField.getText()));
                        sortKeyframes(keyframes);
                        updateClipDuration(clip);
                        durationLabel.setText(String.format("%.2fs", computeClipDuration(clip)));
                        state.markDirty();
                        drawTimeline(timeline, keyframes, Math.max(computeClipDuration(clip), 1f));
                    } catch (NumberFormatException ex) {
                        timeField.setText(formatFloat(kf.get("time").getAsFloat()));
                    }
                }
            });

            TextField valueField = new TextField(formatFloat(kf.get("value").getAsFloat()));
            valueField.setPrefWidth(55);
            valueField.focusedProperty().addListener((obs, w, f) -> {
                if (!f) {
                    try {
                        kf.addProperty("value", Float.parseFloat(valueField.getText()));
                        state.markDirty();
                    } catch (NumberFormatException ex) {
                        valueField.setText(formatFloat(kf.get("value").getAsFloat()));
                    }
                }
            });

            Button removeKf = new Button("x");
            removeKf.setStyle("-fx-padding: 0 4; -fx-font-size: 10;");
            removeKf.setOnAction(e -> {
                recordUndo.accept("Remove Keyframe");
                keyframes.remove(kfIndex);
                updateClipDuration(clip);
                durationLabel.setText(String.format("%.2fs", computeClipDuration(clip)));
                state.markDirty();
                refreshInspector.run();
                onSceneChanged.run();
            });

            HBox kfRow = new HBox(4,
                    new Label("t:"), timeField,
                    new Label("v:"), valueField,
                    removeKf);
            trackBox.getChildren().add(kfRow);
        }

        Button addKf = new Button("+ Keyframe");
        addKf.setMaxWidth(Double.MAX_VALUE);
        addKf.setOnAction(e -> {
            recordUndo.accept("Add Keyframe");
            float nextTime = keyframes.isEmpty() ? 0f
                    : keyframes.get(keyframes.size() - 1).getAsJsonObject()
                    .get("time").getAsFloat() + 0.5f;
            JsonObject kf = new JsonObject();
            kf.addProperty("time", nextTime);
            kf.addProperty("value", 0f);
            keyframes.add(kf);
            updateClipDuration(clip);
            durationLabel.setText(String.format("%.2fs", computeClipDuration(clip)));
            state.markDirty();
            refreshInspector.run();
            onSceneChanged.run();
        });
        trackBox.getChildren().add(addKf);

        return trackBox;
    }

    private void drawTimeline(Canvas canvas, JsonArray keyframes, float timelineEnd) {
        GraphicsContext gc = canvas.getGraphicsContext2D();
        double w = canvas.getWidth();
        double h = canvas.getHeight();

        gc.setFill(Color.web("#2a2a2a"));
        gc.fillRoundRect(0, 0, w, h, 6, 6);

        gc.setStroke(Color.web("#3a3a3a"));
        gc.setLineWidth(1);
        int gridLines = Math.max(4, (int) (timelineEnd * 4));
        for (int i = 1; i < gridLines; i++) {
            double x = (i / (double) gridLines) * w;
            gc.strokeLine(x, 0, x, h);
        }

        gc.setStroke(Color.web("#555"));
        gc.strokeLine(0, h / 2, w, h / 2);

        gc.setFill(Color.web("#f0a030"));
        for (int i = 0; i < keyframes.size(); i++) {
            JsonObject kf = keyframes.get(i).getAsJsonObject();
            float time = kf.get("time").getAsFloat();
            double x = (time / timelineEnd) * w;
            double cy = h / 2;
            double sz = 5;
            gc.fillPolygon(
                    new double[]{x, x + sz, x, x - sz},
                    new double[]{cy - sz, cy, cy + sz, cy}, 4);
        }

        gc.setFill(Color.web("#777"));
        gc.setFont(Font.font("monospace", 9));
        gc.fillText("0", 2, h - 2);
        gc.fillText(String.format("%.1fs", timelineEnd), w - 28, h - 2);
    }

    private float computeClipDuration(JsonObject clip) {
        float max = 0;
        if (clip.has("tracks")) {
            for (var trackElem : clip.getAsJsonArray("tracks")) {
                JsonObject track = trackElem.getAsJsonObject();
                if (track.has("keyframes")) {
                    for (var kfElem : track.getAsJsonArray("keyframes")) {
                        max = Math.max(max, kfElem.getAsJsonObject().get("time").getAsFloat());
                    }
                }
            }
        }
        return max;
    }

    private void updateClipDuration(JsonObject clip) {
        clip.addProperty("duration", computeClipDuration(clip));
    }

    private void sortKeyframes(JsonArray keyframes) {
        List<JsonObject> sorted = new ArrayList<>();
        for (var kf : keyframes) sorted.add(kf.getAsJsonObject());
        sorted.sort((a, b) -> Float.compare(
                a.get("time").getAsFloat(), b.get("time").getAsFloat()));
        while (keyframes.size() > 0) keyframes.remove(0);
        for (JsonObject kf : sorted) keyframes.add(kf);
    }

    private List<String> listAnimationClips() {
        List<String> clips = new ArrayList<>();
        if (state.project() == null) return clips;
        Path animDir = state.project().assetsDir().resolve("animations");
        if (!Files.isDirectory(animDir)) return clips;
        try (var stream = Files.list(animDir)) {
            stream.filter(p -> p.getFileName().toString().endsWith(".jvanim"))
                    .sorted()
                    .forEach(p -> {
                        String name = p.getFileName().toString();
                        clips.add(name.substring(0, name.length() - 7));
                    });
        } catch (IOException ignored) {}
        return clips;
    }

    private JsonObject loadAnimationClip(String name) {
        if (state.project() == null) return null;
        Path file = state.project().assetsDir()
                .resolve("animations").resolve(name + ".jvanim");
        if (!Files.exists(file)) return null;
        try {
            String json = Files.readString(file);
            return com.google.gson.JsonParser.parseString(json).getAsJsonObject();
        } catch (Exception e) {
            state.log("Failed to load clip: " + e.getMessage());
            return null;
        }
    }

    private void importClip(JsonObject anim) {
        javafx.stage.FileChooser chooser = new javafx.stage.FileChooser();
        chooser.setTitle("Import Animation Clip");
        chooser.getExtensionFilters().add(
                new javafx.stage.FileChooser.ExtensionFilter("Animation Clips", "*.jvanim"));
        if (state.project() != null) {
            Path animDir = state.project().assetsDir().resolve("animations");
            if (Files.isDirectory(animDir)) {
                chooser.setInitialDirectory(animDir.toFile());
            }
        }
        java.io.File file = chooser.showOpenDialog(windowSupplier.get());
        if (file == null) return;
        try {
            String json = Files.readString(file.toPath());
            JsonObject loaded = com.google.gson.JsonParser.parseString(json).getAsJsonObject();
            recordUndo.accept("Import Clip: " + file.getName());
            anim.add("clip", loaded);
            if (state.project() != null) {
                Path animDir = state.project().assetsDir().resolve("animations");
                Files.createDirectories(animDir);
                Path target = animDir.resolve(file.getName());
                if (!Files.exists(target)) {
                    Files.copy(file.toPath(), target);
                }
            }
            state.markDirty();
            refreshInspector.run();
            onSceneChanged.run();
            state.log("Imported clip: " + file.getName());
        } catch (Exception ex) {
            state.log("Failed to import clip: " + ex.getMessage());
        }
    }

    private void exportClip(JsonObject clip) {
        if (state.project() == null) return;
        String name = clip.has("name") ? clip.get("name").getAsString() : "clip";
        String safeName = name.replaceAll("[^a-zA-Z0-9_\\-]", "_");
        Path animDir = state.project().assetsDir().resolve("animations");
        try {
            Files.createDirectories(animDir);
            Path target = animDir.resolve(safeName + ".jvanim");
            com.google.gson.Gson gson = new com.google.gson.GsonBuilder()
                    .setPrettyPrinting().create();
            Files.writeString(target, gson.toJson(clip));
            state.log("Exported clip: " + target.getFileName());
        } catch (IOException ex) {
            state.log("Failed to export clip: " + ex.getMessage());
        }
    }
}

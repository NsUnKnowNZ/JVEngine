package com.jvengine.editor.componenteditors;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.jvengine.editor.EditorScene;
import com.jvengine.editor.EditorState;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public abstract class ComponentEditorBase {

    protected final EditorState state;
    protected final Runnable onSceneChanged;
    protected final Consumer<String> recordUndo;
    protected final Runnable refreshInspector;

    protected ComponentEditorBase(EditorState state, Runnable onSceneChanged,
                                  Consumer<String> recordUndo, Runnable refreshInspector) {
        this.state = state;
        this.onSceneChanged = onSceneChanged;
        this.recordUndo = recordUndo;
        this.refreshInspector = refreshInspector;
    }

    public abstract String componentName();

    public abstract TitledPane createUI(JsonObject component, EditorScene.EntityData entity);

    protected Button createRemoveButton(EditorScene.EntityData entity) {
        Button btn = new Button("Remove Component");
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setOnAction(e -> {
            entity.components.remove(componentName());
            state.markDirty();
            refreshInspector.run();
            onSceneChanged.run();
        });
        return btn;
    }

    protected HBox createCopyPasteButtons(JsonObject component) {
        Button copyBtn = new Button("Copy");
        copyBtn.setStyle("-fx-font-size: 10; -fx-padding: 2 6;");
        copyBtn.setOnAction(e -> {
            state.copyComponent(componentName(), component);
            state.log("Copied " + componentName());
        });

        Button pasteBtn = new Button("Paste");
        pasteBtn.setStyle("-fx-font-size: 10; -fx-padding: 2 6;");
        pasteBtn.setDisable(!state.hasClipboardComponent()
                || !componentName().equals(state.clipboardComponentName()));
        pasteBtn.setOnAction(e -> {
            if (!state.hasClipboardComponent()) return;
            if (!componentName().equals(state.clipboardComponentName())) return;
            recordUndo.accept("Paste " + componentName());
            JsonObject pasted = state.clipboardComponentData().deepCopy();
            for (String key : pasted.keySet()) {
                component.add(key, pasted.get(key));
            }
            state.markDirty();
            refreshInspector.run();
            onSceneChanged.run();
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return new HBox(4, spacer, copyBtn, pasteBtn);
    }

    protected HBox labeledField(String labelText, Node field) {
        HBox row = new HBox(8);
        Label lbl = new Label(labelText);
        lbl.getStyleClass().add("field-label");
        lbl.setMinWidth(60);
        lbl.setPrefWidth(60);
        HBox.setHgrow(field, Priority.ALWAYS);
        row.getChildren().addAll(lbl, field);
        return row;
    }

    protected String formatFloat(float value) {
        if (value == (int) value) return String.valueOf((int) value);
        return String.format("%.3f", value);
    }

    protected HBox createFloatRow(String label, JsonObject obj, String key) {
        float val = obj.has(key) ? obj.get(key).getAsFloat() : 0f;
        TextField field = new TextField(formatFloat(val));
        field.setPrefWidth(70);
        field.focusedProperty().addListener((obs, w, f) -> {
            if (!f) {
                try {
                    obj.addProperty(key, Float.parseFloat(field.getText()));
                    state.markDirty();
                    onSceneChanged.run();
                } catch (NumberFormatException ex) {
                    field.setText(formatFloat(obj.get(key).getAsFloat()));
                }
            }
        });
        return labeledField(label, field);
    }

    protected HBox createIntRow(String label, JsonObject obj, String key) {
        int val = obj.has(key) ? obj.get(key).getAsInt() : 0;
        TextField field = new TextField(String.valueOf(val));
        field.setPrefWidth(70);
        field.focusedProperty().addListener((obs, w, f) -> {
            if (!f) {
                try {
                    obj.addProperty(key, Integer.parseInt(field.getText()));
                    state.markDirty();
                } catch (NumberFormatException ex) {
                    field.setText(String.valueOf(obj.get(key).getAsInt()));
                }
            }
        });
        return labeledField(label, field);
    }

    protected HBox createVec3Editor(String label, JsonArray arr) {
        HBox row = new HBox(4);
        Label lbl = new Label(label);
        lbl.getStyleClass().add("field-label");
        lbl.setMinWidth(60);
        lbl.setPrefWidth(60);
        row.getChildren().add(lbl);
        String[] labels = {"X", "Y", "Z"};
        for (int i = 0; i < 3; i++) {
            row.getChildren().add(createFloatField(arr, i, labels[i]));
        }
        return row;
    }

    protected HBox createVec4Editor(String label, JsonArray arr) {
        HBox row = new HBox(4);
        Label lbl = new Label(label);
        lbl.getStyleClass().add("field-label");
        lbl.setMinWidth(60);
        lbl.setPrefWidth(60);
        row.getChildren().add(lbl);
        String[] labels = {"X", "Y", "Z", "W"};
        for (int i = 0; i < 4; i++) {
            row.getChildren().add(createFloatField(arr, i, labels[i]));
        }
        return row;
    }

    protected TextField createFloatField(JsonArray arr, int index, String prompt) {
        float value = arr.get(index).getAsFloat();
        TextField field = new TextField(formatFloat(value));
        field.setPromptText(prompt);
        field.setPrefWidth(60);
        field.setMaxWidth(60);
        field.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            if (!isFocused) {
                try {
                    float newVal = Float.parseFloat(field.getText());
                    arr.set(index, new JsonPrimitive(newVal));
                    field.setText(formatFloat(newVal));
                    state.markDirty();
                    onSceneChanged.run();
                } catch (NumberFormatException e) {
                    field.setText(formatFloat(arr.get(index).getAsFloat()));
                }
            }
        });
        field.setOnAction(e -> field.getParent().requestFocus());
        return field;
    }

    protected List<String> buildMaterialOptions() {
        List<String> options = new ArrayList<>(List.of("builtin:white", "builtin:checker"));
        if (state.project() != null) {
            Path texturesDir = state.project().assetsDir().resolve("textures");
            if (Files.isDirectory(texturesDir)) {
                try (var stream = Files.list(texturesDir)) {
                    stream.filter(p -> {
                        String name = p.getFileName().toString().toLowerCase();
                        return name.endsWith(".png") || name.endsWith(".jpg")
                                || name.endsWith(".jpeg") || name.endsWith(".bmp");
                    }).sorted().forEach(p -> {
                        String relative = state.project().projectDir()
                                .relativize(p).toString().replace('\\', '/');
                        options.add(relative);
                    });
                } catch (IOException ignored) {}
            }
        }
        return options;
    }
}

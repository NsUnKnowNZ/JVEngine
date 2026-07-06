package com.jvengine.editor.componenteditors;

import com.google.gson.JsonObject;
import com.jvengine.editor.EditorScene;
import com.jvengine.editor.EditorState;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.awt.Desktop;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class ScriptEditor extends ComponentEditorBase {

    private final Supplier<javafx.stage.Window> windowSupplier;

    public ScriptEditor(EditorState state, Runnable onSceneChanged,
                        Consumer<String> recordUndo, Runnable refreshInspector,
                        Supplier<javafx.stage.Window> windowSupplier) {
        super(state, onSceneChanged, recordUndo, refreshInspector);
        this.windowSupplier = windowSupplier;
    }

    @Override
    public String componentName() { return "Script"; }

    @Override
    public TitledPane createUI(JsonObject script, EditorScene.EntityData entity) {
        VBox section = new VBox(6);
        section.setPadding(new Insets(4));

        section.getChildren().add(createCopyPasteButtons(script));

        String className = script.has("className") ? script.get("className").getAsString() : "";
        TextField classNameField = new TextField(className);
        classNameField.setPromptText("Script class name");
        classNameField.setMaxWidth(Double.MAX_VALUE);
        classNameField.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            if (!isFocused) {
                script.addProperty("className", classNameField.getText());
                state.markDirty();
            }
        });
        classNameField.setOnAction(e -> classNameField.getParent().requestFocus());

        section.getChildren().add(labeledField("Class", classNameField));

        if (state.project() != null && !className.isEmpty()) {
            Path scriptFile = state.project().scriptsDir().resolve(className + ".java");
            boolean exists = Files.exists(scriptFile);

            Label pathLabel = new Label(exists ? "scripts/" + className + ".java" : "File not found");
            pathLabel.getStyleClass().add("field-label");
            pathLabel.setStyle(exists ? "-fx-text-fill: #6a8acc;" : "-fx-text-fill: #cc6a6a;");
            section.getChildren().add(pathLabel);

            Button editBtn = new Button(exists ? "Edit Script" : "Create Script");
            editBtn.setMaxWidth(Double.MAX_VALUE);
            editBtn.setOnAction(e -> {
                if (exists) {
                    openScriptInEditor(scriptFile);
                } else {
                    createAndOpenScript(classNameField.getText().trim(), scriptFile);
                }
            });
            section.getChildren().add(editBtn);
        }

        section.getChildren().add(createRemoveButton(entity));

        TitledPane pane = new TitledPane("Script", section);
        pane.setExpanded(true);
        return pane;
    }

    private void openScriptInEditor(Path scriptFile) {
        try {
            String content = Files.readString(scriptFile);
            TextArea textArea = new TextArea(content);
            textArea.setWrapText(false);
            textArea.setStyle("-fx-font-family: monospace; -fx-font-size: 12;");

            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.setTitle("Edit: " + scriptFile.getFileName());
            dialog.setHeaderText(scriptFile.getFileName().toString());
            dialog.initOwner(windowSupplier.get());
            dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
            dialog.getDialogPane().setContent(textArea);
            dialog.getDialogPane().setPrefSize(750, 550);

            dialog.showAndWait().ifPresent(bt -> {
                if (bt == ButtonType.OK) {
                    try {
                        Files.writeString(scriptFile, textArea.getText());
                        state.log("Saved script: " + scriptFile.getFileName());
                    } catch (IOException ex) {
                        state.log("Failed to save script: " + ex.getMessage());
                    }
                }
            });
        } catch (IOException ex) {
            state.log("Failed to read script: " + ex.getMessage());
        }

        if (Desktop.isDesktopSupported()) {
            new Thread(() -> {
                try { Desktop.getDesktop().open(scriptFile.toFile()); }
                catch (IOException ignored) {}
            }).start();
        }
    }

    private void createAndOpenScript(String className, Path scriptFile) {
        if (className.isEmpty()) return;
        String safeName = className.replaceAll("[^a-zA-Z0-9_]", "");
        if (safeName.isEmpty()) return;

        String source = "import com.jvengine.core.scripting.GameScript;\n" +
                "import com.jvengine.core.Input;\n\n" +
                "public class " + safeName + " extends GameScript {\n\n" +
                "    @Override\n" +
                "    public void onStart() {\n" +
                "        log(\"" + safeName + " started\");\n" +
                "    }\n\n" +
                "    @Override\n" +
                "    public void onUpdate(float deltaTime) {\n" +
                "        // Add your logic here\n" +
                "    }\n" +
                "}\n";

        try {
            Files.createDirectories(scriptFile.getParent());
            Files.writeString(scriptFile, source);
            state.log("Created script: " + safeName + ".java");
            refreshInspector.run();
            openScriptInEditor(scriptFile);
        } catch (IOException e) {
            state.log("Failed to create script: " + e.getMessage());
        }
    }
}

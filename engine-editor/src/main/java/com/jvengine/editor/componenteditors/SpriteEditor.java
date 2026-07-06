package com.jvengine.editor.componenteditors;

import com.google.gson.JsonObject;
import com.jvengine.editor.EditorScene;
import com.jvengine.editor.EditorState;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class SpriteEditor extends ComponentEditorBase {

    private final Supplier<javafx.stage.Window> windowSupplier;

    public SpriteEditor(EditorState state, Runnable onSceneChanged,
                        Consumer<String> recordUndo, Runnable refreshInspector,
                        Supplier<javafx.stage.Window> windowSupplier) {
        super(state, onSceneChanged, recordUndo, refreshInspector);
        this.windowSupplier = windowSupplier;
    }

    @Override
    public String componentName() { return "Sprite"; }

    @Override
    public TitledPane createUI(JsonObject sprite, EditorScene.EntityData entity) {
        VBox section = new VBox(6);
        section.setPadding(new Insets(4));

        section.getChildren().add(createCopyPasteButtons(sprite));

        String currentMat = sprite.has("material") ? sprite.get("material").getAsString() : "builtin:white";

        ComboBox<String> materialCombo = new ComboBox<>();
        List<String> matOptions = buildMaterialOptions();
        materialCombo.getItems().addAll(matOptions);
        if (!matOptions.contains(currentMat)) {
            materialCombo.getItems().add(currentMat);
        }
        materialCombo.setValue(currentMat);
        materialCombo.setMaxWidth(Double.MAX_VALUE);
        materialCombo.setOnAction(e -> {
            recordUndo.accept("Change Sprite Material");
            sprite.addProperty("material", materialCombo.getValue());
            state.markDirty();
            onSceneChanged.run();
        });

        Button importBtn = new Button("Import...");
        importBtn.setOnAction(e -> importTexture(sprite));

        HBox materialRow = new HBox(6, materialCombo, importBtn);
        HBox.setHgrow(materialCombo, Priority.ALWAYS);
        section.getChildren().add(labeledField("Texture", materialRow));

        Label colorHeader = new Label("Color");
        colorHeader.getStyleClass().add("field-label");
        section.getChildren().add(colorHeader);
        section.getChildren().add(createFloatRow("R", sprite, "r"));
        section.getChildren().add(createFloatRow("G", sprite, "g"));
        section.getChildren().add(createFloatRow("B", sprite, "b"));
        section.getChildren().add(createFloatRow("A", sprite, "a"));

        float r = sprite.has("r") ? sprite.get("r").getAsFloat() : 1f;
        float g = sprite.has("g") ? sprite.get("g").getAsFloat() : 1f;
        float b = sprite.has("b") ? sprite.get("b").getAsFloat() : 1f;
        Rectangle colorPreview = new Rectangle(0, 0, 40, 18);
        colorPreview.setFill(Color.color(
                Math.max(0, Math.min(1, r)), Math.max(0, Math.min(1, g)), Math.max(0, Math.min(1, b))));
        colorPreview.setStroke(Color.web("#555"));
        colorPreview.setArcWidth(4);
        colorPreview.setArcHeight(4);
        section.getChildren().add(labeledField("Preview", colorPreview));

        Label uvHeader = new Label("UV Region");
        uvHeader.getStyleClass().add("field-label");
        section.getChildren().add(uvHeader);
        section.getChildren().add(createFloatRow("U", sprite, "uvX"));
        section.getChildren().add(createFloatRow("V", sprite, "uvY"));
        section.getChildren().add(createFloatRow("W", sprite, "uvW"));
        section.getChildren().add(createFloatRow("H", sprite, "uvH"));

        CheckBox flipX = new CheckBox("Flip X");
        flipX.setSelected(sprite.has("flipX") && sprite.get("flipX").getAsBoolean());
        flipX.setOnAction(e -> { sprite.addProperty("flipX", flipX.isSelected()); state.markDirty(); onSceneChanged.run(); });

        CheckBox flipY = new CheckBox("Flip Y");
        flipY.setSelected(sprite.has("flipY") && sprite.get("flipY").getAsBoolean());
        flipY.setOnAction(e -> { sprite.addProperty("flipY", flipY.isSelected()); state.markDirty(); onSceneChanged.run(); });

        HBox flipRow = new HBox(12, flipX, flipY);
        section.getChildren().add(flipRow);

        section.getChildren().add(createIntRow("Layer", sprite, "layer"));
        section.getChildren().add(createRemoveButton(entity));

        TitledPane pane = new TitledPane("Sprite", section);
        pane.setExpanded(true);
        return pane;
    }

    private void importTexture(JsonObject sprite) {
        javafx.stage.FileChooser chooser = new javafx.stage.FileChooser();
        chooser.setTitle("Import Texture");
        chooser.getExtensionFilters().add(
                new javafx.stage.FileChooser.ExtensionFilter(
                        "Images", "*.png", "*.jpg", "*.jpeg", "*.bmp"));
        java.io.File file = chooser.showOpenDialog(windowSupplier.get());
        if (file == null) return;

        Path targetDir = state.project().assetsDir().resolve("textures");
        try {
            Files.createDirectories(targetDir);
            Path target = targetDir.resolve(file.getName());
            if (!Files.exists(target)) {
                Files.copy(file.toPath(), target);
            }
            String relative = state.project().projectDir()
                    .relativize(target).toString().replace('\\', '/');
            recordUndo.accept("Import Texture");
            sprite.addProperty("material", relative);
            state.markDirty();
            refreshInspector.run();
            onSceneChanged.run();
            state.log("Imported texture: " + file.getName());
        } catch (IOException ex) {
            state.log("Failed to import texture: " + ex.getMessage());
        }
    }
}

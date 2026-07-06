package com.jvengine.editor.componenteditors;

import com.google.gson.JsonObject;
import com.jvengine.editor.EditorScene;
import com.jvengine.editor.EditorState;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class MeshRendererEditor extends ComponentEditorBase {

    private static final List<String> MESH_OPTIONS = List.of("builtin:triangle", "builtin:cube");

    private final Supplier<javafx.stage.Window> windowSupplier;

    public MeshRendererEditor(EditorState state, Runnable onSceneChanged,
                              Consumer<String> recordUndo, Runnable refreshInspector,
                              Supplier<javafx.stage.Window> windowSupplier) {
        super(state, onSceneChanged, recordUndo, refreshInspector);
        this.windowSupplier = windowSupplier;
    }

    @Override
    public String componentName() { return "MeshRenderer"; }

    @Override
    public TitledPane createUI(JsonObject meshRenderer, EditorScene.EntityData entity) {
        VBox section = new VBox(6);
        section.setPadding(new Insets(4));

        section.getChildren().add(createCopyPasteButtons(meshRenderer));

        ComboBox<String> meshCombo = new ComboBox<>();
        meshCombo.getItems().addAll(MESH_OPTIONS);
        for (String m : buildModelMeshOptions()) {
            if (!meshCombo.getItems().contains(m)) meshCombo.getItems().add(m);
        }
        String currentMesh = meshRenderer.has("mesh") ? meshRenderer.get("mesh").getAsString() : "builtin:cube";
        if (!meshCombo.getItems().contains(currentMesh)) meshCombo.getItems().add(currentMesh);
        meshCombo.setValue(currentMesh);
        meshCombo.setMaxWidth(Double.MAX_VALUE);
        meshCombo.setOnAction(e -> {
            meshRenderer.addProperty("mesh", meshCombo.getValue());
            state.markDirty();
            onSceneChanged.run();
        });

        Button importModelBtn = new Button("Import...");
        importModelBtn.setOnAction(e -> importModel(meshRenderer));

        String currentMeshMat = meshRenderer.has("material") ? meshRenderer.get("material").getAsString() : "builtin:white";
        ComboBox<String> materialCombo = new ComboBox<>();
        List<String> meshMatOptions = buildMaterialOptions();
        materialCombo.getItems().addAll(meshMatOptions);
        if (!meshMatOptions.contains(currentMeshMat)) {
            materialCombo.getItems().add(currentMeshMat);
        }
        materialCombo.setValue(currentMeshMat);
        materialCombo.setMaxWidth(Double.MAX_VALUE);
        materialCombo.setOnAction(e -> {
            meshRenderer.addProperty("material", materialCombo.getValue());
            state.markDirty();
            onSceneChanged.run();
        });

        HBox meshRow = new HBox(6, meshCombo, importModelBtn);
        HBox.setHgrow(meshCombo, Priority.ALWAYS);

        section.getChildren().addAll(
                labeledField("Mesh", meshRow),
                labeledField("Material", materialCombo),
                createRemoveButton(entity)
        );

        TitledPane pane = new TitledPane("Mesh Renderer", section);
        pane.setExpanded(true);
        return pane;
    }

    private void importModel(JsonObject meshRenderer) {
        javafx.stage.FileChooser chooser = new javafx.stage.FileChooser();
        chooser.setTitle("Import 3D Model");
        chooser.getExtensionFilters().addAll(
                new javafx.stage.FileChooser.ExtensionFilter("3D Models", "*.glb", "*.gltf"),
                new javafx.stage.FileChooser.ExtensionFilter("All Files", "*.*"));
        java.io.File file = chooser.showOpenDialog(windowSupplier.get());
        if (file == null || state.project() == null) return;

        Path modelsDir = state.project().assetsDir().resolve("models");
        try {
            Files.createDirectories(modelsDir);
            Path target = modelsDir.resolve(file.getName());
            if (!Files.exists(target)) {
                Files.copy(file.toPath(), target);
            }
            String meshName = file.getName().replaceFirst("\\.[^.]+$", "");
            String modelPath = state.project().projectDir()
                    .relativize(target).toString().replace('\\', '/');
            recordUndo.accept("Import Model");
            meshRenderer.addProperty("mesh", meshName);
            meshRenderer.addProperty("modelFile", modelPath);
            state.markDirty();
            refreshInspector.run();
            onSceneChanged.run();
            state.log("Imported model: " + file.getName());
        } catch (IOException ex) {
            state.log("Failed to import model: " + ex.getMessage());
        }
    }

    private List<String> buildModelMeshOptions() {
        List<String> options = new ArrayList<>();
        if (state.project() == null) return options;
        Path modelsDir = state.project().assetsDir().resolve("models");
        if (!Files.isDirectory(modelsDir)) return options;
        try (var stream = Files.list(modelsDir)) {
            stream.filter(p -> {
                String name = p.getFileName().toString().toLowerCase();
                return name.endsWith(".glb") || name.endsWith(".gltf");
            }).sorted().forEach(p -> {
                String name = p.getFileName().toString().replaceFirst("\\.[^.]+$", "");
                options.add(name);
            });
        } catch (IOException ignored) {}
        return options;
    }
}

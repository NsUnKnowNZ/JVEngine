package com.jvengine.editor.panels;

import com.jvengine.editor.EditorState;
import javafx.scene.control.*;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;

public final class AssetBrowserPanel extends VBox {

    private final EditorState state;
    private final TreeView<String> fileTree;

    public AssetBrowserPanel(EditorState state) {
        this.state = state;

        ToolBar toolbar = new ToolBar();
        Button importBtn = new Button("Import");
        importBtn.setOnAction(e -> importAsset());
        Button refreshBtn = new Button("Refresh");
        refreshBtn.setOnAction(e -> refresh());
        toolbar.getItems().addAll(importBtn, refreshBtn);

        fileTree = new TreeView<>();
        fileTree.setShowRoot(true);
        VBox.setVgrow(fileTree, Priority.ALWAYS);

        getChildren().addAll(toolbar, fileTree);
    }

    public void refresh() {
        if (state.project() == null) {
            fileTree.setRoot(new TreeItem<>("No project"));
            return;
        }

        Path assetsDir = state.project().assetsDir();
        TreeItem<String> root = new TreeItem<>("assets");
        root.setExpanded(true);

        if (Files.isDirectory(assetsDir)) {
            try {
                buildFileTree(assetsDir, root);
            } catch (IOException e) {
                state.log("Failed to scan assets: " + e.getMessage());
            }
        }

        fileTree.setRoot(root);
    }

    private void buildFileTree(Path dir, TreeItem<String> parent) throws IOException {
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
            for (Path entry : stream) {
                String name = entry.getFileName().toString();
                if (name.startsWith(".")) continue;

                TreeItem<String> item = new TreeItem<>(name);
                if (Files.isDirectory(entry)) {
                    item.setExpanded(false);
                    buildFileTree(entry, item);
                }
                parent.getChildren().add(item);
            }
        }
    }

    private void importAsset() {
        if (state.project() == null) return;

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Import Asset");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("All Supported", "*.png", "*.jpg", "*.jpeg", "*.bmp",
                        "*.gltf", "*.glb", "*.obj", "*.vert", "*.frag"),
                new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.bmp"),
                new FileChooser.ExtensionFilter("Models", "*.gltf", "*.glb", "*.obj"),
                new FileChooser.ExtensionFilter("Shaders", "*.vert", "*.frag")
        );

        java.io.File file = chooser.showOpenDialog(getScene().getWindow());
        if (file == null) return;

        Path source = file.toPath();
        String fileName = source.getFileName().toString();
        String subdir = guessSubdir(fileName);
        String relativePath = subdir + "/" + fileName;

        state.project().assetDatabase().importAsset(source, state.project().assetsDir(), relativePath);
        state.project().save();
        state.log("Imported: " + fileName);
        refresh();
    }

    private String guessSubdir(String fileName) {
        String lower = fileName.toLowerCase();
        if (lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".bmp"))
            return "textures";
        if (lower.endsWith(".gltf") || lower.endsWith(".glb") || lower.endsWith(".obj"))
            return "meshes";
        if (lower.endsWith(".vert") || lower.endsWith(".frag"))
            return "shaders";
        return "";
    }
}

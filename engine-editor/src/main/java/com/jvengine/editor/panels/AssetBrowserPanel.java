package com.jvengine.editor.panels;

import com.jvengine.editor.EditorState;
import javafx.scene.control.*;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.nio.file.*;

public final class AssetBrowserPanel extends VBox {

    private final EditorState state;
    private final TreeView<FileEntry> fileTree;
    private final Label statusLabel;

    public record FileEntry(String displayName, Path fullPath, boolean isDirectory) {
        @Override public String toString() { return displayName; }
    }

    public AssetBrowserPanel(EditorState state) {
        this.state = state;

        ToolBar toolbar = new ToolBar();
        Button importBtn = new Button("Import Asset");
        importBtn.setOnAction(e -> importAsset());
        Button newScriptBtn = new Button("New Script");
        newScriptBtn.setOnAction(e -> createNewScript());
        Button refreshBtn = new Button("Refresh");
        refreshBtn.setOnAction(e -> refresh());
        Button openFolderBtn = new Button("Open in Explorer");
        openFolderBtn.setOnAction(e -> openProjectFolder());
        toolbar.getItems().addAll(importBtn, newScriptBtn, new Separator(), refreshBtn, openFolderBtn);

        fileTree = new TreeView<>();
        fileTree.setShowRoot(true);
        fileTree.setCellFactory(tv -> new FileTreeCell());
        VBox.setVgrow(fileTree, Priority.ALWAYS);

        fileTree.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2 && e.getButton() == MouseButton.PRIMARY) {
                TreeItem<FileEntry> selected = fileTree.getSelectionModel().getSelectedItem();
                if (selected != null && !selected.getValue().isDirectory()) {
                    openFile(selected.getValue().fullPath());
                }
            }
        });

        statusLabel = new Label("No project loaded");
        statusLabel.getStyleClass().add("field-label");
        statusLabel.setMaxWidth(Double.MAX_VALUE);
        statusLabel.setStyle("-fx-padding: 4 8 4 8; -fx-background-color: #252525;");

        getChildren().addAll(toolbar, fileTree, statusLabel);
    }

    public void refresh() {
        if (state.project() == null) {
            fileTree.setRoot(new TreeItem<>(new FileEntry("No project", null, false)));
            statusLabel.setText("No project loaded");
            return;
        }

        Path projectDir = state.project().projectDir();
        TreeItem<FileEntry> root = new TreeItem<>(
                new FileEntry(state.project().name(), projectDir, true));
        root.setExpanded(true);

        if (Files.isDirectory(projectDir)) {
            try {
                buildFileTree(projectDir, root, 0);
            } catch (IOException e) {
                state.log("Failed to scan project: " + e.getMessage());
            }
        }

        fileTree.setRoot(root);

        int[] counts = countFiles(root);
        statusLabel.setText(String.format("%d files, %d folders", counts[0], counts[1]));
    }

    private void buildFileTree(Path dir, TreeItem<FileEntry> parent, int depth) throws IOException {
        if (depth > 6) return;

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
            java.util.List<Path> dirs = new java.util.ArrayList<>();
            java.util.List<Path> files = new java.util.ArrayList<>();

            for (Path entry : stream) {
                String name = entry.getFileName().toString();
                if (name.startsWith(".") || name.equals("build") || name.equals("classes")) continue;
                if (Files.isDirectory(entry)) dirs.add(entry);
                else files.add(entry);
            }

            dirs.sort(java.util.Comparator.comparing(p -> p.getFileName().toString().toLowerCase()));
            files.sort(java.util.Comparator.comparing(p -> p.getFileName().toString().toLowerCase()));

            for (Path d : dirs) {
                String name = d.getFileName().toString();
                TreeItem<FileEntry> item = new TreeItem<>(new FileEntry(name, d, true));
                buildFileTree(d, item, depth + 1);
                parent.getChildren().add(item);
            }
            for (Path f : files) {
                String name = f.getFileName().toString();
                long size = Files.size(f);
                String sizeStr = formatSize(size);
                TreeItem<FileEntry> item = new TreeItem<>(
                        new FileEntry(name + "  (" + sizeStr + ")", f, false));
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
                        "*.gltf", "*.glb", "*.obj", "*.vert", "*.frag", "*.wav", "*.ogg"),
                new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.bmp"),
                new FileChooser.ExtensionFilter("Models", "*.gltf", "*.glb", "*.obj"),
                new FileChooser.ExtensionFilter("Shaders", "*.vert", "*.frag"),
                new FileChooser.ExtensionFilter("Audio", "*.wav", "*.ogg")
        );

        File file = chooser.showOpenDialog(getScene().getWindow());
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

    private void createNewScript() {
        if (state.project() == null) return;

        TextInputDialog dialog = new TextInputDialog("MyScript");
        dialog.setTitle("New Script");
        dialog.setHeaderText("Create a new Java script");
        dialog.setContentText("Class name:");
        dialog.initOwner(getScene().getWindow());

        dialog.showAndWait().ifPresent(name -> {
            String className = name.trim().replaceAll("[^a-zA-Z0-9_]", "");
            if (className.isEmpty()) return;

            Path scriptFile = state.project().scriptsDir().resolve(className + ".java");
            if (Files.exists(scriptFile)) {
                state.log("Script already exists: " + className);
                return;
            }

            String source = "import com.jvengine.core.scripting.GameScript;\n" +
                    "import com.jvengine.core.Input;\n\n" +
                    "public class " + className + " extends GameScript {\n\n" +
                    "    @Override\n" +
                    "    public void onStart() {\n" +
                    "        log(\"" + className + " started\");\n" +
                    "    }\n\n" +
                    "    @Override\n" +
                    "    public void onUpdate(float deltaTime) {\n" +
                    "        // Add your logic here\n" +
                    "    }\n" +
                    "}\n";

            try {
                Files.createDirectories(scriptFile.getParent());
                Files.writeString(scriptFile, source);
                state.log("Created script: " + className + ".java");
                refresh();
                openFile(scriptFile);
            } catch (IOException e) {
                state.log("Failed to create script: " + e.getMessage());
            }
        });
    }

    private void openFile(Path file) {
        if (file == null || !Files.exists(file)) return;

        String name = file.getFileName().toString().toLowerCase();
        if (name.endsWith(".java") || name.endsWith(".json") || name.endsWith(".txt") ||
                name.endsWith(".vert") || name.endsWith(".frag") || name.endsWith(".md")) {
            showFilePreview(file);
        }

        try {
            if (Desktop.isDesktopSupported()) {
                new Thread(() -> {
                    try { Desktop.getDesktop().open(file.toFile()); }
                    catch (IOException ignored) {}
                }).start();
            }
        } catch (Exception ignored) {}
    }

    private void showFilePreview(Path file) {
        try {
            String content = Files.readString(file);
            if (content.length() > 5000) {
                content = content.substring(0, 5000) + "\n\n... (truncated)";
            }

            TextArea textArea = new TextArea(content);
            textArea.setEditable(false);
            textArea.setWrapText(true);
            textArea.setStyle("-fx-font-family: monospace; -fx-font-size: 12;");

            Dialog<Void> dialog = new Dialog<>();
            dialog.setTitle(file.getFileName().toString());
            dialog.setHeaderText(file.getFileName().toString());
            dialog.initOwner(getScene().getWindow());
            dialog.getDialogPane().setContent(textArea);
            dialog.getDialogPane().setPrefSize(700, 500);
            dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
            dialog.show();
        } catch (IOException e) {
            state.log("Failed to read file: " + e.getMessage());
        }
    }

    private void openProjectFolder() {
        if (state.project() == null) return;
        try {
            if (Desktop.isDesktopSupported()) {
                new Thread(() -> {
                    try { Desktop.getDesktop().open(state.project().projectDir().toFile()); }
                    catch (IOException ignored) {}
                }).start();
            }
        } catch (Exception ignored) {}
    }

    private String guessSubdir(String fileName) {
        String lower = fileName.toLowerCase();
        if (lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".bmp"))
            return "textures";
        if (lower.endsWith(".gltf") || lower.endsWith(".glb") || lower.endsWith(".obj"))
            return "meshes";
        if (lower.endsWith(".vert") || lower.endsWith(".frag"))
            return "shaders";
        if (lower.endsWith(".wav") || lower.endsWith(".ogg"))
            return "audio";
        return "";
    }

    private static String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        return String.format("%.1f MB", bytes / (1024.0 * 1024));
    }

    private int[] countFiles(TreeItem<FileEntry> item) {
        int files = 0, dirs = 0;
        for (TreeItem<FileEntry> child : item.getChildren()) {
            if (child.getValue().isDirectory()) {
                dirs++;
                int[] sub = countFiles(child);
                files += sub[0];
                dirs += sub[1];
            } else {
                files++;
            }
        }
        return new int[]{files, dirs};
    }

    private static class FileTreeCell extends TreeCell<FileEntry> {
        @Override
        protected void updateItem(FileEntry item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
                setText(null);
                setGraphic(null);
                setContextMenu(null);
            } else {
                String icon = item.isDirectory() ? folderIcon(item.displayName()) : fileIcon(item.displayName());
                Label iconLabel = new Label(icon);
                iconLabel.setMinWidth(20);
                iconLabel.setStyle("-fx-font-size: 13;");
                Label nameLabel = new Label(item.displayName());

                HBox box = new HBox(4, iconLabel, nameLabel);
                box.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
                setGraphic(box);
                setText(null);

                if (!item.isDirectory() && item.fullPath() != null) {
                    ContextMenu ctx = new ContextMenu();
                    MenuItem openItem = new MenuItem("Open");
                    openItem.setOnAction(e -> {
                        if (Desktop.isDesktopSupported()) {
                            new Thread(() -> {
                                try { Desktop.getDesktop().open(item.fullPath().toFile()); }
                                catch (IOException ignored) {}
                            }).start();
                        }
                    });
                    MenuItem copyPath = new MenuItem("Copy Path");
                    copyPath.setOnAction(e -> {
                        javafx.scene.input.ClipboardContent cc = new javafx.scene.input.ClipboardContent();
                        cc.putString(item.fullPath().toString());
                        javafx.scene.input.Clipboard.getSystemClipboard().setContent(cc);
                    });
                    ctx.getItems().addAll(openItem, copyPath);
                    setContextMenu(ctx);
                } else if (item.isDirectory() && item.fullPath() != null) {
                    ContextMenu ctx = new ContextMenu();
                    MenuItem openDir = new MenuItem("Open in Explorer");
                    openDir.setOnAction(e -> {
                        if (Desktop.isDesktopSupported()) {
                            new Thread(() -> {
                                try { Desktop.getDesktop().open(item.fullPath().toFile()); }
                                catch (IOException ignored) {}
                            }).start();
                        }
                    });
                    ctx.getItems().add(openDir);
                    setContextMenu(ctx);
                }
            }
        }

        private static String folderIcon(String name) {
            return switch (name.toLowerCase()) {
                case "scripts" -> "📜";
                case "assets" -> "📦";
                case "scenes" -> "🎬";
                case "prefabs" -> "🧱";
                case "plugins" -> "🔌";
                case "textures" -> "🖼";
                case "meshes" -> "🖳";
                case "shaders" -> "✨";
                default -> "📁";
            };
        }

        private static String fileIcon(String name) {
            String lower = name.toLowerCase();
            if (lower.contains(".java")) return "☕";
            if (lower.contains(".json")) return "📊";
            if (lower.contains(".scene")) return "🎬";
            if (lower.contains(".prefab")) return "🧱";
            if (lower.contains(".png") || lower.contains(".jpg") || lower.contains(".bmp")) return "🖼";
            if (lower.contains(".vert") || lower.contains(".frag")) return "✨";
            if (lower.contains(".wav") || lower.contains(".ogg")) return "🔊";
            return "📄";
        }
    }
}

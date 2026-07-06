package com.jvengine.editor;

import com.jvengine.core.build.BuildSettings;
import com.jvengine.core.build.GameExporter;
import com.jvengine.core.ecs.SceneMetadata;
import com.jvengine.core.plugin.PluginManager;
import com.jvengine.core.prefab.Prefab;
import com.jvengine.core.project.Project;
import com.jvengine.core.project.ProjectTemplate;
import com.jvengine.core.serialization.SceneSerializer;
import com.jvengine.editor.panels.*;
import com.jvengine.editor.plugin.EditorPlugin;
import com.jvengine.editor.plugin.EditorPluginContext;
import com.jvengine.editor.preview.PreviewRunner;
import javafx.scene.input.KeyEvent;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.*;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class EditorApp extends Application {

    private EditorState state;
    private Stage stage;
    private RecentProjectsManager recentManager;
    private DashboardScreen dashboardScreen;
    private UndoManager undoManager;

    private SceneHierarchyPanel hierarchyPanel;
    private InspectorPanel inspectorPanel;
    private AssetBrowserPanel assetBrowserPanel;
    private ConsolePanel consolePanel;
    private ProfilerPanel profilerPanel;
    private VersionControlPanel vcsPanel;
    private SceneViewportPanel viewportPanel;
    private PreviewRunner previewRunner;

    private Button playButton;
    private Button stopButton;
    private PluginManager pluginManager;
    private CommandPalette commandPalette;
    private final List<EditorPluginContext> editorPluginContexts = new ArrayList<>();

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        this.state = new EditorState();
        this.recentManager = new RecentProjectsManager();
        this.undoManager = new UndoManager();

        stage.setTitle("JVEngine Editor");
        stage.setWidth(1400);
        stage.setHeight(900);

        stage.setOnCloseRequest(event -> {
            if (previewRunner != null) {
                previewRunner.stop();
                previewRunner = null;
            }

            String message = state.sceneDirtyProperty().get()
                    ? "You have unsaved changes. Are you sure you want to close JVEngine?"
                    : "Are you sure you want to close JVEngine?";

            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Confirm Exit");
            confirm.setHeaderText("Close JVEngine Editor");
            confirm.setContentText(message);
            confirm.initOwner(stage);

            Optional<ButtonType> result = confirm.showAndWait();
            if (result.isEmpty() || result.get() != ButtonType.OK) {
                event.consume();
            }
        });

        showDashboard();
        stage.show();
    }

    private void showDashboard() {
        if (previewRunner != null) { previewRunner.stop(); previewRunner = null; }
        if (profilerPanel != null) { profilerPanel.stopTimer(); profilerPanel = null; }
        if (pluginManager != null) { pluginManager.disableAll(); pluginManager = null; }
        if (state.project() != null) { state.project().releaseLock(); }
        undoManager.clear();

        dashboardScreen = new DashboardScreen(recentManager, new DashboardScreen.Actions() {
            @Override
            public void onNewProject(ProjectTemplate template) {
                if (template != null) {
                    createNewProject(template.is2D());
                } else {
                    createNewProject(false);
                }
            }

            @Override
            public void onOpenProject() {
                openExistingProject();
            }

            @Override
            public void onOpenRecentProject(String path) {
                openProjectFromPath(Path.of(path));
            }

            @Override
            public void onRemoveRecentProject(String path) {
                recentManager.remove(path);
                dashboardScreen.refreshRecentList();
            }

            @Override
            public void onShowSettings() {
                showEditorSettings();
            }
        });

        Scene scene = new Scene(dashboardScreen);
        scene.getStylesheets().add(getClass().getResource("/styles/editor-dark.css").toExternalForm());
        stage.setScene(scene);
        stage.setTitle("JVEngine Editor");
    }

    private void createNewProject(boolean is2D) {
        TextInputDialog nameDialog = new TextInputDialog("My Project");
        nameDialog.setTitle("New Project");
        nameDialog.setHeaderText("Create a New Project");
        nameDialog.setContentText("Project name:");
        nameDialog.initOwner(stage);

        Optional<String> nameResult = nameDialog.showAndWait();
        if (nameResult.isEmpty() || nameResult.get().isBlank()) return;

        String rawName = nameResult.get().trim();
        if (!rawName.matches("[\\w\\s\\-\\.]+")) {
            Alert invalid = new Alert(Alert.AlertType.ERROR,
                    "Project name contains invalid characters.\n" +
                    "Only letters, digits, spaces, hyphens, underscores, and dots are allowed.",
                    ButtonType.OK);
            invalid.setTitle("Invalid Project Name");
            invalid.setHeaderText("Cannot create project");
            invalid.initOwner(stage);
            invalid.showAndWait();
            return;
        }

        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle("Choose Project Location");
        File dir = chooser.showDialog(stage);
        if (dir == null) return;

        String projectName = rawName;
        Path projectDir = dir.toPath().resolve(projectName.toLowerCase().replaceAll("\\s+", "-"));

        Project project = Project.create(projectDir, projectName);
        state.setProject(project);
        setupDeletionGuardListener(project);

        EditorScene editorScene = new EditorScene();
        editorScene.metadata().setDisplayName("Main");

        if (is2D) {
            project.writeExampleScript2D();
            project.buildSettings().setMode("2D");

            int camIdx = editorScene.addEntity("Camera");
            EditorScene.EntityData camEntity = editorScene.getEntity(camIdx);
            camEntity.components.get("Transform").getAsJsonArray("position").set(1,
                    new com.google.gson.JsonPrimitive(3f));
            camEntity.components.get("Transform").getAsJsonArray("position").set(2,
                    new com.google.gson.JsonPrimitive(10f));
            com.google.gson.JsonObject cam2d = EditorScene.defaultCamera();
            cam2d.addProperty("mode", "ORTHOGRAPHIC");
            cam2d.addProperty("orthoSize", 7f);
            camEntity.components.put("Camera", cam2d);

            int playerIdx = editorScene.addSpriteEntity("Player", "builtin:checker");
            EditorScene.EntityData player = editorScene.getEntity(playerIdx);
            player.components.get("Transform").getAsJsonArray("position").set(1,
                    new com.google.gson.JsonPrimitive(4f));
            player.components.put("RigidBody2D", EditorScene.defaultRigidBody2D());
            player.components.put("BoxCollider2D", EditorScene.defaultBoxCollider2D());
            player.components.put("Script", EditorScene.defaultScript("PlatformerController"));

            int groundIdx = editorScene.addSpriteEntity("Ground", "builtin:white");
            EditorScene.EntityData ground = editorScene.getEntity(groundIdx);
            ground.components.get("Transform").getAsJsonArray("position").set(1,
                    new com.google.gson.JsonPrimitive(-1f));
            ground.components.get("Transform").getAsJsonArray("scale").set(0,
                    new com.google.gson.JsonPrimitive(12f));
            ground.components.get("Sprite").addProperty("r", 0.3f);
            ground.components.get("Sprite").addProperty("g", 0.8f);
            ground.components.get("Sprite").addProperty("b", 0.3f);
            ground.components.get("Sprite").addProperty("layer", -1);
            com.google.gson.JsonObject groundRb = EditorScene.defaultRigidBody2D();
            groundRb.addProperty("kinematic", true);
            ground.components.put("RigidBody2D", groundRb);
            com.google.gson.JsonObject groundBc = EditorScene.defaultBoxCollider2D();
            groundBc.addProperty("halfWidth", 6f);
            ground.components.put("BoxCollider2D", groundBc);
        } else {
            project.writeExampleScript();

            int camIdx = editorScene.addEntity("Camera");
            EditorScene.EntityData camEntity = editorScene.getEntity(camIdx);
            camEntity.components.get("Transform").getAsJsonArray("position").set(0,
                    new com.google.gson.JsonPrimitive(0f));
            camEntity.components.get("Transform").getAsJsonArray("position").set(1,
                    new com.google.gson.JsonPrimitive(1f));
            camEntity.components.get("Transform").getAsJsonArray("position").set(2,
                    new com.google.gson.JsonPrimitive(4f));
            camEntity.components.put("Camera", EditorScene.defaultCamera());

            editorScene.addEntityWithMesh("Triangle", "builtin:triangle", "builtin:white");
            EditorScene.EntityData tri = editorScene.getEntity(1);
            tri.components.get("Transform").getAsJsonArray("position").set(0,
                    new com.google.gson.JsonPrimitive(-1.5f));

            int cubeIdx = editorScene.addEntityWithMesh("Cube", "builtin:cube", "builtin:checker");
            EditorScene.EntityData cube = editorScene.getEntity(cubeIdx);
            cube.components.get("Transform").getAsJsonArray("position").set(0,
                    new com.google.gson.JsonPrimitive(1.5f));
            cube.components.put("Script", EditorScene.defaultScript("PlayerController"));
        }

        state.setScene(editorScene);
        Path sceneFile = projectDir.resolve(project.defaultScene());
        state.setSceneFile(sceneFile);
        editorScene.save(sceneFile);
        project.setStartupSceneId(editorScene.metadata().id());
        project.save();

        state.log("Created project: " + projectName);
        state.log("Scene saved: " + project.defaultScene());

        recentManager.recordOpen(projectName, projectDir,
                project.buildSettings().mode());
        showEditor();
    }

    private void openExistingProject() {
        javafx.stage.FileChooser chooser = new javafx.stage.FileChooser();
        chooser.setTitle("Open JVEngine Project");
        chooser.getExtensionFilters().addAll(
                new javafx.stage.FileChooser.ExtensionFilter(
                        "JVEngine Projects", "*." + Project.PROJECT_FILE.substring(Project.PROJECT_FILE.lastIndexOf('.') + 1)),
                new javafx.stage.FileChooser.ExtensionFilter("All Files", "*.*"));
        File file = chooser.showOpenDialog(stage);
        if (file == null) return;

        openProjectFromPath(file.toPath().getParent());
    }

    private void openProjectFromPath(Path projectDir) {
        Path projectFile = Project.findProjectFile(projectDir);
        if (projectFile == null) {
            Alert alert = new Alert(Alert.AlertType.ERROR,
                    "No " + Project.PROJECT_FILE + " found in:\n" + projectDir, ButtonType.OK);
            alert.initOwner(stage);
            alert.showAndWait();
            return;
        }

        if (state.project() != null) {
            state.project().releaseLock();
        }

        Project project;
        try {
            project = Project.open(projectDir);
        } catch (RuntimeException e) {
            if (e.getMessage() != null && e.getMessage().contains("already open")) {
                Alert alert = new Alert(Alert.AlertType.ERROR,
                        "This project is already open in another editor instance.\n\n" + projectDir,
                        ButtonType.OK);
                alert.setTitle("Project Locked");
                alert.setHeaderText("Cannot open project");
                alert.initOwner(stage);
                alert.showAndWait();
                return;
            }
            throw e;
        }
        state.setProject(project);
        setupDeletionGuardListener(project);

        Path sceneFile = projectDir.resolve(project.defaultScene());
        state.setSceneFile(sceneFile);

        if (Files.exists(sceneFile)) {
            state.setScene(EditorScene.load(sceneFile));
            state.log("Loaded scene: " + project.defaultScene() + " (" + state.scene().entityCount() + " entities)");
        } else {
            state.setScene(new EditorScene());
            state.log("Scene file not found, created empty scene");
        }

        state.log("Opened project: " + project.name());
        recentManager.recordOpen(project.name(), projectDir,
                project.buildSettings().mode());
        showEditor();
    }

    private void setupDeletionGuardListener(Project project) {
        if (project.deletionGuard() != null) {
            project.deletionGuard().setExternalDeletionListener(relativePath -> {
                javafx.application.Platform.runLater(() -> {
                    state.log("WARNING: File externally deleted: " + relativePath);
                    Alert alert = new Alert(Alert.AlertType.WARNING,
                            "A project file was deleted externally:\n\n" + relativePath +
                            "\n\nThe project may be in an inconsistent state.\n" +
                            "Save your work and consider reloading the project.",
                            ButtonType.OK);
                    alert.setTitle("External Modification Detected");
                    alert.setHeaderText("Project file deleted");
                    alert.initOwner(stage);
                    alert.show();
                });
            });
        }
    }

    private void showEditor() {
        loadPlugins();

        hierarchyPanel = new SceneHierarchyPanel(state);
        hierarchyPanel.setOnHierarchyChanged(this::onSceneStructureChanged);
        inspectorPanel = new InspectorPanel(state, this::onSceneStructureChanged,
                desc -> undoManager.recordState(state, desc),
                () -> stage.getScene().getWindow());
        assetBrowserPanel = new AssetBrowserPanel(state);
        consolePanel = new ConsolePanel(state);
        profilerPanel = new ProfilerPanel();
        vcsPanel = new VersionControlPanel(state);

        MenuBar menuBar = createMenuBar();
        applyPluginMenuItems(menuBar);
        ToolBar toolBar = createToolBar();

        viewportPanel = new SceneViewportPanel(state);
        boolean is2D = state.project() != null &&
                "2D".equalsIgnoreCase(state.project().buildSettings().mode());
        viewportPanel.setMode2D(is2D);

        SplitPane centerSplit = new SplitPane(hierarchyPanel, viewportPanel, inspectorPanel);
        centerSplit.setDividerPositions(0.17, 0.75);

        TabPane bottomTabs = new TabPane();
        bottomTabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        Tab assetsTab = new Tab("Project Files", assetBrowserPanel);
        Tab consoleTab = new Tab("Console", consolePanel);
        Tab profilerTab = new Tab("Profiler", profilerPanel);
        Tab vcsTab = new Tab("Version Control", vcsPanel);
        bottomTabs.getTabs().addAll(assetsTab, consoleTab, profilerTab, vcsTab);

        for (EditorPluginContext ctx : editorPluginContexts) {
            for (EditorPluginContext.PanelRegistration panel : ctx.panels()) {
                bottomTabs.getTabs().add(new Tab(panel.title(), panel.factory().get()));
            }
        }

        SplitPane mainSplit = new SplitPane(centerSplit, bottomTabs);
        mainSplit.setOrientation(Orientation.VERTICAL);
        mainSplit.setDividerPositions(0.7);

        VBox root = new VBox(menuBar, toolBar, mainSplit);
        VBox.setVgrow(mainSplit, Priority.ALWAYS);

        Scene scene = new Scene(root);
        scene.getStylesheets().add(getClass().getResource("/styles/editor-dark.css").toExternalForm());

        scene.getAccelerators().put(
                new KeyCodeCombination(KeyCode.S, KeyCombination.CONTROL_DOWN),
                this::saveScene
        );
        scene.getAccelerators().put(
                new KeyCodeCombination(KeyCode.Z, KeyCombination.CONTROL_DOWN),
                this::performUndo
        );
        scene.getAccelerators().put(
                new KeyCodeCombination(KeyCode.Y, KeyCombination.CONTROL_DOWN),
                this::performRedo
        );
        scene.getAccelerators().put(
                new KeyCodeCombination(KeyCode.DELETE),
                this::deleteEntity
        );

        commandPalette = new CommandPalette();
        registerCommands();
        scene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.isControlDown() && event.isShiftDown() && event.getCode() == KeyCode.P) {
                commandPalette.show(stage);
                event.consume();
            }
        });

        stage.setScene(scene);
        updateTitle();

        hierarchyPanel.refresh();
        assetBrowserPanel.refresh();
        inspectorPanel.refresh();
        viewportPanel.refresh();
    }

    private void updateTitle() {
        String projectName = state.project() != null ? state.project().name() : "JVEngine";
        String sceneName = state.scene() != null ? state.scene().metadata().displayName() : "";
        String dirty = state.sceneDirtyProperty().get() ? " *" : "";
        if (!sceneName.isEmpty()) {
            stage.setTitle("JVEngine Editor — " + projectName + " — " + sceneName + dirty);
        } else {
            stage.setTitle("JVEngine Editor — " + projectName + dirty);
        }
    }

    private MenuBar createMenuBar() {
        Menu fileMenu = new Menu("File");
        MenuItem dashboard = new MenuItem("Back to Dashboard");
        dashboard.setOnAction(e -> showDashboard());
        MenuItem newProject = new MenuItem("New Project...");
        newProject.setOnAction(e -> createNewProject(false));
        MenuItem openProject = new MenuItem("Import Project...");
        openProject.setOnAction(e -> openExistingProject());
        MenuItem save = new MenuItem("Save");
        save.setAccelerator(new KeyCodeCombination(KeyCode.S, KeyCombination.CONTROL_DOWN));
        save.setOnAction(e -> saveScene());
        MenuItem exit = new MenuItem("Exit");
        exit.setOnAction(e -> stage.fireEvent(
                new javafx.stage.WindowEvent(stage, javafx.stage.WindowEvent.WINDOW_CLOSE_REQUEST)));
        fileMenu.getItems().addAll(dashboard, new SeparatorMenuItem(), newProject, openProject, new SeparatorMenuItem(), save, new SeparatorMenuItem(), exit);

        Menu editMenu = new Menu("Edit");
        MenuItem undoItem = new MenuItem("Undo");
        undoItem.setAccelerator(new KeyCodeCombination(KeyCode.Z, KeyCombination.CONTROL_DOWN));
        undoItem.setOnAction(e -> performUndo());
        undoItem.disableProperty().bind(undoManager.canUndoProperty().not());
        MenuItem redoItem = new MenuItem("Redo");
        redoItem.setAccelerator(new KeyCodeCombination(KeyCode.Y, KeyCombination.CONTROL_DOWN));
        redoItem.setOnAction(e -> performRedo());
        redoItem.disableProperty().bind(undoManager.canRedoProperty().not());
        editMenu.getItems().addAll(undoItem, redoItem);

        Menu sceneMenu = new Menu("Scene");
        MenuItem newScene = new MenuItem("New Scene...");
        newScene.setOnAction(e -> createNewScene());
        MenuItem openScene = new MenuItem("Open Scene...");
        openScene.setOnAction(e -> openSceneDialog());
        MenuItem renameScene = new MenuItem("Rename Scene...");
        renameScene.setOnAction(e -> renameCurrentScene());
        MenuItem duplicateScene = new MenuItem("Duplicate Scene...");
        duplicateScene.setOnAction(e -> duplicateCurrentScene());
        MenuItem deleteScene = new MenuItem("Delete Scene...");
        deleteScene.setOnAction(e -> deleteCurrentScene());
        MenuItem setStartup = new MenuItem("Set as Startup Scene");
        setStartup.setOnAction(e -> setStartupScene());
        MenuItem manageScenes = new MenuItem("Manage Scenes...");
        manageScenes.setOnAction(e -> showSceneManager());

        MenuItem addEmpty = new MenuItem("Add Empty Entity");
        addEmpty.setOnAction(e -> addEntity());
        MenuItem addWithMesh = new MenuItem("Add Entity with Mesh");
        addWithMesh.setOnAction(e -> addEntityWithMesh());
        MenuItem deleteEntity = new MenuItem("Delete Entity");
        deleteEntity.setAccelerator(new KeyCodeCombination(KeyCode.DELETE));
        deleteEntity.setOnAction(e -> this.deleteEntity());
        MenuItem savePrefab = new MenuItem("Save Entity as Prefab...");
        savePrefab.setOnAction(e -> saveEntityAsPrefab());
        MenuItem loadPrefab = new MenuItem("Instantiate Prefab...");
        loadPrefab.setOnAction(e -> instantiatePrefab());
        MenuItem importModel = new MenuItem("Import 3D Model...");
        importModel.setOnAction(e -> importModel());
        sceneMenu.getItems().addAll(
                newScene, openScene, renameScene, duplicateScene, deleteScene,
                new SeparatorMenuItem(), setStartup, manageScenes,
                new SeparatorMenuItem(),
                addEmpty, addWithMesh, new SeparatorMenuItem(),
                importModel, new SeparatorMenuItem(),
                savePrefab, loadPrefab, new SeparatorMenuItem(), deleteEntity);

        Menu buildMenu = new Menu("Build");
        MenuItem buildSettings = new MenuItem("Build Settings...");
        buildSettings.setOnAction(e -> showBuildSettings());
        MenuItem exportGame = new MenuItem("Export Game...");
        exportGame.setOnAction(e -> exportGame());
        buildMenu.getItems().addAll(buildSettings, new SeparatorMenuItem(), exportGame);

        Menu toolsMenu = new Menu("Tools");
        MenuItem sceneDiff = new MenuItem("Scene Diff...");
        sceneDiff.setOnAction(e -> showSceneDiff());
        toolsMenu.getItems().add(sceneDiff);

        Menu helpMenu = new Menu("Help");
        MenuItem about = new MenuItem("About");
        about.setOnAction(e -> {
            Alert dlg = new Alert(Alert.AlertType.INFORMATION,
                    "JVEngine Editor v0.1.0\nA modern Java + Vulkan game engine.", ButtonType.OK);
            dlg.setTitle("About JVEngine");
            dlg.setHeaderText("JVEngine Editor");
            dlg.initOwner(stage);
            dlg.showAndWait();
        });
        helpMenu.getItems().add(about);

        return new MenuBar(fileMenu, editMenu, sceneMenu, buildMenu, toolsMenu, helpMenu);
    }

    private ToolBar createToolBar() {
        Button addEntityBtn = new Button("Add Entity");
        addEntityBtn.setOnAction(e -> addEntityWithMesh());

        Button deleteEntityBtn = new Button("Delete");
        deleteEntityBtn.setOnAction(e -> deleteEntity());

        playButton = new Button("Play");
        playButton.getStyleClass().add("play-button");
        playButton.setOnAction(e -> startPreview());

        stopButton = new Button("Stop");
        stopButton.getStyleClass().add("stop-button");
        stopButton.setDisable(true);
        stopButton.setOnAction(e -> stopPreview());

        state.previewRunningProperty().addListener((obs, oldVal, newVal) -> {
            playButton.setDisable(newVal);
            stopButton.setDisable(!newVal);
        });

        Button undoBtn = new Button("Undo");
        undoBtn.setOnAction(e -> performUndo());
        undoBtn.disableProperty().bind(undoManager.canUndoProperty().not());
        Button redoBtn = new Button("Redo");
        redoBtn.setOnAction(e -> performRedo());
        redoBtn.disableProperty().bind(undoManager.canRedoProperty().not());

        Button saveBtn = new Button("Save");
        saveBtn.setOnAction(e -> saveScene());

        return new ToolBar(
                undoBtn, redoBtn,
                new Separator(),
                addEntityBtn, deleteEntityBtn,
                new Separator(),
                playButton, stopButton,
                new Separator(),
                saveBtn
        );
    }

    private void addEntity() {
        if (state.scene() == null) return;
        undoManager.recordState(state, "Add Entity");
        int index = state.scene().addEntity("New Entity");
        state.markDirty();
        state.selectEntity(index);
        hierarchyPanel.refresh();
        viewportPanel.refresh();
        state.log("Added entity: New Entity");
    }

    private void addEntityWithMesh() {
        if (state.scene() == null) return;
        undoManager.recordState(state, "Add Entity with Mesh");
        int index = state.scene().addEntityWithMesh("New Entity", "builtin:cube", "builtin:white");
        state.markDirty();
        state.selectEntity(index);
        hierarchyPanel.refresh();
        viewportPanel.refresh();
        state.log("Added entity with mesh: New Entity");
    }

    private void deleteEntity() {
        if (state.scene() == null) return;
        List<Integer> selected = new ArrayList<>(state.selectedEntities());
        if (selected.isEmpty()) return;

        undoManager.recordState(state, "Delete Entity");
        selected.sort(java.util.Collections.reverseOrder());
        for (int idx : selected) {
            if (idx >= 0 && idx < state.scene().entityCount()) {
                state.log("Deleted entity: " + state.scene().getEntity(idx).name);
                state.scene().removeEntity(idx);
            }
        }
        state.markDirty();
        state.selectEntity(-1);
        hierarchyPanel.refresh();
        inspectorPanel.refresh();
        viewportPanel.refresh();
    }

    private void importModel() {
        if (state.scene() == null || state.project() == null) return;

        javafx.stage.FileChooser chooser = new javafx.stage.FileChooser();
        chooser.setTitle("Import 3D Model");
        chooser.getExtensionFilters().addAll(
                new javafx.stage.FileChooser.ExtensionFilter("3D Models", "*.glb", "*.gltf"),
                new javafx.stage.FileChooser.ExtensionFilter("All Files", "*.*"));
        File file = chooser.showOpenDialog(stage);
        if (file == null) return;

        Path modelsDir = state.project().assetsDir().resolve("models");
        try {
            java.nio.file.Files.createDirectories(modelsDir);
            Path target = modelsDir.resolve(file.getName());
            if (!java.nio.file.Files.exists(target)) {
                java.nio.file.Files.copy(file.toPath(), target);
            }
            String modelPath = state.project().projectDir()
                    .relativize(target).toString().replace('\\', '/');
            String meshName = file.getName().replaceFirst("\\.[^.]+$", "");

            undoManager.recordState(state, "Import Model");
            int index = state.scene().addEntityWithMesh(meshName, meshName, "builtin:white");
            EditorScene.EntityData entity = state.scene().getEntity(index);
            entity.components.get("MeshRenderer").addProperty("modelFile", modelPath);
            state.markDirty();
            state.selectEntity(index);
            hierarchyPanel.refresh();
            inspectorPanel.refresh();
            viewportPanel.refresh();
            state.log("Imported model: " + file.getName() + " as entity '" + meshName + "'");
        } catch (Exception ex) {
            state.log("Failed to import model: " + ex.getMessage());
        }
    }

    private void performUndo() {
        if (state.scene() == null) return;
        undoManager.undo(state);
        hierarchyPanel.refresh();
        inspectorPanel.refresh();
        viewportPanel.refresh();
        state.log("Undo");
    }

    private void performRedo() {
        if (state.scene() == null) return;
        undoManager.redo(state);
        hierarchyPanel.refresh();
        inspectorPanel.refresh();
        viewportPanel.refresh();
        state.log("Redo");
    }

    void recordUndoState(String description) {
        undoManager.recordState(state, description);
    }

    private void saveScene() {
        if (state.scene() == null || state.sceneFile() == null) return;
        state.scene().save(state.sceneFile());
        state.project().save();
        state.markClean();
        updateTitle();
        state.log("Scene saved: " + state.sceneFile().getFileName());
    }

    private void startPreview() {
        if (state.scene() == null || state.sceneFile() == null) return;

        saveScene();
        state.log("Starting preview...");

        previewRunner = new PreviewRunner(
                state.sceneFile(),
                state.project().scriptsDir(),
                state.project().classesDir(),
                () -> {
                    state.setPreviewRunning(false);
                    state.log("Preview stopped");
                },
                messages -> messages.forEach(state::log)
        );

        state.setPreviewRunning(true);
        previewRunner.start();
    }

    private void stopPreview() {
        if (previewRunner != null) {
            previewRunner.stop();
        }
    }

    private void onSceneStructureChanged() {
        hierarchyPanel.refresh();
        viewportPanel.refresh();
    }

    private void registerCommands() {
        commandPalette.register("Save", "File", this::saveScene);
        commandPalette.register("Back to Dashboard", "File", this::showDashboard);
        commandPalette.register("Undo", "Edit", this::performUndo);
        commandPalette.register("Redo", "Edit", this::performRedo);
        commandPalette.register("New Scene", "Scene", this::createNewScene);
        commandPalette.register("Open Scene", "Scene", this::openSceneDialog);
        commandPalette.register("Rename Scene", "Scene", this::renameCurrentScene);
        commandPalette.register("Duplicate Scene", "Scene", this::duplicateCurrentScene);
        commandPalette.register("Delete Scene", "Scene", this::deleteCurrentScene);
        commandPalette.register("Set Startup Scene", "Scene", this::setStartupScene);
        commandPalette.register("Manage Scenes", "Scene", this::showSceneManager);
        commandPalette.register("Add Empty Entity", "Scene", this::addEntity);
        commandPalette.register("Add Entity with Mesh", "Scene", this::addEntityWithMesh);
        commandPalette.register("Delete Entity", "Scene", this::deleteEntity);
        commandPalette.register("Play Preview", "Preview", this::startPreview);
        commandPalette.register("Stop Preview", "Preview", this::stopPreview);
        commandPalette.register("Export Game", "Build", this::exportGame);
        commandPalette.register("Build Settings", "Build", this::showBuildSettings);
        commandPalette.register("Save Entity as Prefab", "Scene", this::saveEntityAsPrefab);
        commandPalette.register("Instantiate Prefab", "Scene", this::instantiatePrefab);
        commandPalette.register("Scene Diff", "Tools", this::showSceneDiff);
        commandPalette.register("Import 3D Model", "Scene", this::importModel);
    }

    private void showBuildSettings() {
        if (state.project() == null) return;

        BuildSettings bs = state.project().buildSettings();
        Project project = state.project();

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Build Settings");
        dialog.setHeaderText("Configure game export settings");
        dialog.initOwner(stage);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);
        grid.setPadding(new Insets(16));

        TextField titleField = new TextField(bs.resolveGameTitle(project.name()));
        TextField versionField = new TextField(bs.version());
        Spinner<Integer> widthSpinner = new Spinner<>(320, 7680, bs.windowWidth(), 10);
        widthSpinner.setEditable(true);
        Spinner<Integer> heightSpinner = new Spinner<>(240, 4320, bs.windowHeight(), 10);
        heightSpinner.setEditable(true);
        ComboBox<String> modeCombo = new ComboBox<>();
        modeCombo.getItems().addAll("3D", "2D");
        modeCombo.setValue(bs.mode());
        TextField sceneField = new TextField(bs.resolveMainScene(project.defaultScene()));

        TextField iconField = new TextField(bs.iconPath());
        Button browseIcon = new Button("...");
        browseIcon.setOnAction(ev -> {
            FileChooser fc = new FileChooser();
            fc.setTitle("Select Icon");
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Images", "*.png", "*.ico", "*.jpg"));
            File file = fc.showOpenDialog(stage);
            if (file != null) iconField.setText(file.getAbsolutePath());
        });
        HBox iconRow = new HBox(4, iconField, browseIcon);
        HBox.setHgrow(iconField, Priority.ALWAYS);

        CheckBox bundleJreCheck = new CheckBox("Bundle JRE (jlink)");
        bundleJreCheck.setSelected(bs.bundleJre());

        CheckBox winCheck = new CheckBox("Windows");
        CheckBox linuxCheck = new CheckBox("Linux");
        CheckBox macCheck = new CheckBox("macOS");
        winCheck.setSelected(bs.targetPlatforms().contains("windows"));
        linuxCheck.setSelected(bs.targetPlatforms().contains("linux"));
        macCheck.setSelected(bs.targetPlatforms().contains("macos"));
        HBox platformRow = new HBox(8, winCheck, linuxCheck, macCheck);

        grid.add(new Label("Game Title:"), 0, 0);      grid.add(titleField, 1, 0);
        grid.add(new Label("Version:"), 0, 1);          grid.add(versionField, 1, 1);
        grid.add(new Label("Window Width:"), 0, 2);     grid.add(widthSpinner, 1, 2);
        grid.add(new Label("Window Height:"), 0, 3);    grid.add(heightSpinner, 1, 3);
        grid.add(new Label("Mode:"), 0, 4);             grid.add(modeCombo, 1, 4);
        grid.add(new Label("Main Scene:"), 0, 5);       grid.add(sceneField, 1, 5);
        grid.add(new Label("Icon:"), 0, 6);             grid.add(iconRow, 1, 6);
        grid.add(new Label(""), 0, 7);                  grid.add(bundleJreCheck, 1, 7);
        grid.add(new Label("Platforms:"), 0, 8);         grid.add(platformRow, 1, 8);

        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            bs.setGameTitle(titleField.getText().trim());
            bs.setVersion(versionField.getText().trim());
            bs.setWindowWidth(widthSpinner.getValue());
            bs.setWindowHeight(heightSpinner.getValue());
            bs.setMode(modeCombo.getValue());
            bs.setMainScene(sceneField.getText().trim());
            bs.setIconPath(iconField.getText().trim());
            bs.setBundleJre(bundleJreCheck.isSelected());

            java.util.List<String> platforms = new ArrayList<>();
            if (winCheck.isSelected()) platforms.add("windows");
            if (linuxCheck.isSelected()) platforms.add("linux");
            if (macCheck.isSelected()) platforms.add("macos");
            if (platforms.isEmpty()) platforms.add(BuildSettings.currentPlatform());
            bs.setTargetPlatforms(platforms);

            project.save();
            state.log("Build settings saved");
        }
    }

    private void exportGame() {
        if (state.project() == null) return;

        saveScene();

        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle("Choose Export Location");
        File dir = chooser.showDialog(stage);
        if (dir == null) return;

        Path outputDir = dir.toPath();
        state.log("Exporting game...");

        Thread exportThread = new Thread(() -> {
            GameExporter.ExportResult result = GameExporter.export(
                    state.project(),
                    state.project().buildSettings(),
                    outputDir,
                    msg -> Platform.runLater(() -> state.log("[Export] " + msg))
            );

            Platform.runLater(() -> {
                for (String msg : result.messages()) {
                    state.log("[Export] " + msg);
                }
                if (result.success()) {
                    Alert alert = new Alert(Alert.AlertType.INFORMATION,
                            "Game exported to:\n" + result.outputDir().toAbsolutePath(),
                            ButtonType.OK);
                    alert.setTitle("Export Complete");
                    alert.setHeaderText("Game Exported Successfully");
                    alert.initOwner(stage);
                    alert.showAndWait();
                } else {
                    Alert alert = new Alert(Alert.AlertType.ERROR,
                            "Export failed. Check the console for details.",
                            ButtonType.OK);
                    alert.setTitle("Export Failed");
                    alert.initOwner(stage);
                    alert.showAndWait();
                }
            });
        }, "JVEngine-Export");
        exportThread.setDaemon(true);
        exportThread.start();
    }

    private void loadPlugins() {
        if (state.project() == null) return;

        editorPluginContexts.clear();
        pluginManager = new PluginManager(state.project().pluginsDir());
        pluginManager.discoverAndLoad();
        pluginManager.enableAll();

        for (PluginManager.LoadedPlugin lp : pluginManager.allPlugins()) {
            if (lp.plugin() instanceof EditorPlugin editorPlugin) {
                EditorPluginContext ctx = new EditorPluginContext();
                editorPlugin.onEditorLoad(ctx);
                editorPluginContexts.add(ctx);
            }
        }

        int count = pluginManager.pluginCount();
        if (count > 0) {
            state.log("Loaded " + count + " plugin(s)");
        }
    }

    private void applyPluginMenuItems(MenuBar menuBar) {
        for (EditorPluginContext ctx : editorPluginContexts) {
            for (EditorPluginContext.MenuRegistration reg : ctx.menuItems()) {
                Menu targetMenu = null;
                for (Menu menu : menuBar.getMenus()) {
                    if (menu.getText().equals(reg.menu())) {
                        targetMenu = menu;
                        break;
                    }
                }
                if (targetMenu == null) {
                    targetMenu = new Menu(reg.menu());
                    menuBar.getMenus().add(menuBar.getMenus().size() - 1, targetMenu);
                }
                MenuItem item = new MenuItem(reg.label());
                item.setOnAction(e -> reg.action().run());
                targetMenu.getItems().add(item);
            }
        }
    }

    private void saveEntityAsPrefab() {
        if (state.scene() == null || state.project() == null) return;
        int selected = state.selectedEntity();
        if (selected < 0) {
            state.log("No entity selected to save as prefab");
            return;
        }

        EditorScene.EntityData entity = state.scene().getEntity(selected);

        TextInputDialog dialog = new TextInputDialog(entity.name);
        dialog.setTitle("Save as Prefab");
        dialog.setHeaderText("Save entity as a reusable prefab");
        dialog.setContentText("Prefab name:");
        dialog.initOwner(stage);

        Optional<String> result = dialog.showAndWait();
        if (result.isEmpty() || result.get().isBlank()) return;

        String prefabName = result.get().trim();
        Prefab prefab = new Prefab(prefabName);
        for (var entry : entity.components.entrySet()) {
            prefab.addComponent(entry.getKey(), entry.getValue());
        }

        Path prefabsDir = state.project().projectDir().resolve("prefabs");
        String safeName = prefabName.toLowerCase().replaceAll("[^a-z0-9_-]", "_");
        Path prefabFile = prefabsDir.resolve(safeName + ".prefab.json");
        prefab.save(prefabFile);

        state.log("Saved prefab: " + prefabFile.getFileName());
    }

    private void instantiatePrefab() {
        if (state.scene() == null || state.project() == null) return;

        Path prefabsDir = state.project().projectDir().resolve("prefabs");
        if (!Files.isDirectory(prefabsDir)) {
            state.log("No prefabs directory found");
            return;
        }

        javafx.stage.FileChooser chooser = new javafx.stage.FileChooser();
        chooser.setTitle("Select Prefab");
        chooser.setInitialDirectory(prefabsDir.toFile());
        chooser.getExtensionFilters().add(
                new javafx.stage.FileChooser.ExtensionFilter("Prefab Files", "*.prefab.json"));
        File file = chooser.showOpenDialog(stage);
        if (file == null) return;

        Prefab prefab = Prefab.load(file.toPath());
        undoManager.recordState(state, "Instantiate Prefab");
        int index = state.scene().addEntity(prefab.name());
        EditorScene.EntityData entity = state.scene().getEntity(index);
        entity.components.clear();
        for (var entry : prefab.components().entrySet()) {
            entity.components.put(entry.getKey(), entry.getValue().deepCopy());
        }

        state.markDirty();
        state.selectEntity(index);
        hierarchyPanel.refresh();
        viewportPanel.refresh();
        state.log("Instantiated prefab: " + prefab.name());
    }

    private void showSceneDiff() {
        if (state.project() == null) return;

        javafx.stage.FileChooser chooser = new javafx.stage.FileChooser();
        chooser.setTitle("Select First Scene File (A)");
        Path scenesDir = state.project().scenesDir();
        if (Files.isDirectory(scenesDir)) {
            chooser.setInitialDirectory(scenesDir.toFile());
        }
        chooser.getExtensionFilters().add(
                new javafx.stage.FileChooser.ExtensionFilter("Scene Files", "*.scene.json"));
        File fileA = chooser.showOpenDialog(stage);
        if (fileA == null) return;

        chooser.setTitle("Select Second Scene File (B)");
        File fileB = chooser.showOpenDialog(stage);
        if (fileB == null) return;

        SceneDiffPanel diffPanel = new SceneDiffPanel();
        diffPanel.showDiff(fileA.toPath(), fileB.toPath());

        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Scene Diff");
        dialog.setHeaderText(fileA.getName() + " vs " + fileB.getName());
        dialog.initOwner(stage);
        dialog.getDialogPane().setContent(diffPanel);
        dialog.getDialogPane().setPrefSize(700, 500);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.showAndWait();
    }

    private void createNewScene() {
        if (state.project() == null) return;

        if (state.sceneDirtyProperty().get()) {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "Save current scene before creating a new one?",
                    ButtonType.YES, ButtonType.NO, ButtonType.CANCEL);
            confirm.setTitle("Save Scene");
            confirm.initOwner(stage);
            Optional<ButtonType> result = confirm.showAndWait();
            if (result.isEmpty() || result.get() == ButtonType.CANCEL) return;
            if (result.get() == ButtonType.YES) saveScene();
        }

        TextInputDialog dialog = new TextInputDialog("New Scene");
        dialog.setTitle("New Scene");
        dialog.setHeaderText("Create a new scene");
        dialog.setContentText("Scene name:");
        dialog.initOwner(stage);

        Optional<String> result = dialog.showAndWait();
        if (result.isEmpty() || result.get().isBlank()) return;

        String sceneName = result.get().trim();
        String safeName = sceneName.toLowerCase().replaceAll("[^a-z0-9_-]", "_");
        Path sceneFile = state.project().scenesDir().resolve(safeName + ".scene.json");

        if (Files.exists(sceneFile)) {
            Alert alert = new Alert(Alert.AlertType.ERROR,
                    "A scene file already exists at:\n" + sceneFile.getFileName(), ButtonType.OK);
            alert.initOwner(stage);
            alert.showAndWait();
            return;
        }

        EditorScene newScene = new EditorScene();
        newScene.metadata().setDisplayName(sceneName);
        newScene.save(sceneFile);

        state.setScene(newScene);
        state.setSceneFile(sceneFile);
        state.markClean();
        state.selectEntity(-1);

        hierarchyPanel.refresh();
        inspectorPanel.refresh();
        viewportPanel.refresh();
        state.log("Created new scene: " + sceneName);
    }

    private void openSceneDialog() {
        if (state.project() == null) return;

        if (state.sceneDirtyProperty().get()) {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "Save current scene before opening another?",
                    ButtonType.YES, ButtonType.NO, ButtonType.CANCEL);
            confirm.setTitle("Save Scene");
            confirm.initOwner(stage);
            Optional<ButtonType> result = confirm.showAndWait();
            if (result.isEmpty() || result.get() == ButtonType.CANCEL) return;
            if (result.get() == ButtonType.YES) saveScene();
        }

        Path scenesDir = state.project().scenesDir();
        if (!Files.isDirectory(scenesDir)) {
            state.log("No scenes directory found");
            return;
        }

        List<Path> sceneFiles = new ArrayList<>();
        try (var stream = Files.walk(scenesDir)) {
            stream.filter(p -> p.toString().endsWith(".scene.json"))
                    .forEach(sceneFiles::add);
        } catch (Exception e) {
            state.log("Failed to list scenes: " + e.getMessage());
            return;
        }

        if (sceneFiles.isEmpty()) {
            state.log("No scene files found");
            return;
        }

        ChoiceDialog<String> dialog = new ChoiceDialog<>();
        dialog.setTitle("Open Scene");
        dialog.setHeaderText("Select a scene to open");
        dialog.initOwner(stage);

        List<String> labels = new ArrayList<>();
        for (Path f : sceneFiles) {
            SceneMetadata meta = SceneSerializer.readMetadata(f);
            String label = (meta != null ? meta.displayName() : f.getFileName().toString())
                    + " (" + state.project().projectDir().relativize(f) + ")";
            labels.add(label);
        }
        dialog.getItems().addAll(labels);
        if (!labels.isEmpty()) dialog.setSelectedItem(labels.getFirst());

        Optional<String> result = dialog.showAndWait();
        if (result.isEmpty()) return;

        int idx = labels.indexOf(result.get());
        if (idx < 0) return;

        Path selectedFile = sceneFiles.get(idx);
        loadSceneFile(selectedFile);
    }

    private void loadSceneFile(Path sceneFile) {
        if (!Files.exists(sceneFile)) {
            state.log("Scene file not found: " + sceneFile);
            return;
        }

        EditorScene loaded = EditorScene.load(sceneFile);
        state.setScene(loaded);
        state.setSceneFile(sceneFile);
        state.markClean();
        state.selectEntity(-1);

        hierarchyPanel.refresh();
        inspectorPanel.refresh();
        viewportPanel.refresh();
        updateTitle();
        state.log("Opened scene: " + loaded.metadata().displayName()
                + " (" + sceneFile.getFileName() + ")");
    }

    private void renameCurrentScene() {
        if (state.scene() == null) return;

        TextInputDialog dialog = new TextInputDialog(state.scene().metadata().displayName());
        dialog.setTitle("Rename Scene");
        dialog.setHeaderText("Rename the current scene");
        dialog.setContentText("New name:");
        dialog.initOwner(stage);

        Optional<String> result = dialog.showAndWait();
        if (result.isEmpty() || result.get().isBlank()) return;

        state.scene().metadata().setDisplayName(result.get().trim());
        state.markDirty();
        state.log("Renamed scene to: " + result.get().trim());
    }

    private void duplicateCurrentScene() {
        if (state.scene() == null || state.sceneFile() == null || state.project() == null) return;

        String baseName = state.scene().metadata().displayName() + " (copy)";
        TextInputDialog dialog = new TextInputDialog(baseName);
        dialog.setTitle("Duplicate Scene");
        dialog.setHeaderText("Create a copy of the current scene");
        dialog.setContentText("New scene name:");
        dialog.initOwner(stage);

        Optional<String> result = dialog.showAndWait();
        if (result.isEmpty() || result.get().isBlank()) return;

        String newName = result.get().trim();
        String safeName = newName.toLowerCase().replaceAll("[^a-z0-9_-]", "_");
        Path newFile = state.project().scenesDir().resolve(safeName + ".scene.json");

        if (Files.exists(newFile)) {
            Alert alert = new Alert(Alert.AlertType.ERROR,
                    "A scene file already exists at:\n" + newFile.getFileName(), ButtonType.OK);
            alert.initOwner(stage);
            alert.showAndWait();
            return;
        }

        saveScene();

        EditorScene duplicate = EditorScene.load(state.sceneFile());
        duplicate.setMetadata(SceneMetadata.withName(newName));
        duplicate.save(newFile);

        state.setScene(duplicate);
        state.setSceneFile(newFile);
        state.markClean();
        state.selectEntity(-1);

        hierarchyPanel.refresh();
        inspectorPanel.refresh();
        viewportPanel.refresh();
        state.log("Duplicated scene as: " + newName);
    }

    private void deleteCurrentScene() {
        if (state.scene() == null || state.sceneFile() == null || state.project() == null) return;

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete the scene file?\n" + state.sceneFile().getFileName()
                        + "\n\nThis cannot be undone.",
                ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Delete Scene");
        confirm.initOwner(stage);

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isEmpty() || result.get() != ButtonType.YES) return;

        Path fileToDelete = state.sceneFile();
        try {
            state.project().deleteProjectFile(fileToDelete);
            state.log("Deleted scene: " + fileToDelete.getFileName());
        } catch (Exception e) {
            state.log("Failed to delete scene: " + e.getMessage());
            return;
        }

        Path defaultSceneFile = state.project().projectDir()
                .resolve(state.project().defaultScene());
        if (Files.exists(defaultSceneFile) && !defaultSceneFile.equals(fileToDelete)) {
            loadSceneFile(defaultSceneFile);
        } else {
            EditorScene emptyScene = new EditorScene();
            Path newFile = state.project().scenesDir().resolve("main.scene.json");
            emptyScene.metadata().setDisplayName("Main");
            emptyScene.save(newFile);
            state.setScene(emptyScene);
            state.setSceneFile(newFile);
            state.markClean();
            state.selectEntity(-1);
            hierarchyPanel.refresh();
            inspectorPanel.refresh();
            viewportPanel.refresh();
        }
    }

    private void setStartupScene() {
        if (state.scene() == null || state.sceneFile() == null || state.project() == null) return;

        String sceneId = state.scene().metadata().id();
        String relativePath = state.project().projectDir()
                .relativize(state.sceneFile()).toString().replace('\\', '/');

        state.project().setStartupSceneId(sceneId);
        state.project().setDefaultScene(relativePath);
        state.project().save();
        state.log("Set startup scene: " + state.scene().metadata().displayName()
                + " (id: " + sceneId + ")");
    }

    private void showSceneManager() {
        if (state.project() == null) return;

        Path scenesDir = state.project().scenesDir();
        if (!Files.isDirectory(scenesDir)) {
            state.log("No scenes directory found");
            return;
        }

        List<Path> sceneFiles = new ArrayList<>();
        try (var stream = Files.walk(scenesDir)) {
            stream.filter(p -> p.toString().endsWith(".scene.json"))
                    .forEach(sceneFiles::add);
        } catch (Exception e) {
            state.log("Failed to list scenes: " + e.getMessage());
            return;
        }

        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Scene Manager");
        dialog.setHeaderText("Manage project scenes");
        dialog.initOwner(stage);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        VBox content = new VBox(8);
        content.setPadding(new Insets(12));

        String startupId = state.project().startupSceneId();

        for (Path f : sceneFiles) {
            SceneMetadata meta = SceneSerializer.readMetadata(f);
            String name = meta != null ? meta.displayName() : f.getFileName().toString();
            String id = meta != null ? meta.id() : "";
            String relativePath = state.project().projectDir().relativize(f).toString().replace('\\', '/');
            boolean isStartup = id.equals(startupId);

            Label nameLabel = new Label(name + (isStartup ? " [STARTUP]" : ""));
            nameLabel.setStyle("-fx-font-weight: " + (isStartup ? "bold" : "normal") + ";");
            Label pathLabel = new Label(relativePath);
            pathLabel.setStyle("-fx-text-fill: #888; -fx-font-size: 11;");
            Label idLabel = new Label("ID: " + id);
            idLabel.setStyle("-fx-text-fill: #666; -fx-font-size: 10;");

            Button openBtn = new Button("Open");
            openBtn.setOnAction(ev -> {
                dialog.close();
                if (state.sceneDirtyProperty().get()) saveScene();
                loadSceneFile(f);
            });

            VBox info = new VBox(2, nameLabel, pathLabel, idLabel);
            HBox.setHgrow(info, Priority.ALWAYS);
            HBox row = new HBox(8, info, openBtn);
            row.setStyle("-fx-padding: 6; -fx-border-color: #333; -fx-border-radius: 4; -fx-background-color: #2a2a2a; -fx-background-radius: 4;");
            content.getChildren().add(row);
        }

        if (sceneFiles.isEmpty()) {
            content.getChildren().add(new Label("No scenes found in project."));
        }

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setPrefSize(500, 400);

        dialog.getDialogPane().setContent(scroll);
        dialog.showAndWait();
    }

    private void showEditorSettings() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Editor Settings");
        dialog.setHeaderText("JVEngine Editor Preferences");
        dialog.initOwner(stage);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));

        Spinner<Integer> widthSpinner = new Spinner<>(640, 7680, 1280, 10);
        widthSpinner.setEditable(true);
        widthSpinner.setPrefWidth(120);
        Spinner<Integer> heightSpinner = new Spinner<>(480, 4320, 720, 10);
        heightSpinner.setEditable(true);
        heightSpinner.setPrefWidth(120);

        grid.add(new Label("Default Window Width:"), 0, 0);
        grid.add(widthSpinner, 1, 0);
        grid.add(new Label("Default Window Height:"), 0, 1);
        grid.add(heightSpinner, 1, 1);

        Label versionInfo = new Label("Engine Version: v0.1.0");
        versionInfo.setStyle("-fx-text-fill: #888; -fx-font-size: 11;");
        grid.add(versionInfo, 0, 3, 2, 1);

        Label javaInfo = new Label("Java: " + System.getProperty("java.version") +
                " | OS: " + System.getProperty("os.name"));
        javaInfo.setStyle("-fx-text-fill: #666; -fx-font-size: 10;");
        grid.add(javaInfo, 0, 4, 2, 1);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().setPrefWidth(420);
        dialog.showAndWait();
    }

    @Override
    public void stop() {
        if (previewRunner != null) {
            previewRunner.stop();
        }
        if (profilerPanel != null) {
            profilerPanel.stopTimer();
        }
        if (pluginManager != null) {
            pluginManager.disableAll();
        }
        if (state.project() != null) {
            state.project().releaseLock();
        }
    }
}

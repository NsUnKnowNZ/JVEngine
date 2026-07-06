package com.jvengine.editor;

import com.jvengine.core.build.BuildSettings;
import com.jvengine.core.build.GameExporter;
import com.jvengine.core.plugin.PluginManager;
import com.jvengine.core.prefab.Prefab;
import com.jvengine.core.project.Project;
import com.jvengine.core.project.ProjectTemplate;
import com.jvengine.editor.panels.*;
import com.jvengine.editor.plugin.EditorPlugin;
import com.jvengine.editor.plugin.EditorPluginContext;
import com.jvengine.editor.preview.PreviewRunner;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.*;
import javafx.stage.DirectoryChooser;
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

    private SceneHierarchyPanel hierarchyPanel;
    private InspectorPanel inspectorPanel;
    private AssetBrowserPanel assetBrowserPanel;
    private ConsolePanel consolePanel;
    private ProfilerPanel profilerPanel;
    private VersionControlPanel vcsPanel;
    private PreviewRunner previewRunner;

    private Button playButton;
    private Button stopButton;
    private PluginManager pluginManager;
    private final List<EditorPluginContext> editorPluginContexts = new ArrayList<>();

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        this.state = new EditorState();

        stage.setTitle("JVEngine Editor");
        stage.setWidth(1400);
        stage.setHeight(900);

        showDashboard();
        stage.show();
    }

    private void showDashboard() {
        VBox dashboard = new VBox(16);
        dashboard.setAlignment(Pos.CENTER);
        dashboard.getStyleClass().add("dashboard-root");
        dashboard.setPadding(new Insets(60));

        Label title = new Label("JVEngine");
        title.getStyleClass().add("dashboard-title");

        Label subtitle = new Label("A Modern Java Game Engine");
        subtitle.getStyleClass().add("dashboard-subtitle");

        Region spacer = new Region();
        spacer.setPrefHeight(20);

        Label templatesLabel = new Label("Create New Project");
        templatesLabel.getStyleClass().add("dashboard-subtitle");
        templatesLabel.setStyle("-fx-font-size: 16px;");

        VBox templateButtons = new VBox(8);
        templateButtons.setAlignment(Pos.CENTER);
        for (ProjectTemplate template : ProjectTemplate.ALL) {
            Button btn = new Button(template.name());
            btn.getStyleClass().add("dashboard-button");
            btn.setOnAction(e -> createNewProjectFromTemplate(template));
            Label desc = new Label(template.description());
            desc.setStyle("-fx-text-fill: #999; -fx-font-size: 11px;");
            desc.setMaxWidth(400);
            desc.setWrapText(true);
            templateButtons.getChildren().addAll(btn, desc);
        }

        Region spacer2 = new Region();
        spacer2.setPrefHeight(10);

        Button openProjectBtn = new Button("Open Project");
        openProjectBtn.getStyleClass().add("dashboard-button");
        openProjectBtn.setOnAction(e -> openExistingProject());

        dashboard.getChildren().addAll(title, subtitle, spacer, templatesLabel, templateButtons, spacer2, openProjectBtn);

        Scene scene = new Scene(dashboard);
        scene.getStylesheets().add(getClass().getResource("/styles/editor-dark.css").toExternalForm());
        stage.setScene(scene);
    }

    private void createNewProjectFromTemplate(ProjectTemplate template) {
        createNewProject(template.is2D());
    }

    private void createNewProject(boolean is2D) {
        TextInputDialog nameDialog = new TextInputDialog("My Project");
        nameDialog.setTitle("New Project");
        nameDialog.setHeaderText("Create a New Project");
        nameDialog.setContentText("Project name:");
        nameDialog.initOwner(stage);

        Optional<String> nameResult = nameDialog.showAndWait();
        if (nameResult.isEmpty() || nameResult.get().isBlank()) return;

        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle("Choose Project Location");
        File dir = chooser.showDialog(stage);
        if (dir == null) return;

        String projectName = nameResult.get().trim();
        Path projectDir = dir.toPath().resolve(projectName.toLowerCase().replaceAll("\\s+", "-"));

        Project project = Project.create(projectDir, projectName);
        state.setProject(project);

        EditorScene editorScene = new EditorScene();

        if (is2D) {
            project.writeExampleScript2D();
            project.buildSettings().setMode("2D");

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

            editorScene.addEntityWithMesh("Triangle", "builtin:triangle", "builtin:white");
            EditorScene.EntityData tri = editorScene.getEntity(0);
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
        project.save();

        state.log("Created project: " + projectName);
        state.log("Scene saved: " + project.defaultScene());

        showEditor();
    }

    private void openExistingProject() {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle("Open Project Directory");
        File dir = chooser.showDialog(stage);
        if (dir == null) return;

        Path projectDir = dir.toPath();
        Path projectFile = projectDir.resolve("project.jvengine.json");
        if (!Files.exists(projectFile)) {
            Alert alert = new Alert(Alert.AlertType.ERROR,
                    "No project.jvengine.json found in the selected directory.", ButtonType.OK);
            alert.initOwner(stage);
            alert.showAndWait();
            return;
        }

        Project project = Project.open(projectDir);
        state.setProject(project);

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
        showEditor();
    }

    private void showEditor() {
        loadPlugins();

        hierarchyPanel = new SceneHierarchyPanel(state);
        inspectorPanel = new InspectorPanel(state, this::onSceneStructureChanged);
        assetBrowserPanel = new AssetBrowserPanel(state);
        consolePanel = new ConsolePanel(state);
        profilerPanel = new ProfilerPanel();
        vcsPanel = new VersionControlPanel(state);

        MenuBar menuBar = createMenuBar();
        applyPluginMenuItems(menuBar);
        ToolBar toolBar = createToolBar();

        Label viewportLabel = new Label("Click Play to preview the scene");
        viewportLabel.getStyleClass().add("viewport-placeholder");
        StackPane viewport = new StackPane(viewportLabel);
        viewport.getStyleClass().add("viewport-placeholder");

        SplitPane centerSplit = new SplitPane(hierarchyPanel, viewport, inspectorPanel);
        centerSplit.setDividerPositions(0.17, 0.75);

        TabPane bottomTabs = new TabPane();
        bottomTabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        Tab assetsTab = new Tab("Assets", assetBrowserPanel);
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
                new KeyCodeCombination(KeyCode.DELETE),
                this::deleteEntity
        );

        stage.setScene(scene);
        stage.setTitle("JVEngine Editor — " + state.project().name());

        hierarchyPanel.refresh();
        assetBrowserPanel.refresh();
        inspectorPanel.refresh();
    }

    private MenuBar createMenuBar() {
        Menu fileMenu = new Menu("File");
        MenuItem newProject = new MenuItem("New Project...");
        newProject.setOnAction(e -> createNewProject(false));
        MenuItem openProject = new MenuItem("Open Project...");
        openProject.setOnAction(e -> openExistingProject());
        MenuItem save = new MenuItem("Save");
        save.setAccelerator(new KeyCodeCombination(KeyCode.S, KeyCombination.CONTROL_DOWN));
        save.setOnAction(e -> saveScene());
        MenuItem exit = new MenuItem("Exit");
        exit.setOnAction(e -> stage.close());
        fileMenu.getItems().addAll(newProject, openProject, new SeparatorMenuItem(), save, new SeparatorMenuItem(), exit);

        Menu sceneMenu = new Menu("Scene");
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
        sceneMenu.getItems().addAll(addEmpty, addWithMesh, new SeparatorMenuItem(),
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

        return new MenuBar(fileMenu, sceneMenu, buildMenu, toolsMenu, helpMenu);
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

        Button saveBtn = new Button("Save");
        saveBtn.setOnAction(e -> saveScene());

        return new ToolBar(
                addEntityBtn, deleteEntityBtn,
                new Separator(),
                playButton, stopButton,
                new Separator(),
                saveBtn
        );
    }

    private void addEntity() {
        if (state.scene() == null) return;
        int index = state.scene().addEntity("New Entity");
        state.markDirty();
        state.selectEntity(index);
        hierarchyPanel.refresh();
        state.log("Added entity: New Entity");
    }

    private void addEntityWithMesh() {
        if (state.scene() == null) return;
        int index = state.scene().addEntityWithMesh("New Entity", "builtin:cube", "builtin:white");
        state.markDirty();
        state.selectEntity(index);
        hierarchyPanel.refresh();
        state.log("Added entity with mesh: New Entity");
    }

    private void deleteEntity() {
        if (state.scene() == null) return;
        int selected = state.selectedEntity();
        if (selected < 0) return;

        String name = state.scene().getEntity(selected).name;
        state.scene().removeEntity(selected);
        state.markDirty();
        state.selectEntity(-1);
        hierarchyPanel.refresh();
        inspectorPanel.refresh();
        state.log("Deleted entity: " + name);
    }

    private void saveScene() {
        if (state.scene() == null || state.sceneFile() == null) return;
        state.scene().save(state.sceneFile());
        state.project().save();
        state.markClean();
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

        grid.add(new Label("Game Title:"), 0, 0);    grid.add(titleField, 1, 0);
        grid.add(new Label("Version:"), 0, 1);       grid.add(versionField, 1, 1);
        grid.add(new Label("Window Width:"), 0, 2);   grid.add(widthSpinner, 1, 2);
        grid.add(new Label("Window Height:"), 0, 3);  grid.add(heightSpinner, 1, 3);
        grid.add(new Label("Mode:"), 0, 4);            grid.add(modeCombo, 1, 4);
        grid.add(new Label("Main Scene:"), 0, 5);     grid.add(sceneField, 1, 5);

        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            bs.setGameTitle(titleField.getText().trim());
            bs.setVersion(versionField.getText().trim());
            bs.setWindowWidth(widthSpinner.getValue());
            bs.setWindowHeight(heightSpinner.getValue());
            bs.setMode(modeCombo.getValue());
            bs.setMainScene(sceneField.getText().trim());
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
        int index = state.scene().addEntity(prefab.name());
        EditorScene.EntityData entity = state.scene().getEntity(index);
        entity.components.clear();
        for (var entry : prefab.components().entrySet()) {
            entity.components.put(entry.getKey(), entry.getValue().deepCopy());
        }

        state.markDirty();
        state.selectEntity(index);
        hierarchyPanel.refresh();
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
    }
}

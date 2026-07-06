package com.jvengine.editor.panels;

import com.google.gson.JsonObject;
import com.jvengine.editor.EditorScene;
import com.jvengine.editor.EditorState;
import com.jvengine.editor.componenteditors.*;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class InspectorPanel extends VBox {

    private final EditorState state;
    private final VBox content;
    private final Runnable onSceneChanged;
    private final Consumer<String> recordUndo;
    private final Map<String, ComponentEditorBase> editors = new LinkedHashMap<>();

    public InspectorPanel(EditorState state, Runnable onSceneChanged,
                          Consumer<String> recordUndo) {
        this(state, onSceneChanged, recordUndo, () -> null);
    }

    public InspectorPanel(EditorState state, Runnable onSceneChanged,
                          Consumer<String> recordUndo,
                          Supplier<javafx.stage.Window> windowSupplier) {
        this.state = state;
        this.onSceneChanged = onSceneChanged;
        this.recordUndo = recordUndo;

        Runnable refreshThis = this::refresh;

        editors.put("Transform", new TransformEditor(state, onSceneChanged, recordUndo, refreshThis));
        editors.put("MeshRenderer", new MeshRendererEditor(state, onSceneChanged, recordUndo, refreshThis, windowSupplier));
        editors.put("Camera", new CameraEditor(state, onSceneChanged, recordUndo, refreshThis));
        editors.put("Script", new ScriptEditor(state, onSceneChanged, recordUndo, refreshThis, windowSupplier));
        editors.put("Sprite", new SpriteEditor(state, onSceneChanged, recordUndo, refreshThis, windowSupplier));
        editors.put("RigidBody2D", new RigidBody2DEditor(state, onSceneChanged, recordUndo, refreshThis));
        editors.put("BoxCollider2D", new BoxCollider2DEditor(state, onSceneChanged, recordUndo, refreshThis));
        editors.put("AudioSource", new AudioSourceEditor(state, onSceneChanged, recordUndo, refreshThis));
        editors.put("SpriteAnimation", new SpriteAnimationEditor(state, onSceneChanged, recordUndo, refreshThis));
        editors.put("Animation", new AnimationEditor(state, onSceneChanged, recordUndo, refreshThis, windowSupplier));
        editors.put("ParticleEmitter", new ParticleEmitterEditor(state, onSceneChanged, recordUndo, refreshThis));
        editors.put("UIImage", new UIImageEditor(state, onSceneChanged, recordUndo, refreshThis));
        editors.put("UIText", new UITextEditor(state, onSceneChanged, recordUndo, refreshThis));
        editors.put("UIButton", new UIButtonEditor(state, onSceneChanged, recordUndo, refreshThis));
        editors.put("SceneTransition", new SceneTransitionEditor(state, onSceneChanged, recordUndo, refreshThis));

        Label title = new Label("Inspector");
        title.getStyleClass().add("panel-title");
        title.setMaxWidth(Double.MAX_VALUE);

        content = new VBox(6);
        content.setPadding(new Insets(8));

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        getChildren().addAll(title, scroll);
        setMinWidth(240);
        setPrefWidth(280);

        state.selectedEntityProperty().addListener((obs, oldVal, newVal) -> refresh());
    }

    public void refresh() {
        content.getChildren().clear();

        List<Integer> selected = state.selectedEntities();
        EditorScene scene = state.scene();

        if (selected.isEmpty() || scene == null) {
            content.getChildren().add(new Label("No entity selected"));
            return;
        }

        if (selected.size() > 1) {
            Label multiLabel = new Label(selected.size() + " entities selected");
            multiLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #8ac;");
            content.getChildren().add(multiLabel);
            return;
        }

        int index = selected.get(0);
        if (index < 0 || index >= scene.entityCount()) {
            content.getChildren().add(new Label("No entity selected"));
            return;
        }

        EditorScene.EntityData entity = scene.getEntity(index);

        content.getChildren().add(createNameSection(entity));

        for (Map.Entry<String, JsonObject> entry : entity.components.entrySet()) {
            ComponentEditorBase editor = editors.get(entry.getKey());
            if (editor != null) {
                content.getChildren().add(editor.createUI(entry.getValue(), entity));
            }
        }

        content.getChildren().add(createAddComponentSection(entity));
    }

    private VBox createNameSection(EditorScene.EntityData entity) {
        VBox section = new VBox(4);
        Label header = new Label("Entity");
        header.getStyleClass().add("section-header");

        TextField nameField = new TextField(entity.name);
        nameField.setPromptText("Entity name");
        nameField.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            if (!isFocused && !nameField.getText().equals(entity.name)) {
                entity.name = nameField.getText();
                state.markDirty();
                onSceneChanged.run();
            }
        });

        section.getChildren().addAll(header, labeledField("Name", nameField));
        return section;
    }

    private VBox createAddComponentSection(EditorScene.EntityData entity) {
        VBox addSection = new VBox(4);
        VBox.setMargin(addSection, new Insets(12, 0, 0, 0));

        if (!entity.components.containsKey("MeshRenderer") && !entity.components.containsKey("Sprite")) {
            addSection.getChildren().add(addButton("+ Add Mesh Renderer", () -> {
                recordUndo.accept("Add Mesh Renderer");
                entity.components.put("MeshRenderer",
                        EditorScene.defaultMeshRenderer("builtin:cube", "builtin:white"));
            }));
            addSection.getChildren().add(addButton("+ Add Sprite", () -> {
                recordUndo.accept("Add Sprite");
                entity.components.put("Sprite", EditorScene.defaultSprite("builtin:white"));
            }));
        }

        addComponentIf(addSection, entity, "Script", () -> {
            recordUndo.accept("Add Script");
            entity.components.put("Script", EditorScene.defaultScript("PlayerController"));
        });
        addComponentIf(addSection, entity, "Camera", () -> {
            recordUndo.accept("Add Camera");
            entity.components.put("Camera", EditorScene.defaultCamera());
        });
        addComponentIf(addSection, entity, "RigidBody2D", () -> {
            recordUndo.accept("Add RigidBody2D");
            entity.components.put("RigidBody2D", EditorScene.defaultRigidBody2D());
        });
        addComponentIf(addSection, entity, "BoxCollider2D", () -> {
            recordUndo.accept("Add BoxCollider2D");
            entity.components.put("BoxCollider2D", EditorScene.defaultBoxCollider2D());
        });
        addComponentIf(addSection, entity, "AudioSource", () -> {
            recordUndo.accept("Add AudioSource");
            entity.components.put("AudioSource", EditorScene.defaultAudioSource(""));
        });

        if (!entity.components.containsKey("SpriteAnimation")
                && entity.components.containsKey("Sprite")) {
            addSection.getChildren().add(addButton("+ Add Sprite Animation", () -> {
                recordUndo.accept("Add Sprite Animation");
                entity.components.put("SpriteAnimation", EditorScene.defaultSpriteAnimation());
            }));
        }

        addComponentIf(addSection, entity, "Animation", () -> {
            recordUndo.accept("Add Animation");
            entity.components.put("Animation", EditorScene.defaultAnimation());
        });
        addComponentIf(addSection, entity, "ParticleEmitter", () -> {
            recordUndo.accept("Add ParticleEmitter");
            entity.components.put("ParticleEmitter", EditorScene.defaultParticleEmitter());
        });
        addComponentIf(addSection, entity, "UIImage", () -> {
            recordUndo.accept("Add UIImage");
            entity.components.put("UIImage", EditorScene.defaultUIImage());
        });
        addComponentIf(addSection, entity, "UIText", () -> {
            recordUndo.accept("Add UIText");
            entity.components.put("UIText", EditorScene.defaultUIText());
        });
        addComponentIf(addSection, entity, "UIButton", () -> {
            recordUndo.accept("Add UIButton");
            entity.components.put("UIButton", EditorScene.defaultUIButton());
        });
        addComponentIf(addSection, entity, "SceneTransition", () -> {
            recordUndo.accept("Add SceneTransition");
            entity.components.put("SceneTransition", EditorScene.defaultSceneTransition());
        });

        return addSection;
    }

    private void addComponentIf(VBox container, EditorScene.EntityData entity,
                                String componentName, Runnable addAction) {
        if (!entity.components.containsKey(componentName)) {
            container.getChildren().add(addButton("+ Add " + componentName, addAction));
        }
    }

    private Button addButton(String text, Runnable addAction) {
        Button btn = new Button(text);
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setOnAction(e -> {
            addAction.run();
            state.markDirty();
            refresh();
            onSceneChanged.run();
        });
        return btn;
    }

    private HBox labeledField(String labelText, javafx.scene.Node field) {
        HBox row = new HBox(8);
        Label lbl = new Label(labelText);
        lbl.getStyleClass().add("field-label");
        lbl.setMinWidth(60);
        lbl.setPrefWidth(60);
        HBox.setHgrow(field, Priority.ALWAYS);
        row.getChildren().addAll(lbl, field);
        return row;
    }
}

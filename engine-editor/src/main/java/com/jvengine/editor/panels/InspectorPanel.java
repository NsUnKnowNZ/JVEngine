package com.jvengine.editor.panels;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.jvengine.editor.EditorScene;
import com.jvengine.editor.EditorState;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.List;

public final class InspectorPanel extends VBox {

    private static final List<String> MESH_OPTIONS = List.of("builtin:triangle", "builtin:cube");
    private static final List<String> MATERIAL_OPTIONS = List.of("builtin:white", "builtin:checker");

    private final EditorState state;
    private final VBox content;
    private final Runnable onSceneChanged;

    public InspectorPanel(EditorState state, Runnable onSceneChanged) {
        this.state = state;
        this.onSceneChanged = onSceneChanged;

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
        int index = state.selectedEntity();
        EditorScene scene = state.scene();
        if (index < 0 || scene == null || index >= scene.entityCount()) {
            content.getChildren().add(new Label("No entity selected"));
            return;
        }

        EditorScene.EntityData entity = scene.getEntity(index);

        content.getChildren().add(createNameSection(entity));

        JsonObject transform = entity.components.get("Transform");
        if (transform != null) {
            content.getChildren().add(createTransformSection(transform));
        }

        JsonObject meshRenderer = entity.components.get("MeshRenderer");
        if (meshRenderer != null) {
            content.getChildren().add(createMeshRendererSection(meshRenderer));
        }

        JsonObject script = entity.components.get("Script");
        if (script != null) {
            content.getChildren().add(createScriptSection(script, entity));
        }

        JsonObject sprite = entity.components.get("Sprite");
        if (sprite != null) {
            content.getChildren().add(createSpriteSection(sprite, entity));
        }

        JsonObject rb2d = entity.components.get("RigidBody2D");
        if (rb2d != null) {
            content.getChildren().add(createRigidBody2DSection(rb2d, entity));
        }

        JsonObject bc2d = entity.components.get("BoxCollider2D");
        if (bc2d != null) {
            content.getChildren().add(createBoxCollider2DSection(bc2d, entity));
        }

        JsonObject audioSrc = entity.components.get("AudioSource");
        if (audioSrc != null) {
            content.getChildren().add(createAudioSourceSection(audioSrc, entity));
        }

        JsonObject anim = entity.components.get("Animation");
        if (anim != null) {
            content.getChildren().add(createAnimationSection(anim, entity));
        }

        JsonObject particles = entity.components.get("ParticleEmitter");
        if (particles != null) {
            content.getChildren().add(createParticleEmitterSection(particles, entity));
        }

        JsonObject uiImage = entity.components.get("UIImage");
        if (uiImage != null) {
            content.getChildren().add(createUIImageSection(uiImage, entity));
        }

        JsonObject uiText = entity.components.get("UIText");
        if (uiText != null) {
            content.getChildren().add(createUITextSection(uiText, entity));
        }

        JsonObject uiButton = entity.components.get("UIButton");
        if (uiButton != null) {
            content.getChildren().add(createUIButtonSection(uiButton, entity));
        }

        VBox addSection = new VBox(4);
        VBox.setMargin(addSection, new Insets(12, 0, 0, 0));

        if (!entity.components.containsKey("MeshRenderer") && !entity.components.containsKey("Sprite")) {
            Button addMeshRenderer = new Button("+ Add Mesh Renderer");
            addMeshRenderer.setMaxWidth(Double.MAX_VALUE);
            addMeshRenderer.setOnAction(e -> {
                entity.components.put("MeshRenderer",
                        EditorScene.defaultMeshRenderer("builtin:cube", "builtin:white"));
                state.markDirty();
                refresh();
                onSceneChanged.run();
            });
            addSection.getChildren().add(addMeshRenderer);

            Button addSprite = new Button("+ Add Sprite");
            addSprite.setMaxWidth(Double.MAX_VALUE);
            addSprite.setOnAction(e -> {
                entity.components.put("Sprite", EditorScene.defaultSprite("builtin:white"));
                state.markDirty();
                refresh();
                onSceneChanged.run();
            });
            addSection.getChildren().add(addSprite);
        }

        if (!entity.components.containsKey("Script")) {
            Button addScript = new Button("+ Add Script");
            addScript.setMaxWidth(Double.MAX_VALUE);
            addScript.setOnAction(e -> {
                entity.components.put("Script", EditorScene.defaultScript("PlayerController"));
                state.markDirty();
                refresh();
                onSceneChanged.run();
            });
            addSection.getChildren().add(addScript);
        }

        if (!entity.components.containsKey("RigidBody2D")) {
            Button addRb = new Button("+ Add RigidBody2D");
            addRb.setMaxWidth(Double.MAX_VALUE);
            addRb.setOnAction(e -> {
                entity.components.put("RigidBody2D", EditorScene.defaultRigidBody2D());
                state.markDirty();
                refresh();
                onSceneChanged.run();
            });
            addSection.getChildren().add(addRb);
        }

        if (!entity.components.containsKey("BoxCollider2D")) {
            Button addBc = new Button("+ Add BoxCollider2D");
            addBc.setMaxWidth(Double.MAX_VALUE);
            addBc.setOnAction(e -> {
                entity.components.put("BoxCollider2D", EditorScene.defaultBoxCollider2D());
                state.markDirty();
                refresh();
                onSceneChanged.run();
            });
            addSection.getChildren().add(addBc);
        }

        if (!entity.components.containsKey("AudioSource")) {
            Button addAudio = new Button("+ Add AudioSource");
            addAudio.setMaxWidth(Double.MAX_VALUE);
            addAudio.setOnAction(e -> {
                entity.components.put("AudioSource", EditorScene.defaultAudioSource(""));
                state.markDirty();
                refresh();
                onSceneChanged.run();
            });
            addSection.getChildren().add(addAudio);
        }

        if (!entity.components.containsKey("Animation")) {
            Button addAnim = new Button("+ Add Animation");
            addAnim.setMaxWidth(Double.MAX_VALUE);
            addAnim.setOnAction(e -> {
                entity.components.put("Animation", EditorScene.defaultAnimation());
                state.markDirty(); refresh(); onSceneChanged.run();
            });
            addSection.getChildren().add(addAnim);
        }

        if (!entity.components.containsKey("ParticleEmitter")) {
            Button addPart = new Button("+ Add ParticleEmitter");
            addPart.setMaxWidth(Double.MAX_VALUE);
            addPart.setOnAction(e -> {
                entity.components.put("ParticleEmitter", EditorScene.defaultParticleEmitter());
                state.markDirty(); refresh(); onSceneChanged.run();
            });
            addSection.getChildren().add(addPart);
        }

        if (!entity.components.containsKey("UIImage")) {
            Button addUI = new Button("+ Add UIImage");
            addUI.setMaxWidth(Double.MAX_VALUE);
            addUI.setOnAction(e -> {
                entity.components.put("UIImage", EditorScene.defaultUIImage());
                state.markDirty(); refresh(); onSceneChanged.run();
            });
            addSection.getChildren().add(addUI);
        }

        if (!entity.components.containsKey("UIText")) {
            Button addText = new Button("+ Add UIText");
            addText.setMaxWidth(Double.MAX_VALUE);
            addText.setOnAction(e -> {
                entity.components.put("UIText", EditorScene.defaultUIText());
                state.markDirty(); refresh(); onSceneChanged.run();
            });
            addSection.getChildren().add(addText);
        }

        if (!entity.components.containsKey("UIButton")) {
            Button addBtn = new Button("+ Add UIButton");
            addBtn.setMaxWidth(Double.MAX_VALUE);
            addBtn.setOnAction(e -> {
                entity.components.put("UIButton", EditorScene.defaultUIButton());
                state.markDirty(); refresh(); onSceneChanged.run();
            });
            addSection.getChildren().add(addBtn);
        }

        if (!addSection.getChildren().isEmpty()) {
            content.getChildren().add(addSection);
        }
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

    private TitledPane createTransformSection(JsonObject transform) {
        VBox section = new VBox(6);
        section.setPadding(new Insets(4));

        JsonArray pos = transform.getAsJsonArray("position");
        JsonArray rot = transform.getAsJsonArray("rotation");
        JsonArray scl = transform.getAsJsonArray("scale");

        section.getChildren().add(createVec3Editor("Position", pos));
        section.getChildren().add(createVec4Editor("Rotation", rot));
        section.getChildren().add(createVec3Editor("Scale", scl));

        TitledPane pane = new TitledPane("Transform", section);
        pane.setExpanded(true);
        return pane;
    }

    private TitledPane createMeshRendererSection(JsonObject meshRenderer) {
        VBox section = new VBox(6);
        section.setPadding(new Insets(4));

        ComboBox<String> meshCombo = new ComboBox<>();
        meshCombo.getItems().addAll(MESH_OPTIONS);
        meshCombo.setValue(meshRenderer.has("mesh") ? meshRenderer.get("mesh").getAsString() : "builtin:cube");
        meshCombo.setMaxWidth(Double.MAX_VALUE);
        meshCombo.setOnAction(e -> {
            meshRenderer.addProperty("mesh", meshCombo.getValue());
            state.markDirty();
        });

        ComboBox<String> materialCombo = new ComboBox<>();
        materialCombo.getItems().addAll(MATERIAL_OPTIONS);
        materialCombo.setValue(meshRenderer.has("material") ? meshRenderer.get("material").getAsString() : "builtin:white");
        materialCombo.setMaxWidth(Double.MAX_VALUE);
        materialCombo.setOnAction(e -> {
            meshRenderer.addProperty("material", materialCombo.getValue());
            state.markDirty();
        });

        section.getChildren().addAll(
                labeledField("Mesh", meshCombo),
                labeledField("Material", materialCombo)
        );

        Button removeBtn = new Button("Remove Component");
        removeBtn.setMaxWidth(Double.MAX_VALUE);
        removeBtn.setOnAction(e -> {
            int idx = state.selectedEntity();
            if (idx >= 0 && state.scene() != null) {
                state.scene().getEntity(idx).components.remove("MeshRenderer");
                state.markDirty();
                refresh();
                onSceneChanged.run();
            }
        });
        section.getChildren().add(removeBtn);

        TitledPane pane = new TitledPane("Mesh Renderer", section);
        pane.setExpanded(true);
        return pane;
    }

    private TitledPane createScriptSection(JsonObject script, EditorScene.EntityData entity) {
        VBox section = new VBox(6);
        section.setPadding(new Insets(4));

        TextField classNameField = new TextField(
                script.has("className") ? script.get("className").getAsString() : "");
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

        Button removeBtn = new Button("Remove Component");
        removeBtn.setMaxWidth(Double.MAX_VALUE);
        removeBtn.setOnAction(e -> {
            entity.components.remove("Script");
            state.markDirty();
            refresh();
            onSceneChanged.run();
        });
        section.getChildren().add(removeBtn);

        TitledPane pane = new TitledPane("Script", section);
        pane.setExpanded(true);
        return pane;
    }

    private TitledPane createSpriteSection(JsonObject sprite, EditorScene.EntityData entity) {
        VBox section = new VBox(6);
        section.setPadding(new Insets(4));

        ComboBox<String> materialCombo = new ComboBox<>();
        materialCombo.getItems().addAll(MATERIAL_OPTIONS);
        materialCombo.setValue(sprite.has("material") ? sprite.get("material").getAsString() : "builtin:white");
        materialCombo.setMaxWidth(Double.MAX_VALUE);
        materialCombo.setOnAction(e -> {
            sprite.addProperty("material", materialCombo.getValue());
            state.markDirty();
        });

        TextField layerField = new TextField(String.valueOf(sprite.has("layer") ? sprite.get("layer").getAsInt() : 0));
        layerField.setPrefWidth(60);
        layerField.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            if (!isFocused) {
                try {
                    sprite.addProperty("layer", Integer.parseInt(layerField.getText()));
                    state.markDirty();
                } catch (NumberFormatException ex) {
                    layerField.setText(String.valueOf(sprite.get("layer").getAsInt()));
                }
            }
        });

        section.getChildren().addAll(
                labeledField("Material", materialCombo),
                labeledField("Layer", layerField)
        );

        Button removeBtn = new Button("Remove Component");
        removeBtn.setMaxWidth(Double.MAX_VALUE);
        removeBtn.setOnAction(e -> {
            entity.components.remove("Sprite");
            state.markDirty();
            refresh();
            onSceneChanged.run();
        });
        section.getChildren().add(removeBtn);

        TitledPane pane = new TitledPane("Sprite", section);
        pane.setExpanded(true);
        return pane;
    }

    private TitledPane createRigidBody2DSection(JsonObject rb, EditorScene.EntityData entity) {
        VBox section = new VBox(6);
        section.setPadding(new Insets(4));

        TextField gravField = new TextField(formatFloat(rb.has("gravityScale") ? rb.get("gravityScale").getAsFloat() : 1f));
        gravField.setPrefWidth(60);
        gravField.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            if (!isFocused) {
                try {
                    rb.addProperty("gravityScale", Float.parseFloat(gravField.getText()));
                    state.markDirty();
                } catch (NumberFormatException ex) {
                    gravField.setText(formatFloat(rb.get("gravityScale").getAsFloat()));
                }
            }
        });

        CheckBox kinematicBox = new CheckBox("Kinematic");
        kinematicBox.setSelected(rb.has("kinematic") && rb.get("kinematic").getAsBoolean());
        kinematicBox.setOnAction(e -> {
            rb.addProperty("kinematic", kinematicBox.isSelected());
            state.markDirty();
        });

        section.getChildren().addAll(
                labeledField("Gravity", gravField),
                kinematicBox
        );

        Button removeBtn = new Button("Remove Component");
        removeBtn.setMaxWidth(Double.MAX_VALUE);
        removeBtn.setOnAction(e -> {
            entity.components.remove("RigidBody2D");
            state.markDirty();
            refresh();
            onSceneChanged.run();
        });
        section.getChildren().add(removeBtn);

        TitledPane pane = new TitledPane("RigidBody2D", section);
        pane.setExpanded(true);
        return pane;
    }

    private TitledPane createAudioSourceSection(JsonObject audio, EditorScene.EntityData entity) {
        VBox section = new VBox(6);
        section.setPadding(new Insets(4));

        TextField clipField = new TextField(audio.has("clip") ? audio.get("clip").getAsString() : "");
        clipField.setPromptText("Clip name");
        clipField.setMaxWidth(Double.MAX_VALUE);
        clipField.focusedProperty().addListener((obs, w, f) -> {
            if (!f) { audio.addProperty("clip", clipField.getText()); state.markDirty(); }
        });

        TextField volField = new TextField(formatFloat(audio.has("volume") ? audio.get("volume").getAsFloat() : 1f));
        volField.setPrefWidth(60);
        volField.focusedProperty().addListener((obs, w, f) -> {
            if (!f) {
                try { audio.addProperty("volume", Float.parseFloat(volField.getText())); state.markDirty(); }
                catch (NumberFormatException ex) { volField.setText(formatFloat(audio.get("volume").getAsFloat())); }
            }
        });

        CheckBox loopBox = new CheckBox("Loop");
        loopBox.setSelected(audio.has("loop") && audio.get("loop").getAsBoolean());
        loopBox.setOnAction(e -> { audio.addProperty("loop", loopBox.isSelected()); state.markDirty(); });

        CheckBox playOnStartBox = new CheckBox("Play on Start");
        playOnStartBox.setSelected(audio.has("playOnStart") && audio.get("playOnStart").getAsBoolean());
        playOnStartBox.setOnAction(e -> { audio.addProperty("playOnStart", playOnStartBox.isSelected()); state.markDirty(); });

        section.getChildren().addAll(
                labeledField("Clip", clipField),
                labeledField("Volume", volField),
                loopBox, playOnStartBox
        );

        Button removeBtn = new Button("Remove Component");
        removeBtn.setMaxWidth(Double.MAX_VALUE);
        removeBtn.setOnAction(e -> {
            entity.components.remove("AudioSource");
            state.markDirty(); refresh(); onSceneChanged.run();
        });
        section.getChildren().add(removeBtn);

        TitledPane pane = new TitledPane("AudioSource", section);
        pane.setExpanded(true);
        return pane;
    }

    private TitledPane createBoxCollider2DSection(JsonObject bc, EditorScene.EntityData entity) {
        VBox section = new VBox(6);
        section.setPadding(new Insets(4));

        TextField hwField = new TextField(formatFloat(bc.has("halfWidth") ? bc.get("halfWidth").getAsFloat() : 0.5f));
        hwField.setPrefWidth(60);
        hwField.focusedProperty().addListener((obs, w, f) -> {
            if (!f) {
                try {
                    bc.addProperty("halfWidth", Float.parseFloat(hwField.getText()));
                    state.markDirty();
                } catch (NumberFormatException ex) {
                    hwField.setText(formatFloat(bc.get("halfWidth").getAsFloat()));
                }
            }
        });

        TextField hhField = new TextField(formatFloat(bc.has("halfHeight") ? bc.get("halfHeight").getAsFloat() : 0.5f));
        hhField.setPrefWidth(60);
        hhField.focusedProperty().addListener((obs, w, f) -> {
            if (!f) {
                try {
                    bc.addProperty("halfHeight", Float.parseFloat(hhField.getText()));
                    state.markDirty();
                } catch (NumberFormatException ex) {
                    hhField.setText(formatFloat(bc.get("halfHeight").getAsFloat()));
                }
            }
        });

        CheckBox triggerBox = new CheckBox("Trigger");
        triggerBox.setSelected(bc.has("trigger") && bc.get("trigger").getAsBoolean());
        triggerBox.setOnAction(e -> {
            bc.addProperty("trigger", triggerBox.isSelected());
            state.markDirty();
        });

        section.getChildren().addAll(
                labeledField("Half W", hwField),
                labeledField("Half H", hhField),
                triggerBox
        );

        Button removeBtn = new Button("Remove Component");
        removeBtn.setMaxWidth(Double.MAX_VALUE);
        removeBtn.setOnAction(e -> {
            entity.components.remove("BoxCollider2D");
            state.markDirty();
            refresh();
            onSceneChanged.run();
        });
        section.getChildren().add(removeBtn);

        TitledPane pane = new TitledPane("BoxCollider2D", section);
        pane.setExpanded(true);
        return pane;
    }

    private TitledPane createAnimationSection(JsonObject anim, EditorScene.EntityData entity) {
        VBox section = new VBox(6);
        section.setPadding(new Insets(4));

        TextField speedField = new TextField(formatFloat(anim.has("speed") ? anim.get("speed").getAsFloat() : 1f));
        speedField.setPrefWidth(60);
        speedField.focusedProperty().addListener((obs, w, f) -> {
            if (!f) {
                try { anim.addProperty("speed", Float.parseFloat(speedField.getText())); state.markDirty(); }
                catch (NumberFormatException ex) { speedField.setText(formatFloat(anim.get("speed").getAsFloat())); }
            }
        });

        CheckBox loopBox = new CheckBox("Loop");
        loopBox.setSelected(!anim.has("loop") || anim.get("loop").getAsBoolean());
        loopBox.setOnAction(e -> { anim.addProperty("loop", loopBox.isSelected()); state.markDirty(); });

        CheckBox pingPongBox = new CheckBox("Ping Pong");
        pingPongBox.setSelected(anim.has("pingPong") && anim.get("pingPong").getAsBoolean());
        pingPongBox.setOnAction(e -> { anim.addProperty("pingPong", pingPongBox.isSelected()); state.markDirty(); });

        section.getChildren().addAll(labeledField("Speed", speedField), loopBox, pingPongBox);

        Button removeBtn = new Button("Remove Component");
        removeBtn.setMaxWidth(Double.MAX_VALUE);
        removeBtn.setOnAction(e -> {
            entity.components.remove("Animation");
            state.markDirty(); refresh(); onSceneChanged.run();
        });
        section.getChildren().add(removeBtn);

        TitledPane pane = new TitledPane("Animation", section);
        pane.setExpanded(true);
        return pane;
    }

    private TitledPane createParticleEmitterSection(JsonObject pe, EditorScene.EntityData entity) {
        VBox section = new VBox(6);
        section.setPadding(new Insets(4));

        TextField rateField = new TextField(formatFloat(pe.has("emissionRate") ? pe.get("emissionRate").getAsFloat() : 10f));
        rateField.setPrefWidth(60);
        rateField.focusedProperty().addListener((obs, w, f) -> {
            if (!f) {
                try { pe.addProperty("emissionRate", Float.parseFloat(rateField.getText())); state.markDirty(); }
                catch (NumberFormatException ex) { rateField.setText(formatFloat(pe.get("emissionRate").getAsFloat())); }
            }
        });

        TextField maxField = new TextField(String.valueOf(pe.has("maxParticles") ? pe.get("maxParticles").getAsInt() : 100));
        maxField.setPrefWidth(60);
        maxField.focusedProperty().addListener((obs, w, f) -> {
            if (!f) {
                try { pe.addProperty("maxParticles", Integer.parseInt(maxField.getText())); state.markDirty(); }
                catch (NumberFormatException ex) { maxField.setText(String.valueOf(pe.get("maxParticles").getAsInt())); }
            }
        });

        TextField gravField = new TextField(formatFloat(pe.has("gravityModifier") ? pe.get("gravityModifier").getAsFloat() : 0f));
        gravField.setPrefWidth(60);
        gravField.focusedProperty().addListener((obs, w, f) -> {
            if (!f) {
                try { pe.addProperty("gravityModifier", Float.parseFloat(gravField.getText())); state.markDirty(); }
                catch (NumberFormatException ex) { gravField.setText(formatFloat(pe.get("gravityModifier").getAsFloat())); }
            }
        });

        section.getChildren().addAll(
                labeledField("Rate", rateField),
                labeledField("Max", maxField),
                labeledField("Gravity", gravField)
        );

        Button removeBtn = new Button("Remove Component");
        removeBtn.setMaxWidth(Double.MAX_VALUE);
        removeBtn.setOnAction(e -> {
            entity.components.remove("ParticleEmitter");
            state.markDirty(); refresh(); onSceneChanged.run();
        });
        section.getChildren().add(removeBtn);

        TitledPane pane = new TitledPane("ParticleEmitter", section);
        pane.setExpanded(true);
        return pane;
    }

    private TitledPane createUIImageSection(JsonObject ui, EditorScene.EntityData entity) {
        VBox section = new VBox(6);
        section.setPadding(new Insets(4));
        section.getChildren().addAll(
                createFloatFieldRow("X", ui, "x"), createFloatFieldRow("Y", ui, "y"),
                createFloatFieldRow("Width", ui, "width"), createFloatFieldRow("Height", ui, "height")
        );

        Button removeBtn = new Button("Remove Component");
        removeBtn.setMaxWidth(Double.MAX_VALUE);
        removeBtn.setOnAction(e -> {
            entity.components.remove("UIImage"); state.markDirty(); refresh(); onSceneChanged.run();
        });
        section.getChildren().add(removeBtn);

        TitledPane pane = new TitledPane("UIImage", section);
        pane.setExpanded(true);
        return pane;
    }

    private TitledPane createUITextSection(JsonObject ui, EditorScene.EntityData entity) {
        VBox section = new VBox(6);
        section.setPadding(new Insets(4));

        TextField textField = new TextField(ui.has("text") ? ui.get("text").getAsString() : "");
        textField.setPromptText("Text content");
        textField.setMaxWidth(Double.MAX_VALUE);
        textField.focusedProperty().addListener((obs, w, f) -> {
            if (!f) { ui.addProperty("text", textField.getText()); state.markDirty(); }
        });

        section.getChildren().addAll(
                labeledField("Text", textField),
                createFloatFieldRow("X", ui, "x"), createFloatFieldRow("Y", ui, "y"),
                createFloatFieldRow("Size", ui, "fontSize")
        );

        Button removeBtn = new Button("Remove Component");
        removeBtn.setMaxWidth(Double.MAX_VALUE);
        removeBtn.setOnAction(e -> {
            entity.components.remove("UIText"); state.markDirty(); refresh(); onSceneChanged.run();
        });
        section.getChildren().add(removeBtn);

        TitledPane pane = new TitledPane("UIText", section);
        pane.setExpanded(true);
        return pane;
    }

    private TitledPane createUIButtonSection(JsonObject ui, EditorScene.EntityData entity) {
        VBox section = new VBox(6);
        section.setPadding(new Insets(4));

        TextField labelField = new TextField(ui.has("label") ? ui.get("label").getAsString() : "");
        labelField.setPromptText("Button label");
        labelField.setMaxWidth(Double.MAX_VALUE);
        labelField.focusedProperty().addListener((obs, w, f) -> {
            if (!f) { ui.addProperty("label", labelField.getText()); state.markDirty(); }
        });

        section.getChildren().addAll(
                labeledField("Label", labelField),
                createFloatFieldRow("X", ui, "x"), createFloatFieldRow("Y", ui, "y"),
                createFloatFieldRow("Width", ui, "width"), createFloatFieldRow("Height", ui, "height")
        );

        Button removeBtn = new Button("Remove Component");
        removeBtn.setMaxWidth(Double.MAX_VALUE);
        removeBtn.setOnAction(e -> {
            entity.components.remove("UIButton"); state.markDirty(); refresh(); onSceneChanged.run();
        });
        section.getChildren().add(removeBtn);

        TitledPane pane = new TitledPane("UIButton", section);
        pane.setExpanded(true);
        return pane;
    }

    private HBox createFloatFieldRow(String label, JsonObject obj, String key) {
        float val = obj.has(key) ? obj.get(key).getAsFloat() : 0f;
        TextField field = new TextField(formatFloat(val));
        field.setPrefWidth(80);
        field.focusedProperty().addListener((obs, w, f) -> {
            if (!f) {
                try { obj.addProperty(key, Float.parseFloat(field.getText())); state.markDirty(); }
                catch (NumberFormatException ex) { field.setText(formatFloat(obj.get(key).getAsFloat())); }
            }
        });
        return labeledField(label, field);
    }

    private HBox createVec3Editor(String label, JsonArray arr) {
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

    private HBox createVec4Editor(String label, JsonArray arr) {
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

    private TextField createFloatField(JsonArray arr, int index, String prompt) {
        float value = arr.get(index).getAsFloat();
        TextField field = new TextField(formatFloat(value));
        field.setPromptText(prompt);
        field.setPrefWidth(60);
        field.setMaxWidth(60);

        field.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            if (!isFocused) {
                try {
                    float newVal = Float.parseFloat(field.getText());
                    arr.set(index, new com.google.gson.JsonPrimitive(newVal));
                    field.setText(formatFloat(newVal));
                    state.markDirty();
                } catch (NumberFormatException e) {
                    field.setText(formatFloat(arr.get(index).getAsFloat()));
                }
            }
        });

        field.setOnAction(e -> field.getParent().requestFocus());

        return field;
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

    private String formatFloat(float value) {
        if (value == (int) value) return String.valueOf((int) value);
        return String.format("%.3f", value);
    }
}

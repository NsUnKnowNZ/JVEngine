package com.jvengine.editor.panels;

import com.jvengine.editor.EditorScene;
import com.jvengine.editor.EditorState;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

public final class SceneHierarchyPanel extends VBox {

    private final EditorState state;
    private final TreeView<String> tree;
    private boolean updating;

    public SceneHierarchyPanel(EditorState state) {
        this.state = state;

        Label title = new Label("Scene Hierarchy");
        title.getStyleClass().add("panel-title");
        title.setMaxWidth(Double.MAX_VALUE);

        tree = new TreeView<>();
        tree.setShowRoot(true);
        tree.getSelectionModel().selectedIndexProperty().addListener((obs, oldVal, newVal) -> {
            if (updating) return;
            int treeIndex = newVal.intValue();
            TreeItem<String> item = tree.getTreeItem(treeIndex);
            if (item != null && item.getParent() != null) {
                int entityIndex = findEntityIndex(item);
                state.selectEntity(entityIndex);
            } else {
                state.selectEntity(-1);
            }
        });

        VBox.setVgrow(tree, javafx.scene.layout.Priority.ALWAYS);
        getChildren().addAll(title, tree);
        setMinWidth(180);
        setPrefWidth(220);
    }

    public void refresh() {
        updating = true;
        EditorScene scene = state.scene();
        TreeItem<String> root = new TreeItem<>("Scene");
        root.setExpanded(true);

        if (scene != null) {
            for (int i = 0; i < scene.entityCount(); i++) {
                EditorScene.EntityData entity = scene.getEntity(i);
                if (entity.parentIndex < 0) {
                    root.getChildren().add(buildTreeItem(scene, i));
                }
            }
        }

        tree.setRoot(root);

        int selected = state.selectedEntity();
        if (selected >= 0) {
            TreeItem<String> item = findTreeItem(root, selected);
            if (item != null) {
                tree.getSelectionModel().select(item);
            }
        }
        updating = false;
    }

    private TreeItem<String> buildTreeItem(EditorScene scene, int entityIndex) {
        EditorScene.EntityData entity = scene.getEntity(entityIndex);
        TreeItem<String> item = new TreeItem<>(entity.name);
        item.setExpanded(true);

        for (int i = 0; i < scene.entityCount(); i++) {
            if (scene.getEntity(i).parentIndex == entityIndex) {
                item.getChildren().add(buildTreeItem(scene, i));
            }
        }

        return item;
    }

    private int findEntityIndex(TreeItem<String> item) {
        EditorScene scene = state.scene();
        if (scene == null) return -1;

        int flatIndex = 0;
        return findEntityIndexRecursive(tree.getRoot(), item, new int[]{0}) - 1;
    }

    private int findEntityIndexRecursive(TreeItem<String> current, TreeItem<String> target, int[] counter) {
        if (current == target) return counter[0];
        if (current != tree.getRoot()) counter[0]++;

        for (TreeItem<String> child : current.getChildren()) {
            int result = findEntityIndexRecursive(child, target, counter);
            if (result >= 0) return result;
        }
        return -1;
    }

    private TreeItem<String> findTreeItem(TreeItem<String> root, int entityIndex) {
        int[] counter = {-1};
        return findTreeItemRecursive(root, entityIndex, counter);
    }

    private TreeItem<String> findTreeItemRecursive(TreeItem<String> current, int target, int[] counter) {
        if (current != tree.getRoot()) {
            counter[0]++;
            if (counter[0] == target) return current;
        }

        for (TreeItem<String> child : current.getChildren()) {
            TreeItem<String> result = findTreeItemRecursive(child, target, counter);
            if (result != null) return result;
        }
        return null;
    }
}

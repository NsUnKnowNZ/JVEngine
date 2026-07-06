package com.jvengine.editor.panels;

import com.jvengine.editor.EditorScene;
import com.jvengine.editor.EditorState;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.input.*;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;

public final class SceneHierarchyPanel extends VBox {

    private static final DataFormat ENTITY_INDEX = new DataFormat("application/x-jvengine-entity-index");

    record EntityItem(String name, int entityIndex) {
        @Override public String toString() { return name; }
    }

    private final EditorState state;
    private final TreeView<EntityItem> tree;
    private final TextField searchField;
    private boolean updating;
    private String searchFilter = "";
    private Runnable onHierarchyChanged;

    public SceneHierarchyPanel(EditorState state) {
        this.state = state;

        Label title = new Label("Scene Hierarchy");
        title.getStyleClass().add("panel-title");
        title.setMaxWidth(Double.MAX_VALUE);

        searchField = new TextField();
        searchField.setPromptText("Search entities...");
        searchField.setPadding(new Insets(4));
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            searchFilter = newVal == null ? "" : newVal.trim().toLowerCase();
            refresh();
        });

        tree = new TreeView<>();
        tree.setShowRoot(true);
        tree.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        setupCellFactory();

        tree.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (updating) return;
            List<Integer> selected = new ArrayList<>();
            for (TreeItem<EntityItem> item : tree.getSelectionModel().getSelectedItems()) {
                if (item != null && item.getValue() != null && item.getValue().entityIndex() >= 0) {
                    selected.add(item.getValue().entityIndex());
                }
            }
            if (selected.isEmpty()) {
                state.selectEntity(-1);
            } else if (selected.size() == 1) {
                state.selectEntity(selected.get(0));
            } else {
                state.selectEntities(selected);
            }
        });

        VBox.setVgrow(tree, Priority.ALWAYS);
        getChildren().addAll(title, searchField, tree);
        setMinWidth(180);
        setPrefWidth(220);
    }

    public void setOnHierarchyChanged(Runnable callback) {
        this.onHierarchyChanged = callback;
    }

    public void refresh() {
        updating = true;
        EditorScene scene = state.scene();
        TreeItem<EntityItem> root = new TreeItem<>(new EntityItem("Scene", -1));
        root.setExpanded(true);

        if (scene != null) {
            for (int i = 0; i < scene.entityCount(); i++) {
                EditorScene.EntityData entity = scene.getEntity(i);
                if (entity.parentIndex < 0) {
                    TreeItem<EntityItem> subtree = buildTreeItem(scene, i);
                    if (subtree != null) {
                        root.getChildren().add(subtree);
                    }
                }
            }
        }

        tree.setRoot(root);

        List<Integer> selected = new ArrayList<>(state.selectedEntities());
        if (!selected.isEmpty()) {
            tree.getSelectionModel().clearSelection();
            for (int sel : selected) {
                TreeItem<EntityItem> item = findTreeItemByIndex(root, sel);
                if (item != null) {
                    tree.getSelectionModel().select(item);
                }
            }
        }
        updating = false;
    }

    private TreeItem<EntityItem> buildTreeItem(EditorScene scene, int entityIndex) {
        EditorScene.EntityData entity = scene.getEntity(entityIndex);

        boolean matchesSelf = searchFilter.isEmpty() || entity.name.toLowerCase().contains(searchFilter);

        List<TreeItem<EntityItem>> childItems = new ArrayList<>();
        for (int i = 0; i < scene.entityCount(); i++) {
            if (scene.getEntity(i).parentIndex == entityIndex) {
                TreeItem<EntityItem> child = buildTreeItem(scene, i);
                if (child != null) childItems.add(child);
            }
        }

        if (!matchesSelf && childItems.isEmpty()) return null;

        TreeItem<EntityItem> item = new TreeItem<>(new EntityItem(entity.name, entityIndex));
        item.setExpanded(true);
        item.getChildren().addAll(childItems);
        return item;
    }

    private void setupCellFactory() {
        tree.setCellFactory(tv -> {
            TreeCell<EntityItem> cell = new TreeCell<>() {
                @Override
                protected void updateItem(EntityItem value, boolean empty) {
                    super.updateItem(value, empty);
                    setText(empty || value == null ? null : value.name());
                    setGraphic(null);
                    setStyle("");
                }
            };

            cell.setOnDragDetected(event -> {
                TreeItem<EntityItem> draggedItem = cell.getTreeItem();
                if (draggedItem == null || draggedItem == tree.getRoot()) return;
                EntityItem data = draggedItem.getValue();
                if (data == null || data.entityIndex() < 0) return;

                Dragboard db = cell.startDragAndDrop(TransferMode.MOVE);
                ClipboardContent cc = new ClipboardContent();
                cc.put(ENTITY_INDEX, data.entityIndex());
                db.setContent(cc);
                db.setDragView(cell.snapshot(null, null));
                event.consume();
            });

            cell.setOnDragOver(event -> {
                if (event.getGestureSource() != cell && event.getDragboard().hasContent(ENTITY_INDEX)) {
                    event.acceptTransferModes(TransferMode.MOVE);
                    cell.setStyle("-fx-border-color: #6a8acc; -fx-border-width: 0 0 2 0;");
                }
                event.consume();
            });

            cell.setOnDragExited(event -> {
                cell.setStyle("");
                event.consume();
            });

            cell.setOnDragDropped(event -> {
                Dragboard db = event.getDragboard();
                if (!db.hasContent(ENTITY_INDEX)) return;

                int draggedIndex = (int) db.getContent(ENTITY_INDEX);
                TreeItem<EntityItem> targetItem = cell.getTreeItem();

                if (targetItem == null || state.scene() == null) return;

                int targetIndex;
                if (targetItem == tree.getRoot()) {
                    targetIndex = -1;
                } else {
                    EntityItem targetData = targetItem.getValue();
                    if (targetData == null) return;
                    targetIndex = targetData.entityIndex();
                }

                if (targetIndex == draggedIndex) return;
                if (isDescendant(draggedIndex, targetIndex)) return;

                state.scene().getEntity(draggedIndex).parentIndex = targetIndex;
                state.markDirty();
                refresh();
                if (onHierarchyChanged != null) onHierarchyChanged.run();

                event.setDropCompleted(true);
                event.consume();
            });

            return cell;
        });
    }

    private boolean isDescendant(int ancestorIndex, int checkIndex) {
        if (checkIndex < 0 || state.scene() == null) return false;
        int current = checkIndex;
        while (current >= 0) {
            if (current == ancestorIndex) return true;
            current = state.scene().getEntity(current).parentIndex;
        }
        return false;
    }

    private TreeItem<EntityItem> findTreeItemByIndex(TreeItem<EntityItem> current, int entityIndex) {
        if (current.getValue() != null && current.getValue().entityIndex() == entityIndex) {
            return current;
        }
        for (TreeItem<EntityItem> child : current.getChildren()) {
            TreeItem<EntityItem> result = findTreeItemByIndex(child, entityIndex);
            if (result != null) return result;
        }
        return null;
    }
}

package com.jvengine.editor.panels;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import javafx.stage.Popup;
import javafx.stage.Window;

import java.util.ArrayList;
import java.util.List;

public final class CommandPalette {

    public record Command(String name, String category, Runnable action) {
        @Override public String toString() { return category + ": " + name; }
    }

    private final List<Command> commands = new ArrayList<>();
    private Popup popup;

    public void register(String name, String category, Runnable action) {
        commands.add(new Command(name, category, action));
    }

    public void show(Window owner) {
        if (popup != null && popup.isShowing()) {
            popup.hide();
            return;
        }

        popup = new Popup();
        popup.setAutoHide(true);

        VBox container = new VBox(4);
        container.setPadding(new Insets(8));
        container.setStyle(
                "-fx-background-color: #2b2b2b; " +
                "-fx-border-color: #555; " +
                "-fx-border-radius: 8; " +
                "-fx-background-radius: 8; " +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.5), 16, 0, 0, 4);");
        container.setPrefWidth(450);
        container.setMaxHeight(400);

        TextField input = new TextField();
        input.setPromptText("Type a command...");
        input.setStyle(
                "-fx-background-color: #333; " +
                "-fx-text-fill: #ddd; " +
                "-fx-prompt-text-fill: #777; " +
                "-fx-border-color: #555; " +
                "-fx-border-radius: 4; " +
                "-fx-background-radius: 4; " +
                "-fx-font-size: 14; " +
                "-fx-padding: 8;");

        ListView<Command> list = new ListView<>();
        list.setPrefHeight(300);
        list.setStyle("-fx-background-color: #2b2b2b; -fx-border-width: 0;");
        list.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Command item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("-fx-background-color: transparent;");
                } else {
                    setText(item.category() + "  >  " + item.name());
                    setStyle("-fx-text-fill: #ccc; -fx-background-color: transparent; -fx-padding: 6 8;");
                }
            }
        });

        list.getItems().addAll(commands);

        input.textProperty().addListener((obs, oldVal, newVal) -> {
            String filter = newVal == null ? "" : newVal.trim().toLowerCase();
            list.getItems().clear();
            for (Command cmd : commands) {
                if (filter.isEmpty()
                        || cmd.name().toLowerCase().contains(filter)
                        || cmd.category().toLowerCase().contains(filter)) {
                    list.getItems().add(cmd);
                }
            }
            if (!list.getItems().isEmpty()) {
                list.getSelectionModel().selectFirst();
            }
        });

        Runnable executeSelected = () -> {
            Command selected = list.getSelectionModel().getSelectedItem();
            if (selected != null) {
                popup.hide();
                selected.action().run();
            }
        };

        input.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                executeSelected.run();
                event.consume();
            } else if (event.getCode() == KeyCode.DOWN) {
                int idx = list.getSelectionModel().getSelectedIndex();
                if (idx < list.getItems().size() - 1) {
                    list.getSelectionModel().select(idx + 1);
                    list.scrollTo(idx + 1);
                }
                event.consume();
            } else if (event.getCode() == KeyCode.UP) {
                int idx = list.getSelectionModel().getSelectedIndex();
                if (idx > 0) {
                    list.getSelectionModel().select(idx - 1);
                    list.scrollTo(idx - 1);
                }
                event.consume();
            } else if (event.getCode() == KeyCode.ESCAPE) {
                popup.hide();
                event.consume();
            }
        });

        list.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                executeSelected.run();
            }
        });

        container.getChildren().addAll(input, list);
        popup.getContent().add(container);

        double x = owner.getX() + owner.getWidth() / 2 - 225;
        double y = owner.getY() + 80;
        popup.show(owner, x, y);

        input.requestFocus();
        if (!list.getItems().isEmpty()) {
            list.getSelectionModel().selectFirst();
        }
    }
}

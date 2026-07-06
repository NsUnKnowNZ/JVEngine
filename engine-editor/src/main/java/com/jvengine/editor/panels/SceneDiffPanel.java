package com.jvengine.editor.panels;

import com.jvengine.core.scene.SceneDiffer;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.nio.file.Path;
import java.util.List;

public final class SceneDiffPanel extends VBox {

    private final ListView<Label> diffList;

    public SceneDiffPanel() {
        setPadding(new Insets(8));
        setSpacing(6);

        Label title = new Label("Scene Diff — compare two saved versions of a scene");
        title.getStyleClass().add("console-text");

        diffList = new ListView<>();
        VBox.setVgrow(diffList, Priority.ALWAYS);

        getChildren().addAll(title, diffList);
    }

    public void showDiff(Path fileA, Path fileB) {
        diffList.getItems().clear();

        List<SceneDiffer.DiffEntry> diffs = SceneDiffer.diff(fileA, fileB);
        if (diffs.isEmpty()) {
            Label l = new Label("No differences found");
            l.setTextFill(Color.GRAY);
            diffList.getItems().add(l);
            return;
        }

        for (SceneDiffer.DiffEntry entry : diffs) {
            String prefix = switch (entry.type()) {
                case ADDED -> "+ ";
                case REMOVED -> "- ";
                case MODIFIED -> "~ ";
            };
            Label l = new Label(prefix + entry.path() + " — " + entry.details());
            l.setTextFill(switch (entry.type()) {
                case ADDED -> Color.rgb(80, 200, 80);
                case REMOVED -> Color.rgb(220, 80, 80);
                case MODIFIED -> Color.rgb(220, 200, 60);
            });
            diffList.getItems().add(l);
        }
    }
}

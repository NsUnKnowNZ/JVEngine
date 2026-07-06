package com.jvengine.editor.panels;

import com.jvengine.core.vcs.VcsStatus;
import com.jvengine.editor.EditorState;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.nio.file.Path;

public final class VersionControlPanel extends VBox {

    private final EditorState state;
    private final Label branchLabel;
    private final Label statusLabel;
    private final ListView<String> fileList;

    public VersionControlPanel(EditorState state) {
        this.state = state;
        setPadding(new Insets(8));
        setSpacing(6);

        branchLabel = new Label("No repository");
        branchLabel.getStyleClass().add("console-text");

        statusLabel = new Label("");
        statusLabel.getStyleClass().add("console-text");

        Button refreshBtn = new Button("Refresh");
        refreshBtn.setOnAction(e -> refresh());

        HBox header = new HBox(8, branchLabel, statusLabel, refreshBtn);

        fileList = new ListView<>();
        VBox.setVgrow(fileList, Priority.ALWAYS);

        getChildren().addAll(header, fileList);

        refresh();
    }

    public void refresh() {
        if (state.project() == null) return;

        Path projectDir = state.project().projectDir();
        Thread t = new Thread(() -> {
            VcsStatus.StatusResult result = VcsStatus.getStatus(projectDir);
            Platform.runLater(() -> updateUI(result));
        }, "VCS-Status");
        t.setDaemon(true);
        t.start();
    }

    private void updateUI(VcsStatus.StatusResult result) {
        fileList.getItems().clear();

        if (!result.isRepo()) {
            branchLabel.setText("Not a git repository");
            statusLabel.setText("");
            return;
        }

        branchLabel.setText("Branch: " + result.branch());

        StringBuilder sb = new StringBuilder();
        if (result.aheadCount() > 0) sb.append("↑").append(result.aheadCount()).append(" ");
        if (result.behindCount() > 0) sb.append("↓").append(result.behindCount()).append(" ");
        if (result.files().isEmpty()) sb.append("Clean");
        else sb.append(result.files().size()).append(" changed");
        statusLabel.setText(sb.toString());

        for (VcsStatus.FileEntry entry : result.files()) {
            String prefix = switch (entry.state()) {
                case MODIFIED -> "[M] ";
                case ADDED -> "[A] ";
                case DELETED -> "[D] ";
                case UNTRACKED -> "[?] ";
                case RENAMED -> "[R] ";
                case STAGED -> "[S] ";
            };
            fileList.getItems().add(prefix + entry.path());
        }
    }
}

package com.jvengine.editor.panels;

import com.jvengine.editor.EditorState;
import javafx.scene.control.TextArea;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public final class ConsolePanel extends VBox {

    private final TextArea textArea;

    public ConsolePanel(EditorState state) {
        textArea = new TextArea();
        textArea.setEditable(false);
        textArea.setWrapText(true);
        VBox.setVgrow(textArea, Priority.ALWAYS);

        state.logMessages().addListener((javafx.collections.ListChangeListener<String>) change -> {
            while (change.next()) {
                if (change.wasAdded()) {
                    for (String msg : change.getAddedSubList()) {
                        textArea.appendText(msg + "\n");
                    }
                }
            }
        });

        getChildren().add(textArea);
    }

    public void clear() {
        textArea.clear();
    }
}

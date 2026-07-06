package com.jvengine.editor.panels;

import com.jvengine.core.profiler.Profiler;
import com.jvengine.core.profiler.ProfileSnapshot;
import javafx.animation.AnimationTimer;
import javafx.geometry.Insets;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.util.Map;

public final class ProfilerPanel extends VBox {

    private final Label statsLabel;
    private final Label systemsLabel;
    private final Canvas graphCanvas;
    private AnimationTimer timer;

    public ProfilerPanel() {
        setPadding(new Insets(8));
        setSpacing(6);

        statsLabel = new Label("Waiting for preview...");
        statsLabel.getStyleClass().add("console-text");

        systemsLabel = new Label("");
        systemsLabel.getStyleClass().add("console-text");

        graphCanvas = new Canvas(400, 80);

        VBox.setVgrow(graphCanvas, Priority.NEVER);

        getChildren().addAll(statsLabel, graphCanvas, systemsLabel);

        timer = new AnimationTimer() {
            private long lastUpdate;
            @Override
            public void handle(long now) {
                if (now - lastUpdate < 200_000_000L) return;
                lastUpdate = now;
                updateStats();
            }
        };
        timer.start();
    }

    private void updateStats() {
        Profiler profiler = Profiler.get();
        ProfileSnapshot snap = profiler.snapshot();

        if (snap.frameNumber() == 0) {
            statsLabel.setText("Waiting for preview...");
            systemsLabel.setText("");
            return;
        }

        statsLabel.setText(String.format(
                "FPS: %.0f  |  Frame: %.2f ms  |  Draw calls: %d  |  Triangles: %d  |  Heap: %.0f / %.0f MB (%.0f%%)",
                snap.fps(), snap.frameTimeMs(),
                snap.drawCalls(), snap.triangleCount(),
                snap.heapUsedMB(), snap.heapMaxMB(), snap.heapPercent()
        ));

        StringBuilder sb = new StringBuilder("Systems: ");
        for (Map.Entry<String, Double> entry : snap.systemTimings().entrySet()) {
            sb.append(entry.getKey()).append(": ")
              .append(String.format("%.2f", entry.getValue())).append(" ms  ");
        }
        systemsLabel.setText(sb.toString());

        drawGraph(profiler);
    }

    private void drawGraph(Profiler profiler) {
        double w = graphCanvas.getWidth();
        double h = graphCanvas.getHeight();
        GraphicsContext gc = graphCanvas.getGraphicsContext2D();

        gc.setFill(Color.rgb(30, 30, 40));
        gc.fillRect(0, 0, w, h);

        double[] history = profiler.frameTimeHistory();
        int startIdx = profiler.frameHistoryIndex();
        int len = history.length;

        double maxMs = 33.33;
        for (double v : history) {
            if (v > maxMs) maxMs = v;
        }

        double barWidth = w / len;

        gc.setStroke(Color.rgb(80, 80, 80));
        double target60 = h * (1.0 - 16.67 / maxMs);
        gc.strokeLine(0, target60, w, target60);
        double target30 = h * (1.0 - 33.33 / maxMs);
        gc.strokeLine(0, target30, w, target30);

        for (int i = 0; i < len; i++) {
            int idx = (startIdx + i) % len;
            double ms = history[idx];
            double barH = (ms / maxMs) * h;

            Color color;
            if (ms < 16.67) color = Color.rgb(80, 200, 80);
            else if (ms < 33.33) color = Color.rgb(220, 180, 40);
            else color = Color.rgb(220, 60, 60);

            gc.setFill(color);
            gc.fillRect(i * barWidth, h - barH, Math.max(barWidth - 1, 1), barH);
        }

        gc.setFill(Color.rgb(180, 180, 180));
        gc.fillText("16ms", 2, target60 - 2);
        gc.fillText("33ms", 2, target30 - 2);
    }

    public void stopTimer() {
        if (timer != null) timer.stop();
    }
}

package com.jvengine.editor.panels;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.jvengine.editor.EditorScene;
import com.jvengine.editor.EditorState;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.MouseButton;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.TextAlignment;

public final class SceneViewportPanel extends StackPane {

    private static final double MIN_ZOOM = 5.0;
    private static final double MAX_ZOOM = 400.0;
    private static final double DEFAULT_ZOOM = 50.0;
    private static final Color GRID_COLOR = Color.web("#333333");
    private static final Color GRID_ORIGIN_COLOR = Color.web("#555555");
    private static final Color BG_COLOR = Color.web("#1a1a1a");
    private static final Color ENTITY_COLOR = Color.web("#8a8a8a");
    private static final Color ENTITY_FILL = Color.web("#3c3f41", 0.5);
    private static final Color SELECTED_COLOR = Color.web("#4a9dfc");
    private static final Color SELECTED_FILL = Color.web("#4a9dfc", 0.15);
    private static final Color NAME_COLOR = Color.web("#cccccc");
    private static final Color GIZMO_X = Color.web("#e74c3c");
    private static final Color GIZMO_Y = Color.web("#2ecc71");
    private static final Font NAME_FONT = Font.font("System", 11);
    private static final Font INFO_FONT = Font.font("System", 10);

    private final EditorState state;
    private final Canvas canvas;

    private double camX = 0, camY = 0;
    private double zoom = DEFAULT_ZOOM;

    private double dragStartX, dragStartY;
    private double dragCamStartX, dragCamStartY;
    private boolean dragging;

    private boolean mode2D;

    public SceneViewportPanel(EditorState state) {
        this.state = state;
        this.canvas = new Canvas();

        getChildren().add(canvas);

        canvas.widthProperty().bind(widthProperty());
        canvas.heightProperty().bind(heightProperty());
        canvas.widthProperty().addListener((obs, o, n) -> redraw());
        canvas.heightProperty().addListener((obs, o, n) -> redraw());

        setupMouseHandlers();

        state.selectedEntityProperty().addListener((obs, o, n) -> redraw());
    }

    public void setMode2D(boolean mode2D) {
        this.mode2D = mode2D;
    }

    public void refresh() {
        redraw();
    }

    public void resetView() {
        camX = 0;
        camY = 0;
        zoom = DEFAULT_ZOOM;
        redraw();
    }

    private void setupMouseHandlers() {
        canvas.setOnMousePressed(e -> {
            if (e.getButton() == MouseButton.MIDDLE || e.getButton() == MouseButton.SECONDARY) {
                dragging = true;
                dragStartX = e.getX();
                dragStartY = e.getY();
                dragCamStartX = camX;
                dragCamStartY = camY;
            } else if (e.getButton() == MouseButton.PRIMARY) {
                int hit = findEntityAt(e.getX(), e.getY());
                state.selectEntity(hit);
            }
        });

        canvas.setOnMouseDragged(e -> {
            if (dragging) {
                double dx = e.getX() - dragStartX;
                double dy = e.getY() - dragStartY;
                camX = dragCamStartX - dx / zoom;
                camY = dragCamStartY + dy / zoom;
                redraw();
            }
        });

        canvas.setOnMouseReleased(e -> {
            if (e.getButton() == MouseButton.MIDDLE || e.getButton() == MouseButton.SECONDARY) {
                dragging = false;
            }
        });

        canvas.setOnScroll((ScrollEvent e) -> {
            double factor = e.getDeltaY() > 0 ? 1.15 : 1.0 / 1.15;
            double newZoom = zoom * factor;
            if (newZoom < MIN_ZOOM || newZoom > MAX_ZOOM) return;

            double mouseWorldX = screenToWorldX(e.getX());
            double mouseWorldY = screenToWorldY(e.getY());

            zoom = newZoom;

            double newScreenX = worldToScreenX(mouseWorldX);
            double newScreenY = worldToScreenY(mouseWorldY);
            camX += (newScreenX - e.getX()) / zoom;
            camY -= (newScreenY - e.getY()) / zoom;

            redraw();
        });
    }

    private double worldToScreenX(double wx) {
        return (wx - camX) * zoom + canvas.getWidth() / 2;
    }

    private double worldToScreenY(double wy) {
        return canvas.getHeight() / 2 - (wy - camY) * zoom;
    }

    private double screenToWorldX(double sx) {
        return (sx - canvas.getWidth() / 2) / zoom + camX;
    }

    private double screenToWorldY(double sy) {
        return -(sy - canvas.getHeight() / 2) / zoom + camY;
    }

    private void redraw() {
        double w = canvas.getWidth();
        double h = canvas.getHeight();
        if (w <= 0 || h <= 0) return;

        GraphicsContext gc = canvas.getGraphicsContext2D();

        gc.setFill(BG_COLOR);
        gc.fillRect(0, 0, w, h);

        drawGrid(gc, w, h);
        drawEntities(gc);
        drawSelectedGizmo(gc);
        drawOverlayInfo(gc, w, h);
    }

    private void drawGrid(GraphicsContext gc, double w, double h) {
        double gridSpacing = computeGridSpacing();

        double worldLeft = screenToWorldX(0);
        double worldRight = screenToWorldX(w);
        double worldTop = screenToWorldY(0);
        double worldBottom = screenToWorldY(h);

        double minX = Math.floor(worldLeft / gridSpacing) * gridSpacing;
        double maxX = Math.ceil(worldRight / gridSpacing) * gridSpacing;
        double minY = Math.floor(worldBottom / gridSpacing) * gridSpacing;
        double maxY = Math.ceil(worldTop / gridSpacing) * gridSpacing;

        gc.setLineWidth(1);
        gc.setStroke(GRID_COLOR);

        for (double gx = minX; gx <= maxX; gx += gridSpacing) {
            double sx = worldToScreenX(gx);
            gc.strokeLine(sx, 0, sx, h);
        }
        for (double gy = minY; gy <= maxY; gy += gridSpacing) {
            double sy = worldToScreenY(gy);
            gc.strokeLine(0, sy, w, sy);
        }

        gc.setStroke(GRID_ORIGIN_COLOR);
        gc.setLineWidth(1.5);
        double ox = worldToScreenX(0);
        double oy = worldToScreenY(0);
        if (ox >= 0 && ox <= w) gc.strokeLine(ox, 0, ox, h);
        if (oy >= 0 && oy <= h) gc.strokeLine(0, oy, w, oy);
    }

    private double computeGridSpacing() {
        double targetPixels = 50;
        double worldTarget = targetPixels / zoom;
        double[] steps = {0.1, 0.25, 0.5, 1, 2, 5, 10, 25, 50, 100};
        for (double s : steps) {
            if (s >= worldTarget) return s;
        }
        return 100;
    }

    private void drawEntities(GraphicsContext gc) {
        EditorScene scene = state.scene();
        if (scene == null) return;

        int selected = state.selectedEntity();

        for (int i = 0; i < scene.entityCount(); i++) {
            drawEntity(gc, scene.getEntity(i), i, i == selected);
        }
    }

    private void drawEntity(GraphicsContext gc, EditorScene.EntityData entity,
                            int index, boolean selected) {
        JsonObject transform = entity.components.get("Transform");
        if (transform == null) return;

        float[] pos = readVec3(transform.getAsJsonArray("position"));
        float[] scl = readVec3(transform.getAsJsonArray("scale"));

        double wx = pos[0];
        double wy = mode2D ? pos[1] : -pos[2];
        double sw = Math.abs(scl[0]);
        double sh = mode2D ? Math.abs(scl[1]) : Math.abs(scl[2]);

        if (sw < 0.01) sw = 0.2;
        if (sh < 0.01) sh = 0.2;

        double sx = worldToScreenX(wx);
        double sy = worldToScreenY(wy);
        double pw = sw * zoom;
        double ph = sh * zoom;

        JsonObject sprite = entity.components.get("Sprite");
        JsonObject meshRenderer = entity.components.get("MeshRenderer");
        JsonObject particleEmitter = entity.components.get("ParticleEmitter");

        if (sprite != null) {
            drawSpriteEntity(gc, sprite, sx, sy, pw, ph, selected);
        } else if (meshRenderer != null) {
            drawMeshEntity(gc, meshRenderer, sx, sy, pw, ph, selected);
        } else if (particleEmitter != null) {
            drawParticleEntity(gc, sx, sy, selected);
        } else {
            drawEmptyEntity(gc, sx, sy, selected);
        }

        gc.setFill(selected ? SELECTED_COLOR : NAME_COLOR);
        gc.setFont(NAME_FONT);
        gc.setTextAlign(TextAlignment.CENTER);
        gc.fillText(entity.name, sx, sy - ph / 2 - 6);
    }

    private void drawSpriteEntity(GraphicsContext gc, JsonObject sprite,
                                  double sx, double sy, double pw, double ph,
                                  boolean selected) {
        double r = sprite.has("r") ? sprite.get("r").getAsDouble() : 1;
        double g = sprite.has("g") ? sprite.get("g").getAsDouble() : 1;
        double b = sprite.has("b") ? sprite.get("b").getAsDouble() : 1;
        double a = sprite.has("a") ? sprite.get("a").getAsDouble() : 1;

        Color fillColor = Color.color(
                clamp(r), clamp(g), clamp(b), clamp(a) * 0.6);
        Color strokeColor = selected ? SELECTED_COLOR :
                Color.color(clamp(r), clamp(g), clamp(b), clamp(a));

        gc.setFill(fillColor);
        gc.fillRect(sx - pw / 2, sy - ph / 2, pw, ph);

        gc.setStroke(strokeColor);
        gc.setLineWidth(selected ? 2.5 : 1.5);
        gc.strokeRect(sx - pw / 2, sy - ph / 2, pw, ph);
    }

    private void drawMeshEntity(GraphicsContext gc, JsonObject meshRenderer,
                                double sx, double sy, double pw, double ph,
                                boolean selected) {
        String meshName = meshRenderer.has("mesh") ?
                meshRenderer.get("mesh").getAsString() : "";

        gc.setFill(selected ? SELECTED_FILL : ENTITY_FILL);
        gc.setStroke(selected ? SELECTED_COLOR : ENTITY_COLOR);
        gc.setLineWidth(selected ? 2.5 : 1.5);

        if (meshName.contains("triangle")) {
            double[] xPoints = {sx, sx - pw / 2, sx + pw / 2};
            double[] yPoints = {sy - ph / 2, sy + ph / 2, sy + ph / 2};
            gc.fillPolygon(xPoints, yPoints, 3);
            gc.strokePolygon(xPoints, yPoints, 3);
        } else {
            gc.fillRect(sx - pw / 2, sy - ph / 2, pw, ph);
            gc.strokeRect(sx - pw / 2, sy - ph / 2, pw, ph);
            if (!selected) {
                gc.setStroke(Color.web("#555555"));
                gc.setLineWidth(0.5);
                gc.strokeLine(sx - pw / 2, sy - ph / 2, sx + pw / 2, sy + ph / 2);
                gc.strokeLine(sx + pw / 2, sy - ph / 2, sx - pw / 2, sy + ph / 2);
            }
        }
    }

    private void drawParticleEntity(GraphicsContext gc, double sx, double sy,
                                    boolean selected) {
        double size = 8;
        Color color = selected ? SELECTED_COLOR : Color.web("#ff9900");
        gc.setFill(color);

        for (int i = 0; i < 5; i++) {
            double angle = i * 72.0 * Math.PI / 180.0;
            double px = sx + Math.cos(angle) * size;
            double py = sy + Math.sin(angle) * size;
            gc.fillOval(px - 2, py - 2, 4, 4);
        }
        gc.fillOval(sx - 3, sy - 3, 6, 6);
    }

    private void drawEmptyEntity(GraphicsContext gc, double sx, double sy,
                                 boolean selected) {
        Color color = selected ? SELECTED_COLOR : ENTITY_COLOR;
        gc.setStroke(color);
        gc.setLineWidth(1.5);
        double s = 6;
        gc.strokeLine(sx - s, sy, sx + s, sy);
        gc.strokeLine(sx, sy - s, sx, sy + s);
        gc.strokeOval(sx - s, sy - s, s * 2, s * 2);
    }

    private void drawSelectedGizmo(GraphicsContext gc) {
        int sel = state.selectedEntity();
        EditorScene scene = state.scene();
        if (sel < 0 || scene == null || sel >= scene.entityCount()) return;

        EditorScene.EntityData entity = scene.getEntity(sel);
        JsonObject transform = entity.components.get("Transform");
        if (transform == null) return;

        float[] pos = readVec3(transform.getAsJsonArray("position"));
        double wx = pos[0];
        double wy = mode2D ? pos[1] : -pos[2];
        double sx = worldToScreenX(wx);
        double sy = worldToScreenY(wy);

        double gizmoLen = 30;

        gc.setStroke(GIZMO_X);
        gc.setLineWidth(2);
        gc.strokeLine(sx, sy, sx + gizmoLen, sy);
        gc.fillPolygon(
                new double[]{sx + gizmoLen, sx + gizmoLen - 6, sx + gizmoLen - 6},
                new double[]{sy, sy - 4, sy + 4}, 3);
        gc.setFill(GIZMO_X);
        gc.fillPolygon(
                new double[]{sx + gizmoLen, sx + gizmoLen - 6, sx + gizmoLen - 6},
                new double[]{sy, sy - 4, sy + 4}, 3);

        gc.setStroke(GIZMO_Y);
        gc.setLineWidth(2);
        gc.strokeLine(sx, sy, sx, sy - gizmoLen);
        gc.setFill(GIZMO_Y);
        gc.fillPolygon(
                new double[]{sx, sx - 4, sx + 4},
                new double[]{sy - gizmoLen, sy - gizmoLen + 6, sy - gizmoLen + 6}, 3);
    }

    private void drawOverlayInfo(GraphicsContext gc, double w, double h) {
        gc.setFill(Color.web("#888888"));
        gc.setFont(INFO_FONT);
        gc.setTextAlign(TextAlignment.LEFT);

        String viewLabel = mode2D ? "2D View (XY)" : "3D Top-Down (XZ)";
        int entityCount = state.scene() != null ? state.scene().entityCount() : 0;
        String info = String.format("%s | Entities: %d | Zoom: %.0f%%",
                viewLabel, entityCount, zoom / DEFAULT_ZOOM * 100);
        gc.fillText(info, 8, h - 8);

        gc.setTextAlign(TextAlignment.RIGHT);
        gc.fillText("Right-click drag: pan | Scroll: zoom | Click: select", w - 8, h - 8);
    }

    private int findEntityAt(double mx, double my) {
        EditorScene scene = state.scene();
        if (scene == null) return -1;

        for (int i = scene.entityCount() - 1; i >= 0; i--) {
            EditorScene.EntityData entity = scene.getEntity(i);
            JsonObject transform = entity.components.get("Transform");
            if (transform == null) continue;

            float[] pos = readVec3(transform.getAsJsonArray("position"));
            float[] scl = readVec3(transform.getAsJsonArray("scale"));

            double wx = pos[0];
            double wy = mode2D ? pos[1] : -pos[2];
            double sw = Math.max(Math.abs(scl[0]), 0.2);
            double sh = Math.max(mode2D ? Math.abs(scl[1]) : Math.abs(scl[2]), 0.2);

            double sx = worldToScreenX(wx);
            double sy = worldToScreenY(wy);
            double pw = sw * zoom;
            double ph = sh * zoom;

            double minPx = Math.max(pw, 16);
            double minPy = Math.max(ph, 16);

            if (mx >= sx - minPx / 2 && mx <= sx + minPx / 2 &&
                    my >= sy - minPy / 2 && my <= sy + minPy / 2) {
                return i;
            }
        }
        return -1;
    }

    private static float[] readVec3(JsonArray arr) {
        if (arr == null || arr.size() < 3) return new float[]{0, 0, 0};
        return new float[]{
                arr.get(0).getAsFloat(),
                arr.get(1).getAsFloat(),
                arr.get(2).getAsFloat()
        };
    }

    private static double clamp(double v) {
        return Math.max(0, Math.min(1, v));
    }
}

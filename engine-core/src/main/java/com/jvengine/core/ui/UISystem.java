package com.jvengine.core.ui;

import com.jvengine.core.Window;
import com.jvengine.core.ecs.ComponentStore;
import com.jvengine.core.ecs.GameSystem;
import com.jvengine.core.ecs.Scene;

import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT;

public final class UISystem implements GameSystem {

    private final Window window;
    private boolean wasLeftDown;

    public UISystem(Window window) {
        this.window = window;
    }

    @Override
    public void update(Scene scene, float deltaTime) {
        double mx = window.getMouseX();
        double my = window.getMouseY();
        boolean leftDown = window.isMouseButtonPressed(GLFW_MOUSE_BUTTON_LEFT);
        boolean leftReleased = wasLeftDown && !leftDown;

        ComponentStore<UIButtonComponent> buttons = scene.componentStore(UIButtonComponent.class);
        for (int entity : buttons.entities()) {
            UIButtonComponent btn = buttons.get(entity);
            boolean over = mx >= btn.x() && mx <= btn.x() + btn.width()
                        && my >= btn.y() && my <= btn.y() + btn.height();
            boolean press = over && leftDown;
            boolean click = over && leftReleased;
            btn.updateState(over, press, click);
        }

        wasLeftDown = leftDown;
    }
}

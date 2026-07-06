package com.jvengine.editor.plugin;

import javafx.scene.Node;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public final class EditorPluginContext {

    public record PanelRegistration(String title, Supplier<Node> factory) {}
    public record MenuRegistration(String menu, String label, Runnable action) {}

    private final List<PanelRegistration> panels = new ArrayList<>();
    private final List<MenuRegistration> menuItems = new ArrayList<>();

    public void registerPanel(String title, Supplier<Node> panelFactory) {
        panels.add(new PanelRegistration(title, panelFactory));
    }

    public void registerMenuItem(String menu, String label, Runnable action) {
        menuItems.add(new MenuRegistration(menu, label, action));
    }

    public List<PanelRegistration> panels() { return panels; }
    public List<MenuRegistration> menuItems() { return menuItems; }
}

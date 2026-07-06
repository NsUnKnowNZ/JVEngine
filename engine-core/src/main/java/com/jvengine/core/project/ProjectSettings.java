package com.jvengine.core.project;

public final class ProjectSettings {

    private int windowWidth = 1280;
    private int windowHeight = 720;

    public int windowWidth() { return windowWidth; }
    public int windowHeight() { return windowHeight; }

    public void setWindowWidth(int windowWidth) { this.windowWidth = windowWidth; }
    public void setWindowHeight(int windowHeight) { this.windowHeight = windowHeight; }
}

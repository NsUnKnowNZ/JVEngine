package com.jvengine.core;

import org.lwjgl.glfw.GLFWImage;
import org.lwjgl.system.MemoryStack;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.stb.STBImage.*;
import static org.lwjgl.system.MemoryStack.stackPush;
import static org.lwjgl.system.MemoryUtil.NULL;

public final class Window implements Disposable {

    private long handle;
    private int width;
    private int height;
    private boolean resized;
    private final String title;

    public Window(String title, int width, int height) {
        this.title = title;
        this.width = width;
        this.height = height;
    }

    public void init() {
        if (!glfwInit()) {
            throw new RuntimeException("Failed to initialize GLFW");
        }

        glfwDefaultWindowHints();
        glfwWindowHint(GLFW_CLIENT_API, GLFW_NO_API);
        glfwWindowHint(GLFW_RESIZABLE, GLFW_TRUE);

        handle = glfwCreateWindow(width, height, title, NULL, NULL);
        if (handle == NULL) {
            glfwTerminate();
            throw new RuntimeException("Failed to create GLFW window");
        }

        glfwSetFramebufferSizeCallback(handle, (window, w, h) -> {
            this.width = w;
            this.height = h;
            this.resized = true;
        });

        try (MemoryStack stack = stackPush()) {
            IntBuffer pWidth = stack.mallocInt(1);
            IntBuffer pHeight = stack.mallocInt(1);
            glfwGetFramebufferSize(handle, pWidth, pHeight);
            width = pWidth.get(0);
            height = pHeight.get(0);
        }
    }

    public boolean shouldClose() {
        return glfwWindowShouldClose(handle);
    }

    public void pollEvents() {
        glfwPollEvents();
    }

    public void waitEvents() {
        glfwWaitEvents();
    }

    public long handle() {
        return handle;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public boolean resized() {
        return resized;
    }

    public void resetResized() {
        resized = false;
    }

    public boolean isKeyPressed(int key) {
        return glfwGetKey(handle, key) == GLFW_PRESS;
    }

    public boolean isMouseButtonPressed(int button) {
        return glfwGetMouseButton(handle, button) == GLFW_PRESS;
    }

    public double getMouseX() {
        try (MemoryStack stack = stackPush()) {
            var xBuf = stack.mallocDouble(1);
            var yBuf = stack.mallocDouble(1);
            glfwGetCursorPos(handle, xBuf, yBuf);
            return xBuf.get(0);
        }
    }

    public double getMouseY() {
        try (MemoryStack stack = stackPush()) {
            var xBuf = stack.mallocDouble(1);
            var yBuf = stack.mallocDouble(1);
            glfwGetCursorPos(handle, xBuf, yBuf);
            return yBuf.get(0);
        }
    }

    public void setIcon(String filePath) {
        try (MemoryStack stack = stackPush()) {
            IntBuffer w = stack.mallocInt(1);
            IntBuffer h = stack.mallocInt(1);
            IntBuffer ch = stack.mallocInt(1);

            ByteBuffer pixels = stbi_load(filePath, w, h, ch, STBI_rgb_alpha);
            if (pixels == null) return;

            GLFWImage.Buffer icons = GLFWImage.calloc(1, stack);
            icons.get(0).set(w.get(0), h.get(0), pixels);
            glfwSetWindowIcon(handle, icons);
            stbi_image_free(pixels);
        }
    }

    public double getTime() {
        return glfwGetTime();
    }

    @Override
    public void dispose() {
        glfwDestroyWindow(handle);
        glfwTerminate();
    }
}

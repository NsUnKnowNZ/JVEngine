package com.jvengine.core.ecs;

import java.util.ArrayList;
import java.util.List;

public final class SpriteAnimationComponent implements Component {

    private final List<Frame> frames = new ArrayList<>();
    private float frameDuration = 0.1f;
    private boolean loop = true;
    private boolean playing = true;

    private float elapsed;
    private int currentFrame;

    public record Frame(float uvX, float uvY, float uvW, float uvH) {}

    public SpriteAnimationComponent addFrame(float uvX, float uvY, float uvW, float uvH) {
        frames.add(new Frame(uvX, uvY, uvW, uvH));
        return this;
    }

    public SpriteAnimationComponent addFrameStrip(int frameCount, float frameWidth, float frameHeight) {
        for (int i = 0; i < frameCount; i++) {
            frames.add(new Frame(i * frameWidth, 0, frameWidth, frameHeight));
        }
        return this;
    }

    public List<Frame> frames() { return frames; }
    public int frameCount() { return frames.size(); }
    public int currentFrameIndex() { return currentFrame; }

    public Frame currentFrame() {
        if (frames.isEmpty()) return null;
        return frames.get(currentFrame);
    }

    public float frameDuration() { return frameDuration; }
    public SpriteAnimationComponent setFrameDuration(float duration) {
        this.frameDuration = duration;
        return this;
    }

    public boolean loop() { return loop; }
    public SpriteAnimationComponent setLoop(boolean loop) { this.loop = loop; return this; }

    public boolean playing() { return playing; }
    public void play() { playing = true; }
    public void stop() { playing = false; }

    public void reset() {
        currentFrame = 0;
        elapsed = 0;
    }

    public void advance(float deltaTime) {
        if (!playing || frames.isEmpty()) return;
        elapsed += deltaTime;
        if (elapsed >= frameDuration) {
            elapsed -= frameDuration;
            currentFrame++;
            if (currentFrame >= frames.size()) {
                currentFrame = loop ? 0 : frames.size() - 1;
                if (!loop) playing = false;
            }
        }
    }
}

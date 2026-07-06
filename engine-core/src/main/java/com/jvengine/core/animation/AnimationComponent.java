package com.jvengine.core.animation;

import com.jvengine.core.ecs.Component;

public final class AnimationComponent implements Component {

    private AnimationClip clip;
    private float time;
    private float speed = 1f;
    private boolean playing = true;
    private boolean loop = true;
    private boolean pingPong;
    private boolean forward = true;

    public AnimationComponent() {}

    public AnimationComponent(AnimationClip clip) {
        this.clip = clip;
    }

    public AnimationClip clip() { return clip; }
    public void setClip(AnimationClip clip) {
        this.clip = clip;
        this.time = 0;
        this.forward = true;
    }

    public float time() { return time; }
    public void setTime(float time) { this.time = time; }

    public float speed() { return speed; }
    public AnimationComponent setSpeed(float speed) { this.speed = speed; return this; }

    public boolean playing() { return playing; }
    public void play() { playing = true; }
    public void pause() { playing = false; }
    public void stop() { playing = false; time = 0; forward = true; }

    public boolean loop() { return loop; }
    public AnimationComponent setLoop(boolean loop) { this.loop = loop; return this; }

    public boolean pingPong() { return pingPong; }
    public AnimationComponent setPingPong(boolean pingPong) { this.pingPong = pingPong; return this; }

    boolean isForward() { return forward; }
    void setForward(boolean forward) { this.forward = forward; }
}

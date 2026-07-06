package com.jvengine.core.audio;

import com.jvengine.core.ecs.Component;

public final class AudioListenerComponent implements Component {

    private boolean active = true;

    public boolean active() { return active; }
    public void setActive(boolean active) { this.active = active; }
}

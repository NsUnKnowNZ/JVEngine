package com.jvengine.core.ecs;

public final class NameComponent implements Component {

    private String name;

    public NameComponent(String name) {
        this.name = name;
    }

    public String name() { return name; }

    public void setName(String name) { this.name = name; }

    @Override
    public String toString() {
        return name;
    }
}

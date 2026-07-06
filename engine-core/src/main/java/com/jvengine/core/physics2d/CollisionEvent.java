package com.jvengine.core.physics2d;

public record CollisionEvent(int entityA, int entityB, Type type) {

    public enum Type { ENTER, EXIT }

    public boolean involves(int entity) {
        return entityA == entity || entityB == entity;
    }

    public int other(int entity) {
        return entityA == entity ? entityB : entityA;
    }
}

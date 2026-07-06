package com.jvengine.example.plugin;

import com.jvengine.core.ecs.Component;

public final class HealthComponent implements Component {

    private float health;
    private float maxHealth;
    private float regenRate;

    public HealthComponent() {
        this(100f, 100f, 0f);
    }

    public HealthComponent(float health, float maxHealth, float regenRate) {
        this.health = health;
        this.maxHealth = maxHealth;
        this.regenRate = regenRate;
    }

    public float health() { return health; }
    public float maxHealth() { return maxHealth; }
    public float regenRate() { return regenRate; }
    public boolean isDead() { return health <= 0; }

    public void setHealth(float health) { this.health = Math.min(health, maxHealth); }
    public void setMaxHealth(float maxHealth) { this.maxHealth = maxHealth; }
    public void setRegenRate(float regenRate) { this.regenRate = regenRate; }

    public void damage(float amount) {
        health = Math.max(0, health - amount);
    }

    public void heal(float amount) {
        health = Math.min(maxHealth, health + amount);
    }
}

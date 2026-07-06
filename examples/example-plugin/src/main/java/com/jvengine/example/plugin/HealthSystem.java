package com.jvengine.example.plugin;

import com.jvengine.core.ecs.ComponentStore;
import com.jvengine.core.ecs.GameSystem;
import com.jvengine.core.ecs.Scene;

public final class HealthSystem implements GameSystem {

    @Override
    public void update(Scene scene, float deltaTime) {
        ComponentStore<HealthComponent> store = scene.componentStore(HealthComponent.class);
        for (int entity : store.entities()) {
            HealthComponent hc = store.get(entity);
            if (hc.regenRate() > 0 && !hc.isDead() && hc.health() < hc.maxHealth()) {
                hc.heal(hc.regenRate() * deltaTime);
            }
        }
    }
}

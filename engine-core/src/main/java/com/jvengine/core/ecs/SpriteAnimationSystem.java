package com.jvengine.core.ecs;

public final class SpriteAnimationSystem implements GameSystem {

    @Override
    public void update(Scene scene, float deltaTime) {
        ComponentStore<SpriteAnimationComponent> animations =
                scene.componentStore(SpriteAnimationComponent.class);

        for (int entity : animations.entities()) {
            animations.get(entity).advance(deltaTime);
        }
    }
}

package com.jvengine.core.ecs;

public final class TransformSystem implements GameSystem {

    @Override
    public void update(Scene scene, float deltaTime) {
        ComponentStore<TransformComponent> transforms = scene.componentStore(TransformComponent.class);
        if (transforms.size() == 0) return;

        for (int entity : transforms.entities()) {
            if (scene.getParent(entity) == 0) {
                updateRecursive(scene, entity, transforms);
            }
        }
    }

    private void updateRecursive(Scene scene, int entity,
                                 ComponentStore<TransformComponent> transforms) {
        TransformComponent transform = transforms.get(entity);
        if (transform == null) return;

        transform.computeLocalMatrix();

        int parent = scene.getParent(entity);
        if (parent != 0 && transforms.has(parent)) {
            transforms.get(parent).worldMatrix()
                    .mul(transform.localMatrix(), transform.worldMatrix());
        } else {
            transform.worldMatrix().set(transform.localMatrix());
        }

        for (int child : scene.getChildren(entity)) {
            updateRecursive(scene, child, transforms);
        }
    }
}

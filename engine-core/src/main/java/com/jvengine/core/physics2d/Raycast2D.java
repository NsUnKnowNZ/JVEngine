package com.jvengine.core.physics2d;

import com.jvengine.core.ecs.ComponentStore;
import com.jvengine.core.ecs.Scene;
import com.jvengine.core.ecs.TransformComponent;
import org.joml.Vector2f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class Raycast2D {

    public record Hit(int entity, float distance, float pointX, float pointY) {}

    public static Hit cast(Scene scene, float originX, float originY,
                           float dirX, float dirY, float maxDistance) {
        List<Hit> hits = castAll(scene, originX, originY, dirX, dirY, maxDistance);
        return hits.isEmpty() ? null : hits.get(0);
    }

    public static List<Hit> castAll(Scene scene, float originX, float originY,
                                    float dirX, float dirY, float maxDistance) {
        float len = (float) Math.sqrt(dirX * dirX + dirY * dirY);
        if (len < 1e-8f) return List.of();
        float ndx = dirX / len;
        float ndy = dirY / len;

        ComponentStore<TransformComponent> transforms = scene.componentStore(TransformComponent.class);
        ComponentStore<BoxCollider2DComponent> boxes = scene.componentStore(BoxCollider2DComponent.class);

        List<Hit> hits = new ArrayList<>();

        for (int entity : boxes.entities()) {
            TransformComponent tc = transforms.get(entity);
            BoxCollider2DComponent bc = boxes.get(entity);
            if (tc == null) continue;

            float cx = tc.position().x + bc.offsetX();
            float cy = tc.position().y + bc.offsetY();
            float hw = bc.halfWidth();
            float hh = bc.halfHeight();

            float t = rayVsAABB(originX, originY, ndx, ndy, cx, cy, hw, hh);
            if (t >= 0 && t <= maxDistance) {
                hits.add(new Hit(entity, t, originX + ndx * t, originY + ndy * t));
            }
        }

        hits.sort(Comparator.comparingDouble(Hit::distance));
        return hits;
    }

    private static float rayVsAABB(float ox, float oy, float dx, float dy,
                                   float cx, float cy, float hw, float hh) {
        float minX = cx - hw, maxX = cx + hw;
        float minY = cy - hh, maxY = cy + hh;

        float tmin = Float.NEGATIVE_INFINITY;
        float tmax = Float.POSITIVE_INFINITY;

        if (Math.abs(dx) > 1e-8f) {
            float t1 = (minX - ox) / dx;
            float t2 = (maxX - ox) / dx;
            if (t1 > t2) { float tmp = t1; t1 = t2; t2 = tmp; }
            tmin = Math.max(tmin, t1);
            tmax = Math.min(tmax, t2);
        } else {
            if (ox < minX || ox > maxX) return -1;
        }

        if (Math.abs(dy) > 1e-8f) {
            float t1 = (minY - oy) / dy;
            float t2 = (maxY - oy) / dy;
            if (t1 > t2) { float tmp = t1; t1 = t2; t2 = tmp; }
            tmin = Math.max(tmin, t1);
            tmax = Math.min(tmax, t2);
        } else {
            if (oy < minY || oy > maxY) return -1;
        }

        if (tmax < 0 || tmin > tmax) return -1;
        return tmin >= 0 ? tmin : tmax;
    }
}

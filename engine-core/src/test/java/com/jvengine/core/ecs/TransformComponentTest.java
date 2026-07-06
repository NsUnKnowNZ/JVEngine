package com.jvengine.core.ecs;

import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TransformComponentTest {

    @Test
    void defaultState() {
        TransformComponent tc = new TransformComponent();
        assertEquals(0, tc.position().x);
        assertEquals(0, tc.position().y);
        assertEquals(0, tc.position().z);
        assertEquals(1, tc.scale().x);
        assertEquals(1, tc.scale().y);
        assertEquals(1, tc.scale().z);
        assertTrue(tc.isDirty());
    }

    @Test
    void setPosition_marksDirty() {
        TransformComponent tc = new TransformComponent();
        tc.computeLocalMatrix();
        assertFalse(tc.isDirty());
        tc.setPosition(1, 2, 3);
        assertTrue(tc.isDirty());
        assertEquals(1, tc.position().x);
        assertEquals(2, tc.position().y);
        assertEquals(3, tc.position().z);
    }

    @Test
    void setScale_uniform() {
        TransformComponent tc = new TransformComponent();
        tc.setScale(2);
        assertEquals(2, tc.scale().x);
        assertEquals(2, tc.scale().y);
        assertEquals(2, tc.scale().z);
    }

    @Test
    void computeLocalMatrix_translation() {
        TransformComponent tc = new TransformComponent();
        tc.setPosition(3, 4, 5);
        tc.computeLocalMatrix();
        Matrix4f m = tc.localMatrix();
        assertEquals(3, m.m30(), 0.001f);
        assertEquals(4, m.m31(), 0.001f);
        assertEquals(5, m.m32(), 0.001f);
        assertFalse(tc.isDirty());
    }

    @Test
    void computeLocalMatrix_scale() {
        TransformComponent tc = new TransformComponent();
        tc.setScale(2, 3, 4);
        tc.computeLocalMatrix();
        Matrix4f m = tc.localMatrix();
        assertEquals(2, m.m00(), 0.001f);
        assertEquals(3, m.m11(), 0.001f);
        assertEquals(4, m.m22(), 0.001f);
    }
}

package com.jvengine.renderer.vulkan;

import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class Frustum {

    private final float[][] planes = new float[6][4];

    public void update(Matrix4f m) {
        // Gribb-Hartmann plane extraction. JOML mIJ = column I, row J.
        // Planes are extracted from rows: row3 ± rowN → (m0J, m1J, m2J, m3J) for row J.
        setPlane(0, m.m03() + m.m00(), m.m13() + m.m10(), m.m23() + m.m20(), m.m33() + m.m30()); // left
        setPlane(1, m.m03() - m.m00(), m.m13() - m.m10(), m.m23() - m.m20(), m.m33() - m.m30()); // right
        setPlane(2, m.m03() + m.m01(), m.m13() + m.m11(), m.m23() + m.m21(), m.m33() + m.m31()); // bottom
        setPlane(3, m.m03() - m.m01(), m.m13() - m.m11(), m.m23() - m.m21(), m.m33() - m.m31()); // top
        setPlane(4, m.m03() + m.m02(), m.m13() + m.m12(), m.m23() + m.m22(), m.m33() + m.m32()); // near
        setPlane(5, m.m03() - m.m02(), m.m13() - m.m12(), m.m23() - m.m22(), m.m33() - m.m32()); // far
    }

    private void setPlane(int index, float a, float b, float c, float d) {
        float len = (float) Math.sqrt(a * a + b * b + c * c);
        planes[index][0] = a / len;
        planes[index][1] = b / len;
        planes[index][2] = c / len;
        planes[index][3] = d / len;
    }

    public boolean testSphere(Vector3f center, float radius) {
        for (float[] plane : planes) {
            float dist = plane[0] * center.x + plane[1] * center.y + plane[2] * center.z + plane[3];
            if (dist < -radius) return false;
        }
        return true;
    }

    public boolean testSphere(float cx, float cy, float cz, float radius) {
        for (float[] plane : planes) {
            float dist = plane[0] * cx + plane[1] * cy + plane[2] * cz + plane[3];
            if (dist < -radius) return false;
        }
        return true;
    }
}

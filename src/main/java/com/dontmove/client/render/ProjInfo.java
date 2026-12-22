package com.dontmove.client.render;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Splits Minecraft's level projection (perspective * view bob) back into a pure perspective and a rotation, so screen space
 * effects can rebuild positions from depth exactly. Pure maths.
 */
public final class ProjInfo {
    /** tan of the half angles, and the two depth terms of the perspective matrix. */
    public float tanX, tanY, p22, p32;
    /** World direction to post-bob camera space. */
    public final Matrix3f rotation = new Matrix3f();
    /** Shift of the view bob: camera space = rotation * (world - camera) + offset. */
    public final Vector3f offset = new Vector3f();

    public ProjInfo set(Matrix4f m, Matrix4f modelView) {
        float p00 = len(m.m00(), m.m10(), m.m20()), p11 = len(m.m01(), m.m11(), m.m21()), w = len(m.m03(), m.m13(), m.m23());
        tanX = w / p00; tanY = w / p11;
        // Row 3 is minus the bob rotation's z row.
        float bx = -m.m03() / w, by = -m.m13() / w, bz = -m.m23() / w, tz = -m.m33() / w;
        p22 = (m.m02() * bx + m.m12() * by + m.m22() * bz) / w;
        p32 = m.m32() / w - p22 * tz;
        offset.set(m.m30() / p00, m.m31() / p11, tz);
        // Column c of the matrix is (row0[c], row1[c], row2[c]).
        rotation.set(m.m00() / p00, m.m01() / p11, bx, m.m10() / p00, m.m11() / p11, by, m.m20() / p00, m.m21() / p11, bz);
        rotation.mul(new Matrix3f(modelView));
        return this;
    }

    public float linear(float rawDepth) { return p32 / (rawDepth * 2 - 1 + p22); }

    /** Screen position 0..1 in x,y; z is positive when in front. */
    public Vector3f screen(Vector3f worldDir, Vector3f out) {
        rotation.transform(worldDir, out);
        float z = -out.z;
        if (z < 1e-4f) return out.set(.5f, .5f, z);
        return out.set(out.x / z / tanX * .5f + .5f, out.y / z / tanY * .5f + .5f, z);
    }

    private static float len(float a, float b, float c) { return (float) Math.sqrt(a * a + b * b + c * c); }
}

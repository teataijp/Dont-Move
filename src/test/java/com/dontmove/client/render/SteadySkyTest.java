package com.dontmove.client.render;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** Walking must not move the planet: the sky projection is the same at every point of the bobbing cycle. */
public final class SteadySkyTest {
    public static void main(String[] a) {
        float fov = 1.22f, aspect = 1.78f; Matrix4f v = new Matrix4f().rotateX(.2f).rotateY(1.3f); double worst = 0, before = 0;
        Vector3f first = null, old = null;
        for (int i = 0; i < 400; i++) {
            double w = i * .05; float bob = .06f;
            Matrix4f p = new Matrix4f().setPerspective(fov, aspect, .05f, 1024).translate((float) Math.sin(w) * bob * .5f, (float) -Math.abs(Math.cos(w) * bob), 0)
                    .rotateZ((float) Math.toRadians(Math.sin(w) * bob * 3)).rotateX((float) Math.toRadians(Math.abs(Math.cos(w - .2) * bob) * 5));
            Matrix4f c = SkyRenderer.steady(p, new Matrix4f()), inv = new Matrix4f(v).transpose().scale(1 / c.m00(), 1 / c.m11(), -1);
            Vector3f d = inv.transformDirection(new Vector3f(.4f, .3f, 1)).normalize();
            Vector4f f = new Matrix4f(p).mul(v).invert().transform(new Vector4f(.4f, .3f, 1, 1)); Vector3f o = new Vector3f(f.x, f.y, f.z).normalize();
            if (first == null) { first = d; old = o; }
            worst = Math.max(worst, first.distance(d)); before = Math.max(before, old.distance(o));
        }
        double pixel = 2 * Math.tan(fov / 2) / 1080;
        System.out.printf("planet moves %.3f px while walking, %.1f px before%n", worst / pixel, before / pixel);
        if (worst / pixel > .02) throw new AssertionError("the sky still moves");
    }
}

package com.dontmove.task.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import org.joml.Vector3f;

/**
 * Small drawing vocabulary for animated workstations. One unit is a sixteenth of a block. Painters only see this class, so
 * they can also be captured to a file and looked at without a game client.
 */
public abstract class Draw {
    public static final int WHITE = 0xFFFFFFFF, CYAN = 0xFF5FE8F0, GREEN = 0xFF52F08A, RED = 0xFFFF4B62, AMBER = 0xFFFFC95C, DIM = 0xFF7C93A8, INK = 0xFF0A1424;
    public static final int[] MARK = {0xFFFF4B5C, 0xFF3D8BFF, 0xFFFFC53D, 0xFF43E07A, 0xFFB06CFF};

    public final PoseStack p = new PoseStack();

    /** Counter-clockwise quad seen from the front, corners as x, y, z, u, v (icon sheet, 0..1). glow ignores world light. */
    protected abstract void quad(float[] v, int argb, boolean glow);
    /** Baked model from the asset script. */
    public abstract void model(String name);
    public abstract void glass(String name);
    /** Task item standing on the current origin. */
    public abstract void item(String id, int variant);
    /** One line centred on the current origin, letters size units tall, facing +z. */
    protected abstract void line(String s, float size, int argb);
    /** Width of a line in font pixels; capitals are seven high. */
    protected abstract int pixels(String s);
    /** Half width of the display being painted, set by whoever draws its backdrop. */
    double half = 10;
    /** Announces a display around the current origin; everything written on it must stay inside. */
    protected void screen(double hw, double hh) { half = hw; }
    public double width(String s, double size) { return pixels(s) * size / 7; }

    public Draw push() { p.pushPose(); return this; }
    public Draw pop() { p.popPose(); return this; }
    public Draw to(double x, double y, double z) { p.translate(x, y, z); return this; }
    public Draw rx(double deg) { p.mulPose(Axis.XP.rotationDegrees((float) deg)); return this; }
    public Draw ry(double deg) { p.mulPose(Axis.YP.rotationDegrees((float) deg)); return this; }
    public Draw rz(double deg) { p.mulPose(Axis.ZP.rotationDegrees((float) deg)); return this; }
    public Draw size(double s) { p.scale((float) s, (float) s, (float) s); return this; }

    public static int alpha(int argb, double a) { return (int) Math.round(Math.max(0, Math.min(1, a)) * (argb >>> 24)) << 24 | argb & 0xFFFFFF; }
    public static int mix(int a, int b, double t) {
        t = Math.max(0, Math.min(1, t));
        int r = 0;
        for (int s = 0; s < 32; s += 8) r |= (int) Math.round((a >>> s & 255) * (1 - t) + (b >>> s & 255) * t) << s;
        return r;
    }

    private static float u(int icon) { return (icon % 8) / 8f; }
    private static float v(int icon) { return (icon / 8) / 8f; }
    private static final float W = 1 / 16f;

    public void rect(double x0, double y0, double x1, double y1, double z, int argb) { corner4(x0, y0, x1, y0, x1, y1, x0, y1, z, argb); }
    /** Flat glowing quad from four corners, counter-clockwise. */
    public void corner4(double ax, double ay, double bx, double by, double cx, double cy, double dx, double dy, double z, int argb) {
        if (argb >>> 24 < 8) return;
        float f = (float) z;
        quad(new float[]{(float) ax, (float) ay, f, W, W, (float) bx, (float) by, f, W, W, (float) cx, (float) cy, f, W, W, (float) dx, (float) dy, f, W, W}, argb, true);
    }
    public void icon(int id, double cx, double cy, double size, double z, int argb) { icon(id, cx, cy, size, z, argb, 0, 1); }
    /** Turned icon, of which only the lower part (0..1 of the height on screen) is shown. */
    public void icon(int id, double cx, double cy, double size, double z, int argb, double deg, double part) {
        if (argb >>> 24 < 8 || part <= 0) return;
        double top = -0.5 + Math.min(1, part), a = Math.toRadians(deg), c = Math.cos(a), s = Math.sin(a);
        // Free rotation turns the quad; a partial fill keeps the quad upright and turns the picture inside it.
        boolean turn = part >= 1;
        float[] q = new float[20];
        double[][] k = {{-0.5, -0.5}, {0.5, -0.5}, {0.5, top}, {-0.5, top}};
        for (int i = 0; i < 4; i++) {
            double x = k[i][0], y = k[i][1], px = x, py = y, tx = x, ty = y;
            if (turn) { px = x * c + y * s; py = -x * s + y * c; } else { tx = x * c - y * s; ty = x * s + y * c; }
            q[i * 5] = (float) (cx + px * size); q[i * 5 + 1] = (float) (cy + py * size); q[i * 5 + 2] = (float) z;
            q[i * 5 + 3] = u(id) + (float) ((tx * 0.98 + 0.5) / 8); q[i * 5 + 4] = v(id) + (float) ((0.5 - ty * 0.98) / 8);
        }
        quad(q, argb, true);
    }
    public void bar(double x0, double y0, double x1, double y1, double z, double w, int argb) {
        double dx = x1 - x0, dy = y1 - y0, l = Math.hypot(dx, dy);
        if (l < 1e-4) return;
        double nx = -dy / l * w / 2, ny = dx / l * w / 2;
        corner4(x0 - nx, y0 - ny, x1 - nx, y1 - ny, x1 + nx, y1 + ny, x0 + nx, y0 + ny, z, argb);
    }
    /** Ring segment in the facing plane; degrees run counter-clockwise from the right. */
    public void arc(double cx, double cy, double z, double r0, double r1, double from, double to, int argb) {
        int n = Math.max(1, (int) Math.ceil(Math.abs(to - from) / 12));
        for (int i = 0; i < n; i++) {
            double a = Math.toRadians(from + (to - from) * i / n), b = Math.toRadians(from + (to - from) * (i + 1) / n);
            if (b < a) { double t = a; a = b; b = t; }
            corner4(cx + Math.cos(a) * r0, cy + Math.sin(a) * r0, cx + Math.cos(a) * r1, cy + Math.sin(a) * r1, cx + Math.cos(b) * r1, cy + Math.sin(b) * r1, cx + Math.cos(b) * r0, cy + Math.sin(b) * r0, z, argb);
        }
    }
    public void frame(double x0, double y0, double x1, double y1, double z, double w, int argb) {
        rect(x0, y0, x1, y0 + w, z, argb); rect(x0, y1 - w, x1, y1, z, argb); rect(x0, y0 + w, x0 + w, y1 - w, z, argb); rect(x1 - w, y0 + w, x1, y1 - w, z, argb);
    }
    public void text(String s, double x, double y, double z, double size, int argb) { push().to(x, y, z); line(s, (float) size, argb); pop(); }

    /** Text that shrinks rather than leave its space. */
    public void fit(String s, double x, double y, double z, double size, double max, int argb) { text(s, x, y, z, Math.min(size, max * 7 / Math.max(1, pixels(s))), argb); }

    private static final float[] SHADE = {0.62f, 0.82f, 0.72f, 0.72f, 1f, 0.5f};
    public void box(double x0, double y0, double z0, double x1, double y1, double z1, int argb, boolean glow) {
        float a = (float) x0, b = (float) y0, c = (float) z0, d = (float) x1, e = (float) y1, f = (float) z1;
        float[][] s = {{d, b, c, a, b, c, a, e, c, d, e, c}, {a, b, f, d, b, f, d, e, f, a, e, f}, {a, b, c, a, b, f, a, e, f, a, e, c}, {d, b, f, d, b, c, d, e, c, d, e, f}, {a, e, f, d, e, f, d, e, c, a, e, c}, {a, b, c, d, b, c, d, b, f, a, b, f}};
        for (int i = 0; i < 6; i++) face(s[i], argb, glow ? 0.75f + SHADE[i] / 4 : SHADE[i], glow);
    }
    private void face(float[] c, int argb, float shade, boolean glow) {
        int k = argb & 0xFF000000 | (int) ((argb >> 16 & 255) * shade) << 16 | (int) ((argb >> 8 & 255) * shade) << 8 | (int) ((argb & 255) * shade);
        float[] q = new float[20];
        for (int i = 0; i < 4; i++) { q[i * 5] = c[i * 3]; q[i * 5 + 1] = c[i * 3 + 1]; q[i * 5 + 2] = c[i * 3 + 2]; q[i * 5 + 3] = W; q[i * 5 + 4] = W; }
        quad(q, k, glow);
    }
    /** Hanging cable between two points. */
    public void cable(Vector3f a, Vector3f b, float sag, float w, int argb) {
        Vector3f mid = new Vector3f(a).add(b).mul(0.5f).add(0, -sag, sag * 0.35f), last = a;
        int n = 10;
        for (int i = 1; i <= n; i++) {
            float t = i / (float) n, k = 1 - t;
            Vector3f at = new Vector3f(a).mul(k * k).add(new Vector3f(mid).mul(2 * k * t)).add(new Vector3f(b).mul(t * t));
            Vector3f dir = new Vector3f(at).sub(last);
            if (dir.lengthSquared() > 1e-6f) {
                dir.normalize();
                Vector3f s = Math.abs(dir.y) > 0.9f ? new Vector3f(1, 0, 0) : new Vector3f(dir).cross(0, 1, 0).normalize(), u = new Vector3f(s).cross(dir).normalize();
                s.mul(w / 2); u.mul(w / 2);
                Vector3f[] o = {new Vector3f(s).add(u), new Vector3f(u).sub(s), new Vector3f(s).add(u).negate(), new Vector3f(s).sub(u)};
                for (int f = 0; f < 4; f++) {
                    Vector3f p = o[f], q = o[(f + 1) % 4];
                    face(new float[]{last.x + p.x, last.y + p.y, last.z + p.z, last.x + q.x, last.y + q.y, last.z + q.z, at.x + q.x, at.y + q.y, at.z + q.z, at.x + p.x, at.y + p.y, at.z + p.z}, argb, SHADE[f == 0 ? 4 : f == 2 ? 5 : 2], false);
                }
            }
            last = at;
        }
    }
}

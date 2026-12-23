package com.dontmove.station.deck;

import com.dontmove.core.Plan;

import java.util.ArrayList;
import java.util.List;

/**
 * Pen for the outside of Asterion Prime. It clips to the allowed box and refuses every cell that belongs to the inside: under a
 * roof, in a wall or in the keel. So the exterior can only ever add to the hull and never open it.
 */
class PrimeHullPen {
    static final int F = Deck.F, NORTH = -96, FAR = 139, TOP = 110;
    interface Paint { String at(int x, int y, int z, double r); }
    /** Position on a surface: u and v in blocks, r the distance from its middle. */
    interface Skin { String at(double u, double v, int x, int y, int z); }
    final Deck d; final List<int[]> lamps;
    /** Highest and lowest block of the pressure hull per column. */
    private static int[] top, bottom;

    PrimeHullPen(Deck d, List<int[]> lamps) { this.d = d; this.lamps = lamps; }
    PrimeHullPen(PrimeHullPen o) { this(o.d, o.lamps); }

    /** Measures the finished hull once, before anything outside is drawn. */
    static void survey(Deck d) {
        int n = Deck.SIZE; top = new int[n * n]; bottom = new int[n * n];
        for (int x = Deck.MIN; x < Deck.MIN + n; x++) for (int z = Deck.MIN; z < Deck.MIN + n; z++) {
            int i = x - Deck.MIN + (z - Deck.MIN) * n; top[i] = -1; bottom[i] = 999; if (!Frame.hull(x, z)) continue;
            Plan.Zone q = Frame.zone(x, z); int t = 0; if (q != null) t = Frame.roof(q); else for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) { Plan.Zone o = Frame.zone(x + a, z + b); if (o != null) t = Math.max(t, Frame.roof(o)); }
            top[i] = t; int y = Deck.Y0; while (y < F - 1 && (d.get(x, y, z) == null || d.get(x, y, z).def == null)) y++; bottom[i] = y;
        }
    }
    static int top(int x, int z) { return Deck.inside(x, F, z) ? top[x - Deck.MIN + (z - Deck.MIN) * Deck.SIZE] : -1; }
    static int bottom(int x, int z) { return Deck.inside(x, F, z) ? bottom[x - Deck.MIN + (z - Deck.MIN) * Deck.SIZE] : 999; }

    boolean ok(int x, int y, int z) { return z >= NORTH && z <= FAR && x >= -FAR - 1 && x <= FAR && y >= Deck.Y0 && y <= TOP && (y > top(x, z) || y < bottom(x, z)) && !d.sealed(x, y, z); }
    Spec get(int x, int y, int z) { return d.get(x, y, z); }
    boolean empty(int x, int y, int z) { Spec s = get(x, y, z); return s == null || s.def == null; }
    void set(int x, int y, int z, String s) { if (ok(x, y, z)) d.set(x, y, z, s); }
    /** Only into free space, so parts can overlap without cutting each other. */
    void add(int x, int y, int z, String s) { if (s != null && ok(x, y, z) && empty(x, y, z)) d.set(x, y, z, s); }
    /** Repaints the roof course itself; full blocks only. */
    void roof(int x, int z, String s) { int y = top(x, z); if (y > 0 && s != null && d.spec(s).opaque() && !d.sealed(x, y, z)) d.set(x, y, z, s); }
    void box(int x0, int y0, int z0, int x1, int y1, int z1, String s) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) set(x, y, z, s);
    }
    /** The same cell on the left (-1) or right (+1) of the ship's axis, which runs between x -1 and 0. */
    static int mx(int s, int i) { return s > 0 ? i : -1 - i; }
    static int mod(int a, int b) { return Math.floorMod(a, b); }
    static double side(int x) { return Math.abs(x + .5); }
    static String pick(String... s) { return s[0]; }
    static int deg(double x, double z) { return (int) Math.floor(Math.toDegrees(Math.atan2(z, x)) + 720) % 360; }
    /** Blocks along the circle to the closest of n evenly spaced meridians. */
    static double rib(double x, double z, int n, double off) { double a = Math.atan2(z, x) - off, s = 2 * Math.PI / n; a -= Math.round(a / s) * s; return Math.abs(a) * Math.hypot(x, z); }

    /** Upright round body, middle in block edges. */
    void drum(double cx, double cz, double r, int y0, int y1, Paint p) {
        for (int x = (int) Math.floor(cx - r); x <= cx + r; x++) for (int z = (int) Math.floor(cz - r); z <= cz + r; z++) { double q = Math.hypot(x + .5 - cx, z + .5 - cz); if (q <= r) for (int y = y0; y <= y1; y++) { String s = p.at(x, y, z, q); if (s != null) set(x, y, z, s); } }
    }
    /** Round body lying along z, or along x when alongX. The painter always gets world cells. */
    void tube(boolean alongX, double c, double cy, double r, int a0, int a1, Paint p) {
        for (int i = (int) Math.floor(c - r); i <= c + r; i++) for (int y = (int) Math.floor(cy - r); y <= cy + r; y++) { double q = Math.hypot(i + .5 - c, y + .5 - cy); if (q <= r) for (int a = a0; a <= a1; a++) { int x = alongX ? a : i, z = alongX ? i : a; String s = p.at(x, y, z, q); if (s != null) set(x, y, z, s); } }
    }
    /** Shell of an ellipsoid; only cells from y0 up. */
    void shell(double cx, double cy, double cz, double rx, double ry, double rz, double thick, int y0, Paint p) {
        double m = Math.min(rx, Math.min(ry, rz));
        for (int x = (int) Math.floor(cx - rx); x <= cx + rx; x++) for (int z = (int) Math.floor(cz - rz); z <= cz + rz; z++) for (int y = Math.max(y0, (int) Math.floor(cy - ry)); y <= cy + ry; y++) {
            double a = (x + .5 - cx) / rx, b = (y + .5 - cy) / ry, c = (z + .5 - cz) / rz, q = Math.sqrt(a * a + b * b + c * c); if (q > 1 || q < 1 - thick / m) continue; String s = p.at(x, y, z, q); if (s != null) set(x, y, z, s);
        }
    }
    /** A bar of the given half width between two points. */
    void bar(double x0, double y0, double z0, double x1, double y1, double z1, double w, Paint p) {
        double l = Math.sqrt((x1 - x0) * (x1 - x0) + (y1 - y0) * (y1 - y0) + (z1 - z0) * (z1 - z0)); int n = (int) (l * 2) + 1;
        for (int i = 0; i <= n; i++) { double k = (double) i / n, a = x0 + (x1 - x0) * k, b = y0 + (y1 - y0) * k, c = z0 + (z1 - z0) * k;
            for (int x = (int) Math.floor(a - w + .01); x <= Math.floor(a + w - .01); x++) for (int y = (int) Math.floor(b - w + .01); y <= Math.floor(b + w - .01); y++) for (int z = (int) Math.floor(c - w + .01); z <= Math.floor(c + w - .01); z++) add(x, y, z, p.at(x, y, z, k * l)); }
    }
    /** A dish opening along (ax, ay, az) with its vertex at the given point. */
    void dish(double vx, double vy, double vz, double ax, double ay, double az, double r, String k) {
        double l = Math.sqrt(ax * ax + ay * ay + az * az); ax /= l; ay /= l; az /= l; light(vx + ax * r, vy + ay * r, vz + az * r); double foc = r * .62; if (r > 6) for (int i = 0; i < 6; i++) { double b = i * Math.PI / 3, e1 = az, e2 = -ax, m = Math.hypot(e1, e2), ux = e1 / m, uz = e2 / m, wx = ay * uz, wy = az * ux - ax * uz, wz = -ay * ux, c = Math.cos(b) * r * .55, s = Math.sin(b) * r * .55; light(vx + ax * r * .4 + ux * c + wx * s, vy + ay * r * .4 + wy * s, vz + az * r * .4 + uz * c + wz * s); } int n = (int) r + 3;
        for (int x = (int) vx - n; x <= vx + n; x++) for (int y = (int) vy - n; y <= vy + n; y++) for (int z = (int) vz - n; z <= vz + n; z++) {
            double px = x + .5 - vx, py = y + .5 - vy, pz = z + .5 - vz, u = px * ax + py * ay + pz * az, q = Math.sqrt(Math.max(0, px * px + py * py + pz * pz - u * u)); if (q > r) continue; double e = u - q * q / (r * 2.1);
            if (e > -.62 && e <= .5) set(x, y, z, q > r - 1 ? "hull_dark" : Math.abs(q - r * .62) < .55 ? "wall_" + k : "ivory");
            else if (q < 1.8 && e < 0 && u > -2.6) add(x, y, z, "titanium");
            else if (q < .75 && u > 0 && u < foc) add(x, y, z, "alu");
            else if (q < 1.4 && u >= foc && u < foc + 1.5) set(x, y, z, "strip_" + k);
        }
    }
    void mast(int x, int y0, int y1, int z, String tip) { add(x, y0, z, "greeble"); for (int y = y0 + 1; y < y1; y++) add(x, y, z, "rod"); add(x, y1, z, tip); }
    void light(double x, double y, double z) { lamps.add(new int[]{(int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z)}); }
    void glow(int x, int y, int z) { if (ok(x, y, z) && get(x, y, z) == null) d.set(x, y, z, "light[level=15]"); }
    /** Turret with a lit collar and a needle; stands on whatever is below it and hangs down to y0 where there is only space. */
    void spire(double cx, double cz, double r, int y0, int shoulder, int tip, String k) {
        for (int y = y0; y <= tip; y++) {
            double w = y < y0 + 5 ? r * (y - y0 + 1) / 6 : y <= shoulder ? r : r * (1 - (double) (y - shoulder) / (tip - shoulder + 1)); int Y = y;
            drum(cx, cz, Math.max(.75, w), y, y, (x, yy, z, q) -> { if (!empty(x, Y, z)) return null; if (Y == tip) return "lamp_warm"; int h = shoulder - Y;
                if (Y > shoulder) return Y == shoulder + 1 ? "hull_dark" : mod(Y - shoulder, 4) == 3 ? "strip_" + k : "hull"; if (h == 0) return "hull_dark"; if (h > 0 && h < 4) return q > w - 1.2 && mod(x + z, 2) == 0 ? "strip_" + k : "titanium";
                if (h == 4) return "hull_dark"; return h == 5 || h == 6 ? "panel_" + k : Y < y0 + 5 ? "titanium" : Y == y0 + 5 ? "strip_" + k : Y == F - 1 || Y == F - 2 ? "hull_dark" : "hull"; });
        }
        light(cx + r + 2, shoulder - 6, cz); light(cx - r - 2, shoulder - 6, cz); light(cx, shoulder - 2, cz - r - 2); light(cx, shoulder - 2, cz + r + 2);
    }
}

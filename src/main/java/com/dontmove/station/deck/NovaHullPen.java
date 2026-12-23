package com.dontmove.station.deck;

import com.dontmove.core.Plan;
import com.dontmove.core.Room;

import java.util.List;

/**
 * Pen for the outside of Asterion Nova: the one of the third map with tighter borders. It also stays off everything glazed, so a
 * skylight cut by a room keeps its sky, and off the whole roof of Hydroponics.
 */
class NovaHullPen extends PrimeHullPen {
    static final int WALL = -72, EDGE = 109;
    interface Radius { double at(double s); }
    /** s runs 0..1 along a swept body, q is the distance from its middle, e the distance below its skin. */
    interface Sweep { String at(int x, int y, int z, double s, double q, double e); }

    NovaHullPen(Deck d, List<int[]> lamps) { super(d, lamps); }
    NovaHullPen(NovaHullPen o) { this(o.d, o.lamps); }

    @Override boolean ok(int x, int y, int z) {
        if (z < WALL || z > EDGE || x < -EDGE - 1 || x > EDGE || !super.ok(x, y, z)) return false; int t = top(x, z); if (t < 0 || y < t) return true;
        Plan.Zone q = Frame.zone(x, z); if (q != null && q.room == Room.HYDROPONICS) return false; Spec s = get(x, t, z); return s != null && s.opaque();
    }
    /** True over glass that a room has cut into its own roof. */
    boolean sky(int x, int z) { if (Frame.zone(x, z) == null) return false; Spec s = get(x, top(x, z), z); return s == null || !s.opaque(); }
    boolean sky(int x0, int z0, int x1, int z1) { for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) if (sky(x, z)) return true; return false; }
    static double ease(double k) { k = Math.max(0, Math.min(1, k)); return k * k * (3 - 2 * k); }
    static double lerp(double a, double b, double k) { return a + (b - a) * k; }
    static boolean zone(Plan.Zone q, String name) { return q != null && q.name.equals(name); }

    /** Smooth curve through the given points, sampled every third of a block. */
    static double[][] curve(double[]... p) {
        java.util.ArrayList<double[]> out = new java.util.ArrayList<>(); int n = p.length;
        for (int i = 0; i + 1 < n; i++) {
            double[] a = p[Math.max(0, i - 1)], b = p[i], c = p[i + 1], e = p[Math.min(n - 1, i + 2)]; int m = (int) Math.ceil(3 * Math.sqrt(sq(c[0] - b[0]) + sq(c[1] - b[1]) + sq(c[2] - b[2])));
            for (int j = i == 0 ? 0 : 1; j <= m; j++) { double t = (double) j / m; double[] v = new double[3]; for (int k = 0; k < 3; k++) v[k] = .5 * (2 * b[k] + (c[k] - a[k]) * t + (2 * a[k] - 5 * b[k] + 4 * c[k] - e[k]) * t * t + (3 * b[k] - a[k] - 3 * c[k] + e[k]) * t * t * t); out.add(v); }
        }
        return out.toArray(new double[0][]);
    }
    static double sq(double v) { return v * v; }
    /** Round body of changing width along a curve. The painter sees every cell inside, open at both ends. */
    void sweep(double[][] c, Radius r, Sweep p) {
        double big = 0; for (int i = 0; i < c.length; i++) big = Math.max(big, r.at((double) i / (c.length - 1)));
        java.util.HashMap<Long, double[]> best = new java.util.HashMap<>();
        for (int i = 0; i < c.length; i++) {
            double s = (double) i / (c.length - 1), R = r.at(s); int n = (int) Math.ceil(R) + 1, X = (int) Math.floor(c[i][0]), Y = (int) Math.floor(c[i][1]), Z = (int) Math.floor(c[i][2]);
            for (int x = X - n; x <= X + n; x++) for (int y = Y - n; y <= Y + n; y++) for (int z = Z - n; z <= Z + n; z++) {
                double q = Math.sqrt(sq(x + .5 - c[i][0]) + sq(y + .5 - c[i][1]) + sq(z + .5 - c[i][2])); if (q > R + 1.8) continue; long k = Deck.key(x, y, z); double[] o = best.get(k); if (o == null || q < o[0]) best.put(k, new double[]{q, i, x, y, z});
            }
        }
        double[][] cells = best.values().toArray(new double[0][]); java.util.Arrays.sort(cells, (a, b) -> a[3] != b[3] ? Double.compare(a[3], b[3]) : a[2] != b[2] ? Double.compare(a[2], b[2]) : Double.compare(a[4], b[4]));
        int last = c.length - 1;
        for (double[] o : cells) {
            int i = (int) o[1], x = (int) o[2], y = (int) o[3], z = (int) o[4]; double s = (double) i / last, R = r.at(s); if (o[0] > R) continue;
            if (i == 0 || i == last) { int j = i == 0 ? 1 : last - 1; double a = c[i][0] - c[j][0], b = c[i][1] - c[j][1], e = c[i][2] - c[j][2], l = Math.sqrt(a * a + b * b + e * e); if (((x + .5 - c[i][0]) * a + (y + .5 - c[i][1]) * b + (z + .5 - c[i][2]) * e) / l > .6) continue; }
            String t = p.at(x, y, z, s, o[0], R - o[0]); if (t != null) set(x, y, z, t);
        }
    }
    /** Open lattice beam between two points. */
    void truss(double x0, double y0, double z0, double x1, double y1, double z1, String k) {
        bar(x0, y0, z0, x1, y1, z1, 1, (x, y, z, l) -> mod((int) l, 5) == 0 ? "strip_" + k : mod((int) l, 5) == 1 ? "titanium" : mod(x + y + z, 2) == 0 ? "titanium_rib" : "hull_dark");
    }
    void ringLights(double cx, double y, double cz, double r, int n) { for (int i = 0; i < n; i++) { double a = (i + .5) * 2 * Math.PI / n; light(cx + Math.cos(a) * r, y, cz + Math.sin(a) * r); } }
    /** Upright polygon prism test: distance from the middle measured to the closest of n faces. */
    static double facet(double a, double b, int n, double turn) { double w = Math.PI / n, t = Math.atan2(b, a) - turn, k = t - Math.floor(t / (2 * w)) * 2 * w - w; return Math.hypot(a, b) * Math.cos(k); }
    void container(int x0, int y, int z0, boolean alongX, String c) {
        for (int i = 0; i < 6; i++) for (int j = 0; j < 3; j++) for (int h = 0; h < 2; h++) set(x0 + (alongX ? i : j), y + h, z0 + (alongX ? j : i), "container_" + c + (i == 0 ? "_door" : "") + (h == 0 ? "_b" : "_t") + (i == 0 ? alongX ? "[facing=west]" : "[facing=north]" : ""));
    }
}

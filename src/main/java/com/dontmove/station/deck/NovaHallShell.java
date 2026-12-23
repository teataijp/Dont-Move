package com.dontmove.station.deck;

/**
 * The shell: one wall that curls inwards for a turn and a third while it climbs from four blocks to fifteen. Ribbed ivory outside,
 * a night sky of blue tiles inside. Three ways lead in: along the curl, and through two arches. Nothing beside it is high enough
 * to reach its edge, and the edge is two blocks wide.
 */
final class NovaHallShell {
    private static final int F = Deck.F;
    /** Middle cell of the pool, radius of the inner end and growth per turn. */
    static final int X = -18, Z = -11;
    static final double R0 = 4.2, GROW = 2.15, END = 486;
    /** Arches: bearing along the curl, half width in blocks, height. */
    private static final double[][] ARCH = {{337, 2.3, 3.6}, {196, 2.3, 4.6}, {428, 1.9, 3}};
    private NovaHallShell() {}

    static double rad(int x, int z) { return Math.hypot(x - X, z - Z); }
    static double angle(int x, int z) { return (Math.toDegrees(Math.atan2(z - Z, x - X)) + 360) % 360; }
    static double radius(double p) { return R0 * Math.pow(GROW, p / 360); }
    static int height(double p) { return (int) Math.round(4 + 11 * Math.pow(Math.max(0, 1 - p / END), 1.5)); }
    /** Offset from the wall's middle line and the way along it, or null away from the wall. */
    static double[] wall(int x, int z, double in, double out) {
        double r = rad(x, z), a = angle(x, z); for (int k = 0; k < 2; k++) { double p = a + 360 * k; if (p > END) continue; double d = r - radius(p); if (d >= in && d <= out) return new double[]{d, p}; } return null;
    }
    static boolean solid(int x, int z) { return wall(x, z, -.65, .95) != null; }
    static boolean pool(int x, int z) { return rad(x, z) < 3.2; }
    /** Inside the curl. */
    static boolean inside(int x, int z) { return rad(x, z) < radius(angle(x, z)) + .95; }

    static void build(View v) {
        for (int x = X - 14; x <= X + 14; x++) for (int z = Z - 14; z <= Z + 14; z++) {
            if (!NovaHall.hall(x, z)) continue; double[] w = wall(x, z, -.65, .95);
            if (w != null) { column(v, x, z, w[0], w[1]); continue; }
            // buttresses between the chambers, on the open side only
            double[] b = wall(x, z, .95, 1.8); if (b != null && b[1] > 128 && b[1] < 440) { double q = Math.abs((b[1] % 23) - 11.5) * Math.PI / 180 * radius(b[1]); if (q < .5 && !arch(b[1], 0, 1.2)) { int h = height(b[1]) - 1; for (int y = 0; y < h; y++) NovaHall.fit(v, x, F + y, z, y == h - 1 ? "ivory_panel" : "ivory_rib"); } }
        }
        pool(v); ring(v);
        v.machine(X, F + 5, Z, "tides"); v.machine(X, F + 17, Z, "heliostat");
    }
    private static boolean arch(double p, double y, double more) { for (double[] a : ARCH) { double u = Math.abs(p - a[0]) * Math.PI / 180 * radius(p); if (u < a[1] + more && y < a[2] + more && (y < a[2] - 1 + more || u < a[1] - 1 + more)) return true; } return false; }
    private static void column(View v, int x, int z, double d, double p) {
        int h = height(p); boolean out = d > .15; double m = p % 23, q = Math.abs(m - 11.5) * Math.PI / 180 * radius(p); String along = Math.abs(x - X) > Math.abs(z - Z) ? "[axis=z]" : "[axis=x]";
        for (int y = 0; y < h; y++) {
            if (arch(p, y, 0)) continue; boolean trim = arch(p, y, 1); String s; int k = Math.floorMod(x * 13 + z * 29 + y * 17 + x * y, 23);
            if (y == 0) s = out ? "ivory_panel" : "titanium"; else if (y == h - 1) s = "ivory"; else if (y == h - 2) s = out || p < 360 ? "strip_command" + along : "ivory"; else if (trim) s = "ivory_rib";
            else if (out && p > 354 && p < 376 && y > 0 && y < 3) s = "screen_atrium"; else if (out) s = p < 130 && p > 8 ? p < 40 && Math.abs(z - Z) < 1 && y % 3 == 1 ? "screen_command" : "ivory_tile" : q < .6 ? "ivory_rib" : (m > 21 || m < 2) && y > 1 && y < h - 3 && p > 128 ? "screen_atrium" : "ivory";
            else s = y < 2 ? "panel_comms" : k == 0 ? "lamp_cool" : k == 7 ? "strip_comms" : y < h / 2 ? "floor2_comms" : "wall_comms";
            v.set(x, F + y, z, s);
        }
        // creepers let down from the edge
        if (out && p > 128) for (String f : Defs.DIRS) { int a = x + View.dx(f), b = z + View.dz(f), k = Math.floorMod(a * 7 + b * 11, 13); if (k > 4 || wall(a, b, -.65, .95) != null || rad(a, b) < rad(x, z)) continue; int n = 2 + Math.min(h / 2, k + 1); for (int i = 0; i < n; i++) if (!arch(p, h - 3 - i, 1)) NovaHall.fit(v, a, F + h - 3 - i, b, i == n - 1 ? "vine_low" : "vine"); }
    }
    private static void pool(View v) {
        for (int x = X - 3; x <= X + 3; x++) for (int z = Z - 3; z <= Z + 3; z++) if (pool(x, z)) { v.set(x, F - 1, z, null); v.set(x, F - 2, z, "floor2_life"); }
        for (int y = -1; y < 4; y++) v.set(X, F + y, Z, y == 3 ? "ivory_panel" : y < 1 ? "titanium" : "strip_command");
        v.set(X, F + 4, Z, "ivory");
    }
    /** Seat of the mirror on top of the tower: a ring one block wide. */
    private static void ring(View v) {
        for (int x = X - 5; x <= X + 5; x++) for (int z = Z - 5; z <= Z + 5; z++) { double r = rad(x, z); if (r >= 3.3 && r < 4.4 && v.free(x, F + 15, z)) v.set(x, F + 15, z, (x + z & 3) == 0 ? "ivory_panel" : "ivory"); }
    }
}

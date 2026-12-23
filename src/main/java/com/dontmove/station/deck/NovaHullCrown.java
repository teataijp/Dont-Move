package com.dontmove.station.deck;

/** The heart of the silhouette: a snail shell of light over the round hall, the beacon tower in the gap beside it and the harp between tower and Command. */
final class NovaHullCrown extends NovaHullPen {
    /** Middle of the tower. */
    static final double TX = 3.5, TZ = -31.5;
    NovaHullCrown(NovaHullPen o) { super(o); }
    void draw() { shell(); tower(); harp(); name(); }

    /** The shell winds in towards the oculus of the hall and leaves a shaft of light open above it. */
    private static final double AX = -17.5, AZ = -10.5, R = 21, SHRINK = .6, TURN = -1.75;
    /** Winding number and position between two seams of a point on the roof: {winding, 0 at the outer seam .. 1 at the inner one, size}. */
    private static double[] wind(double x, double z) {
        double vx = x - AX, vz = z - AZ, wx = NovaHull.HX - AX, wz = NovaHull.HZ - AZ, w = wx * wx + wz * wz, dot = vx * wx + vz * wz, a = R * R - w, rho = (-dot + Math.sqrt(dot * dot + a * (vx * vx + vz * vz))) / a; if (rho > 1) return null;
        double cx = AX + wx * rho, cz = AZ + wz * rho, th = (Math.atan2(z - cz, x - cx) - TURN) / (2 * Math.PI); th -= Math.floor(th); double s = Math.log(Math.max(rho, .02)) / Math.log(SHRINK) - th; int n = (int) Math.floor(s); return new double[]{n + th + 1, s - n, rho, th};
    }
    private static int height(double x, double z) { double[] w = wind(x, z); return w == null ? 0 : (int) Math.round(17 * (1 - Math.pow(.6, Math.min(5, w[0]))) + 1.2 * Math.sin(Math.PI * w[1])); }
    private void shell() {
        for (int x = -38; x < 9; x++) for (int z = -33; z < 15; z++) {
            double X = x + .5, Z = z + .5; double[] w = wind(X, Z); if (w == null || !zone(Frame.zone(x, z), "Round Hall") && !zone(Frame.map.nearest(X, Z), "Round Hall")) continue; int y0 = 92; if (top(x, z) != y0) continue;
            int h = height(X, Z), low = h; for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) if (i == 0 || j == 0) low = Math.min(low, sky(x + i, z + j) ? 0 : height(X + i, Z + j)); boolean lip = low < h - 1, arc = mod((int) Math.floor(w[3] * 24 * (1 + Math.floor(w[2] * 2.2))), 2) == 0; double flute = w[3] * 24 % 1;
            for (int k = Math.max(1, Math.min(h, low + 1)); k <= h; k++) {
                String s; if (!lip) s = flute < .16 && w[2] > .3 ? "titanium" : w[1] > .8 ? "titanium_tile" : w[1] < .22 ? "ivory" : "ivory_panel";
                else if (k == h) s = "wall_command"; else if (k == h - 1) s = "titanium"; else if (k == low + 1) s = "hull_dark"; else s = arc ? "lamp_warm" : "ivory";
                add(x, y0 + k, z, s);
            }
            if (h == 0) roof(x, z, "inlay_command");
        }
        // the eye of the shell
        double ex = AX + .5, ez = AZ + .5; if (!sky((int) Math.floor(AX), (int) Math.floor(AZ))) drum(ex, ez, 1.6, 109, 109, (x, y, z, r) -> "titanium"); for (int y = 95; y < 110; y += 5) light(AX, y, AZ);
        for (int i = 0; i < 40; i++) { double u = i / 40.0 * 3, a = TURN + u * 2 * Math.PI, rho = Math.pow(SHRINK, u); double x = AX + (NovaHull.HX - AX) * rho + Math.cos(a) * (R * rho + 1.5), z = AZ + (NovaHull.HZ - AZ) * rho + Math.sin(a) * (R * rho + 1.5); light(x, 92 + 17 * (1 - Math.pow(.6, u)) + 3, z); }
    }

    private static final String[] NOVA = {"10011101101110011001", "111101101101111", "101101101101010", "010101111101101"}, NAME = {"010101111101101", "111100111001111", "111010010010010", "111100110100111", "110101110101101", "111010010010111", "111101101101111", "10011101101110011001"};
    /** A blade between Command and Medical, rooted far below the floor, with the name of the station down its front. */
    private void tower() {
        for (int y = 48; y <= 109; y++) {
            double w = y < 60 ? .9 + (y - 48) * .14 : y < 80 ? 2.5 : 3.5, dep = y < 60 ? .6 + (y - 48) * .08 : y < 80 ? 1.5 : 2.5 - Math.max(0, y - 104) * .1;
            for (int x = -2; x < 9; x++) for (int z = -36; z < -27; z++) {
                double a = Math.abs(x + .5 - TX), b = Math.abs(z + .5 - TZ); if (a > w || b > dep) continue; boolean side = a > w - 1, front = b > dep - 1, core = !side && !front; if (core && y > 50 && y < 108 && y != 80) continue; String s;
                if (y == 109 || y == 80 || y == 60 || y == 62) s = "hull_dark"; else if (y < 60) s = mod(y, 4) == 0 ? "strip_atrium" : "hull"; else if (y < 80) s = side && front ? "titanium" : front ? mod(y, 5) == 2 ? "lamp_warm" : "hull" : mod(y, 5) == 2 ? "lamp_warm" : "hull";
                else s = side && front ? mod(y, 6) == 0 ? "titanium" : "ivory" : side ? "strip_atrium" : "hull_dark"; set(x, y, z, s);
            }
        }
        for (int i = 0; i < 4; i++) { String g = NOVA[i]; int w = g.length() / 5, left = w == 4 ? 5 : 4; for (int r = 0; r < 5; r++) for (int c = 0; c < w; c++) if (g.charAt(r * w + c) == '1') set(left - c, 108 - i * 6 - r, -34, "lamp_cool"); }
        set(3, 110, -32, "machine[facing=south,kind=" + Meshes.index("halo") + "]"); for (int x = 2; x < 5; x++) for (int z = -33; z < -30; z++) add(x, 110, z, "titanium_slab");
        for (int y = 52; y < 110; y += 8) { light(TX, y, TZ - 5); light(TX, y, TZ + 5); light(TX + 5.5, y, TZ); light(TX - 5.5, y, TZ); }
    }

    /** One long rising sweep from the far corner of Command up to the tower, strung with lit cables. */
    private void harp() {
        double[][] c = curve(new double[]{-25, 84, -54}, new double[]{-20, 92, -52}, new double[]{-11, 97, -47}, new double[]{-3, 101, -40}, new double[]{1, 105, -34.5});
        sweep(c, s -> 1.75 - .5 * s, (x, y, z, s, q, e) -> q < .8 ? "hull_dark" : mod((int) (s * 50), 9) == 0 ? "strip_command" : "ivory");
        for (int i = 14; i < c.length - 22; i += 9) { int x = (int) Math.floor(c[i][0]), z = (int) Math.floor(c[i][2]), y = (int) c[i][1] - 1; int t = top(x, z); if (t < 0) continue; while (y > t && !empty(x, y, z)) y--; add(x, t + 1, z, "greeble"); for (int k = t + 2; k <= y; k++) add(x, k, z, mod(k, 4) == 0 ? "lantern" : "rod"); }
        for (int i = 6; i < c.length; i += 14) { light(c[i][0] - 2, c[i][1] + 3, c[i][2] - 3); light(c[i][0], c[i][1] - 4, c[i][2] - 3); }
        // cradle at the foot
        drum(-25, -54, 3.2, 85, 86, (x, y, z, r) -> y == 85 ? "hull_dark" : r > 2.2 ? null : "strip_command");
    }

    /** The old name along the brow of Command, off to one side. */
    private void name() {
        int left = 3, c0 = 0; int[] face = new int[40];
        for (int i = 0; i < 40; i++) { int x = 6 - i, z = -50; while (Frame.hull(x, z - 1)) z--; face[i] = z - 1; }
        for (int i = 1; i < 37; i++) { int lo = Math.min(face[i], Math.min(face[i - 1], face[i + 1])); for (int y = 81; y <= 87; y++) for (int z = face[i]; z >= lo; z--) if (z == face[i] || z > lo) set(6 - i, y, z, y == 81 || y == 87 ? "titanium" : "hull_dark"); if (mod(i, 6) == 2) { light(6 - i, 85, face[i] - 4); } }
        for (String g : NAME) { int w = g.length() / 5; for (int r = 0; r < 5; r++) for (int c = 0; c < w; c++) if (g.charAt(r * w + c) == '1') { int x = left - c0 - c; set(x, 86 - r, face[6 - x], "lamp_cool"); } c0 += w + 1; }
    }
}

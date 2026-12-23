package com.dontmove.station.deck;

/** Command: an open bridge before the great curved window. The sextant hangs over the captain's dais, the helm lies in its well, the orrery turns in the east. */
final class NovaBowCommand {
    private static final int F = View.F, C = F + 18;
    /** Centre of the sextant and the dais. */
    private static final double SX = -19.5, SZ = -49.5;
    private static View v;
    private NovaBowCommand() {}

    static void build(View view) {
        v = view; PrimeBow.noBeams(v);
        helm(); dais(); colonnade(); orrery(); v.task("10/rings", -6, -37, "south");
        v.area(14, 0, -47);
        window(); port();
        NovaOpen.group(v, -19, -32, "kDCk"); NovaOpen.group(v, 2, -46, "rSr"); NovaOpen.group(v, -25, -53, "yDC"); NovaOpen.group(v, 2, -57, "bgb"); NovaOpen.group(v, -4, -31, "CS");
        ceiling(); floor();
    }
    private static void soft(int x, int y, int z, String s) { if (Frame.zone(x, z) != null && v.free(x, y, z)) v.set(x, y, z, s); }

    // ---- helm: a well one block deep under the window, steps on its south and west side
    private static void helm() {
        PrimeBow.sink(v, -11, -58, -4, -53, 1, "floor2_command", "panel_command");
        for (int x = -11; x <= -4; x++) v.put(x, F - 1, -53, "titanium_stairs[facing=south]");
        for (int z = -56; z <= -54; z++) v.put(-11, F - 1, z, "titanium_stairs[facing=west]");
        for (int x = -11; x <= -4; x++) v.put(x, F - 1, -58, x == -11 || x == -4 ? "greeble" : "console_command[facing=south]");
        v.fill(-8, F - 1, -56, -7, F - 1, -55, "titanium_panel"); v.machine(-8, F + 1, -56, "helm");
        v.put(-10, F - 1, -57, "chair[facing=north]"); v.put(-5, F - 1, -57, "chair[facing=north]"); v.put(-4, F - 1, -57, "locker_low[facing=west]");
        v.prop(-9, F - .3, -58); v.prop(-6, F - .3, -58); v.weapon(-4, F, -57); v.put(-4, F - 1, -55, "rack_command[facing=west]"); v.prop(-4, F, -55);
        for (int x = -8; x <= -7; x++) v.set(x, F - 2, -54, "inlay_command");
    }

    // ---- captain's dais: one low round step, twin thrones looking out, their backs to the room
    private static void dais() {
        for (int x = -25; x <= -15; x++) for (int z = -54; z <= -45; z++) {
            double r = Math.hypot(x + .5 - SX, z + .5 - SZ); if (r >= 4.3 || Frame.zone(x, z) == null) continue;
            v.put(x, z, r >= 3.3 ? "wall_command_slab" : r < 1.2 ? "inlay_command" : r < 2.4 ? "titanium_tile" : "wall_command");
        }
        for (int x = -21; x <= -20; x++) { v.put(x, F + 1, -49, "throne[facing=north]"); v.put(x, F + 2, -49, "throne_top[facing=north]"); v.put(x, F + 3, -49, "titanium_slab"); }
        v.put(-22, F + 1, -50, "console_command[facing=east]"); v.put(-18, F + 1, -50, "console_command[facing=west]"); v.prop(-22, F + 1.72, -50); v.prop(-18, F + 1.72, -50);
        // the instrument hangs from a crown in the vault
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) { soft(-20 + i, C - 1, -50 + j, "titanium_panel"); if (i == 0 || j == 0) soft(-20 + i, C - 2, -50 + j, i == 0 && j == 0 ? "titanium_panel" : "strip_command[axis=" + (i == 0 ? "z" : "x") + "]"); }
        v.put(-20, C - 3, -50, "titanium_panel"); v.machine(-20, F + 12, -50, "sextant");
    }

    // ---- the duct as a beam on piers; bays of different width
    private static void colonnade() {
        PrimeBow.casing(v, -15, -54, -15, -37, "panel_command", 5); PrimeBow.casing(v, -9, -48, -9, -37, "panel_command", 5);
        PrimeBow.casing(v, -14, -54, 3, -54, "panel_command", 5); PrimeBow.casing(v, -8, -48, 2, -48, "panel_command", 5); PrimeBow.casing(v, -21, -37, -16, -37, "panel_command", 5);
        for (int[] p : new int[][]{{-9, -39}}) PrimeBow.pier(v, p[0], p[1], 18, "wall_command");
        // the west side hangs from the vault instead, so that the instrument is seen from the south door
        for (int z : new int[]{-51, -45, -40}) for (int x = -15; x <= -14; x++) for (int y = F + 13 - (x + 15); y < C; y++) soft(x, y, z, y == F + 13 ? "titanium_panel" : "titanium_rib");
        // ribs under the soffit
        for (int z : new int[]{-49, -41, -37}) for (int x = -14; x <= -10; x++) soft(x, Deck.GRATE - 1, z, x == -12 ? "lamp_warm" : "titanium_rib[axis=x]");
        for (int x : new int[]{-7, -2}) for (int z = -53; z <= -49; z++) soft(x, Deck.GRATE - 1, z, z == -51 ? "lamp_warm" : "titanium_rib[axis=z]");
    }

    // ---- orrery on a round plinth in the east bay
    private static void orrery() {
        for (int x = -8; x <= -1; x++) for (int z = -48; z <= -41; z++) { double r = Math.hypot(x + 5, z + 45); if (r < 1.5) v.put(x, z, r < .5 ? "titanium_panel" : r < 1.1 ? "inlay_command" : "wall_command"); else if (r < 2.4) v.put(x, z, "wall_command_slab"); }
        v.put(-5, F + 1, -45, "lantern"); v.machine(-5, F + 4, -45, "orrery");
        v.prop(-6, F + 1, -46); v.prop(-4, F + 1, -44);
    }




    // ---- watch stations along the glass
    private static void window() {
        for (int x = -20; x <= -16; x++) { v.put(x, -59, x == -18 ? "titanium_panel" : "console_command[facing=south]"); } v.put(-18, F + 1, -59, "lantern"); v.prop(-20, F + .72, -59); v.prop(-16, F + .72, -59); v.put(-19, -58, "chair[facing=north]"); v.put(-16, -58, "chair[facing=north]");
    }

    // ---- port side between the dais and the west door: chart counter behind a hedge, instrument lockers on the slanted wall
    private static void port() {
        for (int z = -48; z <= -42; z++) for (int y = F + 6; y < F + 14; y++) { // star atlas on the slanted wall: every cell that has the wall behind it
            int x = -27; while (Frame.zone(x, z) == null || Frame.zone(x, z).room != v.room) x++; boolean rim = y == F + 6 || y == F + 13 || z == -48 || z == -42; soft(x, y, z, rim ? "wood_dark" : (y - z) % 4 == 0 && z % 2 == 0 ? "lamp_warm" : "screen_command");
        }
    }

    // ---- vault: ribs of the fan run together towards the hall, a ring of lamps round the instrument
    private static void ceiling() {
        v.ceiling(C, (x, z) -> { int h = PrimeBow.hash(x, z) % 100; return h < 4 ? "lamp_warm" : h < 10 ? "inlay_command" : "hull_dark"; });
        v.cells((x, z) -> {
            double s = Math.hypot(x + .5 - SX, z + .5 - SZ), r = Math.hypot(x + 14.5, z + 9.5), a = Math.atan2(x + 14.5, -(z + 9.5));
            if (z > -37) return null;
            if (s < 6.4) { if (s >= 5.3) { soft(x, C - 1, z, "titanium_panel"); soft(x, C - 2, z, PrimeBow.hash(x, z) % 3 == 0 ? "strip_command" : "titanium_rib"); } return null; }
            double k = (a + .5) / .17, off = Math.abs(k - Math.round(k)) * .17 * r;
            if (Math.abs(r - 34.5) < .5 || Math.abs(r - 41.5) < .5) soft(x, C - 1, z, "strip_command[axis=x]"); else if (off < .5) { soft(x, C - 1, z, "titanium_rib[axis=z]"); if (r > 47) soft(x, C - 2, z, "titanium_rib[axis=z]"); }
            return null;
        });
        PrimeBow.crown(v, -5, F + 14, -44, C); PrimeBow.crown(v, -19, F + 13, -41, C);
    }
    /** Distance from a point to a segment. */
    private static double line(double x, double z, double ax, double az, double bx, double bz) { double dx = bx - ax, dz = bz - az, t = Math.max(0, Math.min(1, ((x - ax) * dx + (z - az) * dz) / (dx * dx + dz * dz))); return Math.hypot(x - ax - dx * t, z - az - dz * t); }
    private static void floor() {
        v.floors((x, z) -> {
            double X = x + .5, Z = z + .5, s = Math.hypot(X - SX, Z - SZ), o = Math.hypot(X + 4.5, Z + 44.5);
            if (s < 6.6 && s >= 5.5) return "wall_command"; if (s < 5.5) return "floor2_command";
            if (o < 4.4) return o >= 3.5 ? "wall_command" : "titanium_tile";
            double m = line(X, Z, -11.5, -31, -9.5, -52.5), w = line(X, Z, -20, -39, 4, -51);
            if (m < 2.1) return m < .5 && Math.floorMod(z, 3) == 0 ? "inlay_command" : m >= 1.3 ? "wall_command" : "titanium_tile";
            if (w < 1.7) return w < .5 && Math.floorMod(x, 4) == 0 ? "inlay_command" : "titanium_tile";
            if (s >= 8.6 && s < 9.6) return PrimeBow.hash(x, z) % 4 == 0 ? "inlay_command" : "floor2_command";
            return null;
        });
    }
}

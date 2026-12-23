package com.dontmove.station.deck;

/**
 * Command: the navigator's bridge. A sextant as tall as a house hangs over the captain's round dais on the port side, the helm
 * lies in a well to starboard under the great curved window, the orrery turns in the narrow east bay. Looking back from the
 * glass, the aft wall is the stern gallery of an old sailing ship: lit rooms behind panes, a picture nobody can enter. Below it
 * the captain's cabin and the ring bench. The sealed duct is the entablature of a colonnade with uneven bays.
 */
final class NovaBowCommand {
    private static final int F = View.F, C = F + 18;
    /** Centre of the sextant and the dais. */
    private static final double SX = -19.5, SZ = -49.5;
    private static View v;
    private NovaBowCommand() {}

    static void build(View view) {
        v = view; PrimeBow.noBeams(v);
        helm(); dais(); colonnade(); orrery(); cabin(); nook(); stern();
        v.area(14, 0, -47);
        window(); port(); starboard();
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
        for (int x = -22; x <= -19; x++) for (int y = 1; y < 4; y++) v.put(x, F + y, -48, x == -22 || x == -19 ? "strip_command" : y == 2 ? "greeble" : "titanium_panel");
        for (int x = -22; x <= -19; x++) v.put(x, F + 4, -48, x == -22 || x == -19 ? "titanium_slab" : "panel_command");
        v.put(-22, F + 1, -50, "console_command[facing=east]"); v.put(-18, F + 1, -50, "console_command[facing=west]"); v.prop(-22, F + 1.72, -50); v.prop(-18, F + 1.72, -50);
        PrimeBow.top(v, -18, F + 1, -48, "drawers[facing=north]", 1, true);
        // the instrument hangs from a crown in the vault
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) { soft(-20 + i, C - 1, -50 + j, "titanium_panel"); if (i == 0 || j == 0) soft(-20 + i, C - 2, -50 + j, i == 0 && j == 0 ? "titanium_panel" : "strip_command[axis=" + (i == 0 ? "z" : "x") + "]"); }
        v.put(-20, C - 3, -50, "titanium_panel"); v.machine(-20, F + 12, -50, "sextant");
    }

    // ---- the duct as a beam on piers; bays of different width
    private static void colonnade() {
        PrimeBow.casing(v, -15, -54, -15, -37, "panel_command", 5); PrimeBow.casing(v, -9, -48, -9, -37, "panel_command", 5);
        PrimeBow.casing(v, -14, -54, 3, -54, "panel_command", 5); PrimeBow.casing(v, -8, -48, 2, -48, "panel_command", 5); PrimeBow.casing(v, -21, -37, -16, -37, "panel_command", 5);
        for (int[] p : new int[][]{{-9, -48}, {-9, -39}, {-14, -56}, {-2, -56}}) PrimeBow.pier(v, p[0], p[1], 18, "wall_command");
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

    // ---- captain's cabin under the west arm of the duct; a door to the west and one to the south entrance
    private static void cabin() {
        for (int x = -21; x <= -15; x++) for (int y = 0; y < 8; y++) if (x != -19 && x != -18 || y > 3) soft(x, F + y, -35, wood(y, x == -15 || x == -17 ? 2 : x < -19 ? 1 : 0));
        for (int z = -34; z <= -31; z++) for (int y = 0; y < 8; y++) if (z != -34 && z != -33 || y > 3) soft(-15, F + y, z, wood(y, 1));
        for (int x = -20; x <= -16; x++) soft(x, F + 8, -31, "wood_dark"); for (int y = 0; y < 8; y++) soft(-20, F + y, -31, y == 1 ? "lamp_warm" : "wood_dark");
        v.put(-20, -32, "bed_head[facing=west]"); v.put(-19, -32, "bed_foot[facing=west]"); PrimeBow.top(v, -18, F, -32, "drawers[facing=north]", 1, true);
        for (int x = -17; x <= -16; x++) for (int y = 0; y < 3; y++) v.put(x, F + y, -32, "bookcase[facing=north]"); for (int x = -20; x <= -16; x++) soft(x, F + 4, -32, "wood_dark");
        v.table(-20, -34, "table_wood"); v.put(-20, -33, "chair[facing=north]"); v.pendant(-18, F + 5, -33); v.rug(-19, -34, -17, -33); v.put(-20, F + 2, -33, "sconce[facing=east]");
        // window bench on the cabin's outside
        v.put(-16, -36, "bench[facing=north]"); v.put(-17, -36, "bench[facing=north]"); v.put(-15, -36, "planter_wood"); v.put(-15, F + 1, -36, "leaves_amber");
    }
    private static String wood(int y, int post) { return y == 0 || y == 7 ? "wood_dark" : y == 4 ? "wood" : post == 2 ? y > 4 ? "wood_dark" : "strip_command" : y > 4 ? "glass_clear" : post == 1 ? "wood_dark" : "glass_frost"; }

    // ---- ring bench behind the star map, starboard aft
    private static void nook() {
        for (int z = -37; z <= -34; z++) for (int y = 0; y < 8; y++) soft(-8, F + y, z, y == 0 ? "titanium" : z == -34 && y < 7 ? "strip_command" : y == 7 || y == 1 || y == 6 ? "panel_command" : "screen_command");
        for (int x = -6; x <= -3; x++) for (int y = 0; y < 8; y++) soft(x, F + y, -38, y == 0 ? "titanium" : x == -6 && y < 7 ? "strip_command" : y == 7 ? "panel_command" : y > 1 && y < 6 ? "screen_command" : "titanium_panel");
        for (int y = 4; y < 8; y++) { soft(-7, F + y, -38, y == 7 || y == 4 ? "panel_command" : "screen_command"); for (int z = -33; z <= -32; z++) soft(-8, F + y, z, "wall_command"); }
        for (int x = -9; x <= -3; x++) for (int z = -37; z <= -31; z++) if (x > -9 || z < -36) soft(x, F + 8, z, Math.floorMod(x + z, 4) == 0 ? "lamp_warm" : "titanium_tile");
        // nobody sees the space above this ceiling; posts keep it from being a floor
        for (int x = -9; x <= -3; x += 3) for (int z = -36; z <= -33; z += 3) soft(x, F + 9, z, "titanium");
        for (int x = -8; x <= -5; x += 3) soft(x, F + 9, -34, "titanium"); soft(-3, F, -37, "titanium_panel"); soft(-3, F + 1, -37, "titanium_panel");
        v.task("10/rings", -6, -37, "south");
        v.put(-4, -37, "rack_command[facing=west]"); v.put(-4, F + 1, -37, "rack_command[facing=west]"); PrimeBow.top(v, -4, F, -36, "drawers[facing=west]", 1, true); v.put(-4, -35, "planter_titanium"); v.put(-4, F + 1, -35, "leaves_amber");
        v.shelf(-7, F, -31, "north", true); v.shelf(-7, F + 1, -31, "north", false); v.put(-6, -31, "locker[facing=north]"); v.put(-6, F + 1, -31, "locker[facing=north]"); 
    }

    // ---- stern gallery: three lit rooms of a ship's officers behind panes above the entrance, one block deep
    private static void stern() {
        for (int x = -21; x <= -3; x++) {
            if (Frame.zone(x, -36) == null) continue;
            boolean post = x == -20 || x == -15 || x == -8 || x == -4; int y0 = x <= -10 ? F + 12 : F + 9;
            for (int y = y0; y < C; y++) {
                int h = y - F; boolean pane = h >= 13 && h <= 16 && !post && x > -20 && x < -4;
                soft(x, y, -36, pane ? "glass_clear" : post ? h < 13 ? "titanium_panel" : "strip_command" : h == 17 ? "wood_dark" : h == 12 ? "wood" : h == 9 ? "titanium_rib[axis=x]" : "wall_command");
                if (h < 13 || h > 16) continue; int m = Math.floorMod(x * 7, 5);
                soft(x, y, -34, x > -15 && x < -8 ? h == 15 && (x == -13 || x == -10) ? "lamp_warm" : h == 16 ? "wood" : h == 14 && x == -11 ? "screen_command" : "wood_dark" : h == 16 ? "wood_dark" : x > -8 ? h == 14 ? "screen_command" : "wall_command" : (h + x & 3) == 0 && m < 3 ? "lamp_warm" : "bookcase[facing=north]");
            }
        }
        for (int x = -19; x <= -5; x++) { soft(x, F + 12, -35, "wood"); soft(x, F + 17, -35, "wood_dark"); if (x == -15 || x == -8) for (int y = 13; y < 17; y++) soft(x, F + y, -35, "wood_dark"); }
        for (int[] p : new int[][]{{-18, 0}, {-16, 1}, {-13, 2}, {-12, 3}, {-10, 1}, {-7, 0}, {-5, 1}}) {
            String s = p[1] == 0 ? "planter_wood" : p[1] == 1 ? "lantern" : p[1] == 2 ? "table_wood" : "chair[facing=west]"; soft(p[0], F + 13, -35, s); if (p[1] == 0) soft(p[0], F + 14, -35, "leaves_amber"); if (p[1] == 2) soft(p[0], F + 14, -35, "lantern");
        }
        for (int x : new int[]{-17, -9 - 2, -6}) soft(x, F + 16, -35, "chandelier");
        // flower boxes on the cornice, a lantern at each post
        for (int x = -20; x <= -4; x++) { if (Frame.zone(x, -37) == null || v.get(x, F + 12, -37) == null) continue; int m = Math.floorMod(x, 5); if (x == -15 || x == -8) soft(x, F + 13, -37, "lantern"); else if (m < 3 && x < -9) { soft(x, F + 13, -37, "planter_wood"); soft(x, F + 14, -37, m == 1 ? "flower_amber" : "fern"); } }
    }

    // ---- watch stations along the glass
    private static void window() {
        for (int x = -20; x <= -16; x++) { v.put(x, -59, x == -18 ? "titanium_panel" : "console_command[facing=south]"); } v.put(-18, F + 1, -59, "lantern"); v.prop(-20, F + .72, -59); v.prop(-16, F + .72, -59); v.put(-19, -58, "chair[facing=north]"); v.put(-16, -58, "chair[facing=north]");
        for (int x = -25; x <= -22; x++) v.put(x, -58, x == -22 ? "titanium_panel" : "console_command[facing=south]"); v.prop(-25, F + .72, -58); v.prop(-23, F + .72, -58); v.put(-24, -57, "chair[facing=north]"); PrimeBow.top(v, -22, F + 1, -58, "titanium_slab", .5, false);
        v.put(-28, -57, "planter_titanium"); v.put(-28, F + 1, -57, "leaves_amber"); v.put(-27, -57, "rack_command[facing=south]"); v.put(-27, F + 1, -57, "rack_command[facing=south]"); v.put(-26, -58, "rack_command[facing=south]");
        PrimeBow.top(v, -27, F, -55, "drawers[facing=east]", 1, true); v.put(-27, -54, "planter_titanium"); v.put(-27, F + 1, -54, "leaves_deep");
        // spyglass bay between the two watches
        v.put(-14, -58, "bench[facing=north]"); v.put(-13, -58, "bench[facing=north]");
        // starboard lookout
        v.put(0, -57, "bench[facing=south]"); v.put(1, -56, "table_low"); v.prop(1, F + .5, -56); v.put(2, -56, "bench[facing=south]"); v.put(3, -56, "planter_titanium"); v.put(3, F + 1, -56, "leaves_amber"); v.put(-3, -58, "planter_titanium"); v.put(-3, F + 1, -58, "leaves_deep");
    }

    // ---- port side between the dais and the west door: chart counter behind a hedge, instrument lockers on the slanted wall
    private static void port() {
        for (int x = -20; x <= -17; x++) { v.put(x, -42, "planter_titanium"); v.put(x, F + 1, -42, x == -18 ? "flower_amber" : "leaves_amber"); }
        v.counter(-21, -44, -19, -44, "south", 1); v.put(-20, F + 1, -44, "monitor_command[facing=south]"); 
        v.shelf(-24, F, -46, "east", true); v.shelf(-24, F + 1, -46, "east", false); v.put(-24, -45, "locker[facing=east]"); v.put(-24, F + 1, -45, "locker[facing=east]"); v.put(-24, -44, "drawers[facing=east]"); v.prop(-24, F + 1, -44);
        for (int z = -48; z <= -42; z++) for (int y = F + 6; y < F + 14; y++) { // star atlas on the slanted wall: every cell that has the wall behind it
            int x = -27; while (Frame.zone(x, z) == null || Frame.zone(x, z).room != v.room) x++; boolean rim = y == F + 6 || y == F + 13 || z == -48 || z == -42; soft(x, y, z, rim ? "wood_dark" : (y - z) % 4 == 0 && z % 2 == 0 ? "lamp_warm" : "screen_command");
        }
        v.put(-23, -43, "bookcase[facing=east]"); v.put(-23, F + 1, -43, "bookcase[facing=east]"); v.prop(-23, F + 2, -43);
    }
    // ---- starboard: signal lockers on the slanted wall, a low screen beside the east door
    private static void starboard() {
        v.divider(-6, -50, -3, -50);
        v.put(0, -44, "rack_command[facing=west]"); v.put(0, F + 1, -44, "rack_command[facing=west]"); v.shelf(0, F, -43, "west", true); v.shelf(0, F + 1, -43, "west", false); v.put(-1, -42, "locker[facing=west]"); v.put(-1, F + 1, -42, "locker[facing=west]"); PrimeBow.top(v, -1, F, -41, "drawers[facing=west]", 1, false);
        v.put(-2, -40, "counter_command[facing=west]"); v.prop(-2, F + 1, -40); v.put(-2, -39, "counter_command[facing=west]"); v.put(-2, F + 1, -39, "monitor_command[facing=west]"); v.put(-3, -39, "stool_dark");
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
            if (x < -15 && z >= -35) return "wood_dark"; double X = x + .5, Z = z + .5, s = Math.hypot(X - SX, Z - SZ), o = Math.hypot(X + 4.5, Z + 44.5);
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

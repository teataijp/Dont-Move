package com.dontmove.station.deck;

import com.dontmove.core.Room;

/** Hydroponics, Cargo and Waste. */
final class West {
    private static final int F = View.F, UP = View.UP;
    private static final double[] NONE = {0, 0, 0};
    private West() {}
    static void build(Deck d) {
        hydro(new View(d, Room.HYDROPONICS, "dressing"));
        cargo(new View(d, Room.CARGO, "engineering"));
        waste(new View(d, Room.WASTE, "engineering"));
    }

    // ------------------------------------------------------------------------------------------------ Hydroponics
    /** Blocks from the window side: the western wall and both chamfers. */
    private static double shore(int x, int z) { return Math.min(x + 66.5, Math.min((x + z + 85) / 1.414, (x - z + 65) / 1.414)); }
    /** Terrace height above the floor: three tiers of beds that follow the windows, cut by the mill race. */
    private static int tier(int x, int z) {
        if (x < -66 || x > -58 || z < -24 || z > -6 || Frame.zone(x, z) == null) return 0;
        if (z >= -22 && z <= -19) return x <= -61 ? 3 : 0;
        if (z < -22) return shore(x, z) < 3.4 ? 3 : 0;
        double e = shore(x, z) + .9 * Math.sin(z * .7) + (z > -8 ? 1.6 : 0);
        return e < 3.6 ? 3 : e < 5.4 ? 2 : e < 7.2 ? 1 : 0;
    }
    private static boolean pond(int x, int z) { return Math.pow((x + 57.7) / 2.9, 2) + Math.pow((z + 20) / 3.1, 2) <= 1; }
    private static boolean stream(int x, int z) {
        if (z >= -18 && z <= -12) { int w = z > -15 ? -58 : -57; return x == w || x == w + 1; }
        return z == -11 && x >= -58 && x <= -55 || z == -10 && x >= -57 && x <= -45 || z == -9 && x >= -55 && x <= -45;
    }

    private static void hydro(View v) {
        // ---- terraces: glowing planter rims, moss behind them, a promenade along the windows on top
        v.cells((x, z) -> {
            int h = tier(x, z); if (h == 0) return null;
            boolean rim = false; for (String f : Defs.DIRS) { int X = x + View.dx(f), Z = z + View.dz(f); if (Frame.zone(X, Z) != null && tier(X, Z) < h) rim = true; }
            boolean path = z == -10 || z == -9, race = z == -21 || z == -20;
            for (int y = 0; y < h; y++) v.set(x, F + y, z, y == h - 1 ? race ? "water_block" : path ? "ivory_tile" : rim ? "planter_ivory" : h == 3 && shore(x, z) < 1.7 ? "ivory_tile" : "moss" : rim ? "ivory_panel" : "soil");
            return null;
        });
        for (int z = -10; z <= -9; z++) for (int x = -57; x > -66; x--) if (tier(x - 1, z) > tier(x, z)) v.set(x, F + tier(x, z), z, "ivory_stairs[facing=west]");
        for (int x = -68; x <= -58; x++) for (int z = -28; z <= -4; z++) {
            if (Frame.zone(x, z) != null || !Frame.inner(x, z)) continue; int h = 0; for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) h = Math.max(h, tier(x + i, z + j));
            for (int y = F + 1; y < F + h; y++) if (v.get(x, y, z) == null) v.set(x, y, z, "ivory");
        }
        for (int z = -26; z <= -25; z++) for (int y = 0; y < 4; y++) v.set(-60, F + y, z, y == 3 ? "leaves_deep" : y == 2 ? "planter_ivory" : "ivory_panel");
        // ---- mill race, fall, pond and stream, one block below the floor
        for (int z = -21; z <= -20; z++) for (int y = 0; y < 3; y++) v.set(-61, F + y, z, "water_block");
        v.cells((x, z) -> { if (tier(x, z) > 0 || !(pond(x, z) || stream(x, z))) return null; if (x == -57 && z == -13 || x == -58 && z == -13) return null; v.set(x, F - 1, z, null); v.set(x, F - 2, z, "water_block"); v.set(x, F - 3, z, (x + z) % 3 == 0 ? "moss" : "soil"); return null; });
        v.set(-61, F + 3, -22, "ivory"); v.set(-61, F + 3, -19, "ivory"); v.set(-61, F + 4, -22, "lantern"); v.set(-61, F + 4, -19, "lantern");
        for (int z : new int[]{-23, -18}) { v.set(-59, F - 1, z, "wood_dark"); v.set(-59, F, z, "wood_dark"); v.set(-59, F + 1, z, "wood_dark"); }
        v.machine(-59, F + 1, -21, "mill", "south");
        for (int y = 0; y < 3; y++) v.set(-59, F + y, -25, y == 1 ? "greeble" : "titanium_panel"); v.set(-58, F, -25, "greeble"); v.set(-58, F + 1, -25, "tank_cap"); v.up(-59, F + 3, -25, "pipe_hydro");
        // bridge
        for (int x = -52; x <= -49; x++) {
            v.set(x, F, -11, "wood_stairs[facing=south]"); v.set(x, F, -8, "wood_stairs[facing=north]"); for (int z = -10; z <= -9; z++) { v.set(x, F - 1, z, "wood_slab[type=top]"); v.set(x, F, z, "wood"); }
        }
        for (int x : new int[]{-53, -48}) { for (int z = -10; z <= -9; z++) { v.set(x, F, z, "wood_dark"); v.set(x, F + 1, z, "rail_glass"); } for (int z : new int[]{-11, -8}) { v.set(x, F, z, "wood_dark"); v.set(x, F + 1, z, "wood_dark"); v.set(x, F + 2, z, "lantern"); } }
        // ---- greenhouse
        for (int x = -53; x <= -45; x++) for (int z = -6; z <= 3; z++) {
            boolean w = x == -53, n = z == -6; if (!w && !n) { v.set(x, F + 4, z, x % 4 == -1 || z % 3 == 0 ? "alu" : "glass_clear"); continue; }
            boolean post = x == -53 && (z == -6 || z == 0 || z == 3) || n && (x == -51 || x == -48); boolean door = w && (z == 1 || z == 2) || n && (x == -50 || x == -49);
            for (int y = 0; y < 5; y++) if (!door || y > 3) v.set(x, F + y, z, y == 4 ? door ? "strip_hydro[axis=" + (w ? "z" : "x") + "]" : "alu" : post ? "alu" : y == 0 ? "ivory_panel" : "glass_clear");
        }
        for (int z = -5; z <= 3; z++) { v.set(-49, F + 4, z, "alu"); v.set(-50, F + 4, z, null); v.set(-48, F + 4, z, null); v.set(-49, F + 4, z, null); for (int x = -50; x <= -48; x++) v.set(x, F + 5, z, z % 3 == 0 ? "alu" : x == -49 ? "strip_hydro[axis=z]" : "glass_clear"); }
        // ---- task corners
        v.task("07/tray1", -47, -5, "west"); v.task("07/harvest", -47, 2, "west"); v.task("07/tray2", -46, -21, "west"); v.task("07/tray3", -65, -4, "south"); v.task("07/cards", -55, -26, "south"); v.area(14, -57, -3);
        // inside the greenhouse: two-tier grow racks under violet lamps
        for (int[] r : new int[][]{{-45, -3, -45, 1}, {-48, -1, -46, 0}, {-52, -4, -52, -1}}) for (int x = r[0]; x <= r[2]; x++) for (int z = r[1]; z <= r[3]; z++) rack(v, x, z);
        v.put(-52, 3, "drawers[facing=north]"); v.weapon(-52, F + 1, 3); v.put(-51, 3, "counter_hydro[facing=north]"); v.put(-51, F + 1, 3, "monitor_hydro[facing=north]"); v.shelf(-52, F, -5, "east", false); v.put(-45, -5, "tank_cap"); v.up(-45, F + 1, -5, "pipe_hydro"); v.put(-45, 2, "planter_ivory"); v.put(-45, F + 1, 2, "crop"); v.put(-45, 3, "planter_ivory"); v.put(-45, F + 1, 3, "flower_amber");
        // irrigation boom beside it
        v.put(-55, -7, "greeble"); v.put(-55, F + 1, -7, "pipe_hydro"); v.put(-55, F + 2, -7, "greeble"); v.put(-54, F + 2, -7, "pipe_hydro"); v.put(-54, F + 1, -7, "pipe_hydro"); v.put(-54, -7, "greeble");
        v.hazard("irrigation", Hazard.Kind.WATER, new double[]{-55, F, -6, -54, F + 2.2, -1}, new double[]{0, .06, .2}, 180, 30, 40, 0, 0);
        // ---- trees
        bigTree(v); bush(v, -61, F, -2, "leaves_magenta", 4, 2.6, "planter_ivory", 1);
        tree(v, -63, F + 3, -14, 3, "leaves_amber", 1.9); tree(v, -64, F + 3, -7, 3, "leaves_violet", 1.7);
        // ---- seed library and potting corner
        for (int z = -26; z <= -24; z++) for (int y = 0; y < 3; y++) v.put(-52, F + y, z, y == 2 ? "planter_wood" : "bookcase[facing=west]"); for (int z = -26; z <= -24; z++) v.put(-52, F + 3, z, z == -25 ? "leaves_deep" : "fern");
        v.shelf(-51, F, -26, "south", true); v.shelf(-51, F + 1, -26, "south", false); v.put(-53, -26, "drawers[facing=south]"); v.prop(-53, F + 1, -26); v.put(-56, -26, "drawers[facing=south]"); v.weapon(-56, F + 1, -26); v.put(-57, -26, "planter_wood"); v.put(-57, F + 1, -26, "leaves_green");
        for (int x = -47; x <= -45; x++) { v.put(x, -23, "planter_ivory"); v.put(x, F + 1, -23, "leaves_deep"); v.put(x, F + 2, -23, x == -46 ? "leaves_deep" : "leaves_green"); }
        v.counter(-45, -19, -45, -19, "west", 1); v.put(-45, -18, "planter_wood"); v.put(-45, F + 1, -18, "flower_magenta"); v.put(-45, -22, "barrel"); v.weapon(-45, F + 1, -22); v.put(-46, -22, "planter_wood"); v.put(-46, F + 1, -22, "crop");
        ribs(v); roof(v); green(v);
        v.floors((x, z) -> {
            if (v.d.reserved.contains(Deck.key(x, 0, z)) && String.valueOf(v.get(x, F, z)).equals("outline")) return null;
            if (x >= -52 && z >= -5) return (x + z & 1) == 0 ? "ivory_tile" : "floor2_hydro";
            double p = path(x, z); return p < 1.25 ? (x * 7 + z * 3) % 11 == 0 ? "inlay_hydro" : "ivory_tile" : p < 1.9 ? "floor2_hydro" : x < -53 && x > -56 && z > -6 && z < 0 ? null : "moss";
        });
    }
    /** Distance from the winding path between the doors. */
    private static double path(double x, double z) {
        double[][] l = {{-47.5, -26, -48, -18}, {-48, -18, -48.5, -14.5}, {-45, -14.5, -48.5, -14.5}, {-48.5, -14.5, -50, -11}, {-50, -11, -50.5, -7}, {-50.5, -7.5, -56, -7.6}, {-56, -7.6, -57.5, -4}, {-57.5, -4, -57, 4}, {-57, -8, -60, -9.5}, {-57, .8, -53, 1.4}, {-60, 0, -57, 0}, {-48.4, -23.2, -54, -23.2}}; double b = 99;
        for (double[] s : l) { double dx = s[2] - s[0], dz = s[3] - s[1], t = Math.max(0, Math.min(1, ((x - s[0]) * dx + (z - s[1]) * dz) / (dx * dx + dz * dz))); b = Math.min(b, Math.hypot(x - s[0] - dx * t, z - s[1] - dz * t)); }
        return b;
    }
    private static void rack(View v, int x, int z) {
        v.put(x, z, "planter_ivory"); v.put(x, F + 1, z, (x + z) % 3 == 0 ? "fern" : "crop"); v.put(x, F + 2, z, "strip_lab[axis=" + (x == -45 || x == -52 ? "z" : "x") + "]");
    }
    private static void blob(View v, double cx, double cy, double cz, double rx, double ry, double rz, int low, String leaf) {
        for (int x = (int) (cx - rx - 1); x <= cx + rx + 1; x++) for (int y = (int) (cy - ry - 1); y <= cy + ry + 1; y++) for (int z = (int) (cz - rz - 1); z <= cz + rz + 1; z++) {
            double e = Math.pow((x - cx) / rx, 2) + Math.pow((y - cy) / ry, 2) + Math.pow((z - cz) / rz, 2); int c = v.rnd.nextInt(10);
            if (e > 1 || e > .7 && c < 3 || y < low || y > F + 13 || Frame.zone(x, z) == null || v.get(x, y, z) != null) continue; v.set(x, y, z, leaf);
        }
    }
    private static void tree(View v, int x, int y, int z, int h, String leaf, double r) {
        for (int i = 0; i < h; i++) v.set(x, y + i, z, "bark"); blob(v, x + .2, y + h + .3, z, r + .3, r * .75, r, y + 2, leaf); blob(v, x - 1, y + h - .4, z + 1, r * .7, 1.1, r * .7, y + 2, leaf);
    }
    private static void bush(View v, int x, int y, int z, String leaf, int h, double r, String bed, int b) {
        for (int i = -b; i <= b; i++) for (int j = -b; j <= b; j++) { v.put(x + i, z + j, bed); if (i != 0 || j != 0) v.put(x + i, F + 1, z + j, v.rnd.nextInt(3) == 0 ? "flower_white" : "fern"); }
        for (int i = 1; i <= h; i++) v.put(x, F + i, z, "bark"); v.put(x + 1, F + h, z, "bark[axis=x]"); v.put(x, F + h - 1, z + 1, "bark[axis=z]");
        blob(v, x + .6, F + h + 1.2, z, r, 1.5, r, F + 4, leaf); blob(v, x - 1, F + h + .4, z + 1.4, r * .8, 1.2, r * .7, F + 4, leaf); blob(v, x + .4, F + h + 2.4, z - .4, r * .6, 1, r * .6, F + 4, leaf);
    }
    /** The old tree the room is built around: double trunk, roots over the rim, a crown that has grown round the duct. */
    private static void bigTree(View v) {
        for (int x = -54; x <= -50; x++) for (int z = -21; z <= -17; z++) {
            boolean corner = (x == -54 || x == -50) && (z == -21 || z == -17); if (corner) continue; boolean trunk = (x == -52 || x == -51) && (z == -20 || z == -19);
            v.put(x, z, x == -54 || x == -50 || z == -21 || z == -17 ? "planter_ivory" : "soil"); if (!trunk) { int c = v.rnd.nextInt(8); v.put(x, F + 1, z, c < 4 ? "fern" : c == 4 ? "flower_violet" : c == 5 ? "flower_white" : c == 6 ? "flower_magenta" : "leaves_deep"); }
        }
        for (int x = -52; x <= -51; x++) for (int z = -20; z <= -19; z++) for (int y = 1; y <= (x == -52 && z == -20 ? 11 : x == -51 && z == -19 ? 9 : 7); y++) v.put(x, F + y, z, "bark");
        v.set(-53, F + 1, -20, "bark"); v.set(-51, F + 1, -18, "bark"); v.set(-50, F + 1, -20, "bark[axis=x]");
        for (int i = 1; i <= 3; i++) { v.put(-52 - i, F + 6 + i / 2, -20, "bark[axis=x]"); v.put(-51 + i, F + 6, -19, "bark[axis=x]"); v.put(-52, F + 7, -20 - i, "bark[axis=z]"); if (i < 3) v.put(-51, F + 5 + i / 2, -19 + i, "bark[axis=z]"); }
        blob(v, -52, F + 9.2, -20, 4.6, 3.2, 4.2, F + 6, "leaves_green"); blob(v, -55, F + 7.6, -21.5, 2.8, 1.7, 2.6, F + 6, "leaves_green"); blob(v, -48.4, F + 7.4, -19.5, 2.7, 1.6, 2.6, F + 6, "leaves_deep"); blob(v, -51, F + 6.7, -17, 2.4, 1.2, 1.6, F + 5, "leaves_deep"); blob(v, -51.5, F + 12.2, -17, 4.2, 1.6, 4.2, F + 12, "leaves_green");
        // hanging curtains
        for (int[] c : new int[][]{{-55, -20}, {-54, -22}, {-49, -21}, {-47, -19}, {-52, -23}, {-56, -22}, {-50, -16}, {-53, -17}}) { int y = F + 9; while (y > F + 4 && v.get(c[0], y, c[1]) != null) y--; if (v.get(c[0], y + 1, c[1]) != null) for (int k = 0, n = 1 + v.rnd.nextInt(2); k <= n && y - k > F + 3; k++) v.set(c[0], y - k, c[1], k == n ? "vine_low" : "vine"); }
    }
    /** White arches that carry the glass roof. */
    private static void ribs(View v) {
        for (int z : new int[]{-23, -9, -4, 1}) {
            int a = -66, b = -45; while (Frame.zone(a, z) == null) a++;
            for (int x = a; x <= b; x++) { int e = Math.min(x - a, b - x), low = e == 0 ? F + 8 : e == 1 ? F + 10 : e == 2 ? F + 11 : e < 5 ? F + 12 : F + 13; for (int y = low; y <= F + 13; y++) if (v.get(x, y, z) == null || !v.get(x, y, z).def.id.startsWith("leaves")) if (y < F + 13 && y <= low + 1 || y == low) v.set(x, y, z, "ivory"); }
            v.set(a, F + 9, z, "ivory"); v.set(b, F + 9, z, "ivory"); v.set((a + b) / 2, F + 12, z, "strip_hydro[axis=x]"); v.set((a + b) / 2 + 1, F + 12, z, "strip_hydro[axis=x]");
        }
    }
    private static void roof(View v) {
        v.cells((x, z) -> {
            int r = Frame.rim(x, z); Spec b = v.get(x, F + 13, z); if (r > 1 && b != null && b.def != null && b.def.id.equals("alu_panel")) v.set(x, F + 13, z, null);
            boolean bar = Math.floorMod(x, 6) == 0 || Math.floorMod(z, 5) == 1; if (r > 1) { v.set(x, F + 14, z, bar ? "alu" : "glass_clear"); v.set(x, Frame.roof(Frame.zone(x, z)), z, bar ? "hull" : "glass_clear"); }
            return null;
        });
    }
    /** Planting, hanging baskets, trellis under the duct and small furniture. */
    private static void green(View v) {
        String[] p = {"fern", "fern", "crop", "flower_magenta", "flower_violet", "fern", "flower_white", "flower_amber"};
        v.cells((x, z) -> {
            int h = tier(x, z); if (h == 0 || z == -10 || z == -9) return null; Spec s = v.get(x, F + h - 1, z); if (s == null || v.get(x, F + h, z) != null) return null;
            if (s.def.id.equals("planter_ivory")) v.set(x, F + h, z, p[Math.floorMod(x * 3 + z / 2 + h * 5, 8)]); else if (s.def.id.equals("moss")) { int c = v.rnd.nextInt(10); if (c < 4) v.set(x, F + h, z, c < 3 ? "fern" : "flower_white"); else if (c == 9 && h < 3) v.set(x, F + h, z, "leaves_deep"); }
            return null;
        });
        for (int[] b : new int[][]{{-50, -5, 71}, {-60, -12, 73}, {-48, -8, 72}, {-61, -17, 74}, {-57, -1, 73}, {-54, -9, 70}, {-49, -24, 72}}) {
            if (v.get(b[0], b[2], b[1]) != null) continue; v.set(b[0], b[2], b[1], "planter_wood"); v.set(b[0], b[2] + 1, b[1], "leaves_deep"); for (int y = b[2] + 2; y < F + 14 && v.free(b[0], y, b[1]); y++) v.set(b[0], y, b[1], "rod"); v.set(b[0], b[2] - 1, b[1], "vine"); v.set(b[0], b[2] - 2, b[1], "vine_low");
        }
        for (int x = -56; x <= -45; x++) { if (x >= -56 && x <= -52) continue; for (int z : new int[]{-16, -12}) if (v.rnd.nextInt(5) > 1 && v.get(x, F + 7, z) == null) { v.set(x, F + 7, z, "vine"); if (v.rnd.nextInt(3) > 0) v.set(x, F + 6, z, "vine_low"); } }
        for (int x : new int[]{-51, -47}) v.pendant(x, F + 6, -14); v.pendant(-57, F + 7, 1);
        v.put(-65, F + 3, -12, "bench[facing=east]"); v.put(-65, F + 3, -11, "bench[facing=east]"); v.put(-65, F + 3, -17, "lantern"); v.prop(-64, F + 3, -12);
        // the furrow the boom waters: crops you can walk through
        for (int z = -5; z <= -1; z++) for (int x = -55; x <= -54; x++) { v.set(x, F - 1, z, "soil"); if (z != -5) v.put(x, z, (x + z) % 3 == 0 ? "fern" : "crop"); }
        v.put(-55, -16, "bench[facing=north]"); v.put(-54, -16, "bench[facing=north]"); v.put(-56, -16, "planter_ivory"); v.put(-56, F + 1, -16, "flower_magenta");
        v.put(-46, -12, "planter_ivory"); v.put(-45, -12, "planter_ivory"); v.put(-45, -11, "planter_ivory"); v.put(-46, F + 1, -12, "flower_amber"); v.put(-45, F + 1, -12, "leaves_violet"); v.put(-45, F + 2, -12, "leaves_violet"); v.put(-45, F + 1, -11, "fern");
        v.put(-48, -7, "drawers[facing=north]"); v.weapon(-48, F + 1, -7); v.put(-47, -7, "crate"); v.prop(-47, F + 1, -7); v.put(-46, -7, "barrel"); v.put(-45, -7, "planter_wood"); v.put(-45, F + 1, -7, "leaves_green"); v.put(-45, -8, "crate"); v.prop(-45, F + 1, -8);
        v.put(-61, 1, "bench[facing=east]"); v.put(-62, 1, "planter_ivory"); v.put(-62, F + 1, 1, "leaves_deep"); v.put(-60, 2, "crate"); v.prop(-60, F + 1, 2); v.put(-60, 3, "shelf[facing=north]"); v.prop(-60, F + .1, 2.9); v.weapon(-60, F + .57, 2.9); v.put(-63, -1, "rack_hydro[facing=south]"); v.put(-63, F + 1, -1, "planter_ivory"); v.put(-63, F + 2, -1, "fern");
        for (int x = -60; x <= -57; x++) { v.put(x, -6, "planter_ivory"); v.put(x, F + 1, -6, "leaves_deep"); if (x != -57) v.put(x, F + 2, -6, x == -59 ? "leaves_magenta" : "leaves_green"); else v.put(x, F + 2, -6, "flower_magenta"); }
        v.put(-54, 3, "drawers[facing=west]"); v.prop(-54, F + 1, 3);
        for (int z = -25; z <= 2; z++) { if (z > -19 && z < -10 || z == -23 || z == -4 || z == 1) continue; int top = F + 9 + v.rnd.nextInt(3), n = 2 + v.rnd.nextInt(4); for (int k = 0; k < n; k++) if (v.get(-45, top - k, z) == null) v.set(-45, top - k, z, k == n - 1 ? "vine_low" : k > 0 && v.rnd.nextInt(3) == 0 ? "leaves_green" : "vine"); }
        v.banner(-45, F + 7, -11); v.banner(-52, F + 7, 3); v.onWall(-45, F + 5, -19, "sconce"); 
        v.prop(-50, F + 1, -9.5); v.prop(-60, F + 1, -8);
    }

    // ------------------------------------------------------------------------------------------------ Cargo
    private static void box(View v, int x0, int y, int z0, int x1, int z1, String c, String doors) { v.container(x0, y, z0, x1, z1, c, doors); }
    private static void post(View v, int x, int z) { for (int y = 0; y < 5; y++) v.put(x, F + y, z, y == 1 ? "hazard" : y == 3 ? "strip_cargo" : y == 0 ? "titanium" : "titanium_panel"); }

    private static void cargo(View v) {
        // ---- the yard: a block of containers three high, cut by two tunnels, with a den inside
        box(v, -44, F, 23, -39, 24, "rust", "west"); box(v, -44, F, 25, -39, 26, "white", "east"); box(v, -44, F + 2, 23, -40, 24, "teal", "west"); box(v, -39, F + 2, 23, -39, 26, "yellow", "south"); box(v, -44, F + 2, 25, -40, 26, "yellow", "west");
        for (int x = -55; x <= -48; x++) for (int z = 23; z <= 26; z++) {
            boolean in = x > -55 && x < -48 && z > 23 && z < 26, gate = z == 23 && (x == -52 || x == -51); for (int y = 0; y < 4; y++) if (y == 3 || !in && !gate) v.put(x, F + y, z, "container_" + (x < -50 ? "teal" : "rust") + (y % 2 == 0 ? "_b" : "_t"));
        }
        box(v, -63, F, 23, -59, 24, "yellow", "east"); box(v, -63, F, 25, -60, 26, "teal", "south"); box(v, -59, F, 25, -59, 26, "teal", "south"); box(v, -63, F + 2, 23, -60, 24, "white", "north"); box(v, -59, F + 2, 23, -59, 26, "rust", "east"); box(v, -63, F + 2, 25, -60, 26, "rust", "west");
        box(v, -48, F + 4, 23, -43, 24, "yellow", "east"); box(v, -42, F + 4, 23, -39, 24, "white", "north"); box(v, -44, F + 4, 25, -39, 26, "rust", "south"); box(v, -49, F + 4, 25, -45, 26, "white", "west"); box(v, -55, F + 4, 23, -49, 24, "teal", "north"); box(v, -55, F + 4, 25, -50, 26, "yellow", "south"); box(v, -63, F + 4, 23, -60, 26, "teal", "north");
        v.walkway(-59, 23, -56, 26, "catwalk");
        // ---- walkway level: jetty from the Atrium, north lane, crane stop, landing over the south lane, control cab
        v.walkway(-25, 9, -18, 11, "catwalk"); v.walkway(-37, 8, -26, 10, "catwalk"); v.walkway(-43, 9, -38, 11, "catwalk"); v.walkway(-53, 8, -44, 10, "catwalk"); v.walkway(-60, 9, -54, 11, "catwalk"); v.walkway(-64, 8, -61, 22, "catwalk");
        v.walkway(-43, 12, -37, 17, "catwalk"); v.walkway(-42, 18, -37, 22, "catwalk"); v.walkway(-38, 23, -37, 26, "catwalk"); v.walkway(-48, 27, -45, 28, "catwalk");
        v.flight(-34, 11, "south", 2, "titanium", "titanium_rib"); v.flight(-49, 27, "west", 2, "titanium", "container_rust_t");
        for (int[] p : new int[][]{{-37, 18}, {-37, 12}, {-43, 17}, {-61, 12}, {-61, 22}, {-45, 28}, {-24, 11}, {-37, 23}}) post(v, p[0], p[1]);
        cab(v);
        // ---- crane: rails, hangers, end stops, striped lane
        for (int x = -62; x <= -40; x++) for (int z : new int[]{17, 22}) { v.put(x, F + 12, z, Math.floorMod(x, 5) == 0 ? "hazard" : "titanium_rib[axis=x]"); if (Math.floorMod(x, 5) == 0) for (int y = F + 13; y < F + 15; y++) if (v.free(x, y, z)) v.set(x, y, z, "titanium_panel"); }
        for (int x : new int[]{-62, -40}) for (int z = 18; z <= 21; z++) v.put(x, F + 12, z, z == 18 || z == 21 ? "titanium_rib[axis=z]" : "hazard");
        for (int[] g : new int[][]{{-42, 19}, {-42, 20}, {-61, 19}, {-61, 20}}) v.set(g[0], UP - 1, g[1], "hazard");
        // ---- tasks
        v.task("05/pad1", -63, 10, "south"); v.task("05/pad2", -59, 31, "north"); v.task("05/pad3", -41, 33, "north"); v.task("05/manifest", -25, 12, "west"); v.task("05/parcels", -32, 12, "east"); v.area(14, -50, 20);
        sorter(v); receiving(v); yard(v);
        v.rails("rail_metal"); for (int[] g : new int[][]{{-42, 19}, {-42, 20}, {-61, 19}, {-61, 20}}) v.set(g[0], UP, g[1], null);
        lights(v);
        v.floors((x, z) -> {
            boolean lane = x >= -62 && x <= -41; if (lane && (z == 18 || z == 22)) return "hazard"; if (lane && z == 20 && Math.floorMod(x, 4) == 0) return "inlay_cargo";
            if (x == -40 && z > 9 && z < 23) return Math.floorMod(z, 3) == 0 ? "inlay_cargo" : "floor2_cargo"; if (z == 30 && x < -37 && x > -57 && Math.floorMod(x, 3) == 0) return "inlay_cargo";
            if (x <= -61 && z > 13 && z < 18) return (x + z & 1) == 0 ? "hazard" : "titanium_tile"; if (z == 16 && x > -33 && x < -18) return Math.floorMod(x, 3) == 0 ? "inlay_cargo" : "floor2_cargo";
            return (x * 3 + z * 5) % 13 == 0 ? "titanium_tile" : (x + z & 7) == 0 ? "floor2_cargo" : null;
        });
    }
    /** Crane operator's cabin on the walkway, glass towards the bay. */
    private static void cab(View v) {
        for (int z = 12; z <= 17; z++) {
            for (int y = 0; y < 3; y++) { v.set(-61, UP + y, z, z == 12 || z == 17 ? "titanium_panel" : y == 0 ? "titanium" : "glass_clear"); if (z == 12 || z == 17) v.set(-62, UP + y, z, y == 0 ? "titanium" : "glass_clear"); }
            for (int x = -64; x <= -61; x++) v.set(x, UP + 3, z, x == -61 || z == 12 || z == 17 ? "hazard" : x == -63 && z > 13 && z < 16 ? "lamp_warm" : "titanium_panel");
            if (z > 12 && z < 17) { v.put(-62, UP, z, "console_cargo[facing=west]"); { v.set(-65, UP + 1, z, null); v.set(-65, UP + 2, z, null); v.set(-66, UP + 1, z, "glass_clear"); v.set(-66, UP + 2, z, "glass_clear"); v.set(-65, UP, z, "titanium"); } }
        }
        v.put(-63, UP, 14, "stool_dark"); v.put(-64, UP, 13, "drawers[facing=east]"); v.weapon(-64, UP + 1, 13); v.put(-64, UP, 16, "locker_low[facing=east]"); v.put(-64, UP + 1, 16, "lantern"); v.put(-64, UP + 2, 12, "sconce[facing=east]");
        for (int z = 18; z <= 21; z += 3) v.put(-64, UP, z, "crate"); v.prop(-64, UP + 1, 18); v.put(-64, UP, 8, "locker[facing=east]"); v.put(-64, UP + 1, 8, "locker[facing=east]"); v.put(-63, UP, 8, "barrel"); v.prop(-63, UP + 1, 8);
        // dock shutter under it
        for (int z = 14; z <= 21; z++) for (int y = 0; y < 5; y++) { boolean edge = z == 14 || z == 21; v.put(-64, F + y, z, edge ? y % 2 == 0 ? "hazard" : "titanium_panel" : y == 4 ? "hazard" : y == 3 ? "screen_cargo" : z == 17 || z == 18 ? "titanium_rib" : "titanium_rib[axis=z]"); }
    }
    /** Fenced island: two belts and the arm that moves parcels between them. */
    private static void sorter(View v) {
        for (int z : new int[]{12, 16}) {
            for (int x = -49; x <= -44; x++) v.put(x, z, "conveyor[facing=east]");
            for (int x : new int[]{-50, -43}) { boolean feed = (x == -50) == (z == 12); v.put(x, z, "greeble"); v.put(x, F + 1, z, feed ? "panel_cargo" : "titanium_panel"); v.put(x, F + 2, z, feed ? "greeble" : "titanium_slab"); }
        }
        v.put(-47, 14, "greeble"); v.set(-47, F + 1, 14, "machine[facing=south,kind=" + Meshes.index("sorter") + "]");
        for (int z = 13; z <= 15; z++) { v.put(-50, z, "rail_metal"); v.put(-43, z, "rail_metal"); } v.put(-50, F + 1, 14, "rail_metal"); v.put(-43, F + 1, 14, "rail_metal");
        v.put(-49, 14, "rack_cargo[facing=west]"); v.put(-49, F + 1, 14, "lantern"); v.put(-44, 14, "console_cargo[facing=east]"); v.put(-45, 15, "crate"); v.put(-44, 15, "crate"); v.put(-44, F + 1, 15, "crate"); v.put(-49, 15, "barrel"); v.prop(-45, F + 1, 15); v.put(-44, 13, "crate"); v.weapon(-44, F + 1, 13);
        for (int x : new int[]{-50, -43}) v.put(x, F + 3, x == -50 ? 12 : 16, "lantern");
    }
    private static void receiving(View v) {
        // goods-in: a wall of screens behind the manifest desk hides the hall from the Atrium door
        for (int z = 12; z <= 15; z++) for (int y = 0; y < 5; y++) v.put(-23, F + y, z, y == 0 || y == 4 ? "titanium" : z == 12 || z == 15 ? "strip_cargo" : y == 2 || y == 3 ? "screen_cargo" : "panel_cargo");
        v.put(-22, 12, "crate"); v.put(-22, 13, "crate"); v.put(-22, F + 1, 12, "crate"); v.prop(-22, F + 1, 13); v.put(-22, 15, "barrel"); v.put(-24, 14, "counter_cargo[facing=west]"); v.put(-24, 15, "counter_cargo[facing=west]"); v.put(-24, F + 1, 14, "monitor_cargo[facing=west]"); v.prop(-24, F + 1, 15);
        // parcel shelving against the stair
        for (int z = 11; z <= 15; z++) { v.shelf(-35, F, z, "west", z == 13); v.shelf(-35, F + 1, z, "west", false); if (z < 14) v.put(-35, F + 2, z, z == 12 ? "crate" : "titanium_slab"); }
        v.put(-31, 11, "drawers[facing=south]"); v.prop(-31, F + 1, 11); v.put(-30, 11, "crate"); v.put(-32, 14, "crate"); v.put(-32, F + 1, 14, "crate"); v.put(-32, 15, "barrel"); v.weapon(-30, F + 1, 11);
        // bonded cage by the door
        for (int x = -24; x <= -18; x++) { boolean gate = x == -21 || x == -20; for (int y = 0; y < 4; y++) { boolean p = x == -24 || x == -18 || x == -22 || x == -19; if (y == 3) v.put(x, F + y, 18, "hazard"); else if (!gate) v.put(x, F + y, 18, p ? "titanium_panel" : "rail_metal"); } }
        for (int z = 19; z <= 21; z++) for (int y = 0; y < 4; y++) v.put(-24, F + y, z, y == 3 ? "hazard" : z == 20 ? "titanium_panel" : "rail_metal");
        v.put(-23, 21, "rack_cargo[facing=north]"); v.put(-23, F + 1, 21, "rack_cargo[facing=north]"); v.put(-23, F + 2, 21, "titanium_slab"); v.shelf(-22, F, 21, "north", true); v.shelf(-22, F + 1, 21, "north", false); v.put(-19, 21, "locker[facing=north]"); v.put(-19, F + 1, 21, "locker[facing=north]"); v.put(-18, 21, "locker[facing=north]"); v.put(-18, F + 1, 21, "locker[facing=north]"); v.drawers(-18, 20, "west", true); v.put(-23, 19, "crate"); v.prop(-23, F + 1, 19); v.put(-20, 21, "lantern"); v.put(-21, F + 2, 21, "sconce[facing=north]"); v.put(-18, 19, "container_yellow_b"); v.prop(-18, F + 1, 19);
        // stack that closes the view towards the crane, with a crate stair
        box(v, -36, F, 20, -34, 21, "white", "east"); box(v, -36, F + 2, 20, -35, 21, "rust", "east"); v.put(-33, 21, "crate"); v.put(-33, F + 1, 21, "barrel"); v.put(-32, 21, "crate"); v.prop(-32, F + 1, 21); v.prop(-34, F + 2, 20); v.put(-34, F + 2, 21, "crate");
        v.put(-20, 8, "locker_low[facing=south]"); v.weapon(-20, F + 1, 8); v.put(-19, 8, "locker_low[facing=south]"); v.put(-19, F + 1, 8, "crate"); v.put(-18, 8, "barrel"); v.put(-18, 9, "crate"); v.put(-18, 10, "bench[facing=west]"); v.prop(-18, F + 1, 9);
        for (int x : new int[]{-34, -33, -32}) v.put(x, 8, x == -33 ? "rack_cargo[facing=south]" : "locker_low[facing=south]"); v.put(-33, F + 1, 8, "rack_cargo[facing=south]"); v.prop(-34, F + 1, 8); v.put(-28, 8, "crate"); v.put(-29, 8, "crate"); v.put(-28, F + 1, 8, "crate"); v.prop(-29, F + 1, 8);
        v.put(-36, 8, "barrel"); v.put(-36, 9, "barrel"); v.put(-36, F + 1, 8, "crate");
    }
    private static void yard(View v) {
        // forklift, parked at the dock with a load on its forks
        v.put(-58, 14, "container_yellow_b"); v.put(-57, 14, "container_yellow_b"); v.put(-58, 15, "container_yellow_b"); v.put(-57, 15, "container_yellow_b"); v.put(-57, F + 1, 14, "titanium_panel"); v.put(-57, F + 1, 15, "titanium_panel"); v.put(-58, F + 1, 14, "throne[facing=west]"); for (int y = 1; y < 3; y++) { v.put(-58, F + y, 15, "rod"); v.put(-57, F + y + 1, 14, "rod"); } v.put(-58, F + 3, 15, "titanium_slab"); v.put(-58, F + 3, 14, "titanium_slab"); v.put(-57, F + 3, 15, "titanium_slab"); v.put(-57, F + 4, 14, "lantern");
        for (int z = 14; z <= 15; z++) { v.put(-59, z, "greeble"); v.put(-59, F + 1, z, "pipe_alu"); v.put(-59, F + 2, z, "pipe_alu"); v.put(-60, z, "alu_slab"); } v.put(-60, F + 1, 14, "crate"); v.prop(-60, F + .5, 15);
        // screen of crates beside the Hydroponics door
        for (int z = 8; z <= 10; z++) { v.put(-60, z, "crate"); if (z < 10) v.put(-60, F + 1, z, z == 8 ? "crate" : "barrel"); } v.weapon(-60, F + 1, 10); v.put(-61, 8, "rack_cargo[facing=south]"); v.put(-64, 8, "tank_cap"); v.put(-64, F + 1, 8, "barrel"); v.put(-62, 8, "drawers[facing=south]"); v.prop(-62, F + 1, 8);
        v.put(-54, 8, "locker[facing=south]"); v.put(-54, F + 1, 8, "locker[facing=south]"); v.put(-53, 8, "locker[facing=south]"); v.put(-53, F + 1, 8, "locker[facing=south]"); v.put(-52, 8, "bench[facing=south]"); v.put(-51, 8, "bench[facing=south]"); v.put(-49, 8, "crate"); v.put(-48, 8, "crate"); v.put(-48, F + 1, 8, "crate"); v.prop(-49, F + 1, 8); v.put(-46, 8, "rack_cargo[facing=south]"); v.put(-45, 8, "rack_cargo[facing=south]"); v.put(-46, F + 1, 8, "monitor_cargo[facing=south]"); v.prop(-45, F + 1, 8);
        // the night shift's den
        v.put(-54, 24, "sofa_lounge_arm[facing=east]"); v.put(-54, 25, "sofa_lounge_arm[facing=east]"); v.put(-52, 25, "table_low"); v.prop(-52, F + .5, 25); v.put(-49, 25, "crate"); v.put(-49, F + 1, 25, "lantern"); v.shelf(-50, F, 25, "north", true); v.put(-49, 24, "arcade_pink_low[facing=west]"); v.put(-49, F + 1, 24, "arcade_pink[facing=west]"); v.put(-51, F + 2, 25, "sconce[facing=north]"); v.put(-54, F + 2, 25, "banner_lounge[facing=east]"); v.put(-54, F + 1, 25, "banner_lounge_low[facing=east]"); v.put(-51, 25, "stool_dark"); for (int[] r : new int[][]{{-53, 24}, {-52, 24}, {-51, 24}, {-50, 24}, {-53, 25}}) if (v.free(r[0], F, r[1])) v.set(r[0], F, r[1], "rug_lounge");
        // tunnels
        v.put(-45, 26, "barrel"); v.put(-58, 24, "crate"); v.prop(-58, F + 1, 24); v.put(-47, F + 3, 24, "sconce[facing=east]"); v.put(-56, F + 3, 25, "sconce[facing=west]"); v.put(-45, F + 3, 26, "sconce[facing=west]");
        // south lane and corners
        v.put(-37, 27, "crate"); v.put(-37, F + 1, 27, "barrel"); v.put(-38, 34, "crate"); v.put(-37, 34, "crate"); v.put(-37, 33, "crate"); v.put(-37, F + 1, 34, "crate"); v.prop(-37, F + 1, 33); v.weapon(-38, F + 1, 34); for (int x = -42; x <= -39; x++) { v.put(x, 35, x == -40 ? "crate" : "rack_cargo[facing=north]"); if (x != -40) v.put(x, F + 1, 35, "rack_cargo[facing=north]"); } v.prop(-40, F + 1, 35); v.put(-43, 35, "barrel"); v.put(-43, 34, "locker_low[facing=east]"); v.prop(-43, F + 1, 34); v.put(-44, 31, "crate"); v.put(-44, 32, "crate"); v.put(-44, F + 1, 32, "crate"); v.weapon(-44, F + 1, 31);
        for (int x = -55; x <= -44; x++) if (v.free(x, F, 35)) { v.put(x, 35, x % 4 == 0 ? "greeble" : "titanium_panel"); v.put(x, F + 1, 35, x % 4 == 0 ? "greeble" : "pipe_alu"); }
        v.put(-62, 29, "crate"); v.put(-61, 30, "counter_cargo[facing=east]"); v.put(-61, 29, "counter_cargo[facing=south]"); v.weapon(-61, F + 1, 30); v.prop(-61, F + 1, 29); v.put(-60, 32, "rack_cargo[facing=east]"); v.put(-61, 31, "rack_cargo[facing=east]"); v.put(-60, F + 1, 32, "crate"); v.put(-59, 33, "barrel"); v.put(-58, 33, "crate"); v.put(-58, 34, "crate"); v.put(-57, 33, "drawers[facing=north]"); v.prop(-57, F + 1, 33); v.prop(-58, F + 1, 33); v.put(-57, 34, "tank_cap"); v.put(-56, 34, "barrel"); v.put(-57, F + 1, 34, "tank_waste"); v.put(-57, F + 2, 34, "tank_top");
        // on the roof of the stacks
        box(v, -55, UP, 25, -52, 26, "white", "east"); v.put(-51, UP, 26, "crate"); v.put(-51, UP, 25, "crate"); v.put(-51, UP + 1, 26, "crate"); v.weapon(-51, UP + 1, 25); box(v, -43, UP, 25, -41, 26, "yellow", "west"); v.put(-44, UP, 26, "barrel"); v.put(-62, UP, 26, "crate"); v.put(-63, UP, 26, "crate"); v.put(-63, UP, 25, "crate"); v.put(-63, UP + 1, 26, "crate"); v.prop(-62, UP + 1, 26); v.prop(-63, UP + 1, 25);
        v.put(-37, UP, 26, "crate"); v.prop(-37, UP + 1, 26); v.put(-37, UP, 14, "console_cargo[facing=west]"); v.put(-37, UP, 15, "locker_low[facing=west]"); v.weapon(-37, UP + 1, 15); v.put(-37, UP, 20, "bench[facing=west]"); v.put(-32, UP, 8, "crate"); v.prop(-32, UP + 1, 8); v.put(-31, UP, 8, "barrel"); v.put(-19, UP, 11, "crate"); v.prop(-19, UP + 1, 11);
        // service runs and stowage high on the walls
        for (int x = -63; x <= -19; x++) { if (v.free(x, F + 10, 8)) v.set(x, F + 10, 8, "pipe_alu"); if (v.free(x, F + 12, 8)) v.set(x, F + 12, 8, x % 9 == 0 ? "greeble" : "pipe_engineering"); }
        for (int x = -60; x <= -38; x++) if (v.free(x, F + 9, 35)) v.set(x, F + 9, 35, x % 7 == 0 ? "greeble" : "pipe_alu"); for (int z = 9; z <= 27; z++) if (v.free(-64, F + 11, z)) v.set(-64, F + 11, z, z % 6 == 0 ? "greeble" : "pipe_alu"); for (int z = 22; z <= 34; z++) if (v.free(-37, F + 9, z)) v.set(-37, F + 9, z, z % 6 == 0 ? "greeble" : "pipe_engineering");
        for (int[] q : new int[][]{{-34, 12}, {-22, 12}}) for (int x = q[0]; x < q[0] + 3; x++) { if (v.free(x, F + 12, 21)) v.set(x, F + 12, 21, "titanium_slab[type=top]"); if (v.free(x, F + 13, 21)) v.set(x, F + 13, 21, x == q[0] ? "barrel" : "crate"); }
        v.banner(-37, F + 12, 25); v.banner(-20, F + 9, 8); v.banner(-34, F + 9, 8); v.banner(-47, F + 9, 8);
        // stowage lockers break the long view down the north lane
        for (int[] q : new int[][]{{-36, 9, 3}, {-44, 10, 1}, {-52, 8, 1}, {-55, 11, 3}, {-29, 10, 3}}) for (int y = 0; y < 2; y++) v.put(q[0], UP + y, q[1], q[0] % 2 == 0 ? "locker[facing=" + (q[1] > 9 ? "north" : "south") + "]" : "crate");
    }
    /** Trusses across the hold with work lights on rods. */
    private static void lights(View v) {
        v.cells((x, z) -> { if (Math.floorMod(x, 8) != 0) return null; for (int y = F + 13; y < F + 15; y++) if (v.free(x, y, z) && (y == F + 14 || (z & 1) == 0)) v.set(x, y, z, "titanium_rib[axis=z]"); return null; });
        for (int[] p : new int[][]{{-60, 28}, {-52, 29}, {-44, 29}, {-39, 32}, {-48, 24}, {-22, 14}, {-33, 14}, {-24, 20}, {-59, 11}}) { int y = F + 11; if (v.get(p[0], y, p[1]) != null) continue; v.set(p[0], y, p[1], "lamp_warm"); for (int k = y + 1; k < F + 15 && v.free(p[0], k, p[1]); k++) v.set(p[0], k, p[1], "rod"); }
    }

    // ------------------------------------------------------------------------------------------------ Waste
    private static void waste(View v) {
        // ---- the line: motor house, belt, crusher, furnace, all in a row from north to south
        for (int x = -24; x <= -21; x++) for (int z = 27; z <= 28; z++) for (int y = 0; y < 4; y++) v.put(x, F + y, z, y == 3 ? "panel_waste" : y == 1 && z == 27 ? "hazard" : y == 2 && z == 27 && x > -24 && x < -21 ? "screen_waste" : z == 28 && x > -24 && x < -21 && y == 1 ? "rubber" : "greeble");
        for (int z = 29; z <= 44; z++) for (int x = -23; x <= -22; x++) v.put(x, z, "conveyor[facing=south]");
        for (int z : new int[]{35, 39}) for (int y = 0; y < 7; y++) for (int x : new int[]{-24, -21}) v.put(x, F + y, z, y % 3 == 1 ? "hazard" : "titanium_panel");
        for (int z = 35; z <= 39; z++) for (int x = -24; x <= -21; x++) v.put(x, F + 7, z, x == -24 || x == -21 ? "panel_waste" : "greeble");
        for (int z = 36; z <= 38; z++) for (int y = 5; y < 7; y++) { v.put(-24, F + y, z, "panel_waste"); v.put(-21, F + y, z, "panel_waste"); }
        for (int y = 8; y < 11; y++) for (int z = 36; z <= 38; z += 2) for (int x = -23; x <= -22; x++) v.put(x, F + y, z, y == 9 ? "greeble" : "titanium_rib"); v.put(-23, F + 8, 37, "lamp_warm");
        v.machine(-23, F + 6, 37, "crusher", "west"); v.hazard("crusher", Hazard.Kind.CRUSHER, new double[]{-23, F + .8, 36, -21, F + 3, 39}, new double[]{-.45, .1, 0}, 140, 40, 46, 0, 24);
        for (int z = 45; z <= 48; z++) for (int x = -24; x <= -21; x++) for (int y = 0; y < 5; y++) { boolean in = x > -24 && x < -21 && y < 3 && z < 47; if (in) { if (y == 0) v.put(x, F, z, "hotplate"); } else v.put(x, F + y, z, y == 4 ? "panel_waste" : y == 3 ? "hazard" : z == 46 && y > 0 ? "strip_engineering[axis=z]" : z == 48 && y == 1 && x > -24 && x < -21 ? "strip_engineering[axis=x]" : y == 0 ? "titanium" : "titanium_rib"); }
        for (int[] f : new int[][]{{-23, 46}, {-22, 47}, {-23, 47}}) v.up(f[0], F + 5, f[1], f[1] == 46 ? "pipe_waste" : f[0] == -22 ? "pipe_alu" : "titanium_rib");
        v.machine(-23, F + 1, 46, "fire", "west"); v.hazard("incinerator", Hazard.Kind.INCINERATOR, new double[]{-23, F, 45, -21, F + 3, 47}, new double[]{0, .2, -.5}, 160, 40, 60, 70, 7);
        // ---- scrap pit with the claw above it
        for (int x = -19; x <= -15; x++) for (int z = 28; z <= 32; z++) { v.set(x, F - 1, z, null); v.set(x, F - 2, z, "titanium_tile"); }
        String[] junk = {"greeble", "crate", "container_rust_b", "hull_dark", "tank_cap", "container_teal_b", "titanium_panel", "alu_panel"};
        for (int x = -19; x <= -15; x++) for (int z = 28; z <= 32; z++) { double e = Math.hypot(x + 16.2, z - 29.8); int h = e < 1 ? 3 : e < 1.9 ? 2 : e < 3 ? 1 : 0; for (int y = 0; y < h; y++) v.set(x, F - 1 + y, z, junk[Math.floorMod(x * 5 + z * 3 + y * 7, 8)]); if (h == 0 && v.rnd.nextInt(3) == 0) v.set(x, F - 1, z, "barrel"); }
        v.weapon(-15, F, 32); v.prop(-18, F, 30); v.prop(-15, F + 1, 31);
        for (int x = -24; x <= -15; x++) v.put(x, F + 11 - (v.free(x, F + 11, 30) ? 0 : 1), 30, x % 3 == 0 ? "hazard" : "titanium_rib[axis=x]"); v.set(-19, F + 10, 30, "machine[facing=south,kind=" + Meshes.index("claw") + "]");
        // ---- overpass between crusher and furnace
        v.walkway(-26, 41, -19, 44, "catwalk"); v.flight(-27, 43, "west", 2, "titanium", "wall_waste"); v.flight(-20, 45, "south", 2, "titanium", "wall_waste");
        for (int[] c : new int[][]{{-25, 44}, {-19, 41}, {-24, 41}, {-21, 41}}) for (int y = 0; y < 5; y++) if (c[0] == -25 || c[0] == -19) v.put(c[0], F + y, c[1], y == 0 ? "titanium" : y == 3 ? "strip_waste" : "titanium_panel"); else v.put(c[0], F + y, c[1], "titanium_rib");
        // ---- control booth
        for (int x = -34; x <= -31; x++) for (int z = 24; z <= 27; z++) { boolean e = x == -31, s = z == 27; v.put(x, F + 4, z, e || s ? "hazard" : x == -33 && z == 25 ? "lamp_warm" : "titanium_panel"); if (!e && !s || s && x < -32) continue; for (int y = 0; y < 4; y++) v.put(x, F + y, z, y == 0 ? "panel_waste" : e && s ? "titanium_panel" : y == 3 ? "titanium" : "glass_clear"); }
        // ---- tasks
        v.task("09/bin1", -26, 29, "west"); v.task("09/bin2", -26, 34, "west"); v.task("09/bin3", -34, 47, "east"); v.task("09/lever", -16, 41, "west"); v.task("09/intake", -34, 35, "east"); v.area(14, -24, 51);
        v.put(-32, 24, "console_waste[facing=west]"); v.put(-32, 25, "console_waste[facing=west]"); v.put(-34, 24, "rack_waste[facing=east]"); v.put(-34, F + 1, 24, "rack_waste[facing=east]"); v.put(-33, 24, "drawers[facing=south]"); v.weapon(-33, F + 1, 24); v.put(-34, 25, "stool"); v.put(-34, F + 2, 24, "lantern");
        // sorting station between the bins, facing the belt
        for (int z = 31; z <= 33; z++) { v.put(-25, z, z == 32 ? "counter_waste[facing=west]" : "titanium_panel"); v.put(-25, F + 1, z, z == 32 ? "monitor_waste[facing=west]" : "strip_waste"); if (z != 32) v.put(-25, F + 2, z, "titanium_panel"); } v.put(-26, 32, "counter_waste[facing=west]"); v.prop(-26, F + 1, 32); v.put(-26, 31, "barrel"); v.put(-26, 33, "crate"); v.weapon(-26, F + 1, 33);
        v.put(-25, F + 3, 32, "titanium_slab"); v.put(-25, F + 3, 31, "titanium_slab"); v.put(-25, F + 3, 33, "titanium_slab"); v.put(-25, F + 2, 32, "screen_waste"); v.put(-25, 28, "barrel"); v.put(-25, 27, "crate"); v.put(-25, F + 1, 27, "barrel"); v.put(-26, 27, "crate"); v.prop(-26, F + 1, 27);
        v.put(-25, 37, "locker_low[facing=west]"); v.prop(-25, F + 1, 37); v.put(-25, 38, "drawers[facing=west]"); v.prop(-25, F + 1, 38);
        // intake chute on the west wall
        for (int z = 34; z <= 37; z++) { v.put(-34, F + 3, z, z == 34 || z == 37 ? "titanium_panel" : "hazard"); v.put(-34, F + 4, z, "greeble"); } v.put(-34, F + 5, 35, "pipe_waste"); v.put(-34, F + 5, 36, "pipe_waste"); for (int z = 37; z <= 50; z++) v.put(-34, F + 5, z, "pipe_waste");
        v.put(-34, 34, "titanium_panel"); v.put(-34, F + 1, 34, "strip_waste"); v.put(-34, F + 2, 34, "titanium_panel"); v.put(-34, 37, "titanium_panel"); v.put(-34, F + 1, 37, "strip_waste"); v.put(-34, F + 2, 37, "titanium_panel"); v.put(-34, 38, "crate"); v.put(-33, 38, "barrel"); v.put(-32, 38, "crate"); v.prop(-32, F + 1, 38); v.put(-34, F + 1, 38, "crate");
        tanks(v); bales(v); recycling(v);
        v.rails("rail_metal");
        v.floors((x, z) -> (x == -24 || x == -21) && z > 28 && z < 45 ? "hazard" : (x == -20 && z > 27 && z < 34) || z == 33 && x > -20 && x < -14 ? "hazard" : x == -28 && z > 26 && z < 39 && z % 3 == 0 ? "inlay_waste" : x == -18 && z > 33 && z < 50 && z % 3 == 1 ? "inlay_waste" : z == 53 && x < -20 && x % 3 == 0 ? "inlay_waste" : (x * 3 + z & 7) == 0 ? "floor2_waste" : (x * 5 + z * 3) % 17 == 0 ? "titanium_tile" : null);
        for (int z = 26; z <= 54; z++) { if (v.free(-32, F + 9, z)) v.set(-32, F + 9, z, z % 8 == 0 ? "greeble" : "pipe_waste"); if (v.free(-33, F + 10, z)) v.set(-33, F + 10, z, "pipe_alu"); if (z > 32 && z < 47 && v.free(-16, F + 9, z)) v.set(-16, F + 9, z, z % 7 == 0 ? "greeble" : "pipe_waste"); }
        for (int x = -25; x <= -16; x++) if (v.free(x, F + 10, 40)) v.set(x, F + 10, 40, "pipe_alu"); v.banner(-34, F + 8, 33); v.banner(-15, F + 9, 40); v.banner(-20, F + 7, 24);
        for (int[] p : new int[][]{{-18, 38}, {-20, 25}, {-22, 33}, {-23, 54}, {-32, 45}}) { int y = F + 8; if (v.get(p[0], y, p[1]) != null) continue; v.set(p[0], y, p[1], "lamp_warm"); for (int k = y + 1; k < F + 12 && v.free(p[0], k, p[1]); k++) v.set(p[0], k, p[1], "rod"); }
    }
    /** Sludge treatment along the south wall: tanks of different height, joined by pipes, and an open vat. */
    private static void tanks(View v) {
        int[][] t = {{-34, 54, 6}, {-31, 54, 4}, {-26, 54, 5}};
        for (int[] q : t) { for (int x = q[0]; x < q[0] + 2; x++) for (int z = q[1]; z < q[1] + 2; z++) { v.put(x, z, "tank_cap"); for (int y = 1; y <= q[2]; y++) v.put(x, F + y, z, "tank_waste"); v.put(x, F + q[2] + 1, z, "tank_top"); } v.up(q[0] + 1, F + q[2] + 2, q[1] + 1, "pipe_waste"); }
        for (int x = -32; x <= -27; x++) if (v.free(x, F, 55)) { v.put(x, 55, "greeble"); v.put(x, F + 1, 55, "pipe_waste"); if (x > -30) v.put(x, F + 3, 55, "pipe_alu"); } v.put(-28, 54, "console_waste[facing=north]"); v.put(-29, 54, "crate"); v.prop(-29, F + 1, 54); v.put(-27, 54, "barrel");
        v.put(-34, 53, "locker[facing=east]"); v.put(-34, F + 1, 53, "locker[facing=east]"); v.put(-34, 52, "shelf_dark[facing=east]"); v.weapon(-33.9, F + .1, 52); v.prop(-33.9, F + .57, 52); v.shelf(-34, F + 1, 52, "east", false); v.put(-34, 51, "drawers[facing=east]"); v.prop(-34, F + 1, 51); v.put(-34, 50, "barrel"); v.put(-34, 49, "crate"); v.weapon(-34, F + 1, 49);
        v.put(-31, 51, "crate"); v.put(-31, 52, "barrel"); v.put(-31, F + 1, 51, "tank_cap"); v.prop(-31, F + 1, 52);
        // open vat
        for (int x = -24; x <= -22; x++) for (int z = 54; z <= 55; z++) if (Frame.zone(x, z) != null) { v.put(x, z, z == 54 || x == -24 ? "titanium_panel" : "glass_waste"); } v.put(-23, F + 1, 54, "rail_metal"); v.put(-22, F + 1, 54, "rail_metal"); v.put(-24, F + 1, 54, "lantern");
        v.put(-21, 49, "barrel"); v.put(-21, 50, "crate"); v.prop(-21, F + 1, 50); v.put(-24, 49, "crate"); v.put(-23, 49, "crate"); v.put(-23, F + 1, 49, "crate"); v.put(-22, 49, "barrel"); v.weapon(-24, F + 1, 49);
        v.put(-32, 45, "crate"); v.put(-31, 45, "barrel"); v.put(-30, 45, "crate"); v.put(-30, F + 1, 45, "crate"); v.prop(-32, F + 1, 45); v.put(-34, 45, "barrel"); v.put(-34, 46, "titanium_panel"); v.put(-34, F + 1, 46, "strip_waste"); v.put(-34, F + 2, 46, "titanium_slab");
    }
    /** Pressed bales waiting for the shuttle, stacked along the east wall. */
    private static void bales(View v) {
        String[] c = {"greeble", "container_rust_t", "hull_dark", "container_teal_b", "container_white_b"};
        for (int[] q : new int[][]{{-15, 40, 3}, {-15, 43, 2}, {-15, 44, 3}, {-16, 44, 2}, {-15, 45, 3}, {-16, 45, 1}, {-15, 46, 2}, {-16, 46, 2}, {-16, 47, 1}, {-15, 47, 1}, {-17, 49, 2}, {-17, 48, 1}, {-18, 50, 1}}) if (Frame.zone(q[0], q[1]) != null) for (int y = 0; y < q[2]; y++) v.put(q[0], F + y, q[1], c[Math.floorMod(q[0] * 3 + q[1] + y * 2, 5)]);
        v.prop(-16, F + 1, 45); v.weapon(-16, F + 1, 47); v.prop(-17, F + 1, 48); v.prop(-18, F + 1, 50); v.put(-15, 39, "locker[facing=west]"); v.put(-15, F + 1, 39, "locker[facing=west]"); v.put(-16, 39, "locker_low[facing=west]"); v.prop(-16, F + 1, 39); v.put(-15, 33, "crate"); v.put(-15, F + 1, 33, "barrel"); v.put(-16, 33, "rack_waste[facing=south]");
        v.put(-20, 24, "crate"); v.put(-19, 24, "barrel"); v.put(-18, 24, "crate"); v.put(-18, F + 1, 24, "crate"); v.put(-18, 25, "drawers[facing=west]"); v.weapon(-18, F + 1, 25); v.prop(-20, F + 1, 24); v.shelf(-20, F, 39, "north", true); v.shelf(-19, F, 39, "north", false); v.put(-20, 40, "titanium_panel"); v.put(-19, 40, "titanium_panel"); v.put(-20, F + 1, 40, "strip_waste[axis=x]"); v.put(-19, F + 1, 40, "strip_waste[axis=x]");
        v.put(-22, UP, 41, "bench[facing=south]"); v.put(-23, UP, 41, "bench[facing=south]"); v.put(-20, UP, 41, "console_waste[facing=south]"); v.put(-25, UP, 41, "crate"); v.prop(-25, UP + 1, 41);
    }
    /** Colour coded skips in the sorting hall and the settling vat behind the stair. */
    private static void recycling(View v) {
        for (int z = 28; z <= 32; z++) { if (z == 30) continue; String c = z < 30 ? "teal" : "rust"; for (int x = -31; x <= -30; x++) { v.put(x, z, "container_" + c + "_b"); if ((x + z) % 3 != 0) v.put(x, F + 1, z, (x + z & 1) == 0 ? "greeble" : c.equals("teal") ? "alu_panel" : "crate"); } }
        for (int x = -31; x <= -30; x++) for (int y = 0; y < 4; y++) v.put(x, F + y, 30, y == 0 ? "titanium" : y == 3 ? "panel_waste" : x == -31 ? "screen_waste" : "strip_waste"); v.prop(-30, F + (v.get(-30, F + 1, 32) == null ? 1 : 2), 32); v.put(-31, 33, "barrel"); v.prop(-31, F + 1, 33);
        for (int x = -29; x <= -28; x++) for (int z = 46; z <= 47; z++) v.set(x, F - 1, z, "inlay_waste"); v.set(-23, F - 1, 55, "inlay_waste"); v.set(-22, F - 1, 55, "inlay_waste");
        for (int x = -30; x <= -27; x++) for (int z = 46; z <= 47; z++) v.put(x, z, x == -30 || x == -27 ? "titanium_panel" : "glass_waste"); v.put(-30, F + 1, 46, "greeble"); v.put(-27, F + 1, 46, "greeble"); for (int x = -29; x <= -28; x++) v.put(x, F + 1, 46, "pipe_waste"); v.put(-30, F + 1, 47, "lantern"); v.put(-27, 45, "tank_cap"); v.put(-27, F + 1, 45, "tank_waste"); v.put(-27, F + 2, 45, "tank_top"); v.put(-28, 45, "locker_low[facing=north]"); v.prop(-27, F + 1, 47);
    }
}

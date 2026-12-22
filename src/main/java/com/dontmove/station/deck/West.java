package com.dontmove.station.deck;

import com.dontmove.core.Room;

/** Hydroponics, Cargo and Waste. */
final class West {
    private static final int F = View.F, UP = View.UP;
    private static final double[] NONE = {0, 0, 0};
    private West() {}
    static void build(Deck d) {
        hydro(new View(d, Room.HYDROPONICS, "dressing"));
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
            for (int y = 0; y < 5; y++) if (!door || y > 2) v.set(x, F + y, z, y == 4 ? "alu" : door ? "strip_hydro[axis=" + (w ? "z" : "x") + "]" : post ? "alu" : y == 0 ? "ivory_panel" : "glass_clear");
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
        v.put(-54, 2, "planter_ivory"); v.put(-54, F + 1, 2, "flower_violet"); v.put(-54, 3, "drawers[facing=west]"); v.prop(-54, F + 1, 3);
        for (int z = -25; z <= 2; z++) { if (z > -19 && z < -10 || z == -23 || z == -4 || z == 1) continue; int top = F + 9 + v.rnd.nextInt(3), n = 2 + v.rnd.nextInt(4); for (int k = 0; k < n; k++) if (v.get(-45, top - k, z) == null) v.set(-45, top - k, z, k == n - 1 ? "vine_low" : k > 0 && v.rnd.nextInt(3) == 0 ? "leaves_green" : "vine"); }
        v.banner(-45, F + 7, -11); v.banner(-52, F + 7, 3); v.onWall(-45, F + 5, -19, "sconce"); 
        v.prop(-50, F + 1, -9.5); v.prop(-60, F + 1, -8);
    }
}

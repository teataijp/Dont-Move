package com.dontmove.station.deck;

/**
 * Communications: a listening hall with a signal organ under the bow windows, the transmitter mast on its island where two
 * vistas cross, the archive with its twin stairs around a monolith of memory, and a broadcast theatre whose stage is the
 * calibration pad.
 */
final class PrimeBowComms {
    private static final int F = View.F, UP = View.UP, C = F + 18, PX = 58, PZ = -45;
    private static View v;
    private PrimeBowComms() {}

    static void build(View view) {
        v = view; PrimeBow.noBeams(v);
        // ducts cased as beams, on piers
        PrimeBow.casing(v, 40, -62, 63, -62, "panel_comms", 5); PrimeBow.casing(v, 40, -56, 63, -56, "panel_comms", 5); PrimeBow.casing(v, 63, -61, 63, -57, "panel_comms", 5);
        PrimeBow.casing(v, 46, -55, 46, -39, "panel_comms", 5); PrimeBow.casing(v, 52, -55, 52, -39, "panel_comms", 5);
        PrimeBow.casing(v, 53, -53, 74, -53, "panel_comms", 5); PrimeBow.casing(v, 53, -47, 67, -47, "panel_comms", 5); PrimeBow.casing(v, 68, -47, 68, -39, "panel_comms", 5); PrimeBow.casing(v, 74, -52, 74, -39, "panel_comms", 5);
        for (int[] p : new int[][]{{44, -63}, {53, -63}, {62, -63}, {45, -56}, {52, -56}, {62, -56}, {52, -47}, {63, -48}}) PrimeBow.pier(v, p[0], p[1], 18, "alu_panel");
        calibration(); mast(); organ(); archive(); theatre(); desks();
        PrimeBow.niches(v); v.rails("rail_glass");
        ceiling(); floor();
    }

    // ---- the pad on its stage and the thick wall behind it; the geometry between pad, monitor and reader is fixed
    private static void calibration() {
        for (int x = 0; x < 3; x++) for (int z = 0; z < 3; z++) {
            String s = x == 1 && z == 1 ? "pad_centre" : x == 1 ? "pad_arrow[facing=" + (z == 0 ? "north" : "south") + "]" : z == 1 ? "pad_arrow[facing=" + (x == 0 ? "west" : "east") + "]" : "pad_corner[facing=" + (z == 0 ? (x == 0 ? "north" : "east") : x == 0 ? "west" : "south") + "]";
            v.put(PX - 1 + x, PZ - 1 + z, s);
        }
        v.reserve2(PX - 2, PZ - 2, PX + 2, PZ + 2);
        for (int x = PX - 2; x <= PX + 2; x++) for (int z = PZ - 2; z <= PZ + 2; z++) if (Math.abs(x - PX) == 2 || Math.abs(z - PZ) == 2) v.floor(x, z, (x + z) % 2 == 0 ? "inlay_comms" : "floor2_comms");
        v.d.tasks.add(v.mark("task/16/pad", PX, F + 1, PZ, "south"));
        for (int x = PX - 4; x <= PX + 4; x++) for (int z = PZ - 6; z <= PZ - 4; z++) {
            boolean edge = x == PX - 4 || x == PX + 4, south = z == PZ - 4, north = z == PZ - 6; int a = Math.abs(x - PX);
            for (int y = 0; y < 11 && v.free(x, F + y, z); y++)
                v.put(x, F + y, z, y == 0 ? "titanium" : y == 7 || y == 10 ? "titanium_rib[axis=x]" : y > 7 ? (a % 2 == 0 ? "panel_comms" : "wall_comms") : edge ? (y < 5 ? "strip_comms" : "panel_comms") : y == 6 ? "panel_comms"
                        : north && y >= 2 && y <= 5 && a < 3 ? "titanium" : south && a == 3 ? "strip_comms" : south && a == 2 && y > 1 && y < 6 ? "screen_comms" : south && a == 0 && y > 1 && y < 6 ? "greeble" : "panel_comms");
        }
        for (int x = PX - 3; x <= PX + 3; x++) { v.put(x, F + 6, PZ - 7, "neon_comms[facing=north,half=bottom]"); v.put(x, F + 7, PZ - 3, "neon_comms[facing=south,half=bottom]"); }
        v.reserve(PX - 2, PZ - 11, PX + 2, PZ - 7);
        v.d.tasks.add(v.mark("task/16/monitor", PX, F, PZ - 7.5, "north")); v.d.tasks.add(v.mark("task/16/reader", PX, F, PZ - 10.5, "north"));
        for (int x = PX - 1; x <= PX + 1; x++) for (int z = PZ - 11; z <= PZ - 10; z++) v.floor(x, z, "floor2_comms");
    }

    // ---- transmitter on a stepped island at the crossing of the west and the south vista
    private static void mast() {
        v.area(14, 66, -65);
        for (int x = 66; x <= 74; x++) for (int z = -63; z <= -55; z++) {
            double r = Math.hypot(x - 70, z + 59); int h = r < 1.6 ? 3 : r < 2.4 ? 2 : r < 3.7 ? 1 : 0;
            for (int y = 0; y < h; y++) v.put(x, F + y, z, y < h - 1 ? "panel_comms" : h == 1 ? (x == 70 || z == -59 ? "inlay_comms" : "titanium_tile") : h == 2 ? "alu_panel" : "titanium_panel");
        }
        v.machine(70, F + 8, -59, "mast");
        for (int[] c : new int[][]{{68, -61}, {72, -61}, {68, -57}, {72, -57}}) { v.put(c[0], F + 1, c[1], "planter_titanium"); v.put(c[0], F + 2, c[1], c[0] == 68 ? "leaves_deep" : "leaves_violet"); }
        // halo and guy lines under the ceiling
        for (int x = 64; x <= 75; x++) for (int z = -65; z <= -53; z++) {
            double r = Math.hypot(x - 70, z + 59); if (r >= 4.6 && r < 5.6 && Frame.zone(x, z) != null) { v.put(x, C - 3, z, "titanium_rib"); if (v.free(x, C - 4, z)) v.put(x, C - 4, z, "strip_comms"); if ((x + z & 3) == 0 && x < 75) for (int y = C - 2; y < C; y++) v.put(x, y, z, "rod"); }
        }
        v.task("08/dials", 74, -47, "west"); v.divider(73, -44, 74, -44);
        for (int z = -51; z <= -49; z++) { v.put(75, z, "rack_comms[facing=west]"); v.put(75, F + 1, z, z == -50 ? "screen_comms" : "rack_comms[facing=west]"); v.put(75, F + 2, z, "titanium_panel"); }
        v.put(75, -43, "counter_comms[facing=west]"); v.prop(75, F + 1, -43); v.put(75, -42, "counter_comms[facing=west]"); v.put(75, F + 1, -42, "monitor_comms[facing=west]"); v.shelf(75, F, -41, "west", true); v.shelf(75, F + 1, -41, "west", false); v.pot(75, -44, "leaves_magenta"); v.put(74, -42, "stool_dark");
        v.sofa(75, -57, 75, -55, "west"); v.pot(75, -54, "leaves_violet"); v.drawers(75, -60, "west", true);
        v.put(64, -55, "bench[facing=east]"); v.put(64, -54, "bench[facing=east]"); 
    }

    // ---- listening hall: signal organ, aurora, wave wall, dish, listening posts
    private static void organ() {
        for (int x = 42; x <= 56; x++) {
            int a = Math.abs(x - 49), h = a < 3 ? 4 : 5 + (a - 3) * 2 + (a == 7 ? -3 : 0);
            v.put(x, -70, "titanium"); for (int y = 1; y < h; y++) v.put(x, F + y, -70, y == 1 ? "panel_comms" : y == h - 1 ? "titanium_rib" : a % 2 == 1 ? (y > h - 4 ? "strip_comms" : "titanium_rib") : "alu");
        }
        for (int x = 46; x <= 52; x++) v.put(x, -69, x == 46 || x == 52 ? "titanium_panel" : "panel_comms"); v.put(46, F + 1, -69, "lantern"); v.put(52, F + 1, -69, "lantern");
        v.machine(49, F + 2, -69, "wave"); v.machine(49, F + 11, -67, "aurora");
        // the player's console and two banks of listening posts
        for (int x = 48; x <= 50; x++) v.put(x, -66, "console_comms[facing=south]"); v.put(47, -66, "titanium_panel"); v.put(51, -66, "titanium_panel"); PrimeBow.top(v, 47, F + 1, -66, "titanium_slab", .5, true); v.prop(51, F + 1, -66); v.put(49, -65, "stool_dark"); v.prop(48, F + .72, -66);
        for (int x : new int[]{43, 45, 53, 55}) { v.put(x, -67, "console_comms[facing=south]"); v.put(x, -66, "chair[facing=north]"); v.put(x + (x < 49 ? 1 : -1), -67, "planter_titanium"); v.put(x + (x < 49 ? 1 : -1), F + 1, -67, "fern"); v.prop(x, F + .72, -67); }
        // dish on its podium, screen task beside it
        for (int x = 59; x <= 63; x++) for (int z = -69; z <= -66; z++) if (Frame.zone(x, z) != null) v.put(x, z, z == -66 ? "wall_comms_stairs[facing=north]" : x == 59 || x == 63 ? "titanium_panel" : "titanium_tile");
        v.put(61, F + 1, -68, "greeble"); v.machine(61, F + 4, -68, "dish"); v.put(59, F + 1, -69, "lantern"); v.put(63, F + 1, -69, "lantern"); PrimeBow.top(v, 63, F + 1, -67, "titanium_slab", .5, false);
        v.task("08/screen", 57, -69, "south");
        // record corner by the west door
        for (int z = -69; z <= -66; z++) { v.put(40, z, "bookcase[facing=east]"); v.put(40, F + 1, z, z == -68 ? "monitor_comms[facing=east]" : "bookcase[facing=east]"); } v.prop(40, F + 2, -69); v.prop(40, F + 2, -66); v.pot(41, -70, "leaves_magenta"); v.sofa(40, -64, 40, -63, "east"); v.put(42, -64, "table_low"); v.prop(42, F + .5, -64); v.drawers(40, -65, "east", true);
    }

    // ---- archive: monolith between twin stairs, loft over the receiver cellar
    private static void archive() {
        v.walkway(40, -46, 46, -39, "wood_dark"); for (int x = 40; x <= 46; x++) v.set(x, UP - 1, -46, "titanium_rib[axis=x]"); for (int z = -46; z <= -39; z++) v.set(46, UP - 1, z, "titanium_rib[axis=z]");
        v.flight(44, -47, "north", 2, "wall_comms", "panel_comms"); v.flight(40, -47, "north", 2, "wall_comms", "panel_comms");
        for (int x = 42; x <= 43; x++) for (int z = -52; z <= -47; z++) for (int y = 0; y < 16; y++) {
            boolean end = z == -52 || z == -47; String f = z == -52 ? "north" : z == -47 ? "south" : x == 42 ? "west" : "east";
            v.put(x, F + y, z, y == 0 ? "titanium" : y == 15 ? "titanium_panel" : y % 5 == 4 ? "inlay_comms" : end && x == 42 ? "strip_comms" : end || PrimeBow.hash(z * 3 + x, y) % 4 > 0 ? "rack_comms[facing=" + f + "]" : "screen_comms");
        }
        for (int x = 42; x <= 43; x++) for (int y = F + 16; y < C; y++) v.put(x, y, -50, "titanium_rib");
        // reception at the foot of the monolith
        v.put(42, -53, "counter_comms[facing=north]"); v.put(43, -53, "counter_comms[facing=north]"); v.weapon(42, F + 1, -53); v.put(43, F + 1, -53, "monitor_comms[facing=north]");
        // cellar: receiver behind the rack wall
        v.task("08/receiver", 42, -42, "east");
        for (int z = -45; z <= -39; z++) for (int y = 0; y < 5; y++) { if (z == -43 || z == -42 || z == -41 && false) { if (y == 4) v.put(46, F + y, z, "panel_comms"); continue; } v.put(46, F + y, z, y == 0 ? "titanium" : z == -44 || z == -41 ? "strip_comms" : y == 4 ? "panel_comms" : "glass_frost"); }
        for (int z = -44; z <= -39; z++) { v.put(40, z, "rack_comms[facing=east]"); v.put(40, F + 1, z, z % 3 == 0 ? "screen_comms" : "rack_comms[facing=east]"); v.put(40, F + 2, z, "titanium_panel"); }
        v.drawers(42, -39, "north", true); v.put(43, -39, "crate"); v.put(43, F + 1, -39, "crate"); v.prop(43, F + 2, -39); v.shelf(44, F, -39, "north", false); v.put(45, -39, "barrel"); for (int x = 41; x <= 45; x++) v.set(x, UP - 2, -44, "pipe_alu"); v.set(43, UP - 2, -41, "lightline"); v.set(43, UP - 2, -42, "lightline");
        // loft: stacks up to the ceiling on the wall piers, reading table
        for (int z = -43; z <= -42; z++) for (int y = 0; y < 9; y++) v.put(40, UP + y, z, y % 4 == 3 ? "inlay_comms" : "bookcase[facing=east]");
        for (int x = 40; x <= 45; x++) for (int y = 0; y < (x == 43 || x == 44 ? 9 : 2); y++) v.put(x, UP + y, -39, y % 4 == 3 ? "inlay_comms" : x % 2 == 0 ? "rack_comms[facing=north]" : "bookcase[facing=north]"); v.prop(41, UP + 2, -39);
        PrimeBow.top(v, 43, UP, -42, "table_wood", 1, false); PrimeBow.top(v, 43, UP, -43, "table_wood", 1, false); v.put(43, UP + 1, -42, "lantern"); for (int x = 42; x <= 44; x++) for (int z = -44; z <= -41; z++) if (v.free(x, UP, z)) v.set(x, UP, z, "rug_comms"); PrimeBow.top(v, 46, UP, -41, "console_comms[facing=west]", .72, false); PrimeBow.top(v, 46, UP, -42, "console_comms[facing=west]", .72, false); v.put(46, UP, -40, "planter_titanium"); v.put(46, UP + 1, -40, "leaves_magenta"); v.put(43, UP, -45, "bench[facing=north]"); v.put(42, UP, -45, "bench[facing=north]"); v.set(42, UP, -42, null); v.put(42, UP, -42, "chair[facing=east]"); v.set(44, UP, -43, null); v.put(44, UP, -43, "chair[facing=west]"); PrimeBow.top(v, 40, UP, -44, "drawers[facing=east]", 1, true); PrimeBow.top(v, 40, UP, -41, "locker_low[facing=east]", 1, false);
    }

    // ---- broadcast theatre: two banks of seats, speaker towers, light rig and the great screen over the stage
    private static void theatre() {
        for (int x = 53; x <= 63; x++) { v.put(x, -40, x == 58 ? "wall_comms_stairs[facing=south]" : "panel_comms"); v.put(x, -39, "panel_comms"); if (x != 58) v.put(x, F + 1, -39, "sofa_comms" + (x == 53 || x == 57 || x == 59 || x == 63 ? "_arm" : "") + "[facing=north]"); }
        v.sofa(53, -41, 56, -41, "north"); v.sofa(60, -41, 63, -41, "north"); PrimeBow.top(v, 58, F + 1, -39, "drawers[facing=north]", 1, true);
        for (int z = -45; z <= -44; z++) for (int y = 0; y < 6; y++) { v.put(53, F + y, z, y == 0 ? "titanium" : y == 5 ? "titanium_panel" : y == 3 ? "strip_comms[axis=z]" : "greeble"); v.put(63, F + y, z, y == 0 ? "titanium" : y == 5 ? "titanium_panel" : y == 3 ? "strip_comms[axis=z]" : "greeble"); }
        for (int x = 54; x <= 62; x++) for (int y = F + 13; y < C - 1; y++) v.put(x, y, -47, x == 54 || x == 62 || y == F + 13 || y == C - 2 ? "titanium_panel" : "screen_comms");
        for (int x = 53; x <= 63; x++) for (int z = -45; z <= -40; z++) if (x == 53 || x == 63 || z == -45 || z == -40) { v.put(x, F + 13, z, "titanium_rib[axis=" + (z == -45 || z == -40 ? "x" : "z") + "]"); if ((x == 53 || x == 63) && (z == -45 || z == -40)) for (int y = F + 14; y < C; y++) v.put(x, y, z, "rod"); if (x % 3 == 0 && x != 63 && (z == -45 || z == -40)) v.put(x, F + 12, z, "lamp_cool"); }
        // call booths back to back with the theatre: a line home
        for (int z = -46; z <= -40; z += 2) { for (int x = 65; x <= 66; x++) { v.put(x, z, "titanium_panel"); for (int y = 1; y < 3; y++) v.put(x, F + y, z, x == 66 ? "partition" : "strip_comms"); v.put(x, F + 3, z, "titanium_panel"); } }
        for (int z = -45; z <= -41; z += 2) { v.put(65, z, "counter_comms[facing=east]"); v.put(65, F + 1, z, "monitor_comms[facing=east]"); v.put(65, F + 2, z, "panel_comms"); v.put(66, z, "stool_dark"); v.put(65, F + 3, z, "lamp_cool"); v.put(66, F + 3, z, "lamp_cool"); }
        for (int z = -46; z <= -40; z++) { v.put(65, F + 4, z, "planter_titanium"); v.put(65, F + 5, z, z % 3 == 0 ? "leaves_magenta" : "leaves_deep"); }
    }
    private static void desks() {
        // despatch desk between the hall and the reader
        for (int x = 53; x <= 54; x++) { v.put(x, -54, "counter_comms[facing=west]"); } v.prop(53, F + 1, -54); v.put(54, F + 1, -54, "lantern"); v.put(62, -53, "rack_comms[facing=west]"); v.put(62, F + 1, -53, "rack_comms[facing=west]"); PrimeBow.top(v, 62, F + 2, -53, "titanium_slab", .5, false);
        v.shelf(54, F, -53, "north", true); 
        v.shelf(54, F + 1, -53, "north", false); v.drawers(61, -53, "north", false); v.drawers(64, -53, "north", true); v.pot(52, -42, "leaves_magenta"); v.pot(52, -41, "leaves_deep"); v.pot(46, -54, "leaves_violet");
    }
    private static void ceiling() {
        v.ceiling(C, (x, z) -> { int a = Math.floorMod(x - 1, 6), b = Math.floorMod(z, 6); return a == 0 || b == 0 ? "titanium_tile" : (a == 3 || a == 4) && (b == 3 || b == 2) ? "lamp_cool" : a == 1 || a == 5 || b == 1 || b == 5 ? "alu_panel" : "inlay_comms"; });
        v.cells((x, z) -> { int a = Math.floorMod(x - 1, 6), b = Math.floorMod(z, 6); if ((a == 0 || b == 0) && v.free(x, C - 1, z)) v.set(x, C - 1, z, "titanium_rib[axis=" + (a == 0 ? "z" : "x") + "]"); return null; });
    }
    private static void floor() {
        v.floors((x, z) -> {
            double m = Math.hypot(x - 70, z + 59), o = Math.hypot(x - 49, z + 69);
            if (m < 6.6) return m > 5.6 ? "inlay_comms" : m > 4.6 ? "titanium_tile" : "ivory_tile"; if (z < -62 && o < 12) { int k = (int) o % 4; return k == 3 ? "inlay_comms" : k == 1 ? "ivory_tile" : "floor2_comms"; }
            if (z >= -61 && z <= -57 && x < 64) return z == -61 || z == -57 ? "titanium_tile" : z == -59 ? (x % 3 == 0 ? "inlay_comms" : "floor2_comms") : null;
            if (x >= 47 && x <= 51 && z > -57) return x == 47 || x == 51 ? "titanium_tile" : x == 49 ? (z % 3 == 0 ? "inlay_comms" : "floor2_comms") : null;
            if (x >= 69 && x <= 73 && z > -53) return x == 69 || x == 73 ? "titanium_tile" : null; return x >= 52 && x <= 64 && z > -48 ? ((x + z & 1) == 0 ? "titanium_tile" : "ivory_tile") : null;
        });
    }
}

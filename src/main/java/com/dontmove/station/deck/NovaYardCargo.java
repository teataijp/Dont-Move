package com.dontmove.station.deck;

import static com.dontmove.station.deck.NovaYard.*;

/** Cargo: one open deck under the crane and its skylight, the sorting arm in the short leg, boxes only along the walls. */
final class NovaYardCargo {
    private NovaYardCargo() {}

    static void build(View v) {
        skylight(v); crane(v); stacks(v);
        v.task("05/manifest", -22, 14, "east"); v.task("05/pad1", -22, 30, "east"); v.task("05/pad2", -15, 32, "north"); v.task("05/pad3", 5, 13, "south"); v.task("05/parcels", 18, 32, "west"); v.area(14, -1, 17);
        sorter(v); high(v);
        NovaOpen.group(v, -22, 17, "rCDr"); NovaOpen.group(v, -22, 25, "SlS"); NovaOpen.group(v, 0, 13, "CDS"); NovaOpen.group(v, 13, 33, "sSsC"); NovaOpen.group(v, 18, 22, "CDr"); NovaOpen.group(v, -14, 33, "xDx"); NovaOpen.group(v, 4, 33, "BxD");
        PrimeWest.ductTrim(v); floors(v);
    }

    // ------------------------------------------------------------------------------------------------ structure
    /** Glass over the crane lane and the Carousel. */
    private static void skylight(View v) {
        for (int x = -11; x <= 6; x++) for (int z = 14; z <= 26; z++) {
            boolean rim = x == -11 || x == 6 || z == 14 || z == 26; int c = F + 17;
            if (rim) { v.set(x, c + 1, z, "titanium_panel"); if (z == 26 || x == 6 || x == -11) v.set(x, c, z, "strip_cargo[axis=" + (z == 26 ? "x" : "z") + "]"); continue; }
            boolean beam = x == -6 || x == 1 || z == 20; v.set(x, c - 1, z, null); v.set(x, c, z, beam ? "titanium_rib[axis=" + (z == 20 ? "x" : "z") + "]" : null); v.set(x, c + 2, z, beam ? "hull_dark" : "glass_clear");
        }
    }
    private static void crane(View v) {
        for (int x = -11; x <= 6; x++) for (int z : new int[]{14, 19}) { boolean h = Math.floorMod(x, 5) == 1; v.put(x, F + 12, z, h ? "hazard" : "titanium_rib[axis=x]"); if (h) for (int y = F + 13; y < F + 17; y++) if (v.free(x, y, z)) v.set(x, y, z, "titanium_panel"); }
        for (int x : new int[]{-11, 6}) for (int z = 15; z <= 18; z++) v.put(x, F + 12, z, z == 15 || z == 18 ? "titanium_rib[axis=z]" : "hazard");
        // striker posts against the wall where the load comes to rest
        for (int z = 16; z <= 17; z++) for (int y = 5; y < 7; y++) v.put(6, F + y, z, y == 5 ? "hazard" : "greeble");
    }
    private static void stacks(View v) {
        // two on the north wall behind the crane, one tall one in the corner, one low one on the south wall
        stack(v, -10, 13, -7, 14, F, 3, 0, "west"); stack(v, -22, 32, -20, 33, F, 4, 0, "east"); stack(v, -10, 32, -6, 33, F, 2, 1, "west");
    }


    // ------------------------------------------------------------------------------------------------ sorter
    /** The ship's island turned a quarter: inbound belt on the east side, outbound on the west, both running south. */
    private static void sorter(View v) {
        for (int x : new int[]{6, 10}) {
            for (int z = 25; z <= 30; z++) v.put(x, z, "conveyor[facing=south]");
            for (int z : new int[]{24, 31}) { boolean feed = (z == 24) == (x == 10); for (int y = 0; y < (feed ? 5 : 3); y++) v.put(x, F + y, z, y == 0 ? "greeble" : y == 1 ? feed ? "panel_cargo" : "titanium_panel" : !feed ? "titanium_slab" : y == 4 ? "hazard" : "titanium_rib"); }
        }
        v.put(8, 27, "greeble"); v.machine(8, F + 1, 27, "sorter", "west");
        for (int x = 7; x <= 9; x++) { v.put(x, 24, "rail_metal"); v.put(x, 31, "rail_metal"); } v.put(8, F + 1, 24, "rail_metal"); v.put(8, F + 1, 31, "rail_metal");
    }


    // ------------------------------------------------------------------------------------------------ overhead
    private static void high(View v) {
        for (int x = -11; x <= 6; x++) air(v, x, F + 10, 13, Math.floorMod(x, 7) == 0 ? "greeble" : "pipe_alu"); for (int z = 14; z <= 33; z++) if (z > 23) { air(v, -22, F + 14, z, z % 6 == 0 ? "greeble" : "pipe_alu"); }
        for (int x = -16; x <= 19; x++) { air(v, x, F + 13, 33, Math.floorMod(x, 7) == 3 ? "greeble" : "pipe_engineering"); air(v, x, F + 14, 33, "pipe_alu"); }
        // trusses over the short leg and the avenue
        for (int x : new int[]{9, 15}) for (int z = 22; z <= 33; z++) { air(v, x, F + 14, z, "titanium_rib[axis=z]"); if (z % 3 == 0) air(v, x, F + 15, z, "titanium_panel"); }
        for (int[] p : new int[][]{{-20, 26, 11}, {-18, 30, 12}, {8, 24, 9}, {11, 32, 10}, {5, 32, 9}, {12, 24, 10}, {5, 21, 10}, {-13, 32, 9}, {17, 32, 8}, {-5, 31, 7}, {-2, 14, 10}}) lamp(v, p[0], F + p[2], p[1]);
        for (int[] q : new int[][]{{6, 21, 9}, {-22, 26, 12}, {19, 33, 9}, {9, 33, 10}}) if (v.free(q[0], F + q[2], q[1]) && v.free(q[0], F + q[2] - 1, q[1]) && v.wall(q[0], F + q[2], q[1]) != null) v.banner(q[0], F + q[2], q[1]);
    }
    private static void floors(View v) {
        v.floors((x, z) -> {
            if (String.valueOf(v.get(x, F, z)).equals("outline")) return null;
            if (x >= -10 && x <= 5 && z >= 15 && z <= 19) return z == 15 || z == 19 ? "hazard" : z == 17 && Math.floorMod(x, 3) == 0 ? "inlay_cargo" : (x + z & 3) == 0 ? "titanium_tile" : "floor2_cargo";
            // guide lines: the avenue, the canyon and a slanting one through the parcel hall
            if (x == -13 && z > 14 && z < 27 && z % 3 == 0 || z == 27 && x > -12 && x < 5 && Math.floorMod(x, 3) == 1 || x == -6 && z > 28 && Math.floorMod(z, 2) == 0 || x == 11 && z > 23 && z < 33 && z % 3 == 0) return "inlay_cargo";
            return null;
        });
        v.ceiling(F + 17, (x, z) -> x > -12 && x < 7 && z > 13 && z < 27 ? null : Math.floorMod(x + z, 9) < 1 ? "lamp_warm" : Math.floorMod(x + z, 9) == 1 ? "strip_cargo[axis=x]" : "titanium_tile");
    }
}

package com.dontmove.station.deck;

import static com.dontmove.station.deck.NovaYard.*;

/** Waste: shredder on the west wall with its pit and claw, the crusher line and the furnace in the south, and an open sorting floor. */
final class NovaYardWaste {
    private static final String[] JUNK = {"greeble", "crate", "container_rust_b", "hull_dark", "tank_cap", "container_teal_b", "titanium_panel", "alu_panel"};
    private NovaYardWaste() {}

    static void build(View v) {
        mill(v); pit(v); line(v); furnace(v);
        v.task("09/bin1", 6, 36, "south"); v.task("09/bin2", 11, 40, "west"); v.task("09/bin3", -9, 44, "east"); v.task("09/lever", 11, 49, "west"); v.task("09/intake", 1, 36, "south"); v.area(14, 5, 47);
        high(v); NovaOpen.group(v, -9, 37, "lDl"); NovaOpen.group(v, 8, 36, "SCr"); NovaOpen.group(v, 12, 43, "CDS"); NovaOpen.group(v, -4, 51, "D"); NovaOpen.group(v, 12, 38, "BxC"); PrimeWest.ductTrim(v); floors(v);
    }

    // ------------------------------------------------------------------------------------------------ mill
    /** Hopper around the foot of the screw, bunker and bearing walls of the drum. */
    private static void mill(View v) {
        for (int x = -9; x <= -5; x++) for (int z = 38; z <= 43; z++) {
            boolean ex = x == -9 || x == -5, ez = z == 38 || z == 43; if (!ex && !ez) { v.set(x, F, z, z == 42 ? JUNK[Math.floorMod(x + z * 3, 8)] : null); continue; }
            boolean post = ex && ez && !(x == -5 && z == 38); // the screw passes low over the south side
            for (int y = 0; y < (z == 43 && !ex ? 3 : 4); y++) v.put(x, F + y, z, y == 0 ? "hazard" : post ? y == 3 ? "titanium_panel" : "strip_waste" : "glass_waste");
        }
        for (int x : new int[]{-9, -5}) for (int z = 46; z <= 49; z++) if (Frame.zone(x, z) != null) for (int y = 0; y < 11; y++) { boolean mid = z == 47 || z == 48; v.put(x, F + y, z, y == 0 ? "titanium" : mid && y > 4 && y < 10 ? "glass_waste" : y == 10 ? "panel_waste" : z == 46 || z == 49 ? y % 4 == 2 ? "strip_waste" : "titanium_rib" : y == 4 ? "hazard" : "titanium_panel"); }
        for (int x = -8; x <= -6; x++) for (int z = 46; z <= 49; z++) { boolean w = z == 46 || z == 49; if (!w) { v.set(x, F, z, JUNK[Math.floorMod(x * 3 + z, 8)]); if ((x + z & 1) == 0) v.set(x, F + 1, z, JUNK[Math.floorMod(x * 5 + z, 8)]); continue; } for (int y = 0; y < 4; y++) v.put(x, F + y, z, y == 0 ? "titanium" : y == 3 ? "hazard" : "glass_waste"); }
        v.machine(-7, F + 9, 45, "shredder");
    }
    private static int heap(int x, int z) { double a = Math.hypot(x + 4.2, z - 47.4); return a < 1.2 ? 3 : a < 2.6 ? 2 : a < 3.8 ? 1 : 0; }
    private static void pit(View v) {
        for (int x = -4; x <= 0; x++) for (int z = 45; z <= 49; z++) {
            v.set(x, F - 1, z, null); v.set(x, F - 2, z, "titanium_tile"); int h = heap(x, z);
            for (int y = 0; y < h; y++) v.set(x, F - 1 + y, z, JUNK[Math.floorMod(x * 5 + z * 3 + y * 7, 8)]); if (h == 0 && v.rnd.nextInt(3) == 0) v.set(x, F - 1, z, "barrel");
        }
        v.weapon(-3, F - 1 + heap(-3, 45), 45); v.prop(-2, F - 1 + heap(-2, 48), 48); v.prop(-3, F - 1 + heap(-3, 48), 48);
        for (int z = 45; z <= 54; z++) { v.put(-2, F + 11, z, "titanium_slab[type=top]"); v.put(-2, F + 12, z, z % 3 == 0 ? "hazard" : "titanium_rib[axis=z]"); } for (int z : new int[]{45, 54}) for (int y = 13; y < 15; y++) if (v.free(-2, F + y, z)) v.put(-2, F + y, z, "titanium_rib");
        v.machine(-2, F + 10, 49, "claw", "east");
    }

    // ------------------------------------------------------------------------------------------------ the line
    private static void line(View v) {
        for (int x = -5; x <= -4; x++) for (int z = 52; z <= 53; z++) if (Frame.zone(x, z) != null) for (int y = 0; y < 5; y++) v.put(x, F + y, z, y == 4 ? "panel_waste" : y == 1 ? "hazard" : y == 2 && z == 52 ? "screen_waste" : "greeble");
        for (int x = -3; x <= 8; x++) for (int z = 52; z <= 53; z++) v.put(x, z, "conveyor[facing=east]");
        for (int x = -2; x <= 8; x++) if ((x < 3 || x > 7) && v.free(x, F, 54)) { v.put(x, 54, Math.floorMod(x, 3) == 0 ? "greeble" : "titanium_panel"); v.put(x, F + 1, 54, "pipe_waste"); }
        for (int x : new int[]{3, 7}) for (int y = 0; y < 7; y++) for (int z : new int[]{51, 54}) v.put(x, F + y, z, y % 3 == 1 ? "hazard" : "titanium_panel");
        for (int x = 3; x <= 7; x++) for (int z = 51; z <= 54; z++) v.put(x, F + 7, z, z == 51 || z == 54 ? "panel_waste" : "greeble");
        for (int x = 4; x <= 6; x++) { v.put(x, F + 5, 51, "panel_waste"); for (int y = 5; y < 7; y++) v.put(x, F + y, 54, "panel_waste"); for (int y = 0; y < 5; y++) v.put(x, F + y, 54, y == 2 ? "screen_waste" : "titanium_rib"); }
        for (int y = 8; y < 14; y++) for (int z = 52; z <= 53; z++) for (int x = 4; x <= 6; x++) v.put(x, F + y, z, x == 5 ? y < 11 ? "alu_panel" : "greeble" : y % 3 == 0 ? "hazard" : "titanium_rib");
        for (int x = 3; x <= 7; x++) for (int y = 9; y < 13; y++) v.put(x, F + y, 51, y == 9 || y == 12 ? "titanium_panel" : x == 3 || x == 7 ? "strip_waste" : "screen_waste");
        v.machine(5, F + 6, 52, "crusher", "north"); v.hazard("crusher", Hazard.Kind.CRUSHER, new double[]{4, F + .8, 52, 7, F + 3, 54}, new double[]{0, .1, -.45}, 140, 40, 46, 0, 24);
    }
    private static void furnace(View v) {
        for (int x = 9; x <= 12; x++) for (int z = 51; z <= 54; z++) for (int y = 0; y < 5; y++) { boolean in = x < 11 && z > 51 && z < 54 && y < 3; if (in) { if (y == 0) v.put(x, F, z, "hotplate"); } else v.put(x, F + y, z, y == 4 ? "panel_waste" : y == 3 ? "hazard" : x == 10 && y > 0 ? "strip_engineering[axis=x]" : x == 12 && y == 1 ? "strip_engineering[axis=z]" : y == 0 ? "titanium" : "titanium_rib"); }
        v.machine(10, F + 1, 53, "fire", "south"); v.hazard("incinerator", Hazard.Kind.INCINERATOR, new double[]{9, F, 52, 11, F + 3, 54}, new double[]{-.5, .2, 0}, 160, 40, 60, 70, 7);
        // stack with a glowing thread winding up to the roof
        double cx = 10.4, cz = 52.4;
        for (int y = 5; y < 15; y++) { double r = y < 7 ? 3.2 : y < 11 ? 2.6 : 2.1; for (int x = 7; x <= 12; x++) for (int z = 49; z <= 54; z++) {
            double e = Math.hypot(x - cx, z - cz); if (e > r || y > 5 && e < r - 1.5 || !v.free(x, F + y, z)) continue; double a = Math.atan2(z - cz, x - cx) * 3 / Math.PI; int w = Math.floorMod((int) Math.floor(a) + y, 6);
            v.put(x, F + y, z, y == 5 || y == 11 ? "hazard" : y == 6 || y == 14 ? "titanium_panel" : w == 0 ? "hotplate" : w == 1 ? "strip_engineering" : y % 2 == 0 ? "titanium_tile" : "titanium_rib");
        } }
        // casting floor before the mouth of the stack: one hot runner and cooled bars
        for (int x = 9; x <= 10; x++) v.set(x, F - 1, 50, "hotplate");
    }

    private static void high(View v) {
        for (int z = 36; z <= 51; z++) { air(v, 12, F + 11, z, z % 6 == 0 ? "greeble" : "pipe_waste"); if (z < 46) air(v, -9, F + 9, z, z % 6 == 3 ? "greeble" : "pipe_waste"); if (z < 46) air(v, -9, F + 10, z, "pipe_alu"); }
        for (int x = -8; x <= 8; x++) air(v, x, F + 12, 36, Math.floorMod(x, 6) == 0 ? "greeble" : "pipe_alu");
        // trusses, unevenly spaced
        for (int z : new int[]{38, 43, 50}) for (int x = -9; x <= 12; x++) if (Frame.zone(x, z) != null) { air(v, x, F + 14, z, "titanium_rib[axis=x]"); if (Math.floorMod(x, 4) == 0) air(v, x, F + 13, z, "titanium_panel"); }
        for (int[] p : new int[][]{{-3, 39, 9}, {7, 39, 9}, {10, 43, 9}, {6, 49, 9}, {0, 50, 9}, {-4, 51, 8}, {3, 40, 7}}) lamp(v, p[0], F + p[2], p[1]);
        for (int[] q : new int[][]{{12, 43, 9}, {-7, 36, 7}, {5, 36, 10}}) if (v.free(q[0], F + q[2], q[1]) && v.free(q[0], F + q[2] - 1, q[1]) && v.wall(q[0], F + q[2], q[1]) != null) v.banner(q[0], F + q[2], q[1]);
    }
    private static void floors(View v) {
        v.floors((x, z) -> {
            if (String.valueOf(v.get(x, F, z)).equals("outline")) return null;
            if (z == 50 && x > -5 && x < 3) return "titanium_tile"; if (x >= -5 && x <= 1 && z >= 44 && z < 50 || z == 51 && x > -4 && x < 9) return "hazard";
            if (z == 39 && x > -5 && x < 9 && Math.floorMod(x, 3) == 0 || x == 9 && z > 42 && z % 2 == 0) return "inlay_waste";
            double r = Math.hypot(x - 5, z - 47); if (r < 3.7) return r > 2.6 ? "titanium_tile" : r < 1 ? "inlay_waste" : "floor2_waste";
            return Math.floorMod(x + z, 6) == 0 ? "floor2_waste" : (x * 5 + z * 3) % 17 == 0 ? "titanium_tile" : null;
        });
        v.ceiling(F + 15, (x, z) -> Math.floorMod(x * 2 + z, 11) == 0 ? "lamp_warm" : Math.floorMod(x * 2 + z, 11) == 1 ? "inlay_waste" : "titanium_tile");
    }
}

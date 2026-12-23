package com.dontmove.station.deck;

import static com.dontmove.station.deck.NovaFan.*;

/** The Lounge of Asterion Nova: a round pit of seats under a great slow mobile, the aquarium along the courtyard, a dance floor, and open floor between them. */
final class NovaFanLounge {
    private static final int PX = -46, PZ = 12, DX = -43, DZ = 19;
    private NovaFanLounge() {}
    static void build(View v) {
        noBeams(v); pit(v); aquarium(v);
        v.task("15/filter", -37, 9, "west"); v.task("15/temperature", -37, 15, "west"); v.task("15/feeder", -35, 18, "south"); v.task("15/card", -35, 28, "north"); v.area(14, DX, DZ);
        dance(v); piano(v); NovaOpen.group(v, -28, 9, "wCDwC"); NovaOpen.group(v, -37, 26, "kSe"); NovaOpen.group(v, -46, 20, "oDo"); NovaOpen.group(v, -36, 1, "vDv"); NovaOpen.group(v, -54, 8, "SbC"); walls(v); lid(v); ground(v);
    }
    private static double pit(int x, int z) { return Math.hypot(x - PX, z - PZ); }

    /** One step down, seats all round but for two ways in. */
    private static void pit(View v) {
        for (int x = PX - 5; x <= PX + 5; x++) for (int z = PZ - 5; z <= PZ + 5; z++) {
            double r = pit(x, z); if (r > 4.3) continue; v.set(x, F - 1, z, null); v.set(x, F - 2, z, r < 1.5 ? "inlay_lounge" : (int) r == 3 ? "floor2_lounge" : (x + z & 1) == 0 ? "wood_dark" : "wood");
            if (r <= 3.2) continue; int a = x - PX, c = z - PZ; boolean way = a > 2 && Math.abs(c) < 2 || c < -2 && a > -1 && a < 2;
            if (way) { if (r > 3.7) v.put(x, F - 1, z, "wall_lounge_slab"); continue; } String f = Math.abs(a) >= Math.abs(c) ? a < 0 ? "east" : "west" : c < 0 ? "south" : "north";
            if (Math.abs(a) == Math.abs(c)) { v.put(x, F - 1, z, "planter_titanium"); v.put(x, F, z, a < 0 == c < 0 ? "leaves_violet" : "flower_magenta"); } else if (r > 3.7) v.put(x, F - 1, z, at("sofa_lounge", f));
        }
        for (int x = PX - 1; x <= PX + 1; x++) for (int z = PZ - 1; z <= PZ + 1; z++) { boolean c = x != PX && z != PZ; v.put(x, F - 1, z, x == PX && z == PZ ? "lamp_warm" : c ? "table_low" : "glass_lounge"); if (c) v.prop(x, F - .5, z); }
        v.machine(PX, F + 11, PZ, "mobile", "south");
    }


    /** Nine long and eleven high; the alley between it and the windows is the way to the Harbour Bridge. */
    private static void aquarium(View v) {
        for (int x = -35; x <= -33; x++) for (int z = 9; z <= 17; z++) for (int y = 0; y < 11; y++) {
            boolean end = z == 9 || z == 17, mid = x == -34; int h = Math.floorMod(z * 7, 5);
            v.put(x, F + y, z, y == 0 ? "titanium_panel" : y == 10 ? mid ? "titanium_panel" : "strip_lounge[axis=z]" : end && !mid ? "strip_lounge" : !mid ? "glass_clear" : y == 1 ? h == 0 ? "leaves_magenta" : h == 3 ? "leaves_violet" : h < 3 ? "moss" : "leaves_deep" : "water_block");
        }
        // the fish stay above the plants: two shoals, one over the other
        v.machine(-36, F + 7, 13, "aquarium", "west"); v.machine(-32, F + 10, 13, "aquarium", "east");
        for (int z : new int[]{10, 13, 16}) for (int y = 11; y < 13; y++) soft(v, -34, F + y, z, "pipe_alu");
        // windows of the alley onto the little court of open space, deep sills to put a glass on
        for (int z = 13; z <= 16; z++) for (int y = 1; y < 11; y++) { if (y == 6) continue; v.set(-30, F + y, z, null); v.set(-29, F + y, z, "glass_clear"); }
        v.prop(-30, F + 1, 13); v.put(-30, F + 1, 14, "plant_pot"); v.prop(-30, F + 1, 16); v.put(-30, F + 7, 14, "planter_titanium"); v.put(-30, F + 8, 14, "leaves_violet"); v.put(-30, F + 7, 15, "planter_titanium"); v.put(-30, F + 8, 15, "leaves_magenta");
    }


    private static void dance(View v) {
        for (int x = DX - 4; x <= DX + 4; x++) for (int z = DZ - 4; z <= DZ + 4; z++) { double r = Math.hypot(x - DX, z - DZ); if (Frame.zone(x, z) != null && pit(x, z) > 5.2) v.floor(x, z, r < 3.4 ? "dance_floor" : r < 4.3 ? "inlay_lounge" : null == v.get(x, F - 1, z) ? "floor_lounge" : v.get(x, F - 1, z).toString()); }
        v.machine(DX, F + 6, DZ, "disco"); for (int y = 10; y < 13; y++) soft(v, DX, F + y, DZ, "rod");
    }


    private static void piano(View v) {
        for (int x = -52; x <= -50; x++) { v.put(x, F, 6, "titanium"); v.put(x, F, 7, "titanium"); v.put(x, F, 8, "ivory_slab[type=top]"); v.put(x, F + 1, 6, at("titanium_stairs", "north")); if (x < -50) v.put(x, F + 1, 7, "titanium_slab"); } v.prop(-50, F + 1, 7); v.put(-51, 9, "stool_dark");
    }

    private static void walls(View v) {
        // light band, slim pilasters, and high up small opera boxes with a hedge and a glow: pictures only
        skin(v, (a, h, x, z) -> {
            int m = Math.floorMod(a, 6); boolean warm = z > 23 || x > -31; if (h == 6) return m == 0 ? "titanium_rib" : "strip_lounge[axis=" + (Frame.zone(x + 1, z) != null || Frame.zone(x - 1, z) != null ? "z" : "x") + "]";
            if (h < 3) return warm ? "wood_dark" : h == 1 ? "panel_lounge" : null; if (m == 0) return warm ? "wood" : "titanium_rib"; if (h == 11) return "panel_lounge";
            return h > 6 && m > 1 && m < 5 ? h == 7 ? "titanium_panel" : h == 8 ? m == 3 ? "leaves_magenta" : "leaves_violet" : h == 9 && m == 3 ? "lamp_warm" : "screen_lounge" : null;
        });
    }
    private static void lid(View v) {
        v.ceiling(TOP, (x, z) -> { double r = pit(x, z) + .5 * Math.sin(bearing(x, z) * 9), q = Math.sqrt(r) * 4; int k = (int) q; return r < 1.5 ? "lamp_warm" : k % 3 == 0 ? "inlay_lounge" : k % 3 == 1 ? "titanium_tile" : "wall_lounge"; });
        trims(v, "neon_lounge");
    }
    private static void ground(View v) {
        // rings spread from the pit as if somebody had dropped a stone
        v.floors((x, z) -> {
            Spec s = v.get(x, F - 1, z); if (s != null && (s.def.id.equals("dance_floor") || s.def.id.startsWith("inlay"))) return null; double r = pit(x, z);
            if (x > -33 && z > 7 && z < 19) return x == -32 && z % 3 == 0 ? "inlay_lounge" : "ivory_tile";
            return r < 5.3 ? "ivory_tile" : r > 7.6 && r < 8.5 ? Math.floorMod((int) Math.round(Math.atan2(z - PZ, x - PX) * 8), 3) == 0 ? "inlay_lounge" : "ivory_tile" : r > 12.4 && r < 13.3 ? "ivory_tile" : r < 7.6 || r > 13.2 ? "floor2_lounge" : null;
        });
    }
}

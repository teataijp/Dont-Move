package com.dontmove.station.deck;

import static com.dontmove.station.deck.NovaFan.*;

/**
 * The Lounge of Asterion Nova: a great slow mobile hangs over a round pit with a fire of light. A jelly column stands between the two inner doors, a
 * tall aquarium makes a glass alley along the courtyard windows, the bar hides in the nook behind it, dancing is in the south-west, and
 * behind a wall of books the tip of the fan is a card room.
 */
final class NovaFanLounge {
    private static final int PX = -46, PZ = 12, DX = -43, DZ = 19;
    private NovaFanLounge() {}
    static void build(View v) {
        noBeams(v); pit(v); jelly(v); aquarium(v);
        v.task("15/filter", -37, 9, "west"); v.task("15/temperature", -37, 15, "west"); v.task("15/feeder", -35, 18, "south"); v.task("15/card", -35, 28, "north"); v.area(14, DX, DZ);
        bar(v); dance(v); library(v); piano(v); walls(v); lid(v); ground(v);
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

    private static void jelly(View v) {
        for (int x = -41; x <= -37; x++) for (int z = 1; z <= 5; z++) {
            int a = Math.abs(x + 39), b = Math.abs(z - 3); if (a == 2 && b == 2) { if (v.free(x, F, z) && !v.d.reserved.contains(Deck.key(x, 0, z))) bed(v, x, z, x == -37 ? "leaves_violet" : "leaves_magenta", "planter_titanium"); continue; } boolean wall = a == 2 || b == 2, post = a + b == 3;
            v.put(x, z, wall ? "panel_lounge" : a + b == 0 ? "lamp_cool" : "inlay_lounge"); for (int y = 1; y < 7 && wall; y++) v.put(x, F + y, z, post && y == 6 ? "titanium" : "glass_clear"); v.put(x, F + 7, z, wall ? "titanium_rib" : "titanium_panel");
        }
        v.machine(-39, F + 4, 3, "jelly");
    }

    /** Nine long and eleven high; the alley between it and the windows is the way to the Harbour Bridge. */
    private static void aquarium(View v) {
        for (int x = -35; x <= -33; x++) for (int z = 9; z <= 17; z++) for (int y = 0; y < 11; y++) {
            boolean end = z == 9 || z == 17, mid = x == -34; int h = Math.floorMod(z * 7, 5);
            v.put(x, F + y, z, y == 0 ? "titanium_panel" : y == 10 ? mid ? "titanium_panel" : "strip_lounge[axis=z]" : end && !mid ? "strip_lounge" : end || !mid ? "glass_clear" : y == 1 ? h == 0 ? "leaves_magenta" : h == 3 ? "leaves_violet" : h < 3 ? "moss" : "leaves_deep" : "water_block");
        }
        // the fish stay above the plants: two shoals, one over the other
        v.machine(-36, F + 7, 13, "aquarium", "west"); v.machine(-32, F + 10, 13, "aquarium", "east");
        for (int z : new int[]{10, 13, 16}) for (int y = 11; y < 13; y++) soft(v, -34, F + y, z, "pipe_alu");
        v.put(-36, F, 14, at("rack_lounge", "west"));
        // windows of the alley onto the little court of open space, deep sills to put a glass on
        for (int z = 13; z <= 16; z++) for (int y = 1; y < 11; y++) { if (y == 6) continue; v.set(-30, F + y, z, null); v.set(-29, F + y, z, "glass_clear"); }
        v.prop(-30, F + 1, 13); v.put(-30, F + 1, 14, "plant_pot"); v.prop(-30, F + 1, 16); v.put(-30, F + 7, 14, "planter_titanium"); v.put(-30, F + 8, 14, "leaves_violet"); v.put(-30, F + 7, 15, "planter_titanium"); v.put(-30, F + 8, 15, "leaves_magenta");
    }

    /** Listening bar in the nook: bottles to the ceiling, a brass-lit canopy. */
    private static void bar(View v) {
        for (int z = 8; z <= 10; z++) { v.put(-29, z, at("counter_lounge", "west")); if (z != 9) v.prop(-29, F + 1, z); else v.weapon(-29, F + 1, z); v.put(-30, z, "stool_dark"); }
        for (int z = 8; z <= 11; z++) { v.put(-29, F + 4, z, z == 9 ? "lamp_warm" : "wood_dark"); v.put(-30, F + 4, z, "wood_slab[type=top]"); } for (int y = 5; y < 13; y++) soft(v, -29, F + y, 9, "rod");
        for (int x = -28; x <= -25; x++) { boolean post = x == -28 || x == -25; for (int y = 0; y < 9; y++) v.put(x, F + y, 11, y == 0 ? at("drawers", "north") : y == 5 ? "wood_dark" : y == 8 ? "strip_lounge[axis=x]" : post ? y < 5 ? "strip_lounge" : "wood_dark" : y == 1 ? "wood_dark" : at("bottle_shelf", "north")); }
        v.put(-25, 10, at("fridge", "west")); v.put(-25, F + 1, 10, at("fridge", "west")); v.drawers(-27, 9, "west", false); v.pot(-28, 8, "leaves_violet");
    }

    private static void dance(View v) {
        for (int x = DX - 4; x <= DX + 4; x++) for (int z = DZ - 4; z <= DZ + 4; z++) { double r = Math.hypot(x - DX, z - DZ); if (Frame.zone(x, z) != null && pit(x, z) > 5.2) v.floor(x, z, r < 3.4 ? "dance_floor" : r < 4.3 ? "inlay_lounge" : null == v.get(x, F - 1, z) ? "floor_lounge" : v.get(x, F - 1, z).toString()); }
        v.machine(DX, F + 6, DZ, "disco"); for (int y = 10; y < 13; y++) soft(v, DX, F + y, DZ, "rod");
        // booth on the curve, speakers either side
        v.put(-46, 20, at("console_lounge", "west")); v.put(-46, 19, at("console_lounge", "west")); v.weapon(-46, F + .7, 19);
        for (int[] c : new int[][]{{-48, 18}, {-45, 22}}) for (int y = 0; y < 3; y++) v.put(c[0], F + y, c[1], y == 2 ? "strip_lounge" : "greeble");
        v.put(-44, 23, at("sofa_lounge_arm", "north")); v.put(-43, 23, at("sofa_lounge_arm", "north")); v.put(-42, 23, "table_low"); v.prop(-42, F + .5, 23);
    }

    private static void library(View v) {
        for (int x = -39; x <= -34; x++) for (int y = 0; y < 6; y++) { boolean post = x == -39 || x == -34; v.put(x, F + y, 24, y == 0 ? "wood_dark" : y == 5 ? "planter_titanium" : post ? y == 4 ? "wood_dark" : "strip_lounge" : y == 4 ? "wood_dark" : at("bookcase", x < -37 ? "north" : "south")); }
        for (int x = -39; x <= -34; x++) v.put(x, F + 6, 24, (x & 1) == 0 ? "leaves_violet" : "leaves_deep");
        for (int[] c : new int[][]{{-40, 26}, {-39, 27}, {-37, 28}}) for (int y = 0; y < 3; y++) v.put(c[0], F + y, c[1], y == 1 && c[0] == -39 ? at("monitor_lounge", "east") : at("bookcase", "east"));
        v.shelf(-36, F, 25, "south", true); v.shelf(-36, F + 1, 25, "south", false); v.prop(-40, F + 3, 26); v.table(-37, 26, "table_wood"); v.put(-38, 26, at("chair", "east")); top(v, -33, 29, at("drawers", "north"), true); top(v, -33, 28, at("drawers", "west"), false);
        v.sofa(-32, 24, -32, 25, "west"); hang(v, -37, F + 5, 26, "chandelier"); v.pot(-32, 26, "leaves_magenta");
    }

    private static void piano(View v) {
        for (int x = -52; x <= -50; x++) { v.put(x, F, 6, "titanium"); v.put(x, F, 7, "titanium"); v.put(x, F, 8, "ivory_slab[type=top]"); v.put(x, F + 1, 6, at("titanium_stairs", "north")); if (x < -50) v.put(x, F + 1, 7, "titanium_slab"); } v.prop(-50, F + 1, 7); v.put(-51, 9, "stool_dark");
        for (int x = -53; x <= -50; x++) v.pot(x, 5, x % 2 == 0 ? "leaves_magenta" : "leaves_violet"); v.pot(-52, 11, "leaves_deep"); top(v, -52, 12, at("drawers", "east"), true); v.shelf(-51, F, 14, "east", false);
        v.pot(-42, 2, "leaves_violet"); top(v, -53, 7, at("drawers", "east"), false); v.shelf(-53, F, 8, "east", false); v.put(-42, 3, at("sofa_lounge_arm", "west")); v.shelf(-36, F, 0, "south", true); v.shelf(-36, F + 1, 0, "south", false); v.pot(-50, 16, "leaves_magenta");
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
            if (x > -33 && z > 7 && z < 19) return x == -32 && z % 3 == 0 ? "inlay_lounge" : "ivory_tile"; if (z > 23) return (x + z & 1) == 0 ? "wood" : "wood_dark";
            return r < 5.3 ? "ivory_tile" : r > 7.6 && r < 8.5 ? Math.floorMod((int) Math.round(Math.atan2(z - PZ, x - PX) * 8), 3) == 0 ? "inlay_lounge" : "ivory_tile" : r > 12.4 && r < 13.3 ? "ivory_tile" : r < 7.6 || r > 13.2 ? "floor2_lounge" : null;
        });
    }
}

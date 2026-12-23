package com.dontmove.station.deck;

import static com.dontmove.station.deck.NovaFan.*;

/** The Cafeteria of Asterion Nova: one long timber floor round the bar island with its copper samovar, a low cooking line in the west, booths on the walls. */
final class NovaFanCafeteria {
    /** Middle of the bar island: the samovar's axis lies between two rows of blocks. */
    private static final int SX = -34, SZ = -42;
    private NovaFanCafeteria() {}
    static void build(View v) {
        noBeams(v); bar(v);
        v.task("04/stove", -47, -36, "east"); v.task("04/prep", -45, -38, "east"); v.task("04/serve", -41, -38, "east"); v.task("04/order", -25, -34, "west"); v.area(14, -29, -35);
        kitchen(v); diner(v); garden(v); walls(v); lid(v); ground(v);
    }
    private static double ring(int x, int z) { return Math.hypot(x - SX, z - SZ - .5); }

    /** Seven by four counters with the belt on top, a bottle core that carries the samovar. */
    private static void bar(View v) {
        for (int x = SX - 3; x <= SX + 3; x++) for (int z = SZ - 1; z <= SZ + 2; z++) {
            int a = Math.abs(x - SX); if (a == 3 || z == SZ - 1 || z == SZ + 2) { v.put(x, z, at("counter_cafeteria", z == SZ + 2 ? "south" : z == SZ - 1 ? "north" : x < SX ? "west" : "east")); continue; }
            for (int y = 0; y < 4; y++) v.put(x, F + y, z, y == 0 ? "titanium" : y == 3 ? a == 2 ? "wood_slab" : "wood_dark" : a == 2 && y == 1 ? "strip_cafeteria" : at("bottle_shelf", z == SZ ? "north" : "south"));
        }
        v.machine(SX, F + 5, SZ, "neon", "west"); v.machine(SX, F + 7, SZ, "samovar", "south");
        for (int x : new int[]{-36, -34, -32}) v.put(x, SZ + 3, "stool"); for (int x : new int[]{-35, -33}) v.put(x, SZ - 2, "stool"); v.put(-30, SZ, "stool");
    }

    private static void kitchen(View v) {
        // cooking line against a tiled wall, under a steel hood
        String[] line = {"crate", at("counter_cafeteria", "north"), at("stove", "north"), at("stove", "north"), at("sink", "north")};
        for (int i = 0; i < 5; i++) { int x = -46 + i; v.put(x, -33, line[i]); }
        for (int x = -44; x <= -42; x++) for (int y = 0; y < 3; y++) v.put(x, F + y, -32, y == 0 ? "titanium" : y == 2 ? "wood_dark" : "ivory_tile");
        v.put(-46, F + 1, -33, "crate"); v.prop(-45, F + 1, -33);
        v.hazard("stove", Hazard.Kind.HEAT, new double[]{-44, F + .9, -33, -42, F + 1.6, -32}, new double[]{0, .2, -.25}, 160, 40, 80, 0, 2);
        v.floor(-43, -34, "hotplate"); v.hazard("spill", Hazard.Kind.HEAT, new double[]{-43, F, -34, -42, F + .4, -33}, new double[]{0, .15, -.2}, 140, 30, 60, 50, 1);
        v.shelf(-47, F, -34, "east", true); v.shelf(-47, F + 1, -34, "east", false);
        v.put(-46, -37, at("rack_cafeteria", "east")); v.put(-46, F + 1, -37, at("fridge", "east"));
        v.put(-44, -39, at("fridge", "south")); v.put(-44, F + 1, -39, at("fridge", "south")); v.shelf(-43, F, -40, "south", false); v.shelf(-43, F + 1, -40, "south", false); top(v, -42, -41, at("drawers", "south"), true);
    }


    /** Order desk and one dining-car compartment between the doors of Hall and Command. */
    private static void diner(View v) {
        v.row(-25, -32, -23, -32, at("booth", "south")); v.table(-24, -31, "table_wood"); v.table(-23, -31, "table_wood"); v.row(-25, -30, -23, -30, at("booth", "north"));
    }

    /** Along the curve: a tea garden with an amber tree, a banquette, benches under the stars. */
    private static void garden(View v) {
        v.row(-33, -47, -31, -47, at("booth", "south")); v.table(-33, -46, "table_wood"); v.table(-31, -46, "table_wood");
        NovaOpen.group(v, -28, -47, "yDS"); NovaOpen.group(v, -38, -43, "beb"); NovaOpen.group(v, -24, -44, "CSC");
    }

    /** Timber dado, menu boards, and upstairs a street of small lit flats with shutters and window boxes. */
    private static void walls(View v) {
        skin(v, (a, h, x, z) -> {
            int m = Math.floorMod(a, 5); boolean galley = x < -40;
            if (h < 3) return galley ? "ivory_tile" : "wood"; if (h == 7) return "wood_dark"; if (h == 12) return "wood_dark"; if (galley && h < 7) return "ivory_tile"; if (h < 7) return m == 0 ? "wood_dark" : x > -24 && z < -30 && z > -36 && h < 6 ? "screen_cafeteria" : null;
return h == 9 && m > 1 && m < 4 ? "lamp_warm" : null;
        });
    }

    private static void lid(View v) {
        v.ceiling(TOP, (x, z) -> { double r = ring(x, z); if (r < 2.7) return r < 1.6 ? "lamp_warm" : "wood_dark"; int b = Math.floorMod((int) Math.floor(bearing(x, z) * 23), 4), q = Math.floorMod((int) far(x, z), 5); return q == 0 ? "wood_dark" : b == 0 ? "wood_dark" : q == 2 && b == 2 ? "lamp_warm" : "wood"; });
        trims(v, "neon_cafeteria");
    }
    private static void ground(View v) {
        v.floors((x, z) -> {
            double r = ring(x, z), q = far(x, z);
            if (x < -40 && z < -32) return (x + z & 1) == 0 ? "ivory_tile" : "titanium_tile";
            if (z < -37 && r < 7) return r < 5 ? "wood_dark" : r < 6 ? "ivory_tile" : (Math.floorMod((int) (Math.atan2(z - SZ - .5, x - SX) * 6), 3) == 0) ? "inlay_cafeteria" : "wood_dark";
            double way = Math.abs(bearing(x, z) - .585) * q; if (way < 1.6 && z > -37) return way < .55 && Math.floorMod((int) q, 3) == 0 ? "inlay_cafeteria" : way < .55 ? "ivory_tile" : way > 1 ? "wood_dark" : "ivory_tile";
            return Math.floorMod((int) q, 6) == 0 ? "wood_dark" : "wood";
        });
    }
}

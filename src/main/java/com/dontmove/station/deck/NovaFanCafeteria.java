package com.dontmove.station.deck;

import static com.dontmove.station.deck.NovaFan.*;

/**
 * The Cafeteria of Asterion Nova: a tea house under a timber parasol. A copper samovar two storeys tall stands on the bar island and dishes ride
 * round its foot. Kitchen in the west corner behind the pass, a small arcade behind the menu wall, a dining car at the Command door, tea garden and
 * window seats on the curve. The little lit flats above the shops are pictures.
 */
final class NovaFanCafeteria {
    /** Middle of the bar island: the samovar's axis lies between two rows of blocks. */
    private static final int SX = -34, SZ = -42;
    private NovaFanCafeteria() {}
    static void build(View v) {
        noBeams(v); bar(v);
        v.task("04/stove", -47, -36, "east"); v.task("04/prep", -45, -38, "east"); v.task("04/serve", -41, -38, "east"); v.task("04/order", -25, -34, "west"); v.area(14, -29, -35);
        kitchen(v); arcade(v); diner(v); garden(v); walls(v); lid(v); ground(v);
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
        for (int i = 0; i < 5; i++) { int x = -46 + i; v.put(x, -33, line[i]); if (i > 0) { v.put(x, F + 4, -33, "alu"); v.put(x, F + 5, -33, "alu_panel"); } if (i > 1) { v.put(x, F + 4, -34, "alu_slab[type=top]"); v.put(x, F + 5, -34, "alu_slab"); } }
        for (int x = -44; x <= -42; x++) for (int y = 0; y < 7; y++) v.put(x, F + y, -32, y == 0 ? "titanium" : y == 6 ? "wood_dark" : "ivory_tile"); for (int y = 6; y < 13; y++) soft(v, -44, F + y, -33, y == 9 ? "strip_cafeteria" : "alu");
        v.put(-46, F + 1, -33, "crate"); v.prop(-45, F + 1, -33); v.put(-43, F + 2, -33, at("shelf", "north")); v.put(-42, F + 2, -33, at("bottle_shelf", "north"));
        v.hazard("stove", Hazard.Kind.HEAT, new double[]{-44, F + .9, -33, -42, F + 1.6, -32}, new double[]{0, .2, -.25}, 160, 40, 80, 0, 2);
        v.floor(-43, -34, "hotplate"); v.hazard("spill", Hazard.Kind.HEAT, new double[]{-43, F, -34, -42, F + .4, -33}, new double[]{0, .15, -.2}, 140, 30, 60, 50, 1);
        v.shelf(-47, F, -34, "east", true); v.shelf(-47, F + 1, -34, "east", false);
        v.put(-46, -37, at("rack_cafeteria", "east")); v.put(-46, F + 1, -37, at("fridge", "east"));
        v.put(-44, -39, at("fridge", "south")); v.put(-44, F + 1, -39, at("fridge", "south")); v.shelf(-43, F, -40, "south", false); v.shelf(-43, F + 1, -40, "south", false); top(v, -42, -41, at("drawers", "south"), true);
        // the pass: piers, a lit head beam, two doors
        for (int z : new int[]{-39, -36, -33}) for (int y = 0; y < 4; y++) v.put(-40, F + y, z, y == 0 ? "titanium" : z == -36 && y == 1 ? "panel_cafeteria" : y == 3 ? "wood_dark" : "strip_cafeteria");
        for (int z = -41; z <= -33; z++) v.put(-40, F + 4, z, z % 3 == 0 ? "wood_dark" : z == -38 || z == -37 ? "lamp_warm" : "wood"); for (int z = -41; z <= -33; z++) v.put(-40, F + 5, z, z % 3 == 0 ? "wood_dark" : "planter_wood"); for (int z = -41; z <= -33; z++) if (z % 3 != 0 && z != -38) v.put(-40, F + 6, z, (z & 1) == 0 ? "leaves_green" : "fern");
        for (int z : new int[]{-39}) for (int y = 6; y < 13; y++) soft(v, -40, F + y, z, "rod");
        top(v, -41, -39, at("drawers", "west"), false); top(v, -41, -36, at("counter_cafeteria", "west"), false); top(v, -41, -33, at("counter_cafeteria", "north"), true);
        v.machine(-40, F + 9, -38, "neon", "south");
        for (int x = -46; x <= -44; x++) { soft(v, x, F + 5, -37, "wood_dark"); if (x != -45) soft(v, x, F + 4, -37, "lantern"); } for (int y = 6; y < 13; y++) soft(v, -45, F + y, -37, "rod");
        // herbs on the other side of the tiled wall, seen from the Hydroponics door
        bed(v, -43, -31, "leaves_amber", "planter_wood"); bed(v, -42, -31, "fern", "planter_wood");
    }

    /** A dead-end cabinet of light between two doors, behind the wall with the menu. */
    private static void arcade(View v) {
        for (int z = -29; z <= -25; z++) for (int y = 0; y < 5; y++) { boolean end = z == -29 || z == -25; v.put(-32, F + y, z, y == 0 ? "titanium" : y == 4 ? "wood_dark" : end ? "strip_cafeteria" : y == 1 ? "wood" : "screen_cafeteria"); }
        for (int z = -29; z <= -25; z++) bedTop(v, -32, F + 5, z, z % 2 == 0 ? "leaves_amber" : "leaves_green");
        int i = 0; for (int z = -29; z <= -26; z++) cabinet(v, -35, z, "east", i++); cabinet(v, -34, -25, "north", i++); cabinet(v, -33, -25, "north", i);
        for (int x = -34; x <= -33; x++) for (int z = -30; z <= -26; z++) v.floor(x, z, "dance_floor"); v.put(-34, -28, "stool_dark"); v.put(-34, -26, "stool_dark");
        top(v, -35, -30, at("drawers", "east"), true); v.shelf(-35, F, -31, "north", true);
        for (int z = -29; z <= -26; z++) soft(v, -35, F + 3, z, "neon_lounge[facing=east,half=bottom]");
        
        bed(v, -32, -24, "leaves_green", "planter_wood");
    }
    private static void bedTop(View v, int x, int y, int z, String leaf) { v.put(x, y, z, "planter_wood"); v.put(x, y + 1, z, leaf); }
    private static void cabinet(View v, int x, int z, String f, int i) { String c = i % 2 == 0 ? "pink" : "lime"; v.put(x, z, at("arcade_" + c + "_low", f)); v.put(x, F + 1, z, at("arcade_" + c, f)); }

    /** Order desk and one dining-car compartment between the doors of Hall and Command. */
    private static void diner(View v) {
        v.row(-25, -32, -23, -32, at("booth", "south")); v.table(-24, -31, "table_wood"); v.table(-23, -31, "table_wood"); v.row(-25, -30, -23, -30, at("booth", "north"));
        for (int y = 0; y < 5; y++) v.put(-26, F + y, -32, y == 0 ? "titanium" : y == 4 ? "wood_dark" : y == 2 ? "strip_cafeteria" : "wood"); for (int x = -25; x <= -23; x++) v.put(x, F + 4, -32, "wood_dark"); for (int x = -26; x <= -23; x++) bedTop(v, x, F + 5, -32, x % 2 == 0 ? "leaves_amber" : "fern");
        hang(v, -24, F + 3, -31, "chandelier"); v.put(-23, -33, at("rack_cafeteria", "north")); v.put(-23, F + 1, -33, "lantern");
        top(v, -25, -35, at("drawers", "west"), true); v.shelf(-24, F, -35, "north", true);
        // round table between the grate and the pass
        v.table(-37, -33, "table_wood"); v.put(-36, -33, at("chair", "west")); v.put(-37, -34, at("chair", "south"));
    }

    /** Along the curve: a tea garden with an amber tree, a banquette, benches under the stars. */
    private static void garden(View v) {
        String[] g = {"fern", "flower_amber", "leaves_amber", "flower_white", "fern", "leaves_green"}; int i = 0;
        for (int x = -28; x <= -27; x++) for (int z = -46; z <= -44; z++) if (x != -27 || z != -45) bed(v, x, z, g[i++], "planter_wood"); v.put(-27, -45, "planter_wood"); for (int y = 1; y < 8; y++) v.put(-27, F + y, -45, "bark");
        PrimeWards.crown(v, -27.6, F + 8.6, -44.6, 3.3, 2.3, "leaves_amber", "leaves_green");
        v.row(-33, -47, -31, -47, at("booth", "south")); v.table(-33, -46, "table_wood"); v.table(-31, -46, "table_wood"); top(v, -30, -47, at("drawers", "south"), false); v.shelf(-29, F, -47, "south", true); v.shelf(-29, F + 1, -47, "south", false);
        bed(v, -28, -47, "leaves_green", "planter_wood"); bed(v, -27, -47, "leaves_amber", "planter_wood");
        v.put(-35, -46, at("bench", "south")); v.put(-36, -45, at("bench", "south")); bed(v, -38, -44, "leaves_amber", "planter_wood"); bed(v, -39, -43, "leaves_green", "planter_wood"); v.put(-41, -42, at("bench", "south")); v.put(-40, -42, at("bench", "south"));
        bed(v, -26, -43, "leaves_green", "planter_wood"); top(v, -27, -43, at("drawers", "west"), false);
        for (int[] p : new int[][]{{-33, 6, -46}, {-36, 7, -44}, {-39, 6, -41}}) hang(v, p[0], F + p[1], p[2], "chandelier");
    }

    /** Timber dado, menu boards, and upstairs a street of small lit flats with shutters and window boxes. */
    private static void walls(View v) {
        skin(v, (a, h, x, z) -> {
            int m = Math.floorMod(a, 5); boolean galley = x < -40;
            if (h < 3) return galley ? "ivory_tile" : "wood"; if (h == 7) return "wood_dark"; if (h == 12) return "wood_dark"; if (galley && h < 7) return "ivory_tile"; if (h < 7) return m == 0 ? "wood_dark" : x > -24 && z < -30 && z > -36 && h < 6 ? "screen_cafeteria" : null;
            if (m == 0) return "wood"; int id = Math.floorMod(Math.floorDiv(a, 5) * 7 + (h > 9 ? 3 : 0), 5); if (h == 8 || h == 11) return m == 4 ? "wood" : h == 8 && m > 1 ? id % 2 == 0 ? "leaves_amber" : "leaves_green" : null; return m == 1 || m == 4 ? id % 2 == 0 ? "panel_cafeteria" : "wood_dark" : id == 0 ? "bookcase" + "[facing=" + face(x, z) + "]" : "lamp_warm";
        });
    }
    private static String face(int x, int z) { for (String f : Defs.DIRS) if (Frame.zone(x + View.dx(f), z + View.dz(f)) != null) return f; return "south"; }

    private static void lid(View v) {
        // parasol: eight ribs and stepped rings of boards round the samovar's crown, tiled fan beyond
        v.cells((x, z) -> {
            double r = ring(x, z), a = Math.atan2(z - SZ - .5, x - SX), k = Math.abs(Math.sin(a * 4)) * r; boolean rib = k < .75 * 4 / 2.6 && r > 2.5;
            if (r < 9.5 && z < -36 && x > -40 && (x > -37 || z < -40)) { int y = r < 5 ? 12 : r < 7.6 ? 11 : 10; if (r > 2.6) { if (rib) for (int h = y - 1; h < 13; h++) soft(v, x, F + h, z, "wood_dark"); else soft(v, x, F + y, z, (int) r == 4 || (int) r == 8 ? "lamp_warm" : ((int) (r * 1.0) & 1) == 0 ? "wood" : "panel_cafeteria"); } }
            return null;
        });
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

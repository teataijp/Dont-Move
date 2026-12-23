package com.dontmove.station.deck;

import com.dontmove.core.Room;

import static com.dontmove.station.deck.NovaWards.*;
import static com.dontmove.station.deck.PrimeWards.at;
import static com.dontmove.station.deck.PrimeWards.beam;
import static com.dontmove.station.deck.PrimeWards.bed;
import static com.dontmove.station.deck.PrimeWards.gate;
import static com.dontmove.station.deck.PrimeWards.lantern;
import static com.dontmove.station.deck.PrimeWards.pier;
import static com.dontmove.station.deck.PrimeWards.skin;
import static com.dontmove.station.deck.PrimeWards.soft;

/**
 * The Laboratory, x 42..65, z 0..22, its south-east corner cut off. An optics hall: from a collimator on the wet laboratory a white
 * beam crosses the room to a turning crystal, and seven colours fan out to the columns of a spectrum organ that hides the window
 * walk. Cold store in the north-east, clean room in the south-west under an archive nobody can enter, the helix garden between.
 */
final class NovaWardsLab {
    private static final int PX = 55, PZ = 12, SX = 53, SZ = 19;
    private static final String[] HUE = {"reactor", "engineering", "cafeteria", "hydro", "atrium", "comms", "lab"};
    private static final int[] TALL = {12, 8, 10, 9, 13, 8, 11};
    private NovaWardsLab() {}
    private static double prism(int x, int z) { return Math.hypot(x - PX, z - PZ); }

    static void build(Deck d) {
        View v = new View(d, Room.LABORATORY, "lab");
        chemistryWalls(v); coldWalls(v); cleanWalls(v); optics(v); helix(v); spine(v);
        v.task("01/dispenser", 42, 4, "east"); v.task("01/analyzer", 42, 8, "east"); v.task("01/delivery", 58, 0, "south"); v.task("01/terminal", 64, 10, "west"); v.area(14, 50, 13);
        chemistry(v); gowning(v); cold(v); clean(v); walk(v); surfaces(v);
    }

    /** Glass on a plinth; every n-th pane is a post. */
    private static void glass(View v, int x0, int z0, int x1, int z1, int h, String pane, String post, int every) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) { int a = x0 == x1 ? z - z0 : x - x0; boolean p = a % every == 0 || x == x1 && z == z1; for (int y = 0; y < h; y++) if (v.free(x, F + y, z)) v.set(x, F + y, z, y == 0 ? "titanium" : y == h - 1 ? "panel_lab" : p ? post : pane); }
    }

    private static void chemistryWalls(View v) {
        glass(v, 46, 3, 46, 10, 5, "glass_clear", "ivory_rib", 7); glass(v, 42, 3, 45, 3, 5, "glass_frost", "ivory_rib", 9); glass(v, 42, 10, 45, 10, 5, "glass_frost", "ivory_rib", 9); gate(v, 46, 6, 46, 7); gate(v, 44, 3, 45, 3);
        // the collimator: a gun of light on the corner of the pavilion
        v.put(46, F + 5, 10, "titanium_panel"); v.put(46, F + 6, 10, "lamp_cool"); v.put(46, F + 7, 10, "titanium_panel"); v.put(45, F + 6, 10, "greeble"); v.put(44, F + 6, 10, "greeble"); v.put(45, F + 5, 10, "ivory_rib"); v.put(45, F + 7, 10, "panel_lab"); v.put(44, F + 5, 10, "titanium"); v.put(44, F + 7, 10, "strip_lab[axis=x]"); v.put(43, F + 6, 10, "greeble"); v.put(42, F + 6, 10, "cable"); v.up(46, F + 8, 10, "ivory_rib"); v.up(44, F + 8, 10, "cable");
        v.put(46, F + 6, 9, "strip_lab"); v.put(46, F + 5, 9, "titanium"); v.put(46, F + 7, 9, "titanium"); 
    }

    /** Closed to the ceiling: fourteen blocks of frost and light, cloudier the higher one looks. */
    private static void coldWalls(View v) {
        for (int i = 0; i < 2; i++) for (int x = 57; x <= 65; x++) for (int z = 0; z <= 8; z++) {
            if (i == 0 ? x != 57 : z != 8) continue; int a = i == 0 ? z : x + 1; boolean rib = a % 4 == 0 || x == 57 && z == 8;
            for (int y = 0; y < 14; y++) if (v.free(x, F + y, z)) v.set(x, F + y, z, y == 0 ? "titanium" : y == 13 ? "panel_lab" : rib ? y < 7 ? "strip_lab" : "ivory_rib" : y == 7 ? "panel_lab" : y < 4 && y > 0 && i == 1 ? "glass_clear" : "glass_frost");
        }
        gate(v, 57, 5, 57, 6); gate(v, 62, 8, 63, 8);
        for (int x = 61; x <= 63; x++) for (int z = 2; z <= 4; z++) { boolean corner = x != 62 && z != 3, mid = x == 62 && z == 3; v.put(x, z, mid ? "lamp_cool" : "titanium_panel"); for (int y = 1; y < 7; y++) if (!mid) v.put(x, F + y, z, "glass_clear"); v.put(x, F + 7, z, mid ? "lamp_cool" : "titanium_panel"); v.up(x, F + 8, z, corner ? "alu" : mid ? "greeble" : "tank_lab"); }
        v.machine(62, F + 4, 3, "cryo", "west");
    }

    /** The clean room, and on it the archive: the only books of the building, behind glass from floor to ceiling. */
    private static void cleanWalls(View v) {
        for (int x = 42; x <= 49; x++) for (int z = 18; z <= 22; z++) {
            boolean south = z == 18, east = x == 49, wall = south || east, post = x == 49 && (z == 18 || z == 22) || south && (x == 42 || x == 45);
            if (wall) for (int y = 0; y < 14; y++) { if (v.free(x, F + y, z)) v.set(x, F + y, z, y == 0 ? "titanium" : y == 5 ? "ivory" : y == 4 || y == 13 ? "panel_lab" : post ? y < 5 ? "strip_lab" : "ivory_rib" : y < 4 ? south ? "glass_frost" : "glass_clear" : "glass_clear"); }
            else soft(v, x, F + 5, z, x == 44 && z == 20 || x == 47 && z == 20 ? "lamp_cool" : "wood_dark");
        }
        gate(v, 46, 18, 47, 18); gate(v, 49, 20, 49, 21);
        for (int y = 6; y < 13; y++) { rows(v, 42, 22, 48, 22, F + y, "north", y == 6 ? new String[]{"bookcase", "drawers", "bookcase", "bookcase", "console_lab", "bookcase", "bookcase"} : y == 10 ? new String[]{"=lightline"} : y > 10 ? new String[]{"bookcase", "bookcase", null, "bookcase"} : new String[]{"bookcase", y == 7 ? "=lantern" : "bookcase", "bookcase", "bookcase", y < 9 ? "monitor_lab" : "bookcase", "bookcase", "bookcase"}); }
        soft(v, 44, F + 6, 20, "table_wood"); soft(v, 45, F + 6, 20, "table_wood"); soft(v, 44, F + 7, 20, "lantern"); soft(v, 46, F + 6, 20, at("chair", "west")); soft(v, 43, F + 6, 20, at("chair", "east")); soft(v, 48, F + 6, 19, "planter_ivory"); soft(v, 48, F + 7, 19, "leaves_violet"); soft(v, 48, F + 8, 19, "leaves_magenta"); soft(v, 47, F + 6, 21, at("sofa_lab_arm", "north")); soft(v, 45, F + 12, 20, "rod"); soft(v, 45, F + 11, 20, "chandelier");
    }

    /** Crystal on its plinth, and the organ that catches the colours: seven columns in an arc, each in the colour of the room it is named after. */
    private static void optics(View v) {
        for (int x = PX - 1; x <= PX + 1; x++) for (int z = PZ - 1; z <= PZ + 1; z++) v.put(x, z, x == PX && z == PZ ? "titanium" : x == PX || z == PZ ? "titanium_panel" : "strip_lab");
        v.put(PX, F + 1, PZ, "lamp_cool"); v.machine(PX, F + 6, PZ, "prism");
        for (int i = 0; i < 7; i++) {
            int x = PX + MeshNovaWards.FIN[i][0], z = PZ + MeshNovaWards.FIN[i][1]; String s = "strip_" + HUE[i], p = "panel_" + HUE[i];
            for (int y = 0; y < TALL[i]; y++) v.put(x, F + y, z, y == 0 ? "titanium" : y == TALL[i] - 1 ? "ivory" : y == 1 || y == TALL[i] - 2 ? p : s);
            v.up(x, F + TALL[i], z, "rod");
        }
        skylight(v, PX + .5, PZ + .5, 3.4, "ivory");
    }
    private static void helix(View v) {
        String[] plant = {"flower_violet", "fern", "leaves_violet", "flower_magenta", "leaves_magenta"}; int n = 0;
        for (int x = SX - 2; x <= SX + 2; x++) for (int z = SZ - 2; z <= SZ + 2; z++) {
            double r = Math.hypot(x - SX, z - SZ); if (r > 2.3 || r > 1.5 && x > SX && z < SZ) continue; if (r < 1.5) v.put(x, z, r < .5 ? "lamp_cool" : "titanium_panel"); else bed(v, x, z, plant[n++ % 5], "planter_ivory");
        }
        v.machine(SX, F + 4, SZ, "samples");
        for (int[] c : new int[][]{{50, 22, 6}}) { v.put(c[0], c[1], "tank_cap"); for (int y = 1; y < c[2]; y++) v.put(c[0], F + y, c[1], "tank_lab"); v.put(c[0], F + c[2], c[1], "tank_top"); v.up(c[0], F + c[2] + 1, c[1], "pipe_alu"); }
    }

    /** The duct ends in mid-air here: two piers carry its head, ribs its flanks. */
    private static void spine(View v) {
        beam(v, 49, 0, 49, 8, "alu_panel", "ivory_rib", "panel_lab"); beam(v, 55, 0, 55, 8, "alu_panel", "ivory_rib", "panel_lab"); lid(v, 49, 55, 9, "alu_panel", "panel_lab");
        pier(v, 50, 8, true, "ivory_rib", "ivory"); pier(v, 54, 8, true, "ivory_rib", "ivory"); pier(v, 54, 2, false, "ivory_rib", "ivory");
    }

    private static void chemistry(View v) {
        v.put(42, 6, at("counter_lab", "east")); v.weapon(42, F + 1, 6); v.put(42, 7, at("counter_lab", "east")); v.prop(42, F + 1, 7); v.put(42, F + 2, 6, at("bottle_shelf", "east")); v.put(42, F + 2, 7, at("monitor_lab", "east")); for (int z : new int[]{4, 5, 8, 9}) v.put(42, F + 3, z, at(z % 2 == 0 ? "monitor_lab" : "bottle_shelf", "east"));
        v.put(43, 7, "stool_dark");
        // a second bench outside, against the glass
        v.put(47, 9, at("rack_lab", "east")); v.put(47, F + 1, 9, "screen_lab"); v.put(47, 8, at("drawers", "east")); v.prop(47, F + 1, 8); v.put(47, 4, at("counter_lab", "east")); v.prop(47, F + 1, 4); v.put(47, 5, at("sink", "east")); v.put(47, 3, "planter_ivory"); v.put(47, F + 1, 3, "leaves_violet"); v.put(47, F + 2, 3, "leaves_magenta");
    }
    private static void gowning(View v) {
        v.put(42, 0, at("locker_low", "east")); v.put(42, F + 1, 0, at("locker", "east")); v.put(42, 1, at("locker_low", "east")); v.put(42, F + 1, 1, at("locker", "east")); v.put(42, 2, at("drawers", "east")); v.weapon(42, F + 1, 2); v.put(43, 0, at("bench", "south")); v.put(44, 0, at("bench", "south"));
        // specimen wall between the north door and the cold store
        String[][] w = {{"titanium_panel", "partition", "partition", "titanium_slab"}, {"tank_cap", "tank_lab", "tank_lab", "tank_top"}, {"planter_ivory", "leaves_violet", "leaves_magenta", null}, {"tank_cap", "tank_lab", "tank_lab", "tank_top"}};
        for (int i = 0; i < 4; i++) stack(v, 50 + i, 3, w[i]); 
        v.shelf(53, F, 0, "south", false); v.shelf(53, F + 1, 0, "south", false); v.put(54, 0, at("bookcase", "south")); v.put(54, F + 1, 0, at("bookcase", "south")); v.put(55, 0, at("drawers", "south")); v.prop(55, F + 1, 0); v.shelf(56, F, 0, "south", true); v.shelf(56, F + 1, 0, "south", false);
        v.put(56, 2, at("counter_lab", "west")); v.prop(56, F + 1, 2); v.put(56, 3, at("counter_lab", "west")); v.weapon(56, F + 1, 3); v.put(56, 4, at("rack_lab", "west")); v.put(56, 8, "planter_ivory"); v.put(56, F + 1, 8, "leaves_violet"); v.put(56, F + 2, 8, "fern");
        v.put(52, 8, at("bench", "north"));
    }
    private static void cold(View v) {
        for (int y = 0; y < 3; y++) { v.put(58, F + y, 7, at(y == 2 ? "rack_lab" : "fridge", "north")); v.put(59, F + y, 7, at(y == 2 ? "rack_lab" : "fridge", "north")); } v.put(60, 7, at("counter_lab", "north")); v.weapon(60, F + 1, 7);
        v.put(60, 0, at("counter_lab", "south")); v.prop(60, F + 1, 0); v.put(61, 0, at("drawers", "south")); v.prop(61, F + 1, 0); v.put(62, 0, at("rack_lab", "south")); v.put(62, F + 1, 0, "screen_lab"); v.put(63, 0, "tank_cap"); v.put(63, F + 1, 0, "tank_lab"); v.put(63, F + 2, 0, "tank_lab"); v.put(63, F + 3, 0, "tank_top"); v.put(65, 6, at("drawers", "west")); v.prop(65, F + 1, 6); v.put(65, 7, at("fridge", "west")); v.put(65, F + 1, 7, at("fridge", "west")); v.put(58, F + 3, 0, at("monitor_lab", "south")); v.put(59, F + 3, 0, at("monitor_lab", "south"));
        // icicles of light
        for (int[] p : new int[][]{{59, 2, 9}, {60, 5, 10}, {64, 6, 8}, {65, 1, 9}, {59, 5, 11}, {64, 0, 11}}) for (int y = p[2]; y < 14; y++) soft(v, p[0], F + y, p[1], y == p[2] ? "tank_top" : "lightline");
    }
    private static void clean(View v) {
        for (int x = 43; x <= 48; x++) { v.put(x, 22, at(x == 45 ? "sink" : "counter_lab", "north")); if (x % 2 == 0) v.prop(x, F + 1, 22); else if (x != 45) v.put(x, F + 1, 22, at("monitor_lab", "north")); } v.weapon(48, F + 1, 22); v.put(44, F + 2, 22, at("bottle_shelf", "north")); v.put(46, F + 2, 22, at("bottle_shelf", "north"));
        v.put(42, 22, at("fridge", "east")); v.put(42, F + 1, 22, at("fridge", "east")); v.put(42, 21, at("rack_lab", "east")); v.shelf(42, F + 1, 21, "east", false); v.shelf(42, F, 20, "east", true); v.shelf(42, F + 1, 20, "east", false); v.put(42, 19, at("locker_low", "east")); v.put(42, F + 1, 19, at("locker", "east")); v.put(44, 21, "stool_dark"); v.put(47, 21, "stool_dark"); v.put(44, 19, at("counter_lab", "south")); v.prop(44, F + 1, 19); v.put(43, 19, at("drawers", "south")); v.prop(43, F + 1, 19);
        // outside its front: seats and a violet hedge that breaks the view from the street door
        v.put(43, 17, at("bench", "north")); v.put(44, 17, at("bench", "north")); v.put(42, 17, "planter_ivory"); v.put(42, F + 1, 17, "leaves_violet"); stack(v, 48, 17, "planter_ivory", "leaves_violet", "leaves_magenta"); stack(v, 49, 17, "planter_ivory", "leaves_magenta", "leaves_violet"); 
    }
    /** Behind the organ: terminal, bench and a reading corner with nothing but glass towards the stars. */
    private static void walk(View v) {
        v.put(65, 12, at("rack_lab", "west")); v.put(65, F + 1, 12, "screen_lab"); v.put(65, 13, at("counter_lab", "west")); v.prop(65, F + 1, 13); v.put(65, 14, at("counter_lab", "west")); v.weapon(65, F + 1, 14); v.put(65, 9, at("drawers", "north")); v.prop(65, F + 1, 9);
        v.put(63, 17, "planter_ivory"); v.put(63, F + 1, 17, "leaves_violet"); v.put(62, 18, at("drawers", "west")); v.weapon(62, F + 1, 18); v.put(61, 19, "planter_ivory"); v.put(61, F + 1, 19, "fern"); v.put(60, 20, at("sofa_lab_arm", "west")); v.put(59, 21, at("sofa_lab_arm", "north")); v.put(58, 22, "planter_ivory"); v.put(58, F + 1, 22, "leaves_magenta"); v.put(57, 22, at("bookcase", "north")); v.put(57, F + 1, 22, "lantern"); v.put(56, 22, at("drawers", "north")); v.prop(56, F + 1, 22);
        // optical bench under the rays
        v.put(60, 13, at("counter_lab", "north")); v.prop(60, F + 1, 13); v.put(60, 14, at("counter_lab", "south")); v.put(60, F + 1, 14, at("monitor_lab", "south")); v.put(59, 15, "stool_dark"); v.put(61, 10, at("bench", "north"));
    }

    private static void surfaces(View v) {
        lantern(v, 48, F + 8, 14, "chandelier"); lantern(v, 44, F + 8, 14, "tank_top", "strip_lab", "strip_lab", "ivory"); lantern(v, 60, F + 8, 11, "tank_top", "strip_lab", "ivory"); lantern(v, 44, F + 7, 6, "chandelier"); lantern(v, 63, F + 8, 14, "chandelier"); lantern(v, 47, F + 9, 4, "tank_top", "strip_lab", "ivory");
        skin(v, (a, y) -> y == 5 || y == 11 ? "panel_lab" : y > 5 ? a == 3 ? "ivory_rib" : "alu_panel" : a == 2 || a == 4 ? "ivory_panel" : a == 3 && y > 1 ? "ivory_tile" : null);
        v.floors((x, z) -> {
            double r = prism(x, z);
            if (x >= 57 && z <= 8) return (x + z) % 2 == 0 ? "ivory_tile" : "floor2_lab"; if (x <= 46 && z >= 3 && z <= 10) return (x + z) % 2 == 0 ? "ivory_tile" : "alu_panel"; if (x <= 49 && z >= 18) return (x + z) % 2 == 0 ? "ivory_tile" : "alu_panel";
            // the spectrum is laid into the floor as well: a band of seven colours at the foot of the organ
            if (r > 4.4 && r < 6.6 && x > PX && z > PZ - 1) { double a = Math.toDegrees(Math.atan2(z - PZ, x - PX)); if (a > 3 && a < 85) return r > 5.4 ? "inlay_" + HUE[Math.min(6, (int) ((a - 3) / 11.8))] : "floor2_lab"; }
            if (r < 2.3) return "ivory_tile"; if (r < 3.3) return "floor2_lab"; if (Math.hypot(x - SX, z - SZ) < 3.6 && z > 15) return "floor2_lab";
            // the white beam on the floor, dead straight below the real one
            if (x > 46 && x < PX - 2 && Math.abs((z + .5 - 10.5) - (x + .5 - 46.5) * 2 / 9.) < .5) return "inlay_atrium";
            if (z >= 12 && z <= 16 && x < 50) return z == 12 || z == 16 ? "floor2_lab" : "ivory_tile"; if (x >= 47 && x <= 49 && z < 10) return x == 48 ? z % 2 == 0 ? "inlay_lab" : "ivory_tile" : "ivory_tile"; return null;
        });
        int c = F + 14; v.cells((x, z) -> {
            if (Frame.rim(x, z) < 3 || prism(x, z) < 5) return null; int a = Math.floorMod(x - z, 6), b = Math.floorMod(x + z, 6); boolean edge = a == 0 || b == 0;
            v.set(x, c, z, edge ? "ivory" : a == 3 && b == 3 || a == 2 && b == 2 ? "lamp_cool" : "panel_lab"); return null;
        });
    }
}

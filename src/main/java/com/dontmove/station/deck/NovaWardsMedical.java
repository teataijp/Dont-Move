package com.dontmove.station.deck;

import com.dontmove.core.Room;

import static com.dontmove.station.deck.NovaWards.*;
import static com.dontmove.station.deck.PrimeWards.at;
import static com.dontmove.station.deck.PrimeWards.bank;
import static com.dontmove.station.deck.PrimeWards.beam;
import static com.dontmove.station.deck.PrimeWards.bed;
import static com.dontmove.station.deck.PrimeWards.crown;
import static com.dontmove.station.deck.PrimeWards.gate;
import static com.dontmove.station.deck.PrimeWards.glazing;
import static com.dontmove.station.deck.PrimeWards.lantern;
import static com.dontmove.station.deck.PrimeWards.pier;
import static com.dontmove.station.deck.PrimeWards.skin;
import static com.dontmove.station.deck.PrimeWards.soft;
import static com.dontmove.station.deck.PrimeWards.trunk;

/**
 * Medical, x 9..31, z -36..-17. On the axis of the street door a giant's ribcage breathes under a round skylight. Pathology lies
 * behind it below the doctors' library (a picture behind glass), the theatre in the north-east corner, the scanner island and the
 * bays along the east windows, quarantine in the south-east, reception and the dispensary back to back under the duct.
 */
final class NovaWardsMedical {
    private static final int RX = 13, RZ = -27;
    private NovaWardsMedical() {}
    private static double court(int x, int z) { return Math.hypot(x - RX, z - RZ); }

    static void build(Deck d) {
        View v = new View(d, Room.MEDICAL, "medical");
        library(v); rotunda(v); theatreWalls(v); quarantineWalls(v); spine(v);
        v.task("06/centrifuge", 10, -36, "south"); v.task("06/microscope", 14, -36, "south"); v.task("06/samples", 30, -18, "west"); v.area(14, 15, -21);
        pathology(v); theatre(v); scanner(v); ward(v); quarantine(v); reception(v); dispensary(v); waiting(v); surfaces(v);
    }

    /** Pathology's front of glass, and on its roof the doctors' library: lit shelves and empty chairs behind panes that never open. */
    private static void library(View v) {
        for (int x = 9; x <= 17; x++) {
            boolean post = x == 9 || x == 12 || x == 17; v.put(x, F, -32, "titanium"); for (int y = 1; y < 4; y++) v.put(x, F + y, -32, post ? "strip_medical" : y == 1 ? "ivory_panel" : "glass_frost");
            v.put(x, F + 4, -32, "panel_medical"); v.put(x, F + 5, -32, "ivory"); for (int y = 6; y < 13; y++) soft(v, x, F + y, -32, y == 12 ? "ivory_panel" : post || x == 15 ? "ivory_rib" : "glass_clear");
            for (int z = -36; z <= -33; z++) soft(v, x, F + 5, z, x == 11 && z == -34 || x == 15 && z == -34 ? "lamp_cool" : "wood");
        }
        for (int z = -36; z <= -33; z++) for (int y = 5; y < 13; y++) soft(v, 17, F + y, z, y == 5 ? "ivory" : z == -34 && y > 5 && y < 11 ? "strip_medical" : "ivory_panel");
        gate(v, 13, -32, 14, -32);
        rows(v, 9, -36, 16, -36, F + 6, "south", "bookcase", "bookcase", "drawers", "bookcase", "bookcase", "bookcase", "console_medical", "bookcase");
        rows(v, 9, -36, 16, -36, F + 7, "south", "bookcase", "bookcase", "=lantern", "bookcase", "bookcase", "bookcase", null, "bookcase"); rows(v, 9, -36, 16, -36, F + 8, "south", "bookcase", null, null, "bookcase", "bookcase", null, null, "=leaves_deep");
        rows(v, 9, -36, 16, -36, F + 9, "south", "=vine", null, "monitor_medical", null, "=vine_low", null, "monitor_medical", null);
        soft(v, 10, F + 6, -33, at("chair", "north")); soft(v, 13, F + 6, -34, "table_wood"); soft(v, 14, F + 6, -34, at("chair", "west")); soft(v, 13, F + 7, -34, "lantern"); soft(v, 16, F + 6, -33, "planter_ivory"); soft(v, 16, F + 7, -33, "leaves_deep"); soft(v, 16, F + 8, -33, "leaves_green"); soft(v, 12, F + 6, -33, "stool");
        for (int x : new int[]{11, 15}) { soft(v, x, F + 11, -34, "chandelier"); soft(v, x, F + 12, -34, "rod"); }
    }

    /** The round court: plinth of light, a broken ring of beds and benches, the skylight. */
    private static void rotunda(View v) {
        for (int x = RX - 1; x <= RX + 1; x++) for (int z = RZ - 1; z <= RZ + 1; z++) v.put(x, z, x == RX && z == RZ ? "lamp_cool" : x == RX || z == RZ ? "ivory_panel" : "strip_medical");
        v.machine(RX, F + 8, RZ, "ribcage");
        skylight(v, RX + .5, RZ + .5, 3.6, "ivory");
        String[] plant = {"flower_white", "leaves_deep", "fern", "leaves_green", "fern", "flower_magenta"}; int n = 0;
        for (int[] c : new int[][]{{9, -31}, {10, -31}, {9, -30}, {17, -30}, {17, -31}, {16, -31}, {9, -23}, {9, -22}, {10, -22}}) bed(v, c[0], c[1], plant[n++ % 6], "planter_ivory");
        trunk(v, 9, -31, F + 1, 0); v.put(9, F + 2, -31, "leaves_deep"); v.put(17, F + 2, -31, "leaves_green");
        for (int z = -28; z <= -25; z++) v.put(9, z, at("bench", "east"));
    }

    private static void spine(View v) {
        beam(v, 17, -31, 17, -17, "ivory_panel", "ivory_rib", "panel_medical"); beam(v, 23, -36, 23, -17, "ivory_panel", "ivory_rib", "panel_medical");
        pier(v, 18, -30, false, "ivory_rib", "ivory"); pier(v, 22, -23, false, "ivory_rib", "ivory"); pier(v, 18, -22, false, "ivory_rib", "ivory"); pier(v, 20, -33, true, "ivory_rib", "ivory");
        // hedges and frosted panes between the piers: nobody looks straight through the building
        for (int z = -29; z <= -28; z++) { bed(v, 18, z, z == -29 ? "leaves_deep" : "leaves_green", "planter_ivory"); v.put(18, F + 2, z, z == -29 ? "leaves_green" : "fern"); }
        for (int z = -24; z <= -23; z++) { v.put(18, z, "panel_medical"); v.put(18, F + 1, z, "partition"); v.put(18, F + 2, z, "partition"); }
        // under-lights between the hangers of the beam
        for (int z : new int[]{-35, -31, -20}) for (int x = 19; x <= 21; x++) if (v.free(x, F + 7, z)) v.set(x, F + 7, z, x == 20 ? "lamp_cool" : "ivory_rib[axis=x]");
    }

    // ---- north-east: the theatre
    private static final int[][] CUT = {{26, -36}, {26, -35}, {26, -34}, {26, -33}, {26, -32}, {26, -31}, {27, -31}, {27, -30}, {28, -30}, {29, -30}, {30, -30}, {31, -30}};
    private static void theatreWalls(View v) {
        for (int[] c : CUT) { boolean post = c[0] == 26 && (c[1] == -36 || c[1] == -31) || c[0] == 27 && c[1] == -30 || c[0] == 31; for (int y = 0; y < 6; y++) if (!v.d.sealed(c[0], F + y, c[1])) v.put(c[0], F + y, c[1], y == 0 ? "wall_medical" : y == 5 ? "panel_medical" : post ? "strip_medical" : y == 1 && c[1] == -30 ? "glass_frost" : "glass_clear"); }
        gate(v, 26, -33, 26, -32); gate(v, 28, -30, 29, -30);
    }
    private static void theatre(View v) {
        v.put(29, -34, at("bed_foot", "south")); v.put(29, -33, at("bed_foot", "south")); v.machine(29, F + 7, -33, "surgeon");
        // gantry under the ceiling
        for (int x : new int[]{28, 30}) { for (int z : new int[]{-35, -32}) for (int y = F + 11; y < F + 13; y++) soft(v, x, y, z, "rod"); for (int z = -36; z <= -31; z++) soft(v, x, F + 10, z, "titanium_rib[axis=z]"); }
        v.put(27, -36, at("rack_medical", "south")); v.put(27, F + 1, -36, "tank_medical"); v.put(28, -36, at("sink", "south")); v.counter(29, -36, 30, -36, "south", 1); v.weapon(30, F + 1, -36); for (int x = 29; x <= 30; x++) v.put(x, F + 2, -36, at("monitor_medical", "south")); v.put(31, -36, at("drawers", "west")); v.prop(31, F + 1, -36);
        v.put(31, -34, at("console_medical", "west")); v.put(31, -32, at("drawers", "west")); v.prop(31, F + 1, -32); v.put(31, -31, at("rack_medical", "west")); v.put(31, F + 1, -31, at("monitor_medical", "west")); v.put(31, -33, "stool");
        bed(v, 26, -30, "leaves_deep", "planter_ivory");
    }

    // ---- pathology under the library
    private static void pathology(View v) {
        v.put(9, -36, at("fridge", "south")); v.put(9, F + 1, -36, at("fridge", "south")); v.put(9, -35, at("rack_medical", "east")); v.put(9, F + 1, -35, "tank_medical");
        v.counter(12, -36, 13, -36, "south", 1); v.weapon(13, F + 1, -36); v.put(12, F + 2, -36, at("bottle_shelf", "south")); v.put(13, F + 2, -36, at("monitor_medical", "south")); v.put(12, -35, at("drawers", "south")); v.prop(12, F + 1, -35); v.put(13, -35, at("sink", "south"));
        for (int x = 10; x <= 15; x++) if (x < 12 || x > 13) v.put(x, F + 3, -36, at(x % 2 == 0 ? "monitor_medical" : "bottle_shelf", "south"));
        v.put(16, -36, at("rack_medical", "south")); v.put(16, F + 1, -36, at("rack_medical", "south")); v.put(17, -36, at("counter_medical", "south")); v.prop(17, F + 1, -36); v.shelf(18, F, -36, "south", true); v.shelf(18, F + 1, -36, "south", false); v.put(19, -36, "tank_cap"); for (int y = 1; y < 4; y++) v.put(19, F + y, -36, "tank_medical"); v.put(19, F + 4, -36, "tank_top");
        v.put(9, -33, at("locker_low", "east")); v.weapon(9, F + 1, -33); v.put(9, F + 2, -34, at("sconce", "east")); v.put(17, -33, at("drawers", "north")); v.prop(17, F + 1, -33); v.put(16, -33, "stool");
        v.put(20, -36, at("drawers", "south")); v.prop(20, F + 1, -36); v.put(20, -35, at("bench", "west"));
    }

    // ---- centre: scanner island and the nurses' desk
    private static void scanner(View v) {
        for (int x = 23; x <= 25; x++) for (int y = 0; y < 5; y++) v.put(x, F + y, -30, y == 0 ? "titanium" : y == 4 ? "panel_medical" : y == 1 ? "ivory_panel" : "screen_medical");
        v.put(23, F + 5, -30, "planter_ivory"); v.put(23, F + 6, -30, "leaves_deep"); v.put(24, F + 5, -30, "planter_ivory"); v.put(24, F + 6, -30, "fern"); v.put(25, F + 5, -30, "titanium_slab");
        v.put(24, -29, at("bed_head", "south")); v.put(24, -28, at("bed_foot", "south")); v.machine(24, F + 1, -27, "scanner"); v.prop(24, F + .7, -28);
        for (int x = 23; x <= 25; x++) { v.put(x, -24, at("counter_medical", "south")); if (x != 24) v.prop(x, F + 1, -24); } v.put(24, F + 1, -24, at("monitor_medical", "north")); v.put(24, -25, at("chair", "south")); v.put(23, -25, at("drawers", "east")); v.weapon(23, F + 1, -25); v.put(25, F + 1, -24, "lantern");
        // the other face of the island towards the court
        v.put(22, -31, at("bench", "west")); 
    }

    // ---- east windows: two bays and a pod
    private static void ward(View v) {
        for (int z : new int[]{-27, -24}) for (int x = 29; x <= 31; x++) for (int y = 0; y < 4; y++) v.put(x, F + y, z, y == 0 ? x == 29 ? "titanium" : "panel_medical" : y == 3 ? "ivory_slab" : x == 29 ? z == -27 ? "strip_medical" : "ivory_rib" : "partition");
        v.put(31, -29, at("bed_head", "west")); v.put(30, -29, at("bed_foot", "west")); v.prop(30, F + .7, -29); v.put(31, -28, at("drawers", "west")); v.weapon(31, F + 1, -28); v.put(31, F + 2, -28, at("monitor_medical", "west"));
        v.put(31, -26, "tank_cap"); for (int y = 1; y < 4; y++) v.put(31, F + y, -26, "tank_medical"); v.put(31, F + 4, -26, "tank_top"); v.put(30, -26, at("console_medical", "south")); v.put(31, -25, at("drawers", "west")); v.prop(31, F + 1, -25); v.put(31, F + 2, -25, at("monitor_medical", "west"));
        v.put(31, -23, at("bed_head", "west")); v.put(30, -23, at("bed_foot", "west")); v.prop(30, F + .7, -23); v.put(31, -22, at("drawers", "west")); v.prop(31, F + 1, -22); v.put(31, F + 2, -22, at("monitor_medical", "west")); v.put(30, -22, "stool");
        // light fins over the bays, no two the same height
        int[] top = {10, 12, 9, 11, 12, 8, 11}; for (int i = 0; i < 7; i++) { int z = -29 + i; for (int y = 6; y <= top[i]; y++) soft(v, 31, F + y, z, y == 6 || y == top[i] ? "ivory_panel" : i % 2 == 0 ? "strip_medical" : "ivory_rib"); }
    }

    // ---- south-east: quarantine, its filters on the roof
    private static void quarantineWalls(View v) {
        glazing(v, 26, -21, 31, -21, 5, "hazard", "glass_medical", "panel_medical"); glazing(v, 26, -20, 26, -17, 5, "hazard", "glass_medical", "panel_medical");
        for (int[] p : new int[][]{{26, -21}, {29, -21}, {26, -17}}) for (int y = 0; y < 5; y++) v.set(p[0], F + y, p[1], y == 0 ? "titanium" : y == 4 ? "panel_medical" : "strip_medical");
        gate(v, 26, -19, 26, -18); gate(v, 27, -21, 28, -21);
        for (int x = 27; x <= 31; x++) for (int z = -20; z <= -17; z++) v.put(x, F + 4, z, (x * 2 + z) % 5 == 0 ? "lamp_cool" : "glass_frost");
        for (int[] c : new int[][]{{28, -19}, {30, -19}}) { v.put(c[0], F + 5, c[1], "tank_cap"); for (int y = 6; y < 9; y++) v.put(c[0], F + y, c[1], "tank_medical"); v.put(c[0], F + 9, c[1], "tank_top"); v.up(c[0], F + 10, c[1], "pipe_alu"); }
        v.put(29, F + 5, -19, "greeble"); v.put(29, F + 6, -19, "titanium_slab"); for (int z = -18; z <= -17; z++) { v.put(29, F + 5, z, "greeble"); v.put(27, F + 5, z, "titanium_panel"); } for (int x = 27; x <= 31; x++) soft(v, x, F + 11, -17, "pipe_alu");
    }
    private static void quarantine(View v) {
        v.put(31, -20, "tank_cap"); for (int y = 1; y < 4; y++) v.put(31, F + y, -20, "tank_medical"); v.put(30, -20, "tank_cap"); for (int y = 1; y < 4; y++) v.put(30, F + y, -20, "tank_medical"); v.put(29, -20, at("console_medical", "south")); v.put(31, -19, at("rack_medical", "west")); v.prop(31, F + 1, -19);
        v.put(27, -17, at("drawers", "north")); v.weapon(27, F + 1, -17); v.put(27, F + 2, -17, at("monitor_medical", "north")); v.put(31, F + 3, -18, at("monitor_medical", "west"));
    }

    // ---- under the beam: reception to the west, the dispensary on its back
    private static void reception(View v) {
        for (int z = -22; z <= -17; z++) for (int y = 0; y < 8; y++) { if (!v.free(22, F + y, z)) continue; boolean cross = y == 4 && z > -22 && z < -18 || z == -20 && y > 2 && y < 6; v.put(22, F + y, z, y == 0 ? "titanium" : cross ? z == -20 ? "strip_medical" : "strip_medical[axis=z]" : y == 7 ? "panel_medical" : z == -22 || z == -17 ? "ivory_rib" : "ivory_panel"); }
        v.counter(20, -21, 20, -18, "west", 1); v.put(21, -20, at("chair", "west")); v.put(20, F + 1, -18, "lantern"); v.put(20, F + 1, -20, at("monitor_medical", "east")); v.put(21, -17, at("drawers", "north")); v.weapon(21, F + 1, -17); v.put(21, -18, at("rack_medical", "west")); v.put(20, -17, "planter_ivory"); v.put(20, F + 1, -17, "leaves_deep"); v.put(20, F + 2, -17, "fern"); 
    }
    private static void dispensary(View v) {
        for (int z = -22; z <= -17; z++) { int i = z + 22; if (i % 3 == 1) { v.put(23, z, at("drawers", "east")); v.prop(23, F + 1, z); v.put(23, F + 2, z, at("monitor_medical", "east")); } else { v.shelf(23, F, z, "east", i == 3); v.shelf(23, F + 1, z, "east", false); v.put(23, F + 2, z, at("bottle_shelf", "east")); } }
        v.put(24, -17, at("bench", "north")); v.put(25, -17, "planter_ivory"); v.put(25, F + 1, -17, "leaves_green"); v.put(25, F + 2, -17, "fern");
    }
    private static void waiting(View v) {
        v.sofa(9, -20, 9, -18, "east"); v.put(11, -19, "table_low"); v.prop(11, F + .5, -19); v.put(9, -17, "planter_ivory"); v.put(9, F + 1, -17, "leaves_green"); v.put(9, F + 2, -17, "leaves_deep"); v.put(11, -17, at("chair", "north")); v.put(10, -17, at("chair", "north")); v.put(12, -17, at("drawers", "north")); v.weapon(12, F + 1, -17);
        v.put(12, -21, "planter_ivory"); v.put(12, F + 1, -21, "fern"); v.put(11, -22, at("bench", "south"));
        // a gurney somebody left in the lane
        v.put(19, -31, at("bed_head", "south")); v.put(19, -30, at("bed_foot", "south")); v.prop(19, F + .7, -30);
    }

    private static void surfaces(View v) {
        lantern(v, 25, F + 8, -20, "chandelier"); lantern(v, 27, F + 9, -25, "tank_top", "strip_medical", "ivory"); lantern(v, 28, F + 8, -27, "tank_top", "strip_medical", "strip_medical", "ivory"); lantern(v, 24, F + 8, -33, "chandelier"); lantern(v, 11, F + 7, -19, "chandelier"); lantern(v, 14, F + 9, -20, "tank_top", "strip_medical", "ivory");
        skin(v, (a, y) -> y == 5 ? "panel_medical" : y > 5 ? a == 3 ? "ivory_rib" : "ivory_tile" : a == 3 ? "ivory_rib" : y == 4 ? "ivory_panel" : null);
        v.floors((x, z) -> {
            double e = court(x, z);
            if (z <= -33 && x < 20) return (x + z) % 2 == 0 ? "ivory_tile" : "floor2_medical";
            if (x >= 26 && z <= -31) return x == 29 ? "inlay_medical" : (x + z) % 2 == 0 ? "ivory_tile" : "floor2_medical";
            if (x >= 26 && z >= -20) return (x + z) % 2 == 0 ? "ivory_tile" : "floor2_medical";
            if (e < 2.4) return "ivory_tile"; if (e < 3.3) return Math.abs(x - RX) == Math.abs(z - RZ) ? "ivory_tile" : "inlay_medical"; if (e < 4.4) return "floor2_medical";
            // a line of light from the street door to the plinth, and one that turns off towards the wards
            if (x == 15 && z > -24) return z % 2 == 0 ? "inlay_medical" : "ivory_tile"; if ((x == 14 || x == 16) && z > -24) return "ivory_tile";
            if (x == 23 && z < -30) return z % 2 == 0 ? "inlay_medical" : "ivory_tile"; if (z == -31 && x > 18 && x < 26) return "ivory_tile"; if ((x == 22 || x == 24) && z < -30) return "ivory_tile";
            if (z == -22 && x > 23) return x % 2 == 0 ? "inlay_medical" : null; if (x >= 19 && x <= 21) return Math.floorMod(z, 3) == 0 ? "floor2_medical" : "ivory_tile"; if (x == 27 && z > -30) return z % 2 == 0 ? "inlay_medical" : "ivory_tile"; if (x > 28) return "floor2_medical";
            return null;
        });
        int c = F + 13; v.cells((x, z) -> {
            if (Frame.rim(x, z) < 3 || Math.hypot(x - RX, z - RZ) < 5) return null; int a = Math.floorMod(x - 24, 5), b = Math.floorMod(z + 34, 5); boolean edge = a == 0 || b == 0;
            v.set(x, c, z, edge ? "ivory" : a == 1 || a == 4 || b == 1 || b == 4 ? "panel_medical" : "lamp_cool"); return null;
        });
    }
}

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

/** Medical, one clear ward: a giant's ribcage breathes under a round skylight, the operating table stands in the north-east, the scanner in the middle, two beds at the east windows. */
final class NovaWardsMedical {
    private static final int RX = 13, RZ = -27;
    private NovaWardsMedical() {}
    private static double court(int x, int z) { return Math.hypot(x - RX, z - RZ); }

    static void build(Deck d) {
        View v = new View(d, Room.MEDICAL, "medical");
        rotunda(v); spine(v);
        v.task("06/centrifuge", 10, -36, "south"); v.task("06/microscope", 14, -36, "south"); v.task("06/samples", 30, -18, "west"); v.area(14, 15, -21);
        theatre(v); scanner(v); ward(v);
        NovaOpen.group(v, 12, -36, "CS"); NovaOpen.group(v, 18, -36, "rDr"); NovaOpen.group(v, 9, -34, "lC"); NovaOpen.group(v, 9, -19, "oeo"); NovaOpen.group(v, 11, -17, "gDg"); NovaOpen.group(v, 23, -17, "CCSC"); NovaOpen.group(v, 9, -27, "bgb"); surfaces(v);
    }


    /** The round court: plinth of light, a broken ring of beds and benches, the skylight. */
    private static void rotunda(View v) {
        for (int x = RX - 1; x <= RX + 1; x++) for (int z = RZ - 1; z <= RZ + 1; z++) v.put(x, z, x == RX && z == RZ ? "lamp_cool" : x == RX || z == RZ ? "ivory_panel" : "strip_medical");
        v.machine(RX, F + 8, RZ, "ribcage");
        skylight(v, RX + .5, RZ + .5, 3.6, "ivory");
    }

    private static void spine(View v) {
        beam(v, 17, -31, 17, -17, "ivory_panel", "ivory_rib", "panel_medical"); beam(v, 23, -36, 23, -17, "ivory_panel", "ivory_rib", "panel_medical");
        pier(v, 18, -31, false, "ivory_rib", "ivory"); pier(v, 22, -22, false, "ivory_rib", "ivory");
        // under-lights between the hangers of the beam
        for (int z : new int[]{-35, -31, -20}) for (int x = 19; x <= 21; x++) if (v.free(x, F + 7, z)) v.set(x, F + 7, z, x == 20 ? "lamp_cool" : "ivory_rib[axis=x]");
    }

    // ---- north-east: the theatre
    private static final int[][] CUT = {{26, -36}, {26, -35}, {26, -34}, {26, -33}, {26, -32}, {26, -31}, {27, -31}, {27, -30}, {28, -30}, {29, -30}, {30, -30}, {31, -30}};
    private static void theatre(View v) {
        v.put(29, -34, at("bed_foot", "south")); v.put(29, -33, at("bed_foot", "south")); v.machine(29, F + 7, -33, "surgeon");
        // gantry under the ceiling
        for (int x : new int[]{28, 30}) { for (int z : new int[]{-35, -32}) for (int y = F + 11; y < F + 13; y++) soft(v, x, y, z, "rod"); for (int z = -36; z <= -31; z++) soft(v, x, F + 10, z, "titanium_rib[axis=z]"); }
        v.put(27, -36, at("rack_medical", "south")); v.put(27, F + 1, -36, "tank_medical"); v.put(28, -36, at("sink", "south")); v.counter(29, -36, 30, -36, "south", 1); v.weapon(30, F + 1, -36); for (int x = 29; x <= 30; x++) v.put(x, F + 2, -36, at("monitor_medical", "south")); v.put(31, -36, at("drawers", "west")); v.prop(31, F + 1, -36);
        v.put(31, -34, at("console_medical", "west")); v.put(31, -32, at("drawers", "west")); v.prop(31, F + 1, -32); v.put(31, -31, at("rack_medical", "west")); v.put(31, F + 1, -31, at("monitor_medical", "west")); v.put(31, -33, "stool");
    }


    // ---- centre: scanner island and the nurses' desk
    private static void scanner(View v) {
        v.put(24, -29, at("bed_head", "south")); v.put(24, -28, at("bed_foot", "south")); v.machine(24, F + 1, -27, "scanner"); v.prop(24, F + .7, -28);
    }

    // ---- east windows: two bays and a pod
    private static void ward(View v) {
        v.put(31, -29, at("bed_head", "west")); v.put(30, -29, at("bed_foot", "west")); v.prop(30, F + .7, -29); v.put(31, -28, at("drawers", "west")); v.weapon(31, F + 1, -28); v.put(31, F + 2, -28, at("monitor_medical", "west"));
        v.put(31, -23, at("bed_head", "west")); v.put(30, -23, at("bed_foot", "west")); v.prop(30, F + .7, -23); v.put(31, -22, at("drawers", "west")); v.prop(31, F + 1, -22); v.put(31, F + 2, -22, at("monitor_medical", "west")); v.put(30, -22, "stool");
        // light fins over the bays, no two the same height
        int[] top = {10, 12, 9, 11, 12, 8, 11}; for (int i = 0; i < 7; i++) { int z = -29 + i; for (int y = 6; y <= top[i]; y++) soft(v, 31, F + y, z, y == 6 || y == top[i] ? "ivory_panel" : i % 2 == 0 ? "strip_medical" : "ivory_rib"); }
    }



    private static void surfaces(View v) {
        lantern(v, 25, F + 8, -20, "chandelier"); lantern(v, 27, F + 9, -25, "tank_top", "strip_medical", "ivory"); lantern(v, 28, F + 8, -27, "tank_top", "strip_medical", "strip_medical", "ivory"); lantern(v, 24, F + 8, -33, "chandelier"); lantern(v, 11, F + 7, -19, "chandelier"); lantern(v, 14, F + 9, -20, "tank_top", "strip_medical", "ivory");
        skin(v, (a, y) -> y == 5 ? "panel_medical" : y > 5 ? a == 3 ? "ivory_rib" : "ivory_tile" : a == 3 ? "ivory_rib" : y == 4 ? "ivory_panel" : null);
        v.floors((x, z) -> {
            double e = court(x, z);
            if (x >= 26 && z <= -31) return x == 29 ? "inlay_medical" : (x + z) % 2 == 0 ? "ivory_tile" : "floor2_medical";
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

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

/** The Laboratory, one bright hall: a white beam crosses it to a turning crystal, and seven colours fan out to the columns of a spectrum organ. Benches on the walls only. */
final class NovaWardsLab {
    private static final int PX = 55, PZ = 12, SX = 53, SZ = 19;
    private static final String[] HUE = {"reactor", "engineering", "cargo", "hydro", "atrium", "comms", "lab"};
    private static final int[] TALL = {12, 8, 10, 9, 13, 8, 11};
    private NovaWardsLab() {}
    private static double prism(int x, int z) { return Math.hypot(x - PX, z - PZ); }

    static void build(Deck d) {
        View v = new View(d, Room.LABORATORY, "lab");
        collimator(v); cryo(v); optics(v); spine(v);
        v.task("01/dispenser", 42, 4, "east"); v.task("01/analyzer", 42, 8, "east"); v.task("01/delivery", 58, 0, "south"); v.task("01/terminal", 64, 10, "west"); v.area(14, 50, 13);
        NovaOpen.group(v, 42, 6, "CD"); NovaOpen.group(v, 42, 1, "lS"); NovaOpen.group(v, 54, 0, "sSk"); NovaOpen.group(v, 65, 7, "rCr"); NovaOpen.group(v, 45, 22, "CCSCn"); NovaOpen.group(v, 65, 14, "CDC"); NovaOpen.group(v, 57, 22, "vbv"); NovaOpen.group(v, 42, 14, "bvb");
        surfaces(v);
    }


    /** The gun of light on its post. */
    private static void collimator(View v) {
        for (int y = 0; y < 5; y++) v.put(46, F + y, 10, y == 0 ? "titanium" : "ivory_rib");
        // the collimator: a gun of light on the corner of the pavilion
        v.put(46, F + 5, 10, "titanium_panel"); v.put(46, F + 6, 10, "lamp_cool"); v.put(46, F + 7, 10, "titanium_panel"); v.put(45, F + 6, 10, "greeble"); v.put(44, F + 6, 10, "greeble"); v.up(46, F + 8, 10, "ivory_rib");
        v.put(46, F + 6, 9, "strip_lab"); v.put(46, F + 5, 9, "titanium"); v.put(46, F + 7, 9, "titanium"); 
    }

    /** The cold tank in the north-east corner. */
    private static void cryo(View v) {
        for (int x = 61; x <= 63; x++) for (int z = 2; z <= 4; z++) { boolean corner = x != 62 && z != 3, mid = x == 62 && z == 3; v.put(x, z, mid ? "lamp_cool" : "titanium_panel"); for (int y = 1; y < 7; y++) if (!mid) v.put(x, F + y, z, "glass_clear"); v.put(x, F + 7, z, mid ? "lamp_cool" : "titanium_panel"); v.up(x, F + 8, z, corner ? "alu" : mid ? "greeble" : "tank_lab"); }
        v.machine(62, F + 4, 3, "cryo", "west");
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

    /** The duct ends in mid-air here: two piers carry its head, ribs its flanks. */
    private static void spine(View v) {
        beam(v, 49, 0, 49, 8, "alu_panel", "ivory_rib", "panel_lab"); beam(v, 55, 0, 55, 8, "alu_panel", "ivory_rib", "panel_lab"); lid(v, 49, 55, 9, "alu_panel", "panel_lab");
        pier(v, 50, 8, true, "ivory_rib", "ivory"); pier(v, 54, 8, true, "ivory_rib", "ivory");
    }


    private static void surfaces(View v) {
        lantern(v, 48, F + 8, 14, "chandelier"); lantern(v, 44, F + 8, 14, "tank_top", "strip_lab", "strip_lab", "ivory"); lantern(v, 60, F + 8, 11, "tank_top", "strip_lab", "ivory"); lantern(v, 44, F + 7, 6, "chandelier"); lantern(v, 63, F + 8, 14, "chandelier"); lantern(v, 47, F + 9, 4, "tank_top", "strip_lab", "ivory");
        skin(v, (a, y) -> y == 5 || y == 11 ? "panel_lab" : y > 5 ? a == 3 ? "ivory_rib" : "alu_panel" : a == 2 || a == 4 ? "ivory_panel" : a == 3 && y > 1 ? "ivory_tile" : null);
        v.floors((x, z) -> {
            double r = prism(x, z);
            // the spectrum is laid into the floor as well: a band of seven colours at the foot of the organ
            if (r > 4.4 && r < 6.6 && x > PX && z > PZ - 1) { double a = Math.toDegrees(Math.atan2(z - PZ, x - PX)); if (a > 3 && a < 85) return r > 5.4 ? "inlay_" + HUE[Math.min(6, (int) ((a - 3) / 11.8))] : "floor2_lab"; }
            if (r < 2.3) return "ivory_tile"; if (r < 3.3) return "floor2_lab";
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

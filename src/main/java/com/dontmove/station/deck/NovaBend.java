package com.dontmove.station.deck;

import com.dontmove.core.Room;

import static com.dontmove.station.deck.NovaBendKit.*;

/**
 * Asterion Nova: The Bend, a crooked harbour street at night, and the five little bridges. Lantern Row runs east from the Round Hall
 * under the houses of its north side; at the corner hangs the Corner Clock; the Kite Walk runs south to the reactor beneath a paper
 * dragon. Houses are pictures one block deep, everything that can be walked on is the street itself.
 */
final class NovaBend {
    private NovaBend() {}

    static void build(Deck d) {
        View v = new View(d, Room.ATRIUM, "dressing");
        arcade(v);
        NovaBendRow.build(v); NovaBendWalk.build(v); sky(v); NovaBendRow.hanger(v);
        paving(v);
        NovaBendBridges.build(v);
    }

    /** Open to the stars: over the clock, over the length of the kite's flight and in uneven panes along the row. */
    private static boolean open(int x, int z) {
        if (x >= 30 && x <= 35 && z >= -9 && z <= -5) return true;
        if (z >= -3 && z <= 24 && x >= 31 && x <= 35) return true;
        return z >= -8 && z <= -6 && (x >= 9 && x <= 13 || x >= 15 && x <= 18 || x >= 27 && x <= 28);
    }
    private static void sky(View v) {
        // the walls above the houses and the ceiling are the night behind them
        for (int x = 7; x <= 41; x++) for (int z = -16; z <= 33; z++) {
            if (Frame.zone(x, z) != null || !(bend(x + 1, z) || bend(x - 1, z) || bend(x, z + 1) || bend(x, z - 1))) continue;
            for (int y = F + 5; y < SKY; y++) { Spec b = v.get(x, y, z); if (b == null || b.def == null || !b.opaque()) continue; String id = b.def.id; if (id.equals("wall_atrium") || id.equals("panel_atrium") || id.equals("strip_atrium")) v.set(x, y, z, y > F + 8 && hash(x + z, y, 29) == 0 ? "lamp_cool" : "titanium_tile"); }
        }
        // what is left of the plain wall at street level becomes panelling in the colour of its quarter
        for (int x = 7; x <= 41; x++) for (int z = -16; z <= 33; z++) for (int y = F + 1; y < F + 5; y++) {
            if (Frame.zone(x, z) != null || !(bend(x + 1, z) || bend(x - 1, z) || bend(x, z + 1) || bend(x, z - 1))) continue; Spec b = v.get(x, y, z); if (b == null || b.def == null || !b.def.id.equals("wall_atrium") && !b.def.id.equals("panel_atrium")) continue;
            boolean row = x < 30; int h = y - F; v.set(x, y, z, h == 1 ? row ? "wood_dark" : z > 24 ? "panel_reactor" : "panel_lounge" : h == 4 ? row ? "wood_dark" : "titanium_panel" : row ? "wall_cafeteria" : z > 24 ? "wall_reactor" : "wall_lounge");
        }
        for (int x = 8; x < 40; x++) for (int z = -14; z < 32; z++) {
            if (!bend(x, z)) continue;
            if (open(x, z)) { v.set(x, SKY, z, null); boolean rib = z > -4 ? Math.floorMod(z, 7) == 3 : x < 30 && x == 16; v.set(x, SKY + 1, z, rib ? "titanium" : null); v.set(x, SKY + 2, z, "glass_clear"); continue; }
            boolean by = false; for (String f : Defs.DIRS) by |= open(x + View.dx(f), z + View.dz(f));
            v.set(x, SKY, z, by ? "titanium_panel" : hash(x, z, 17) == 0 ? "lamp_cool" : "titanium_tile"); if (by) v.set(x, SKY + 1, z, "titanium");
        }
    }

    /** The ducts are the first floor of the houses on the north and east side: a timber soffit below, windows along the street, gardens on top. */
    private static void arcade(View v) {
        for (int x = 8; x < 40; x++) for (int z = -14; z < 32; z++) {
            if (!bend(x, z) || !duct(v, x, z)) continue; boolean south = z > -9; int m = south ? Math.floorMod(z, 5) : Math.floorMod(x, 5); boolean corner = x >= 36 && z < -9;
            if (!shaft(x, z) && !sweep(x, 71, z) && z < 26) {
                boolean edge = south ? x == 36 : z == -10, mid = south ? x == 38 : z == -12;
                soft(v, x, 71, z, edge && !corner ? "strip_" + (south ? "lounge" : "cafeteria") + (south ? "[axis=z]" : "[axis=x]") : m == 0 ? "wood_dark" : mid && m == 2 ? "lamp_warm" : south ? "titanium_panel" : "wood");
            }
            // garden along the street edge of the duct roof
            if (z < 26 && (south ? x <= 37 : z >= -11 && x < 36)) { boolean edge = south ? x == 36 : z == -10; soft(v, x, 76, z, edge ? "planter_wood" : "moss"); if (hash(x, z, 6) != 0) soft(v, x, 77, z, edge ? hash(x, z, 4) == 0 ? "leaves_magenta" : hash(x, z, 4) == 1 ? "fern" : "leaves_green" : "leaves_deep"); }
        }
        // upper storeys over the arcade, uneven houses; the corner stays free for the clock
        upper(v, true, 8, 12, "wall_cafeteria", "wood_dark", "cafeteria"); upper(v, true, 13, 19, "wall_medical", "ivory_panel", "medical"); upper(v, true, 20, 23, "wood", "wood_dark", "command"); upper(v, true, 24, 28, "wall_lounge", "titanium_panel", "lounge");
        upper(v, false, -3, 1, "wall_comms", "titanium_panel", "comms"); upper(v, false, 2, 8, "wall_lab", "ivory_panel", "lab"); upper(v, false, 12, 16, "wood", "wood_dark", "cafeteria"); upper(v, false, 17, 21, "wall_life", "titanium_panel", "life"); upper(v, false, 22, 25, "wall_reactor", "wood_dark", "reactor");
    }
    private static void upper(View v, boolean ew, int a0, int a1, String body, String trim, String k) {
        for (int a = a0; a <= a1; a++) for (int y = 72; y < 76; y++) {
            int x = ew ? a : 35, z = ew ? -9 : a; boolean post = a == a0 || a == a1;
            soft(v, x, y, z, y == 75 || y == 72 ? trim : post ? body : (a - a0) % 2 == 1 ? hash(a, a0, 4) == 0 ? "titanium_tile" : "lamp_warm" : body);
        }
    }

    // ------------------------------------------------------------------ paving
    /** Middle of the winding stream of light in the paving: distance from it for a cell, and how far along. */
    private static final double[][] WAY = way();
    private static double[][] way() {
        java.util.List<double[]> l = new java.util.ArrayList<>();
        for (double x = 5; x < 29; x += .25) l.add(new double[]{x, -9.6 + 1.9 * Math.sin((x - 6) * .42)});
        double[] a = l.get(l.size() - 1); for (double k = 0; k <= 1; k += .02) l.add(new double[]{(1 - k) * (1 - k) * a[0] + 2 * k * (1 - k) * 37.5 + k * k * 36.4, (1 - k) * (1 - k) * a[1] + 2 * k * (1 - k) * -10.5 + k * k * 0});
        for (double z = 0; z < 33; z += .25) l.add(new double[]{34.6 + 1.8 * Math.cos(z * .36), z});
        return l.toArray(new double[0][]);
    }
    private static double off(int x, int z) { double b = 99; for (double[] p : WAY) b = Math.min(b, Math.hypot(x + .5 - p[0], z + .5 - p[1])); return b; }
    private static void paving(View v) {
        v.cells((x, z) -> {
            if (!bend(x, z)) return null; double r = off(x, z), c = Math.hypot(x + .5 - 33.5, z + .5 + 7.5); String s; boolean row = z < -4 && x < 30, end = z > 24;
            String k = row ? "cafeteria" : end ? "reactor" : z < -3 ? "command" : "lounge", stone = row ? "floor_cafeteria" : "floor_atrium", dark = row ? "wood_dark" : end ? "floor2_reactor" : "floor2_lounge";
            if (c < 5.4) { double a = (Math.atan2(z + .5 + 7.5, x + .5 - 33.5) + Math.PI) / Math.PI * 6; s = c < 2 ? "titanium_tile" : c > 4.3 ? Math.abs(a - Math.rint(a)) < .24 ? "inlay_command" : "floor2_command" : c > 3.4 ? "ivory_tile" : "floor2_command"; }
            else if (r < .5) s = "inlay_" + k; else if (r < 1.7) s = dark; else if (Frame.rim(x, z) == 1) s = "titanium_tile"; else s = hash(x / 2, z / 2, 5) == 0 ? "floor2_atrium" : stone;
            v.floor(x, z, s); return null;
        });
    }
}

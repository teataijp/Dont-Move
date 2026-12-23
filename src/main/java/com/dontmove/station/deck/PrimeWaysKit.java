package com.dontmove.station.deck;

import com.dontmove.core.Plan;

/** Shared pieces of the boulevards and bridges of Asterion Prime: vaults, rows of furniture, trees, kiosks, duct dressing. */
final class PrimeWaysKit {
    static final int F = Deck.F, UP = View.UP;
    /** First zone that belongs to the boulevards; the Great Hall shares their room but is drawn elsewhere. */
    static final int FIRST = 14;
    private PrimeWaysKit() {}

    static boolean mine(int x, int z) { Plan.Zone q = Frame.zone(x, z); return q != null && q.index >= FIRST; }
    static String face(String id, String f) { return id + "[facing=" + f + "]"; }
    /** Mirror-free distance from the middle line of an 18 wide boulevard, 0..8. */
    static int side(int c) { return c < 0 ? -1 - c : c; }
    /** Window piers and ribs share one six block rhythm. */
    static boolean rib(int c) { int m = Math.floorMod(c, 6); return m == 0 || m == 5; }
    /** Space the carriages and their riders sweep, on both boulevards that carry them. */
    static boolean sweep(int x, int y, int z) { int i = side(x); return i >= 3 && i <= 5 && y >= 67 && y < 73 && (z >= -45 && z < -13 || z >= 50 && z <= 78); }
    static boolean shaft(int x, int z) { for (int[] g : Ducts.PRIME_VENT) if (Math.abs(g[0] - x) < 2 && Math.abs(g[1] - z) < 2) return true; return false; }

    // ------------------------------------------------------------------ vault
    /** Lowest block of a rib by distance from the middle. */
    private static final int[] LOW = {81, 81, 81, 81, 80, 80, 79, 77, 74};
    /** A barrel vault over an 18 wide, 18 high boulevard: glass along the spine, coffers with light, ribs that land on the piers. */
    static void vault(View v, String zone, boolean alongX, String k, String body, String coffer) {
        int c = F + 18;
        v.cells((x, z) -> {
            if (!View.inZone(x, z, zone)) return null; int a = alongX ? x : z, i = alongX ? side(z - 18) : side(x); boolean rib = rib(a), sky = i <= 2 && !rib; String across = alongX ? "z" : "x", along = alongX ? "x" : "z"; int m = Math.floorMod(a, 6);
            v.set(x, c, z, sky ? "glass_clear" : i == 3 ? "strip_" + k + "[axis=" + along + "]" : rib ? body : i == 5 && (m == 2 || m == 3) ? "lamp_warm" : i == 5 || i == 4 ? coffer : "ivory_tile");
            if (sky) { v.set(x, c + 1, z, null); v.set(x, c + 2, z, m == 1 || m == 4 ? "titanium" : "glass_clear"); }
            if (i >= 7) v.set(x, c - 1, z, coffer); if (i == 8) v.set(x, c - 2, z, coffer);
            if (rib) for (int y = LOW[i]; y < c; y++) if (v.free(x, y, z)) v.set(x, y, z, y == LOW[i] ? i == 8 ? "titanium" : i == 7 ? body : "strip_" + k + "[axis=" + across + "]" : body);
            return null;
        });
    }

    // ------------------------------------------------------------------ rows of furniture
    /** One piece per letter, standing on y and looking at f. See the switch for the alphabet. */
    static void item(View v, int x, int y, int z, String f, char c, String k) {
        switch (c) {
            case '.', '#', ' ' -> {}
            case 'b' -> v.put(x, y, z, face("bench", f));
            case 'o' -> v.put(x, y, z, face("sofa_" + k, f));
            case 'h' -> v.put(x, y, z, face("chair", f));
            case 's' -> { v.shelf(x, y, z, f, false); }
            case 'S' -> { v.shelf(x, y, z, f, true); v.shelf(x, y + 1, z, f, false); }
            case 'd', 'D' -> { v.put(x, y, z, face("drawers", f)); if (c == 'D') v.weapon(x, y + 1, z); else v.prop(x, y + 1, z); }
            case 'C' -> { v.put(x, y, z, face("counter_" + k, f)); v.prop(x, y + 1, z); }
            case 'n' -> v.put(x, y, z, face("counter_" + k, f));
            case 'k' -> { v.put(x, y, z, face("bookcase", f)); v.put(x, y + 1, z, face("bookcase", f)); }
            case 'w' -> { v.put(x, y, z, face("bottle_shelf", f)); v.put(x, y + 1, z, face("bottle_shelf", f)); }
            case 'l' -> { v.put(x, y, z, face("locker", f)); v.put(x, y + 1, z, face("locker", f)); }
            case 'c' -> v.put(x, y, z, face("console_" + k, f));
            case 'm' -> { v.put(x, y, z, face("rack_" + k, f)); v.put(x, y + 1, z, "screen_" + k); }
            case 'r' -> { v.put(x, y, z, face("rack_" + k, f)); v.put(x, y + 1, z, face("rack_" + k, f)); }
            case 'p' -> { v.put(x, y, z, "planter_ivory"); v.put(x, y + 1, z, "leaves_green"); if (y == F) v.put(x, y + 2, z, "leaves_deep"); }
            case 'v' -> { v.put(x, y, z, "planter_ivory"); v.put(x, y + 1, z, "leaves_magenta"); if (y == F) v.put(x, y + 2, z, "leaves_magenta"); }
            case 'y' -> { v.put(x, y, z, "planter_ivory"); v.put(x, y + 1, z, "leaves_amber"); if (y == F) v.put(x, y + 2, z, "leaves_amber"); }
            case 'f' -> { v.put(x, y, z, "planter_ivory"); v.put(x, y + 1, z, new String[]{"flower_magenta", "fern", "flower_white", "flower_violet", "fern"}[Math.floorMod(x * 3 + z * 7, 5)]); }
            case 'g' -> { v.put(x, y, z, "planter_ivory"); v.put(x, y + 1, z, "leaves_deep"); }
            case 't' -> { v.put(x, y, z, "table_ivory"); v.put(x, y + 1, z, "lantern"); }
            case 'e' -> { v.put(x, y, z, "table_low"); v.prop(x, y + .5, z); }
            case 'T' -> { v.put(x, y, z, "table_ivory"); v.prop(x, y + 1, z); }
            case 'x' -> v.put(x, y, z, "crate");
            case 'X' -> { v.put(x, y, z, "crate"); v.put(x, y + 1, z, "crate"); }
            case 'B' -> v.put(x, y, z, "barrel");
            case 'q' -> { v.put(x, y, z, "tank_cap"); for (int i = 1; i < 5; i++) v.put(x, y + i, z, "tank_" + (k.equals("lab") || k.equals("medical") || k.equals("life") || k.equals("waste") || k.equals("reactor") ? k : "life")); v.put(x, y + 5, z, "tank_top"); }
            case 'L' -> { v.put(x, y, z, "titanium"); v.put(x, y + 1, z, "strip_" + k); v.put(x, y + 2, z, "strip_" + k); v.put(x, y + 3, z, "titanium_slab"); }
            case 'P' -> { v.put(x, y, z, "panel_" + k); v.put(x, y + 1, z, "partition"); v.put(x, y + 2, z, "partition"); }
            case 'W' -> { v.put(x, y, z, "titanium"); v.put(x, y + 1, z, "screen_" + k); v.put(x, y + 2, z, "screen_" + k); v.put(x, y + 3, z, "panel_" + k); }
            case 'M' -> { v.put(x, y, z, "planter_ivory"); v.put(x, y + 1, z, "moss"); v.put(x, y + 2, z, "moss"); v.put(x, y + 3, z, "ivory_slab"); }
            default -> v.bad("item " + c, x, y, z, "unknown letter");
        }
    }
    /** A run of pieces in the direction (dx, dz). */
    static void row(View v, int x, int y, int z, int dx, int dz, String f, String k, String s) { for (int i = 0; i < s.length(); i++) item(v, x + dx * i, y, z + dz * i, f, s.charAt(i), k); }

    /** Console, drawers with a tool on top and a lit panel: chest-high cover that belongs somewhere. */
    static void kiosk(View v, int x, int z, String f, String k) {
        String s = View.cw(f); int a = View.dx(s), b = View.dz(s);
        v.put(x, z, face("console_" + k, f)); item(v, x + a, F, z + b, f, 'D', k); v.prop(x + a + .25, F + 1, z + b + .2);
        v.put(x - a, z - b, "titanium_panel"); v.put(x - a, F + 1, z - b, "screen_" + k); v.put(x - a, F + 2, z - b, "titanium_slab");
    }

    // ------------------------------------------------------------------ green
    /** Leaves keep off carriages, galleries, stairs, ducts and grate shafts. */
    static void leaf(View v, int x, int y, int z, String s) {
        if (y < F + 3 || !mine(x, z) || v.get(x, y, z) != null || v.d.sealed(x, y, z) || shaft(x, z) && y < 72 || sweep(x, y, z)) return;
        if (y >= UP - 1 && y < UP + 3 && (v.get(x, UP - 1, z) != null && !v.get(x, UP - 1, z).def.leaves || v.d.stairs.contains(Deck.key(x, 0, z)))) return;
        v.set(x, y, z, s);
    }
    private static double sq(double a) { return a * a; }
    /** A crown of overlapping lobes; h is half its height. */
    static void crown(View v, double x, double top, double z, String leaf, double r, double h, int seed) {
        for (int l = 0; l < 7; l++) {
            double a = l * 2.4 + seed, q = l == 0 ? 0 : r * .55, cx = x + Math.cos(a) * q, cz = z + Math.sin(a) * q, cy = top + (l == 0 ? h * .6 : (Math.floorMod(l * 3 + seed, 3) - .8) * h * .4), w = l == 0 ? r * .62 : r * .47, e = h * .62;
            for (int X = (int) Math.floor(cx - w); X <= cx + w; X++) for (int Z = (int) Math.floor(cz - w); Z <= cz + w; Z++) for (int Y = (int) Math.floor(cy - e); Y <= cy + e; Y++) {
                double d = sq((X - cx) / w) + sq((Z - cz) / w) + sq((Y - cy) / e); if (d < 1 && (d < .7 || v.rnd.nextInt(4) > 0)) leaf(v, X, Y, Z, leaf);
            }
        }
    }
    static void trunk(View v, int x, int z, int h) { for (int y = F + 1; y <= F + h; y++) if (v.free(x, y, z)) v.set(x, y, z, "bark"); }
    /** Planting between two corners: fern, flowers and low leaves in a raised bed. */
    static void bed(View v, int x0, int z0, int x1, int z1, String planter, String accent) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) { v.put(x, z, planter); int c = Math.floorMod(x * 7 + z * 5, 9); v.put(x, F + 1, z, c < 3 ? "fern" : c < 5 ? accent : c == 5 ? "leaves_deep" : c == 6 ? "flower_white" : c == 7 ? "fern" : "leaves_green"); }
    }

    /** Ducts that cross a boulevard are clad as beams: a line of light, fielded panels, a hanging garden on top and trailing green. */
    static void ducts(View v, String zone, String leaf, String body, String panel, String k) {
        v.cells((x, z) -> {
            if (!View.inZone(x, z, zone) || !v.d.ducts.contains(Deck.key(x, 0, z))) return null; int y = Deck.DUCT + 3; boolean edge = false;
            for (String f : Defs.DIRS) {
                int X = x + View.dx(f), Z = z + View.dz(f); if (!View.inZone(X, Z, zone) || v.d.ducts.contains(Deck.key(X, 0, Z))) continue; edge = true; boolean ew = View.dz(f) != 0; int c = ew ? side(X) : Z, m = Math.floorMod(c, 6);
                for (int i = Deck.DUCT; i < y; i++) if (v.free(X, i, Z)) v.set(X, i, Z, i == Deck.DUCT ? "strip_" + k + "[axis=" + (ew ? "x" : "z") + "]" : m == 0 || m == 5 ? body : panel);
                if (v.free(X, y, Z)) v.set(X, y, Z, "planter_titanium"); if (v.free(X, y + 1, Z)) v.set(X, y + 1, Z, Math.floorMod(x * 3 + z * 5, 4) == 0 ? leaf : "leaves_green");
                if (!sweep(X, 72, Z) && v.get(X, UP - 1, Z) == null && Math.floorMod(x * 5 + z * 3, 7) < 3) { int n = 1 + Math.floorMod(x * 7 + z * 11, 3); for (int i = 0; i < n; i++) if (v.free(X, 72 - i, Z)) v.set(X, 72 - i, Z, i == n - 1 ? "vine_low" : "vine"); }
            }
            if (!edge && v.free(x, y, z)) { v.set(x, y, z, "soil"); v.set(x, y + 1, z, "leaves_deep"); } else if (v.free(x, y, z)) { v.set(x, y, z, "soil"); if (v.free(x, y + 1, z)) v.set(x, y + 1, z, "leaves_green"); }
            return null;
        });
    }
    /** Lit water let into the floor, flush, so it can be walked on. */
    static void pool(View v, int x, int z) { v.set(x, F - 1, z, "water_block"); v.set(x, F - 2, z, "inlay_atrium"); }
}

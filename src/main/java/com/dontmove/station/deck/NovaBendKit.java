package com.dontmove.station.deck;

import com.dontmove.core.Plan;

/** Shared pieces of The Bend: a frame for drawing along a wall, shopfronts, house fronts above them, awnings, trees. */
final class NovaBendKit {
    static final int F = Deck.F, SKY = F + 14, DUCT = Deck.GRATE;
    private NovaBendKit() {}

    static boolean mine(int x, int z) { Plan.Zone q = Frame.zone(x, z); return q != null && q.index >= 14; }
    static boolean bend(int x, int z) { return View.inZone(x, z, "The Bend"); }
    static boolean shaft(int x, int z) { return x >= 27 && x <= 29 && z >= -13 && z <= -11 || x >= 37 && x <= 39 && z >= 17 && z <= 19; }
    /** Space the carriage takes along its beam. */
    static boolean sweep(int x, int y, int z) { return y >= 67 && y < 72 && (z >= -9 && z <= -7 && x <= 34 || x >= 32 && x <= 34 && z >= -9 && z <= 30); }
    static boolean duct(View v, int x, int z) { return v.d.ducts.contains(Deck.key(x, 0, z)); }
    static String face(String id, String f) { return id + "[facing=" + f + "]"; }
    static int hash(int a, int b, int n) { return Math.floorMod(a * 7 + b * 13 + a * b * 3, n); }
    static void soft(View v, int x, int y, int z, String s) { if (v.free(x, y, z)) v.set(x, y, z, s); }

    /** One long wall of the street: a runs along it, d is the distance from it (0 is the wall itself, 1 the first free cell). */
    record Side(View v, boolean ew, int wall, int out) {
        int x(int a, int d) { return ew ? a : wall + out * d; }
        int z(int a, int d) { return ew ? wall + out * d : a; }
        String f() { return ew ? out > 0 ? "south" : "north" : out > 0 ? "east" : "west"; }
        String back() { return View.opp(f()); }
        String axis() { return ew ? "[axis=x]" : "[axis=z]"; }
        void put(int a, int y, int d, String s) { v.put(x(a, d), y, z(a, d), s); }
        void soft(int a, int y, int d, String s) { NovaBendKit.soft(v, x(a, d), y, z(a, d), s); }
        /** Repaints the solid wall; openings, windows and light bars of doors stay. */
        void paint(int a, int y, String s) {
            Spec b = v.get(x(a, 0), y, z(a, 0)); if (b == null || b.def == null || !b.opaque()) return; String id = b.def.id;
            if (id.equals("wall_atrium") || id.equals("panel_atrium") || id.equals("titanium_tile") || id.equals("strip_atrium")) v.set(x(a, 0), y, z(a, 0), s);
        }
        void row(int a, int d, String k, String items) { for (int i = 0; i < items.length(); i++) PrimeWaysKit.item(v, x(a + i, d), F, z(a + i, d), f(), items.charAt(i), k); }

        /** Shopfront between two piers at a0 and a1: goods along the wall, a counter row before them, light under the lintel. */
        void shop(int a0, int a1, String k, String body, String trim, String goods, String front) {
            for (int a : new int[]{a0, a1}) for (int y = F; y < F + 4; y++) soft(a, y, 1, y == F ? "titanium" : y == F + 3 ? "strip_" + k : trim);
            for (int a : new int[]{a0, a1}) { int x = x(a, 2), z = z(a, 2); if (mine(x, z) && !v.d.reserved.contains(Deck.key(x, 0, z))) soft(a, F + 2, 2, face("sconce", f())); }
            for (int a = a0 + 1; a < a1; a++) { paint(a, F + 1, "panel_" + k); paint(a, F + 2, "wall_" + k); paint(a, F + 3, (a - a0) % 2 == 1 ? "lamp_warm" : body); }
            row(a0 + 1, 1, k, goods); if (front != null) row(a0 + 1, 2, k, front);
            for (int a = a0; a <= a1; a++) soft(a, F + 4, 1, a == a0 || a == a1 ? trim : "strip_" + k + axis());
        }
        /** Striped cloth over the pavement, deeper below the arcade than where it would hide the sky. */
        void awning(int a0, int a1, String k) {
            for (int a = a0; a <= a1; a++) { String s = (a - a0) % 2 == 0 ? "wall_" + k + "_slab" : "ivory_slab"; put(a, F + 3, 2, s + "[type=top]"); if (duct(v, x(a, 3), z(a, 3))) put(a, F + 3, 3, s + "[type=bottom]"); }
        }
        /**
         * House front from the lintel to its eaves: lit and sleeping windows, sills, a roof with an overhang. Pure picture, one block
         * deep; ledges never exceed two cells.
         */
        void house(int a0, int a1, String body, String trim, String k, int top, int seed) {
            for (int a = a0; a <= a1; a++) {
                boolean post = a == a0 || a == a1;
                for (int y = F + 5; y <= top; y++) {
                    int r = (y - F - 5) % 4; boolean win = !post && ((a - a0) % 2 == 1 || a1 - a0 < 4) && y < top;
                    soft(a, y, 1, post ? trim : r == 3 || y == top ? trim : r == 0 ? hash(a, y, 3) == 0 ? "panel_" + k : body : !win ? body : hash(a + seed, (y - F) / 4, 5) < 3 ? "lamp_warm" : "titanium_tile");
                }
                soft(a, top + 1, 1, face(trim.equals("wood_dark") || trim.equals("wood") ? "wood_stairs" : trim.startsWith("ivory") ? "ivory_stairs" : trim.startsWith("alu") ? "alu_stairs" : "titanium_stairs", back()));
            }
        }
        /** Flower box or balcony one cell deep before a house front. */
        void balcony(int a0, int a1, int y, String leaf) {
            for (int a = a0; a <= a1; a++) { if (sweep(x(a, 2), y, z(a, 2))) continue; soft(a, y, 2, "planter_wood"); soft(a, y + 1, 2, (a - a0) % 3 == 1 ? "fern" : leaf); if (hash(a, y, 3) != 0 && !sweep(x(a, 2), y - 1, z(a, 2))) soft(a, y - 1, 2, "vine_low"); }
        }
    }

    // ------------------------------------------------------------------ green
    static void leaf(View v, int x, int y, int z, String s) { if (y < F + 3 || !mine(x, z) || v.get(x, y, z) != null || v.d.sealed(x, y, z) || shaft(x, z) && y < 72 || sweep(x, y, z)) return; v.set(x, y, z, s); }
    /** Crown of overlapping lobes; r is its radius, h half its height. */
    static void crown(View v, double x, double top, double z, String leaf, double r, double h, int seed) {
        for (int l = 0; l < 8; l++) {
            double a = l * 2.4 + seed, q = l == 0 ? 0 : r * .55, cx = x + Math.cos(a) * q, cz = z + Math.sin(a) * q, cy = top + (l == 0 ? h * .5 : (Math.floorMod(l * 3 + seed, 3) - .9) * h * .45), w = l == 0 ? r * .62 : r * .47, e = h * .6;
            for (int X = (int) Math.floor(cx - w); X <= cx + w; X++) for (int Z = (int) Math.floor(cz - w); Z <= cz + w; Z++) for (int Y = (int) Math.floor(cy - e); Y <= cy + e; Y++) {
                double p = (X - cx) / w, s = (Z - cz) / w, t = (Y - cy) / e, d = p * p + s * s + t * t; if (d < 1 && (d < .7 || hash(X + Y, Z, 4) > 0)) leaf(v, X, Y, Z, leaf);
            }
        }
    }
}

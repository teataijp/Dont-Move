package com.dontmove.station.deck;


/** Building pieces for Cargo, Waste and Hydroponics. */
final class YardKit {
    static final int F = View.F, UP = View.UP;
    private YardKit() {}
    // ---- shared pieces
    static boolean is(View v, int x, int y, int z, String prefix) { Spec s = v.get(x, y, z); return s != null && s.def != null && s.def.id.startsWith(prefix); }
    /** Draws only into empty air of the room or its walls' inner air. */
    static void air(View v, int x, int y, int z, String s) { if (v.get(x, y, z) == null && Frame.zone(x, z) != null) v.set(x, y, z, s); }
    /** Hanging growth below a block. */
    static void vine(View v, int x, int y, int z, int n) { for (int k = 0; k < n; k++) { if (v.get(x, y - k, z) != null) return; air(v, x, y - k, z, k == n - 1 ? "vine_low" : "vine"); } }
    static void rodUp(View v, int x, int y, int z) { for (; y < 100 && v.free(x, y, z) && v.get(x, y, z) == null; y++) v.set(x, y, z, "rod"); }
    /** Makes the ducts part of the room: light tubes along the low edge, saddles and hangers from the roof. */
    static void ductTrim(View v) {
        v.cells((x, z) -> {
            if (!v.d.ducts.contains(Deck.key(x, 0, z))) return null; int top = Frame.ceil(Frame.zone(x, z));
            for (String f : Defs.DIRS) {
                int X = x + View.dx(f), Z = z + View.dz(f), k = f.equals("north") || f.equals("south") ? x : z; if (Frame.zone(X, Z) == null || v.d.ducts.contains(Deck.key(X, 0, Z))) continue; int m = Math.floorMod(k, 8);
                if (m != 0 && m != 4) { if (v.get(X, Deck.GRATE, Z) == null) v.set(X, Deck.GRATE, Z, "neon_" + v.k + "[facing=" + f + ",half=bottom]"); }
                else if (m == 0) { air(v, x, Deck.DUCT + 3, z, "hazard"); for (int y = Deck.DUCT + 4; y < top; y++) air(v, x, y, z, "titanium_rib"); }
                if (m != 0) air(v, x, Deck.DUCT + 3, z, "titanium_slab");
            }
            return null;
        });
    }
    /** Work light on a rod. */
    static void lamp(View v, int x, int y, int z, String s) { if (v.get(x, y, z) != null) return; v.set(x, y, z, s); rodUp(v, x, y + 1, z); }
}

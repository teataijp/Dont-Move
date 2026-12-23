package com.dontmove.station.deck;

import com.dontmove.core.Room;

/** The western pavilions of Asterion Prime: the botanical palace, the harbour hall and the foundry. */
final class PrimeWest {
    static final int F = View.F, UP = View.UP;
    private PrimeWest() {}
    static void build(Deck d) {
        PrimeWestHydro.build(new View(d, Room.HYDROPONICS, "dressing"));
        PrimeWestCargo.build(new View(d, Room.CARGO, "engineering"));
        PrimeWestWaste.build(new View(d, Room.WASTE, "engineering"));
    }

    // ---- shared pieces
    static boolean is(View v, int x, int y, int z, String prefix) { Spec s = v.get(x, y, z); return s != null && s.def != null && s.def.id.startsWith(prefix); }
    /** Draws only into empty air of the room or its walls' inner air. */
    static void air(View v, int x, int y, int z, String s) { if (v.get(x, y, z) == null && Frame.zone(x, z) != null) v.set(x, y, z, s); }
    /** Leaf cloud with a loose edge. */
    static void blob(View v, double cx, double cy, double cz, double rx, double ry, double rz, int low, int high, String leaf) {
        for (int x = (int) (cx - rx - 1); x <= cx + rx + 1; x++) for (int y = (int) (cy - ry - 1); y <= cy + ry + 1; y++) for (int z = (int) (cz - rz - 1); z <= cz + rz + 1; z++) {
            double e = Math.pow((x - cx) / rx, 2) + Math.pow((y - cy) / ry, 2) + Math.pow((z - cz) / rz, 2); int c = v.rnd.nextInt(10);
            if (e > 1 || e < .22 || e > .72 && c < 3 || y < low || y > high) continue; air(v, x, y, z, leaf);
        }
    }
    /** Straight limb of bark between two points, laid along its main axis. */
    static void limb(View v, double x0, double y0, double z0, double x1, double y1, double z1) {
        double n = Math.max(Math.abs(x1 - x0), Math.max(Math.abs(y1 - y0), Math.abs(z1 - z0))); String ax = Math.abs(y1 - y0) >= n ? "y" : Math.abs(x1 - x0) >= n ? "x" : "z";
        for (int i = 0; i <= n; i++) { int x = (int) Math.floor(x0 + (x1 - x0) * i / n + .5), y = (int) Math.floor(y0 + (y1 - y0) * i / n + .5), z = (int) Math.floor(z0 + (z1 - z0) * i / n + .5); if (Frame.zone(x, z) != null && (v.get(x, y, z) == null || is(v, x, y, z, "leaves"))) v.set(x, y, z, "bark[axis=" + ax + "]"); }
    }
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

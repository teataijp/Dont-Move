package com.dontmove.station.deck;

import com.dontmove.core.Plan;
import com.dontmove.core.Room;

/** The bow of Asterion Prime: Command, Communications and the Lounge, one file each. Shared pieces live here. */
final class PrimeBow {
    static final int F = View.F, UP = View.UP;
    private PrimeBow() {}

    static void build(Deck d) {
        PrimeBowCommand.build(new View(d, Room.COMMAND, "command"));
        PrimeBowComms.build(new View(d, Room.COMMUNICATIONS, "office"));
        PrimeBowLounge.build(new View(d, Room.LOUNGE, "recreation"));
    }

    /** Lowers the floor by depth blocks and lines the sides. */
    static void sink(View v, int x0, int z0, int x1, int z1, int depth, String floor, String side) {
        for (int x = x0 - 1; x <= x1 + 1; x++) for (int z = z0 - 1; z <= z1 + 1; z++) {
            boolean in = x >= x0 && x <= x1 && z >= z0 && z <= z1;
            for (int y = 1; y < depth; y++) v.set(x, F - 1 - y, z, in ? null : side);
            v.set(x, F - 1 - depth, z, in ? floor : side);
            if (in) v.set(x, F - 1, z, null);
        }
    }
    /** Something on a surface at any height, with an item spot on it. */
    static void top(View v, int x, int y, int z, String block, double height, boolean gun) { v.put(x, y, z, block); if (gun) v.weapon(x, y + height, z); else v.prop(x, y + height, z); }
    /** Wide display in a dark frame, one block proud of the wall. */
    static void framed(View v, int x0, int z0, int x1, int z1, int y, int h) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) for (int i = 0; i < h; i++) { boolean end = x == x0 && z == z0 || x == x1 && z == z1; v.put(x, y + i, z, end || i == h - 1 ? "titanium_panel" : "screen_" + v.k); }
    }
    static int hash(int x, int z) { int h = x * 374761393 + z * 668265263; h = (h ^ h >>> 13) * 1274126177; return (h ^ h >>> 16) & 0x7FFFFFFF; }
    /** Clears the default beams so a room can hang its own. */
    static void noBeams(View v) {
        v.cells((x, z) -> { Plan.Zone q = Frame.zone(x, z); int y = Frame.ceil(q) - 1; Spec s = v.get(x, y, z); if (Math.floorMod(x, 8) == 0 && Frame.rim(x, z) > 2 && s != null) v.set(x, y, z, null); return null; });
    }
    /** Fills free cells only and never complains: for casing that has to run around ducts and columns. */
    static void soft(View v, int x0, int y0, int z0, int x1, int y1, int z1, String s) {
        for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) if (Frame.zone(x, z) != null && v.free(x, y, z)) v.set(x, y, z, s);
    }
    /** Casing along a sealed duct: rib, light and cornice, so that it reads as a beam of the building. */
    static void casing(View v, int x0, int z0, int x1, int z1, String mid, int every) {
        boolean ax = x0 != x1; String a = ax ? "[axis=x]" : "[axis=z]";
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            int i = Math.floorMod(ax ? x : z, every);
            soft(v, x, Deck.GRATE, z, x, Deck.GRATE, z, "titanium_rib" + a); soft(v, x, Deck.GRATE + 1, z, x, Deck.GRATE + 2, z, i == 0 ? "titanium_panel" : mid); soft(v, x, Deck.GRATE + 3, z, x, Deck.GRATE + 3, z, "strip_" + v.k + a); soft(v, x, Deck.GRATE + 4, z, x, Deck.GRATE + 4, z, "titanium_panel");
        }
    }
    /** Two by two pier from the floor to height h with light bars on two corners, bands and a capital. */
    static void pier(View v, int x, int z, int h, String body) {
        for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) for (int y = 0; y < h; y++) {
            String s = y == 0 ? "titanium" : y == 1 || y == 10 ? "titanium_panel" : y > 1 && y < 10 && i == j ? "strip_" + v.k : y >= h - 2 ? "titanium_rib" : y == h - 3 ? "inlay_" + v.k : body;
            if (v.free(x + i, F + y, z + j)) v.put(x + i, F + y, z + j, s);
        }
    }
    static String flip(String s) { return s.contains("facing=east") ? s.replace("facing=east", "facing=west") : s.replace("facing=west", "facing=east"); }
    /** Lit crown of 5 blocks across on a chain. */
    static void crown(View v, int x, int y, int z, int roof) {
        for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) { int a = Math.abs(i), b = Math.abs(j); if (a + b == 0 || a == 2 && b == 2 || a + b == 1 && false) continue; if (a == 2 || b == 2) v.put(x + i, y, z + j, a == 2 && b == 0 || a == 0 && b == 2 ? "chandelier" : "titanium_slab[type=top]"); else if (a == 0 || b == 0) v.put(x + i, y, z + j, "titanium_rib[axis=" + (b == 0 ? "x" : "z") + "]"); }
        v.put(x, y, z, "strip_" + v.k); v.put(x, y - 1, z, "chandelier"); for (int i = y + 1; i < roof && v.free(x, i, z); i++) v.set(x, i, z, "rod");
    }
    /** Window recesses beside stairs and galleries: level with them, so that nobody steps off into a slot behind the furniture. */
    static void niches(View v) {
        v.cells((x, z) -> {
            boolean stair = v.d.stairs.contains(Deck.key(x, 0, z)) && v.get(x, F, z) != null, deck = v.get(x, UP - 1, z) != null && Defs.boxes(v.get(x, UP - 1, z)).length > 0; if (!stair && !deck) return null;
            for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
                int a = x + i, b = z + j; if (Frame.zone(a, b) != null || !Frame.hull(a, b)) continue;
                if (stair) { for (int y = F + 1; y < UP && v.get(x, y, z) != null; y++) if (v.get(a, y, b) == null) v.set(a, y, b, "panel_" + v.k); }
                else if (v.get(a, UP - 1, b) == null) v.set(a, UP - 1, b, "titanium_tile");
            }
            return null;
        });
    }
}

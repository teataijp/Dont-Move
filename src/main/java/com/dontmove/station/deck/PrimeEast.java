package com.dontmove.station.deck;

import com.dontmove.core.Room;

/** The eastern pavilions of Asterion Prime: turbine hall, reactor rotunda and research court. This file holds what they share. */
final class PrimeEast {
    static final int F = View.F, UP = View.UP;
    private PrimeEast() {}
    static void build(Deck d) {
        PrimeEastTurbines.build(new View(d, Room.ENGINEERING, "engineering"));
        PrimeEastCore.build(new View(d, Room.REACTOR, "engineering"));
        PrimeEastLab.build(new View(d, Room.LABORATORY, "lab"));
    }

    interface Where { boolean at(int x, int z); }
    static boolean in(int x, int z, int x0, int z0, int x1, int z1) { return x >= x0 && x <= x1 && z >= z0 && z <= z1; }
    static boolean room(View v, int x, int z) { var q = Frame.zone(x, z); return q != null && q.room == v.room; }
    static String at(String b, String f) { return b + "[facing=" + f + "]"; }

    // ---- levels
    /** Walkway floor on every cell of the room that w accepts. */
    static void deck(View v, Where w, View.Cell floor) { v.cells((x, z) -> { if (w.at(x, z) && v.free(x, UP - 1, z)) v.set(x, UP - 1, z, floor.at(x, z)); return null; }); }
    /** Rails along every edge, a post in inner corners, and a beam under each edge. */
    static void edges(View v, Where w, String rail, View.Cell beam) {
        v.rails(rail);
        v.cells((x, z) -> {
            if (!w.at(x, z) || v.d.stairs.contains(Deck.key(x, 0, z))) return null;
            if (v.free(x, UP, z)) for (int k = 0; k < 4; k++) { int X = x + (k & 1) * 2 - 1, Z = z + (k & 2) - 1; if (room(v, X, Z) && !w.at(X, Z) && v.get(X, UP - 1, Z) == null && !v.d.stairs.contains(Deck.key(X, 0, Z)) && railed(v, X, z) && railed(v, x, Z)) { v.set(x, UP, z, rail); break; } }
            boolean ew = open(v, w, x - 1, z) || open(v, w, x + 1, z), ns = open(v, w, x, z - 1) || open(v, w, x, z + 1); if (!ew && !ns) return null;
            String b = beam.at(ew ? 1 : 0, x + z); if (b != null && v.free(x, UP - 2, z) && v.get(x, UP - 2, z) == null) v.set(x, UP - 2, z, b);
            return null;
        });
    }
    private static boolean railed(View v, int x, int z) { Spec s = v.get(x, UP, z); return s != null && s.def != null && s.def.id.startsWith("rail_"); }
    private static boolean open(View v, Where w, int x, int z) { return room(v, x, z) && !w.at(x, z) && !v.d.stairs.contains(Deck.key(x, 0, z)) && (v.get(x, UP - 1, z) == null || !v.get(x, UP - 1, z).opaque()); }
    /** Opens the solid flank of a flight: a lit stringer under the treads, hollow where a person fits below. */
    static void hollow(View v, int x, int z, String dir, int width, String accent, String lit) {
        int ax = View.dx(dir), az = View.dz(dir), px = az != 0 ? 1 : 0, pz = ax != 0 ? 1 : 0;
        for (int i = 0; i < 6; i++) for (int w = 0; w < width; w++) {
            int X = x + ax * i + px * w, Z = z + az * i + pz * w, top = UP - 1 - i;
            for (int y = F; y < top; y++) v.set(X, y, Z, y == top - 1 ? (i == 0 ? accent : lit) : i < 3 ? null : y == F ? "titanium" : accent);
        }
    }

    // ---- structure
    static void hang(View v, int x, int y, int z) { for (; y < 103 && v.free(x, y, z) && v.get(x, y, z) == null; y++) v.set(x, y, z, "rod"); }
    static void stack(View v, int x, int z, String... ids) { for (int i = 0; i < ids.length; i++) if (ids[i] != null) v.put(x, F + i, z, ids[i]); }
    static void air(View v, int x, int y, int z, String s) { if (v.get(x, y, z) == null && v.free(x, y, z) && room(v, x, z)) v.set(x, y, z, s); }
    /** Horizontal line of a pipe or beam through free air. */
    static void line(View v, int x0, int y, int z0, int x1, int z1, String s) { for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) air(v, x, y, z, s); }
    /** Glazed wall on a plinth: base course, panes, a lit head rail. Cells already standing are kept, so runs can meet. */
    static void glazing(View v, int x0, int z0, int x1, int z1, int h, String base, String pane, String head, String post, int every) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) { boolean p = Math.floorMod(x != x0 || x0 != x1 ? x - x0 : z - z0, every) == 0 || x == x1 && z == z1; for (int y = 0; y < h; y++) if (v.free(x, F + y, z)) v.set(x, F + y, z, y == 0 ? base : y == h - 1 ? head : p ? post : pane); }
    }
    /** Cuts a doorway through something drawn before and keeps it clear. */
    static void gate(View v, int x0, int z0, int x1, int z1, int h) { v.clear(x0, F, z0, x1, F + h - 1, z1); for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) { v.floor(x, z, "inlay_" + v.k); v.d.reserved.add(Deck.key(x, 0, z)); } }
    /** Liquid column between a floor cap and a lid, piped to whatever is above. */
    static void vessel(View v, int x, int z, int h, String stem) { v.put(x, F, z, "tank_cap"); for (int y = 1; y < h; y++) v.put(x, F + y, z, "tank_" + v.k); v.put(x, F + h, z, "tank_top"); if (stem != null) v.up(x, F + h + 1, z, stem); }
    static void lockers(View v, int x0, int z0, int x1, int z1, String facing) { for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) { v.put(x, F, z, at("locker", facing)); v.put(x, F + 1, z, at("locker", facing)); v.put(x, F + 2, z, "titanium_slab"); } }
    static void bed(View v, int x, int z, String planter, String plant) { v.put(x, z, planter); if (plant != null) v.put(x, F + 1, z, plant); }
    /** Refinishes the plain parts of the walls of a room. along counts in modules of six, 0 being the piers with the light bars. */
    interface Face { String at(int along, int y); }
    static void skin(View v, Face f) {
        v.cells((x, z) -> {
            for (String s : Defs.DIRS) {
                int X = x + View.dx(s), Z = z + View.dz(s); if (Frame.zone(X, Z) != null) continue; int a = Math.floorMod(View.dx(s) != 0 ? Z : X, 6);
                for (int y = F + 1; y < Frame.ceil(Frame.zone(x, z)) - 1; y++) { Spec b = v.get(X, y, Z); if (b != null && b.def != null && b.def.id.equals("wall_" + v.k)) { String n = f.at(a, y - F); if (n != null) v.set(X, y, Z, n); } }
            }
            return null;
        });
    }
    /** Straps and hangers that make a duct look carried. alongX: the duct runs east-west and the strap crosses it from b0 to b1. */
    static void straps(View v, boolean alongX, int b0, int b1, int... at) {
        for (int a : at) {
            for (int b = b0; b <= b1; b++) { int x = alongX ? a : b, z = alongX ? b : a; if (room(v, x, z) && v.free(x, F + 7, z) && v.get(x, F + 7, z) == null) v.set(x, F + 7, z, b == b0 || b == b1 ? "greeble" : "titanium_rib[axis=" + (alongX ? "z" : "x") + "]"); }
            hang(v, alongX ? a : b0, F + 12, alongX ? b0 : a); hang(v, alongX ? a : b1, F + 12, alongX ? b1 : a);
        }
    }
}

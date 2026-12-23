package com.dontmove.station.deck;

import com.dontmove.core.Room;

/** Asterion Nova: Cafeteria and Lounge, two fan-shaped rooms on the west side of the Round Hall, and what they share. */
final class NovaFan {
    static final int F = View.F, TOP = F + 13;
    private NovaFan() {}
    static void build(Deck d) { NovaFanCafeteria.build(new View(d, Room.CAFETERIA, "cafeteria")); NovaFanLounge.build(new View(d, Room.LOUNGE, "recreation")); }

    static String at(String b, String f) { return b + "[facing=" + f + "]"; }
    /** Distance of a cell from the middle of the Round Hall, the point both fans open from. */
    static double far(int x, int z) { return Math.hypot(x + 14.5 - 1, z + 9.5 - 1); }
    /** Bearing of a cell seen from there, in radians; grows from north over west to south. */
    static double bearing(int x, int z) { return Math.atan2(-(x + 13.5), -(z + 8.5)); }
    /** Sets a block only in free air inside a footprint. */
    static void soft(View v, int x, int y, int z, String s) { if (v.free(x, y, z) && Frame.zone(x, z) != null && Frame.zone(x, z).room == v.room) v.set(x, y, z, s); }
    /** Something with a flat top and an item spot on it. */
    static void top(View v, int x, int z, String block, boolean gun) { v.put(x, z, block); if (gun) v.weapon(x, F + 1, z); else v.prop(x, F + 1, z); }
    static void bed(View v, int x, int z, String plant, String box) { v.put(x, z, box); if (plant != null) v.put(x, F + 1, z, plant); }
    static void noBeams(View v) { v.cells((x, z) -> { Spec s = v.get(x, TOP - 1, z); if (Math.floorMod(x, 8) == 0 && Frame.rim(x, z) > 2 && s != null && !v.d.ducts.contains(Deck.key(x, 0, z))) v.set(x, TOP - 1, z, null); return null; }); }
    /** Hangs a lamp on a rod from the ceiling or duct above. */
    static void hang(View v, int x, int y, int z, String lamp) { v.put(x, y, z, lamp); for (int i = y + 1; i < TOP && v.free(x, i, z); i++) v.set(x, i, z, "rod"); }

    interface Skin { String at(int along, int y, int x, int z); }
    /** Refinishes the plain wall blocks that look into a room. along counts blocks outwards on the side walls and round the bend on the curved ones. */
    static void skin(View v, Skin f) {
        v.cells((x, z) -> {
            for (String s : Defs.DIRS) {
                int X = x + View.dx(s), Z = z + View.dz(s); if (Frame.zone(X, Z) != null) continue; double r = far(X, Z); boolean arc = r < 23.5 || r > 41.5; int a = (int) Math.floor(arc ? bearing(X, Z) * r : r);
                for (int y = F + 1; y < TOP - 1; y++) { Spec b = v.get(X, y, Z); if (b == null || b.def == null || !b.def.id.equals("wall_" + v.k)) continue; String n = f.at(a, y - F, X, Z); if (n != null) v.set(X, y, Z, n); }
            }
            return null;
        });
    }
    /** Light tubes along the lower edges of the sealed ducts, on every flank that looks into free air. */
    static void trims(View v, String neon) {
        v.cells((x, z) -> {
            if (v.d.ducts.contains(Deck.key(x, 0, z)) || !v.free(x, Deck.GRATE, z)) return null;
            for (String f : Defs.DIRS) if (v.d.ducts.contains(Deck.key(x - View.dx(f), 0, z - View.dz(f))) && Frame.zone(x - View.dx(f), z - View.dz(f)) != null) { v.set(x, Deck.GRATE, z, neon + "[facing=" + f + ",half=bottom]"); break; }
            return null;
        });
    }
}

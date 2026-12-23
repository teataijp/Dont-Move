package com.dontmove.station.deck;

/** Building pieces for the Laboratory, Life Support and Medical. */
final class WardsKit {
    static final int F = View.F, UP = View.UP;
    private WardsKit() {}
    static String at(String b, String f) { return b + "[facing=" + f + "]"; }
    /** Sets a block only where nothing stands yet and only inside a footprint. */
    static void soft(View v, int x, int y, int z, String s) { if (v.free(x, y, z) && Frame.zone(x, z) != null) v.set(x, y, z, s); }


    interface Face { String at(int along, int y); }
    /** Refinishes the plain parts of the walls around a room. along counts in modules of six, 0 being the piers with the light bars. */
    static void skin(View v, Face f) {
        v.cells((x, z) -> {
            for (String s : Defs.DIRS) {
                int X = x + View.dx(s), Z = z + View.dz(s); if (Frame.zone(X, Z) != null) continue; int a = Math.floorMod(View.dx(s) != 0 ? Z : X, 6);
                for (int y = F + 1; y < Frame.ceil(Frame.zone(x, z)) - 1; y++) { Spec b = v.get(X, y, Z); if (b != null && b.def != null && b.def.id.equals("wall_" + v.k)) { String n = f.at(a, y - F); if (n != null) v.set(X, y, Z, n); } }
            }
            return null;
        });
    }
    /** Dresses the flank of a sealed duct as a great beam: a light line at its foot, ribbed panels, a cornice. Runs along one axis. */
    static void beam(View v, int x0, int z0, int x1, int z1, String panel, String rib, String cornice) {
        boolean ax = x1 > x0;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) { int m = Math.floorMod(ax ? x : z, 6); for (int y = 72; y <= 76; y++) soft(v, x, y, z, y == 72 ? "strip_" + v.k + (ax ? "[axis=x]" : "[axis=z]") : y == 76 ? cornice : m == 0 ? rib : panel); }
    }
    /** Pier under such a beam, with brackets along it. */
    static void pier(View v, int x, int z, boolean alongX, String body, String block) {
        for (int y = 0; y < 8; y++) v.put(x, F + y, z, y == 0 ? "titanium" : y == 1 || y == 7 ? "panel_" + v.k : y < 5 ? "strip_" + v.k : body);
        for (int s = -1; s <= 1; s += 2) soft(v, x + (alongX ? s : 0), F + 7, z + (alongX ? 0 : s), block + "_stairs[facing=" + (alongX ? s > 0 ? "west" : "east" : s > 0 ? "north" : "south") + ",half=top]");
    }
    /** Hanging lamp of several blocks on a rod. */
    static void lantern(View v, int x, int y, int z, String... parts) { for (int i = 0; i < parts.length; i++) soft(v, x, y + i, z, parts[i]); for (int i = y + parts.length; i < 100 && v.free(x, i, z); i++) v.set(x, i, z, "rod"); }
}

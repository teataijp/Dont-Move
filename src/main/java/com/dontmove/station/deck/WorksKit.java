package com.dontmove.station.deck;


/** Building pieces for Engineering and the Reactor. */
final class WorksKit {
    static final int F = View.F, UP = View.UP;
    private WorksKit() {}
    interface Where { boolean at(int x, int z); }
    static boolean in(int x, int z, int x0, int z0, int x1, int z1) { return x >= x0 && x <= x1 && z >= z0 && z <= z1; }
    static boolean room(View v, int x, int z) { var q = Frame.zone(x, z); return q != null && q.room == v.room; }
    static String at(String b, String f) { return b + "[facing=" + f + "]"; }


    // ---- structure
    static void hang(View v, int x, int y, int z) { for (; y < 103 && v.free(x, y, z) && v.get(x, y, z) == null; y++) v.set(x, y, z, "rod"); }
    static void stack(View v, int x, int z, String... ids) { for (int i = 0; i < ids.length; i++) if (ids[i] != null) v.put(x, F + i, z, ids[i]); }
    static void air(View v, int x, int y, int z, String s) { if (v.get(x, y, z) == null && v.free(x, y, z) && room(v, x, z)) v.set(x, y, z, s); }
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
}

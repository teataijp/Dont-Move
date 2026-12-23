package com.dontmove.station.deck;

/** Medical, Life Support and the Cafeteria of Asterion Prime, and the pieces they share. Each room has its own file. */
final class PrimeWards {
    static final int F = View.F, UP = View.UP;
    private PrimeWards() {}
    static void build(Deck d) { PrimeWardsMedical.build(d); PrimeWardsLife.build(d); PrimeWardsGalley.build(d); }

    static String at(String b, String f) { return b + "[facing=" + f + "]"; }
    /** Sets a block only where nothing stands yet and only inside a footprint. */
    static void soft(View v, int x, int y, int z, String s) { if (v.free(x, y, z) && Frame.zone(x, z) != null) v.set(x, y, z, s); }
    static void softBox(View v, int x0, int y0, int z0, int x1, int y1, int z1, String s) { for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) soft(v, x, y, z, s); }

    /** Glazed wall on a plinth: base course, panes, a lit head rail. Cells already standing are kept, so runs can meet. */
    static void glazing(View v, int x0, int z0, int x1, int z1, int h, String base, String pane, String head) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) for (int y = 0; y < h; y++) soft(v, x, F + y, z, y == 0 ? base : y == h - 1 ? head : pane);
    }
    static void gate(View v, int x0, int z0, int x1, int z1) { v.clear(x0, F, z0, x1, F + 2, z1); for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) { v.floor(x, z, "inlay_" + v.k); v.d.reserved.add(Deck.key(x, 0, z)); } }
    static void bank(View v, int x, int z, String facing, int h) { for (int y = 0; y < h; y++) v.put(x, F + y, z, at(y == 0 ? "locker_low" : "locker", facing)); }
    static void bed(View v, int x, int z, String plant, String box) { v.put(x, z, box); if (plant != null) v.put(x, F + 1, z, plant); }
    static void lights(View v, String lamp, int... xz) { for (int i = 0; i < xz.length; i += 2) v.set(xz[i], UP - 1, xz[i + 1], lamp); }
    /** Liquid column between a cap and a lid, continued to the ceiling by a stem. */
    static void vat(View v, int x, int z, int h, String stem) { v.put(x, F, z, "tank_cap"); for (int y = 1; y < h; y++) v.put(x, F + y, z, "tank_" + v.k); v.put(x, F + h, z, "tank_top"); if (stem != null) v.up(x, F + h + 1, z, stem); }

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
    /** Round crown of foliage around a point, thinned at the edge; only fills free air. */
    static void crown(View v, double cx, double cy, double cz, double r, double h, String leaf, String second) {
        for (int x = (int) Math.floor(cx - r); x <= cx + r; x++) for (int z = (int) Math.floor(cz - r); z <= cz + r; z++) for (int y = (int) Math.floor(cy - h); y <= cy + h; y++) {
            double e = Math.pow((x - cx) / r, 2) + Math.pow((z - cz) / r, 2) + Math.pow((y - cy) / h, 2); if (e > 1 || e > .7 && v.rnd.nextInt(4) == 0 || e < .25) continue; soft(v, x, y, z, v.rnd.nextInt(6) == 0 ? second : leaf);
        }
    }
    static void trunk(View v, int x, int z, int y0, int h) { for (int y = 0; y < h; y++) v.put(x, y0 + y, z, "bark"); }
    /** Hanging lamp of several blocks on a rod. */
    static void lantern(View v, int x, int y, int z, String... parts) { for (int i = 0; i < parts.length; i++) soft(v, x, y + i, z, parts[i]); for (int i = y + parts.length; i < 100 && v.free(x, i, z); i++) v.set(x, i, z, "rod"); }
    /** Round pool one block deep around the middle of cell (x, z) shifted by half a cell in x: bed, water, seat-high rim where the floor is not kept clear. */
    static void pool(View v, double cx, int cz, double r, String rim, String bedA, String bedB) {
        for (int x = (int) (cx - r - 2); x <= cx + r + 2; x++) for (int z = (int) (cz - r - 2); z <= cz + r + 2; z++) {
            double e = Math.hypot(x - cx, z - cz); if (Frame.zone(x, z) == null || e > r && v.get(x, F - 1, z) == null) continue;
            if (e <= r) { v.set(x, F - 1, z, null); v.set(x, F - 2, z, "water_block"); v.set(x, F - 3, z, (x * 3 + z * 5) % 7 == 0 ? bedB : bedA); }
            else if (e <= r + 1) { v.set(x, F - 1, z, "inlay_" + v.k); if (!v.d.reserved.contains(Deck.key(x, 0, z))) v.put(x, z, rim); }
        }
    }
}

package com.dontmove.station.deck;

import com.dontmove.core.Room;

import static com.dontmove.station.deck.PrimeWaysKit.*;

/**
 * The four boulevards of Asterion Prime. Fore, the Avenue of Stars, leads to the bridge under a ribbon of gold; aft, the Avenue of
 * Fountains, leads to the reactor. Both carry the promenade line between galleries. The streets west and east of the hall are in
 * {@link PrimeWaysStreets}, the glass bridges in {@link PrimeWaysBridges}.
 */
final class PrimeWays {
    private PrimeWays() {}

    static void build(Deck d) {
        View v = new View(d, Room.ATRIUM, "dressing");
        fore(v); aft(v);
        PrimeWaysStreets.build(v);
        PrimeWaysBridges.build(v);
    }

    /** One of the two carriage boulevards. a runs from the outer room to the hall, i from the middle line (0) to the wall (8), s picks the side. */
    private record Ave(View v, boolean fore, String k) {
        int x(int s, int i) { return s < 0 ? -1 - i : i; }
        int z(int a) { return fore ? -46 + a : 79 - a; }
        int a(int z) { return fore ? z + 46 : 79 - z; }
        int len() { return fore ? 30 : 28; }
        /** The bridge doors open five cells from here. */
        int door() { return fore ? 19 : 18; }
        String in(int s) { return s < 0 ? "east" : "west"; }
        String on() { return fore ? "south" : "north"; }
        String back() { return fore ? "north" : "south"; }
        String zone() { return fore ? "Fore Boulevard" : "Aft Boulevard"; }
        void put(int s, int i, int y, int a, String b) { v.put(x(s, i), y, z(a), b); }
        void rail(int s, int i, int y, int a, String b) { if (v.free(x(s, i), y, z(a))) put(s, i, y, a, b); }
        void set(int s, int i, int y, int a, String b) { v.set(x(s, i), y, z(a), b); }
        /** Furniture along the wall or gallery, first letter at a, towards the hall. */
        void row(int s, int i, int y, int a, String f, String items) { PrimeWaysKit.row(v, x(s, i), y, z(a), 0, fore ? 1 : -1, f, k, items); }
        boolean ribAt(int a) { return rib(z(a)); }
    }

    // ------------------------------------------------------------------ what both share
    private static void frame(Ave w, String deck) {
        View v = w.v; String k = w.k, up = k; int n = w.len();
        vault(v, w.zone(), false, k, "ivory", "ivory_tile");
        for (int s : new int[]{-1, 1}) {
            // side walls: fluted piers between the panes, a line of light at gallery height
            for (int a = -2; a < n + 2; a++) for (int y = F + 1; y < F + 17; y++) {
                int x = w.x(s, 9), z = w.z(a), h = y - F; Spec b = v.get(x, y, z); if (b == null || b.def == null || !b.def.id.endsWith("_atrium") || b.def.id.startsWith("strip")) continue;
                boolean pier = w.ribAt(a); v.set(x, y, z, h == 1 ? "panel_" + k : h == 5 || h == 13 ? "strip_" + k + "[axis=z]" : h == 8 || h == 16 ? "titanium_panel" : pier ? h < 5 ? "titanium_rib[axis=y]" : "ivory_rib[axis=y]" : h == 6 || h == 12 ? "ivory_panel" : "ivory_tile");
            }
            // gallery
            for (int a = 0; a < n + 2; a++) for (int i = 6; i < (a < n ? 9 : 8); i++) if (v.free(w.x(s, i), UP - 1, w.z(a))) w.set(s, i, UP - 1, a, i == 7 && a % 6 == 0 ? "lamp_warm" : i == 6 && a < 7 ? "inlay_" + k : i == 7 ? deck : "ivory_tile");
            v.flight(s < 0 ? -9 : 7, w.z(7), w.on(), 2, "ivory", "ivory_panel");
            for (int a = 0; a < n + 2; a++) if (a == 0 || a > 11) w.rail(s, 6, UP, a, "rail_glass"); w.rail(s, 7, UP, 11, "rail_glass"); w.rail(s, 8, UP, 11, "rail_glass");
            for (int a = 0; a < n; a++) if (v.free(w.x(s, 6), UP - 2, w.z(a))) w.set(s, 6, UP - 2, a, w.ribAt(a) ? "ivory" : "strip_" + k + "[axis=z]");
            // paired columns carry it, clear of the bridge doors
            for (int a = 0; a < n; a++) if (w.ribAt(a) && (a < w.door() - 1 || a > w.door() + 5) && a < n - 2 && (w.fore || a != 13 && a != 14)) for (int y = F; y < UP - 2; y++) w.put(s, 6, y, a, y == F ? "titanium" : y == F + 3 ? "ivory_panel" : "ivory_rib[axis=y]");
        }
        ends(w);
        ducts(v, w.zone(), w.fore ? "leaves_amber" : "leaves_magenta", "ivory_tile", "ivory_panel", k);
    }
    /** The gable walls above and beside the two great portals. */
    private static void ends(Ave w) {
        View v = w.v; String k = w.k;
        for (int e = 0; e < 2; e++) { int z = e == 0 ? w.z(-1) : w.z(w.len()); for (int x = -9; x < 9; x++) for (int y = F + 1; y < F + 18; y++) {
            Spec b = v.get(x, y, z); if (b == null || b.def == null || !b.def.id.equals("wall_atrium") && !b.def.id.equals("panel_atrium") && !b.def.id.equals("wall_command") && !b.def.id.equals("panel_command")) continue; int i = side(x), h = y - F;
            v.set(x, y, z, h == 14 ? "strip_" + k + "[axis=x]" : h > 14 ? i % 3 == 2 ? "ivory_panel" : "ivory_tile" : h == 1 ? "panel_" + k : i == 8 ? "ivory_rib[axis=y]" : h == 5 ? "strip_" + k + "[axis=x]" : h % 4 == 3 ? "ivory_panel" : "ivory_tile");
        } }
    }
    /** Floor: a lit channel on the axis, a dark band under each beam, bordered aisles, and a compass where the bridges cross. */
    private static void floors(Ave w, String mid, String dark) {
        View v = w.v; String k = w.k; int c = w.door() + 2;
        v.cells((x, z) -> {
            if (!View.inZone(x, z, w.zone())) return null; int i = side(x), a = w.a(z); double r = Math.hypot(x, a - c); String s;
            if (r < 5.4) s = r < 1.5 ? "inlay_" + k : r < 2.6 ? "ivory_tile" : r < 3.5 ? dark : r < 4.4 ? "ivory_tile" : (Math.floorMod(x, 2) == Math.floorMod(z, 2)) ? "inlay_" + k : dark;
            else if (i >= 6 && a >= w.door() && a < w.door() + 5) s = a == c ? "inlay_" + k : "ivory_tile";
            else if (i == 4) s = Math.floorMod(z, 3) == 0 ? "inlay_" + k : "titanium_tile"; else if (i == 3 || i == 5) s = dark; else if (i >= 6) s = i == 7 ? mid : "floor2_atrium";
            else if (a < 2 || a >= w.len() - 2) s = i == 0 ? "inlay_" + k : "ivory_tile"; else if (rib(z)) s = "ivory_tile"; else s = mid;
            v.floor(x, z, s); return null;
        });
    }

    // ------------------------------------------------------------------ fore: the Avenue of Stars
    private static void fore(View v) {
        Ave w = new Ave(v, true, "command"); frame(w, "floor2_command");
        for (int a = 3; a < 15; a++) for (int s : new int[]{-1, 1}) if (!rib(w.z(a))) pool(v, w.x(s, 0), w.z(a));
        v.machine(0, F + 14, w.z(15), "ribbon");
        // statues of the first two navigators face each other across the crossing
        statue(w, -1, 8); statue(w, 1, 24);
        // the chart desk and the light obelisks alternate with them, so nobody sees the whole avenue at eye height
        kiosk(v, w.x(1, 2), w.z(13), "south", "command"); w.put(1, 2, F, 12, "bench[facing=north]"); w.put(1, 1, F, 12, "bench[facing=north]"); w.put(1, 3, F, 12, "planter_ivory"); w.put(1, 3, F + 1, 12, "leaves_amber");
        obelisk(w, 1, 4); obelisk(w, -1, 15); obelisk(w, -1, 25);
        // under the platforms: ticket office left, telescope shop right
        w.row(-1, 8, F, 1, w.in(-1), "Skcc.D"); w.row(1, 8, F, 1, w.in(1), "ykooSl"); w.put(1, 7, F, 6, "plant_pot");
        w.put(-1, 6, F, 1, "counter_command[facing=east]"); v.prop(w.x(-1, 6), F + 1, w.z(1)); w.put(-1, 6, F, 2, "counter_command[facing=east]"); w.put(-1, 6, F + 1, 2, "lantern");
        // aisle bays along the windows
        w.row(-1, 8, F, 15, w.in(-1), "yb.f"); w.row(1, 8, F, 15, w.in(1), "Dfby");
        w.row(-1, 8, F, 24, w.in(-1), "ysSf"); w.row(1, 8, F, 24, w.in(1), "fbbk");
        // galleries: benches towards the ribbon, shelves of charts, small gardens
        w.row(-1, 8, UP, 0, w.in(-1), "ybbdb"); w.row(1, 8, UP, 0, w.in(1), "ybDbf");
        w.row(-1, 8, UP, 13, w.in(-1), "Sbby.f..b.ffobok."); w.row(1, 8, UP, 13, w.in(1), "cby.bb.f.D.fbsby.");
        banners(w); floors(w, "floor_atrium", "floor2_command");
    }
    /** Plinth, flaring robe, folded arm and a staff with a lamp: a navigator nine blocks tall, close to the beam so the axis stays open. */
    private static void statue(Ave w, int s, int a) {
        String k = w.k, near = View.opp(w.in(s)), far = w.in(s);
        for (int i = 1; i <= 3; i++) for (int b = 0; b < 3; b++) { w.put(s, i, F, a + b, "titanium"); boolean edge = i != 2 && b != 1; w.put(s, i, F + 1, a + b, edge ? "titanium_panel" : i == 2 && b == 1 ? "ivory" : "strip_" + k + "[axis=" + (b == 1 ? "z" : "x") + "]"); }
        w.put(s, 2, F + 2, a + 1, "ivory"); w.put(s, 1, F + 2, a + 1, face("ivory_stairs", near)); w.put(s, 3, F + 2, a + 1, face("ivory_stairs", far)); w.put(s, 2, F + 2, a, face("ivory_stairs", w.on())); for (int y = 2; y < 6; y++) w.put(s, 2, F + y, a + 2, "panel_" + k); w.put(s, 2, F + 6, a + 2, "wall_command_slab");
        w.put(s, 2, F + 3, a + 1, "ivory_rib[axis=y]"); w.put(s, 2, F + 4, a + 1, "ivory_rib[axis=y]"); w.put(s, 2, F + 5, a + 1, "ivory"); w.put(s, 2, F + 5, a, face("ivory_stairs", w.on()) .replace("]", ",half=top]"));
        w.put(s, 2, F + 6, a + 1, "wall_" + k); w.put(s, 2, F + 7, a + 1, "ivory_slab");
        w.put(s, 1, F + 5, a + 1, "ivory_slab[type=top]"); for (int y = 2; y < 9; y++) if (y != 2 && y != 5) w.put(s, 1, F + y, a + 1, "rod"); w.put(s, 1, F + 9, a + 1, "lamp_warm"); w.put(s, 1, F + 10, a + 1, "ivory_slab");
    }
    /** Slim pylon with a glowing core and a gold lamp, close to the beam so the axis stays open. */
    private static void obelisk(Ave w, int s, int a) {
        for (int i = 2; i <= 3; i++) for (int b = 0; b < 2; b++) { w.put(s, i, F, a + b, "titanium_panel"); if (i != 2 || b != 0) { w.put(s, i, F + 1, a + b, "planter_ivory"); w.put(s, i, F + 2, a + b, i == 3 && b == 0 ? "leaves_amber" : "fern"); } }
        for (int y = 1; y < 12; y++) w.put(s, 2, F + y, a, y == 1 || y == 6 ? "ivory_panel" : y == 11 ? "lamp_warm" : "strip_" + w.k); w.put(s, 2, F + 12, a, "ivory_slab");
    }
    /** Long banners on the piers above the gallery, in the colours of the rooms the avenue leads to. */
    private static void banners(Ave w) {
        for (int s : new int[]{-1, 1}) for (int a = 0; a < w.len(); a++) if (w.ribAt(a) && !w.ribAt(a - 1) && w.v.free(w.x(s, 8), F + 9, w.z(a))) { w.put(s, 8, F + 9, a, face("banner_" + w.k, w.in(s))); w.put(s, 8, F + 8, a, face("banner_" + w.k + "_low", w.in(s))); if (w.v.free(w.x(s, 8), F + 8, w.z(a + 1))) w.put(s, 8, F + 8, a + 1, face("sconce", w.in(s))); }
    }

    // ------------------------------------------------------------------ aft: the Avenue of Fountains
    private static void aft(View v) {
        Ave w = new Ave(v, false, "reactor"); frame(w, "floor2_reactor");
        basin(w, 7);
        // tall slender trees in pairs, their crowns above the carriages
        tall(w, -1, 3, "leaves_magenta", 11, 3.4); tall(w, 1, 24, "leaves_magenta", 11, 3.4); tall(w, -1, 16, "leaves_green", 10, 3); tall(w, 1, 3, "leaves_green", 12, 3);
        kiosk(v, w.x(-1, 2), w.z(24), "north", "reactor"); w.put(-1, 1, F, 25, "bench[facing=south]"); w.put(-1, 2, F, 25, "bench[facing=south]");
        w.row(1, 2, F, 16, "west", "bb"); w.put(1, 3, F, 16, "planter_ivory"); w.put(1, 3, F + 1, 16, "leaves_magenta"); w.put(1, 3, F, 17, "planter_ivory"); w.put(1, 3, F + 1, 17, "leaves_deep");
        w.row(-1, 8, F, 1, w.in(-1), "vwwCnD"); w.row(1, 8, F, 1, w.in(1), "pllSsd"); w.put(1, 7, F, 6, "barrel"); w.put(-1, 6, F, 3, "stool"); w.put(-1, 6, F, 4, "stool");
        w.row(-1, 8, F, 15, w.in(-1), "bbv"); w.row(1, 8, F, 15, w.in(1), "Dbp");
        w.row(-1, 8, F, 23, w.in(-1), "pbS"); w.row(1, 8, F, 23, w.in(1), "vbf");
        w.row(-1, 8, UP, 0, w.in(-1), "vbdbf"); w.row(1, 8, UP, 0, w.in(1), "vbbDf");
        w.row(-1, 8, UP, 13, w.in(-1), "fbbv.b..f.Db.sb"); w.row(1, 8, UP, 13, w.in(1), "vob.f.bb.d.vbSf");
        banners(w); floors(w, "floor_atrium", "floor2_reactor");
    }
    /** The great fountain fills the space between the beams; the way round it runs under them. */
    private static void basin(Ave w, int a0) {
        View v = w.v;
        for (int a = 0; a < 8; a++) for (int s : new int[]{-1, 1}) for (int i = 0; i < 4; i++) {
            int b = side(a - 4); if (i == 3 && b == 3) continue; boolean rim = i == 3 || b == 3 || i == 2 && b == 2 && false; w.put(s, i, F, a0 + a, rim ? "ivory" : "water_block");
            if (i < 2 && b < 2) { w.put(s, i, F + 1, a0 + a, i == 0 && b == 0 ? "strip_life" : "ivory_panel"); if (i == 0 && b == 0) { w.put(s, i, F + 2, a0 + a, "ivory_rib[axis=y]"); w.put(s, i, F + 3, a0 + a, "ivory"); } }
            if (i < 3 && b < 3 && i + b < 4) w.put(s, i, F + 4, a0 + a, i == 2 || b == 2 ? "ivory_slab[type=top]" : "water_block");
        }
        v.machine(0, F + 6, w.z(a0 + 4), "fountain");
    }
    private static void tall(Ave w, int s, int a, String leaf, int h, double r) {
        View v = w.v; for (int i = 1; i <= 3; i++) for (int b = 0; b < 2; b++) { w.put(s, i, F, a + b, "planter_ivory"); if (i != 2 || b != 0) w.put(s, i, F + 1, a + b, (i + b) % 2 == 0 ? "fern" : leaf.equals("leaves_green") ? "flower_white" : "flower_magenta"); }
        trunk(v, w.x(s, 2), w.z(a), h); int x = w.x(s, 2), z = w.z(a); for (int d = -1; d <= 1; d += 2) { leaf(v, x + d, F + h - 1, z, "bark[axis=x]"); leaf(v, x, F + h, z + d, "bark[axis=z]"); }
        crown(v, w.x(s, 1), F + h + .5, z, leaf, r, 2.6, a + s);
    }
}

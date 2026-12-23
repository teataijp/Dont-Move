package com.dontmove.station.deck;

import com.dontmove.core.Plan;
import com.dontmove.core.Room;

/**
 * The Atrium with its corridors, and the Cafeteria. The Atrium is a ship's nave: angular ribs over two courts that a bridge
 * keeps apart. The planet hangs over the fore court on a hull-shaped dais, a sunken garden fills the aft court, and the
 * balcony swings out around a double-height portal over every department door.
 */
final class Concourse {
    private static final int F = Deck.F, UP = View.UP;
    /** Middle of the hologram and its dais. */
    private static final int PZ = -6;
    /** Rib frames across the hall. */
    private static final int[] RIB = {-15, -6, 4, 12, 21};
    private Concourse() {}

    static void build(Deck d) {
        View v = new View(d, Room.ATRIUM, "dressing");
        relief(v); levels(v); vault(v); fore(v); aft(v); aisles(v); balcony(v); foyer(v); passages(v); atriumFloor(v); spawns(d);
        View c = new View(d, Room.CAFETERIA, "cafeteria");
        Galley.build(c);
    }

    // ------------------------------------------------------------------ levels
    private static boolean hall(int x, int z) { return View.inZone(x, z, "Central Atrium"); }
    private static boolean in(int x, int z, int x0, int z0, int x1, int z1) { return x >= x0 && x <= x1 && z >= z0 && z <= z1; }
    /** Double-height portals over the department doors: the balcony steps out around them. */
    private static boolean portal(int x, int z) { return in(x, z, -15, -13, -14, -7) || in(x, z, -15, 13, -14, 17) || in(x, z, 13, -4, 14, 2) || in(x, z, 13, 13, 14, 19); }
    private static boolean gallery(int x, int z) {
        if (!hall(x, z) || portal(x, z) || in(x, z, 9, -14, 11, -12)) return false;
        return x <= -12 || x >= 11 || z <= -16 || z >= 22 || z >= 8 && z <= 12
                || in(x, z, -11, -14, -10, -6) || in(x, z, 9, -5, 10, 3) || in(x, z, 9, 13, 10, 21) || in(x, z, -11, 13, -10, 18)   // bays
                || in(x, z, -11, -3, -9, 2) || in(x, z, -4, -15, 3, -15) || x == -11 && z == 21 || x == 9 && z == -15;           // belvedere, prow
    }
    private static void levels(View v) {
        for (int x = -15; x < 15; x++) for (int z = -19; z < 26; z++) if (gallery(x, z)) {
            boolean lamp = (x == -13 || x == 12) && Math.floorMod(z, 4) == 1 || (z == -18 || z == 24) && Math.floorMod(x, 5) == 2 || z == 10 && Math.floorMod(x, 6) == 0;
            v.set(x, UP - 1, z, lamp ? "lamp_warm" : z == 10 && Math.abs(x) < 10 ? "glass_frost" : (x * 3 + z * 5) % 7 == 0 ? "ivory_panel" : "ivory_tile");
        }
        v.flight(-3, 7, "north", 7, "ivory", "ivory"); v.flight(-9, -15, "south", 3, "ivory", "ivory_panel"); v.flight(8, 19, "west", 3, "ivory", "ivory_panel");
        v.rails("rail_glass");
        for (int x = -15; x < 15; x++) for (int z = -19; z < 26; z++) if (gallery(x, z) && v.free(x, UP, z) && !v.d.stairs.contains(Deck.key(x, 0, z)))
            for (int k = 0; k < 4; k++) { int X = x + (k & 1) * 2 - 1, Z = z + (k & 2) - 1; if (hall(X, Z) && !gallery(X, Z) && !v.d.stairs.contains(Deck.key(X, 0, Z)) && v.free(x, UP, z)) v.set(x, UP, z, "rail_glass"); }
        // a lit beam under every free edge; ribs of the hull land on it
        for (int x = -15; x < 15; x++) for (int z = -19; z < 26; z++) if (gallery(x, z)) {
            boolean ew = open(x - 1, z) || open(x + 1, z), ns = open(x, z - 1) || open(x, z + 1); if (!ew && !ns || portal(x - 1, z) || portal(x + 1, z)) continue;
            if (v.free(x, UP - 2, z) && !v.d.stairs.contains(Deck.key(x, 0, z))) v.set(x, UP - 2, z, ew && ns ? "ivory" : Math.floorMod(x + z, 9) == 4 ? "ivory_panel" : "strip_atrium[axis=" + (ew ? "z" : "x") + "]");
        }
        // stepped balustrades beside the narrow stairs
        for (int i = 0; i < 6; i++) { bank(v, -6, -15 + i, UP - 1 - i); if (i < 1) bank(v, -10, -15 + i, UP - 1 - i); bank(v, 8 - i, 18, UP - 1 - i); }
        for (int x = -9; x <= -7; x++) for (int y = 1; y < 5; y++) v.set(x, F + y, -15, y == 1 ? "titanium_panel" : y == 4 ? "strip_atrium[axis=x]" : "screen_atrium");
        for (int x = 3; x <= 7; x++) if (UP - 9 + x > F + 2) v.set(x, F + 1, 21, "ivory_panel");
        // living walls on the flanks of the narrow stairs
        for (int i = 0; i < 6; i++) { int y = UP - 1 - i; for (int h = F + 1; h < y; h++) { String m = "moss"; v.set(-9, h, -15 + i, i == 0 ? null == v.get(-9, h, -15) ? null : v.get(-9, h, -15).toString() : m); if (i > 0 && v.free(-10, h, -15 + i) && v.rnd.nextInt(3) > 0) v.set(-10, h, -15 + i, h == F + 1 ? "fern" : "vine"); } }
        for (int z = -14; z <= -11; z++) { v.set(-10, F, z, "planter_ivory"); v.set(-10, F + 1, z, z % 2 == 0 ? "fern" : "flower_white"); }
        for (int z = 19; z <= 21; z++) for (int h = F + 1; h < UP - 1; h++) v.set(8, h, z, h == F + 1 ? "panel_atrium" : h == UP - 2 ? "strip_atrium[axis=z]" : h == F + 4 || z == 20 ? "moss" : "screen_atrium");
        // the great stair runs between two cascades of planters
        for (int s : new int[]{-1, 1}) for (int i = 0; i < 6; i++) {
            int y = UP - 1 - i, x = 4 * s, z = 7 - i; for (int h = F; h < y; h++) v.put(x, h, z, h == F ? "titanium" : i % 2 == 0 ? "ivory_panel" : "ivory"); v.put(x, y, z, "planter_ivory");
            v.put(x, y + 1, z, i == 0 ? "leaves_deep" : new String[]{"fern", "flower_magenta", "leaves_green", "flower_violet", "fern"}[(i + (s > 0 ? 2 : 0)) % 5]);
        }
        // columns: four-sided, dark foot, light bars, ivory head
        for (int z : RIB) if (z > -15) { post(v, z == 12 ? -10 : -12, z); post(v, z == 12 ? 9 : 11, z == 21 ? 20 : z); }
        post(v, -10, -7); post(v, -10, 18); post(v, 9, -5); post(v, 9, 13); post(v, -4, -16); post(v, 3, -16); post(v, -9, 22); post(v, -1, 22);
    }
    private static boolean open(int x, int z) { return hall(x, z) && !gallery(x, z) && !portal(x, z); }
    private static void bank(View v, int x, int z, int y) { for (int h = F; h <= y; h++) v.set(x, h, z, h == F ? "titanium" : h == y - 1 && h > F + 1 ? "strip_atrium[axis=" + (z == 18 ? "x" : "z") + "]" : "ivory"); v.set(x, y + 1, z, "ivory_slab"); }
    private static void post(View v, int x, int z) { for (int y = F; y < UP - 1; y++) { if (y == UP - 2) v.set(x, y, z, "ivory"); else v.put(x, y, z, y == F ? "titanium" : y == UP - 3 ? "ivory_panel" : "strip_atrium"); } }

    // ------------------------------------------------------------------ ceiling and walls
    private static double hull(double x, double z, double w, double l) { return Math.max(Math.abs(x) / w, (Math.abs(x) * .9 + Math.abs(z)) / l); }
    private static void vault(View v) {
        int c = F + 22;
        for (int x = -15; x < 15; x++) for (int z = -19; z < 26; z++) if (hall(x, z)) {
            int e = Math.min(x + 15, 14 - x); boolean rib = rib(z);
            if (e > 0 && z > -19 && z < 25 && v.get(x, c - 1, z) != null) v.set(x, c - 1, z, null);
            // skylight along the spine, coffers with light either side
            boolean sky = Math.abs(x) <= 2 && z > -17 && z < 23 && !rib, hem = Math.abs(x) == 3;
            v.set(x, c, z, sky ? "glass_clear" : rib ? "ivory" : hem ? "strip_atrium[axis=z]" : Math.abs(x) == 6 && Math.floorMod(z, 9) != 8 ? "lamp_warm" : Math.abs(x) == 9 && Math.floorMod(z, 3) != 0 ? "lamp_cool" : "ivory_tile");
            if (sky) { v.set(x, c + 1, z, null); v.set(x, c + 2, z, Math.floorMod(z, 5) == 0 ? "titanium" : "glass_clear"); }
            // haunches fold the ceiling down to the walls
            if (e < 5) for (int y = c - 1; y > c - (e < 1 ? 2 : e < 3 ? 2 : 1); y--) v.set(x, y, z, "ivory_tile");
        }
        // ribs
        for (int z : RIB) for (int x = -15; x < 15; x++) if (hall(x, z)) {
            int e = 0; while (e < 14 && hall(x - e - 1, z) && hall(x + e + 1, z)) e++;
            int low = e == 0 ? UP : e == 1 ? c - 8 : e == 2 ? c - 6 : e < 5 ? c - 4 : e < 8 ? c - 3 : e < 11 ? c - 2 : c - 1;
            for (int y = low; y < c; y++) if (v.free(x, y, z)) v.set(x, y, z, e == 0 ? y == UP ? "titanium" : y < UP + 7 && y > UP + 1 ? "strip_atrium" : "ivory" : y == low ? "strip_atrium[axis=x]" : e == 1 && y == low + 1 ? "ivory_panel" : "ivory");
        }
        // clerestory: the hall rises above its neighbours, so the stars look in between the ribs
        for (int z = -13; z <= 20; z++) if (!rib(z) && !rib(z - 1) && !rib(z + 1)) for (int s : new int[]{-16, 15}) for (int y = F + 17; y <= F + 19; y++) { v.set(s, y, z, null); v.set(s < 0 ? -17 : 16, y, z, "glass_clear"); }
        // bow and stern windows, cut like a hull seen head on
        for (int x = -8; x <= 8; x++) for (int y = F + 14; y <= F + 20; y++) {
            int k = Math.abs(y - F - 17); if (Math.abs(x) > 8 - k * 1.5) continue; boolean bar = Math.abs(x) == 3;
            v.set(x, y, -20, bar ? "titanium" : null); v.set(x, y, -21, bar ? "titanium" : "glass_clear"); v.set(x, y, 26, bar ? "titanium" : null); v.set(x, y, 27, bar ? "titanium" : "glass_clear");
        }
        chandelier(v);
        v.machine(0, F + 19, 4, "kinetic");
    }
    private static boolean rib(int z) { for (int r : RIB) if (r == z) return true; return false; }

    /** A hull-shaped light frame over the hologram, in place of the old ring. */
    private static void chandelier(View v) {
        for (int x = -8; x <= 8; x++) for (int z = PZ - 12; z <= PZ + 12; z++) {
            double r = hull(x, z - PZ, 6.4, 10.6); int y = F + 17;
            if (r <= 1 && r > .62) { boolean edge = r > .84 || r <= .72; v.put(x, y, z, edge ? "ivory" : "lamp_warm"); v.put(x, y + 1, z, edge ? Math.floorMod(x + z, 3) == 0 ? "strip_atrium" : "ivory" : "ivory_tile"); }
            else if (r <= .42 && r > .22) { v.put(x, y + 2, z, "lamp_warm"); v.put(x, y + 3, z, "ivory"); }
        }
        for (int[] p : new int[][]{{5, -6}, {-5, -6}, {4, -1}, {-4, -1}, {4, -11}, {-4, -11}}) v.up(p[0], F + 19, p[1], "rod");
        for (int[] p : new int[][]{{3, -9}, {-3, -9}, {3, -3}, {-3, -3}, {0, -12}, {0, 0}, {5, -8}, {-5, -4}}) for (int y = F + 14 - Math.floorMod(p[0] * 7 + p[1], 3); y < F + 17; y++) v.put(p[0], y, p[1], "lightline");
        for (int[] p : new int[][]{{2, -6}, {-2, -6}}) v.up(p[0], F + 21, p[1], "rod");
    }

    // ------------------------------------------------------------------ fore court: the planet
    private static final int[] CORE = {4, 4, 3, 2, 1, -1}, STEP = {5, 5, 4, 3, 2, 1};
    private static void fore(View v) {
        for (int i = -5; i <= 5; i++) for (int x = -5; x <= 5; x++) {
            int a = Math.abs(i), z = PZ + i;
            if (Math.abs(x) <= CORE[a]) { double r = Math.hypot(x, i); v.put(x, z, r < 1.6 ? "greeble" : r < 2.6 ? "inlay_atrium" : Math.abs(x) == CORE[a] ? (i & 1) == 0 ? "strip_atrium" : "ivory_panel" : "titanium_panel"); }
            else if (Math.abs(x) <= STEP[a]) v.put(x, z, "ivory_stairs[facing=" + (a < 2 ? x > 0 ? "west" : "east" : i > 0 ? "north" : "south") + "]");
        }
        v.machine(0, F + 9, PZ, "planet");
        for (int x : new int[]{-3, 3}) for (int z : new int[]{PZ - 1, PZ + 1}) v.put(x, F + 1, z, "lantern");
        // trees that hide one half of the court from the other
        tree(v, 6, -13, "leaves_green", 5, 4.2, 11); tree(v, 8, 5, "leaves_magenta", 4, 3.4, 5); grove(v, -10, 3);
        // west island: sofas around a low table, backs to the cafeteria door
        v.rug(-11, -5, -8, 0); v.put(-11, -4, "sofa_atrium_arm[facing=east]"); v.row(-11, -3, -11, -2, "sofa_atrium[facing=east]"); v.put(-11, -1, "sofa_atrium_arm[facing=east]");
        v.put(-9, -3, "table_low"); v.put(-9, -2, "table_low"); v.prop(-9, F + .5, -2); v.put(-9, F + 1, -3, "plant_pot"); v.put(-11, -5, "planter_ivory"); v.put(-11, F + 1, -5, "leaves_deep"); v.put(-11, F + 2, -5, "leaves_deep"); v.put(-11, 0, "drawers[facing=east]"); v.weapon(-11, F + 1, 0); v.prop(-11.3, F + 1, .2);
        // chest-high kiosks are the cover on the open floor
        kiosk(v, 9, -8, "west"); kiosk(v, -2, -14, "north"); kiosk(v, -6, 1, "west");
        v.row(9, -10, 10, -10, "bench[facing=north]"); v.put(11, -10, "planter_ivory"); v.put(11, F + 1, -10, "flower_white");
    }
    private static void kiosk(View v, int x, int z, String f) {
        String s = View.cw(f); int a = View.dx(s), b = View.dz(s);
        v.put(x, z, "console_atrium[facing=" + f + "]"); v.put(x + a, z + b, "drawers[facing=" + f + "]"); v.weapon(x + a, F + 1, z + b); v.prop(x + a + .25, F + 1, z + b + .2);
        v.put(x - a, z - b, "titanium_panel"); v.put(x - a, F + 1, z - b, "screen_atrium"); v.put(x - a, F + 2, z - b, "titanium_slab");
    }
    /** Raised bed, forked trunk and a layered crown. Leaves never enter grate shafts or head room on the balcony. */
    private static void tree(View v, int x, int z, String leaf, int h, double r, int seed) {
        for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) {
            if (Math.abs(i) == 2 && Math.abs(j) == 2) continue; v.put(x + i, z + j, "planter_ivory");
            if (i != 0 || j != 0) { int c = v.rnd.nextInt(9); if (c < 8) v.put(x + i, F + 1, z + j, c < 4 ? "fern" : c == 4 ? "flower_magenta" : c == 5 ? "flower_white" : c == 6 ? "flower_violet" : "leaves_deep"); }
        }
        v.put(x, F + 1, z, "bark"); for (int y = 2; y <= h; y++) v.put(x, F + y, z, "bark"); crown(v, x, F + h, z, leaf, r, seed);
    }
    private static void crown(View v, int x, int top, int z, String leaf, double r, int seed) {
        String[] arm = {"x", "x", "z", "z"}; int[][] o = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int i = 0; i < 4; i++) for (int k = 1; k <= 2; k++) leafy(v, x + o[i][0] * k, top - (i & 1), z + o[i][1] * k, "bark[axis=" + arm[i] + "]");
        for (int l = 0; l < 6; l++) {
            double a = l * 2.4 + seed, q = l == 0 ? 0 : r * .52, cx = x + Math.cos(a) * q, cz = z + Math.sin(a) * q, cy = top + (l == 0 ? 1.4 : Math.floorMod(l * 3 + seed, 3) * .8), w = l == 0 ? r * .62 : r * .5;
            for (int X = (int) (cx - w - 1); X <= cx + w + 1; X++) for (int Z = (int) (cz - w - 1); Z <= cz + w + 1; Z++) for (int Y = (int) cy - 1; Y <= cy + 2; Y++) {
                double e = sq((X - cx) / w) + sq((Z - cz) / w) + sq((Y - cy) / 1.5); if (e < 1 && (e < .62 || v.rnd.nextInt(4) > 0)) leafy(v, X, Y, Z, leaf);
            }
        }
    }
    private static double sq(double a) { return a * a; }
    private static void leafy(View v, int x, int y, int z, String s) {
        if (y < F + 3 || v.get(x, y, z) != null || Plan.zone(x + .5, z + .5) == null || shaft(x, z)) return;
        if (y >= UP - 1 && (v.get(x, UP - 1, z) != null && !v.get(x, UP - 1, z).def.leaves || v.d.stairs.contains(Deck.key(x, 0, z)))) return;
        v.set(x, y, z, s);
    }
    private static boolean shaft(int x, int z) { for (int[] g : Ducts.SHIP_VENT) if (Math.abs(g[0] - x) < 2 && Math.abs(g[1] - z) < 2) return true; return false; }
    /** Slender columns of green in a long bed: a different silhouette beside the great stair. */
    private static void grove(View v, int x, int z) {
        for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) { if (i == 3 && j > 2 || i == 0 && j == 0) continue; v.put(x + i, z + j, "planter_ivory"); if ((i + j) % 2 == 1 && !(i == 0 && j == 3) && !(i == 3 && j == 0)) v.put(x + i, F + 1, z + j, "fern"); }
        for (int[] t : new int[][]{{1, 1, 6}, {0, 3, 4}, {2, 2, 8}, {3, 0, 3}}) for (int y = 1; y <= t[2]; y++) { String l = t[2] == 6 ? "leaves_deep" : "leaves_green"; v.put(x + t[0], F + y, z + t[1], y < 3 && t[2] > 3 ? "bark" : l);
            if (y > 2 && y < t[2] - 1 && t[2] > 4) for (String f : Defs.DIRS) if (v.rnd.nextInt(3) > 0) leafy(v, x + t[0] + View.dx(f), F + y, z + t[1] + View.dz(f), l); }
    }

    // ------------------------------------------------------------------ aft court: the sunken garden and the desk under the bridge
    private static void aft(View v) {
        // two halls meet under the bridge: a staffed desk fills the space below the great stair
        for (int x = -2; x <= 2; x++) for (int z = 5; z <= 7; z++) for (int y = F; y < UP - 1 - (7 - z); y++) v.set(x, y, z, null);
        for (int x : new int[]{-4, 4}) for (int z = 8; z <= 12; z++) for (int y = F; y < UP - 1; y++) v.set(x, y, z, y == F ? "titanium" : y == F + 5 - 1 ? "panel_atrium" : z == 12 || z == 8 ? "strip_atrium" : "wall_atrium");
        for (int x : new int[]{-3, 3}) for (int y = F; y < UP - 1; y++) v.set(x, y, 8, y == F ? "titanium" : "ivory_panel");
        v.counter(-3, 12, 0, 12, "south", 2); v.put(3, 12, "counter_atrium[facing=south]"); v.put(3, F + 1, 12, "lantern"); v.put(-1, F + 1, 12, "monitor_atrium[facing=north]");
        for (int x = -3; x <= 3; x++) v.set(x, F + 4, 12, Math.abs(x) == 3 ? "ivory" : "screen_atrium");
        v.shelf(-2, F, 5, "south", true); v.shelf(-1, F, 5, "south", false); v.put(0, 5, "rack_atrium[facing=south]"); v.shelf(1, F, 5, "south", true); v.put(2, 5, "crate"); v.put(-3, 9, "locker[facing=east]"); v.put(-3, F + 1, 9, "locker[facing=east]"); v.drawers(3, 10, "west", false); v.drawers(3, 9, "west", true); v.put(-1, 10, "chair[facing=south]"); v.put(-3, 11, "plant_pot");
        v.set(0, F + 4, 9, "lamp_warm"); v.set(-1, F + 4, 9, "alu"); v.set(1, F + 4, 9, "alu");
        // the pit: one step down, seats along the north edge, the old cherry at its aft end
        for (int x = -4; x <= 7; x++) for (int z = 14; z <= 17; z++) {
            v.set(x, F - 1, z, null); v.set(x, F - 2, z, x == -4 || x == 7 ? "ivory" : (x + z & 1) == 0 ? "wood" : "wood_dark");
            if (x == -4 || x == 7) v.set(x, F - 1, z, "ivory_stairs[facing=" + (x < 0 ? "west" : "east") + "]");
        }
        for (int x = -2; x <= 1; x++) v.put(x, F - 1, 14, "sofa_atrium" + (x == -2 || x == 1 ? "_arm" : "") + "[facing=south]"); for (int x = -2; x <= 0; x++) v.put(x, F - 1, 17, "sofa_atrium" + (x == -2 ? "_arm" : "") + "[facing=north]");
        v.put(-1, F - 1, 16, "table_low"); v.put(0, F - 1, 16, "table_low"); v.prop(-1, F - .5, 16); v.put(0, F, 16, "lantern"); v.put(1, F - 1, 17, "drawers[facing=north]"); v.weapon(1, F, 17);
        for (int x = 3; x <= 5; x++) for (int z = 15; z <= 17; z++) if (x != 5 || z != 15) { v.put(x, F - 1, z, "planter_wood"); if (x != 4 || z != 16) v.put(x, F, z, x == 5 ? "leaves_deep" : (x + z) % 2 == 0 ? "flower_magenta" : "fern"); }
        for (int y = F; y <= F + 5; y++) v.put(4, y, 16, "bark"); v.put(3, F + 3, 16, "bark[axis=x]"); crown(v, 4, F + 5, 16, "leaves_magenta", 3.9, 2);
        v.row(3, 14, 5, 14, null == v.get(3, F, 14) ? "rug_atrium" : "rug_atrium");
        // green screen between the cargo door and the garden, with a seat on its quiet side
        for (int z = 14; z <= 16; z++) { v.put(-9, z, "planter_ivory"); v.put(-9, F + 1, z, z == 15 ? "bark" : "leaves_deep"); v.put(-9, F + 2, z, z == 15 ? "bark" : "leaves_deep"); v.put(-9, F + 3, z, "leaves_magenta"); } v.put(-9, F + 4, 15, "leaves_magenta"); v.row(-8, 14, -8, 15, "bench[facing=east]"); v.put(-8, 13, "drawers[facing=east]"); v.weapon(-8, F + 1, 13); v.prop(-8.2, F + 1, 13.2);
        // seats and shelves in the lee of the south stair
        v.row(-11, 20, -11, 21, "bench[facing=east]"); v.put(-10, 21, "planter_ivory"); v.put(-10, F + 1, 21, "leaves_magenta"); v.put(-10, F + 2, 21, "leaves_magenta");
        v.shelf(6, F, 22, "south", true); v.shelf(5, F, 22, "south", false); v.shelf(5, F + 1, 22, "south", false); v.put(4, 22, "bookcase[facing=south]"); v.put(4, F + 1, 22, "bookcase[facing=south]"); v.put(7, 22, "bookcase[facing=south]"); v.put(7, F + 1, 22, "bookcase[facing=south]");
        v.rug(3, 23, 7, 24); v.put(3, 25, "chair[facing=north]"); v.put(5, 25, "chair[facing=north]"); v.put(4, 25, "table_ivory"); v.put(4, F + 1, 25, "lantern"); v.put(8, 24, "planter_ivory"); v.put(8, F + 1, 24, "leaves_green"); v.put(8, F + 2, 24, "leaves_green");
    }

    // ------------------------------------------------------------------ aisles under the balcony
    private static void aisles(View v) {
        // west: lounge bay, then the crew lockers
        v.sofa(-15, -5, -15, -2, "east"); v.put(-13, -4, "table_low"); v.prop(-13, F + .5, -4); v.put(-15, -1, "planter_ivory"); v.put(-15, F + 1, -1, "leaves_magenta"); v.put(-15, F + 2, -1, "leaves_magenta"); for (int z = -5; z <= -2; z++) v.onWall(-15, F + 3, z, "monitor_atrium");
        v.divider(-15, 2, -14, 2); v.put(-15, 5, "locker[facing=east]"); v.put(-15, F + 1, 5, "locker[facing=east]"); v.put(-15, 6, "locker[facing=east]"); v.put(-15, F + 1, 6, "locker[facing=east]"); v.shelf(-15, F, 7, "east", true); v.shelf(-15, F + 1, 7, "east", false); v.put(-15, 8, "locker[facing=east]"); v.put(-15, F + 1, 8, "locker[facing=east]");
        v.put(-15, 10, "arcade_lime_low[facing=east]"); v.put(-15, F + 1, 10, "arcade_lime[facing=east]"); v.put(-13, 8, "bench[facing=west]"); v.put(-13, 7, "bench[facing=west]");
        v.pot(-15, 19, "leaves_amber"); v.put(-14, -14, "planter_ivory"); v.put(-14, F + 1, -14, "leaves_green"); v.put(-14, F + 2, -14, "leaves_green"); v.put(-13, -14, "bench[facing=south]"); v.put(-12, -15, "drawers[facing=south]"); v.prop(-12, F + 1, -15);
        // east: first aid and reading wall, then the workshop side
        v.put(14, -13, "planter_ivory"); v.put(14, F + 1, -13, "flower_magenta"); v.sofa(14, -11, 14, -8, "west"); v.put(12, -10, "table_low"); v.prop(12, F + .5, -10); v.put(12, -9, "table_low"); v.divider(13, -5, 14, -5); for (int z = -11; z <= -8; z++) v.onWall(14, F + 3, z, "monitor_atrium");
        for (int z = 5; z <= 7; z++) { v.put(14, z, "bookcase[facing=west]"); v.put(14, F + 1, z, "bookcase[facing=west]"); } v.drawers(14, 3, "west", true); v.shelf(14, F, 8, "west", false); v.shelf(14, F + 1, 8, "west", false); v.put(14, 9, "rack_atrium[facing=west]"); v.put(14, F + 1, 9, "screen_atrium"); v.put(14, 10, "drawers[facing=west]"); v.weapon(14, F + 1, 10); v.put(12, 6, "chair[facing=east]"); v.put(12, 8, "stool");
        v.put(13, 21, "planter_ivory"); v.put(13, F + 1, 21, "leaves_deep"); v.put(12, 21, "bench[facing=north]");
        // screens of green between aisle and court
        for (int[] p : new int[][]{{-12, 0}, {-12, 1}, {11, -7}, {11, 6}, {11, 7}, {11, 0}}) { if (!v.free(p[0], F, p[1])) continue; v.put(p[0], p[1], "planter_ivory"); v.put(p[0], F + 1, p[1], "leaves_green"); if ((p[0] + p[1] & 1) == 0) v.put(p[0], F + 2, p[1], "leaves_green"); }
        // north lobby either side of the axis
        v.put(-1, -19, "planter_ivory"); v.put(0, -19, "planter_ivory"); v.put(1, -19, "planter_ivory"); v.put(-1, F + 1, -19, "leaves_magenta"); v.put(0, F + 1, -19, "leaves_deep"); v.put(0, F + 2, -19, "leaves_deep"); v.put(1, F + 1, -19, "leaves_magenta");
        for (int x : new int[]{-3, 2}) v.put(x, -19, "bench[facing=south]"); v.put(-2, -19, "bench[facing=south]"); for (int x : new int[]{-3, 2}) v.onWall(x, F + 3, -19, "sconce");
    }

    // ------------------------------------------------------------------ balcony
    private static void balcony(View v) {
        // trailing plants from the edge beam
        for (int x = -15; x < 15; x++) for (int z = -19; z < 26; z++) if (open(x, z)) for (String f : Defs.DIRS) {
            int X = x + View.dx(f), Z = z + View.dz(f); if (!gallery(X, Z) || v.d.stairs.contains(Deck.key(x, 0, z)) || v.d.stairs.contains(Deck.key(X, 0, Z)) || shaft(x, z)) continue;
            if (Math.floorMod(x * 7 + z * 11, 17) < 6 && v.free(x, UP - 1, z)) { int n = 1 + v.rnd.nextInt(3); for (int i = 0; i < n; i++) if (v.free(x, UP - 1 - i, z)) v.put(x, UP - 1 - i, z, i == n - 1 ? "vine_low" : "vine"); }
            break;
        }
        ducts(v);
        // department colours beside every upper opening and over every portal
        flags(v, -15, -10, "cafeteria"); flags(v, -15, 15, "cargo"); flags(v, 14, -1, "medical"); flags(v, 14, 16, "engineering");
        // fore gallery: observation row under the bow window
        for (int x : new int[]{-6, 5}) { v.put(x, UP, -19, "planter_ivory"); v.put(x, UP + 1, -19, "leaves_magenta"); v.put(x, UP + 2, -19, "leaves_magenta"); }
        up(v, -4, -19, "sofa_atrium_arm[facing=south]"); up(v, -3, -19, "sofa_atrium[facing=south]"); up(v, -2, -19, "sofa_atrium_arm[facing=south]"); up(v, 0, -19, "console_atrium[facing=south]"); up(v, 1, -19, "drawers[facing=south]"); v.weapon(1, UP + 1, -19); up(v, 3, -19, "bookcase[facing=south]"); v.put(3, UP + 1, -19, "bookcase[facing=south]"); up(v, 2, -19, "shelf[facing=south]"); v.prop(2, UP + .1, -18.9); v.prop(2, UP + .57, -18.9);
        up(v, -11, -17, "table_ivory"); v.prop(-11, UP + 1, -17); up(v, -10, -18, "chair[facing=south]");
        // west: reading bay on the belvedere, planters between the doors
        up(v, -15, -5, "bookcase[facing=east]"); up(v, -15, -4, "shelf[facing=east]"); v.weapon(-14.9, UP + .1, -4); v.prop(-14.9, UP + .57, -4); up(v, -10, -2, "chair[facing=south]"); up(v, -10, 0, "table_ivory"); v.put(-10, UP + 1, 0, "lantern"); up(v, -10, 1, "chair[facing=north]");
        up(v, -15, 3, "planter_ivory"); v.put(-15, UP + 1, 3, "leaves_green"); up(v, -15, 5, "planter_ivory"); v.put(-15, UP + 1, 5, "bark"); v.put(-15, UP + 2, 5, "bark"); for (int i = 0; i < 2; i++) for (int j = 0; j <= 1; j++) for (int y = 3; y < 5; y++) if (y == 3 || j == 0) v.put(-15 + i, UP + y, 5 + j, "leaves_magenta");
        up(v, -15, 6, "bench[facing=east]"); up(v, -15, 7, "bench[facing=east]"); up(v, -14, 20, "drawers[facing=east]"); v.prop(-14, UP + 1, 20);
        // aft gallery: small bar with a view down the hall
        up(v, -8, 25, "bench[facing=north]"); up(v, -7, 25, "bench[facing=north]"); up(v, -5, 25, "planter_ivory"); v.put(-5, UP + 1, 25, "leaves_green"); v.put(-5, UP + 2, 25, "leaves_green"); up(v, -3, 25, "drawers[facing=north]"); v.weapon(-3, UP + 1, 25); up(v, -2, 25, "shelf[facing=north]"); v.prop(-2, UP + .1, 24.9); v.prop(-2, UP + .57, 24.9); up(v, 8, 24, "table_ivory"); v.prop(8, UP + 1, 24); up(v, 7, 25, "chair[facing=east]"); up(v, 9, 23, "chair[facing=west]");
        // east: viewing consoles towards the planet, a bench of screens
        up(v, 14, -7, "console_atrium[facing=west]");  up(v, 14, 5, "sofa_atrium_arm[facing=west]"); up(v, 14, 6, "sofa_atrium[facing=west]"); up(v, 14, 7, "sofa_atrium_arm[facing=west]"); up(v, 12, 6, "table_low"); v.prop(12, UP + .5, 6); up(v, 14, 8, "planter_ivory"); v.put(14, UP + 1, 8, "leaves_deep"); v.put(14, UP + 2, 8, "leaves_deep"); up(v, 12, 21, "planter_ivory"); v.put(12, UP + 1, 21, "leaves_amber");
        // sconces and slim screens on the bare stretches of wall
        for (int z : new int[]{-5, 3, 7, 19}) if (v.free(-15, UP + 4, z)) v.onWall(-15, UP + 4, z, "sconce"); for (int z : new int[]{-8, 3, 7}) v.onWall(14, UP + 4, z, "sconce");
        // hanging gardens between the ribs, clear of the moving shoal
        for (int[] p : new int[][]{{-12, -10}, {-13, -1}, {12, 0}, {-13, 8}, {12, 8}, {11, 17}}) {
            int y = F + 13; for (int i = -1; i <= 1; i++) { v.put(p[0], y, p[1] + i, "planter_ivory"); v.put(p[0], y + 1, p[1] + i, i == 0 ? "leaves_green" : "leaves_deep"); int n = 1 + v.rnd.nextInt(3); for (int k = 1; k <= n; k++) v.put(p[0], y - k, p[1] + i, k == n ? "vine_low" : "vine"); }
            v.up(p[0], y + 2, p[1], "rod");
        }
    }
    /** The two duct spurs wear straps, light and a roof garden, so they read as part of the ship. */
    private static void ducts(View v) {
        for (int x = -15; x <= 13; x++) for (int z = -19; z <= 21; z++) {
            if (!hall(x, z) || !v.d.ducts.contains(Deck.key(x, 0, z))) continue; int y = Deck.DUCT + 3; boolean edge = false;
            for (String f : Defs.DIRS) { int X = x + View.dx(f), Z = z + View.dz(f); if (!hall(X, Z) || v.d.ducts.contains(Deck.key(X, 0, Z))) continue; edge = true;
                int m = Math.floorMod(x + z, 4); if (m == 0) for (int k = Deck.GRATE; k < y; k++) { if (v.free(X, k, Z)) v.set(X, k, Z, "pipe_alu"); } else if (!v.d.stairs.contains(Deck.key(X, 0, Z)) && v.rnd.nextInt(3) > 0) { int n = 1 + v.rnd.nextInt(3); for (int k = 0; k < n; k++) if (v.free(X, y - 1 - k, Z)) v.set(X, y - 1 - k, Z, k == n - 1 ? "vine_low" : "vine"); } }
            if (v.free(x, y, z)) v.set(x, y, z, edge ? "planter_titanium" : "soil"); if (v.free(x, y + 1, z)) v.set(x, y + 1, z, edge ? v.rnd.nextInt(3) == 0 ? "leaves_magenta" : "leaves_green" : "leaves_deep");
        }
    }
    private static void up(View v, int x, int z, String s) { if (v.get(x, UP - 1, z) == null) v.bad(s, x, UP, z, "no balcony"); else v.put(x, UP, z, s); }
    /** Two banners and a band of colour on the wall above a portal. */
    private static void flags(View v, int x, int z, String key) {
        int w = x < 0 ? -16 : 15; String f = x < 0 ? "east" : "west";
        for (int s : new int[]{-2, 2}) for (int y : new int[]{UP + 4}) { if (!v.free(x, y, z + s)) continue; v.put(x, y, z + s, "banner_" + key + "[facing=" + f + "]"); v.put(x, y - 1, z + s, "banner_" + key + "_low[facing=" + f + "]"); }
        for (int k = -3; k <= 3; k++) { v.set(w, UP, z + k, "panel_" + key); v.set(w, UP + 6, z + k, Math.abs(k) == 3 ? "ivory_panel" : "strip_" + key + "[axis=z]"); } for (int y = UP + 1; y < UP + 6; y++) for (int s : new int[]{-3, 3}) v.set(w, y, z + s, "strip_" + key);
    }

    // ------------------------------------------------------------------ foyer and corridors
    /** A corridor five wide. a runs along it, b (0..4) across from the north or west wall. */
    private record Hall(View v, boolean alongX, int o, String k) {
        int x(int a, int b) { return alongX ? a : o + b; }
        int z(int a, int b) { return alongX ? o + b : a; }
        String lo() { return alongX ? "south" : "east"; }
        String hi() { return alongX ? "north" : "west"; }
        String pipe() { return switch (k) { case "hydro" -> "hydro"; case "lab" -> "life"; case "comms" -> "alu"; default -> "engineering"; }; }
        String fwd() { return alongX ? "east" : "south"; }
        void put(int a, int y, int b, String s) { v.put(x(a, b), y, z(a, b), s); }
        void set(int a, int y, int b, String s) { v.set(x(a, b), y, z(a, b), s); }
        boolean grate(int a, int b) { return shaft(x(a, b), z(a, b)); }
        /** Pressure frame: a full wall with an opening on one side, in the colour of the stretch. */
        void frame(int a, int open0, int open1) {
            for (int b = 0; b < 5; b++) for (int y = F; y < F + 8; y++) {
                boolean in = b >= open0 && b <= open1; if (in && y < F + 5) continue; boolean jamb = b == open0 - 1 || b == open1 + 1;
                put(a, y, b, y == F ? "titanium" : in ? y == F + 5 ? "panel_" + k : "titanium_panel" : jamb && y < F + 5 ? "strip_" + k : y == F + 7 ? "titanium_panel" : y == F + 1 || y >= F + 5 ? "panel_" + k : y == F + 4 ? "strip_" + k + "[axis=" + (alongX ? "z" : "x") + "]" : "screen_" + k);
            }
            for (int b : new int[]{open0, open1}) if (b == 0 || b == 4 || open1 - open0 > 0) { String f = alongX ? b == open0 ? "north" : "south" : b == open0 ? "west" : "east"; set(a, F + 4, b, "titanium_stairs[facing=" + f + ",half=top]"); }
            for (int s : new int[]{-1, 1}) for (int b = 0; b < 5; b++) if (v.free(x(a + s, b), F + 7, z(a + s, b)) && !grate(a + s, b)) set(a + s, F + 7, b, "alu_panel");
        }
        /** Shallow lit niche in the inner layer of a side wall. */
        void niche(int a, int n, boolean low, int y0, int y1, String back) { int b = low ? -1 : 5, c = low ? -2 : 6; for (int i = 0; i < n; i++) for (int y = y0; y <= y1; y++) { set(a + i, y, b, null); if (back != null) set(a + i, y, c, back); } }
        void trim(int a0, int a1) {
            for (int a = a0; a <= a1; a++) for (int b : new int[]{0, 1, 2, 3, 4}) {
                if (grate(a, b) || !v.free(x(a, b), F + 7, z(a, b))) continue; int m = Math.floorMod(a, 6); String cove = "ivory_stairs[half=top,facing="; boolean near = grate(a - 1, b) || grate(a + 1, b) || grate(a, 2);
                if ((b == 0 || b == 4) && m == (b == 0 ? 2 : 5) && v.free(x(a, b), F + 2, z(a, b)) && v.free(x(a, b), F + 1, z(a, b)) && v.free(x(a, b), F, z(a, b)) && !v.d.reserved.contains(Deck.key(x(a, b), 0, z(a, b))) && v.wall(x(a, b), F + 2, z(a, b)) != null) {
                    int n = Math.floorMod(a / 3 + b, 4); if (n == 0) v.banner(x(a, b), F + 3, z(a, b)); else if (n == 2) v.onWall(x(a, b), F + 3, z(a, b), "sconce"); else v.onWall(x(a, b), F + 2, z(a, b), "monitor_" + k);
                }
                if (b == 0 || b == 4) { set(a, F + 7, b, cove + (b == 0 ? hi() : lo()) + "]"); if (!grate(a, 0) && v.free(x(a, b), F + 6, z(a, b)) && b == 0) set(a, F + 6, 0, "pipe_" + pipe()); } else if (b == 1 && !near) set(a, F + 7, 1, "cable"); else if (b == 2 && !near) set(a, F + 7, 2, m < 4 ? "lamp_cool" : "titanium_panel");
            }
        }
    }

    /** Relief on the plain wall course of a corridor or hall: dado, a line of light, fielded panels between slim ribs. */
    private static void relief(View v) {
        for (int x = -46; x <= 46; x++) for (int z = -30; z <= 29; z++) {
            if (Plan.zone(x + .5, z + .5) != null) continue; Plan.Zone q = null; boolean ew = false;
            for (String f : Defs.DIRS) { Plan.Zone o = Plan.zone(x + .5 + View.dx(f), z + .5 + View.dz(f)); if (o != null && o.room == Room.ATRIUM) { q = o; ew = View.dz(f) != 0; } } if (q == null) continue;
            String k = Math.abs(x) < 17 ? "atrium" : z < -20 ? x < 0 ? "lounge" : "comms" : x < 0 ? "hydro" : "lab"; int m = Math.floorMod(ew ? x : z, 5); String ax = ew ? "x" : "z"; boolean nave = q.index == 1;
            for (int y = F + 1; y < F + (nave ? 17 : 7); y++) {
                Spec b = v.get(x, y, z); if (b == null || b.def == null || !b.def.id.equals("wall_atrium") && !b.def.id.equals("panel_atrium") && !(nave && b.def.id.equals("strip_atrium"))) continue; int h = y - F;
                String s = nave && h > 6 ? h == 7 ? "titanium_panel" : h == 13 ? "strip_atrium[axis=" + ax + "]" : h == 16 || h == 14 ? "ivory_panel" : m == 0 ? "ivory_rib[axis=y]" : h == 8 || h == 12 ? "ivory_panel" : null
                        : h == 1 ? "panel_" + k : h == 4 ? "strip_" + k + "[axis=" + ax + "]" : m == 0 ? "titanium_rib[axis=y]" : h == 5 ? "ivory_panel" : null;
                if (s != null) v.set(x, y, z, s);
            }
        }
    }

    private static void foyer(View v) {
        // the deck map: a turning hologram of the vessel on a plinth, back to a wall of screens
        for (int x = -3; x <= 3; x++) { boolean e = Math.abs(x) == 3; for (int y = F; y < F + 7; y++) v.put(x, y, -22, y == F ? "titanium" : e ? y == F + 6 ? "ivory_panel" : "strip_atrium" : y == F + 6 ? "panel_atrium" : Math.abs(x) < 3 && y > F + 1 && y < F + 5 ? "screen_atrium" : "titanium_panel"); }
        v.put(-1, -23, "console_atrium[facing=north]"); v.put(0, -23, "greeble"); v.put(1, -23, "console_atrium[facing=north]"); v.put(-2, -23, "titanium_panel"); v.put(2, -23, "titanium_panel");
        v.machine(0, F + 3, -23, "kinetic", "north");
        for (int s : new int[]{-1, 1}) { int x = s < 0 ? -10 : 9; v.sofa(x - (s > 0 ? 1 : 0), -26, x + (s < 0 ? 1 : 0), -26, "south"); v.put(s < 0 ? -7 : 6, -26, "planter_ivory"); v.put(s < 0 ? -7 : 6, F + 1, -26, "leaves_magenta"); v.put(s < 0 ? -7 : 6, F + 2, -26, "leaves_magenta"); }
        v.put(-6, -26, "drawers[facing=south]"); v.weapon(-6, F + 1, -26); v.shelf(5, F, -26, "south", false); v.shelf(5, F + 1, -26, "south", false);
        for (int x : new int[]{-5, 4}) { v.onWall(x, F + 4, -26, "banner_command"); v.put(x, F + 3, -26, "banner_command_low[facing=south]"); }
        Hall h = new Hall(v, true, -26, "atrium"); h.frame(-11, 3, 4); h.frame(10, 0, 2); h.trim(-9, 8);
    }

    private static void passages(View v) {
        // ---- fore passage west: the crew hall, warm and lived in
        Hall h = new Hall(v, true, -26, "lounge");
        h.frame(-18, 0, 2); h.frame(-26, 3, 4); h.frame(-35, 0, 2);
        for (int a = -16; a <= -13; a++) { h.put(a, F, 0, a == -13 ? "shelf[facing=south]" : a == -16 ? "locker[facing=south]" : "bench[facing=south]"); } h.put(-16, F + 1, 0, "locker[facing=south]"); v.weapon(-13, F + .1, -25.9); v.prop(-13, F + .57, -25.9);
        h.niche(-16, 4, false, F + 1, F + 3, "screen_atrium"); for (int a = -16; a <= -13; a++) h.set(a, F, 5, "planter_ivory"); for (int a = -16; a <= -13; a++) h.set(a, F + 1, 5, a % 2 == 0 ? "leaves_magenta" : "fern");
        for (int a = -25; a <= -24; a++) { h.put(a, F, 4 - 4, "locker[facing=south]"); h.put(a, F + 1, 0, "locker[facing=south]"); } h.put(-20, F, 4, "sofa_lounge_arm[facing=north]"); h.put(-19, F, 4, "sofa_lounge_arm[facing=north]"); h.put(-24, F, 4, "drawers[facing=north]"); v.prop(-24, F + 1, -22);
        h.niche(-22, 3, true, F + 1, F + 3, "panel_lounge"); h.set(-22, F + 1, -1, "plant_pot"); h.set(-20, F + 1, -1, "plant_pot"); h.set(-21, F + 1, -1, "lantern");
        h.put(-34, F, 4, "arcade_pink_low[facing=north]"); h.put(-34, F + 1, 4, "arcade_pink[facing=north]"); h.put(-33, F, 4, "drawers[facing=north]"); v.weapon(-33, F + 1, -22); h.put(-29, F, 4, "bench[facing=north]"); h.put(-28, F, 4, "bench[facing=north]"); h.put(-31, F, 4, "planter_ivory"); h.put(-31, F + 1, 4, "leaves_violet"); h.put(-31, F + 2, 4, "leaves_violet"); for (int a = -30; a <= -27; a++) v.onWall(a, F + 3, -22, "monitor_lounge"); h.niche(-25, 1, false, F + 1, F + 2, "panel_lounge"); h.set(-25, F + 1, 5, "lantern");
        // ---- the corner and the west gallery: a green walk between Hydroponics and the Cafeteria
        Hall g = new Hall(v, false, -42, "hydro");
        v.put(-42, -26, "planter_ivory"); v.put(-41, -26, "planter_ivory"); v.put(-42, -25, "planter_ivory"); v.put(-42, F + 1, -26, "bark"); v.put(-42, F + 2, -26, "bark"); for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) if (i + j < 4) for (int y = 3; y < 5; y++) if (i + j < 3 || y == 3) v.put(-42 + i, F + y, -26 + j, "leaves_green"); v.put(-41, F + 1, -26, "fern"); v.put(-42, F + 1, -25, "flower_violet"); v.put(-38, -22, "bench[facing=west]"); 
        g.frame(-19, 2, 4); g.frame(-10, 0, 1); g.frame(1, 2, 4);
        for (int a = -12; a <= -11; a++) { g.put(a, F, 4, "planter_ivory"); g.put(a, F + 1, 4, "leaves_deep"); g.put(a, F + 2, 4, a == -12 ? "leaves_deep" : "fern"); }
        g.niche(-17, 5, false, F + 1, F + 3, "moss"); for (int a = -17; a <= -13; a++) { g.set(a, F, 5, "planter_ivory"); g.set(a, F + 1, 5, "crop"); g.set(a, F + 3, 5, a % 2 == 0 ? "vine_low" : null); } g.put(-18, F, 4, "drawers[facing=west]"); v.weapon(-38, F + 1, -18);
        // porthole into the diner
        for (int a = -9; a <= -8; a++) { g.put(a, F, 0, "shelf[facing=east]"); v.prop(-41.9, F + .1, a); v.prop(-41.9, F + .57, a); g.put(a, F + 1, 0, "leaves_green"); } g.put(-7, F, 0, "planter_ivory"); g.put(-7, F + 1, 0, "leaves_magenta"); g.put(-7, F + 2, 0, "leaves_magenta");
        g.put(-1, F, 0, "bench[facing=east]"); g.put(0, F, 0, "planter_ivory"); g.put(0, F + 1, 0, "leaves_green"); g.niche(-2, 2, true, F + 1, F + 3, "moss"); g.set(-2, F + 1, -1, "fern"); g.set(-1, F + 3, -1, "vine_low"); g.put(3, F, 0, "crate"); v.put(-42, F + 1, 3, "crate"); g.put(2, F, 0, "locker_low[facing=east]"); v.weapon(-42, F + 1, 2);
        // ---- fore passage east: the instrument hall
        Hall e = new Hall(v, true, -26, "comms");
        e.frame(16, 3, 4); e.frame(23, 0, 2); e.frame(33, 3, 4);
        for (int a = 11; a <= 14; a++) { e.put(a, F, 0, "rack_comms[facing=south]"); e.put(a, F + 1, 0, a % 3 == 0 ? "screen_comms" : "rack_comms[facing=south]"); } e.put(12, F, 4, "bench[facing=north]"); e.put(13, F, 4, "bench[facing=north]"); e.put(14, F, 4, "drawers[facing=north]"); v.weapon(14, F + 1, -22);
        e.niche(17, 2, true, F + 1, F + 3, "panel_comms"); e.set(17, F + 1, -1, "lantern"); e.set(18, F + 1, -1, "pipe_alu"); e.set(18, F + 2, -1, "pipe_alu"); e.set(18, F + 3, -1, "pipe_alu"); e.put(17, F, 4, "locker[facing=north]"); e.put(17, F + 1, 4, "locker[facing=north]"); e.put(18, F, 4, "locker_low[facing=north]"); v.prop(18, F + 1, -22); e.put(22, F, 4, "crate"); e.put(22, F + 1, 4, "crate"); e.put(22, F, 3, "barrel");
        e.put(25, F, 4, "console_comms[facing=north]"); e.put(26, F, 4, "console_comms[facing=north]"); e.put(27, F, 4, "drawers[facing=north]"); v.prop(27, F + 1, -22); for (int a = 25; a <= 28; a++) for (int y = 2; y < 4; y++) e.set(a, F + y, 5, "screen_comms"); e.put(30, F, 4, "shelf[facing=north]"); v.weapon(30, F + .1, -22.1); v.prop(30, F + .57, -22.1); e.put(31, F, 4, "planter_ivory"); e.put(31, F + 1, 4, "leaves_violet"); e.put(31, F + 2, 4, "leaves_violet"); e.put(31, F, 0, "rack_comms[facing=south]"); e.put(31, F + 1, 0, "rack_comms[facing=south]");
        // ---- the corner and the east gallery: specimens on one side, supplies on the other
        Hall s = new Hall(v, false, 37, "lab");
        v.put(41, -26, "tank_cap"); for (int y = 1; y < 5; y++) v.put(41, F + y, -26, "tank_lab"); v.put(41, F + 5, -26, "tank_top"); v.put(40, -26, "titanium_panel"); v.put(41, -25, "titanium_panel"); v.put(40, F + 1, -26, "plant_pot"); v.put(37, -22, "bench[facing=east]");
        s.frame(-20, 0, 1); s.frame(-11, 2, 4); s.frame(-1, 0, 2);
        s.niche(-18, 5, false, F, F + 3, "panel_lab"); for (int a = -18; a <= -14; a++) { s.set(a, F, 5, "tank_cap"); for (int y = 1; y < 4; y++) s.set(a, F + y, 5, (a & 1) == 0 ? "tank_lab" : y == 1 ? "leaves_violet" : null); } s.put(-19, F, 4, "drawers[facing=west]"); v.weapon(41, F + 1, -19);
        for (int a = -10; a <= -8; a++) { s.put(a, F, 0, a == -9 ? "shelf[facing=east]" : "locker[facing=east]"); s.put(a, F + 1, 0, a == -9 ? "shelf[facing=east]" : "locker[facing=east]"); } v.prop(37.1, F + .1, -9); v.prop(37.1, F + .57, -9); v.prop(37.1, F + 1.1, -9);
        s.put(-3, F, 4, "sofa_medical_arm[facing=west]"); s.put(-2, F, 4, "sofa_medical_arm[facing=west]"); s.niche(-6, 3, true, F + 1, F + 3, "panel_medical"); s.set(-6, F + 1, -1, "tank_medical"); s.set(-5, F + 1, -1, "lantern"); s.set(-4, F + 1, -1, "tank_medical"); s.put(0, F, 4, "crate"); s.put(1, F, 4, "crate"); s.put(0, F + 1, 4, "crate"); s.put(2, F, 4, "drawers[facing=west]"); v.weapon(41, F + 1, 2); s.put(2, F, 0, "bench[facing=east]"); s.put(1, F, 0, "bench[facing=east]");
        h.trim(-37, -13); g.trim(-17, 4); e.trim(12, 37); s.trim(-18, 4);
    }

    private static void atriumFloor(View v) {
        v.floors((x, z) -> {
            if (hall(x, z)) {
                double out = hull(x, z - PZ, 8.1, 10.1), in = hull(x, z - PZ, 6.3, 8.3);
                if (z > -16 && z < 2 && out <= 1 && in > 1) return Math.abs(z - PZ) < 2 && Math.abs(x) > 5 || Math.abs(x) < 2 ? "inlay_atrium" : "water_block";
                if (x == 5 && z > 1 && z < 14) return "water_block"; if (x == 0 && z <= -14 && z > -18) return "inlay_atrium";
                String way = way(x, z); if (way != null) return way;
                boolean aisle = x <= -12 || x >= 11 || z <= -16 || z >= 22; if (aisle) return (x == -12 || x == 11) && Math.floorMod(z, 4) < 2 ? "inlay_atrium" : (x == -13 || x == 12) && z > -15 && z < 21 || (z == -17 || z == 23) && Math.abs(x) < 11 ? "ivory_tile" : "floor2_atrium";
                if (z == 8 || z == 13) return "titanium_tile"; if (z > 8 && z < 13) return "ivory_tile"; return x == -6 || x == 6 ? "floor2_atrium" : null;
            }
            boolean ew = z < -21; int a = ew ? x : z, b = ew ? z + 26 : x < 0 ? x + 42 : x - 37; String k = Math.abs(x) < 12 ? "atrium" : ew ? x < 0 ? "lounge" : "comms" : x < 0 ? "hydro" : "lab";
            if (b == 2 && Math.floorMod(a, 3) != 0) return "inlay_" + k; if (Math.floorMod(a, 6) == 0) return "titanium_tile"; return b == 0 || b == 4 ? "floor2_" + k : null;
        });
        // lights under the glazed channel
        for (int x = -15; x < 15; x++) for (int z = -19; z < 26; z++) { Spec b = v.get(x, F - 1, z); if (b != null && b.def.id.equals("water_block")) v.set(x, F - 2, z, "inlay_atrium"); }
    }

    /** A tapering path in the department's colour from each door into the hall. */
    private static String way(int x, int z) {
        Object[][] door = {{-15, -10, "cafeteria"}, {-15, 15, "cargo"}, {14, -1, "medical"}, {14, 16, "engineering"}};
        for (Object[] o : door) { int a = Math.abs(x - (int) o[0]), b = Math.abs(z - (int) o[1]); if (a > 5 || b > 2) continue; if (b == 0 && a > 0 && a < 5) return "inlay_" + o[2]; if (b + Math.max(0, a - 3) <= 2) return "floor2_" + o[2]; }
        int a = 25 - z, b = Math.abs(x + 4); if (a <= 5 && b <= 2) { if (b == 0 && a > 0 && a < 5) return "inlay_life"; if (b + Math.max(0, a - 3) <= 2) return "floor2_life"; } return null;
    }

    private static void spawns(Deck d) {
        int[][] p = {{-3, -12}, {0, -13}, {3, -11}, {7, -8}, {7, -6}, {7, -4}, {7, -2}, {6, 0}, {-7, -7}, {-7, -5}, {-7, -3}, {-7, -1}, {-5, 1}, {-1, 1}, {2, 1}, {-5, -11}};
        for (int i = 0; i < p.length; i++) d.spawns.add(new Deck.Mark("spawn" + i, Room.ATRIUM, p[i][0] + .5, F, p[i][1] + .5, (float) Math.toDegrees(Math.atan2(p[i][0], PZ - p[i][1]))));
    }

    // ------------------------------------------------------------------ cafeteria
    /** The Galley: kitchen and conveyor bar forward, booths and dining in the middle, an arcade under the mezzanine. */
    private static final class Galley {
        private static void build(View v) {
            // mezzanine to the Atrium's upper door, with its stair dividing the room
            for (int x = -23; x <= -18; x++) for (int z = -5; z <= 5; z++) if (x > -22 || z < 4) v.set(x, UP - 1, z, (x + z & 1) == 0 ? "wood" : "wood_dark");
            v.flight(-24, -5, "west", 3, "wood", "wood_dark"); for (int i = 0; i < 6; i++) v.set(-24 - i, UP - 1 - i, -4, "titanium_stairs[facing=east]"); v.rails("rail_glass");
            for (int z = -2; z <= 3; z++) v.set(-23, UP - 2, z, "strip_cafeteria[axis=z]"); for (int x = -22; x <= -18; x++) v.set(x, UP - 2, -5, x == -20 ? "wood" : "strip_cafeteria[axis=x]");
            for (int y = F; y < UP - 1; y++) { v.set(-23, y, -2, y == F ? "titanium" : "wood"); v.set(-22, y, 3, y == F ? "titanium" : "wood"); }
            for (int i = 0; i < 6; i++) for (int z : new int[]{-6}) { int y = UP - 1 - i; for (int h = F; h <= y; h++) v.put(-24 - i, h, z, h == F ? "titanium" : "wood"); v.put(-24 - i, y + 1, z, "wood_slab"); }
            walls(v); kitchen(v); bar(v); dining(v); arcade(v); mezzanine(v); lid(v);
        }

        /** Timber dado and frieze on the plain walls, menu boards over the cooking line, shelves of herbs up high. */
        private static void walls(View v) {
            for (int x = -36; x <= -17; x++) for (int z = -20; z <= 6; z++) {
                if (x != -36 && x != -17 && z != -20 && z != 6 || (x == -36 || x == -17) && (z == -20 || z == 6)) continue; boolean ew = z == -20 || z == 6, galley = z == -20 && x < -26 || x == -36 && z < -13; int m = Math.floorMod(ew ? x : z, 4);
                for (int y = F + 1; y < F + 11; y++) { Spec b = v.get(x, y, z); if (b == null || b.def == null || !b.def.id.equals("wall_cafeteria")) continue; int h = y - F; String s = h == 8 ? "strip_cafeteria[axis=" + (ew ? "x" : "z") + "]" : h == 9 ? "wood_dark" : h > 9 ? m == 0 ? "wood" : null : galley ? "ivory_tile" : h < 3 ? "wood" : m == 0 ? "wood_dark" : h == 7 ? "panel_cafeteria" : null; if (s != null) v.set(x, y, z, s); }
            }
            for (int x : new int[]{-35, -34, -33}) for (int y = 3; y < 6; y++) v.set(x, F + y, -20, "screen_cafeteria"); for (int z = -18; z <= -14; z++) for (int y = 3; y < 5; y++) v.set(-36, F + y, z, z % 2 == 0 ? "screen_cafeteria" : "wood_dark");
            for (int x = -26; x <= -24; x++) for (int y = 2; y < 6; y++) v.set(x, F + y, -20, y == 2 || y == 5 ? "wood_dark" : "screen_cafeteria");
        }

        private static void kitchen(View v) {
            v.task("04/stove", -35, -18, "east"); v.task("04/prep", -35, -15, "east"); v.task("04/serve", -30, -14, "south"); v.task("04/order", -29, -2, "south"); v.area(14, -27, -9);
            // cooking line under a steel hood
            String[] line = {"stove", "stove", "sink", "counter_cafeteria", "fridge"}; for (int i = 0; i < 5; i++) { int x = -31 + i; v.put(x, -19, line[i] + "[facing=south]"); v.put(x, F + 3, -19, "alu"); v.put(x, F + 4, -19, "alu_panel"); if (i < 3) { v.put(x, F + 3, -18, "alu_slab[type=top]"); v.put(x, F + 4, -18, "alu_panel"); } }
            for (int y = 5; y < 12; y++) if (v.free(-30, F + y, -19)) v.put(-30, F + y, -19, "alu"); v.put(-27, F + 1, -19, "fridge[facing=south]"); v.prop(-28, F + 1, -19); v.shelf(-32, F, -19, "south", true); v.shelf(-32, F + 1, -19, "south", false);
            v.hazard("stove", Hazard.Kind.HEAT, new double[]{-31, F + .9, -19, -29, F + 1.6, -18}, new double[]{0, .2, .25}, 160, 40, 80, 0, 2);
            v.floor(-30, -18, "hotplate"); v.hazard("spill", Hazard.Kind.HEAT, new double[]{-30, F, -18, -29, F + .4, -17}, new double[]{0, .15, .2}, 140, 30, 60, 50, 1);
            // the pass
            v.counter(-33, -13, -31, -13, "south", 1); v.put(-33, F + 1, -13, "lantern"); v.counter(-28, -13, -27, -13, "south", 1); v.counter(-27, -14, -27, -15, "west", 2); v.weapon(-27, F + 1, -14);
            for (int x = -33; x <= -27; x++) v.put(x, F + 4, -13, x == -33 || x == -27 ? "wood" : "lamp_warm"); for (int x : new int[]{-33, -27}) for (int y = F + 5; y < F + 12 && v.free(x, y, -13); y++) v.put(x, y, -13, "rod");
            // plate and spice shelves behind the pass
            v.put(-26, -19, "crate"); v.put(-26, F + 1, -19, "crate"); v.put(-26, -18, "barrel");
        }

        /** Bar island: dishes ride round it on a belt, bottles climb the tower in the middle. */
        private static void bar(View v) {
            for (int x = -25; x <= -19; x++) for (int z = -17; z <= -14; z++) if (x == -25 || x == -19 || z == -17 || z == -14) v.put(x, z, "counter_cafeteria[facing=" + (z == -14 ? "south" : z == -17 ? "north" : x == -25 ? "west" : "east") + "]");
            for (int x = -23; x <= -21; x++) { v.put(x, -16, "titanium_panel"); for (int y = 1; y < 5; y++) v.put(x, F + y, -16, y == 4 ? "wood" : "bottle_shelf[facing=south]"); v.put(x, -15, "rubber"); }
            v.set(-22, F, -15, null); v.set(-23, F, -15, null); v.set(-21, F, -15, null);
            v.machine(-22, F + 5, -16, "neon", "west"); v.machine(-22, F + 7, -12, "neon", "south");
            for (int x : new int[]{-24, -22, -20}) v.put(x, -13, "stool"); v.put(-26, -15, "stool");
            v.drawers(-24, -19, "south", true); v.shelf(-23, F, -19, "south", false); for (int x = -22; x <= -20; x++) { v.put(x, -19, "bottle_shelf[facing=south]"); v.put(x, F + 1, -19, "bottle_shelf[facing=south]"); v.put(x, F + 2, -19, "neon_cafeteria[facing=south,half=bottom]"); } v.pot(-18, -19, "leaves_amber"); v.put(-18, F + 2, -19, "leaves_amber");
        }

        private static void dining(View v) {
            // window booth onto the green gallery
            for (int z = -11; z <= -7; z++) for (int y = F + 1; y <= F + 3; y++) { v.set(-36, y, z, null); v.set(-37, y, z, "glass_clear"); }
            v.row(-35, -12, -34, -12, "booth[facing=south]"); v.table(-35, -10, "table_wood"); v.table(-34, -10, "table_wood"); v.row(-35, -8, -34, -8, "booth[facing=north]"); v.row(-35, -7, -34, -7, "booth[facing=south]"); v.table(-35, -6, "table_wood"); v.pendant(-35, F + 4, -10);
            // quiet booth in the south-west corner behind a screen
            v.row(-35, 4, -35, 5, "booth[facing=east]"); v.table(-33, 5, "table_wood"); v.table(-33, 4, "table_wood"); v.row(-31, 4, -31, 5, "booth[facing=west]"); v.put(-30, 5, "planter_wood"); v.put(-30, 4, "planter_wood"); for (int z = 4; z <= 5; z++) for (int y = 1; y < 3; y++) v.put(-30, F + y, z, "partition"); v.pendant(-33, F + 5, 5);
            v.put(-29, 5, "drawers[facing=north]"); v.weapon(-29, F + 1, 5); v.shelf(-28, F, 5, "north", false); v.pot(-27, 5, "leaves_green");
            // the stair's flank is a pantry wall: books, bottles and a long bench
            for (int x = -28; x <= -26; x++) { v.put(x, -7, "bench[facing=north]"); }
            v.put(-25, -7, "bookcase[facing=north]"); v.put(-25, F + 1, -7, "bottle_shelf[facing=north]"); v.put(-25, F + 2, -7, "shelfglass"); 
            for (int x = -27; x <= -24; x++) for (int y = 2; y < 4 - (x == -27 ? 1 : 0); y++) v.set(x, F + y, -6, "screen_cafeteria");
            v.put(-26, -2, "shelf[facing=south]"); v.weapon(-26, F + .1, -1.9); v.prop(-26, F + .57, -1.9); v.put(-26, F + 1, -2, "shelf[facing=south]"); v.prop(-26, F + 1.1, -1.9); v.prop(-26, F + 1.57, -1.9); v.put(-25, -2, "fridge[facing=south]"); v.put(-25, F + 1, -2, "fridge[facing=south]"); v.put(-24, -2, "drawers[facing=south]"); v.prop(-24, F + 1, -2);
            // an amber tree in the middle of the south end: from the gallery door it hides the way to Cargo
            for (int x = -33; x <= -32; x++) for (int z = 1; z <= 2; z++) { v.put(x, z, "planter_wood"); v.put(x, F + 1, z, x == -33 && z == 1 ? "bark" : z == 1 ? "fern" : "flower_amber"); }
            for (int y = 2; y < 5; y++) v.put(-33, F + y, 1, "bark");
            for (int x = -35; x <= -31; x++) for (int z = -1; z <= 3; z++) for (int y = 4; y < 7; y++) if (sq((x + 32.7) / 2.4) + sq((z - 1.2) / 2.3) + sq((y - 5) / 1.6) < 1 && v.get(x, F + y, z) == null && v.rnd.nextInt(8) > 0) v.set(x, F + y, z, "leaves_amber");
            v.put(-31, 1, "bench[facing=east]"); v.put(-31, 2, "bench[facing=east]");
            // loose tables
            int[][] t = {{-31, -9}, {-23, -10}, {-22, -8}}; for (int i = 0; i < t.length; i++) { v.table(t[i][0], t[i][1], "table_wood"); if (i != 1) { v.put(t[i][0] - 1, t[i][1], "chair[facing=east]"); v.put(t[i][0] + 1, t[i][1], "chair[facing=west]"); } else { v.put(t[i][0], t[i][1] - 1, "chair[facing=south]"); v.put(t[i][0], t[i][1] + 1, "chair[facing=north]"); } v.pendant(t[i][0], F + 5, t[i][1]); }
            // planter screen so the Atrium door does not show the whole room
            v.put(-20, -7, "planter_wood"); v.put(-20, -6, "planter_wood"); v.put(-19, -6, "planter_wood"); v.put(-18, -6, "planter_wood"); for (int[] p : new int[][]{{-20, -7}, {-20, -6}, {-19, -6}, {-18, -6}}) { v.put(p[0], F + 1, p[1], "leaves_green"); v.put(p[0], F + 2, p[1], p[1] == -7 ? "fern" : "leaves_amber"); }
        }

        private static void arcade(View v) {
            int i = 0; for (int z = -3; z <= 2; z++) { if (z == 0) { v.put(-18, 0, "drawers[facing=west]"); v.weapon(-18, F + 1, 0); continue; } String c = i++ % 2 == 0 ? "pink" : "lime"; v.put(-18, z, "arcade_" + c + "_low[facing=west]"); v.put(-18, F + 1, z, "arcade_" + c + "[facing=west]"); }
            for (int x : new int[]{-21, -20}) { String c = x == -21 ? "lime" : "pink"; v.put(x, -5, "arcade_" + c + "_low[facing=south]"); v.put(x, F + 1, -5, "arcade_" + c + "[facing=south]"); }
            v.put(-19, -2, "stool"); v.put(-19, 2, "stool"); v.put(-20, -3, "stool_dark"); v.put(-18, 5, "locker[facing=west]"); v.put(-18, F + 1, 5, "locker[facing=west]"); v.put(-18, 4, "shelf[facing=west]"); v.prop(-18.1, F + .1, 4); v.prop(-18.1, F + .57, 4);
            for (int z = -4; z <= 3; z++) v.set(-18, F + 3, z, "neon_lounge[facing=west,half=bottom]");
        }

        private static void mezzanine(View v) {
            for (int[] t : new int[][]{{-21, -3}, {-21, 2}}) { v.put(t[0], UP, t[1], "table_wood"); v.prop(t[0], UP + 1, t[1]); v.put(t[0] - 1, UP, t[1], "chair[facing=east]"); }
            v.put(-20, UP, -3, "chair[facing=west]"); v.put(-18, UP, -4, "bookcase[facing=west]"); v.put(-18, UP + 1, -4, "bookcase[facing=west]"); v.put(-18, UP, 4, "planter_wood"); v.put(-18, UP + 1, 4, "leaves_green"); v.put(-18, UP + 2, 4, "leaves_green"); v.put(-18, UP, 5, "drawers[facing=west]"); v.weapon(-18, UP + 1, 5); v.put(-20, UP, 5, "sofa_cafeteria_arm[facing=north]"); v.put(-19, UP, 5, "sofa_cafeteria_arm[facing=north]");
        }

        private static void lid(View v) {
            // timber ribs, wide warm panels and a dropped slat raft over the dining floor
            for (int z = -17; z <= 5; z += 4) for (int x = -35; x < -17; x++) if (v.free(x, F + 10, z)) v.set(x, F + 10, z, "wood");
            for (int x = -33; x <= -21; x++) for (int z = -11; z <= -7; z++) if (Math.floorMod(x, 2) == 0 && v.free(x, F + 8, z)) v.set(x, F + 8, z, "wood_dark");
            for (int x : new int[]{-33, -27, -21}) for (int z : new int[]{-11, -7}) for (int y = F + 9; y < F + 12; y++) if (v.free(x, y, z)) v.set(x, y, z, "rod");
            v.floors((x, z) -> x < -26 && z < -13 ? (x + z & 1) == 0 ? "ivory_tile" : "titanium_tile" : x > -24 && z > -6 ? (x + z & 1) == 0 ? "floor2_lounge" : "floor2_cafeteria" : x >= -30 && x < -23 && z > -3 && z < 4 ? x == -30 || x == -24 || z == -2 || z == 3 ? "wood_dark" : "wood" : x > -27 && z < -12 ? "wood_dark" : z == -12 && x % 3 != 0 || x == -32 && z > -12 && z % 3 != 0 ? "inlay_cafeteria" : null);
            for (int z : new int[]{-14, 2}) if (v.free(-35, F + 6, z)) v.banner(-35, F + 7, z); for (int x : new int[]{-31, -28}) v.onWall(x, F + 5, 5, "sconce");
        }
    }
}

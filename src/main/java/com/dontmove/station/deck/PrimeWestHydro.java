package com.dontmove.station.deck;

import static com.dontmove.station.deck.PrimeWest.air;
import static com.dontmove.station.deck.PrimeWest.blob;
import static com.dontmove.station.deck.PrimeWest.is;
import static com.dontmove.station.deck.PrimeWest.limb;
import static com.dontmove.station.deck.PrimeWest.rodUp;
import static com.dontmove.station.deck.PrimeWest.vine;

/**
 * Hydroponics, a botanical palace under one glass roof. From the boulevard the eye runs over a paved court and a lake with the
 * great lotus to the old tree, whose crown fills the west end. A canopy walk leaves the opening to Cargo, circles the trunk, looks
 * into the cascade in the north-west and comes down beside the palm house. Under it: vine arcades below the ducts, a seed library,
 * the blossom court and the irrigated field.
 */
final class PrimeWestHydro {
    private static final int F = View.F, UP = View.UP, SKY = F + 26, TX = -97, TZ = 18;
    private PrimeWestHydro() {}

    // ---- ground plan
    private static double chamfer(int x, int z) { return (x + z + 107) / 1.414; }
    /** Height of the rocks in the north-west corner. */
    private static int rock(int x, int z) {
        if (Frame.zone(x, z) == null || x > -84 || z > 6) return 0; int u = x - z;
        double e = Math.min(chamfer(x, z), Math.min(x + 106.5 + Math.max(0, z + 3) * 1.1, z + 14.5 + Math.max(0, x + 95) * 1.1));
        if (!fall(x, z)) e += .55 * Math.sin(u * .55 + 1) + .4 * Math.sin(u * 1.4);
        return e < 1.7 ? 15 : e < 2.8 ? 11 : e < 4.1 ? 7 : e < 5.7 ? 3 : e < 6.6 ? 2 : e < 7.4 ? 1 : 0;
    }
    /** Path of the cascade down the rocks. */
    private static boolean fall(int x, int z) { int u = x - z + 92; return u >= -4 && u <= 4; }
    private static boolean landing(int x, int z) { return x >= -88 && x <= -84 && z >= 8 && z <= 13; }
    private static boolean lake(int x, int z) {
        if (landing(x, z)) return false; double r = Math.hypot((x + 84) / 9.7, (z - 18.4) / 9.9);
        return r < 1 + .03 * Math.sin(x * 1.1 + z * .7);
    }
    private static boolean stream(int x, int z) {
        return Math.pow((x + 88.5) / 2.7, 2) + Math.pow((z + 3) / 3.4, 2) <= 1 || (x == -90 || x == -89) && z >= -2 && z <= 5 || (x == -91 || x == -90) && z >= 5 && z <= 14;
    }
    private static final double[][] PATHS = {{-72, 6.5, -91, 6.5}, {-91, 6.5, -100, 8.5}, {-100, 8.5, -104, 11}, {-104, 11, -104, 28}, {-104, 28, -100, 32}, {-72, 30.5, -90, 30.5}, {-90, 30.5, -100, 31.5}, {-96, 25.5, -101, 29}, {-94, 31, -95, 41}, {-87, 43, -87, 47.5},
            {-87, 47.5, -74, 47.5}, {-95, 41, -87, 43.5}, {-80, 0, -80, 6}, {-73, -5, -75, -5}, {-79, 47, -79, 36}, {-80, 41, -73, 41}};
    private static double path(double x, double z) {
        double b = 99; for (double[] s : PATHS) { double dx = s[2] - s[0], dz = s[3] - s[1], t = Math.max(0, Math.min(1, ((x - s[0]) * dx + (z - s[1]) * dz) / (dx * dx + dz * dz))); b = Math.min(b, Math.hypot(x - s[0] - dx * t, z - s[1] - dz * t)); } return b;
    }
    private static boolean ring(int x, int z, double a, double b) { double r = Math.hypot(x - TX, z - TZ); return r >= a && r < b; }
    /** Canopy walk, surface at UP. */
    private static boolean walk(int x, int z) {
        if (Frame.zone(x, z) == null) return false;
        if (x >= -79 && x <= -76 && z >= 33) return true; if (z >= 33 && z <= 35 && x >= -99 && x <= -76) return true;
        if (x >= -99 && x <= -97 && (z >= 23 && z <= 35 || z >= 2 && z <= 13)) return true; if (ring(x, z, 3, 5.7)) return true;
        if (x >= -104 && x <= -101 && z >= 12 && z <= 24) return true; if (z >= 2 && z <= 4 && x >= -99 && x <= -79) return true;
        double c = chamfer(x, z); return c >= 6 && c < 8.6 && x - z >= -103 && x - z <= -82;
    }

    static void build(View v) {
        v.cells((x, z) -> { // ---- clear the stock ceiling beams
            if (Frame.rim(x, z) > 1) v.set(x, SKY - 1, z, null); return null; });
        water(v); rocks(v); mill(v); bridge(v);
        // ---- canopy walk
        v.cells((x, z) -> { if (walk(x, z) && v.free(x, UP - 1, z)) v.set(x, UP - 1, z, is(v, x, UP - 1, z, "x") ? null : (x + z) % 5 == 0 ? "wood_dark" : "wood"); return null; });
        v.flight(-78, 2, "east", 3, "wood", "ivory_panel"); v.flight(-104, 11, "north", 2, "wood", "ivory_panel"); v.flight(-88, 36, "south", 3, "wood", "ivory_panel");
        tree(v); palmHouse(v); posts(v);
        // ---- jobs
        v.task("07/tray1", -83, -10, "east"); v.task("07/harvest", -77, -4, "west"); v.task("07/tray2", -93, 46, "north"); v.task("07/tray3", -105, 27, "east"); v.task("07/cards", -77, 43, "west"); v.area(14, -81, 30);
        field(v); inside(v); arcade(v, true); arcade(v, false); court(v); library(v); blossom(v); banks(v); promenade(v);
        ribs(v); sky(v); hanging(v); ductGarden(v); greenWall(v); v.rails("rail_glass"); dress(v); meadow(v); floors(v);
    }

    // ------------------------------------------------------------------------------------------------ water and rock
    private static void water(View v) {
        v.cells((x, z) -> { if (!lake(x, z) && !stream(x, z) || rock(x, z) > 0) return null; v.set(x, F - 1, z, null); v.set(x, F - 2, z, "water_block"); v.set(x, F - 3, z, (x * 3 + z) % 5 == 0 ? "moss" : "soil"); return null; });
        // plinth of the lotus: a stepped ivory drum in the water
        for (int x = -87; x <= -81; x++) for (int z = 15; z <= 21; z++) { double r = Math.hypot(x + 84, z - 18); if (r < 3.3) v.set(x, F - 1, z, r > 2.4 ? "strip_hydro" : "ivory_tile"); if (r < 2.4) v.set(x, F, z, r > 1.5 ? "planter_ivory" : "ivory_panel"); if (r < 2.4 && r > 1.5) v.set(x, F + 1, z, (x + z) % 2 == 0 ? "fern" : "flower_white"); }
        v.machine(-84, F + 1, 18, "bloom");
        // lily pads: planted rafts just above the water
        for (int[] p : new int[][]{{-90, 22}, {-78, 14}, {-77, 21}, {-91, 16}, {-79, 23}}) { v.set(p[0], F - 1, p[1], "moss"); v.set(p[0], F, p[1], (p[0] & 1) == 0 ? "flower_magenta" : "flower_white"); v.set(p[0] + 1, F - 1, p[1], "moss"); }
    }
    private static void rocks(View v) {
        v.cells((x, z) -> {
            int h = rock(x, z); if (h == 0) return null; boolean w = fall(x, z); int low = 99; for (String f : Defs.DIRS) { int X = x + View.dx(f), Z = z + View.dz(f); if (Frame.zone(X, Z) != null) low = Math.min(low, rock(X, Z)); }
            for (int y = 0; y < h; y++) { boolean skin = y >= low || y == h - 1 || Frame.rim(x, z) == 1; if (!skin && h > 3 && low < 90 && y < low - 1) continue; String s = w ? h == 15 && y == h - 1 ? "ivory_tile" : "water_block" : y == h - 1 ? "moss" : h > 3 ? Math.floorMod(x * 5 + y * 3 + z * 7, 11) < 2 ? "moss" : Math.floorMod(y + (x - z) / 4, 5) == 0 ? "hull_dark" : Math.floorMod(x * 3 + y * 5 + z, 7) < 3 ? "hull" : "titanium_tile" : low < h ? "planter_ivory" : "soil"; v.set(x, F + y, z, s); }
            if (w) { if (h == 15) { v.set(x, F + 15, z, "leaves_deep"); } else if (h > 3 && (x - z) % 3 == 0) v.set(x, F + h - 1, z, "ivory"); return null; }
            int c = v.rnd.nextInt(10); if (h > 3) { air(v, x, F + h, z, c < 5 ? "fern" : c < 7 ? "leaves_deep" : c < 9 ? "leaves_green" : "flower_white"); if (h == 7 && c > 5) air(v, x, F + h + 1, z, "leaves_green"); if (h == 15) { air(v, x, F + h, z, "leaves_green"); air(v, x, F + h + 1, z, c < 6 ? "leaves_green" : "leaves_deep"); } }
            else air(v, x, F + h, z, new String[]{"fern", "flower_violet", "fern", "flower_magenta", "leaves_deep", "fern", "flower_white", "fern", "crop", "fern"}[c]);
            return null;
        });
        // backs of the rocks fill the lower window niches
        for (int x = -108; x <= -82; x++) for (int z = -16; z <= 8; z++) { if (Frame.zone(x, z) != null || !Frame.inner(x, z)) continue; int h = 0; for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) h = Math.max(h, rock(x + i, z + j)); for (int y = F + 1; y < F + h; y++) if (v.get(x, y, z) == null) v.set(x, y, z, "hull"); }
        // growth hanging over the ledges
        v.cells((x, z) -> { int h = rock(x, z); if (h == 0 || fall(x, z)) return null; for (String f : Defs.DIRS) { int X = x + View.dx(f), Z = z + View.dz(f); if (rock(X, Z) + 3 < h && !fall(X, Z) && v.rnd.nextInt(4) == 0) vine(v, X, F + h - 1, Z, 1 + v.rnd.nextInt(3)); } return null; });
    }
    /** The race leaves the plunge pool on low arches and drives the wheel. */
    private static void mill(View v) {
        int hx = -89, hz = -4;
        for (int x = -97; x <= -91; x++) for (int z = hz; z <= hz + 1; z++) { if (rock(x, z) > 3) continue; for (int y = 0; y < 3; y++) v.set(x, F + y, z, y == 2 ? "water_block" : x % 2 == 0 ? "ivory" : "ivory_panel"); v.set(x, F + 3, z, null); }
        for (int z : new int[]{hz - 1, hz + 2}) for (int x = -96; x <= -91; x++) if (rock(x, z) < 4) { v.set(x, F + 2, z, "ivory"); v.set(x, F + 1, z, x == -91 ? "ivory" : v.get(x, F + 1, z) == null ? "ivory_stairs[facing=" + (z < hz ? "south" : "north") + ",half=top]" : "ivory"); v.set(x, F + 3, z, x == -91 ? "lantern" : null); }
        for (int z = hz; z <= hz + 1; z++) for (int y = 0; y < 3; y++) v.set(-91, F + y, z, "water_block");
        for (int z : new int[]{hz - 2, hz + 3}) for (int y = -1; y < 2; y++) v.set(hx, F + y, z, y == -1 ? "wood_dark" : "wood_dark");
        v.set(hx, F, hz, null); v.machine(hx, F + 1, hz, "mill", "south");
        v.set(hx, F + 2, hz + 3, "lantern"); v.set(hx, F, hz + 4, "greeble"); v.set(hx, F + 1, hz + 4, "tank_cap");
    }
    /** Arched footbridge over the southern arm of the lake. */
    private static void bridge(View v) {
        for (int x = -94; x <= -74; x++) {
            int e = Math.min(x + 94, -74 - x), h = e < 5 ? 0 : 1; String up = x < -84 ? "east" : "west";
            for (int z = 24; z <= 27; z++) {
                boolean side = z == 24 || z == 27; if (!lake(x, z) && e > 0 && v.get(x, F - 1, z) == null) v.set(x, F - 1, z, "wood_dark");
                if (side) { if (e == 0) { v.set(x, F, z, "wood_dark"); v.set(x, F + 1, z, "lantern"); continue; } v.set(x, F + h, z, "wood_dark"); if (h == 1) v.set(x, F, z, e % 5 == 0 ? "wood_dark" : null); boolean post = e % 5 == 0; v.set(x, F + h + 1, z, post ? "wood_dark" : "rail_glass"); if (post) v.set(x, F + h + 2, z, "lantern"); }
                else if (e == 0) v.set(x, F, z, "wood_stairs[facing=" + up + "]"); else if (e == 5) { v.set(x, F, z, "wood_dark"); v.set(x, F + 1, z, "wood_stairs[facing=" + up + "]"); } else v.set(x, F + h, z, "wood");
            }
        }
        v.prop(-84, F + 2, 25); v.prop(-80, F + 2, 26);
    }

    // ------------------------------------------------------------------------------------------------ the old tree
    private static void tree(View v) {
        for (int x = TX - 6; x <= TX + 6; x++) for (int z = TZ - 6; z <= TZ + 6; z++) {
            double r = Math.hypot(x - TX, z - TZ), a = Math.atan2(z - TZ, x - TX), root = 3.1 + 1.6 * Math.max(0, Math.cos(a * 5 + .6));
            for (int y = 0; y < 22; y++) { double w = y == 0 ? root : y == 1 ? root * .86 : y == 2 ? 3 : y < 5 ? 2.7 : y < 14 ? 2.3 : y < 18 ? 1.8 : 1.2; if (r <= w && (v.get(x, F + y, z) == null || is(v, x, F + y, z, "wood"))) v.set(x, F + y, z, "bark"); }
        }
        // limbs reach out over the lake and along the windows
        double[][] l = {{10, 21, 2}, {7, 19, -7}, {6, 20, 9}, {-2, 21, 9}, {-5, 20, -3}, {0, 19, -9}, {-6, 19, 5}, {3, 23, -2}};
        int i = 0; for (double[] q : l) { int s = 12 + i++ % 3 * 2; limb(v, TX, F + s, TZ, TX + q[0] * .5, F + s + (q[1] - s) * .7, TZ + q[2] * .5); limb(v, TX + q[0] * .5, F + s + (q[1] - s) * .7, TZ + q[2] * .5, TX + q[0], F + q[1], TZ + q[2]); limb(v, TX + 1, F + s, TZ, TX + q[0] * .5, F + s + (q[1] - s) * .7, TZ + q[2] * .5 + 1); }
        int lo = F + 15, hi = SKY - 2; String g = "leaves_green", k = "leaves_deep";
        blob(v, TX + 10, F + 21, TZ + 2, 5.6, 3, 5, lo, hi, g); blob(v, TX + 7, F + 19.6, TZ - 7, 5, 2.8, 4.4, lo, hi, k); blob(v, TX + 6, F + 20.4, TZ + 9, 5.2, 2.8, 4.6, lo, hi, g); blob(v, TX - 2, F + 21, TZ + 9, 5, 3, 4.6, lo, hi, k);
        blob(v, TX - 5, F + 20.5, TZ - 3, 4.6, 3, 5, lo, hi, g); blob(v, TX, F + 19.6, TZ - 9, 5, 2.8, 4.4, lo, hi, g); blob(v, TX - 6, F + 19.4, TZ + 5, 3.6, 2.4, 4, lo, hi, g); blob(v, TX + 2, F + 22.6, TZ, 7, 2.6, 7, lo, hi, g);
        for (int n = 0; n < 60; n++) { int x = TX - 9 + v.rnd.nextInt(26), z = TZ - 13 + v.rnd.nextInt(28); if (Frame.zone(x, z) == null) continue; int y = F + 14; while (y < hi && !is(v, x, y, z, "leaves")) y++; if (y < hi && v.get(x, y - 1, z) == null) vine(v, x, y - 1, z, 2 + v.rnd.nextInt(5)); }
        // glowing fruit
        for (int[] q : new int[][]{{9, 4}, {5, -6}, {4, 8}, {-3, 7}, {12, 0}, {1, -8}, {7, 1}}) { int x = TX + q[0], z = TZ + q[1], y = F + 14; while (y < hi && v.get(x, y, z) == null) y++; if (y < hi) { int m = y - 3; for (int j = y - 1; j > m; j--) air(v, x, j, z, "rod"); air(v, x, m, z, "lantern"); } }
        // belt of lights and a bench ring where the walk meets the trunk
        for (int x = TX - 3; x <= TX + 3; x++) for (int z = TZ - 3; z <= TZ + 3; z++) if (is(v, x, UP - 2, z, "bark") && ring(x, z, 2, 9)) v.set(x, UP - 2, z, "strip_hydro");
    }
    /** A palm: slim trunk with a slight lean and drooping fronds. */
    static void palm(View v, int x, int y, int z, int h, int lean, String leaf) {
        for (int i = 0; i < h; i++) v.put(x + (i > h * 2 / 3 ? lean : 0), y + i, z, "bark"); int X = x + lean, Y = y + h; air(v, X, Y, z, leaf);
        int[][] d8 = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, 1}, {1, -1}, {-1, -1}};
        for (int[] d : d8) { boolean dia = d[0] != 0 && d[1] != 0; int n = dia ? 3 : 4; for (int i = 1; i <= n; i++) air(v, X + d[0] * i, Y + (i == 1 ? 1 : i == 2 ? 1 : i == 3 ? 0 : -1), z + d[1] * i, leaf); if (dia) air(v, X + d[0] * 3, Y - 1, z + d[1] * 3, leaf); }
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) air(v, X + d[0], Y - 1, z + d[1], "flower_amber".equals(leaf) ? leaf : "vine_low");
    }
    /** Garden tree with a layered crown on a round raised bed. */
    private static void garden(View v, int x, int z, int h, String leaf, double r, double bed) {
        for (int i = -3; i <= 3; i++) for (int j = -3; j <= 3; j++) { double q = Math.hypot(i, j); if (q > bed || !v.free(x + i, F, z + j)) continue; v.put(x + i, z + j, q > bed - 1 ? "planter_ivory" : "soil"); if (q > 0) { int c = v.rnd.nextInt(8); air(v, x + i, F + 1, z + j, c < 4 ? "fern" : c == 4 ? "flower_white" : c == 5 ? "flower_magenta" : c == 6 ? "flower_violet" : "leaves_deep"); } }
        for (int i = 1; i <= h; i++) v.put(x, F + i, z, "bark");
        limb(v, x, F + h - 3, z, x + r * .7, F + h, z + r * .4); limb(v, x, F + h - 2, z, x - r * .6, F + h, z + r * .5); limb(v, x, F + h - 4, z, x - r * .2, F + h - 1, z - r * .7);
        int lo = F + 5; blob(v, x + r * .5, F + h + .6, z + r * .3, r * .8, 1.9, r * .8, lo, SKY - 3, leaf); blob(v, x - r * .55, F + h + .8, z + r * .4, r * .75, 1.8, r * .7, lo, SKY - 3, leaf); blob(v, x - r * .1, F + h - .3, z - r * .6, r * .75, 1.7, r * .65, lo, SKY - 3, leaf); blob(v, x, F + h + 2.2, z, r * .7, 1.6, r * .7, lo, SKY - 3, leaf);
    }

    // ------------------------------------------------------------------------------------------------ palm house
    private static final int GX = -84, HX = -75, GZ = -12, HZ = -1;
    private static void palmHouse(View v) {
        int[] arc = {5, 7, 8, 9, 9};
        for (int x = GX; x <= HX; x++) for (int z = GZ; z <= HZ; z++) {
            int i = Math.min(x - GX, HX - x), top = arc[i]; boolean w = i == 0, n = z == GZ || z == HZ, rib = (z - GZ) % 11 == 0 || (z - GZ) % 4 == 0 || z == HZ;
            boolean door = w && x == HX && z >= -6 && z <= -4 || z == HZ && x >= -81 && x <= -79;
            if (w || n) for (int y = 0; y < top; y++) { if (door && y < 4) continue; boolean post = w && (n || (z - GZ) % 4 == 0) || n && (i == 3 && false); v.set(x, F + y, z, door && y == 4 ? "strip_hydro[axis=" + (w ? "z" : "x") + "]" : post ? "ivory" : y == 0 ? "planter_ivory" : y == 5 && n ? "alu" : "glass_clear"); }
            v.set(x, F + top, z, rib ? "ivory" : i == 4 ? "alu" : "glass_clear"); for (int y = i == 0 ? top : arc[i - 1]; y < top; y++) v.set(x, F + y, z, rib ? "ivory" : "glass_clear");
        }
        // lit ridge
        for (int z = GZ + 1; z < HZ; z++) for (int x = -80; x <= -79; x++) { v.set(x, F + 9, z, null); v.set(x, F + 10, z, z % 4 == 0 ? "ivory" : "strip_hydro[axis=z]"); }
    }
    private static void rack(View v, int x, int z, String ax) {
        v.put(x, z, "planter_ivory"); v.put(x, F + 1, z, (x + z) % 3 == 0 ? "fern" : "crop"); v.put(x, F + 2, z, "strip_lab[axis=" + ax + "]"); v.put(x, F + 3, z, "planter_wood"); air(v, x, F + 4, z, (x + z) % 2 == 0 ? "crop" : "flower_violet");
    }
    private static void inside(View v) {
        for (int z = -7; z <= -3; z++) rack(v, -83, z, "z"); for (int z = -11; z <= -8; z++) rack(v, -76, z, "z"); for (int z = -7; z <= -6; z++) for (int x = -80; x <= -79; x++) rack(v, x, z, "z");
        v.drawers(-83, -11, "south", true); v.put(-82, -11, "counter_hydro[facing=south]"); v.put(-82, F + 1, -11, "monitor_hydro[facing=south]"); v.put(-81, -11, "counter_hydro[facing=south]"); v.prop(-81, F + 1, -11); v.shelf(-80, F, -11, "south", false); v.shelf(-79, F, -11, "south", true); v.put(-78, -11, "tank_cap"); for (int y = 1; y < 6; y++) v.put(-78, F + y, -11, y < 4 ? "tank_life" : "pipe_hydro"); v.put(-83, -2, "barrel"); v.weapon(-83, F + 1, -2); v.put(-82, -2, "crate"); v.prop(-82, F + 1, -2);
        v.put(-76, -2, "planter_ivory"); v.put(-76, F + 1, -2, "flower_amber"); v.put(-77, -2, "drawers[facing=north]"); v.prop(-77, F + 1, -2);
    }

    // ------------------------------------------------------------------------------------------------ arcades under the ducts
    private static void arcade(View v, boolean north) {
        int[] zs = north ? new int[]{-12, -8, -1, 7} : new int[]{28, 33, 38, 45};
        for (int z : zs) for (int x : new int[]{-73, -67}) {
            if (!v.free(x, F, z)) continue; for (int y = 0; y < 8; y++) v.put(x, F + y, z, y == 0 ? "titanium" : y == 1 ? "ivory_panel" : y == 7 ? "ivory_panel" : "ivory"); v.put(x, F + 8, z, "ivory");
            String in = x == -73 ? "east" : "west"; v.put(x + View.dx(in), F + 7, z, "ivory_stairs[facing=" + View.opp(in) + ",half=top]"); v.put(x + View.dx(in), F + 4, z, "sconce[facing=" + in + "]");
            v.put(x, F + 5, z + 1, "ivory_stairs[facing=north,half=top]"); if (z > -14) v.put(x, F + 5, z - 1, "ivory_stairs[facing=south,half=top]");
        }
        // hedge between the columns with gates where the paths cross, growth from the cornice
        for (int z = north ? -14 : 27; z <= (north ? 8 : 49); z++) for (int x : new int[]{-73, -67}) {
            boolean gate = x == -73 && (north ? z >= -7 && z <= -3 || z >= 1 : z >= 29 && z <= 32 || z >= 40 && z <= 42 || z >= 46 && z <= 49) || x == -67 && (north ? z == 4 || z == 5 : z == 30 || z == 31);
            if (v.free(x, F + 7, z)) v.put(x, F + 7, z, "ivory_slab[type=top]"); if (v.rnd.nextInt(3) > 0) vine(v, x, F + 6, z, gate ? 1 : 2 + v.rnd.nextInt(2));
            if (gate || !v.free(x, F, z)) continue; v.put(x, z, "planter_ivory"); v.put(x, F + 1, z, z % 3 == 0 ? "leaves_deep" : z % 3 == 1 ? "leaves_green" : z % 2 == 0 ? "flower_magenta" : "flower_white"); if (z % 3 != 2 && v.free(x, F + 2, z)) v.put(x, F + 2, z, z % 4 == 0 ? "leaves_magenta" : "leaves_green");
        }
        // garden border along the inner wall: stacked beds, climbing plants, seats
        for (int z = north ? -14 : 27; z <= (north ? 8 : 49); z++) {
            if (!v.free(-65, F, z)) continue; boolean seat = north ? z == 4 || z == 5 : z == 30 || z == 31; if (seat) { v.put(-65, z, "bench[facing=west]"); continue; }
            v.put(-65, z, "planter_ivory"); v.put(-65, F + 1, z, z % 2 == 0 ? "leaves_deep" : "fern"); int n = 2 + Math.floorMod(z * 5, 4); for (int k = 0; k < n; k++) air(v, -65, F + 12 - k, z, k == n - 1 ? "vine_low" : k % 3 == 1 ? "leaves_green" : "vine"); v.put(-66, z, z % 3 == 0 ? "planter_wood" : "planter_ivory"); v.put(-66, F + 1, z, z % 3 == 0 ? "flower_amber" : z % 3 == 1 ? "crop" : "flower_violet");
        }
        // runner of lamps and roots beneath the duct
        for (int z = north ? -13 : 37; z <= (north ? 3 : 48); z++) for (int x : new int[]{-72, -68}) if (!v.d.reserved.contains(Deck.key(x, 0, z)) || true) if (v.get(x, F + 7, z) == null && Math.floorMod(z, 3) == 0) { v.set(x, F + 7, z, "vine"); if (z % 2 == 0) v.set(x, F + 6, z, "vine_low"); }
        if (!north) { v.put(-72, 34, "bench[facing=east]"); v.put(-72, 35, "bench[facing=east]"); v.prop(-72, F + .57, 34); v.drawers(-68, 33, "west", true); v.put(-68, 34, "planter_wood"); v.put(-68, F + 1, 34, "leaves_magenta"); v.put(-68, 47, "crate"); v.prop(-68, F + 1, 47); v.put(-68, 46, "barrel"); v.weapon(-68, F + 1, 46); }
        else { v.put(-68, -10, "bench[facing=west]"); v.put(-68, -9, "bench[facing=west]"); v.put(-72, -10, "drawers[facing=east]"); v.weapon(-72, F + 1, -10); v.put(-72, -11, "crate"); v.prop(-72, F + 1, -11); v.put(-68, -1, "crate"); v.prop(-68, F + 1, -1); v.put(-68, 0, "planter_wood"); v.put(-68, F + 1, 0, "leaves_violet"); }
    }

    // ------------------------------------------------------------------------------------------------ arrival court
    private static void court(View v) {
        // two pylons carry the first arch and frame the lake
        for (int z : new int[]{8, 27}) for (int x = -75; x <= -74; x++) for (int k = 0; k < 2; k++) { int Z = z + (z == 8 ? -k : k); if (!v.free(x, F, Z)) continue; for (int y = 0; y < 26; y++) if (v.free(x, F + y, Z)) v.set(x, F + y, Z, y == 0 ? "titanium" : y == 1 || y == 9 || y == 17 ? "ivory_panel" : k == 0 && x == -74 && y > 1 && y < 8 ? "strip_hydro" : "ivory"); }
        // four long planters with palms break the view from the boulevard
        for (int[] q : new int[][]{{-70, 14}, {-70, 21}}) {
            for (int x = q[0] - 1; x <= q[0] + 2; x++) for (int z = q[1]; z <= q[1] + 1; z++) { v.put(x, z, "planter_ivory"); if (x == q[0] && z == q[1]) continue; v.put(x, F + 1, z, (x + z) % 3 == 0 ? "leaves_deep" : (x + z) % 3 == 1 ? "flower_white" : "leaves_magenta"); if ((x + z) % 3 == 2) v.put(x, F + 2, z, "leaves_magenta"); }
            palm(v, q[0], F + 1, q[1], q[1] == 14 ? 13 : 15, q[1] == 14 ? -1 : 1, "leaves_green");
            v.put(q[0] - 2, q[1], "bench[facing=west]"); v.put(q[0] - 2, q[1] + 1, "bench[facing=west]");
        }
        v.prop(-72, F + .57, 14); v.prop(-72, F + .57, 22);
        for (int[] q : new int[][]{{-66, 9}, {-66, 26}}) { v.put(q[0], q[1], "planter_ivory"); v.put(q[0] + 1, q[1], "planter_ivory"); v.put(q[0], F + 1, q[1], "leaves_deep"); v.put(q[0] + 1, F + 1, q[1], "leaves_violet"); v.put(q[0] + 1, F + 2, q[1], "leaves_violet"); }
    }
    private static void library(View v) {
        // the seed library lives under the walk: a wall of drawers and books towards the arcade
        for (int z = 36; z <= 46; z++) {
            boolean gate = z == 40 || z == 41; if (gate) { v.put(-75, F + 4, z, "wood_dark"); continue; }
            for (int y = 0; y < 5; y++) v.put(-75, F + y, z, y == 4 || z == 36 || z == 46 || z == 39 || z == 42 ? "wood_dark" : y == 0 ? "drawers[facing=west]" : y == 3 ? "wood" : "bookcase[facing=west]");
            v.put(-74, z, "planter_wood"); v.put(-74, F + 1, z, z % 2 == 0 ? "leaves_green" : "fern");
        }
        for (int z = 36; z <= 38; z++) { v.shelf(-76, F, z, "west", z == 37); v.shelf(-76, F + 1, z, "west", false); } v.shelf(-76, F, 42, "west", true); v.put(-76, 45, "drawers[facing=west]"); v.prop(-76, F + 1, 45); v.put(-76, 46, "locker_low[facing=west]"); v.weapon(-76, F + 1, 46);
        v.put(-79, 38, "table_wood"); v.prop(-79, F + 1, 38); v.put(-79, 39, "table_wood"); v.put(-79, F + 1, 39, "lantern"); v.put(-78, 38, "chair[facing=east]"); v.put(-80, 39, "stool");
        v.pendant(-78, F + 3, 41);
    }
    /** Watered crops you can walk through, with the boom at their head. */
    private static void field(View v) {
        for (int z = 38; z <= 45; z++) for (int x = -85; x <= -81; x++) { if (!v.free(x, F, z)) continue; v.set(x, F - 1, z, x == -83 ? "ivory_tile" : "soil"); if (x != -83 && z > 38) v.put(x, z, x < -83 ? "crop" : (x + z) % 3 == 0 ? "fern" : "crop"); }
        for (int x = -85; x <= -81; x++) { v.put(x, 37, x == -83 ? "greeble" : "planter_ivory"); if (x != -83) v.put(x, F + 1, 37, "leaves_deep"); }
        for (int y = 1; y < 3; y++) v.put(-83, F + y, 37, y == 2 ? "greeble" : "pipe_hydro"); v.put(-83, F + 3, 37, "lantern"); for (int z = 38; z <= 43; z++) { v.put(-82, F + 3, z, "pipe_hydro"); } v.put(-82, F + 3, 37, "pipe_hydro"); v.put(-82, F + 2, 37, "pipe_hydro");
        v.hazard("irrigation", Hazard.Kind.WATER, new double[]{-82, F, 38, -81, F + 2.2, 43}, new double[]{0, .06, .2}, 180, 30, 40, 0, 0);
        // grow towers: planted rings around a lit core, taller than the walk
        for (int[] q : new int[][]{{-90, 47}, {-82, 48}}) tower(v, q[0], q[1], q[0] == -90 ? 13 : 15);
    }
    private static void tower(View v, int x, int z, int h) {
        for (int y = 0; y < h; y++) for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
            if (Frame.zone(x + i, z + j) == null || !v.free(x + i, F + y, z + j)) continue; boolean core = i == 0 && j == 0; int k = y % 4;
            if (core) v.set(x, F + y, z, k == 0 ? "ivory" : "strip_lab"); else if (k == 0) v.set(x + i, F + y, z + j, "planter_ivory"); else if (k == 1) v.set(x + i, F + y, z + j, (i + j & 1) == 0 ? "crop" : y > 8 ? "flower_magenta" : "fern"); else if (k == 3 && y > 4 && (i == 0 || j == 0)) air(v, x + i, F + y, z + j, "vine_low");
        }
        v.set(x, F + h, z, "ivory"); rodUp(v, x, F + h + 1, z);
    }
    /** Round lawn under blossom trees with a white rotunda. */
    private static void blossom(View v) {
        int cx = -95, cz = 40; for (int i = 0; i < 8; i++) { double a = Math.PI / 8 + i * Math.PI / 4; int x = (int) Math.round(cx + Math.cos(a) * 3.9), z = (int) Math.round(cz + Math.sin(a) * 3.9); if (Frame.zone(x, z) == null) continue; for (int y = 0; y < 6; y++) v.put(x, F + y, z, y == 0 ? "titanium" : y == 5 ? "ivory_panel" : "ivory"); }
        for (int x = cx - 5; x <= cx + 5; x++) for (int z = cz - 5; z <= cz + 5; z++) { if (Frame.zone(x, z) == null) continue; double r = Math.hypot(x - cx, z - cz); if (r < 4.6 && r > 3.2) air(v, x, F + 6, z, "ivory"); else if (r <= 3.2 && r > 2.2) air(v, x, F + 7, z, "ivory"); else if (r <= 2.2 && r > .5) air(v, x, F + 8, z, (x - cx) * (z - cz) == 0 ? "ivory" : "glass_hydro"); else if (r <= .5) { air(v, x, F + 8, z, "strip_hydro"); air(v, x, F + 9, z, "ivory"); air(v, x, F + 10, z, "lantern"); } }
        v.put(cx, F + 7, cz, "chandelier"); for (int[] q : new int[][]{{-98, 40}, {-98, 41}}) if (v.free(q[0], F, q[1])) v.put(q[0], q[1], "bench[facing=east]"); v.put(-97, 38, "table_low"); v.prop(-97, F + .5, 38); v.put(-93, 38, "planter_ivory"); v.put(-93, F + 1, 38, "leaves_magenta");
        garden(v, -101, 37, 9, "leaves_magenta", 3.8, 1.5); garden(v, -90, 40, 7, "leaves_magenta", 3.2, 1.5); garden(v, -95, 46, 7, "leaves_violet", 3, 1.5);
        v.put(-91, 45, "drawers[facing=north]"); v.weapon(-91, F + 1, 45); v.put(-94, 48, "crate"); v.prop(-94, F + 1, 48);
    }
    /** Trees, reeds and seats around the lake. */
    private static void banks(View v) {
        garden(v, -89, 32, 13, "leaves_amber", 4.4, 1.5); palm(v, -77, F, 7, 12, 0, "leaves_green"); palm(v, -80, F, 8, 9, -1, "leaves_green"); v.set(-77, F - 1, 7, "soil"); v.set(-80, F - 1, 8, "soil");
        for (int[] q : new int[][]{{-79, 9}, {-77, 9}, {-81, 8}, {-79, 8}}) if (v.free(q[0], F, q[1])) v.put(q[0], q[1], "fern");
        garden(v, -94, 10, 6, "leaves_violet", 2.6, 1.5);
        v.put(-76, 29, "bench[facing=north]"); v.put(-77, 29, "bench[facing=north]"); v.prop(-77, F + .57, 29); v.put(-86, 29, "planter_ivory"); v.put(-86, F + 1, 29, "leaves_magenta"); v.put(-85, 29, "bench[facing=north]"); v.put(-84, 29, "bench[facing=north]");
        v.put(-83, 7, "crate"); v.prop(-83, F + 1, 7); v.put(-82, 7, "drawers[facing=south]"); v.weapon(-82, F + 1, 7);
        v.cells((x, z) -> { if (v.get(x, F, z) != null || v.get(x, F - 1, z) == null || lake(x, z)) return null; boolean edge = false; for (String f : Defs.DIRS) edge |= lake(x + View.dx(f), z + View.dz(f)) || stream(x + View.dx(f), z + View.dz(f)); if (edge && path(x, z) > 1.9 && x < -75 && !landing(x, z) && v.rnd.nextInt(3) > 0) v.set(x, F, z, v.rnd.nextInt(4) == 0 ? "flower_violet" : "fern"); return null; });
    }
    /** Window walk: seats and beds under the great panes. */
    private static void promenade(View v) {
        for (int z = 14; z <= 35; z++) { if (z == 26 || z == 27 || z == 28 || z == 29 || !v.free(-106, F, z) || Frame.zone(-106, z) == null) continue; int k = Math.floorMod(z, 6); if (k == 1 || k == 2) v.put(-106, z, "bench[facing=east]"); else { v.put(-106, z, "planter_ivory"); v.put(-106, F + 1, z, k == 3 ? "leaves_deep" : k == 0 ? "leaves_magenta" : "fern"); } }
        v.put(-106, 26, "drawers[facing=east]"); v.weapon(-106, F + 1, 26); v.put(-106, 29, "crate"); v.prop(-106, F + 1, 29); v.prop(-106, F + .57, 20); v.prop(-106, F + .57, 14);
        v.put(-105, 25, "divider_".isEmpty() ? null : "planter_ivory"); v.put(-105, F + 1, 25, "leaves_deep"); v.put(-105, F + 2, 25, "leaves_deep"); v.put(-105, 30, "planter_ivory"); v.put(-105, F + 1, 30, "leaves_violet"); v.put(-105, F + 2, 30, "leaves_violet");
        v.put(-104, 25, "planter_ivory"); v.put(-104, F + 1, 25, "leaves_magenta");
    }
    /** Columns below the walk, on both sides, with curved brackets. */
    private static void posts(View v) {
        for (int[] p : new int[][]{{-99, 27}, {-97, 27}, {-99, 32}, {-97, 32}, {-93, 33}, {-93, 35}, {-85, 33}, {-85, 35}, {-79, 34}, {-76, 34}, {-79, 48}, {-76, 48}, {-99, 6}, {-97, 9}, {-94, 2}, {-85, 2}, {-85, 4}, {-80, 2}, {-80, 4}, {-102, 14}, {-102, 22}, {-93, 14}, {-93, 22}}) {
            if (!v.free(p[0], F, p[1]) || v.d.reserved.contains(Deck.key(p[0], 0, p[1]))) continue; if (v.get(p[0], F - 1, p[1]) == null) { v.set(p[0], F - 1, p[1], "ivory"); }
            for (int y = 0; y < 5; y++) v.put(p[0], F + y, p[1], y == 0 ? "titanium" : y == 3 ? "strip_hydro" : "ivory");
            for (String f : Defs.DIRS) { int x = p[0] + View.dx(f), z = p[1] + View.dz(f); if (walk(x, z) && v.get(x, F + 4, z) == null) v.set(x, F + 4, z, "ivory_stairs[facing=" + View.opp(f) + ",half=top]"); }
        }
    }

    // ------------------------------------------------------------------------------------------------ roof
    /** Elliptical arches from pier to pier, tied by a ridge and purlins. */
    private static void ribs(View v) {
        for (int z : new int[]{-9, -1, 7, 15, 21, 28, 36, 44}) {
            int a = -106, b = -65; while (Frame.zone(a, z) == null) a++; double m = (a + b) / 2.0, h = (b - a) / 2.0 + .5; int last = -1;
            for (int x = a; x <= b; x++) { double k = Math.abs(x - m) / h; int y = (int) Math.round(F + 12 + 13 * Math.pow(1 - Math.pow(k, 3.2), .55)); int to = Math.min(SKY - 1, y); int from = x == a || x == b ? F + 9 : y; int next = (int) Math.round(F + 12 + 13 * Math.pow(Math.max(0, 1 - Math.pow(Math.min(1, (Math.abs(x - m) + 1) / h), 3.2)), .55)); from = Math.min(from, Math.min(to, next + 1));
                for (int y1 = from; y1 <= to; y1++) if (v.get(x, y1, z) == null || is(v, x, y1, z, "leaves")) v.set(x, y1, z, y1 == to && Math.abs(x - m) < 3 ? "strip_hydro[axis=x]" : "ivory"); }
        }
        for (int x : new int[]{-98, -85, -72}) for (int z = -13; z <= 48; z++) if (v.get(x, SKY - 1, z) == null && Frame.zone(x, z) != null && Frame.rim(x, z) > 1) v.set(x, SKY - 1, z, "alu");
    }
    private static void sky(View v) {
        v.cells((x, z) -> { if (Frame.rim(x, z) < 2) return null; boolean bar = Math.floorMod(x, 6) == 1 || Math.floorMod(z, 8) == 7; v.set(x, SKY, z, bar ? "alu" : "glass_clear"); v.set(x, SKY + 2, z, bar ? "hull" : "glass_clear"); return null; });
    }
    /** Wreaths of planting hung from the ridge, and baskets over the court and the paths. */
    private static void hanging(View v) {
        double[][] w = {{-84, 18, 5.2, F + 19}, {-80, 41, 3.4, F + 14}, {-79, -6, 3.6, F + 17}};
        for (double[] q : w) { int cx = (int) q[0], cz = (int) q[1], y = (int) q[3], r = (int) q[2] + 1; for (int x = cx - r; x <= cx + r; x++) for (int z = cz - r; z <= cz + r; z++) { double e = Math.hypot(x - cx, z - cz); if (e > q[2] + .5 || e < q[2] - .6 || v.get(x, y, z) != null) continue; v.set(x, y, z, "ivory"); air(v, x, y + 1, z, v.rnd.nextInt(3) == 0 ? "leaves_magenta" : "leaves_deep"); if (v.rnd.nextInt(3) > 0) vine(v, x, y - 1, z, 2 + v.rnd.nextInt(4)); } for (int[] s : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) { int x = cx + s[0] * (int) Math.round(q[2]), z = cz + s[1] * (int) Math.round(q[2]); if (is(v, x, y + 1, z, "leaves")) v.set(x, y + 1, z, null); rodUp(v, x, y + 1, z); } }
        for (int[] b : new int[][]{{-68, 18, 12}, {-68, 24, 10}, {-75, 18, 15}, {-93, 38, 13}, {-104, 30, 11}, {-87, 5, 12}, {-82, 34, 12}, {-76, 5, 11}, {-71, 28, 10}, {-91, -1, 13}, {-75, 34, 14}}) {
            int x = b[0], y = F + b[2], z = b[1]; if (v.get(x, y, z) != null || v.get(x, y + 1, z) != null) continue; v.set(x, y, z, "planter_wood"); for (String f : Defs.DIRS) { air(v, x + View.dx(f), y, z + View.dz(f), "leaves_deep"); vine(v, x + View.dx(f), y - 1, z + View.dz(f), 1 + v.rnd.nextInt(3)); } air(v, x, y - 1, z, "lantern"); v.set(x, y + 1, z, "leaves_green"); rodUp(v, x, y + 2, z);
        }
    }
    /** The duct reads as a hanging garden: troughs on its roof, growth over both flanks, light along the lower edge. */
    private static void ductGarden(View v) {
        v.cells((x, z) -> {
            if (!v.d.ducts.contains(Deck.key(x, 0, z))) return null; int Y = Deck.DUCT + 3;
            for (String f : Defs.DIRS) {
                int X = x + View.dx(f), Z = z + View.dz(f); if (Frame.zone(X, Z) == null || v.d.ducts.contains(Deck.key(X, 0, Z))) continue; int k = f.equals("north") || f.equals("south") ? x : z;
                air(v, x, Y, z, Math.floorMod(k, 7) == 0 ? "ivory" : "planter_ivory"); air(v, x, Y + 1, z, Math.floorMod(k, 7) == 0 ? "lantern" : Math.floorMod(k, 5) < 2 ? "leaves_magenta" : "leaves_deep");
                int n = Math.floorMod(k * 7 + k / 3, 5); air(v, X, Y, Z, "leaves_green"); for (int j = 1; j <= n; j++) air(v, X, Y - j, Z, j == n ? "vine_low" : "vine");
                if (n < 3 && v.get(X, Deck.GRATE, Z) == null) v.set(X, Deck.GRATE, Z, "neon_hydro[facing=" + f + ",half=bottom]");
            }
            return null;
        });
    }
    /** Framed vertical gardens on the inner wall between the arches. */
    private static void greenWall(View v) {
        for (int[] q : new int[][]{{-7, -3}, {1, 5}, {30, 34}, {38, 42}}) for (int z = q[0]; z <= q[1]; z++) for (int y = 13; y <= 23; y++) {
            boolean e = z == q[0] || z == q[1] || y == 13 || y == 23; if (is(v, -65, F + y, z, "vine")) v.set(-65, F + y, z, null); if (v.get(-65, F + y, z) != null) continue;
            int c = Math.floorMod(z * 3 + y * 2 + (z * y) / 5, 9); v.set(-65, F + y, z, e ? "ivory" : c < 4 ? "leaves_green" : c < 6 ? "leaves_deep" : c < 8 ? "leaves_magenta" : "leaves_violet");
        }
    }
    /** Undergrowth on the open moss: drifts of fern and flowers, boulders, low lights along the paths. */
    private static void meadow(View v) {
        String[][] drift = {{"fern", "fern", "flower_white"}, {"fern", "flower_violet", "fern"}, {"crop", "fern", "flower_magenta"}, {"fern", "flower_amber", "fern"}};
        v.cells((x, z) -> {
            if (v.get(x, F, z) != null || !is(v, x, F - 1, z, "floor") || v.d.reserved.contains(Deck.key(x, 0, z)) || path(x, z) < 2 || x > -75 || Math.abs(x + 81) < 7 && Math.abs(z - 30) < 4 || Math.hypot(x + 95, z - 40) < 5) return null; if (x > GX - 1 && x <= HX && z >= GZ && z <= HZ || x >= -80 && z >= 36) return null;
            double n = Math.sin(x * .55 + z * .23) + Math.sin(z * .61 - x * .31) + .5 * Math.sin(x * 1.7 + z * 1.3); int c = v.rnd.nextInt(6);
            if (n > .35 && c < 4) v.set(x, F, z, drift[Math.floorMod((int) Math.floor(x / 6.0) + (int) Math.floor(z / 7.0) * 3, 4)][c % 3]); return null;
        });
        for (int[] q : new int[][]{{-93, 4}, {-102, 7}, {-101, 25}, {-91, 28}, {-100, 11}, {-92, 9}}) if (v.free(q[0], F, q[1]) && !v.d.reserved.contains(Deck.key(q[0], 0, q[1])) && !lake(q[0], q[1]) && !stream(q[0], q[1])) { v.set(q[0], F, q[1], "hull"); air(v, q[0], F + 1, q[1], "fern"); if (v.free(q[0] + 1, F, q[1]) && !v.d.reserved.contains(Deck.key(q[0] + 1, 0, q[1]))) v.set(q[0] + 1, F, q[1], "moss"); }
        for (int[] q : new int[][]{{-102, 12}, {-102, 19}, {-96, 5}, {-93, 29}, {-82, 5}, {-90, 45}}) if (v.free(q[0], F, q[1]) && !v.d.reserved.contains(Deck.key(q[0], 0, q[1]))) { v.set(q[0], F, q[1], "wood_dark"); v.set(q[0], F + 1, q[1], "lantern"); }
        for (int[] q : new int[][]{{-95, 1}, {-94, 1}}) if (v.free(q[0], F, q[1])) v.put(q[0], q[1], "bench[facing=north]"); v.prop(-94, F + .57, 1);
    }
    private static void dress(View v) {
        // on the walk: seats, telescopes, baskets
        v.put(-103, UP, 14, "bench[facing=east]"); v.put(-103, UP, 15, "bench[facing=east]"); v.prop(-103, UP + .57, 14); v.put(-103, UP, 22, "planter_ivory"); v.put(-103, UP + 1, 22, "leaves_magenta"); v.put(-103, UP, 21, "drawers[facing=east]"); v.weapon(-103, UP + 1, 21); 
        v.put(-78, UP, 37, "planter_ivory"); v.put(-78, UP + 1, 37, "leaves_deep"); v.put(-78, UP + 2, 37, "leaves_deep"); v.put(-77, UP, 37, "bench[facing=south]"); v.prop(-77, UP + .57, 37); v.put(-78, UP, 44, "crate"); v.weapon(-78, UP + 1, 44); v.put(-77, UP, 41, "planter_wood"); v.put(-77, UP + 1, 41, "leaves_amber");
        v.put(-91, UP, 34, "planter_ivory"); v.put(-91, UP + 1, 34, "leaves_violet"); v.put(-83, UP, 34, "bench[facing=south]"); v.put(-84, UP, 34, "bench[facing=south]"); v.prop(-84, UP + .57, 34); v.put(-86, UP, 3, "planter_wood"); v.put(-86, UP + 1, 3, "leaves_magenta"); v.put(-85, UP, 3, "crate"); v.prop(-85, UP + 1, 3);
        for (int[] q : new int[][]{{-65, 8}, {-65, 27}}) v.banner(q[0], F + 16, q[1]);
    }
    private static void floors(View v) {
        v.floors((x, z) -> {
            if (v.d.reserved.contains(Deck.key(x, 0, z)) && String.valueOf(v.get(x, F, z)).equals("outline")) return null;
            if (x > GX && x < HX && z > GZ && z < HZ) return (x + z & 1) == 0 ? "ivory_tile" : "floor2_hydro";
            boolean arc = x >= -72 && x <= -68 && (z <= 8 || z >= 27); if (arc) return x == -72 || x == -68 ? "floor2_hydro" : x == -70 && Math.floorMod(z, 4) == 2 ? "inlay_hydro" : "ivory_tile";
            if (x >= -74 && z >= 9 && z <= 26) { double r = Math.hypot(x + 74.5, z - 17.5); int e = Math.min(z - 9, 26 - z); if (e == 0) return "floor2_hydro"; if (r > 4.5 && r < 5.6 || r > 9.6) return "floor2_hydro"; if (z == 17 || z == 18) return Math.floorMod(x, 3) == 0 ? "inlay_hydro" : "alu_panel"; return "ivory_tile"; }
            double r = Math.hypot(x + 95, z - 40); if (r < 4.6) return r > 3.4 ? "floor2_hydro" : r < 1.3 ? "inlay_hydro" : "ivory_tile"; if (landing(x, z)) return x == -86 && z == 11 ? "inlay_hydro" : "ivory_tile";
            double p = path(x, z); return p < 1.35 ? (x * 7 + z * 3) % 13 == 0 ? "inlay_hydro" : "ivory_tile" : p < 2 ? "floor2_hydro" : x >= -80 && x <= -75 && z >= 36 && z <= 46 ? (x + z & 1) == 0 ? "wood" : "wood_dark" : "moss";
        });
    }
}

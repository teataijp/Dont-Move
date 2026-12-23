package com.dontmove.station.deck;

/**
 * The Lounge: a grand salon. Ballroom under the great carousel with a horseshoe balcony, a conservatory in the cut corner, twin
 * jellies in a tall column where two vistas cross, an aquarium wall with a tunnel through it, a sunken pit, the long bar and
 * a card library.
 */
final class PrimeBowLounge {
    private static final int F = View.F, UP = View.UP, C = F + 16;
    private static View v;
    private PrimeBowLounge() {}

    static void build(View view) {
        v = view; PrimeBow.noBeams(v);
        PrimeBow.casing(v, -62, -62, -39, -62, "panel_lounge", 5); PrimeBow.casing(v, -62, -56, -50, -56, "panel_lounge", 5); PrimeBow.casing(v, -44, -56, -39, -56, "panel_lounge", 5); PrimeBow.casing(v, -63, -62, -63, -56, "panel_lounge", 5);
        PrimeBow.casing(v, -50, -55, -50, -41, "panel_lounge", 5); PrimeBow.casing(v, -44, -55, -44, -41, "panel_lounge", 5);
        PrimeBow.casing(v, -73, -53, -51, -53, "panel_lounge", 5); PrimeBow.casing(v, -66, -47, -51, -47, "panel_lounge", 5); PrimeBow.casing(v, -67, -47, -67, -41, "panel_lounge", 5); PrimeBow.casing(v, -73, -52, -73, -41, "panel_lounge", 5);
        ballroom(); aquarium(); pit(); jelly(); bar(); garden(); library();
        PrimeBow.niches(v); v.rails("rail_glass"); v.put(-41, UP, -68, "rail_glass");
        ceiling(); floor();
    }

    // ---- ballroom: floor of light, horseshoe balcony, stage, carousel with the mirror ball under its hub
    private static void ballroom() {
        v.walkway(-59, -74, -55, -62, "wood_dark"); v.walkway(-54, -74, -39, -72, "wood_dark"); v.walkway(-41, -71, -39, -68, "wood_dark");
        v.flight(-41, -67, "south", 3, "wall_lounge", "panel_lounge"); v.flight(-60, -71, "west", 3, "wall_lounge", "panel_lounge");
        for (int z = -71; z <= -62; z++) v.set(-55, UP - 1, z, "strip_lounge[axis=z]"); for (int x = -55; x <= -42; x++) v.set(x, UP - 1, -72, "strip_lounge[axis=x]"); for (int z = -72; z <= -68; z++) v.set(-41, UP - 1, z, "strip_lounge[axis=z]");
        for (int[] p : new int[][]{{-54, -71}, {-43, -71}, {-54, -63}, {-43, -63}, {-50, -56}, {-45, -56}, {-60, -56}}) if (p[0] != -45 && p[0] != -50) PrimeBow.pier(v, p[0], p[1], 16, "ivory_panel");
        // stage under the west balcony: grand piano, booth, back wall of light
        for (int x = -59; x <= -55; x++) for (int z = -71; z <= -64; z++) v.put(x, z, x == -55 ? "wall_lounge_stairs[facing=west]" : (x + z & 1) == 0 ? "wood_dark" : "wood");
        for (int z = -71; z <= -64; z++) for (int y = 1; y < 5; y++) v.put(-59, F + y, z, z == -71 || z == -64 ? "strip_lounge" : y == 4 ? "wood_dark" : (y + z) % 3 == 0 ? "screen_lounge" : "panel_lounge");
        for (int z = -70; z <= -69; z++) v.put(-57, F + 1, z, "console_lounge[facing=west]"); v.weapon(-57, F + 1.72, -70); v.put(-57, F + 1, -71, "greeble"); v.put(-57, F + 2, -71, "greeble"); v.put(-57, F + 1, -68, "titanium_panel"); v.put(-57, F + 2, -68, "lamp_cool");
        for (int x = -58; x <= -57; x++) { v.put(x, F + 1, -66, "titanium"); v.put(x, F + 1, -65, "ivory_slab[type=top]"); v.put(x, F + 2, -66, "titanium_stairs[facing=north]"); } v.put(-58, F + 1, -64, "stool_dark"); v.put(-58, F + 1, -67, "planter_titanium"); v.put(-58, F + 2, -67, "leaves_violet"); v.prop(-57, F + 2, -65);
        v.machine(-47, F + 7, -67, "disco"); v.machine(-47, F + 11, -67, "carousel");
        for (int x = -48; x <= -45; x++) for (int z = -68; z <= -65; z++) v.set(x, C - 1, z, "titanium_panel");
        // banquettes in the window bays under the north balcony
        for (int x : new int[]{-52, -48, -44}) { v.sofa(x, -74, x + 1, -74, "south"); v.put(x + 2, -74, "table_low"); v.prop(x + 2, F + .5, -74); } v.put(-53, -74, "planter_titanium"); v.put(-53, F + 1, -74, "leaves_magenta");
        for (int x = -53; x <= -41; x += 3) v.set(x, UP - 1, -73, "lamp_warm"); v.pot(-39, -74, "leaves_violet"); v.shelf(-39, F, -72, "west", true); v.shelf(-39, F + 1, -72, "west", false); v.drawers(-39, -71, "west", false); v.sofa(-39, -70, -39, -68, "west");
        for (int x = -58; x <= -56; x++) for (int z = -70; z <= -63; z++) if (v.free(x, UP, z)) v.set(x, UP, z, "rug_lounge");
        // balcony: salon seats, potted hedges
        for (int x : new int[]{-52, -46}) { for (int i = 0; i < 3; i++) v.put(x + i, UP, -74, "sofa_lounge" + (i == 1 ? "" : "_arm") + "[facing=south]"); PrimeBow.top(v, x + 3, UP, -74, "table_low", .5, false); v.put(x - 1, UP, -74, "planter_titanium"); v.put(x - 1, UP + 1, -74, "leaves_magenta"); }
        v.put(-39, UP, -74, "planter_titanium"); v.put(-39, UP + 1, -74, "leaves_violet"); PrimeBow.top(v, -39, UP, -71, "drawers[facing=west]", 1, true); PrimeBow.top(v, -39, UP, -70, "table_low", .5, false);
        for (int z = -66; z <= -64; z++) v.put(-59, UP, z, "sofa_lounge" + (z == -65 ? "" : "_arm") + "[facing=east]"); PrimeBow.top(v, -59, UP, -67, "drawers[facing=east]", 1, true); v.put(-59, UP, -63, "planter_titanium"); v.put(-59, UP + 1, -63, "leaves_violet"); PrimeBow.top(v, -57, UP, -65, "table_low", .5, false);
        v.put(-59, UP, -73, "bookcase[facing=east]"); v.put(-59, UP + 1, -73, "bookcase[facing=east]"); v.put(-58, UP, -74, "bookcase[facing=south]"); v.put(-58, UP + 1, -74, "bookcase[facing=south]"); v.prop(-58, UP + 2, -74);
    }

    // ---- aquarium wall, sixteen long, with a glass tunnel to the pit
    private static void aquarium() {
        for (int z = -56; z <= -41; z++) for (int x = -53; x <= -51; x++) for (int y = 0; y < 8; y++) {
            boolean tunnel = z >= -52 && z <= -50, end = z == -56 || z == -41, jamb = z == -53 || z == -49, mid = x == -52; if (tunnel && y < 3) continue; String s;
            if (y == 7) s = mid ? "titanium_panel" : "strip_lounge[axis=z]"; else if (tunnel && y == 3) s = "glass_clear"; else if (y == 0) s = "titanium_panel"; else if (end) s = mid ? "panel_lounge" : "titanium_rib"; else if (jamb && y < 4) s = "glass_clear"; else if (!mid) s = "glass_clear";
            else s = y == 1 ? (z % 4 == 0 ? "leaves_violet" : PrimeBow.hash(z, 5) % 3 == 0 ? "leaves_magenta" : PrimeBow.hash(z, 5) % 3 == 1 ? "moss" : "leaves_deep") : "water_block"; // the fish keep above the weed
            v.put(x, F + y, z, s);
        }
        v.machine(-50, F + 7, -45, "aquarium", "east"); v.machine(-50, F + 8, -46, "aquarium", "east"); v.machine(-50, F + 7, -53, "aquarium", "east");
        for (int z = -46; z <= -41; z++) { v.put(-52, F + 8, z, "planter_titanium"); v.put(-52, F + 9, z, z % 3 == 0 ? "leaves_magenta" : "leaves_violet"); } for (int z = -55; z <= -54; z++) { v.put(-52, F + 8, z, "planter_titanium"); v.put(-52, F + 9, z, "leaves_violet"); }
        v.task("15/filter", -55, -46, "west"); v.task("15/feeder", -50, -46, "east"); v.task("15/temperature", -50, -55, "east");
        v.put(-54, -42, "drawers[facing=west]"); v.weapon(-54, F + 1, -42); v.put(-54, -41, "planter_titanium"); v.put(-54, F + 1, -41, "leaves_magenta"); v.put(-54, -43, "greeble"); v.put(-54, F + 1, -43, "greeble"); v.put(-54, F + 2, -43, "titanium_slab");
    }

    // ---- sunken pit, two steps down, open towards the tunnel and the garden
    private static void pit() {
        PrimeBow.sink(v, -63, -55, -58, -44, 2, "floor2_lounge", "panel_lounge");
        for (int z = -51; z <= -50; z++) { v.put(-58, F - 1, z, "wall_lounge_stairs[facing=east]"); v.put(-58, F - 2, z, "wall_lounge"); v.put(-59, F - 2, z, "wall_lounge_stairs[facing=east]"); }
        for (int x = -61; x <= -60; x++) { v.put(x, F - 1, -55, "wall_lounge_stairs[facing=north]"); v.put(x, F - 2, -55, "wall_lounge"); v.put(x, F - 2, -54, "wall_lounge_stairs[facing=north]"); v.put(x, F - 1, -44, "wall_lounge_stairs[facing=south]"); v.put(x, F - 2, -44, "wall_lounge"); v.put(x, F - 2, -45, "wall_lounge_stairs[facing=south]"); }
        for (int z = -53; z <= -46; z++) v.put(-63, F - 2, z, "sofa_lounge" + (z == -53 || z == -46 ? "_arm" : "") + "[facing=east]"); for (int z = -49; z <= -46; z++) v.put(-58, F - 2, z, "sofa_lounge" + (z == -49 || z == -46 ? "_arm" : "") + "[facing=west]");
        for (int z = -55; z <= -44; z++) if (v.free(-63, F - 1, z)) v.set(-63, F - 1, z, "neon_lounge[facing=east,half=top]");
        for (int[] c : new int[][]{{-63, -55}, {-62, -55}, {-63, -44}, {-58, -44}, {-58, -53}, {-58, -55}}) { v.put(c[0], F - 2, c[1], "planter_titanium"); v.set(c[0], F - 1, c[1], c[1] % 2 == 0 ? "leaves_violet" : "leaves_magenta"); }
        PrimeBow.top(v, -62, F - 2, -44, "drawers[facing=north]", 1, true); PrimeBow.top(v, -59, F - 2, -44, "drawers[facing=north]", 1, false);
        // fire of light in the middle
        for (int x = -61; x <= -60; x++) for (int z = -51; z <= -48; z++) { v.set(x, F - 3, z, "inlay_lounge"); v.put(x, F - 2, z, z == -51 || z == -48 ? "table_low" : "glass_lounge"); } v.prop(-61, F - 1.5, -51); v.prop(-60, F - 1.5, -48); v.prop(-61, F - 1.5, -48); v.put(-60, F - 1, -51, "lantern"); 
        for (int x = -61; x <= -60; x++) for (int z = -50; z <= -49; z++) v.set(x, F - 3, z, "lamp_warm");
        // hanging lights at three heights over the pit where the ceiling is free
        for (int[] c : new int[][]{{-62, 8, -45}, {-59, 10, -44}, {-60, 7, -43}, {-57, 9, -45}, {-61, 11, -42}, {-58, 7, -54}, {-61, 9, -55}}) { v.put(c[0], F + c[1], c[2], "chandelier"); for (int y = F + c[1] + 1; y < C && v.free(c[0], y, c[2]); y++) v.set(c[0], y, c[2], "rod"); }
        v.sofa(-64, -41, -61, -41, "north"); v.put(-60, -41, "table_low"); v.prop(-60, F + .5, -41); v.sofa(-59, -41, -57, -41, "north"); for (int x = -60; x <= -56; x++) if (v.free(x, F, -43)) v.set(x, F, -43, "rug_lounge"); v.pot(-56, -41, "leaves_violet");
    }

    // ---- jelly column, twelve high
    private static void jelly() {
        for (int x = -70; x <= -66; x++) for (int z = -59; z <= -55; z++) {
            int a = Math.abs(x + 68), b = Math.abs(z + 57); if (a == 2 && b == 2) continue; boolean wall = a == 2 || b == 2, post = a + b == 3;
            v.put(x, z, wall ? "panel_lounge" : "titanium_panel"); if (!wall) v.set(x, F, z, a + b == 0 ? "lamp_cool" : "inlay_lounge");
            for (int y = 1; y < 13 && wall; y++) v.put(x, F + y, z, post && (y == 1 || y == 7 || y == 12) ? "titanium_rib" : "glass_clear");
            v.put(x, F + 13, z, wall ? "titanium_rib" : "titanium_panel"); for (int y = 14; y < 16; y++) v.put(x, F + y, z, y == 14 && wall ? "strip_lounge" : "titanium_panel");
        }
        v.machine(-68, F + 4, -57, "jelly"); v.machine(-68, F + 10, -57, "jelly", "east");
        for (int[] c : new int[][]{{-70, -59}, {-66, -59}, {-70, -55}, {-66, -55}}) { v.put(c[0], c[1], "planter_titanium"); v.put(c[0], F + 1, c[1], "leaves_violet"); }
    }

    // ---- the long bar with bottle towers on the wall piers
    private static void bar() {
        for (int z = -54; z <= -43; z++) {
            boolean end = z == -54 || z == -43; v.put(-42, z, end ? "titanium_panel" : "counter_lounge[facing=west]"); if (end) { v.put(-42, F + 1, z, "lantern"); }
            else { if (z % 2 == 0) { v.put(-43, z, "stool_dark"); if (z == -48) v.weapon(-42, F + 1, z); else v.prop(-42, F + 1, z); } }
            boolean tower = Math.floorMod(z, 6) == 0 || Math.floorMod(z, 6) == 5; v.put(-39, z, tower ? "wood_dark" : "counter_lounge[facing=west]");
            for (int y = 1; y < (tower ? 13 : 3); y++) v.put(-39, F + y, z, tower && y % 4 == 0 ? "strip_lounge[axis=z]" : tower && y == 12 ? "wood_dark" : "bottle_shelf[facing=west]"); if (!tower) v.put(-39, F + 3, z, "wood_slab");
            for (int x = -43; x <= -42; x++) v.put(x, F + 6, z, x == -43 && z % 3 == 0 ? "lamp_warm" : "wood_dark"); if (z % 5 == 0) for (int y = 7; y < 8; y++) v.put(-43, F + y, z, "rod");
        }
        for (int z : new int[]{-54, -49, -44}) { for (int y = 7; y < 16 && v.free(-42, F + y, z); y++) v.set(-42, F + y, z, "rod"); } for (int z = -54; z <= -43; z++) v.put(-43, F + 5, z, "neon_lounge[facing=west,half=top]");
        v.put(-39, -55, "fridge[facing=west]"); v.put(-39, -42, "rack_lounge[facing=west]"); v.put(-39, F + 1, -42, "rack_lounge[facing=west]"); v.drawers(-39, -41, "west", true); v.pot(-41, -41, "leaves_magenta");
    }

    // ---- conservatory in the cut corner: two big trees, glass pond, benches
    private static void garden() {
        v.tree(-70, -63, "leaves_magenta", 10, 2); v.tree(-62, -65, "leaves_violet", 7, 1); for (int x = -59; x <= -55; x++) for (int z = -70; z <= -62; z++) for (int y = UP; y < UP + 5; y++) { Spec l = v.get(x, y, z); if (l != null && l.def != null && l.def.leaves && y > UP + 1) v.set(x, y, z, null); else if (l != null && l.def != null && l.def.leaves && (x != -59 || z != -63)) v.set(x, y, z, null); } v.pot(-68, -71, "leaves_amber"); v.pot(-67, -72, "leaves_green"); v.pot(-66, -73, "leaves_amber"); v.pot(-65, -73, "fern");
        for (int x = -70; x <= -61; x++) for (int z = -69; z <= -60; z++) { double r = Math.hypot((x + 65.2) / 1.25, z + 63.6); if (r < 2.4 && v.get(x, F, z) == null) { v.floor(x, z, "water_block"); v.set(x, F - 2, z, "inlay_lounge"); } else if (r < 3.2) v.floor(x, z, "moss"); }
        v.put(-65, -60, "bench[facing=north]"); v.put(-64, -60, "bench[facing=north]"); v.put(-73, -59, "bench[facing=east]"); v.put(-73, -58, "bench[facing=east]"); v.drawers(-73, -60, "east", true); v.pot(-73, -57, "flower_violet");
        v.put(-62, -73, "planter_titanium"); v.put(-62, F + 1, -73, "fern"); v.put(-61, -73, "planter_titanium"); v.put(-61, F + 1, -73, "flower_white"); v.table(-63, -73, "table_wood"); v.put(-60, -73, "bookcase[facing=south]"); v.put(-60, F + 1, -73, "bookcase[facing=south]"); v.prop(-60, F + 2, -73);
        for (int z = -63; z <= -62; z++) { v.put(-60, z, "planter_titanium"); v.put(-60, F + 1, z, z % 2 == 0 ? "leaves_deep" : "leaves_green"); v.put(-60, F + 2, z, "leaves_green"); }
    }

    // ---- card library along the south-west way in
    private static void library() {
        v.task("15/card", -73, -46, "east"); v.area(14, -53, -59);
        for (int z = -53; z <= -47; z++) { if (z == -48 || z == -47) for (int y = 0; y < 3; y++) v.put(-74, F + y, z, "bookcase[facing=east]"); }
        for (int y = 0; y < 3; y++) { v.put(-74, F + y, -43, "bookcase[facing=east]"); v.put(-74, F + y, -42, "bookcase[facing=east]"); } v.drawers(-74, -41, "east", true); v.shelf(-74, F, -49, "east", true); v.shelf(-74, F + 1, -49, "east", false); v.sofa(-74, -52, -74, -50, "east");
        for (int z = -47; z <= -43; z++) for (int y = 0; y < 5; y++) { v.put(-67, F + y, z, y == 0 ? "wood_dark" : y == 4 ? "planter_wood" : z == -47 || z == -43 ? "strip_lounge" : "bookcase[facing=west]"); v.put(-66, F + y, z, y == 0 ? "wood_dark" : y == 4 ? "planter_wood" : z == -47 || z == -43 ? "wood_dark" : y == 2 && z == -45 ? "monitor_lounge[facing=east]" : "bookcase[facing=east]"); }
        for (int z = -47; z <= -43; z++) { v.put(-67, F + 5, z, z % 2 == 0 ? "leaves_violet" : "leaves_deep"); v.put(-66, F + 5, z, z % 2 == 0 ? "leaves_deep" : "leaves_violet"); } v.divider(-73, -43, -72, -43);
    }
    private static double band(int x, int z) { double m = (z + 3.2 * Math.sin(x * .21) + 1.4 * Math.sin(x * .53 + 1)) % 7; return m < 0 ? m + 7 : m; }
    private static void ceiling() {
        v.ceiling(C, (x, z) -> { double r = Math.hypot(x + 47, z + 67); if (r < 11.5) { int k = (int) r; return k % 4 == 3 ? "lamp_warm" : k % 4 == 1 ? "inlay_lounge" : "titanium_tile"; } double m = band(x, z); return m < 1 ? "inlay_lounge" : m < 2.2 ? "ivory_tile" : m > 5.4 && Math.floorMod(x, 7) < 2 ? "lamp_cool" : m > 5 ? "titanium_tile" : "wall_lounge"; });
        v.cells((x, z) -> { double r = Math.hypot(x + 47, z + 67); if (r > 6.5 && r < 7.6 && z < -62 && v.free(x, C - 1, z)) v.set(x, C - 1, z, "strip_lounge"); else if (r > 10 && r < 11 && z < -62 && v.free(x, C - 1, z)) v.set(x, C - 1, z, "ivory_panel"); return null; });
    }
    private static void floor() {
        v.floors((x, z) -> {
            double r = Math.hypot(x + 47, z + 67);
            if (z < -61 && x > -55 && r < 9.5) return r < 4.6 ? "dance_floor" : r < 5.6 ? "inlay_lounge" : (x + z & 1) == 0 ? "wood" : "wood_dark";
            if (z >= -61 && z <= -57 && x > -64) return z == -61 || z == -57 ? "ivory_tile" : z == -59 && x % 3 == 0 ? "inlay_lounge" : "floor2_lounge";
            if (x >= -49 && x <= -45 && z > -57) return x == -49 || x == -45 ? "ivory_tile" : x == -47 && z % 3 == 0 ? "inlay_lounge" : "floor2_lounge";
            if (x > -45 && z > -57) return (x + z & 1) == 0 ? "wood" : "wood_dark"; if (x < -63 && z < -57) return (x * 3 + z) % 5 == 0 ? "moss" : "ivory_tile";
            if (x < -67 && z > -54) return x == -72 || x == -68 ? "ivory_tile" : (x + z & 1) == 0 ? "wood_dark" : "wood"; if (x >= -65 && x <= -54 && z > -57) return x == -65 || x == -54 || z == -56 || z == -42 ? "ivory_tile" : z >= -52 && z <= -50 ? "inlay_lounge" : (x + z & 1) == 0 ? "wood_dark" : "wood"; double m = band(x, z); return m < 1.5 ? "floor2_lounge" : null;
        });
    }
}

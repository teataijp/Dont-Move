package com.dontmove.station.deck;

/**
 * Command: a cathedral of a bridge. Narthex between the captain's cabin and the chart court, a crossing under the cased duct, a
 * nave of paired piers with pointed arches, terraces of crew stations rising to the thrones under the great astrolabe, stairs
 * from the dais up to both side galleries, and the helm in a well below the bow window.
 */
final class PrimeBowCommand {
    private static final int F = View.F, UP = View.UP, C = F + 20;
    private static View v;
    private PrimeBowCommand() {}

    /** Cells between the axis and the wall on one side. */
    private static int n(int z) { int i = 0; while (Frame.zone(i, z) != null) i++; return i; }
    /** Draws on both sides of the axis; east is given, west is mirrored. */
    private static void both(int x, int y, int z, String s) { v.put(x, y, z, s); v.put(-1 - x, y, z, PrimeBow.flip(s)); }
    /** Height of the terraces above the main floor. */
    private static int level(int x, int z) {
        int i = x < 0 ? -1 - x : x;
        if (z <= -72 && z >= -79 && i < 8) return 3; if (i < 4 && z >= -82 && z < -79) return 83 + z;
        if (z <= -68 && z >= -73 && i < (z == -68 ? 9 : 10)) return 2; if (z <= -64 && z >= -73 && i < (z == -64 ? 10 : z == -65 ? 11 : 12)) return 1; return 0;
    }
    private static boolean edge(int x, int z, int l) { for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) if (level(x + a, z + b) < l) return true; return false; }
    private static int inner(int z) { return z >= -78 && z <= -74 ? 11 : n(z) - 5; }

    static void build(View view) {
        v = view; Deck d = v.d; PrimeBow.noBeams(v);
        // ---- helm well under the bow window
        PrimeBow.sink(v, -6, -89, 5, -84, 1, "floor2_command", "panel_command");
        for (int x = -6; x <= 5; x++) v.put(x, F - 1, -84, "titanium_stairs[facing=south]");
        for (int x = -6; x <= 5; x++) if (x != -1 && x != 0) v.put(x, F - 1, -89, Math.abs(x + .5) > 5 ? "greeble" : "console_command[facing=south]");
        for (int x = -1; x <= 0; x++) { v.put(x, F - 1, -89, "titanium_panel"); v.set(x, F - 2, -88, "inlay_command"); v.set(x, F - 2, -85, "inlay_command"); }
        v.fill(-1, F - 1, -87, 0, F - 1, -86, "titanium_panel"); v.machine(-1, F + 1, -87, "helm");
        both(3, F - 1, -88, "chair[facing=north]"); both(4, F - 1, -86, "stool"); both(8, F, -87, "bench[facing=west]"); both(8, F, -86, "bench[facing=west]"); v.prop(2, F - .3, -89); v.prop(-3, F - .3, -89); v.prop(4, F - .3, -89);

        // ---- terraces
        v.cells((x, z) -> {
            int l = level(x, z); if (l == 0) return null; String s = null;
            for (String f : Defs.DIRS) if (level(x + View.dx(f), z + View.dz(f)) == l - 1 && (z > -80 || f.equals("north")) && !(z < -73 && z > -80 && !f.equals("south"))) { s = "wall_command_stairs[facing=" + View.opp(f) + "]"; if (f.equals("south") || f.equals("north")) break; }
            int i = x < 0 ? -1 - x : x; for (int y = 0; y < l; y++) v.put(x, F + y, z, y < l - 1 ? "titanium" : s != null ? s : i == 0 ? "inlay_command" : i == 3 || edge(x, z, l) ? "wall_command" : "titanium_tile"); return null;
        });
        for (int z = -79; z <= -74; z++) for (int y = 0; y < 2; y++) { v.set(7, F + y, z, y == 0 ? "panel_command" : z % 2 == 0 ? "screen_command" : "inlay_command"); v.set(-8, F + y, z, y == 0 ? "panel_command" : z % 2 == 0 ? "screen_command" : "inlay_command"); }

        // ---- side galleries, met by stairs from the crossing and from the dais
        for (int z = -81; z <= -68; z++) for (int i = inner(z); i < n(z); i++) { String s = i == inner(z) || z == -81 ? "titanium_rib[axis=z]" : i == inner(z) + 2 ? "inlay_command" : "titanium_tile"; v.set(i, UP - 1, z, s); v.set(-1 - i, UP - 1, z, s); }
        v.flight(19, -67, "south", 3, "wall_command", "panel_command"); v.flight(-22, -67, "south", 3, "wall_command", "panel_command");
        for (int z = -77; z <= -75; z++) { both(8, F + 2, z, "titanium_tile"); both(9, F + 3, z, "wall_command_stairs[facing=east]"); both(10, F + 4, z, "wall_command_stairs[facing=east]"); for (int x : new int[]{8, 9, 10, -9, -10, -11}) d.stairs.add(Deck.key(x, 0, z)); }
        for (int z = -79; z <= -74; z++) if (z < -77 || z > -75) both(7, F + 3, z, "rail_glass"); for (int i = 4; i < 7; i++) both(i, F + 3, -79, i == 5 ? "titanium_panel" : "console_command[facing=south]");
        v.prop(4, F + 3.72, -79); v.prop(-7, F + 3.72, -79); both(5, F + 4, -79, "lantern");

        // ---- crossing: piers fore and aft of the duct, which is cased as an entablature
        for (int x : new int[]{6, 15}) for (int z : new int[]{-63, -56}) { PrimeBow.pier(v, x, z, 20, "wall_command"); PrimeBow.pier(v, -2 - x, z, 20, "wall_command"); }
        PrimeBow.casing(v, -22, -62, 21, -62, "panel_command", 4); PrimeBow.casing(v, -22, -56, 21, -56, "panel_command", 4);
        for (int x = -6; x <= 5; x++) for (int y = 1; y < 4; y++) v.set(x, Deck.GRATE + y, -56, y == 2 && (x == -1 || x == 0) ? "greeble" : "screen_command");
        // nave piers in front of the galleries
        int[][] nave = {{15, -69}, {12, -73}, {8, -80}};
        for (int[] p : nave) { PrimeBow.pier(v, p[0], p[1], 20, "wall_command"); PrimeBow.pier(v, -2 - p[0], p[1], 20, "wall_command"); }
        // pointed arches, each with its light on the inner edge
        for (int[] p : new int[][]{{6, -63, 6}, {6, -56, 6}, {15, -69, 8}, {12, -73, 8}, {8, -80, 7}}) for (int j = 0; j < 2; j++) arch(p[0], p[1] + j, p[2], j == 0);
        for (int j = 0; j < 2; j++) for (int[] p : new int[][]{{8, 15, -63}, {8, 15, -56}}) for (int i = p[0]; i < p[1]; i++) { int y = C - 1 - (int) Math.round(5 * Math.pow(Math.abs(i - 11) / 4.0, 2)); for (int k = y; k <= Math.min(C - 1, y + 1); k++) { soft(i, k, p[2] + j, "titanium_rib[axis=x]"); } }
        // ridge
        v.fill(-2, C - 2, -84, 1, C - 1, -82, "titanium_panel"); for (int x = -1; x <= 0; x++) v.set(x, C - 2, -83, "lamp_warm"); v.machine(-1, F + 11, -83, "astrolabe");
        for (int z = -88; z <= -50; z++) for (int x = -1; x <= 0; x++) soft(x, C - 1, z, z % 4 == 0 ? "strip_command[axis=z]" : "titanium_rib[axis=z]");

        // ---- bow window: tracery in front of the glass
        for (int i = 0; i < 8; i++) { int y = C - 1 - (int) Math.round(9 * Math.pow(i / 7.5, 2)); for (int k = y; k < C; k++) for (int x : new int[]{i, -1 - i}) soft(x, k, -90, k == y ? "strip_command[axis=x]" : k == y + 1 ? "titanium_panel" : "panel_command"); }

        // ---- dais: twin thrones under the astrolabe
        v.fill(-3, F + 3, -76, 2, F + 3, -74, "titanium_panel"); for (int x = -3; x <= 2; x++) v.put(x, F + 3, -77, "wall_command_stairs[facing=south]");
        for (int x = -1; x <= 0; x++) { v.put(x, F + 4, -75, "throne[facing=north]"); v.put(x, F + 5, -75, "throne_top[facing=north]"); v.put(x, F + 4, -74, "titanium_panel"); v.set(x, F + 3, -76, "inlay_command"); v.put(x, F + 5, -74, "titanium_slab"); }
        both(1, F + 4, -74, "strip_command"); both(1, F + 5, -74, "strip_command"); both(1, F + 6, -74, "titanium_slab"); both(2, F + 4, -76, "console_command[facing=north]"); v.prop(2, F + 4.72, -76); v.prop(-3, F + 4.72, -76); both(2, F + 4, -74, "titanium_panel"); v.weapon(2, F + 5, -74); v.prop(-3, F + 5, -74);
        
        for (int z : new int[]{-78}) both(5, F + 3, z, "planter_titanium"); both(5, F + 4, -78, "leaves_amber");
        both(5, F + 3, -74, "planter_titanium"); both(5, F + 4, -74, "leaves_amber");

        // ---- crew stations on the terraces
        for (int i = 5; i <= 8; i++) { both(i, F + 1, -66, "console_command[facing=south]"); if (i % 2 == 0) both(i, F + 1, -65, "chair[facing=north]"); }
        for (int i = 5; i <= 7; i++) both(i, F + 2, -70, "console_command[facing=south]"); both(6, F + 2, -69, "chair[facing=north]"); both(8, F + 2, -70, "titanium_panel"); both(8, F + 3, -70, "lantern"); both(9, F + 1, -66, "titanium_panel"); both(9, F + 2, -66, "lantern");
        for (int x : new int[]{5, 7, -7, -9}) v.prop(x, F + 1.72, -66); v.prop(6, F + 2.72, -70); v.prop(-7, F + 2.72, -70);
        both(11, F + 1, -70, "rack_command[facing=east]"); both(11, F + 2, -70, "rack_command[facing=east]"); both(11, F + 1, -71, "rack_command[facing=east]"); both(11, F + 2, -71, "planter_titanium"); both(11, F + 3, -71, "leaves_amber");

        // hedges break the long view from side door to side door
        for (int z = -60; z <= -58; z++) { both(17, F, z, "planter_titanium"); both(17, F + 1, z, "leaves_amber"); if (z == -59) both(17, F + 2, z, "leaves_amber"); }
        west(); east(); cabin(); court(); galleries();
        PrimeBow.niches(v); v.rails("rail_glass");
        light(); floor();
    }
    private static void soft(int x, int y, int z, String s) { if (Frame.zone(x, z) != null && v.free(x, y, z)) v.set(x, y, z, s); }
    /** Pointed arch over the axis springing h below the ceiling at column s. */
    private static void arch(int s, int z, int h, boolean lit) {
        for (int i = 0; i < s; i++) {
            int y = C - 1 - (int) Math.round(h * Math.pow((i + .5) / s, 1.7)), y1 = i == 0 ? y : C - 1 - (int) Math.round(h * Math.pow((i - .5) / s, 1.7));
            for (int x : new int[]{i, -1 - i}) for (int k = y; k <= Math.min(C - 1, Math.max(y + 1, y1)); k++) soft(x, k, z, k == y && lit ? "strip_command[axis=x]" : "titanium_rib[axis=x]");
        }
    }

    // ---- port aisle: the ring bench behind the terraces, plot desks
    private static void west() {
        v.task("10/rings", -17, -76, "east");
        v.counter(-20, -72, -20, -70, "east", 1); v.put(-20, F + 1, -71, "monitor_command[facing=east]"); v.put(-19, -71, "chair[facing=west]"); v.put(-20, -73, "locker[facing=east]"); v.put(-20, F + 1, -73, "locker[facing=east]");
        v.put(-14, -79, "drawers[facing=south]"); v.weapon(-14, F + 1, -79); v.put(-13, -80, "rack_command[facing=south]"); v.put(-13, F + 1, -80, "rack_command[facing=south]"); v.put(-14, F, -80, "titanium_panel"); 
                v.sofa(-18, -66, -16, -66, "south"); v.put(-17, -64, "table_low"); v.prop(-17, F + .5, -64);
        v.put(-11, -82, "bench[facing=north]"); v.put(-10, -82, "bench[facing=north]"); v.put(-9, -83, "planter_titanium"); v.put(-9, F + 1, -83, "leaves_amber"); v.shelf(-12, F, -82, "south", true);
    }
    // ---- starboard aisle: sensor bay
    private static void east() {
        v.area(14, 14, -66);
        for (int z = -73; z <= -71; z++) { v.put(19 - (z < -72 ? 1 : 0), z, "console_command[facing=west]"); } v.prop(19, F + .72, -72); v.put(17, -72, "stool"); v.put(18, F, -74, "rack_command[facing=west]"); v.put(18, F + 1, -74, "rack_command[facing=west]"); v.put(20, -70, "rack_command[facing=west]"); v.put(20, F + 1, -70, "rack_command[facing=west]");
        v.put(16, -76, "counter_command[facing=west]"); v.prop(16, F + 1, -76); v.put(16, -77, "counter_command[facing=west]"); v.put(16, F + 1, -77, "monitor_command[facing=west]"); v.put(14, -77, "chair[facing=east]");
        v.shelf(14, F, -79, "west", true); v.shelf(14, F + 1, -79, "west", false); v.put(12, -81, "locker[facing=south]"); v.put(12, F + 1, -81, "locker[facing=south]"); v.put(11, -82, "drawers[facing=south]"); v.weapon(11, F + 1, -82);
        v.put(9, -83, "planter_titanium"); v.put(9, F + 1, -83, "leaves_amber");
    }
    // ---- captain's cabin with the chart loft, port aft
    private static void cabin() {
        v.walkway(-22, -55, -15, -49, "wood_dark"); v.flight(-14, -50, "east", 2, "wood", "wood_dark");
        for (int x = -21; x <= -15; x++) { if (Frame.zone(x, -55) == null) continue; for (int y = 0; y < 5; y++) if (v.free(x, F + y, -55) && x != -20 && x != -19) v.put(x, F + y, -55, y == 0 ? "panel_command" : x == -21 || x == -18 ? "strip_command" : y == 4 ? "wood_dark" : "glass_frost"); }
        for (int z = -54; z <= -51; z++) for (int y = 0; y < 5; y++) v.put(-15, F + y, z, y == 0 ? "panel_command" : y == 4 ? "wood_dark" : z == -51 || z == -54 ? "titanium_rib" : "glass_frost");
        for (int y = 0; y < 5; y++) for (int z = -50; z <= -49; z++) v.put(-15, F + y, z, "wood_dark");
        for (int x = -20; x <= -19; x++) v.put(x, F + 4, -55, "wood_dark");
        // inside: bunk, desk under the lamp, books
        v.put(-16, -53, "bed_head[facing=north]"); v.put(-16, -52, "bed_foot[facing=north]"); v.put(-16, -51, "drawers[facing=west]"); v.weapon(-16, F + 1, -51); v.put(-16, -50, "bookcase[facing=west]"); v.put(-16, F + 1, -50, "bookcase[facing=west]"); v.put(-17, -49, "bookcase[facing=north]"); v.put(-17, F + 1, -49, "bookcase[facing=north]"); v.prop(-17, F + 2, -49); for (int y = 0; y < 5; y++) if (v.free(-16, F + y, -49)) v.put(-16, F + y, -49, "wood_dark");
        v.table(-19, -51, "table_wood"); v.table(-18, -50, "table_wood"); v.put(-19, F + 1, -51, "lantern"); v.put(-18, -51, "chair[facing=south]"); v.put(-20, -52, "locker_low[facing=east]"); v.prop(-20, F + 1, -52); v.rug(-20, -54, -17, -53); v.rug(-19, -52, -17, -52); v.pendant(-18, F + 3, -52);
        // loft: telescope at the bow glass, long chart table, shelves
        for (int x = -19; x <= -17; x++) PrimeBow.top(v, x, UP, -52, "table_wood", 1, false); v.put(-18, UP, -50, "bookcase[facing=north]"); v.put(-18, UP + 1, -50, "bookcase[facing=north]"); v.put(-17, UP, -49, "bookcase[facing=north]"); v.put(-17, UP + 1, -49, "bookcase[facing=north]"); PrimeBow.top(v, -16, UP, -49, "drawers[facing=north]", 1, true);
        v.put(-22, UP, -54, "planter_wood"); v.put(-22, UP + 1, -54, "leaves_amber"); v.put(-21, UP, -53, "titanium_slab"); v.put(-21, UP + 1, -53, "rod"); v.put(-20, UP, -54, "chair[facing=east]"); PrimeBow.top(v, -19, UP, -51, "locker_low[facing=north]", 1, false);
        // garden bench along the side of the stairs
        v.row(-13, -51, -12, -51, "bench[facing=north]"); v.put(-14, -51, "planter_titanium"); v.put(-14, F + 1, -51, "leaves_deep"); v.put(-11, -51, "planter_titanium"); v.put(-11, F + 1, -51, "leaves_amber"); v.drawers(-10, -51, "north", true); v.pot(-9, -51, "flower_amber");
    }
    // ---- chart court with the orrery, starboard aft
    private static void court() {
        for (int x = 12; x <= 16; x++) for (int z = -55; z <= -51; z++) if (Math.abs(x - 14) + Math.abs(z + 53) < 4 && v.free(x, F, z)) v.put(x, z, "wall_command_slab"); for (int x = 13; x <= 15; x++) for (int z = -54; z <= -52; z++) v.set(x, F, z, x == 14 && z == -53 ? "titanium_panel" : "titanium_tile");
        v.put(14, F + 1, -53, "titanium_slab"); v.machine(14, F + 4, -53, "orrery"); v.prop(13, F + 1, -54); v.prop(15, F + 1, -52);
        // tactical wall behind it: plot counter, star screens, arms lockers
        v.counter(9, -49, 13, -49, "north", 2); v.put(11, F + 1, -49, "monitor_command[facing=north]"); PrimeBow.framed(v, 8, -49, 14, -49, F + 3, 4); v.put(8, -49, "titanium_panel"); v.put(8, F + 1, -49, "lantern"); v.put(14, -49, "titanium_panel"); v.put(10, -51, "chair[facing=south]");
        v.put(15, -49, "locker[facing=north]"); v.put(15, F + 1, -49, "locker[facing=north]"); v.shelf(16, F, -50, "west", true); v.shelf(16, F + 1, -50, "west", false);
        v.put(19, -53, "console_command[facing=west]"); v.put(18, -52, "console_command[facing=west]"); v.prop(18, F + .72, -52); v.put(20, -54, "planter_titanium"); v.put(20, F + 1, -54, "leaves_amber"); v.divider(8, -53, 8, -51);
    }
    private static void galleries() {
        // port: observation gallery with reading desks at the glass; starboard: signal gallery with consoles
        for (int z = -80; z <= -69; z++) {
            int w = -n(z), e = n(z) - 1, m = Math.floorMod(z, 6);
            if (m == 0) { v.put(w, UP, z, "planter_titanium"); v.put(w, UP + 1, z, "leaves_amber"); v.put(e, UP, z, "planter_titanium"); v.put(e, UP + 1, z, "leaves_amber"); }
            else if (m == 5 || m == 1) { v.put(w, UP, z, "bookcase[facing=east]"); v.put(w, UP + 1, z, "bookcase[facing=east]"); v.put(e, UP, z, "rack_command[facing=west]"); v.put(e, UP + 1, z, "rack_command[facing=west]"); }
            else if (m == 2) { PrimeBow.top(v, w, UP, z, "drawers[facing=east]", 1, z == -70); PrimeBow.top(v, e, UP, z, "drawers[facing=west]", 1, z == -76); }
            else { v.put(w, UP, z, "bench[facing=east]"); PrimeBow.top(v, e, UP, z, "console_command[facing=west]", .72, false); }
        }
        v.put(-10, UP, -81, "titanium_slab"); v.put(-10, UP + 1, -81, "rod"); PrimeBow.top(v, 9, UP, -81, "drawers[facing=south]", 1, true);
        // light under the galleries and long banners on the piers
        for (int z = -81; z <= -68; z++) if (z < -78 || z > -74) { int i = inner(z) - 1; for (int x : new int[]{i, -1 - i}) if (Frame.zone(x, z) != null && v.free(x, UP - 1, z)) v.set(x, UP - 1, z, "neon_command[facing=" + (x > 0 ? "west" : "east") + ",half=bottom]"); }
        for (int z = -80; z <= -69; z += 4) { int i = inner(z) + 2; v.set(i, UP - 1, z, "lamp_warm"); v.set(-1 - i, UP - 1, z, "lamp_warm"); }
    }
    private static void light() {
        for (int[] c : new int[][]{{10, 13, -52}, {9, 12, -66}}) { PrimeBow.crown(v, c[0], F + c[1], c[2], C); PrimeBow.crown(v, -1 - c[0], F + c[1], c[2], C); }
        v.ceiling(C, (x, z) -> { int h = PrimeBow.hash(x, z) % 100; return h < 4 ? "lamp_warm" : h < 10 ? "inlay_command" : "hull_dark"; });
    }
    private static void floor() {
        v.floors((x, z) -> {
            int i = x < 0 ? -1 - x : x; double c = Math.hypot(x + .5, z + 52.5), o = Math.hypot(x - 14, z + 53);
            if (z <= -57 && z >= -61) return z == -57 || z == -61 ? "wall_command" : z == -59 ? (i % 3 == 0 ? "inlay_command" : "titanium_tile") : null;
            if (o < 5.2 && x > 8) return o > 4.2 ? "wall_command" : "titanium_tile";
            if (z > -57 && i < 6) { if (c < 4.6) return c > 3.6 ? "inlay_command" : i == 0 || z == -53 || z == -52 || Math.abs(i + .5 - Math.abs(z + 52.5)) < .5 ? "wall_command" : "titanium_tile"; return i == 0 ? "inlay_command" : i == 5 ? "wall_command" : null; }
            if (z == -83) return i < 9 ? "wall_command" : null; if (z >= -73 && i == 12) return "wall_command"; if (z >= -63 && z <= -62) return i < 13 ? "titanium_tile" : null;
            return i > 12 && z > -82 && Math.floorMod(z, 6) == 2 ? "floor2_command" : null;
        });
    }
}

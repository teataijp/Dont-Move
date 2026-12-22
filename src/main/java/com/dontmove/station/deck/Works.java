package com.dontmove.station.deck;

import com.dontmove.core.Room;

/**
 * Engineering and the Reactor.
 *
 * Engineering is one drive train read from west to east: the fitting shop, the gear wall with its meshing wheels, the shaft
 * that crosses overhead, turbine A with its bare rotor, the coil yard, and turbine B blowing across the turbine hall. A
 * catwalk follows it at the walkway level, runs over the switch cabin and over turbine B.
 *
 * The Reactor is a square nave round a column of light eighteen blocks high: four pylons carry the ring gallery and the
 * crown, the core sits off centre, and the room around it splits into fuel handling, steam header, coolant works, the
 * control trench and the fuel pool.
 */
final class Works {
    private static final int F = View.F, UP = View.UP;
    private Works() {}
    static void build(Deck d) { engineering(new View(d, Room.ENGINEERING, "engineering")); reactor(new View(d, Room.REACTOR, "engineering")); }

    // ------------------------------------------------------------------------------------------------ shared pieces
    /** Rails, plus a post in every inner corner so that no diagonal gap stays open. */
    private static void rails(View v) {
        v.rails("rail_metal");
        v.cells((x, z) -> {
            if (!deck(v, x, z) || !v.free(x, UP, z) || v.d.stairs.contains(Deck.key(x, 0, z))) return null;
            for (int i = -1; i <= 1; i += 2) for (int j = -1; j <= 1; j += 2) if (v.get(x + i, UP - 1, z + j) == null && v.get(x + i, UP, z + j) == null && rail(v, x + i, z) && rail(v, x, z + j)) { v.put(x, UP, z, "rail_metal"); return null; }
            return null;
        });
    }
    private static boolean deck(View v, int x, int z) { Spec s = v.get(x, UP - 1, z); return s != null && Defs.boxes(s).length > 0; }
    private static boolean rail(View v, int x, int z) { Spec s = v.get(x, UP, z); return s != null && s.def != null && s.def.id.equals("rail_metal"); }
    /** Support under a walkway. */
    private static void strut(View v, int x, int z, String lit) { v.put(x, F, z, "titanium"); for (int y = F + 1; y < UP - 1; y++) v.put(x, y, z, y == F + 3 ? lit : "titanium_rib"); }
    /** Grating over a lit pipe trench. Only where the keel is deep. */
    private static void trench(View v, int x0, int z0, int x1, int z1, String pipe, String glow) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean g = Math.floorMod(x + z, 4) == 0; v.set(x, F - 1, z, "catwalk"); v.set(x, F - 2, z, g ? glow : pipe); v.set(x, F - 3, z, "hull_dark");
            for (String f : Defs.DIRS) { int X = x + View.dx(f), Z = z + View.dz(f); if ((X < x0 || X > x1 || Z < z0 || Z > z1) && v.get(X, F - 2, Z) == null) v.set(X, F - 2, Z, "titanium_tile"); }
        }
    }
    /** Opens the solid flank of a flight: a lit stringer under the treads, hollow where a person fits below. */
    private static void open(View v, int x, int z, String dir, String accent, String lit) {
        int ax = View.dx(dir), az = View.dz(dir), px = az != 0 ? 1 : 0, pz = ax != 0 ? 1 : 0;
        for (int i = 0; i < 6; i++) for (int w = 0; w < 2; w++) {
            int X = x + ax * i + px * w, Z = z + az * i + pz * w, top = UP - 1 - i;
            for (int y = F; y < top; y++) v.set(X, y, Z, y == top - 1 ? (i == 0 ? accent : lit) : i < 3 ? null : y == F ? "titanium" : "greeble");
        }
    }
    /** Hanging rod from the first solid block above down to y. */
    private static void hang(View v, int x, int y, int z) { for (; y < 90 && v.free(x, y, z); y++) v.set(x, y, z, "rod"); }
    private static void stack(View v, int x, int z, String... ids) { for (int i = 0; i < ids.length; i++) if (ids[i] != null) v.put(x, F + i, z, ids[i]); }
    /** Tall tank between a cap and a collar, piped to whatever is above. */
    private static void vessel(View v, int x, int z, int h, String pipe) {
        v.put(x, z, "tank_cap"); for (int y = 1; y < h; y++) v.put(x, F + y, z, "tank_reactor"); v.put(x, F + h, z, "tank_top"); v.up(x, F + h + 1, z, pipe);
    }
    /** Ribs and a double pipe run high on every wall, following corners and cuts of the outline. */
    private static void walls(View v, int low, int high, String pipe) {
        v.cells((x, z) -> {
            if (Frame.rim(x, z) != 1 || v.d.sealed(x, F + 9, z)) return null; int k = Math.floorMod(x + z, 6);
            for (int y : new int[]{F + 9, F + 10}) if (v.free(x, y, z)) v.set(x, y, z, k == 0 ? "greeble" : y == F + 9 ? pipe : "cable");
            if (k == 0) for (int y = low; y <= high; y++) if (v.free(x, y, z)) v.set(x, y, z, "titanium_rib");
            return null;
        });
    }
    /** Straps and hangers that make a duct look carried: across an east-west run at each x. */
    private static void straps(View v, int[] xs, int z0, int z1) { for (int x : xs) { for (int z = z0; z <= z1; z++) if (v.free(x, F + 7, z)) v.set(x, F + 7, z, z == z0 || z == z1 ? "greeble" : "titanium_rib[axis=z]"); hang(v, x, F + 12, z0); hang(v, x, F + 12, z1); } }
    /** The same across a north-south run at each z. */
    private static void straps2(View v, int[] zs, int x0, int x1) { for (int z : zs) { for (int x = x0; x <= x1; x++) if (v.free(x, F + 7, z)) v.set(x, F + 7, z, x == x0 || x == x1 ? "greeble" : "titanium_rib[axis=x]"); hang(v, x0, F + 12, z); hang(v, x1, F + 12, z); } }
    /** Lockers two high. */
    private static void lockers(View v, int x0, int z0, int x1, int z1, String facing) { for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) { v.put(x, F, z, "locker[facing=" + facing + "]"); v.put(x, F + 1, z, "locker[facing=" + facing + "]"); v.put(x, F + 2, z, "titanium_slab"); } }

    // ------------------------------------------------------------------------------------------------ Engineering
    private static void engineering(View v) {
        // ---- walkways: in from the Atrium balcony, along the south side, over the cabin, round the turbine hall
        v.walkway(17, 9, 20, 11, "catwalk"); v.walkway(18, 12, 20, 21, "catwalk"); v.walkway(21, 19, 49, 21, "catwalk"); v.walkway(30, 22, 32, 23, "catwalk");
        v.walkway(42, 22, 49, 28, "titanium_tile"); v.walkway(50, 26, 60, 28, "catwalk"); v.walkway(58, 15, 60, 25, "catwalk"); v.walkway(57, 12, 61, 14, "catwalk");
        v.flight(21, 10, "east", 2, "titanium", null); v.flight(50, 19, "east", 2, "titanium", null); open(v, 21, 10, "east", "panel_engineering", "strip_engineering[axis=x]"); open(v, 50, 19, "east", "panel_engineering", "strip_engineering[axis=x]");

        gearwall(v);
        housing(v, 47, 16, "east", 7); housing(v, 56, 23, "west", 7);
        v.hazard("blades", Hazard.Kind.BLADES, new double[]{47, F, 15, 47.65, F + 3, 18}, new double[]{.5, .3, 0}, 200, 0, 200, 0, 5);
        v.hazard("exhaust", Hazard.Kind.FAN, new double[]{51, F, 22, 56, F + 3, 25}, new double[]{-.16, .06, 0}, 200, 30, 60, 40, 0);
        cabin(v);
        rails(v);

        // ---- fixed work places
        v.task("13/bench", 24, 15, "south"); v.task("13/blueprint", 28, 15, "south"); v.task("03/panel", 43, 26, "north"); v.task("03/terminal", 47, 24, "west"); v.task("12/gauge2", 62, 27, "west"); v.area(14, 45, 11);

        workshop(v); coils(v); hall(v); overhead(v);
        v.floors((x, z) -> {
            if (x >= 48 && x <= 49 && z >= 14 && z <= 18) return "hazard";
            if (x >= 50 && x <= 55 && (z == 21 || z == 25)) return "hazard";
            if (x >= 51 && x <= 55 && z >= 22 && z <= 24) return "titanium_tile";
            if (z == 13 && x >= 18 && x <= 32 || x == 33 && z >= 13 && z <= 22) return "inlay_engineering";
            if (x >= 22 && x <= 31 && z >= 14 && z <= 18) return "titanium_tile";
            if (x == 49 && z >= 9 && z <= 12 || z == 13 && x >= 42 && x <= 49) return "inlay_engineering";
            if (x >= 57 && z >= 9 && z <= 15) return (x + z) % 2 == 0 ? "rubber" : "titanium_tile";
            return Math.floorMod(x * 5 + z * 3, 11) == 0 || Math.floorMod(x - z, 13) == 0 ? "floor2_engineering" : null;
        });
        trench(v, 39, 11, 39, 21, "pipe_engineering", "lamp_warm"); trench(v, 19, 19, 31, 19, "pipe_engineering", "lamp_warm"); trench(v, 57, 21 - 4, 57, 20, "pipe_alu", "lamp_warm");
    }

    /** The gear train stands in a recess of a freestanding wall that carries the duct: landmark from the Atrium door. */
    private static void gearwall(View v) {
        for (int z = 11; z <= 19; z++) for (int y = F; y < (z == 19 ? UP - 1 : F + 8); y++) {
            boolean side = z == 11 || z == 19;
            if (side) { v.put(34, y, z, y == F ? "titanium" : y < F + 6 ? "strip_engineering" : "panel_engineering"); v.put(35, y, z, "titanium_panel"); v.put(36, y, z, y == F ? "titanium" : y == F + 4 ? "strip_engineering" : "titanium_panel"); continue; }
            v.put(36, y, z, y == F ? "titanium" : y == F + 7 ? "panel_engineering" : (y + z) % 5 == 0 ? "greeble" : y % 3 == 0 ? "titanium_rib[axis=z]" : "titanium_tile");
            if (y == F + 7) { v.put(35, y, z, "titanium_panel"); v.put(34, y, z, z % 2 == 0 ? "lamp_warm" : "panel_engineering"); }
            else if (y > F || true) v.put(34, y, z, "barrier");
        }
        v.machine(34, F + 3, 15, "gears", "west");
        // reverse side: the switchboard along the passage
        for (int z = 12; z <= 17; z++) { v.put(37, F, z, "rack_engineering[facing=east]"); v.put(37, F + 1, z, z % 3 == 0 ? "screen_engineering" : "rack_engineering[facing=east]"); v.put(37, F + 2, z, z % 3 == 1 ? "greeble" : "titanium_panel"); }
        v.put(37, F, 18, "locker_low[facing=east]"); v.weapon(37, F + 1, 18);
    }

    /**
     * Turbine housing five wide and five high with the rotor in its mouth. (x, z) is the middle of the mouth, dir the way it
     * blows. The rotor machine, the lit plug behind it and the barrier in the mouth keep the first deck's relations.
     */
    private static void housing(View v, int x, int z, String dir, int len) {
        int ax = View.dx(dir), az = View.dz(dir), px = az != 0 ? 1 : 0, pz = ax != 0 ? 1 : 0; String across = ax != 0 ? "z" : "x";
        for (int i = 0; i < len; i++) for (int w = -2; w <= 2; w++) for (int y = 0; y < 5; y++) {
            int X = x - ax * i + px * w, Z = z - az * i + pz * w; boolean corner = Math.abs(w) == 2 && (y == 0 || y == 4), rim = i == 0 || i == 4, in = Math.abs(w) < 2 && y > 0 && y < 4;
            if (i == 0 && in || corner && y == 4 && i != 0) continue;
            v.put(X, F + y, Z, i == 1 && in ? (w == 0 && y == 2 ? "lamp_warm" : "greeble") : rim ? "panel_engineering" : y == 0 ? "titanium" : i == len - 1 ? (y == 2 && w == 0 ? "titanium_rib[axis=" + (ax != 0 ? "x" : "z") + "]" : "greeble") : y == 2 && Math.abs(w) == 2 ? "strip_engineering[axis=" + (ax != 0 ? "x" : "z") + "]" : i % 2 == 0 ? "titanium_panel" : "alu_panel");
        }
        v.machine(x, F + 2, z, "turbine", dir);
        for (int w = -1; w <= 1; w++) for (int y = 1; y < 4; y++) if (v.free(x + px * w, F + y, z + pz * w)) v.set(x + px * w, F + y, z + pz * w, "barrier");
    }

    /** Glazed switch cabin under the walkway: two doors, both task places out of sight from the hall. */
    private static void cabin(View v) {
        for (int x = 42; x <= 49; x++) for (int z = 22; z <= 28; z++) {
            boolean n = z == 22, s = z == 28, e = x == 49, w = x == 42 && z < 24; if (!(n || s || e || w)) continue;
            boolean post = e && (n || s) || w && n || x == 42 && s, gap = (n || s) && (x == 45 || x == 46);
            for (int y = 0; y < 5; y++) {
                if (gap && y < 4) continue;
                boolean window = !post && !gap && (y == 1 || y == 2 || y == 3) && (e ? z != 25 : x != 44 && x != 47);
                v.put(x, F + y, z, post ? (y == 0 ? "titanium" : "strip_engineering") : y == 0 ? "titanium_panel" : y == 4 ? "panel_engineering" : window ? (e ? "glass_clear" : "glass_frost") : "wall_engineering");
            }
        }
    }

    private static void workshop(View v) {
        // tool wall down the middle, benches to the south, stores to the north. The west end stays low: from the Atrium door the gears show above it
        for (int x = 23; x <= 31; x++) for (int y = 0; y < (x == 23 ? 2 : 4); y++) v.put(x, F + y, 14, y == 0 ? "titanium" : x == 23 ? "titanium_slab" : x == 24 || x == 31 ? (y < 3 ? "strip_engineering" : "panel_engineering") : y == 3 ? "panel_engineering" : y == 2 && x % 3 != 0 ? "screen_engineering" : "titanium_panel");
        v.put(22, 14, "titanium_panel"); v.put(22, F + 1, 14, "titanium_slab");
        for (int z = 15; z <= 16; z++) { v.put(22, z, "rack_engineering[facing=west]"); v.put(22, F + 1, z, "titanium_slab"); }
        for (int z = 17; z <= 18; z++) { v.put(22, z, "panel_engineering"); v.put(22, F + 1, z, "partition"); }
        v.drawers(23, 15, "south", true); v.put(23, F + 1, 15, "monitor_engineering[facing=south]"); v.shelf(26, F, 15, "south", true); v.shelf(26, F + 1, 15, "south", false); v.shelf(27, F, 15, "south", false); v.shelf(27, F + 1, 15, "south", true);
        v.counter(30, 15, 30, 17, "west", 1); v.counter(31, 15, 31, 17, "east", 2); v.put(30, F + 1, 16, "monitor_engineering[facing=west]"); v.put(32, 17, "stool_dark"); v.put(31, F + 1, 16, "lantern");
        // north side: stock
        v.shelf(23, F, 13, "north", false); v.shelf(23, F + 1, 13, "north", true); v.shelf(24, F, 13, "north", false); v.shelf(24, F + 1, 13, "north", false); v.put(25, 13, "crate"); v.prop(25, F + 1, 13); v.put(26, 13, "barrel"); v.prop(26, F + 1, 13);
        v.put(31, 13, "barrel"); v.put(30, 13, "crate"); v.put(30, F + 1, 13, "crate"); v.prop(30, F + 2, 13);
        for (int x : new int[]{25, 29}) { v.put(x, F + 5, 16, "chandelier"); v.set(x, F + 6, 16, "rod"); }
        // under the west stairs and along the walls
        v.put(23, 10, "barrel"); v.put(23, 11, "crate"); v.prop(23, F + 1, 11); v.put(22, 11, "crate");
        lockers(v, 19, 8, 21, 8, "south"); v.put(22, 8, "bench[facing=south]"); v.put(23, 8, "bench[facing=south]"); v.put(24, 8, "locker_low[facing=south]"); v.weapon(24, F + 1, 8); v.put(18, 8, "barrel"); v.prop(18, F + 1, 8); v.put(17, 8, "crate"); v.put(17, F + 1, 8, "crate");
        v.put(17, 12, "console_engineering[facing=east]"); v.onWall(17, F + 2, 12, "monitor_engineering"); v.put(17, 11, "locker_low[facing=east]"); v.prop(17, F + 1, 11);
        v.put(17, 20, "drawers[facing=east]"); v.prop(17, F + 1, 20); v.shelf(17, F, 21, "east", false); v.shelf(17, F + 1, 21, "east", true); v.shelf(17, F, 22, "east", false); v.shelf(17, F + 1, 22, "east", false);
        lockers(v, 18, 23, 20, 23, "north"); v.put(17, 23, "titanium_panel"); v.put(17, F + 1, 23, "greeble"); v.put(17, F + 2, 23, "lamp_warm"); v.put(21, 23, "barrel"); v.prop(21, F + 1, 23);
        for (int x = 29; x <= 31; x++) { v.put(x, F, 23, x == 30 ? "greeble" : "titanium_panel"); v.put(x, F + 1, 23, "pipe_engineering"); v.put(x, F + 2, 23, x == 30 ? "screen_engineering" : "greeble"); v.put(x, F + 3, 23, "pipe_engineering"); }
        v.put(32, 23, "crate"); v.weapon(32, F + 1, 23); v.put(33, 23, "crate"); v.put(33, F + 1, 23, "crate"); v.prop(33, F + 2, 23);
    }

    /** Arc gap between two coil posts, with dead coils around it as cover and a low fence towards the lab door. */
    private static void coils(View v) {
        for (int x : new int[]{60, 62}) { v.put(x, 10, "greeble"); v.put(x, F + 1, 10, "pipe_alu"); v.put(x, F + 2, 10, "lamp_warm"); v.put(x, 11, "titanium_panel"); }
        v.hazard("arc", Hazard.Kind.ARC, new double[]{61, F, 10, 62, F + 2.2, 12}, new double[]{0, .28, .4}, 120, 30, 30, 0, 3);
        for (int[] c : new int[][]{{58, 9}, {63, 13}, {58, 13}, {61, 16}}) { v.put(c[0], c[1], "titanium"); for (int y = 1; y < 4; y++) v.put(c[0], F + y, c[1], y == 2 ? "strip_engineering" : "alu_panel"); v.put(c[0], F + 4, c[1], "lamp_warm"); }
        v.put(63, 8, "greeble"); v.put(63, F + 1, 8, "pipe_alu"); v.put(63, F + 2, 8, "greeble"); v.put(59, 8, "greeble"); v.put(59, F + 1, 8, "pipe_alu"); v.put(59, F + 2, 8, "greeble");
        for (int x = 60; x <= 62; x++) v.put(x, F + 3, 8, "cable"); for (int z = 10; z <= 12; z++) v.put(58, z, "rail_metal");
        // capacitor bank along the hull
        for (int z = 16; z <= 19; z++) { v.put(63, z, "rack_engineering[facing=west]"); v.put(63, F + 1, z, z % 2 == 0 ? "rack_engineering[facing=west]" : "greeble"); v.put(63, F + 2, z, "titanium_panel"); }
        v.put(63, 15, "locker_low[facing=west]"); v.weapon(63, F + 1, 15); v.put(62, 19, "crate"); v.prop(62, F + 1, 19); v.put(63, 11, "barrel"); v.prop(63, F + 1, 11);
    }

    private static void hall(View v) {
        for (int[] c : new int[][]{{18, 20}, {29, 21}, {41, 20}, {58, 27}, {60, 18}, {33, 19}}) strut(v, c[0], c[1], "strip_engineering");
        // rotor overhaul: a cradle on the floor, the spare stator ring hanging over it from the hoist
        for (int x = 51; x <= 55; x++) { v.put(x, 15, x == 53 ? "greeble" : "titanium_panel"); if (x > 51 && x < 55) v.put(x, F + 1, 15, x == 53 ? "titanium_slab" : "alu_panel"); }
        for (int x = 52; x <= 54; x++) for (int y = 4; y <= 6; y++) if (x != 53 || y != 5) v.put(x, F + y, 15, x == 53 ? "panel_engineering" : y == 5 ? "strip_engineering" : "alu_panel");
        for (int x = 44; x <= 62; x++) v.set(x, F + 12, 15, x == 53 ? "greeble" : "titanium_rib[axis=x]"); v.set(53, F + 11, 15, "greeble"); hang(v, 53, F + 7, 15);
        v.put(51, 16, "locker_low[facing=south]"); v.weapon(51, F + 1, 16); v.put(55, 16, "crate"); v.prop(55, F + 1, 16); v.put(51, 14, "barrel"); v.prop(51, F + 1, 14); v.put(52, 16, "stool_dark");
        // passage behind the gears: relay cabinets and a small desk at the south end
        v.counter(35, 23, 38, 23, "north", 2); v.put(36, F + 1, 23, "monitor_engineering[facing=north]"); v.put(38, F + 1, 23, "lantern"); v.put(36, 22, "stool_dark"); v.put(39, 23, "drawers[facing=north]"); v.weapon(39, F + 1, 23); v.put(40, 23, "barrel"); v.prop(40, F + 1, 23);
        v.put(41, 23, "greeble"); v.put(41, F + 1, 23, "pipe_engineering"); v.put(41, F + 2, 23, "pipe_engineering"); v.put(41, F + 3, 23, "greeble");
        // north wall between the doors: load dispatch
        for (int x = 44; x <= 47; x++) { v.put(x, 8, "console_engineering[facing=south]"); if (x % 2 == 0) v.prop(x, F + .7, 7.62); v.onWall(x, F + 2, 8, "monitor_engineering"); }
        v.put(43, 8, "locker_low[facing=south]"); v.weapon(43, F + 1, 8); v.put(48, 8, "rack_engineering[facing=south]"); v.put(48, F + 1, 8, "rack_engineering[facing=south]"); v.put(48, F + 2, 8, "titanium_slab"); v.put(49, 8, "crate"); v.prop(49, F + 1, 8);
        for (int x = 42; x <= 46; x++) v.put(x, F + (x == 42 || x == 46 ? 0 : 1), 13, x == 42 || x == 46 ? "greeble" : "pipe_engineering"); v.put(42, F + 1, 13, "pipe_engineering"); v.put(46, F + 1, 13, "pipe_engineering");
        // stores in the south-west corner of the hall
        for (int z = 30; z <= 34; z++) { v.shelf(42, F, z, "east", z == 32); v.shelf(42, F + 1, z, "east", false); if (z % 2 == 0) v.put(42, F + 2, z, "crate"); }
        v.put(42, 35, "titanium_panel"); v.put(42, F + 1, 35, "strip_engineering"); v.put(42, F + 2, 35, "titanium_slab"); lockers(v, 43, 35, 45, 35, "north"); v.put(46, 35, "locker_low[facing=north]"); v.weapon(46, F + 1, 35);
        v.put(44, 32, "crate"); v.put(45, 32, "crate"); v.put(44, F + 1, 32, "crate"); v.put(44, 33, "barrel"); v.put(45, 33, "crate"); v.put(45, F + 1, 33, "crate"); v.prop(45, F + 1, 32); v.weapon(44, F + 2, 32); v.prop(44, F + 1, 33);
        // cut corner past the tunnel stairs
        v.put(60, 32, "crate"); v.put(61, 31, "crate"); v.put(61, F + 1, 31, "crate"); v.put(62, 30, "barrel"); v.put(59, 33, "barrel"); v.put(58, 34, "crate"); v.put(58, F + 1, 34, "crate"); v.prop(60, F + 1, 32); v.prop(61, F + 2, 31); v.prop(59, F + 1, 33); v.weapon(62, F + 1, 30);
        v.put(63, 26, "greeble"); v.put(62, 26, "titanium_panel"); v.put(62, F + 1, 26, "screen_engineering"); v.put(63, F + 1, 26, "greeble");
        // inside the cabin
        v.put(42, 24, "console_engineering[facing=east]"); v.put(42, 25, "console_engineering[facing=east]"); v.onWall(42, F + 2, 24, "monitor_engineering"); v.onWall(42, F + 2, 25, "monitor_engineering");
        v.shelf(43, F, 23, "south", false); v.shelf(43, F + 1, 23, "south", true); v.put(44, 23, "locker_low[facing=south]"); v.prop(44, F + 1, 23); v.put(48, 27, "drawers[facing=west]"); v.prop(48, F + 1, 27); v.put(48, 26, "chair[facing=west]"); v.put(42, 27, "barrel"); v.put(42, 26, "greeble"); v.put(48, 23, "crate"); v.prop(48, F + 1, 23);
        for (int[] c : new int[][]{{43, 25}, {46, 25}}) v.set(c[0], UP - 1, c[1], "lamp_warm");
        // lookout on its roof
        for (int z = 23; z <= 25; z++) v.put(48, UP, z, "console_engineering[facing=west]"); v.put(46, UP, 24, "chair[facing=east]"); v.put(42, UP, 24, "drawers[facing=east]"); v.weapon(42, UP + 1, 24); v.put(42, UP, 25, "locker[facing=east]"); v.put(42, UP + 1, 25, "locker[facing=east]"); v.put(42, UP, 26, "bench[facing=east]"); v.put(42, UP, 27, "bench[facing=east]"); v.put(43, UP, 27, "crate"); v.prop(43, UP + 1, 27);
        // frosted screen between roof and walkway, a plan table with lamps over it, and a crate at the coil lookout
        for (int x = 43; x <= 46; x++) { boolean end = x == 43 || x == 46; v.put(x, UP, 22, end ? "titanium_panel" : "panel_engineering"); v.put(x, UP + 1, 22, end ? "strip_engineering" : "partition"); v.put(x, UP + 2, 22, end ? "titanium_slab" : "partition"); }
        v.put(44, UP, 23, "rack_engineering[facing=south]"); v.put(44, UP + 1, 23, "monitor_engineering[facing=south]"); v.put(43, UP, 23, "drawers[facing=south]"); v.prop(43, UP + 1, 23);
        v.put(45, UP, 26, "table_low"); v.prop(45, UP + .5, 26); v.put(46, UP, 26, "table_low"); v.prop(46, UP + .5, 26); v.put(45, UP, 27, "stool_dark"); v.put(47, UP, 27, "planter_titanium"); v.put(47, UP + 1, 27, "leaves_amber");
        for (int[] c : new int[][]{{45, 26}, {54, 27}, {59, 20}}) { v.put(c[0], UP + 3, c[1], "chandelier"); hang(v, c[0], UP + 4, c[1]); }
        v.put(59, UP, 13, "crate"); v.weapon(59, UP + 1, 13);
    }

    private static void overhead(View v) {
        // three parallel lines beside the duct, over the shop and on to turbine A
        String[] line = {"pipe_engineering", "cable", "pipe_alu"};
        for (int i = 0; i < 3; i++) { int z = 15 + i; for (int x = 21; x <= 33; x++) if (v.free(x, F + 7, z)) v.set(x, F + 7, z, line[i]); for (int x = 37; x <= 44; x++) if (v.free(x, F + 7, z)) v.set(x, F + 7, z, line[i]); }
        for (int z = 15; z <= 17; z++) { v.set(21, F + 7, z, "greeble"); hang(v, 21, F + 8, z); }
        for (int x : new int[]{24, 30, 40}) for (int z = 15; z <= 17; z += 2) hang(v, x, F + 8, z);
        // gearbox on turbine A where the shaft arrives, and the exhaust stacks
        for (int x = 43; x <= 45; x++) for (int z = 15; z <= 17; z++) for (int y = 5; y < 7; y++) if (v.free(x, F + y, z)) v.set(x, F + y, z, y == 6 ? "titanium_panel" : (x + z) % 2 == 0 ? "greeble" : "panel_engineering");
        for (int[] c : new int[][]{{46, 16}, {46, 17}, {61, 22}, {62, 22}, {61, 23}, {62, 23}}) for (int y = F + 5; y < F + 13; y++) if (v.free(c[0], y, c[1])) v.set(c[0], y, c[1], y == F + 6 || y == F + 11 ? "panel_engineering" : y == F + 9 ? "lamp_warm" : "titanium_rib");
        // main between the two exhaust stacks
        for (int x = 47; x <= 61; x++) if (v.free(x, F + 10, 17)) v.set(x, F + 10, 17, "pipe_engineering"); for (int z = 18; z <= 21; z++) v.set(61, F + 10, z, "pipe_engineering");
        for (int x : new int[]{50, 56}) { v.set(x, F + 10, 17, "greeble"); hang(v, x, F + 11, 17); }
        walls(v, F + 8, F + 11, "pipe_engineering");
        straps(v, new int[]{31, 43, 48, 54}, 10, 14); straps2(v, new int[]{17}, 37, 38);
        v.banner(22, F + 5, 8); v.banner(50, F + 5, 8); v.banner(36, F + 6, 23); v.banner(42, UP + 2, 26);
    }

    // ------------------------------------------------------------------------------------------------ Reactor
    private static final int CX = 23, CZ = 41;
    private static double off(int x, int z) { return Math.hypot(x - CX, z - CZ); }
    private static int sq(int x, int z) { return Math.max(Math.abs(x - CX), Math.abs(z - CZ)); }

    private static void reactor(View v) {
        // ---- core: solid foot, glass shaft, collar, then the open well for the control rods
        v.disc(CX, CZ, 1.6, F, F, "titanium_panel");
        for (int x = CX - 1; x <= CX + 1; x++) for (int z = CZ - 1; z <= CZ + 1; z++) for (int y = 1; y < 12; y++) if (v.free(x, F + y, z)) {
            boolean mid = x == CX && z == CZ, cor = x != CX && z != CZ;
            if (cor) { if (y < 3 || y > 9) v.put(x, F + y, z, "titanium_rib"); } else v.put(x, F + y, z, mid ? "reactor_core" : y % 5 == 2 ? "panel_reactor" : "glass_reactor");
        }
        v.machine(CX, F + 5, CZ + 2, "rings"); v.machine(CX, F + 14, CZ, "rods");
        v.hazard("vanes", Hazard.Kind.VANES, new double[]{CX + .5 - 4.4, F, CZ + .5 - 4.4, CX + .5 + 4.4, F + 2, CZ + .5 + 4.4}, new double[]{0, .3, .5}, 200, 0, 200, 0, 4);

        // ---- ring gallery, entry deck from Engineering, supervisor's perch, two flights to the south
        v.walkway(16, 34, 30, 36, "catwalk"); v.walkway(16, 46, 30, 48, "catwalk"); v.walkway(16, 37, 18, 45, "catwalk"); v.walkway(28, 37, 30, 45, "catwalk");
        v.walkway(29, 27, 33, 33, "catwalk"); v.walkway(18, 32, 22, 33, "catwalk");
        v.flight(24, 49, "south", 2, "titanium", null); v.flight(31, 46, "east", 2, "titanium", "titanium_panel");
        for (int x : new int[]{CX - 5, CX + 5}) for (int z : new int[]{CZ - 5, CZ + 5}) pylon(v, x, z);
        rails(v);

        // ---- fixed work places
        v.task("02/core", 27, 52, "north"); v.task("02/rack", 17, 33, "east"); v.task("02/valve1", 38, 42, "west"); v.task("02/valve2", 32, 29, "south"); v.task("02/valve3", 14, 37, "east"); v.area(14, 21, 29);
        v.put(38, 35, "greeble"); v.put(38, F + 1, 35, "pipe_reactor"); v.put(38, F + 2, 35, "greeble");
        v.hazard("steam", Hazard.Kind.STEAM, new double[]{34, F, 35, 38, F + 2.4, 36}, new double[]{-.34, .16, 0}, 160, 30, 34, 60, 2);

        open(v, 24, 49, "south", "panel_reactor", "strip_reactor[axis=z]"); open(v, 31, 46, "east", "panel_reactor", "strip_reactor[axis=x]");
        pool(v); fuel(v); steam(v); coolant(v); control(v); upper(v);
        trench(v, 29, 42, 34, 43, "coolant", "coolant");
        v.floors((x, z) -> { double e = off(x, z); int s = sq(x, z); return e < 4.4 ? "floor2_reactor" : e < 5.3 ? "hazard" : s == 6 ? "inlay_reactor" : (x == 25 && z >= 29 && z < 35 || z == 44 && x > 13 && x < 17 || x == 26 && z > 47 && z < 52) ? "inlay_reactor" : x >= 19 && z >= 49 && x <= 25 ? "titanium_tile" : z >= 53 ? "rubber" : Math.floorMod(x * 3 + z * 5, 11) == 0 || Math.floorMod(x + z, 9) == 0 ? "floor2_reactor" : null; });
        v.ceiling(F + 18, (x, z) -> { int s = sq(x, z); return s < 2 ? "reactor_core" : s < 4 ? "titanium_panel" : s == 4 ? "inlay_reactor" : s == 5 ? "titanium_rib[axis=x]" : null; });
    }
    /** Buttress from the floor to the crown, carrying the gallery corner. */
    private static void pylon(View v, int x, int z) {
        for (int y = F; y < F + 18; y++) { v.set(x, y, z, y == F ? "titanium" : y == UP - 1 ? "panel_reactor" : y < F + 12 && y > F ? "strip_reactor" : "titanium_rib"); }
    }
    /** Glass-walled fuel pool with its own rod bundle. */
    private static void pool(View v) {
        for (int x = 19; x <= 23; x++) for (int z = 50; z <= 54; z++) { boolean e = x == 19 || x == 23 || z == 50 || z == 54, c = (x == 19 || x == 23) && (z == 50 || z == 54); v.put(x, z, c ? "titanium" : e ? "glass_reactor" : "coolant"); if (c) v.put(x, F + 1, z, "titanium_slab"); }
        v.machine(21, F + 3, 52, "rods");
    }

    private static void fuel(View v) {
        // transport casks in the cut corner, the hoist track that takes them to the pool
        for (int[] c : new int[][]{{19, 32}, {20, 32}, {22, 32}}) { v.put(c[0], c[1], "tank_cap"); v.put(c[0], F + 1, c[1], "tank_reactor"); v.put(c[0], F + 2, c[1], "tank_top"); }
        v.put(29, 28, "crate"); v.weapon(29, F + 1, 28); v.put(21, 32, "tank_cap"); v.put(21, F + 1, 32, "screen_reactor"); v.put(21, F + 2, 32, "titanium_panel"); v.put(15, 35, "locker_low[facing=east]"); v.weapon(15, F + 1, 35); v.put(16, 35, "barrel"); v.prop(16, F + 1, 35);
        v.put(14, 41, "drawers[facing=east]"); v.prop(14, F + 1, 41); v.onWall(14, F + 2, 41, "monitor_reactor");
        v.put(14, 47, "crate"); v.put(14, F + 1, 47, "crate"); v.prop(14, F + 2, 47); v.put(15, 49, "locker_low[facing=north]"); v.prop(15, F + 1, 49); v.put(16, 50, "barrel"); v.put(17, 51, "crate"); v.weapon(17, F + 1, 51); v.put(18, 52, "barrel"); v.prop(18, F + 1, 52);
    }
    private static void steam(View v) {
        // lead shields: one hides the header bay from the Engineering door, one stands inside the Life Support door
        v.screen(30, 29, 30, 33, 3); v.screen(17, 42, 17, 45, 3); v.screen(14, 40, 15, 40, 3); v.set(17, F + 1, 43, "screen_reactor"); v.set(17, F + 1, 44, "screen_reactor");
        v.put(29, 32, "bench[facing=west]"); v.put(29, 31, "bench[facing=west]"); v.put(31, 33, "barrel"); v.prop(31, F + 1, 33);
        // header along the cut corner: risers into the ceiling, one manifold through all of them
        for (int i = 0; i < 4; i++) { int x = 34 + i, z = 30 + i; v.put(x, z, i % 2 == 0 ? "greeble" : "titanium_panel"); v.put(x, F + 1, z, i % 2 == 0 ? "screen_reactor" : "greeble"); for (int y = F + 2; y < F + 18 && v.free(x, y, z); y++) v.set(x, y, z, y % 6 == 4 ? "greeble" : "pipe_reactor"); }
        v.put(38, F + 3, 35, "pipe_reactor"); v.put(38, F + 4, 35, "pipe_reactor"); v.put(38, F + 5, 35, "greeble"); v.put(38, 34, "greeble"); v.put(38, F + 1, 34, "pipe_reactor"); v.put(38, F + 2, 34, "pipe_reactor");
        v.put(39, 36, "crate"); v.prop(39, F + 1, 36); for (int z = 37; z <= 39; z++) { v.put(39, z, "rack_reactor[facing=west]"); v.put(39, F + 1, z, z == 38 ? "screen_reactor" : "rack_reactor[facing=west]"); v.put(39, F + 2, z, "titanium_panel"); } v.put(39, 40, "locker_low[facing=west]"); v.weapon(39, F + 1, 40);
        v.put(31, 28, "crate"); v.prop(31, F + 1, 28);
    }
    private static void coolant(View v) {
        // circulation pump at the end of the channel
        for (int x = 33; x <= 34; x++) for (int z = 44; z <= 45; z++) { v.put(x, z, "titanium_panel"); v.put(x, F + 1, z, x == 33 ? z == 44 ? "screen_reactor" : "greeble" : "greeble"); v.put(x, F + 2, z, z == 44 ? "tank_cap" : "titanium_slab"); }
        v.put(33, F + 3, 44, "pipe_reactor"); v.put(33, F + 4, 44, "pipe_reactor"); v.put(34, F + 3, 44, "pipe_alu"); v.put(34, F + 4, 44, "pipe_alu"); v.up(33, F + 5, 44, "pipe_reactor"); v.up(34, F + 5, 44, "pipe_alu");
        // exchangers behind the south-east flight, fed by the grated channel from the core
        for (int[] c : new int[][]{{34, 50}, {36, 50}, {38, 49}}) vessel(v, c[0], c[1], 6, "pipe_reactor");
        v.put(35, 50, "greeble"); v.put(35, F + 1, 50, "pipe_reactor"); v.put(35, F + 2, 50, "greeble"); v.put(37, 50, "titanium_panel"); v.put(37, F + 1, 50, "screen_reactor"); v.put(37, F + 2, 50, "greeble"); v.put(33, 50, "titanium_panel"); v.weapon(33, F + 1, 50);
        v.put(39, 45, "greeble"); v.put(39, F + 1, 45, "pipe_reactor"); v.put(39, F + 2, 45, "pipe_reactor"); v.put(39, F + 3, 45, "greeble"); v.put(39, 44, "barrel"); v.prop(39, F + 1, 44); v.shelf(33, F, 51, "south", false); v.shelf(34, F, 51, "south", true); v.shelf(34, F + 1, 51, "south", false); v.put(35, 51, "barrel"); v.prop(35, F + 1, 51);
    }
    private static void control(View v) {
        // two rows of desks facing the core, record racks at their back
        v.counter(29, 54, 32, 54, "north", 2); v.put(30, F + 1, 54, "monitor_reactor[facing=south]"); v.put(32, F + 1, 54, "monitor_reactor[facing=south]"); v.put(30, 55, "chair[facing=north]"); v.put(32, 55, "chair[facing=north]"); v.put(28, 54, "drawers[facing=north]"); v.weapon(28, F + 1, 54); v.put(29, F + 1, 54, "lantern");
        for (int x = 26; x <= 28; x++) { v.put(x, 56, "rack_reactor[facing=north]"); v.put(x, F + 1, 56, x == 27 ? "screen_reactor" : "rack_reactor[facing=north]"); v.put(x, F + 2, 56, "titanium_panel"); } v.put(23, 56, "locker_low[facing=north]"); v.prop(23, F + 1, 56);
        v.put(29, 56, "locker_low[facing=north]"); v.weapon(29, F + 1, 56); for (int x = 30; x <= 31; x++) v.put(x, 56, "console_reactor[facing=north]");
    }
    private static void upper(View v) {
        // status wall of the supervisor's perch
        for (int x = 18; x <= 22; x++) if (v.free(x, UP, 32) || rail(v, x, 32)) { v.set(x, UP, 32, x == 18 || x == 22 ? "titanium" : "console_reactor[facing=south]"); if (x == 18 || x == 22) { v.put(x, UP + 1, 32, "strip_reactor"); v.put(x, UP + 2, 32, "titanium_slab"); } }
        v.set(20, UP, 33, "chair[facing=north]"); v.set(22, UP, 33, "drawers[facing=west]"); v.weapon(22, UP + 1, 33); v.prop(19, UP + .7, 31.62); 
        v.set(33, UP, 31, "rack_reactor[facing=west]"); v.set(33, UP + 1, 31, "rack_reactor[facing=west]"); v.set(33, UP, 32, "locker_low[facing=west]"); v.prop(33, UP + 1, 32);
        // crown: two square frames between the pylons
        for (int i = -4; i <= 4; i++) for (int s = -5; s <= 5; s += 10) for (int y : new int[]{F + 12, F + 16}) { String ax = y == F + 12 ? "strip_reactor" : "titanium_rib"; if (v.free(CX + i, y, CZ + s)) v.set(CX + i, y, CZ + s, ax + "[axis=x]"); if (v.free(CX + s, y, CZ + i)) v.set(CX + s, y, CZ + i, ax + "[axis=z]"); }
        walls(v, F + 7, F + 16, "pipe_reactor");
        straps(v, new int[]{18, 27, 33, 38}, 48, 52); straps2(v, new int[]{36, 42}, 34, 38);
        v.banner(14, F + 7, 41); v.banner(14, F + 7, 48); v.banner(39, F + 7, 42);
    }
}

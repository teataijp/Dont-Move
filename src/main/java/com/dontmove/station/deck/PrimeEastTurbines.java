package com.dontmove.station.deck;

import static com.dontmove.station.deck.PrimeEast.*;

/**
 * Engineering, x 64..105, z -14..49: one engine that fills a hall. A nave of giant columns runs from the boulevard to a flywheel
 * fourteen blocks high under the great east window. Four turbine sets lie to both sides of it with their mouths on the turbine
 * walk; the wheel drives the gear wall, the gear wall drives the second set through a shaft over the coil yard. The catwalk
 * starts at the opening to Life Support, passes behind the wheel and ends in the loft over the fitting shop.
 */
final class PrimeEastTurbines {
    private PrimeEastTurbines() {}
    /** Middle lines of the turbine sets and their mouths. */
    private static final int[] SET = {-7, 3, 30, 40}; private static final int MOUTH = 77, END = 90;
    private static final int[] BAY = {68, 80};

    private static boolean gallery(int x, int z) {
        return in(x, z, 64, -12, 67, 4) || in(x, z, 68, -3, 104, -1) || in(x, z, 103, 0, 105, 36) || in(x, z, 102, 26, 102, 27)
                || in(x, z, 93, 28, 101, 33) || in(x, z, 93, 34, 105, 36) || in(x, z, 93, 37, 95, 46) || in(x, z, 64, 44, 95, 46) || in(x, z, 64, 40, 66, 48);
    }

    static void build(View v) {
        nave(v); window(v);
        deck(v, PrimeEastTurbines::gallery, (x, z) -> in(x, z, 93, 28, 101, 33) || in(x, z, 64, -12, 67, 4) ? (x + z) % 5 == 0 ? "titanium_panel" : "titanium_tile" : "catwalk");
        v.flight(65, 5, "south", 2, "titanium", null); hollow(v, 65, 5, "south", 2, "panel_engineering", "strip_engineering[axis=z]");
        v.flight(67, 42, "east", 2, "titanium", null); hollow(v, 67, 42, "east", 2, "panel_engineering", "strip_engineering[axis=x]");
        v.flight(101, 26, "west", 2, "titanium", null); hollow(v, 101, 26, "west", 2, "panel_engineering", "strip_engineering[axis=x]");
        wheel(v); gearwall(v); for (int i = 0; i < 4; i++) giant(v, SET[i], i);
        cabin(v); coils(v);
        v.hazard("blades", Hazard.Kind.BLADES, new double[]{MOUTH + .35, F, 2, MOUTH + 1, F + 3, 5}, new double[]{-.5, .3, 0}, 200, 0, 200, 0, 5);
        v.hazard("exhaust", Hazard.Kind.FAN, new double[]{MOUTH - 5, F, 29, MOUTH, F + 3, 32}, new double[]{-.16, .06, 0}, 200, 30, 60, 40, 0);
        edges(v, PrimeEastTurbines::gallery, "rail_metal", (ew, k) -> Math.floorMod(k, 5) == 0 ? "panel_engineering" : "titanium_rib[axis=" + (ew == 1 ? "z" : "x") + "]");

        v.task("13/bench", 64, -11, "east"); v.task("13/blueprint", 64, -6, "east"); v.task("03/panel", 95, 29, "south"); v.task("03/terminal", 98, 29, "south"); v.task("12/gauge2", 98, 39, "west"); v.area(14, 94, 15);

        shop(v); walk(v); court(v); aft(v); upstairs(v); overhead(v); floor(v);
    }

    // ------------------------------------------------------------------ architecture
    /** Four columns three blocks thick carry the lit beams of the nave and its ribs. The northern row also carries the duct. */
    private static void nave(View v) {
        for (int x : BAY) for (int z : new int[]{12, 23}) for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
            boolean corner = i != 0 && j != 0;
            for (int y = 0; y < 22; y++) {
                String s = y == 0 ? "titanium" : y == 7 || y == 12 ? "panel_engineering" : y > 15 ? "titanium_panel" : corner ? y < 7 ? "strip_engineering" : "titanium_rib" : y == 1 || y == 6 ? "titanium_panel" : y == 3 && (i == 0) != (j == 0) ? "greeble" : "titanium_tile";
                v.set(x + i, F + y, z + j, s);
            }
        }
        // entablature between the columns and out to both walls
        for (int z : new int[]{12, 23}) for (int x = 64; x <= 82; x++) for (int y = 14; y < 17; y++) for (int j = -1; j <= 1; j++) {
            if (y == 14 && j != 0) continue; String s = y == 14 ? "strip_engineering[axis=x]" : y == 15 ? j == 0 ? "titanium_tile" : x % 4 == 0 ? "greeble" : "titanium_panel" : "panel_engineering"; air(v, x, F + y, z + j, s);
        }
        // ribs over the nave, each on its pair of columns, doubled towards the court
        for (int x : new int[]{67, 69, 79, 81}) for (int z = 14; z <= 21; z++) { double u = Math.abs(z - 17.5) / 4.5; int y = (int) Math.round(20.4 - 4.2 * u * u); for (int k = y; k < 22; k++) air(v, x, F + k, z, k == y ? "strip_engineering[axis=z]" : k == y + 1 ? "titanium_panel" : "titanium_tile"); }
        for (int x : new int[]{68, 80}) for (int z = 14; z <= 21; z++) air(v, x, F + 21, z, "lamp_warm");
        // lamps low between the columns
        for (int x : new int[]{74, 75}) for (int z : new int[]{15, 20}) { v.put(x, F + 13, z, "chandelier"); hang(v, x, F + 14, z); }
        for (int x : new int[]{74}) for (int z : new int[]{15, 20}) line(v, x, F + 14, z, x + 1, z, "titanium_rib[axis=x]");
        // trusses across the wings
        for (int z : new int[]{-9, 3, 32, 43}) for (int x = 64; x <= 105; x++) if (room(v, x, z)) {
            int e = 0; while (e < 9 && room(v, x - e - 1, z) && room(v, x + e + 1, z)) e++;
            int low = e == 0 ? 12 : e == 1 ? 14 : e < 4 ? 16 : e < 7 ? 17 : 18;
            for (int y = low; y < 22; y++) { boolean web = y > low && y < 21 && e >= 4; if (web && Math.floorMod(x, 4) != 0 && Math.floorMod(x + (y - 19) * (Math.floorMod(x / 4, 2) == 0 ? 1 : -1), 4) != 0) continue; air(v, x, F + y, z, y == low ? "titanium_rib[axis=x]" : y == 21 || e < 4 ? "titanium_panel" : "titanium_tile"); }
        }
    }
    /** The wall behind the wheel becomes one great window with a frame of light. */
    private static void window(View v) {
        for (int z = 8; z <= 27; z++) for (int y = 1; y <= 20; y++) {
            double r = Math.hypot(z - 17.5, y - 9.5); if (r > 11.2 || y > 19) continue; boolean frame = r > 10.1, bar = !frame && y == 8 && r > 8;
            v.set(106, F + y, z, frame ? "strip_engineering" : bar ? "titanium_rib" : null); v.set(107, F + y, z, frame || bar ? "titanium_panel" : "glass_clear");
        }
    }

    /** Plinth, bearings, cylinder and portal of the flywheel. The machine draws everything that turns. */
    private static void wheel(View v) {
        for (int x = 96; x <= 101; x++) for (int z = 10; z <= 25; z++) {
            boolean edge = x == 96 || x == 101 || z == 10 || z == 25; v.put(x, F, z, edge ? "titanium" : "titanium_panel"); if (edge) v.put(x, F + 1, z, "rail_metal"); else if (x > 97 && x < 100) v.set(x, F, z, z % 2 == 0 ? "hazard" : "lamp_warm");
        }
        // bearings: a solid block behind the wheel, an open trestle in front so that the crank stays in view
        for (int z = 17; z <= 18; z++) for (int y = 0; y < 10; y++) { v.set(102, F + y, z, y == 8 ? "panel_engineering" : y == 9 ? "titanium_slab" : y == 4 ? "strip_engineering" : y == 0 ? "titanium" : "titanium_panel"); if (y > 6) v.set(96, F + y, z, y == 8 ? "panel_engineering" : y == 9 ? "titanium_slab" : "titanium_panel"); }
        for (int s = -1; s <= 1; s += 2) for (int y = 1; y < 8; y++) { int z = s < 0 ? y < 4 ? 15 : 16 : y < 4 ? 20 : 19; v.set(96, F + y, z, y == 4 ? "panel_engineering" : "titanium_rib"); if (y == 3) v.set(96, F + y, z - s, "titanium_panel"); }
        for (int z : new int[]{16, 19}) { for (int y = 0; y < 4; y++) v.set(102, F + y, z, y == 0 ? "titanium" : "greeble"); v.set(102, F + 4, z, "titanium_stairs[facing=" + (z == 16 ? "south" : "north") + "]"); }
        v.machine(99, F + 8, 17, "flywheel", "west");
        // steam cylinder hung between the piers of the portal
        for (int x = 96; x <= 98; x++) for (int z = 16; z <= 19; z++) for (int y = 17; y < 22; y++) v.set(x, F + y, z, y == 17 || y == 21 ? "titanium_panel" : y == 19 ? "strip_engineering[axis=" + (x == 97 ? "z" : "z") + "]" : x == 97 ? "titanium_rib" : "panel_engineering");
        for (int z : new int[]{8, 9, 26, 27}) for (int x : new int[]{97, 98, 99, 100}) for (int y = z < 10 ? x == 100 && z == 9 ? 0 : 9 : 10; y < 22; y++) air(v, x, F + y, z, y == 0 ? "titanium" : (x == 97 || x == 100) && y % 7 != 5 ? z == 9 || z == 26 ? "strip_engineering" : "titanium_rib" : "titanium_panel");
        for (int x = 97; x <= 100; x++) for (int z = 10; z <= 25; z++) { double u = Math.abs(z - 17.5) / 8.5; int y = (int) Math.round(20.5 - 5 * Math.pow(u, 3)); for (int k = y; k < 22; k++) air(v, x, F + k, z, k == y && (x == 97 || x == 100) ? "strip_engineering[axis=z]" : k == y ? "panel_engineering" : "titanium_panel"); }
        // steam mains from the cylinder to the stacks
        for (int s : new int[]{16, 19}) { int z1 = s == 16 ? 3 : 31; line(v, 92, F + 20, s, 95, s, "pipe_engineering"); line(v, 92, F + 20, Math.min(s, z1), 92, Math.max(s, z1), "pipe_engineering"); line(v, 88, F + 20, z1, 92, z1, "pipe_engineering"); }
    }

    /** The gear train in its recess, north side of the wheel court. The shaft leaves through the back wall over the coil yard. */
    private static void gearwall(View v) {
        for (int x = 91; x <= 99; x++) for (int y = 0; y < 9; y++) {
            boolean side = x == 91 || x == 99;
            if (side) { for (int z = 7; z <= 9; z++) if (v.free(x, F + y, z)) v.set(x, F + y, z, y == 0 ? "titanium" : y == 8 ? "panel_engineering" : z == 9 ? "strip_engineering" : "titanium_panel"); continue; }
            boolean bore = x == 96 && y == 5; v.put(x, F + y, 7, y == 0 ? "titanium" : y == 8 ? "panel_engineering" : bore ? "lamp_warm" : (y + x) % 5 == 0 ? "greeble" : y % 3 == 0 ? "titanium_rib[axis=x]" : "titanium_tile");
            if (y == 7 || y == 8) { v.put(x, F + y, 8, "titanium_panel"); v.put(x, F + y, 9, y == 8 ? "panel_engineering" : x % 2 == 0 ? "lamp_warm" : "titanium_panel"); } else v.put(x, F + y, 9, "barrier");
        }
        v.machine(95, F + 3, 9, "gears", "south");
        // where the shaft arrives: a bevel box, and the line shaft to the second turbine set
        for (int x = 95; x <= 97; x++) for (int y = 4; y < 7; y++) v.set(x, F + y, 0, y == 4 ? "titanium_panel" : y == 6 ? "panel_engineering" : "greeble"); for (int x : new int[]{95, 97}) hang(v, x, F + 7, 0);
        for (int x = 91; x <= 94; x++) v.set(x, F + 5, 0, "titanium_rib[axis=x]");
        // switchboard on the back
        for (int x = 92; x <= 98; x++) { v.put(x, F, 6, at("rack_engineering", "north")); v.put(x, F + 1, 6, x % 3 == 0 ? "screen_engineering" : at("rack_engineering", "north")); v.put(x, F + 2, 6, x % 3 == 1 ? "greeble" : "titanium_panel"); }
    }

    /** One turbine set: a flared mouth with the rotor on the walk, a barrel seven wide, a stack to the roof, the generator behind. */
    private static void giant(View v, int zc, int n) {
        boolean gen = n % 3 == 0;
        for (int x = MOUTH; x <= END; x++) for (int w = -3; w <= 3; w++) for (int y = 0; y < 8; y++) {
            int a = Math.abs(w), i = x - MOUTH; if (y == 7 && a > 1 || y == 6 && a > 2) continue; boolean tail = x > 84, core = a < 3 && y < 6 && y > 0 && i > 1 && x < END;
            if (i == 0 && a < 2 && y > 0 && y < 4) continue;
            String s;
            if (core) s = "titanium_tile";
            else if (i == 1 && a < 2 && y > 0 && y < 4) s = w == 0 && y == 2 ? "lamp_warm" : "greeble";
            else if (i == 0) s = a == 2 && y < 5 || y == 4 || y == 0 && a < 3 ? "panel_engineering" : y == 0 ? "titanium" : "titanium_panel";
            else if (i == 1) s = y == 0 ? "titanium" : "strip_engineering[axis=" + (y > 5 ? "z" : "y") + "]";
            else if (y == 0) s = "titanium";
            else if (x == END) s = a == 3 || y > 5 || y == 1 && a > 1 ? "panel_engineering" : a == 0 && y == 3 ? "lamp_warm" : a < 2 && y > 1 && y < 5 ? "titanium_tile" : a == 2 && y == 3 ? gen ? "screen_engineering" : "strip_engineering" : a < 2 ? "greeble" : "titanium_rib";
            else if (x == 84 || i == 5) s = "panel_engineering";
            else if (tail) s = gen ? x % 2 == 0 ? "titanium_rib" : "greeble" : y == 3 ? "strip_engineering[axis=x]" : x % 2 == 0 ? "titanium_panel" : "titanium_rib[axis=x]";
            else s = y == 3 && a == 3 ? gen ? "greeble" : "strip_engineering[axis=x]" : i % 3 == 0 ? "titanium_rib" : y > 5 ? "alu_panel" : i % 3 == 1 ? "alu_panel" : "alu";
            v.put(x, F + y, zc + w, s);
        }
        v.machine(MOUTH, F + 2, zc, "turbine", "west"); for (int w = -1; w <= 1; w++) for (int y = 1; y < 4; y++) if (v.free(MOUTH, F + y, zc + w)) v.set(MOUTH, F + y, zc + w, "barrier");
        // lip of the intake
        for (int w = -2; w <= 2; w++) v.put(MOUTH - 1, F + 5, zc + w, "titanium_stairs[facing=east,half=top]");
        // stack
        for (int x = 80; x <= 82; x++) for (int w = -1; w <= 1; w++) for (int y = 8; y < 22; y++) air(v, x, F + y, zc + w, y == 8 || y == 13 || y == 18 ? "panel_engineering" : x != 81 && w != 0 ? y % 5 == 0 ? "lamp_warm" : "titanium_rib" : y > 13 ? "titanium_panel" : "alu_panel");
        // saddle pipes from the barrel into the generator
        for (int s = -2; s <= 2; s += 4) { v.put(84, F + 7, zc + s, "greeble"); for (int x = 85; x <= 88; x++) v.put(x, F + 7, zc + s, "pipe_engineering"); v.put(89, F + 7, zc + s, "greeble"); }
    }

    /** Glazed switch cabin south of the wheel: both work places turn their backs on the court. Its roof is the lookout. */
    private static void cabin(View v) {
        for (int x = 93; x <= 101; x++) for (int z = 28; z <= 33; z++) {
            boolean n = z == 28, s = z == 33, e = x == 101, w = x == 93; if (!(n || s || e || w)) continue; boolean post = (e || w) && (n || s) || n && x == 97, gap = (e || w) && (z == 31 || z == 32);
            for (int y = 0; y < 5; y++) { if (gap && y < 4) continue; v.put(x, F + y, z, post ? y == 0 ? "titanium" : "strip_engineering" : y == 0 ? "titanium_panel" : y == 4 ? "panel_engineering" : n ? "glass_frost" : s && x % 3 != 0 ? "glass_clear" : "wall_engineering"); }
        }
        for (int x : new int[]{95, 99}) v.set(x, UP - 1, 31, "lamp_warm");
    }

    /** The coil yard in the north-east corner: an arc between two posts under two storage coils ten blocks high. */
    private static void coils(View v) {
        for (int x : new int[]{99, 101}) { stack(v, x, 2, "greeble", "pipe_alu", "lamp_warm"); v.put(x, 3, "titanium_panel"); v.put(x, F + 1, 3, "pipe_alu"); v.put(x, F + 2, 3, "greeble"); }
        v.hazard("arc", Hazard.Kind.ARC, new double[]{100, F, 2, 101, F + 2.2, 4}, new double[]{0, .28, .4}, 120, 30, 30, 0, 3);
        tesla(v, 94, -8, 11); tesla(v, 93, 3, 11);
        for (int[] c : new int[][]{{98, 4}, {102, 5}, {97, 1}, {102, 1}}) stack(v, c[0], c[1], "titanium", "alu_panel", "strip_engineering", "alu_panel", "lamp_warm");
        for (int x = 100; x <= 100; x++) v.put(x, 6, "greeble"); v.put(100, F + 1, 6, "pipe_alu"); v.put(99, 6, "locker_low[facing=north]"); v.weapon(99, F + 1, 6);
        // capacitor bank stepping along the cut corner, the test desk in the lee of the first turbine set
        for (int i = 0; i < 5; i++) { int x = 97 + i, z = -8 + i; for (int k = 0; k < (i % 2 == 0 ? 4 : 3); k++) v.put(x, F + k, z, k == 0 ? "titanium" : k == 2 ? "strip_engineering" : i % 2 == 0 ? "alu_panel" : "greeble"); }
        for (int x = 91; x <= 92; x++) v.put(x, -13, at("console_engineering", "south")); v.prop(91, F + .7, -13.38); v.put(92, -11, at("chair", "north")); v.put(90, -13, at("drawers", "south")); v.weapon(90, F + 1, -13); 
        v.put(98, -3, at("bench", "west")); v.put(98, -2, at("bench", "west"));
    }
    /** Storage coil: a lit core through a stack of insulator plates, with a wide ring of bare metal on top. */
    private static void tesla(View v, int x, int z, int h) {
        for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) {
            int m = Math.max(Math.abs(i), Math.abs(j)); boolean mid = m == 0, corner = Math.abs(i) == 2 && Math.abs(j) == 2; if (!room(v, x + i, z + j)) continue;
            if (m < 2) for (int y = 0; y < h - 1; y++) if (mid || y % 2 == 0) v.put(x + i, F + y, z + j, y == 0 ? "titanium" : mid ? "strip_engineering" : y > h - 4 ? "alu" : y % 4 == 2 ? "titanium_panel" : "alu_panel");
            if (m == 1) v.put(x + i, F + 1, z + j, "panel_engineering");
            if (!corner) { air(v, x + i, F + h - 1, z + j, mid ? "lamp_warm" : m == 2 ? "alu" : "titanium_panel"); if (m == 2) air(v, x + i, F + h, z + j, "alu"); }
        }
        v.put(x, F + h, z, "titanium_rib"); v.put(x, F + h + 1, z, "lamp_warm"); hang(v, x, F + h + 2, z);
    }

    // ------------------------------------------------------------------ places
    /** Fitting shop under the loft: a colonnade of tool racks towards the walk, both benches at the wall. */
    private static void shop(View v) {
        for (int z : new int[]{-13, -9, -4, 1, 5}) stack(v, 68, z, "titanium", "strip_engineering", "strip_engineering", "strip_engineering", "titanium_panel");
        for (int z = -12; z <= -10; z++) { v.put(68, z, at("rack_engineering", "west")); v.put(68, F + 1, z, z == -11 ? "screen_engineering" : "greeble"); v.put(68, F + 2, z, "partition"); }
        for (int z = -3; z <= 0; z++) { v.put(68, z, "panel_engineering"); v.put(68, F + 1, z, "partition"); v.put(68, F + 2, z, "partition"); }
        v.drawers(64, -12, "east", true); v.shelf(64, F, -9, "east", true); v.shelf(64, F + 1, -9, "east", false); v.shelf(64, F, -8, "east", false); v.shelf(64, F + 1, -8, "east", true); v.put(64, -7, at("drawers", "east")); v.prop(64, F + 1, -7); v.onWall(64, F + 2, -7, "monitor_engineering");
        v.shelf(64, F, -4, "east", false); v.shelf(64, F + 1, -4, "east", false); v.counter(64, -3, 64, -1, "east", 1); v.put(64, F + 1, -2, "lantern"); v.onWall(64, F + 2, -3, "monitor_engineering"); v.put(66, -1, "stool_dark"); v.counter(66, 1, 67, 1, "north", 1);
        lockers(v, 64, 0, 64, 2, "east"); v.put(64, 3, "crate"); v.put(64, F + 1, 3, "crate"); v.prop(64, F + 2, 3); v.put(65, 3, "barrel"); v.prop(65, F + 1, 3); v.put(64, 4, "crate"); v.weapon(64, F + 1, 4);
        for (int z : new int[]{-10, -5, 0}) v.set(66, UP - 1, z, "lamp_warm");
        v.put(66, -14, at("bench", "south")); v.put(65, -14, at("bench", "south")); v.put(64, -14, at("locker_low", "south")); v.prop(64, F + 1, -14);
    }
    /** The turbine walk: rotor gallery, relay kiosk and screens between the doors on the west side. */
    private static void walk(View v) {
        // spare rotor on a cradle, seen from the northern door
        rotor(v, 71, -10); 
        // north wall east of the door
        for (int x = 78; x <= 81; x++) { v.put(x, -14, at("console_engineering", "south")); if (x % 2 == 0) v.prop(x, F + .7, -14.38); v.onWall(x, F + 2, -14, "monitor_engineering"); }
        v.put(77, -14, at("locker_low", "south")); v.weapon(77, F + 1, -14); lockers(v, 83, -14, 86, -14, "south"); v.put(87, -14, at("bench", "south")); v.put(88, -14, at("bench", "south")); v.put(89, -14, "crate"); v.prop(89, F + 1, -14); 
        // screens break the walk where it meets the nave
        v.divider(71, 8, 74, 8); v.divider(71, 27, 71, 32); v.divider(72, 38, 75, 38);
        // relay kiosk between the exhaust and the southern door
        for (int x = 64; x <= 66; x++) { v.put(x, 32, at("rack_engineering", "north")); v.put(x, F + 1, 32, x == 65 ? "screen_engineering" : at("rack_engineering", "north")); v.put(x, F + 2, 32, "titanium_panel"); }
        v.counter(64, 28, 64, 30, "east", 1); v.onWall(64, F + 2, 29, "monitor_engineering"); v.put(65, 29, "stool_dark"); v.put(64, 27, at("drawers", "east")); v.weapon(64, F + 1, 27); v.shelf(64, F, 31, "east", false); v.shelf(64, F + 1, 31, "east", true);
        // stores under the deck of the upper door
        for (int z = 41; z <= 46; z++) { v.shelf(64, F, z, "east", z == 43); v.shelf(64, F + 1, z, "east", false); } stack(v, 64, 40, "titanium", "strip_engineering", "strip_engineering", "strip_engineering"); stack(v, 66, 40, "titanium", "strip_engineering", "strip_engineering", "strip_engineering");
        v.put(64, 47, "crate"); v.put(64, F + 1, 47, "crate"); v.prop(64, F + 2, 47); v.put(64, 48, "crate"); v.weapon(64, F + 1, 48); v.put(65, 48, "barrel"); v.prop(65, F + 1, 48); v.put(64, 49, "barrel");
        v.put(75, 47, "crate"); v.prop(75, F + 1, 47); v.put(75, 48, "crate"); v.put(75, F + 1, 48, "crate"); v.put(76, 48, "barrel"); v.prop(76, F + 1, 48);
        for (int[] c : new int[][]{{75, 44}, {76, -1}, {91, 46}, {91, 44}, {76, -3}, {91, -3}}) if (v.free(c[0], F, c[1])) { stack(v, c[0], c[1], "titanium", "titanium_rib", "titanium_rib", "strip_engineering"); v.set(c[0], F + 4, c[1], "titanium_panel"); }
    }
    /** Test stand: a spare rotor turning in a frame that hangs in the hoops of the duct above it. */
    private static void rotor(View v, int x, int z) {
        for (int i = -2; i <= 2; i++) for (int y = 0; y < 6; y++) {
            int a = Math.abs(i); if (a < 2 && y > 0 && y < 4) { if (i != 0 || y != 2) v.put(x + i, F + y, z, "barrier"); continue; } if (y == 5 && a == 2) continue;
            v.put(x + i, F + y, z, y == 0 ? "titanium" : a == 2 ? y == 4 ? "panel_engineering" : "strip_engineering" : y == 4 ? "titanium_panel" : i == 0 ? "lamp_warm" : "panel_engineering");
        }
        v.machine(x, F + 2, z, "turbine", "north"); for (int i = -2; i <= 2; i += 4) { v.put(x + i, z + 1, "titanium_stairs[facing=north]"); v.put(x + i, z - 1, "titanium_stairs[facing=south]"); }
        for (int i = -1; i <= 1; i += 2) air(v, x + i, F + 6, z, "rod");
    }
    private static void court(View v) {
        // desks where one watches the wheel; the nave keeps its open floor
        for (int z : new int[]{12, 23}) { v.put(94, z, at("console_engineering", "east")); v.prop(94.38, F + .7, z); } v.put(92, 23, at("chair", "east")); v.put(92, 12, at("chair", "east"));
        v.put(94, 24, at("locker_low", "east")); v.weapon(94, F + 1, 24); v.put(94, 11, at("drawers", "east")); v.prop(94, F + 1, 11);
        // two gauge pylons where the nave opens into the court
        for (int z : new int[]{15, 20}) for (int x = 86; x <= 87; x++) stack(v, x, z, "titanium", x == 86 ? "screen_engineering" : "titanium_panel", "strip_engineering", "panel_engineering", x == 86 ? "lamp_warm" : "titanium_panel");
        for (int[] c : new int[][]{{73, 14}, {74, 14}, {73, 21}, {74, 21}}) bed(v, c[0], c[1], "planter_titanium", "leaves_amber"); for (int z : new int[]{14, 21}) { v.put(75, z, at("bench", z == 14 ? "south" : "north")); v.put(72, z, at("bench", z == 14 ? "south" : "north")); }
        for (int z : new int[]{13, 22}) for (int x = 85; x <= 88; x++) { if (x == 85 || x == 88) bed(v, x, z, "planter_titanium", "leaves_amber"); else v.put(x, z, at("bench", z == 13 ? "north" : "south")); }
        // aisle under the duct
        v.put(73, 11, "crate"); v.prop(73, F + 1, 11); v.put(74, 11, "crate"); v.put(74, F + 1, 11, "crate"); v.weapon(74, F + 2, 11); v.put(74, 10, "barrel"); v.prop(74, F + 1, 10);
        v.put(73, 24, at("locker_low", "south")); v.prop(73, F + 1, 24); v.put(74, 24, at("locker_low", "south")); v.weapon(74, F + 1, 24); v.put(84, 24, "crate"); v.prop(84, F + 1, 24); v.put(85, 24, "barrel"); v.prop(85, F + 1, 24);
        // behind the wheel: capacitor bank and a bench at the window
        for (int z = 11; z <= 14; z++) { v.put(105, z, at("rack_engineering", "west")); v.put(105, F + 1, z, z % 2 == 0 ? at("rack_engineering", "west") : "greeble"); } for (int z = 20; z <= 22; z++) v.put(105, z, at("bench", "west")); v.put(105, 23, at("drawers", "west")); v.weapon(105, F + 1, 23); v.put(105, 10, "barrel"); v.prop(105, F + 1, 10);
        for (int z : new int[]{2, 9, 26, 33}) { stack(v, 105, z, "titanium", "titanium_rib", "titanium_rib", "strip_engineering"); v.set(105, F + 4, z, "titanium_panel"); }
    }
    /** South-east: cabin fittings, gauge corner, and the long store behind the last turbine set. */
    private static void aft(View v) {
        v.put(94, 29, at("console_engineering", "south")); v.put(94, 30, at("rack_engineering", "east")); v.put(97, 29, at("drawers", "south")); v.prop(97, F + 1, 29); v.put(100, 29, at("rack_engineering", "south")); v.put(100, F + 1, 29, "screen_engineering"); v.put(97, 30, at("locker_low", "south")); v.weapon(97, F + 1, 30); v.put(100, 30, at("drawers", "west")); v.prop(100, F + 1, 30);
        v.put(101, 38, "greeble"); v.put(101, F + 1, 38, "pipe_engineering"); v.put(101, F + 2, 38, "greeble"); v.put(97, 41, at("drawers", "north")); v.weapon(97, F + 1, 41); v.put(98, 41, "titanium_panel"); v.put(98, F + 1, 41, "screen_engineering"); v.put(99, 41, "greeble"); v.put(99, F + 1, 41, "pipe_engineering"); v.put(98, 42, "barrel");
        vessel(v, 104, 34, 4); vessel(v, 104, 36, 4); v.put(104, 35, "greeble"); v.put(105, 35, "titanium_panel"); v.put(98, 36, "crate"); v.prop(98, F + 1, 36); v.put(99, 36, "crate"); v.put(99, F + 1, 36, "crate");
        for (int x = 78; x <= 81; x++) { v.shelf(x, F, 49, "north", x == 80); v.shelf(x, F + 1, 49, "north", false); } lockers(v, 83, 49, 86, 49, "north"); v.put(87, 49, at("bench", "north")); v.put(88, 49, at("bench", "north")); v.put(90, 48, "crate"); v.prop(90, F + 1, 48); v.put(91, 48, "crate"); v.put(91, F + 1, 48, "crate"); v.put(90, 49, "barrel"); v.put(77, 49, at("drawers", "north")); v.prop(77, F + 1, 49);
        v.put(92, 41, "barrel"); v.prop(92, F + 1, 41); v.put(92, 42, "crate"); v.weapon(92, F + 1, 42);
        for (int[] c : new int[][]{{93, 37}, {95, 41}, {93, 46}, {102, 34}}) if (v.free(c[0], F, c[1])) { stack(v, c[0], c[1], "titanium", "titanium_rib", "titanium_rib", "strip_engineering"); v.set(c[0], F + 4, c[1], "titanium_panel"); }
        // canyon between the southern sets
        for (int x : new int[]{80, 84, 88}) line(v, x, F + 5, 34, x, 36, "pipe_engineering"); v.put(82, 34, "crate"); v.prop(82, F + 1, 34); v.put(87, 36, "barrel"); v.weapon(87, F + 1, 36); 
        for (int x : new int[]{80, 86}) line(v, x, F + 5, -3, x, -1, "pipe_engineering"); v.put(83, -3, "crate"); v.prop(83, F + 1, -3); v.put(88, -1, "barrel"); v.prop(88, F + 1, -1);
    }
    private static void vessel(View v, int x, int z, int h) { v.put(x, F, z, "titanium"); for (int y = 1; y < h; y++) v.put(x, F + y, z, y == 2 ? "strip_engineering" : "alu_panel"); }
    private static void upstairs(View v) {
        // loft: foreman's desk over the walk, plan chests along the wall
        for (int z = -11; z <= -8; z++) { v.put(64, UP, z, at(z % 2 == 0 ? "drawers" : "rack_engineering", "east")); if (z % 2 == 0) v.prop(64, UP + 1, z); } v.put(64, UP, -7, at("locker_low", "east")); v.weapon(64, UP + 1, -7);
        v.put(65, UP, -4, "table_low"); v.prop(65, UP + .5, -4); v.put(65, UP, -3, "table_low"); v.prop(65, UP + .5, -3); v.put(64, UP, 0, at("console_engineering", "east")); v.put(64, UP, 1, at("console_engineering", "east")); v.put(65, UP, 3, at("bench", "north")); v.put(64, UP, 3, at("bench", "north"));
        for (int z : new int[]{-9, -2, 2}) { v.put(66, UP + 4, z, "chandelier"); hang(v, 66, UP + 5, z); }
        // lookout on the cabin
        for (int x = 96; x <= 98; x++) { v.put(x, UP, 29, at("console_engineering", "south")); } v.put(97, UP, 31, at("chair", "north")); v.put(94, UP, 32, at("drawers", "north")); v.weapon(94, UP + 1, 32); v.put(99, UP, 32, "table_low"); v.prop(99, UP + .5, 32); v.put(100, UP, 32, at("bench", "west"));
        v.put(94, UP, 29, "planter_titanium"); v.put(94, UP + 1, 29, "leaves_amber");
        // deck of the upper door
        v.put(65, UP, 41, "crate"); v.prop(65, UP + 1, 41); v.put(105, UP, 6, at("locker_low", "west")); v.prop(105, UP + 1, 6); v.put(105, UP, 32, at("bench", "west")); v.put(105, UP, 33, at("bench", "west"));
        for (int z : new int[]{4, 30}) { v.put(104, UP + 4, z, "chandelier"); hang(v, 104, UP + 5, z); } for (int x : new int[]{72, 82, 92}) { v.put(x, UP + 4, 45, "chandelier"); hang(v, x, UP + 5, 45); }
    }
    private static void overhead(View v) {
        // travelling crane over the southern wing with a stator ring on its hook
        for (int z = 26; z <= 49; z++) for (int x : new int[]{75, 92}) air(v, x, F + 15, z, "titanium_rib[axis=z]");
        for (int x = 74; x <= 93; x++) for (int z = 36; z <= 37; z++) air(v, x, F + 16, z, x % 4 == 0 ? "hazard" : "panel_engineering"); for (int x = 85; x <= 87; x++) for (int z = 35; z <= 38; z++) air(v, x, F + 17, z, "greeble");
        for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) { int m = Math.max(Math.abs(i), Math.abs(j)); if (m != 2) continue; air(v, 86 + i, F + 11 + j, 36, Math.abs(i) == Math.abs(j) ? "titanium_panel" : (i + j) % 2 == 0 ? "panel_engineering" : "alu_panel"); } for (int y = 14; y < 16; y++) air(v, 86, F + y, 36, "rod");
        // three lines along the walk, risers on the piers
        for (int i = 0; i < 3; i++) for (int z = -14; z < 50; z++) if (z < 8 || z > 26) air(v, 65 + i, F + 13, z, i == 1 ? "cable" : i == 0 ? "pipe_engineering" : "pipe_alu");
        for (int z : new int[]{-10, -2, 6, 28, 36, 44}) { air(v, 64, F + 13, z, "greeble"); hang(v, 66, F + 14, z); }
        v.cells((x, z) -> { if (Frame.rim(x, z) != 1 || z > 7 && z < 28) return null; int k = Math.floorMod(x + z, 6); if (k == 0) for (int y = 8; y < 12; y++) air(v, x, F + y, z, "titanium_rib"); air(v, x, F + 10, z, k == 0 ? "greeble" : "pipe_engineering"); return null; });
        skin(v, (a, y) -> y == 1 || y == 13 ? "titanium_panel" : y == 8 || y == 17 ? "panel_engineering" : a == 1 || a == 5 ? "titanium_rib" : a == 3 && y < 8 ? "titanium_tile" : y > 13 ? "titanium_tile" : null);
        straps(v, true, 9, 13, 74, 88); straps(v, false, 69, 73, -11, 1); straps(v, false, 67, 71, 33, 41, 47);
        v.banner(64, F + 9, 8); v.banner(64, F + 9, 27); v.banner(64, UP + 3, -5); v.banner(64, UP + 3, 42);
        // ceiling: long lamps between the trusses, a lit field over the wheel
        v.ceiling(F + 22, (x, z) -> { if (Frame.rim(x, z) < 3) return null; if (x > 92 && z > 7 && z < 28) return (z == 8 || z == 27 || x == 93) ? "inlay_engineering" : x % 3 == 0 ? "lamp_warm" : "titanium_panel"; if (z > 13 && z < 22) return z == 17 || z == 18 ? "lamp_warm" : "titanium_panel"; int k = Math.floorMod(x - 64, 14); return k == 6 || k == 7 ? "lamp_warm" : k == 5 || k == 8 ? "inlay_engineering" : Math.floorMod(z, 4) == 0 ? "titanium_panel" : "titanium_tile"; });
    }
    private static void floor(View v) {
        v.floors((x, z) -> {
            if (in(x, z, 66, 14, 95, 21)) { if (z == 14 || z == 21) return x % 2 == 0 ? "inlay_engineering" : "titanium_tile"; if (z == 15 || z == 20) return "titanium_tile"; return Math.floorMod(x + Math.abs(2 * z - 35) / 2, 6) == 0 ? "inlay_engineering" : Math.floorMod(x, 6) < 3 ? "floor2_engineering" : null; }
            if (in(x, z, 92, 10, 95, 27)) return (x + z) % 2 == 0 ? "titanium_tile" : "floor2_engineering";
            for (int s : SET) if (x == MOUTH - 1 && Math.abs(z - s) < 4) return "hazard"; if (in(x, z, 72, 29, 76, 31)) return "titanium_tile"; if (in(x, z, 72, 28, 76, 32)) return "hazard";
            if (in(x, z, 98, 1, 102, 5)) return in(x, z, 99, 2, 101, 3) ? "hotplate" : "hazard"; { double e = Math.hypot(x - 94, z + 8), g = Math.hypot(x - 93, z - 3); if (e > 2.3 && e < 3.4 || g > 2.3 && g < 3.4 && z < 7) return "inlay_engineering"; } if (in(x, z, 91, -13, 104, 5)) return (x + z) % 2 == 0 ? "rubber" : "titanium_tile";
            if (in(x, z, 64, -12, 68, 4)) return (x + z) % 2 == 0 ? "titanium_tile" : "rubber";
            if (x == 70 && (z < 11 || z > 24) || x == 75 && (z < 11 || z > 24)) return "inlay_engineering"; if (x > 70 && x < 75 && (z < 9 || z > 26)) return Math.floorMod(z, 4) == 0 ? "titanium_tile" : "floor2_engineering";
            if (z == 47 && x > 72 && x < 93) return "hazard"; if (in(x, z, 94, 29, 100, 32)) return "titanium_tile"; if (x > 95 && z > 36) return (x + z) % 2 == 0 ? "floor2_engineering" : "titanium_tile";
            return Math.floorMod(x * 5 + z * 3, 11) == 0 ? "floor2_engineering" : null;
        });
    }
}

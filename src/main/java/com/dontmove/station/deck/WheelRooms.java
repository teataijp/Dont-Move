package com.dontmove.station.deck;

import com.dontmove.core.Room;

/**
 * The twelve departments in canonical wedge coordinates: x to the right, -z outward. Straight wedges span about
 * x -11..11, z -52..-32. Leaning wedges have the promenade arch near (15,-26) and side arches near (11,-42) and (30,-30).
 */
final class WheelRooms {
    private static final int F = Deck.F;
    private WheelRooms() {}

    static void build(Deck d) {
        command(new WheelView(d, Room.COMMAND, "command", "command"));
        comms(new WheelView(d, Room.COMMUNICATIONS, "comms", "office"));
        lab(new WheelView(d, Room.LABORATORY, "lab", "lab"));
        medical(new WheelView(d, Room.MEDICAL, "medical", "medical"));
        engineering(new WheelView(d, Room.ENGINEERING, "engineering", "engineering"));
        reactor(new WheelView(d, Room.REACTOR, "reactor", "engineering"));
        life(new WheelView(d, Room.LIFE_SUPPORT, "life", "engineering"));
        waste(new WheelView(d, Room.WASTE, "waste", "engineering"));
        cargo(new WheelView(d, Room.CARGO, "cargo", "engineering"));
        cafeteria(new WheelView(d, Room.CAFETERIA, "cafeteria", "cafeteria"));
        hydro(new WheelView(d, Room.HYDROPONICS, "hydro", "dressing"));
        lounge(new WheelView(d, Room.LOUNGE, "lounge", "recreation"));
    }

    /** Floor-to-ceiling column with light bars on its lower half. */
    private static void column(WheelView v, int x, int z, String body) {
        v.put(x, F, z, "titanium"); for (int y = 1; y < 5; y++) v.put(x, F + y, z, "strip_" + v.k); v.up(x, F + 5, z, body);
    }
    private static void banners(WheelView v, double... radii) { for (double r : radii) for (int s : new int[]{-1, 1}) v.banner(s, r, 70); }

    /** Waist-high planter with a frosted screen on it: breaks sight lines without closing a route. */
    private static void divider(WheelView v, int x0, int z0, int x1, int z1) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean end = x == x0 && z == z0 || x == x1 && z == z1; v.put(x, z, end ? "titanium_panel" : "panel_" + v.k);
            if (end) { v.put(x, F + 1, z, "strip_" + v.k); v.put(x, F + 2, z, "titanium_slab"); } else { v.put(x, F + 1, z, "partition"); v.put(x, F + 2, z, "partition"); }
        }
    }

    private static void command(WheelView v) {
        v.task("10/rings", -10, -49, "east"); v.area(14, -7, -36);
        v.fill(-3, F, -50, 3, F, -47, "titanium_panel");
        v.row(-3, -46, 3, -46, "titanium_stairs[facing=north]"); v.row(-4, -50, -4, -47, "titanium_stairs[facing=east]"); v.row(4, -50, 4, -47, "titanium_stairs[facing=west]");
        v.put(-4, -46, "titanium_stairs[facing=north]"); v.put(4, -46, "titanium_stairs[facing=north]");
        for (int x = -2; x <= 2; x++) v.set(x, F, -48, "inlay_command");
        v.put(0, F + 1, -49, "throne[facing=north]"); v.put(0, F + 2, -49, "throne_top[facing=north]");
        for (int s : new int[]{-1, 1}) { v.put(2 * s, F + 1, -50, "console_command[facing=south]"); v.prop(2 * s, F + 1.7, -50); }
        for (int x = -7; x <= 7; x++) if (x % 4 != 0) v.put(x, -52, "console_command[facing=south]"); else { v.put(x, -52, "drawers[facing=south]"); if (x == 0) v.prop(x, F + 1, -52); else v.weapon(x, F + 1, -52); }
        // orrery table
        v.disc(0, -37, 1.6, F, F, "titanium_panel"); v.set(0, F, -37, "inlay_command"); v.machine(0, 68, -37, "orrery");
        v.discFloor(0, -37, 3, 3.9, "inlay_command"); v.discFloor(0, -37, 1.6, 3, "floor2_command");
        for (int z = -51; z <= -48; z++) { v.put(11, z, "rack_command[facing=west]"); v.put(11, F + 1, z, z % 2 == 0 ? "rack_command[facing=west]" : "screen_command"); v.put(11, F + 2, z, "titanium_panel"); }
        v.put(11, -52, "locker_low[facing=west]"); v.weapon(11, F + 1, -52);
        v.put(9, -50, "chair[facing=east]"); v.counter(8, -37, 8, -35, "west", 1); v.put(6, -35, "chair[facing=east]");
        v.sofa(4, -32, 7, -32, "north"); v.shelf(-7, F, -32, "north", true); v.shelf(-7, F + 1, -32, "north", false); v.drawers(-6, -32, "north", true); v.pot(-5, -32, "leaves_amber"); v.pot(8, -38, "flower_amber");
        v.shelf(-8, F, -38, "east", false); v.pot(-11, -51, "leaves_green"); v.put(-11, F + 2, -51, "leaves_green");
        for (int s : new int[]{-1, 1}) { column(v, 6 * s, -45, "titanium_rib"); }
        banners(v, 36, 49.5);
        for (int s : new int[]{-1, 1}) for (int y = 0; y < 3; y++) for (int k = 0; k < 3; k++) if (s > 0 || k < 2) v.set(s * 12, F + 2 + y, -50 + k, y == 0 ? "panel_command" : "screen_command");
        v.ceiling(F + 11, (x, z, r, o) -> { double e = Math.hypot(x, z + 38); return e < 2.2 ? "lamp_warm" : e < 4 ? "panel_command" : e < 5 ? "inlay_command" : null; });
        v.floors((x, z, r, o) -> r > 34 && r < 52 && Math.abs(Math.abs(x) - 5) < .5 && z > -45 && z < -34 ? "floor2_command" : Math.abs(r - 45.5) < .5 ? "inlay_command" : null);
    }

    private static void comms(WheelView v) {
        // 3x3 calibration pad, thick divider, reader side
        for (int x = 0; x < 3; x++) for (int z = 0; z < 3; z++) {
            String s = x == 1 && z == 1 ? "pad_centre" : x == 1 ? "pad_arrow[facing=" + (z == 0 ? "north" : "south") + "]" : z == 1 ? "pad_arrow[facing=" + (x == 0 ? "west" : "east") + "]" : "pad_corner[facing=" + (z == 0 ? (x == 0 ? "north" : "east") : x == 0 ? "west" : "south") + "]";
            v.put(20 + x, -34 + z, s);
        }
        v.reserve2(19, -35, 23, -31);
        for (int x = 19; x <= 23; x++) for (int z = -35; z <= -31; z++) if (x == 19 || x == 23 || z == -35 || z == -31) v.floor(x, z, (x + z) % 2 == 0 ? "inlay_comms" : "floor2_comms");
        v.d.tasks.add(v.mark("task/16/pad", 21, F + 1, -33, "south"));
        for (int x = 17; x <= 25; x++) for (int z = -39; z <= -37; z++) {
            boolean edge = x == 17 || x == 25;
            for (int y = 0; y < 7; y++) { if (edge && z == -37 && y > 4) continue; v.put(x, F + y, z, y == 0 ? "titanium" : edge ? (y < 5 ? "strip_comms" : "panel_comms") : y == 6 ? "panel_comms" : z == -39 && y >= 2 && y <= 5 && x > 18 && x < 24 ? "titanium" : x % 4 == 1 && z == -37 ? "strip_comms" : "panel_comms"); }
            if (z == -38 || !edge) v.up(x, F + 7, z, "wall_comms");
        }
        for (int x = 18; x <= 24; x++) v.put(x, F + 6, -40, "neon_comms[facing=north,half=bottom]");
        // The display is as wide as the panel and centred on it, with the reader on the same axis three blocks out.
        v.reserve(19, -44, 23, -40);
        v.d.tasks.add(v.mark("task/16/monitor", 21, F, -40.5, "north")); v.d.tasks.add(v.mark("task/16/reader", 21, F, -43.5, "north"));
        for (int x = 20; x <= 22; x++) for (int z = -44; z <= -43; z++) v.floor(x, z, "floor2_comms");
        v.task("08/dials", 28, -42, "south"); v.task("08/receiver", 33, -38, "west"); v.task("08/screen", 31, -36, "west"); v.area(14, 26, -33);
        // dish on its plinth
        v.fill(15, F, -48, 19, F, -47, "titanium_panel"); v.row(15, -46, 18, -46, "titanium_stairs[facing=north]"); v.fill(16, F, -49, 20, F, -49, "titanium_panel"); v.machine(17, F + 4, -48, "dish"); v.put(17, F + 1, -48, "greeble");
        for (int x = 15; x <= 20; x += 5) v.put(x, F + 1, -49 + (x == 15 ? 1 : 0), "lantern");
        for (int x = 23; x <= 26; x++) { v.put(x, -46, x % 2 == 0 ? "rack_comms[facing=south]" : "drawers[facing=south]"); if (x % 2 == 0) v.put(x, F + 1, -46, "rack_comms[facing=south]"); else if (x == 23) v.weapon(x, F + 1, -46); else v.prop(x, F + 1, -46); }
        v.put(32, -41, "planter_titanium"); v.put(32, F + 1, -41, "leaves_magenta"); v.put(33, -41, "planter_titanium"); v.put(33, F + 1, -41, "leaves_green");
        v.counter(11, -36, 11, -33, "east", 1); v.put(12, F, -34, "chair[facing=west]"); v.shelf(11, F + 1, -36, "east", false);
        v.sofa(20, -27, 23, -27, "north"); v.put(22, F, -29, "table_low"); v.put(21, F, -29, "table_low"); v.prop(21, F + .5, -29); v.put(22, F + 1, -29, "lantern"); v.drawers(25, -28, "west", true); v.pot(26, -29, "leaves_magenta");
        v.shelf(11, F, -32, "east", true); v.pot(11, -31, "leaves_green");
        banners(v, 36, 50); v.machine(28, F + 5, -43, "wave");
        v.floors((x, z, r, o) -> Math.abs(r - 34.5) < .5 || Math.abs(r - 50) < .5 ? "inlay_comms" : (x + 100) % 6 == 0 && r > 44 ? "floor2_comms" : null);
    }

    private static void lab(WheelView v) {
        v.task("01/dispenser", 16, -49, "south"); v.task("01/analyzer", 22, -47, "south"); v.task("01/delivery", 33, -39, "west"); v.task("01/terminal", 28, -44, "south"); v.area(14, 13, -33);
        // specimen garden: a ring of tall violet columns around a lit well
        v.disc(20, -38, 3.2, F, F, "titanium_panel"); v.disc(20, -38, .5, F + 1, F + 1, "inlay_lab"); v.machine(20, F + 4, -38, "samples");
        for (int[] c : new int[][]{{18, -40}, {22, -40}, {18, -36}, {22, -36}}) { v.put(c[0], F + 1, c[1], "tank_cap"); for (int y = 2; y < 6; y++) v.put(c[0], F + y, c[1], "tank_lab"); v.put(c[0], F + 6, c[1], "tank_top"); v.up(c[0], F + 7, c[1], "alu"); }
        v.discFloor(20, -38, 3.3, 4.2, "inlay_lab");
        v.counter(25, -35, 29, -35, "south", 1); v.counter(25, -34, 25, -33, "west", 1); v.put(27, -33, "stool_dark"); v.put(29, -33, "stool_dark"); v.shelf(29, F + 1, -35, "south", false);
        for (int z = -36; z <= -32; z++) v.put(11, z, z % 2 == 0 ? "counter_lab[facing=east]" : "drawers[facing=east]");
        v.weapon(11, F + 1, -35); v.prop(11, F + 1, -34); v.prop(11, F + 1, -36); v.weapon(11, F + 1, -33); v.prop(11, F + 1, -32);
        for (int x = 19; x <= 21; x++) { v.put(x, -48, "locker_low[facing=south]"); v.put(x, F + 1, -48, "locker[facing=south]"); }
        v.put(18, -50, "tank_cap"); for (int y = 1; y < 6; y++) v.put(18, F + y, -50, "tank_lab"); v.put(18, F + 6, -50, "tank_top");
        v.shelf(25, F, -46, "south", true); v.shelf(25, F + 1, -46, "south", false); v.shelf(26, F, -46, "south", false);
        // frosted clean-room screen
        for (int x = 24; x <= 27; x++) for (int y = 0; y < 3; y++) if (x != 26 || y > 2) v.put(x, F + y, -42, x == 27 ? "titanium_rib" : "partition");
        v.pot(31, -41, "leaves_violet"); v.pot(32, -34, "flower_violet"); v.drawers(32, -33, "west", true); v.sofa(20, -27, 23, -27, "north"); v.put(21, -29, "table_low"); v.prop(21, F + .5, -29); v.pot(24, -27, "leaves_violet");
        banners(v, 36, 49); column(v, 15, -46, "ivory_rib");
        v.floors((x, z, r, o) -> Math.hypot(x - 20, z + 38) < 6.4 && Math.hypot(x - 20, z + 38) > 5.4 ? "floor2_lab" : (Math.abs(r - 47.8) < .5) ? "inlay_lab" : null);
        v.ceiling(F + 9, (x, z, r, o) -> { double e = Math.hypot(x - 20, z + 38); return e < 1.5 ? "lamp_cool" : e < 3 ? "panel_lab" : e < 4 ? "inlay_lab" : null; });
    }

    private static void medical(WheelView v) {
        v.task("06/centrifuge", -10, -47, "east"); v.task("06/microscope", -10, -51, "east"); v.task("06/samples", -4, -52, "south"); v.area(14, 5, -36);
        for (int z = -51; z <= -46; z += 2) {
            v.put(11, z, "bed_head[facing=west]"); v.put(10, z, "bed_foot[facing=west]"); v.put(11, F + 2, z, "monitor_medical[facing=west]");
            if (z > -51) for (int x = 10; x <= 11; x++) for (int y = 0; y < 3; y++) v.put(x, F + y, z - 1, y == 0 ? "drawers[facing=west]" : "partition");
        }
        v.put(11, -52, "locker_low[facing=west]"); v.weapon(11, F + 1, -52); v.prop(10, F + 1, -48); v.weapon(10, F + .7, -47);
        // scanner
        v.discFloor(0, -42, 0, 3, "floor2_medical"); v.discFloor(0, -42, 3, 3.9, "inlay_medical");
        v.put(0, -43, "bed_head[facing=south]"); v.put(0, -42, "bed_foot[facing=south]"); v.machine(0, F + 1, -41, "scanner"); v.put(-2, -44, "rack_medical[facing=south]"); v.put(-2, F + 1, -44, "monitor_medical[facing=south]"); v.put(2, -44, "console_medical[facing=south]"); v.prop(0, F + .7, -42);
        divider(v, 4, -41, 4, -39); divider(v, -7, -44, -4, -44);
        // reception
        v.counter(-6, -36, -3, -36, "south", 1); v.counter(-3, -37, -3, -38, "east", 1); v.put(-5, -38, "chair[facing=south]"); v.put(-5, F + 1, -36, "lantern"); v.shelf(-8, F, -38, "east", true); v.shelf(-8, F + 1, -38, "east", false); v.shelf(-8, F, -37, "east", false);
        v.sofa(4, -32, 7, -32, "north"); v.pot(8, -38, "leaves_deep"); v.pot(-7, -32, "flower_white"); v.pot(-6, -32, "leaves_green");
        for (int x : new int[]{-1, 0, 1, 2}) { v.put(x, -52, x == 2 ? "drawers[facing=south]" : "counter_medical[facing=south]"); if (x == 2) v.weapon(x, F + 1, -52); else v.prop(x, F + 1, -52); }
        for (int s : new int[]{-1, 1}) { int x = s < 0 ? -7 : 4; v.put(x, F, -52, "tank_cap"); for (int y = 1; y < 5; y++) v.put(x, F + y, -52, "tank_medical"); v.put(x, F + 5, -52, "tank_top"); }
        for (int x = -11; x <= -9; x++) for (int y = 0; y < 3; y++) v.put(x, F + y, -48, y == 0 ? "wall_medical" : "partition");
        banners(v, 35.5, 50); v.put(-11, -45, "planter_ivory"); v.put(-11, F + 1, -45, "leaves_green"); v.put(12, -45, "planter_ivory"); v.put(12, F + 1, -45, "leaves_green");
        v.floors((x, z, r, o) -> x == 8 && z < -44 && z > -53 ? "inlay_medical" : x == -7 && z < -44 && z > -51 ? "inlay_medical" : null);
    }

    private static void engineering(WheelView v) {
        v.task("03/panel", 11, -36, "east"); v.task("03/terminal", 11, -33, "east"); v.task("12/gauge2", 34, -39, "west"); v.task("13/bench", 19, -37, "south"); v.task("13/blueprint", 23, -37, "south"); v.area(14, 16, -31);
        turbine(v, 17, -46, true); turbine(v, 29, -39, false);
        // overhead pipe spine from the turbines
        for (int x = 14; x <= 27; x++) v.set(x, F + 7, -46 + (x > 22 ? 1 : 0), "pipe_engineering"); v.set(22, F + 7, -45, "pipe_engineering"); 
        for (int y = 0; y < 8; y++) if (v.free(26, F + y, -45)) v.set(26, F + y, -45, "pipe_engineering");
        // arc gap between two coil posts
        for (int x : new int[]{23, 25}) { v.put(x, -46, "greeble"); v.put(x, F + 1, -46, "pipe_alu"); v.put(x, F + 2, -46, "lamp_warm"); }
        v.floor(24, -46, "hazard"); v.floor(24, -45, "hazard"); v.floor(23, -45, "hazard"); v.floor(25, -45, "hazard");
        v.hazard("arc", Hazard.Kind.ARC, new double[]{24, F, -46, 25, F + 2.2, -45}, new double[]{0, .28, .4}, 120, 30, 30, 0, 3);
        v.hazard("exhaust", Hazard.Kind.FAN, new double[]{28, F, -35, 31, F + 3, -30}, new double[]{0, .06, .16}, 200, 30, 60, 40, 0);
        v.hazard("blades", Hazard.Kind.BLADES, new double[]{16, F, -43, 19, F + 3, -42.35}, new double[]{0, .3, .5}, 200, 0, 200, 0, 5);
        divider(v, 15, -39, 15, -36);
        // workshop
        v.counter(20, -33, 25, -33, "south", 1); v.put(21, F + 1, -33, "monitor_engineering[facing=south]"); v.shelf(26, F, -33, "south", true); v.shelf(26, F + 1, -33, "south", false); v.put(22, -31, "stool"); v.put(24, -31, "stool");
        v.shelf(20, F, -27, "north", true); v.shelf(20, F + 1, -27, "north", false); v.shelf(21, F, -27, "north", false); v.drawers(22, -27, "north", true); v.put(23, -27, "crate"); v.prop(23, F + 1, -27); v.put(24, -27, "crate"); v.put(24, F + 1, -27, "crate"); v.weapon(24, F + 2, -27);
        v.put(11, -31, "crate"); v.prop(11, F + 1, -31); v.put(10, -31, "barrel"); 
        v.put(34, -36, "rack_engineering[facing=west]"); v.put(34, F + 1, -36, "rack_engineering[facing=west]"); v.put(33, -35, "locker_low[facing=west]"); v.weapon(33, F + 1, -35); v.put(32, -34, "crate"); v.prop(32, F + 1, -34);
        banners(v, 35.5); 
        v.floors((x, z, r, o) -> (x >= 15 && x <= 19 && z == -42) || (z >= -35 && z <= -31 && (x == 27 || x == 31)) ? "hazard" : z == -40 && x > 13 && x < 26 ? "inlay_engineering" : (x + z & 7) == 0 ? "floor2_engineering" : null);
    }
    /** Round housing five wide lying along z; the rotor itself is a machine at its south mouth. */
    private static void turbine(WheelView v, int cx, int cz, boolean open) {
        for (int z = cz - 3; z <= cz + 3; z++) for (int x = cx - 2; x <= cx + 2; x++) for (int y = 0; y < 5; y++) {
            if (!v.free(x, F + y, z)) continue; boolean corner = Math.abs(x - cx) == 2 && (y == 0 || y == 4), rim = z == cz + 3 || z == cz - 1, in = Math.abs(x - cx) < 2 && y > 0 && y < 4;
            if (z == cz + 3 && in) continue; if (corner && y == 4) { if (z != cz + 3) continue; }
            v.put(x, F + y, z, z == cz + 2 && in ? (x == cx && y == 2 ? "lamp_warm" : "greeble") : rim ? "panel_engineering" : y == 0 ? "titanium" : z % 2 == 0 ? "titanium_panel" : "alu_panel");
        }
        v.machine(cx, F + 2, cz + 3, "turbine");
        for (int x = cx - 1; x <= cx + 1; x++) for (int y = 1; y < 4; y++) if (v.free(x, F + y, cz + 3)) v.set(x, F + y, cz + 3, "barrier");
    }

    private static void reactor(WheelView v) {
        v.task("02/valve1", 15, -48, "south"); v.task("02/valve2", 24, -46, "south"); v.task("02/valve3", 34, -39, "west"); v.task("02/rack", 11, -36, "east"); v.task("02/core", 19, -43, "south"); v.area(14, 13, -31);
        // core column, vane sweep and containment rings
        v.disc(20, -35, 1.6, F, F, "titanium_panel"); for (int x = 19; x <= 21; x++) for (int z = -36; z <= -34; z++) for (int y = 1; y < 16; y++) if (v.free(x, F + y, z)) { boolean mid = x == 20 && z == -35, cor = x != 20 && z != -35; if (cor) { if (y < 3 || y > 12) v.put(x, F + y, z, "titanium_rib"); } else v.put(x, F + y, z, mid ? "reactor_core" : y % 5 == 2 ? "panel_reactor" : "glass_reactor"); }
        v.machine(20, F + 5, -33, "rings");
        v.floors((x, z, r, o) -> { double e = Math.hypot(x - 20, z + 35); return e < 4.4 ? "floor2_reactor" : e < 5.3 ? "hazard" : e > 6.3 && e < 7.2 ? "inlay_reactor" : Math.abs(r - 50) < .5 ? "inlay_reactor" : null; });
        v.hazard("vanes", Hazard.Kind.VANES, new double[]{20.5 - 4.4, F, -34.5 - 4.4, 20.5 + 4.4, F + 2, -34.5 + 4.4}, new double[]{0, .3, .5}, 200, 0, 200, 0, 4);
        for (int[] c : new int[][]{{14, -40}, {15, -41}, {14, -41}, {15, -40}, {16, -41}, {13, -40}, {15, -42}, {16, -42}, {14, -42}}) v.floor(c[0], c[1], "coolant");
        v.put(32, -34, "greeble"); v.put(32, F + 1, -34, "pipe_reactor"); v.put(32, F + 2, -34, "greeble"); v.hazard("steam", Hazard.Kind.STEAM, new double[]{28, F, -34, 32, F + 2.4, -33}, new double[]{-.34, .16, 0}, 160, 30, 34, 60, 2);
        // overlook gallery on the balcony level
        for (int x = 8; x <= 24; x++) for (int z = -37; z <= -22; z++) {
            double r = Math.hypot(x, z), o = v.off(x, z), t = Math.sin(Math.toRadians(o)) * r;
            if (r >= 29.4 && r < 31.6 && Math.abs(t) < 2.6) { v.set(x, F + 6, z, "catwalk"); v.clear(x, F + 7, z, x, F + 10, z); }
            else if (r >= 31.2 && r < 34.9 && Math.abs(o) < 9.5 && v.free(x, F + 6, z)) v.put(x, F + 6, z, "catwalk");
        }
        gallery(v, "rail_metal", F + 7);
        for (int s : new int[]{0, 1}) for (int y = 0; y < 3; y++) { int x = 21 + s, z = -48; v.put(x, F + y, z, y == 0 ? "titanium_panel" : "rack_reactor[facing=south]"); }
        for (int[] c : new int[][]{{18, -49}, {29, -44}, {28, -44}}) { v.put(c[0], c[1], "tank_cap"); for (int y = 1; y < 6; y++) v.put(c[0], F + y, c[1], "tank_reactor"); v.put(c[0], F + 6, c[1], "tank_top"); v.up(c[0], F + 7, c[1], "pipe_reactor"); }
        v.counter(23, -28, 26, -28, "north", 2); v.shelf(27, F, -29, "north", true); v.shelf(27, F + 1, -29, "north", false); v.drawers(22, -27, "north", true); v.put(11, -33, "crate"); v.weapon(11, F + 1, -33); v.put(11, -32, "barrel"); v.put(33, -36, "console_reactor[facing=west]"); v.put(34, -36, "greeble"); v.prop(23, F + 1, -28.2); v.shelf(31, F, -42, "south", true); v.shelf(32, F, -41, "south", false);
        banners(v, 35.5, 50);
        v.ceiling(F + 16, (x, z, r, o) -> { double e = Math.hypot(x - 20, z + 35); return e < 1.8 ? "reactor_core" : e < 3.4 ? "titanium_panel" : e < 4.4 ? "inlay_reactor" : null; });
    }
    /** Rails along every open edge of a platform whose surface is one below y. */
    private static void gallery(WheelView v, String rail, int y) {
        for (int x = 4; x <= 34; x++) for (int z = -46; z <= -18; z++) {
            Spec b = v.get(x, y - 1, z); double r = Math.hypot(x, z); if (r < 31.2 || b == null || b.def == null || !b.def.id.startsWith("catwalk") || !v.free(x, y, z)) continue;
            boolean edge = false; for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) edge |= v.free(x + i, y - 1, z + j) && v.free(x + i, y, z + j) && Math.hypot(x + i, z + j) > 31.4;
            if (edge) v.put(x, y, z, rail);
        }
    }

    private static void life(WheelView v) {
        v.task("11/charger1", -10, -47, "east"); v.task("11/charger2", -10, -51, "east"); v.task("11/rack", -5, -52, "south"); v.task("11/socket1", -7, -35, "east"); v.task("11/socket2", 6, -35, "west"); v.task("11/socket3", -1, -44, "north");
        v.task("12/reader", -1, -39, "south"); v.task("12/gauge1", 6, -52, "south"); v.area(14, 7, -40);
        // two great water columns with the vent between them
        for (double[] c : new double[][]{{3, -49, 1.9}, {11, -49, 1.9}}) for (int x = (int) c[0] - 2; x <= c[0] + 2; x++) for (int z = -51; z <= -47; z++) {
            double e = Math.hypot(x - c[0], z - c[1]); if (e > 2.3 || x > 11) continue; boolean shell = e > 1.3;
            for (int y = 0; y < 8; y++) if (v.free(x, F + y, z)) v.put(x, F + y, z, y == 0 || y == 7 ? "titanium_panel" : y == 1 || y == 6 ? "panel_life" : shell ? "glass_life" : "water_block");
        }
        // central pump and its overhead distribution cross
        for (int x = -2; x <= 2; x++) for (int z = -42; z <= -40; z++) for (int y = 0; y < 4; y++) { boolean core = x == 0 && z == -41; if (y == 3 && !core) continue; v.put(x, F + y, z, core ? "strip_life" : y == 2 ? (Math.abs(x) == 2 ? "titanium" : "panel_life") : (x + z + y) % 3 == 0 ? "greeble" : "titanium_panel"); }
        for (int x = -1; x <= 1; x++) for (int y = 1; y < 3; y++) { v.set(x, F + y, -40, y == 1 ? "titanium_panel" : "screen_life"); v.set(x, F + y, -42, y == 1 ? "titanium_panel" : "screen_life"); }
        for (int y = 4; y < 8; y++) v.set(0, F + y, -41, "pipe_life"); for (int x = -9; x <= 9; x++) v.set(x, F + 7, -41, "pipe_life"); for (int s : new int[]{-9, 9}) for (int y = 8; y < 10; y++) v.set(s, F + y, -41, "pipe_life");
        for (int z = -39; z >= -45; z -= 2) if (z != -41) v.set(0, F + 7, z, "pipe_alu");
        v.put(-3, -41, "greeble"); v.floor(-4, -41, "hazard"); v.floor(-7, -41, "hazard"); v.hazard("burst", Hazard.Kind.WATER, new double[]{-8, F, -41, -3, F + 2.2, -40}, new double[]{-.3, .1, 0}, 160, 24, 40, 0, 1);
        divider(v, 5, -38, 5, -36); divider(v, -10, -39, -7, -39);
        // living filter wall
        for (int x = -2; x <= 0; x++) for (int y = 0; y < 4; y++) v.put(x, F + y, -52, y == 0 ? "planter_titanium" : (x + y) % 2 == 0 ? "leaves_deep" : "leaves_green");
        v.sofa(-7, -32, -5, -32, "north"); v.shelf(5, F, -32, "north", true); v.shelf(6, F, -32, "north", false); v.shelf(5, F + 1, -32, "north", false); v.drawers(7, -32, "north", true); v.pot(-8, -38, "leaves_deep"); v.pot(8, -37, "leaves_deep");
        v.put(-11, -45, "crate"); v.prop(-11, F + 1, -45); v.counter(9, -46, 11, -46, "south", 1); v.put(-11, -52, "locker_low[facing=east]"); v.weapon(-11, F + 1, -52); v.put(9, -52, "crate"); v.weapon(9, F + 1, -52); v.put(10, -52, "barrel");
        banners(v, 36, 50.5);
        v.floors((x, z, r, o) -> Math.abs(x) == 4 && z < -36 && z > -46 && z != -41 ? "inlay_life" : z == -45 && Math.abs(x) < 4 ? "inlay_life" : null);
    }

    private static void waste(WheelView v) {
        v.task("09/bin1", 23, -38, "south"); v.task("09/bin2", 26, -38, "south"); v.task("09/bin3", 29, -38, "south"); v.task("09/lever", 34, -39, "west"); v.task("09/intake", 11, -36, "east"); v.area(14, 18, -32);
        for (int z = -45; z <= -44; z++) {
            for (int x = 15; x <= 26; x++) v.put(x, z, "conveyor[facing=east]");
            v.put(14, F, z, "greeble"); v.put(14, F + 1, z, "hazard"); v.put(14, F + 2, z, "greeble");
        }
        divider(v, 16, -37, 19, -37); divider(v, 21, -31, 21, -29);
        // crusher portal
        for (int x : new int[]{20, 24}) for (int y = 0; y < 7; y++) { v.put(x, F + y, -46, y % 3 == 1 ? "hazard" : "titanium_panel"); v.put(x, F + y, -43, y % 3 == 1 ? "hazard" : "titanium_panel"); }
        for (int x = 20; x <= 24; x++) for (int z = -46; z <= -43; z++) { v.put(x, F + 7, z, z == -43 || z == -46 ? "panel_waste" : "greeble"); }
        for (int x = 21; x <= 23; x++) for (int y = 5; y < 7; y++) { v.put(x, F + y, -43, "panel_waste"); v.put(x, F + y, -46, "panel_waste"); }
        v.machine(22, F + 6, -44, "crusher"); v.hazard("crusher", Hazard.Kind.CRUSHER, new double[]{21, F + .8, -45, 24, F + 3, -43}, new double[]{0, .1, .45}, 140, 40, 46, 0, 24);
        // incinerator: open west mouth, flues above
        for (int x = 27; x <= 29; x++) for (int z = -46; z <= -43; z++) for (int y = 0; y < 5; y++) if (v.free(x, F + y, z)) { boolean in = z > -46 && z < -43 && y < 3 && x < 29; if (in) { if (y == 0) v.put(x, F, z, "hotplate"); } else v.put(x, F + y, z, y == 4 ? "panel_waste" : y == 3 ? "hazard" : "titanium_panel"); }
        v.up(28, F + 5, -44, "pipe_waste"); v.machine(28, F + 1, -44, "fire"); v.hazard("incinerator", Hazard.Kind.INCINERATOR, new double[]{27, F, -45, 29, F + 3, -43}, new double[]{-.5, .2, 0}, 160, 40, 60, 70, 7);
        for (int[] c : new int[][]{{16, -49}, {18, -49}, {20, -49}}) { v.put(c[0], c[1], "tank_cap"); for (int y = 1; y < 5; y++) v.put(c[0], F + y, c[1], "tank_waste"); v.put(c[0], F + 5, c[1], "tank_top"); v.up(c[0], F + 6, c[1], "pipe_waste"); }
        v.put(23, -48, "crate"); v.weapon(23, F + 1, -48); v.put(22, -48, "crate"); v.put(22, F + 1, -48, "barrel");
        v.put(11, -33, "barrel"); v.put(11, -32, "barrel"); v.put(11, F + 1, -32, "crate"); v.prop(11, F + 2, -32); v.put(12, -32, "crate"); v.weapon(12, F + 1, -32); v.shelf(20, F, -27, "north", true); v.shelf(21, F, -27, "north", false); v.shelf(20, F + 1, -27, "north", false); v.drawers(22, -27, "north", true); v.put(24, -28, "barrel"); v.put(25, -28, "barrel"); v.put(25, F + 1, -28, "crate"); v.prop(24, F + 1, -28);
        v.counter(23, -34, 27, -34, "south", 2); v.put(25, F + 1, -34, "monitor_waste[facing=south]"); v.put(33, -36, "crate"); v.weapon(33, F + 1, -36); v.put(33, -35, "rack_waste[facing=west]"); v.put(33, F + 1, -35, "rack_waste[facing=west]"); v.put(32, -41, "barrel"); v.put(33, -41, "crate"); v.prop(33, F + 1, -41);
        banners(v, 35.5);
        for (int x = 13; x <= 32; x++) if (v.free(x, F + 8, -40)) v.set(x, F + 8, -40, "pipe_waste");
        v.floors((x, z, r, o) -> (z == -43 || z == -46) && x >= 15 && x <= 26 ? "hazard" : z == -41 && x > 20 && x < 32 ? "inlay_waste" : (x * 3 + z & 7) == 0 ? "floor2_waste" : null);
    }

    private static void cargo(WheelView v) {
        v.task("05/pad1", 15, -48, "south"); v.task("05/pad2", 25, -46, "south"); v.task("05/pad3", 32, -41, "south"); v.task("05/manifest", 11, -36, "east"); v.task("05/parcels", 11, -33, "east"); v.area(14, 17, -31);
        // stack beside the crane's outer stop, with a crate stair up to the ride
        v.container(28, F, -37, 30, -36, "yellow", "west"); v.container(28, F + 2, -37, 30, -36, "teal", "east"); v.fill(28, F + 4, -37, 30, F + 4, -37, "crate");
        v.put(28, -35, "crate"); v.put(29, -35, "crate"); v.put(29, F + 1, -35, "crate"); v.put(30, -35, "crate"); v.put(30, F + 1, -35, "crate"); v.put(30, F + 2, -35, "crate");
        v.weapon(28, F + 4, -36); v.prop(29, F + 2, -35); v.prop(28, F + 1, -35);
        v.container(17, F, -47, 19, -46, "rust", "south"); v.container(17, F + 2, -47, 18, -46, "white", "south");
        v.container(16, F, -40, 18, -39, "white", "west"); v.container(23, F, -39, 24, -38, "yellow", "south"); v.put(25, -38, "crate"); v.prop(25, F + 1, -38); v.put(15, -39, "crate"); v.prop(15, F + 1, -39);
        v.weapon(19, F + 2, -46); v.put(20, -46, "crate"); v.prop(16, F + 2, -39); v.weapon(24, F + 2, -39);
        // gallery loading jetty
        for (int x = 8; x <= 24; x++) for (int z = -37; z <= -22; z++) {
            double r = Math.hypot(x, z), o = v.off(x, z), t = Math.sin(Math.toRadians(o)) * r;
            if (r >= 29.4 && r < 31.6 && Math.abs(t) < 2.6) { v.set(x, F + 6, z, "catwalk"); v.clear(x, F + 7, z, x, F + 10, z); }
            else if (r >= 31.2 && r < 34.6 && Math.abs(o) < 9 && v.free(x, F + 6, z)) v.put(x, F + 6, z, "catwalk");
        }
        for (int x = 15; x <= 17; x++) for (int z = -34; z <= -30; z++) if (v.free(x, F + 6, z)) v.put(x, F + 6, z, "catwalk");
        gallery(v, "rail_metal", F + 7); v.clear(16, F + 7, -34, 16, F + 7, -34);
        // crane rails; the trolley and load are an entity following Crane.pos
        for (int x = 12; x <= 28; x++) for (int z : new int[]{-37, -34}) if (v.free(x, F + 12, z)) v.put(x, F + 12, z, x % 4 == 0 ? "hazard" : "titanium_rib[axis=x]");
        v.shelf(20, F, -27, "north", true); v.shelf(20, F + 1, -27, "north", false); v.shelf(21, F, -27, "north", false); v.drawers(22, -27, "north", true); v.put(24, -28, "crate"); v.put(25, -28, "crate"); v.put(25, F + 1, -28, "crate"); v.weapon(24, F + 1, -28);
        v.put(33, -36, "rack_cargo[facing=west]"); v.put(33, F + 1, -36, "rack_cargo[facing=west]"); v.put(33, -35, "locker_low[facing=west]"); v.weapon(33, F + 1, -35); v.counter(21, -31, 24, -31, "south", 1); v.put(22, -29, "stool");
        v.put(28, -44, "crate"); v.put(29, -44, "crate"); v.put(29, F + 1, -44, "crate"); v.prop(28, F + 1, -44); banners(v, 35.5, 50);
        v.floors((x, z, r, o) -> (z == -34 || z == -38) && x >= 14 && x <= 27 ? "hazard" : x == 21 && z > -41 && z < -30 ? "inlay_cargo" : (x + z & 7) == 0 ? "floor2_cargo" : null);
    }

    private static void cafeteria(WheelView v) {
        v.task("04/stove", 10, -48, "west"); v.task("04/prep", 10, -51, "west"); v.task("04/serve", 5, -49, "west"); v.task("04/order", 0, -52, "south"); v.area(14, -1, -36);
        // kitchen line under a steel hood
        for (int x = 4; x <= 7; x++) { v.put(x, -52, x == 5 || x == 6 ? "stove[facing=south]" : x == 4 ? "counter_cafeteria[facing=south]" : "sink[facing=south]"); for (int y = 3; y < 5; y++) v.put(x, F + y, -52, y == 3 ? "alu" : "alu_panel"); }
        v.prop(4, F + 1, -52); v.hazard("stove", Hazard.Kind.HEAT, new double[]{5, F + .9, -52, 7, F + 1.6, -51}, new double[]{0, .2, .25}, 160, 40, 80, 0, 2);
        v.floor(5, -51, "hotplate"); v.hazard("spill", Hazard.Kind.HEAT, new double[]{5, F, -51, 6, F + .4, -50}, new double[]{0, .15, .2}, 140, 30, 60, 50, 1);
        for (int z = -47; z <= -45; z++) v.put(5, z, "counter_cafeteria[facing=west]"); v.put(6, -45, "counter_cafeteria[facing=south]"); v.put(7, -45, "counter_cafeteria[facing=south]"); v.prop(5, F + 1, -46); v.prop(5, F + 1, -45); v.prop(6, F + 1, -45); v.weapon(7, F + 1, -45); v.put(5, F + 1, -47, "lantern");
        for (int y = 0; y < 2; y++) v.put(11, F + y, -46, "fridge[facing=west]"); v.put(12, -45, "crate"); v.shelf(11, F, -45, "south", true);
        // booths along the window
        for (int x : new int[]{-11, -8}) { v.row(x, -52, x + 1, -52, "booth[facing=south]"); v.table(x, -50, "table_wood"); v.table(x + 1, -50, "table_wood"); v.row(x, -48, x + 1, -48, "booth[facing=north]"); v.pendant(x, F + 5, -50); }
        v.row(-11, -46, -10, -46, "planter_wood"); for (int x = -11; x <= -10; x++) { v.put(x, F + 1, -46, "partition"); v.put(x, F + 2, -46, "partition"); }
        // dining tables
        for (int[] t : new int[][]{{-4, -42}, {0, -45}, {2, -40}, {-6, -40}}) { v.table(t[0], t[1], "table_wood"); v.put(t[0] - 1, t[1], "chair[facing=east]"); v.put(t[0] + 1, t[1], "chair[facing=west]"); }
        v.pendant(-4, F + 6, -42); v.pendant(2, F + 6, -40); v.pendant(0, F + 6, -36);
        // bar
        v.counter(4, -37, 4, -34, "west", 1); v.put(5, -37, "counter_cafeteria[facing=north]"); for (int z = -38; z <= -35; z++) { v.put(8, z, "bottle_shelf[facing=west]"); v.put(8, F + 1, z, "bottle_shelf[facing=west]"); if (z % 2 != 0) v.put(3, z + 1, "stool"); } v.put(4, F + 1, -35, "lantern"); v.weapon(5, F + 1, -37); v.drawers(7, -33, "north", true);
        for (int z = -38; z <= -35; z++) v.put(8, F + 2, z, "neon_cafeteria[facing=west,half=bottom]");
        // arcade corner
        int i = 0; for (int z = -37; z <= -34; z++, i++) { if (i == 2) continue; String c = i % 2 == 0 ? "pink" : "lime"; int x = z < -34 ? -8 : -7; v.put(x, z, "arcade_" + c + "_low[facing=east]"); v.put(x, F + 1, z, "arcade_" + c + "[facing=east]"); }
        v.put(-7, -32, "arcade_lime_low[facing=north]"); v.put(-7, F + 1, -32, "arcade_lime[facing=north]"); v.put(-6, -32, "arcade_pink_low[facing=north]"); v.put(-6, F + 1, -32, "arcade_pink[facing=north]"); v.put(-6, -36, "stool"); v.drawers(-5, -32, "north", true); v.prop(-5.2, F + 1, -32);
        v.floors((x, z, r, o) -> x < -4 && z > -39 && z < -31 ? ((x + z & 1) == 0 ? "floor2_lounge" : "floor2_cafeteria") : x > 4 && z < -44 && z > -53 ? ((x + z & 1) == 0 ? "ivory_tile" : "titanium_tile") : z == -43 && Math.abs(x) < 9 && x % 3 != 0 ? "inlay_cafeteria" : null);
        banners(v, 50.5); for (int s : new int[]{-1, 1}) v.onWall(s, 36.5, F + 5, "sconce");
        for (int z = -51; z <= -34; z += 4) for (int x = -9; x <= 9; x++) if (v.free(x, F + 8, z)) v.set(x, F + 8, z, "wood");
    }

    private static void hydro(WheelView v) {
        v.task("07/tray1", 16, -48, "south"); v.task("07/tray2", 21, -47, "south"); v.task("07/tray3", 26, -45, "south"); v.task("07/cards", 33, -39, "west"); v.task("07/harvest", 11, -36, "east"); v.area(14, 14, -31);
        v.tree(20, -37, "leaves_green", 5, 2); v.tree(27, -34, "leaves_magenta", 3, 1);
        // stream with a stepping bridge
        for (int x = 14; x <= 31; x++) { int z = -42; if (x >= 21 && x <= 22 || x >= 26 && x <= 28 || x == 14) continue; v.floor(x, z, "water_block"); }
        for (int[] b : new int[][]{{14, -46}, {24, -46}, {29, -44}, {31, -42}, {19, -49}}) { v.put(b[0], b[1], "planter_ivory"); v.put(b[0], F + 1, b[1], "leaves_deep"); if (b[0] != 14) v.put(b[0], F + 2, b[1], "leaves_green"); }
        for (int x = 20; x <= 24; x++) { v.put(x, -29, "planter_ivory"); v.put(x, F + 1, -29, "crop"); }
        for (int x = 20; x <= 24; x += 2) { v.set(x, F + 7, -29, "vine"); }
        v.row(16, -33, 18, -33, "bench[facing=south]"); v.counter(32, -36, 32, -34, "west", 1); v.shelf(32, F, -33, "west", true); v.shelf(32, F + 1, -33, "west", false); v.drawers(25, -28, "west", true); v.shelf(20, F, -27, "north", true); v.shelf(21, F, -27, "north", false); v.drawers(22, -27, "north", false);
        v.put(11, -38, "planter_ivory"); v.put(11, F + 1, -38, "leaves_deep"); v.put(11, -33, "counter_hydro[facing=east]"); v.put(11, -32, "counter_hydro[facing=east]"); v.weapon(11, F + 1, -33); v.prop(11, F + 1, -32); v.put(34, -36, "rack_hydro[facing=west]"); v.weapon(34, F + 1, -36);
        // irrigation arm sweeps the bed lane
        v.put(24, -38, "greeble"); v.put(24, F + 1, -38, "pipe_hydro"); v.put(24, F + 2, -38, "greeble"); v.hazard("irrigation", Hazard.Kind.WATER, new double[]{24, F, -37, 25, F + 2.2, -32}, new double[]{0, .06, .2}, 180, 30, 40, 0, 0);
        v.floor(24, -37, "hazard"); v.floor(24, -33, "hazard");
        // hanging gardens and moss underfoot
        v.floors((x, z, r, o) -> { double e = Math.hypot(x - 20, z + 37); return e > 2.2 && e < 3.3 || Math.hypot(x - 27, z + 34) < 2.1 ? "moss" : Math.abs(r - 34) < .5 ? "inlay_hydro" : null; });
        v.ceiling(F + 11, (x, z, r, o) -> r > 34.5 && r < 51 && Math.abs(o) < 11 ? (Math.floorMod(x, 4) == 0 || Math.floorMod(z, 4) == 0 ? "alu" : "glass_clear") : null);
        for (int i = 0; i < 46; i++) {
            int x = 12 + v.rnd.nextInt(22), z = -49 + v.rnd.nextInt(21), top = F + 10; if (v.get(x, F, z) != null && v.get(x, F, z).opaque()) continue;
            while (top > F + 5 && !(v.free(x, top, z) && v.get(x, top + 1, z) != null && v.get(x, top + 1, z).opaque())) top--;
            int n = 1 + v.rnd.nextInt(3); if (top > F + 6 && Math.hypot(x, z) < 52) for (int k = 0; k < n; k++) if (v.free(x, top - k, z)) v.set(x, top - k, z, k == n - 1 ? "vine_low" : "vine");
        }
        banners(v, 35.5);
    }

    private static void lounge(WheelView v) {
        v.task("15/filter", 18, -46, "south"); v.task("15/temperature", 29, -43, "south"); v.task("15/feeder", 15, -49, "south"); v.task("15/card", 34, -39, "west"); v.area(14, 14, -34);
        // aquarium
        for (int x = 20; x <= 28; x++) for (int z = -46; z <= -44; z++) for (int y = 0; y < 6; y++) {
            if (!v.free(x, F + y, z)) continue; boolean rim = x == 20 || x == 28 || z == -44 || z == -46; if (y > 0 && x == 28 && z == -44) { v.put(x, F + y, z, "titanium"); continue; }
            v.put(x, F + y, z, y == 0 ? "titanium_panel" : y == 5 ? (rim ? "strip_lounge[axis=x]" : "titanium_panel") : z == -46 ? "panel_lounge" : rim ? "glass_clear" : y == 1 && x % 3 == 0 ? "leaves_magenta" : y == 1 && x % 3 == 1 ? "moss" : "water_block");
        }
        v.machine(24, F + 5, -43, "aquarium");
        for (int[] c : new int[][]{{20, -42}, {28, -40}}) { v.put(c[0], c[1], "stool_dark"); }
        v.row(21, -41, 21, -39, "sofa_lounge[facing=east]"); v.row(27, -40, 27, -39, "sofa_lounge[facing=west]"); 
        // silent dance floor and booth
        for (int x = 18; x <= 23; x++) for (int z = -36; z <= -31; z++) v.floor(x, z, "dance_floor");
        v.put(25, -34, "console_lounge[facing=west]"); v.put(25, -33, "console_lounge[facing=west]"); v.put(25, -35, "titanium_panel"); v.put(25, F + 1, -35, "lamp_cool"); v.put(25, -32, "titanium_panel"); v.put(25, F + 1, -32, "lamp_cool"); v.weapon(25, F + .72, -33); v.machine(20, F + 6, -34, "disco");
        v.sofa(29, -36, 29, -33, "east"); v.put(31, -35, "table_low"); v.put(31, -34, "table_low"); v.put(31, F + 1, -34, "lantern"); v.prop(31, F + .5, -35); v.rug(30, -36, 32, -33);
        for (int z = -36; z <= -34; z++) { v.put(11, z, "bookcase[facing=east]"); v.put(11, F + 1, z, "bookcase[facing=east]"); v.prop(11, F + 2, z); }
        v.shelf(11, F, -33, "east", true); v.shelf(11, F + 1, -33, "east", false); v.drawers(11, -32, "east", true); v.table(15, -38, "table_wood"); v.table(16, -38, "table_wood"); v.put(14, -38, "chair[facing=east]"); v.put(17, -38, "chair[facing=west]"); v.pendant(16, F + 6, -38);
        v.sofa(20, -27, 23, -27, "north"); v.pot(24, -27, "leaves_violet"); v.put(22, -29, "table_low"); v.prop(22, F + .5, -29); v.drawers(26, -29, "west", true); v.pot(32, -41, "leaves_magenta"); v.put(33, -35, "rack_lounge[facing=west]"); v.weapon(33, F + 1, -35); v.pot(17, -49, "leaves_violet"); v.counter(33, -41, 33, -41, "south", 1);
        banners(v, 35.5, 49.5);
        v.floors((x, z, r, o) -> (x == 17 || x == 24) && z >= -37 && z <= -30 || (z == -37 || z == -30) && x >= 17 && x <= 24 ? "inlay_lounge" : Math.abs(r - 50) < .5 ? "inlay_lounge" : null);
    }
}

package com.dontmove.station.deck;

import com.dontmove.core.Room;

/** Medical, the Laboratory and Life Support. */
final class Wards {
    private static final int F = View.F, UP = View.UP;
    private Wards() {}
    static void build(Deck d) { medical(new View(d, Room.MEDICAL, "medical")); lab(new View(d, Room.LABORATORY, "lab")); life(new View(d, Room.LIFE_SUPPORT, "engineering")); }

    // ---- shared pieces
    /** Glazed wall on a plinth: base course, panes, a lit head rail. Cells already standing are kept, so runs can meet. */
    private static void glazing(View v, int x0, int z0, int x1, int z1, int h, String base, String pane, String head) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) for (int y = 0; y < h; y++) if (v.free(x, F + y, z)) v.set(x, F + y, z, y == 0 ? base : y == h - 1 ? head : pane);
    }
    private static void post(View v, int x, int z, int h, boolean lit) { for (int y = 0; y < h; y++) v.set(x, F + y, z, y == 0 ? "titanium" : y == h - 1 ? "panel_" + v.k : lit ? "strip_" + v.k : "ivory_rib"); }
    interface Face { String at(int along, int y); }
    /** Refinishes the plain parts of the walls around a room. along counts in modules of six, 0 being the piers with the light bars. */
    private static void skin(View v, Face f) {
        v.cells((x, z) -> {
            for (String s : Defs.DIRS) {
                int X = x + View.dx(s), Z = z + View.dz(s); if (Frame.zone(X, Z) != null) continue; int a = Math.floorMod(View.dx(s) != 0 ? Z : X, 6);
                for (int y = F + 1; y < Frame.ceil(Frame.zone(x, z)) - 1; y++) { Spec b = v.get(X, y, Z); if (b != null && b.def != null && b.def.id.equals("wall_" + v.k)) { String n = f.at(a, y - F); if (n != null) v.set(X, y, Z, n); } }
            }
            return null;
        });
    }
    /** Builds something into the side of a stair where there is a block to replace. */
    private static void inset(View v, int x, int y, int z, String s) { Spec b = v.get(x, F + y, z); if (b == null || !b.opaque()) v.bad(s, x, F + y, z, "nothing to build into"); v.set(x, F + y, z, s); }
    /** Cable tray along the flank of a duct, wherever there is air. */
    private static void tray(View v, int x0, int z0, int x1, int z1, int y, String s) { for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) if (v.free(x, y, z) && Frame.zone(x, z) != null) v.set(x, y, z, s); }
    /** Cuts a doorway three high through something drawn before. */
    private static void gate(View v, int x0, int z0, int x1, int z1) { v.clear(x0, F, z0, x1, F + 2, z1); for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) { v.floor(x, z, "inlay_" + v.k); v.d.reserved.add(Deck.key(x, 0, z)); } }
    /** Liquid column between a floor cap and a lid; the rest of the way up is a service pipe. */
    private static void vat(View v, int x, int z, int h, String stem) { v.put(x, F, z, "tank_cap"); for (int y = 1; y < h; y++) v.put(x, F + y, z, "tank_" + v.k); v.put(x, F + h, z, "tank_top"); if (stem != null) v.up(x, F + h + 1, z, stem); }
    private static void bank(View v, int x, int z, String facing, int h) { for (int y = 0; y < h; y++) v.put(x, F + y, z, y == 0 ? "locker_low[facing=" + facing + "]" : "locker[facing=" + facing + "]"); }
    private static void planter(View v, int x, int z, String plant) { v.put(x, z, "planter_ivory"); if (plant != null) v.put(x, F + 1, z, plant); }
    /** Lights set into a walkway: they serve the deck above and the space below. */
    private static void downlight(View v, int... xz) { for (int i = 0; i < xz.length; i += 2) v.set(xz[i], UP - 1, xz[i + 1], "lamp_cool"); }
    private static String at(String b, String f) { return b + "[facing=" + f + "]"; }

    // ================================================================ Medical, x 17..34, z -19..5
    private static void medical(View v) {
        // observation deck: records mezzanine in the corner, bridge along the open top of the theatre, stairs into the ward
        v.walkway(17, -19, 20, -9, "ivory_tile"); v.walkway(21, -12, 28, -9, "ivory_tile");
        for (int x = 21; x <= 28; x++) { v.set(x, UP - 1, -12, "panel_medical"); v.set(x, UP - 1, -9, "panel_medical"); } for (int z = -19; z <= -13; z++) v.set(20, UP - 1, z, "panel_medical");
        downlight(v, 18, -17, 18, -14, 19, -11, 23, -11, 26, -10);
        v.flight(27, -8, "south", 2, "ivory", "wall_medical");
        // operating theatre
        glazing(v, 21, -19, 21, -13, 5, "wall_medical", "glass_clear", "panel_medical"); glazing(v, 21, -13, 28, -13, 5, "wall_medical", "glass_clear", "panel_medical"); glazing(v, 28, -19, 28, -13, 5, "wall_medical", "glass_clear", "panel_medical");
        post(v, 21, -13, 5, false); post(v, 28, -13, 5, true); post(v, 24, -13, 5, false); gate(v, 22, -13, 23, -13); gate(v, 28, -18, 28, -17);
        v.put(25, -17, at("bed_head", "south")); v.put(25, -16, at("bed_foot", "south")); v.machine(25, F + 7, -16, "surgeon");
        // reception backdrop with the cross
        for (int z = -3; z <= 1; z++) for (int y = 0; y < 6; y++) { boolean cross = y == 3 && Math.abs(z + 1) < 2 || z == -1 && y > 1 && y < 5; v.put(23, F + y, z, y == 0 ? "titanium" : cross ? z == -1 ? "strip_medical" : "strip_medical[axis=z]" : y == 5 ? "panel_medical" : "ivory_panel"); }
        // quarantine cell
        glazing(v, 21, 1, 26, 1, 5, "hazard", "glass_medical", "panel_medical"); glazing(v, 21, 1, 21, 5, 5, "hazard", "glass_medical", "panel_medical"); glazing(v, 26, 1, 26, 5, 5, "hazard", "glass_medical", "panel_medical");
        post(v, 21, 1, 5, false); post(v, 26, 1, 5, true); gate(v, 21, 2, 21, 3); gate(v, 26, 2, 26, 3);
        for (int x = 22; x <= 25; x++) for (int z = 2; z <= 5; z++) v.put(x, F + 4, z, (x + z) % 3 == 0 ? "lamp_cool" : "glass_frost");

        v.task("06/centrifuge", 17, -18, "east"); v.task("06/microscope", 17, -15, "east"); v.task("06/samples", 22, 4, "north"); v.area(14, 31, -10);

        // theatre fittings
        v.put(22, -19, at("rack_medical", "south")); v.put(22, F + 1, -19, at("monitor_medical", "south")); v.counter(23, -19, 26, -19, "south", 1); v.weapon(26, F + 1, -19); v.put(27, -19, at("sink", "south"));
        for (int x = 23; x <= 26; x++) v.put(x, F + 2, -19, at("monitor_medical", "south")); v.put(23, -16, at("console_medical", "east")); v.put(27, -15, at("drawers", "west")); v.prop(27, F + 1, -15); v.put(27, -14, at("rack_medical", "west")); v.put(27, F + 1, -14, "tank_medical");
        // pathology bench under the mezzanine
        v.put(17, -19, at("fridge", "south")); v.put(17, F + 1, -19, at("fridge", "south")); v.put(18, -19, at("rack_medical", "south")); v.shelf(18, F + 1, -19, "south", true); v.put(19, -19, at("counter_medical", "south")); v.prop(19, F + 1, -19); v.put(20, -19, at("sink", "south"));
        v.put(17, -16, at("counter_medical", "east")); v.prop(17, F + 1, -16); v.put(18, -16, at("counter_medical", "east")); v.weapon(18, F + 1, -16); v.shelf(17, F + 2, -16, "east", false);
        for (int z : new int[]{-18, -17, -15, -14}) v.put(17, F + 3, z, at(z % 2 == 0 ? "monitor_medical" : "shelf", "east"));
        v.put(17, -13, at("drawers", "east")); v.prop(17, F + 1, -13); v.put(17, F + 2, -13, at("monitor_medical", "east"));
        // scanner bay
        v.put(23, -7, at("bed_head", "south")); v.put(23, -6, at("bed_foot", "south")); v.machine(23, F + 1, -5, "scanner"); v.prop(23, F + .7, -6);
        v.put(21, -8, at("rack_medical", "south")); v.put(21, F + 1, -8, at("monitor_medical", "south")); v.put(25, -8, at("console_medical", "south")); v.put(26, -8, at("rack_medical", "west")); v.put(26, F + 1, -8, at("rack_medical", "west"));
        v.divider(20, -8, 20, -6); v.put(26, -6, at("drawers", "west")); v.weapon(26, F + 1, -6); v.shelf(26, F, -7, "west", false);
        // reception
        v.counter(21, -2, 21, 0, "west", 1); v.put(22, -1, at("chair", "west")); v.put(21, F + 1, 0, "lantern"); v.put(22, 0, at("drawers", "west")); v.weapon(22, F + 1, 0); for (int z = -2; z <= 0; z += 2) v.put(22, F + 2, z, at("monitor_medical", "west"));
        // waiting corner
        v.sofa(17, 5, 19, 5, "north"); v.put(18, 3, "table_low"); v.prop(18, F + .5, 3); v.pot(20, 5, "leaves_deep"); v.put(17, 3, at("chair", "east")); v.put(17, F + 2, 3, at("monitor_medical", "east"));
        // quarantine: one pod in use
        v.put(25, 5, "tank_cap"); for (int y = 1; y < 4; y++) v.put(25, F + y, 5, "tank_medical"); v.put(24, 5, at("console_medical", "north")); v.put(25, 4, at("rack_medical", "north")); v.prop(25, F + 1, 4); v.put(24, F + 2, 5, at("monitor_medical", "north")); v.put(22, F + 3, 5, at("sconce", "north")); v.put(23, F + 3, 5, at("sconce", "north"));
        // ward cubicles along the east wall, each one different
        for (int z = -8; z <= 4; z += 3) for (int x = 32; x <= 34; x++) for (int y = 0; y < 4; y++) v.put(x, F + y, z, y == 0 ? x == 32 ? "titanium" : "panel_medical" : x == 32 ? y == 3 ? "ivory_slab" : z == -8 || z == 4 ? "strip_medical" : "ivory_rib" : y == 3 ? "ivory_slab" : "partition");
        for (int z = -7; z <= 2; z += 3) {
            boolean tank = z == -4; v.put(34, F + 2, z + (tank ? 1 : 0), at("monitor_medical", "west"));
            if (tank) { v.put(34, z, "tank_cap"); for (int y = 1; y < 4; y++) v.put(34, F + y, z, "tank_medical"); v.put(34, F + 4, z, "tank_top"); v.put(33, z, at("console_medical", "south")); v.put(34, z + 1, at("drawers", "west")); v.prop(34, F + 1, z + 1); continue; }
            v.put(34, z, at("bed_head", "west")); v.put(33, z, at("bed_foot", "west")); v.put(34, z + 1, at("drawers", "west")); if (z == -7) v.weapon(34, F + 1, z + 1); else v.prop(34, F + 1, z + 1); if (z != 2) v.prop(33, F + .7, z);
        }
        v.put(33, 0, "stool"); v.put(34, 5, at("locker_low", "west")); v.weapon(34, F + 1, 5); v.put(33, 5, "planter_ivory"); v.put(33, F + 1, 5, "leaves_green");
        // pharmacy wall in the east hall
        for (int x = 29; x <= 34; x++) { boolean end = x == 29 || x == 34; if (end) { bank(v, x, -19, "south", 3); continue; } if (x % 2 == 0) { v.put(x, -19, at("drawers", "south")); v.prop(x, F + 1, -19); v.shelf(x, F + 2, -19, "south", false); } else { v.shelf(x, F, -19, "south", x == 33); v.shelf(x, F + 1, -19, "south", false); v.put(x, F + 2, -19, at("bottle_shelf", "south")); } }
        v.pot(29, -13, "leaves_deep"); v.put(34, -12, "planter_ivory"); v.put(34, F + 1, -12, "leaves_green"); v.put(34, -11, "planter_ivory"); v.put(34, F + 1, -11, "flower_white");
        // west wall: a gurney someone left, seats, notices
        v.put(17, -9, at("bed_head", "south")); v.put(17, -8, at("bed_foot", "south")); v.prop(17, F + .7, -8); v.put(17, -6, at("chair", "east")); v.put(17, -5, at("chair", "east")); planter(v, 17, -7, "leaves_deep"); v.put(17, F + 2, -6, at("monitor_medical", "east")); v.banner(17, F + 4, -9); v.banner(34, F + 5, -11); v.banner(20, F + 4, 5);
        for (int z = -8; z <= -5; z++) { inset(v, 28, 0, z, at("locker_low", "east")); inset(v, 28, 1, z, z % 2 == 0 ? at("rack_medical", "east") : "ivory_panel"); } inset(v, 28, 2, -8, "screen_medical"); inset(v, 28, 2, -7, "screen_medical"); inset(v, 28, 2, -6, "ivory_panel"); inset(v, 28, 3, -8, "ivory_panel"); inset(v, 28, 3, -7, "ivory_panel"); inset(v, 27, 0, -5, "panel_medical"); inset(v, 27, 1, -5, "panel_medical");
        // under the stairs head, looking into the vent hall
        v.put(26, 0, at("bench", "north")); v.put(25, 0, at("bench", "north"));

        // upstairs: records and the observers' bench
        v.rails("rail_glass");
        for (int z = -18; z <= -14; z++) v.put(17, UP, z, at(z % 2 == 0 ? "bookcase" : "rack_medical", "east")); v.put(17, UP, -19, at("drawers", "south")); v.weapon(17, UP + 1, -19); v.put(18, UP, -19, at("counter_medical", "south")); v.prop(18, UP + 1, -19); v.put(19, UP, -19, at("console_medical", "south"));
        for (int z = -18; z <= -14; z += 2) v.put(17, UP + 1, z, at("bookcase", "east")); v.put(19, UP, -16, at("chair", "east")); v.put(19, UP, -14, at("drawers", "west")); v.prop(19, UP + 1, -14); v.put(19, UP, -13, at("bookcase", "west")); v.put(19, UP + 1, -13, "lantern"); for (int x = 22; x <= 25; x++) if (x != 24) v.put(x, UP, -10, at("bench", "north")); v.put(24, UP, -10, at("console_medical", "north"));
        v.pendant(30, F + 7, -15); v.pendant(32, F + 7, -10); v.pendant(19, F + 7, -1); v.pendant(19, F + 7, 3);
        tray(v, 23, 1, 34, 1, F + 8, "cable"); tray(v, 23, -5, 34, -5, F + 8, "pipe_alu");
        skin(v, (a, y) -> y == 5 ? "panel_medical" : y > 5 ? a == 3 ? "ivory_rib" : "ivory_tile" : a == 3 ? "ivory_rib" : y == 4 ? "ivory_panel" : null);
        v.floors((x, z) -> {
            if (x >= 22 && x <= 27 && z <= -14) return x == 22 || x == 27 || z == -14 ? "floor2_medical" : x == 24 || x == 26 ? z > -18 && z < -14 ? "inlay_medical" : "ivory_tile" : "ivory_tile";
            if (x >= 21 && x <= 25 && z >= -8 && z <= -5) return x == 21 || x == 25 || z == -5 ? "inlay_medical" : "floor2_medical";
            if (z == 1 && x >= 27 && x < 31 || x == 31 && z >= -8 && z <= 5) return "inlay_medical";
            if (x >= 32 && z >= -8) return "floor2_medical"; if (x >= 21 && x <= 26 && z >= 1) return (x + z) % 2 == 0 ? "ivory_tile" : "floor2_medical";
            return null;
        });
        v.ceiling(F + 10, (x, z) -> x >= 22 && x <= 27 && z >= -18 && z <= -14 ? x == 22 || x == 27 || z == -18 || z == -14 ? "inlay_medical" : "panel_medical" : x == 31 && z > -9 ? "lamp_cool" : null);
    }

    // ================================================================ Laboratory, x 44..65, z -26..3
    private static void lab(View v) {
        // upper run: archive loft, bridge over the west entrance, roof of the clean room, a stair at either end
        v.walkway(44, -21, 48, -15, "ivory_tile"); v.walkway(45, -14, 48, -4, "ivory_tile"); v.walkway(44, -3, 50, 3, "ivory_tile");
        for (int z = -21; z <= -4; z++) v.set(48, UP - 1, z, "panel_lab"); for (int x = 44; x <= 50; x++) { v.set(x, UP - 1, -3, "panel_lab"); if (x < 49) v.set(x, UP - 1, -21, "panel_lab"); } for (int z = -14; z <= -4; z++) v.set(45, UP - 1, z, "panel_lab"); for (int z = -3; z <= 3; z++) v.set(50, UP - 1, z, "panel_lab");
        downlight(v, 46, -19, 46, -16, 46, -12, 47, -7, 46, 0, 48, 2);
        v.flight(49, -21, "east", 2, "ivory", "wall_lab"); v.flight(51, 0, "east", 2, "ivory", "wall_lab");
        // clean room
        glazing(v, 44, -3, 50, -3, 5, "wall_lab", "glass_frost", "panel_lab"); glazing(v, 50, -3, 50, 3, 5, "wall_lab", "glass_clear", "panel_lab"); post(v, 50, -3, 5, true); post(v, 45, -3, 5, false); post(v, 48, -3, 5, false); post(v, 50, 1, 5, false);
        gate(v, 46, -3, 47, -3); gate(v, 50, 2, 50, 3);
        // cold store, closed to the ceiling
        for (int i = 0; i < 2; i++) for (int x = 57; x <= 65; x++) for (int z = -26; z <= -16; z++) {
            if (i == 0 ? x != 57 : z != -16) continue; int a = i == 0 ? z : x; boolean rib = Math.floorMod(a, 3) == 0;
            for (int y = 0; y < 11; y++) if (v.free(x, F + y, z)) v.set(x, F + y, z, y == 0 ? "titanium" : rib ? y < 6 ? "strip_lab" : "ivory_rib" : y > 1 && y < 5 ? i == 0 && z > -20 ? "glass_clear" : "glass_frost" : y == 5 ? "panel_lab" : "wall_lab");
        }
        gate(v, 57, -21, 57, -20); gate(v, 63, -16, 64, -16);
        // the tube
        for (int x = 60; x <= 62; x++) for (int z = -21; z <= -19; z++) { boolean corner = x != 61 && z != -20, mid = x == 61 && z == -20; v.put(x, z, "titanium_panel"); for (int y = 1; y < 7; y++) if (!mid) v.put(x, F + y, z, "glass_clear"); v.put(x, F + 7, z, mid ? "lamp_cool" : "titanium_panel"); v.up(x, F + 8, z, corner ? "alu" : "greeble"); }
        v.set(61, F, -20, "lamp_cool"); v.machine(61, F + 4, -20, "cryo", "west");
        // specimen garden: the helix on its plinth, vats and violet beds around a path one can lose a pursuer in
        for (int x = 56; x <= 58; x++) for (int z = -8; z <= -6; z++) v.put(x, z, x == 57 && z == -7 ? "inlay_lab" : "titanium_panel"); v.machine(57, F + 3, -7, "samples");
        int[][] vats = {{53, -3, 6}, {61, -3, 5}, {61, -10, 6}, {58, -10, 4}, {53, -7, 4}, {57, -3, 3}}; for (int[] c : vats) vat(v, c[0], c[1], c[2], c[2] % 2 == 0 ? "pipe_alu" : "cable");
        String[] bed = {"leaves_violet", "flower_violet", "fern", "leaves_magenta", "flower_magenta", "leaves_violet"}; int n = 0;
        for (int[] c : new int[][]{{53, -8}, {53, -6}, {53, -5}, {53, -4}, {54, -3}, {55, -3}, {58, -3}, {59, -3}, {61, -4}, {61, -5}, {61, -9}, {60, -10}, {59, -10}, {61, -8}}) planter(v, c[0], c[1], bed[n++ % bed.length]);

        v.task("01/dispenser", 44, -19, "east"); v.task("01/analyzer", 44, 1, "east"); v.task("01/delivery", 58, -26, "south"); v.task("01/terminal", 64, -10, "west"); v.area(14, 54, -17);

        // chemistry under the loft
        v.put(44, -20, at("rack_lab", "east")); v.shelf(44, F + 1, -20, "east", true); v.put(44, -17, at("counter_lab", "east")); v.prop(44, F + 1, -17); v.put(44, -16, at("counter_lab", "east")); v.weapon(44, F + 1, -16); v.put(44, -15, at("sink", "east")); v.put(44, F + 2, -17, at("monitor_lab", "east")); v.put(44, F + 2, -16, at("bottle_shelf", "east"));
        for (int x = 47; x <= 48; x++) { v.put(x, -21, at("rack_lab", "south")); v.put(x, F + 1, -21, at(x == 47 ? "monitor_lab" : "rack_lab", "south")); v.put(x, F + 2, -21, "partition"); v.put(x, F + 3, -21, "partition"); }
        v.counter(49, -17, 49, -15, "west", 1); v.counter(50, -17, 50, -15, "east", 1); v.put(49, F + 1, -16, "lantern"); v.put(51, -15, "stool_dark"); v.put(48, -17, "stool_dark"); v.put(51, -19, at("bookcase", "south")); v.put(52, -19, at("drawers", "south")); v.prop(52, F + 1, -19);
        // gowning corridor by the north door
        for (int z = -24; z <= -22; z++) bank(v, 44, z, "east", z == -23 ? 3 : 2); v.put(50, -26, at("drawers", "south")); v.weapon(50, F + 1, -26); v.put(51, -26, at("bench", "south")); v.put(52, -26, at("bench", "south")); planter(v, 53, -26, "leaves_violet"); planter(v, 54, -26, "fern"); v.shelf(56, F, -26, "south", false); v.shelf(56, F + 1, -26, "south", false);
        // cold store fittings
        for (int x = 58; x <= 61; x++) for (int y = 0; y < 3; y++) v.put(x, F + y, -17, at(y == 2 ? "rack_lab" : "fridge", "north")); v.put(62, -17, at("counter_lab", "north")); v.weapon(62, F + 1, -17); v.put(58, -18, at("drawers", "east")); v.prop(58, F + 1, -18);
        vat(v, 65, -19, 3, null); vat(v, 65, -17, 4, null); v.put(65, -18, at("counter_lab", "west")); v.prop(65, F + 1, -18);
        vat(v, 61, -24, 3, "cable");
        // clean room bench
        for (int x = 46; x <= 48; x++) { v.put(x, 3, at("counter_lab", "north")); v.put(x, F + 2, 3, at(x == 47 ? "monitor_lab" : "bottle_shelf", "north")); if (x != 47) v.prop(x, F + 1, 3); } v.put(47, F + 1, 3, "lantern"); v.put(44, F + 3, 1, at("monitor_lab", "east")); v.put(44, F + 3, 2, at("monitor_lab", "east"));
        v.put(44, -2, at("locker_low", "east")); v.put(44, F + 1, -2, at("locker", "east")); v.put(44, 0, at("rack_lab", "east")); v.shelf(44, F + 1, 0, "east", true); v.put(44, 3, at("rack_lab", "east")); v.shelf(44, F + 1, 3, "east", false); v.counter(49, -2, 49, 0, "west", 1); v.put(48, -2, at("counter_lab", "south")); v.prop(48, F + 1, -2); v.shelf(49, F + 2, -1, "west", false); v.put(49, F + 2, 0, at("monitor_lab", "west"));
        // specimen wall: breaks the view from the west entrance
        for (int z = -11; z <= -6; z++) { boolean t = z % 2 != 0; v.put(50, z, t ? "tank_cap" : "titanium_panel"); for (int y = 1; y < 4; y++) v.put(50, F + y, z, t ? y == 3 ? "tank_top" : "tank_lab" : y == 3 ? "titanium_slab" : "partition"); } planter(v, 51, -11, "leaves_violet"); planter(v, 51, -6, "flower_violet"); v.put(51, -9, at("bench", "east")); v.put(51, -8, at("bench", "east"));
        // built into the stairs
        for (int x = 51; x <= 54; x++) { inset(v, x, 0, 1, at("drawers", "south")); inset(v, x, 1, 1, at(x % 2 == 0 ? "rack_lab" : "locker", "south")); } inset(v, 51, 2, 1, "screen_lab"); inset(v, 52, 2, 1, "screen_lab"); inset(v, 53, 2, 1, "panel_lab"); inset(v, 51, 3, 1, "panel_lab"); inset(v, 52, 3, 1, "panel_lab"); inset(v, 51, 1, 0, "screen_lab"); inset(v, 52, 1, 0, "screen_lab"); inset(v, 53, 1, 0, "screen_lab"); inset(v, 51, 2, 0, "panel_lab"); inset(v, 52, 2, 0, "panel_lab");
        for (int x = 49; x <= 52; x++) { inset(v, x, 0, -21, at("locker_low", "north")); inset(v, x, 1, -21, at("locker", "north")); if (x < 52) inset(v, x, 2, -21, x == 50 ? "screen_lab" : "panel_lab"); }
        // window walk
        v.put(65, -12, at("console_lab", "west")); v.put(65, -11, at("rack_lab", "west")); planter(v, 65, -13, "leaves_violet"); v.put(65, -7, at("counter_lab", "west")); v.prop(65, F + 1, -7); v.put(65, -6, at("counter_lab", "west")); v.weapon(65, F + 1, -6); planter(v, 65, -5, "flower_violet"); planter(v, 65, -4, "leaves_violet");
        // reading corner in the chamfer
        v.sofa(57, 3, 59, 3, "north"); v.put(60, 1, "table_low"); v.prop(60, F + .5, 1); planter(v, 62, 0, "leaves_magenta"); planter(v, 61, 1, "fern");

        // upstairs
        v.rails("rail_glass");
        for (int z = -20; z <= -16; z++) { v.put(44, UP, z, at("bookcase", "east")); if (z != -18) v.put(44, UP + 1, z, at("bookcase", "east")); } v.put(46, UP, -18, "table_ivory"); v.prop(46, UP + 1, -18); v.put(46, UP, -17, at("chair", "north"));
        v.put(44, UP, -2, at("drawers", "east")); v.weapon(44, UP + 1, -2); v.put(44, UP, -1, at("console_lab", "east")); v.put(44, UP, 0, at("rack_lab", "east")); v.put(44, UP, 1, at("rack_lab", "east")); v.put(46, UP, 3, at("counter_lab", "north")); v.prop(46, UP + 1, 3); v.put(47, UP, 3, at("counter_lab", "north")); v.prop(47, UP + 1, 3);
        v.pendant(63, F + 6, -12); v.pendant(63, F + 6, -7); v.pendant(59, F + 6, 1); v.pendant(52, F + 6, -24); v.pendant(47, F + 6, -24);
        tray(v, 44, -15, 56, -15, F + 9, "pipe_alu"); tray(v, 44, -9, 56, -9, F + 9, "cable");
        v.put(48, UP, 3, "planter_ivory"); v.put(48, UP + 1, 3, "leaves_violet"); v.put(46, UP, 0, "table_ivory"); v.prop(46, UP + 1, 0); v.put(47, UP, 0, at("chair", "west")); for (int x = 44; x <= 45; x++) v.put(x, UP, 3, at("sofa_lab_arm", "north")); v.put(48, UP, -2, at("bookcase", "south")); v.put(47, UP, -2, at("bookcase", "south")); v.put(47, UP + 1, -2, "lantern");
        skin(v, (a, y) -> y == 5 ? "panel_lab" : y > 5 ? a == 3 ? "ivory_rib" : "alu_panel" : a == 2 || a == 4 ? "ivory_panel" : a == 3 && y > 1 ? "ivory_tile" : null);
        v.floors((x, z) -> {
            if (x > 45 && x < 53 && z < -4 && z > -10 && (x + Math.abs(z + 7)) % 4 == 0) return "floor2_lab"; if (x > 50 && x < 57 && z < -13 && z > -20 && (x + z) % 4 == 0) return "floor2_lab";
            if (x >= 58 && z <= -17) return (x + z) % 2 == 0 ? "ivory_tile" : "floor2_lab"; if (x >= 44 && x < 50 && z > -3) return (x + z) % 2 == 0 ? "ivory_tile" : "alu_panel";
            if (x >= 55 && x <= 59 && z >= -9 && z <= -5) return "inlay_lab"; if (x >= 53 && x <= 61 && z >= -10 && z <= -3) return "floor2_lab"; if (z == -23 && x > 48 && x < 57) return "inlay_lab"; if (x == 63 && z > -15 && z < -1) return "inlay_lab"; return null;
        });
        v.ceiling(F + 11, (x, z) -> x >= 53 && x <= 61 && z >= -9 && z <= -3 ? x == 53 || x == 61 || z == -9 || z == -3 ? "panel_lab" : x == 57 || z == -6 ? "lamp_cool" : "inlay_lab" : null);
    }

    // ================================================================ Life Support, x -12..11, z 30..57
    private static void life(View v) {
        // galleries: along the north wall and out over the basin
        v.walkway(-10, 30, 8, 32, "catwalk"); v.walkway(2, 33, 5, 46, "catwalk"); for (int x = -10; x <= 8; x++) if (x < 2 || x > 5) v.set(x, UP - 1, 32, "panel_life");
        v.flight(-9, 33, "south", 2, "alu", "wall_life"); v.flight(3, 47, "south", 2, "alu", "wall_life");
        // basin and the channel to the east column; the service tunnel looks up through it
        for (int x = -7; x <= 7; x++) for (int z = 38; z <= 47; z++) {
            boolean pump = x >= -4 && x <= 0 && z >= 40 && z <= 42; if (pump || (z > 44 ? x < 6 : x > 6 && z < 44)) continue;
            v.set(x, F - 1, z, (String) null); v.set(x, F - 2, z, "water_block"); if (z < 45) v.set(x, F - 3, z, (x + z) % 4 == 0 ? "inlay_life" : "panel_life");
        }
        for (int z = 38; z <= 44; z++) for (int x : new int[]{-7, -6, 3, 4}) v.set(x, F - 1, z, "catwalk"); for (int x = 6; x <= 7; x++) for (int z = 45; z <= 46; z++) v.set(x, F - 1, z, "catwalk");
        // the two great water columns
        for (double[] c : new double[][]{{-8, 47}, {8, 50}}) for (int x = (int) c[0] - 2; x <= c[0] + 2; x++) for (int z = (int) c[1] - 2; z <= c[1] + 2; z++) {
            double e = Math.hypot(x - c[0], z - c[1]); if (e > 2.3) continue; boolean shell = e > 1.3;
            for (int y = 0; y < 8; y++) v.put(x, F + y, z, y == 0 || y == 7 ? "titanium_panel" : y == 1 || y == 6 ? "panel_life" : shell ? "glass_life" : x == (int) c[0] && z == (int) c[1] ? "strip_life" : "water_block");
        }
        // pump block with the compressor on it
        for (int x = -4; x <= 0; x++) for (int z = 40; z <= 42; z++) for (int y = 0; y < 3; y++) v.put(x, F + y, z, y == 2 ? Math.abs(x + 2) == 2 ? "titanium" : "panel_life" : z != 41 && Math.abs(x + 2) < 2 ? y == 1 ? "screen_life" : "titanium_panel" : (x + z + y) % 3 == 0 ? "greeble" : "titanium_panel");
        v.machine(-2, F + 5, 41, "pistons");
        // distribution cross under the ceiling
        for (int y = 0; y < 10; y++) v.put(-5, F + y, 41, "pipe_life"); for (int x = -12; x <= 11; x++) if (x != -5) v.set(x, F + 9, 41, "pipe_life"); for (int z = 42; z <= 47; z++) v.set(-8, F + 9, z, "pipe_life"); v.set(-8, F + 8, 47, "pipe_life");
        for (int z = 33; z <= 40; z++) v.set(-1, F + 9, z, "pipe_alu"); for (int z = 42; z <= 46; z++) v.set(9, F + 9, z, "pipe_alu");
        // living filter wall facing the north door
        for (int x = -7; x <= -1; x++) for (int y = 0; y < 5; y++) { boolean end = x == -7 || x == -1; v.put(x, F + y, 32, end ? y == 0 ? "titanium" : "strip_life" : y == 0 ? "planter_titanium" : y == 4 ? "panel_life" : (x * 3 + y * 5) % 4 == 0 ? "leaves_deep" : (x + y) % 3 == 0 ? "leaves_amber" : "leaves_green"); }

        v.task("11/charger1", -12, 40, "east"); v.task("11/charger2", -12, 43, "east"); v.task("11/rack", 10, 34, "west"); v.task("11/socket1", -11, 30, "south"); v.task("11/socket2", 10, 38, "west"); v.task("11/socket3", -1, 56, "north");
        v.task("12/reader", 0, 36, "north"); v.task("12/gauge1", -9, 53, "east"); v.area(14, -4, 35);

        // the cracked line on the south shore
        v.put(1, 45, "greeble"); v.put(1, F + 1, 45, "pipe_life"); v.put(1, F + 2, 45, "pipe_life"); v.hazard("burst", Hazard.Kind.WATER, new double[]{-5, F, 45, 1, F + 2.2, 46}, new double[]{-.3, .1, 0}, 160, 24, 40, 0, 1);

        // suit bay in the north-east corner
        bank(v, 11, 30, "south", 3); bank(v, 11, 31, "west", 3); bank(v, 10, 30, "south", 1); v.weapon(10, F + 1, 30); v.put(9, 30, at("bench", "south")); v.put(8, 30, at("bench", "south")); v.shelf(7, F, 30, "south", false); bank(v, 6, 30, "south", 3); bank(v, 5, 30, "south", 3); v.shelf(4, F, 30, "south", true); v.shelf(4, F + 1, 30, "south", false); v.put(3, 30, at("drawers", "south")); v.prop(3, F + 1, 30);
        v.put(11, 32, "barrel"); v.put(11, 33, "barrel"); v.put(11, 36, at("rack_life", "west")); v.put(11, F + 1, 36, at("rack_life", "west")); v.put(11, 37, at("drawers", "west")); v.prop(11, F + 1, 37); v.divider(6, 34, 6, 36);
        v.put(11, 40, at("counter_life", "west")); v.prop(11, F + 1, 40); v.put(11, 41, at("counter_life", "west")); v.weapon(11, F + 1, 41);
        // charger wall
        v.put(-12, 42, at("rack_life", "east")); v.put(-12, F + 1, 42, at("rack_life", "east")); v.put(-12, 39, at("drawers", "east")); v.weapon(-12, F + 1, 39);
        // south hall by the windows
        v.put(5, 57, at("bench", "north")); v.put(4, 57, at("bench", "north")); v.put(-4, 57, at("bench", "north")); v.put(-3, 57, at("bench", "north")); planter(v, -5, 57, "leaves_deep"); planter(v, 2, 57, "leaves_green");
        v.put(-11, 52, at("locker_low", "east")); v.weapon(-11, F + 1, 52); v.put(-12, 51, "crate"); v.prop(-12, F + 1, 51); v.put(-12, 50, "barrel"); v.put(9, 53, "crate"); v.weapon(9, F + 1, 53); v.put(8, 54, "crate"); v.prop(8, F + 1, 54); v.put(7, 55, at("counter_life", "north")); v.prop(7, F + 1, 55); v.put(6, 56, at("counter_life", "north")); v.prop(6, F + 1, 56);

        // bioreactors either side of the hatch: a glowing nave down to the windows
        for (int x : new int[]{-5, 1}) for (int z = 49; z <= 53; z++) { if (z % 2 != 0) { v.put(x, z, "tank_cap"); for (int y = 1; y < 5; y++) v.put(x, F + y, z, "tank_life"); v.put(x, F + 5, z, "tank_top"); v.up(x, F + 6, z, "pipe_alu"); } else { v.put(x, z, "planter_titanium"); v.put(x, F + 1, z, z == 50 ? "leaves_deep" : "fern"); v.put(x, F + 5, z, "panel_life"); } }
        // wall runs, consoles, machinery built into the stairs
        for (int z = 30; z <= 51; z++) { if (v.free(-12, F + 6, z) && z > 32) v.set(-12, F + 6, z, "pipe_life"); if (v.free(11, F + 6, z)) v.set(11, F + 6, z, "pipe_alu"); if (v.free(11, F + 7, z) && z < 47) v.set(11, F + 7, z, "pipe_life"); }
        for (int z = 34; z <= 36; z++) { inset(v, -9, 0, z, at("locker_low", "west")); inset(v, -9, 1, z, "greeble"); inset(v, -8, 0, z, at("rack_life", "east")); inset(v, -8, 1, z, z == 35 ? "screen_life" : at("rack_life", "east")); } inset(v, -9, 2, 34, "panel_life"); inset(v, -9, 3, 33, "panel_life"); inset(v, -8, 2, 34, "panel_life");
        for (int z = 47; z <= 50; z++) { inset(v, 4, 0, z, at("locker_low", "east")); inset(v, 4, 1, z, z % 2 == 0 ? "greeble" : at("rack_life", "east")); if (z < 50) inset(v, 4, 2, z, "panel_life"); }
        v.put(11, 47, at("console_life", "west")); v.put(9, 47, at("rack_life", "north")); v.put(-3, 37, at("console_life", "north"));
        v.banner(-8, F + 4, 30); v.banner(11, F + 5, 39);

        v.rails("rail_metal");
v.shelf(-12, F, 33, "east", false); v.shelf(-12, F + 1, 33, "east", false); v.shelf(-8, UP, 30, "south", true); v.shelf(-7, UP, 30, "south", false); v.put(-9, UP, 30, at("rack_life", "south")); v.put(-6, UP, 30, at("console_life", "south")); v.put(-5, UP, 30, at("counter_life", "south")); v.prop(-5, UP + 1, 30); v.put(6, UP, 30, at("drawers", "south")); v.weapon(6, UP + 1, 30); v.put(7, UP, 30, "crate"); v.prop(7, UP + 1, 30);
        tray(v, -12, 47, 11, 47, F + 9, "cable"); tray(v, -12, 53, 11, 53, F + 9, "pipe_alu");
        skin(v, (a, y) -> y == 1 ? "titanium_panel" : y == 5 ? "panel_life" : y > 5 ? a == 3 ? "titanium_rib" : "alu_panel" : a == 3 ? "titanium_rib" : a == 2 && y == 3 ? "greeble" : null);
        v.floors((x, z) -> z == 37 && x > -8 && x < 8 || z == 47 && x > -6 && x < 6 ? "inlay_life" : z == 45 && x >= -5 && x < 1 ? "hazard" : x > -5 && x < 1 && z > 48 && (x + z) % 2 == 0 || z > 32 && z < 37 && x > -7 && x < 6 && Math.floorMod(x + z, 4) == 0 || x > 7 && x < 11 && z > 31 && z < 45 && (x + z) % 4 == 0 ? "floor2_life" : null);
    }
}

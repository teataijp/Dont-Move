package com.dontmove.station.deck;

import static com.dontmove.station.deck.PrimeWest.air;
import static com.dontmove.station.deck.PrimeWest.is;
import static com.dontmove.station.deck.PrimeWest.rodUp;
import static com.dontmove.station.deck.PrimeWest.vine;

import com.dontmove.core.Room;

/**
 * Hydroponics of Asterion Nova, the great fan-shaped garden. A golden giant has grown aslant over the lily pond and carries its crown
 * above the whole room; paper lanterns drift on the water and rise below its bough. A spring in the north-west feeds an aqueduct and
 * the mill, a tower of tipping bowls waters the south-west, a glass bell shelters the seedlings, and the lost paths of the thicket
 * end in a hidden clearing. Everything a player can stand on is the main floor; the plan below is the whole of it.
 */
final class NovaGreen {
    private static final int F = View.F, SKY = F + 22, X0 = -66, Z0 = -38;
    /** Foot of the giant, middle of the pond, mill hub, middle of the bowls' pool, middle of the glass bell. */
    static final int TX = -57, TZ = -22, PX = -49, PZ = -21, MX = -54, MZ = -27, CX = -61, CZ = -2, BX = -53, BZ = -4;
    private NovaGreen() {}

    /**
     * The ground, one character a block, west to east from x -66, north to south from z -38.
     * . lawn  : stone path  , forest trail  # court  ~ water  = planks  b low bed  w wooden bed  H M V hedges (green, magenta, violet)
     * D dense planting  s furrow  O giant  R rock  a aqueduct  K glass bell  t workstation  P machinery
     */
    private static final String[] PLAN = {
            //654321|987654321|987654321|9876543
            "        DD                        ", // -38
            "        DDD                       ",
            "       DDttD                      ", // -36
            "       ,,tt,.D                    ",
            "      D.,tt,,.D                   ", // -34
            "      b,,tt,,..bD                 ",
            "     b.,,,,,,,,,bD                ", // -32
            "     .,,....P.,,,.bD              ",
            "    R,,...bb.b:::.ttD             ", // -30
            "    R,,.HHHHPHb::.ttwD            ",
            "   RR,,aaa~~~~~b::tt:wbD          ", // -28
            "   RR,,aaa~~~~~b::tt:::..         ",
            "   RR,,aaa~~~~~Psssss:::...       ", // -26
            "  RR.,,..Hb~~~bbsssss.::....      ",
            "  R.,,bOOOOO~P~~~~~~..::......    ", // -24
            "  ttttOOOOOO~~~~~~~~~.::.......   ",
            "  ttttOOOOOO~~~~~~~~~~:::.......  ", // -22
            " b.::.OOOOOO~~~~~~~~~~~::......bH ",
            " Hb:::.OOOO.~~~~~~~~~~~::......bH ", // -20
            " b.:::::...b~~~~~~~~~~.::......b  ",
            " H.::.::::..~~~~~~~~~..::HH:::.H  ", // -18
            " b.::....:::.~~~~~~~~.:::.D.:::b  ",
            "H.::.....::::.~~~..:::.bDD:::b   ", // -16
            "b.::....HH.::::::::::...b..:::H   ",
            "b:::..HH....HHH.:::..bb..::::.b   ", // -14
            "b:::::.........::......######     ",
            ".:::::::....::::::.....######.    ", // -12
            "b:::::::....:::::::....######.    ",
            "b.::...HH....HH.:.bbb.#######     ", // -10
            "H.::...::::::::::.bbb.#######.    ",
            "b.::::::...KKKKK..bbb.#######.    ", // -8
            "b.::..::..KKKKKKK:::HH#######.    ",
            "H.::::::.KKKKKKKKK::..:######.    ", // -6
            "b::bbbb::KKKKKKKKK:::...::...H    ",
            "b:::~~~::KKKKKKKKK:::........bH   ", // -4
            "b::~~~~~:KKKKKKKKK######.....bH   ",
            " :~~~~~~:KKKKKKKKK########b       ", // -2
            " ::~~~~~:.KKKKKKK.#######         ",
            " b::~~~::..KKKKK..####            ", // 0
            " b::::::::::::::::#               ",
            " H.tt.:::.bbbHHD                  ", // 2
            "  bttb...HHDD                     ",
            "  bttb..H                         ", // 4
            "  DbbbD                           ",
            "  DD                              "};
    /** Plan character of a cell, blank outside the room. */
    static char at(int x, int z) { int i = x - X0, j = z - Z0; if (j < 0 || j >= PLAN.length || i < 0 || i >= PLAN[j].length() || Frame.zone(x, z) == null || Frame.zone(x, z).room != Room.HYDROPONICS) return ' '; char c = PLAN[j].charAt(i); return c == ' ' ? '.' : c; }
    private static boolean water(int x, int z) { char c = at(x, z); return c == '~' || c != ' ' && (Math.hypot(x - PX, z - PZ) < 3.9 || Math.hypot(x - CX, z - CZ) < 2.5); }
    private static boolean held(View v, int x, int z) { return v.d.reserved.contains(Deck.key(x, 0, z)); }
    private static int hash(int x, int z) { return Math.floorMod(x * 73 + z * 151 + x * z * 7, 97); }

    static void build(Deck d) {
        View v = new View(d, Room.HYDROPONICS, "dressing");
        v.cells((x, z) -> { if (Frame.rim(x, z) > 1) v.set(x, SKY - 1, z, null); return null; }); // the stock ceiling beams make way for the glass
        ground(v); waters(v); giant(v); spring(v); mill(v); bell(v); arcade(v);
        // ---- jobs
        v.task("07/tray1", BX - 1, BZ - 2, "south"); v.task("07/harvest", -48, -30, "south"); v.task("07/tray2", -57, -36, "south"); v.task("07/tray3", -63, 3, "north"); v.task("07/cards", -64, -23, "east"); v.area(14, -51, -12);
        promenade(v); corners(v); beds(v); inside(v); kitchen(v); herbarium(v); thicket(v); court(v); bowls(v); hermit(v); trees(v);
        roof(v); duct(v); hanging(v); walls(v);
        clearing(v, PX, PZ, 3.9, 11); clearing(v, CX, CZ, 2.9, 14); ledges(v); lawn(v);
    }

    // ------------------------------------------------------------------------------------------------ ground and water
    private static void ground(View v) {
        v.cells((x, z) -> {
            int h = hash(x, z); String s = switch (at(x, z)) {
                case ':' -> h < 13 ? "moss" : h < 17 ? "floor2_hydro" : "ivory_tile";
                case ',' -> h < 22 ? "moss" : h < 40 ? "wood_dark" : "soil";
                case '#' -> { double r = Math.hypot(x + 41.5, z + 8.5); yield r > 3.1 && r < 4.1 || r > 6.4 ? "floor2_hydro" : r < 1.1 ? "inlay_hydro" : "ivory_tile"; }
                case 's' -> "soil"; case 'K' -> Math.hypot(x - BX, z - BZ) < 3.5 ? (x + z & 1) == 0 ? "ivory_tile" : "floor2_hydro" : "titanium_tile";
                case 't' -> "ivory_tile"; default -> held(v, x, z) ? h < 8 ? "floor2_hydro" : "ivory_tile" : "moss"; };
            v.floor(x, z, s); return null;
        });
    }
    private static void waters(View v) {
        v.cells((x, z) -> { if (!water(x, z)) return null; v.set(x, F - 1, z, null); v.set(x, F - 2, z, "water_block"); v.set(x, F - 3, z, hash(x, z) % 3 == 0 ? "moss" : "soil"); return null; });
        // islet of the lanterns
        v.set(PX, F - 2, PZ, "ivory"); v.set(PX, F - 1, PZ, "planter_ivory"); v.set(PX, F, PZ, "ivory_panel"); v.machine(PX, F + 1, PZ, "lanterns");
        // lily rafts, off the lanterns' round
        for (int[] p : new int[][]{{-54, -20}, {-53, -23}, {-45, -20}, {-44, -21}, {-53, -18}, {-54, -22}}) if (water(p[0], p[1])) { v.set(p[0], F - 1, p[1], "moss"); v.set(p[0], F, p[1], (p[0] & 1) == 0 ? "flower_magenta" : "flower_white"); }
    }

    // ------------------------------------------------------------------------------------------------ the golden giant
    private static final double[][] TRUNK = {{-57, 0, -22, 2.75}, {-57, 4, -22, 2.3}, {-56, 8, -21.6, 2.1}, {-53.5, 11, -21.2, 1.9}, {-50, 13, -20.8, 1.6}, {-46.5, 15.4, -20.4, 1.25}, {-43.5, 17.5, -19.4, .9}};
    private static final double[][][] LIMB = {{{-56, 8, -22, 1.4}, {-59, 12, -23.5, 1.1}, {-61, 16, -25, .8}}, {{-52, 12, -21, 1.2}, {-52, 15.5, -17.5, 1}, {-51.5, 18, -13, .7}}, {{-50, 13, -21, 1.1}, {-48.5, 16, -24.5, .9}, {-47.5, 18, -28, .7}}, {{-54, 11, -21, 1.1}, {-55.5, 15.5, -20.5, .9}, {-56.5, 18.5, -20, .7}}};
    private static void giant(View v) {
        // buttress roots: one block high on the lawn or far too tall to step on, never in between
        for (int i = 0; i < 9; i++) { double a = i * .698 + .35 * Math.sin(i * 2.1), n = 3.6 + 1.5 * Math.sin(i * 1.7 + 1); for (double r = 2; r < n; r += .4) { int x = (int) Math.round(TX + Math.cos(a) * r), z = (int) Math.round(TZ + Math.sin(a) * r); if (x > -58 && z < -24 || "Ob.~".indexOf(at(x, z)) < 0 || held(v, x, z) || v.get(x, F, z) != null) continue; if (water(x, z)) { if (Math.hypot(x - PX, z - PZ) < 4.6) continue; v.set(x, F - 1, z, "bark"); } v.set(x, F, z, "bark"); } }
        tube(v, TRUNK); for (double[][] l : LIMB) tube(v, l);
        int lo = F + 13, hi = SKY - 2; String g = "leaves_amber", k = "leaves_green";
        cloud(v, -43.5, F + 18, -19.5, 5.2, 2.6, 4.8, lo, hi, g); cloud(v, -49, F + 18.4, -21, 5.6, 2.4, 4.6, lo, hi, g); cloud(v, -51.5, F + 18.6, -13.5, 4.6, 2.3, 4.2, lo, hi, g); cloud(v, -47.5, F + 18.4, -28, 4.4, 2.2, 3.8, lo, hi, g);
        cloud(v, -61, F + 17.4, -25, 3.4, 2.4, 4.2, lo, hi, g); cloud(v, -56.5, F + 18.8, -19.5, 4.6, 2.2, 4.4, lo, hi, g); cloud(v, -45.5, F + 15.8, -23.5, 2.8, 1.5, 2.4, lo, hi, g); cloud(v, -53, F + 16.4, -16.4, 2.8, 1.4, 2.4, lo, hi, k); cloud(v, -41, F + 16.4, -17, 2.6, 1.4, 2.6, lo, hi, k);
        // two low boughs whose gold shows below the duct, seen from the hall
        tube(v, new double[][]{{-55, 7, -20.5, .9}, {-53.5, 8.6, -17.5, .7}}); cloud(v, -53, F + 9.2, -16.8, 2.5, 1.7, 1.9, F + 6, hi, g); tube(v, new double[][]{{-46, 14, -20.4, .8}, {-43.6, 10.5, -18.4, .6}}); cloud(v, -43.2, F + 9.8, -17.8, 1.9, 1.7, 2.2, F + 6, hi, g);
        // golden curtains, longest at the rim of the crown
        for (int n = 0; n < 80; n++) { int x = -65 + v.rnd.nextInt(28), z = -32 + v.rnd.nextInt(23); if (Frame.zone(x, z) == null || at(x, z) == ' ') continue; int y = lo; while (y < hi && v.get(x, y, z) == null) y++; if (y < hi && is(v, x, y, z, "leaves")) vine(v, x, y - 1, z, 1 + v.rnd.nextInt(5)); }
        // still lanterns on long rods below the bough
        for (int[] q : new int[][]{{-52, -24, 7}, {-45, -18, 7}, {-44, -23, 9}, {-52, -17, 8}, {-55, -26, 10}}) { int y = F + q[2]; if (v.get(q[0], y, q[1]) != null) continue; int top = y + 1; while (top < hi && v.get(q[0], top, q[1]) == null) top++; if (top >= hi) continue; v.set(q[0], y, q[1], "lantern"); for (int i = y + 1; i < top; i++) v.set(q[0], i, q[1], "rod"); }
        // moss and ferns on the back of the trunk
        for (int x = -60; x <= -46; x++) for (int z = -25; z <= -18; z++) for (int y = F + 6; y < F + 16; y++) if (is(v, x, y, z, "bark") && v.get(x, y + 1, z) == null && hash(x + y, z) % 3 == 0) v.set(x, y + 1, z, hash(z, x) % 4 == 0 ? "flower_white" : "fern");
    }
    /** Round limb through points x, height, z, radius. */
    private static void tube(View v, double[][] p) {
        for (int i = 0; i + 1 < p.length; i++) {
            double[] a = p[i], b = p[i + 1]; double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2]; int n = (int) (Math.sqrt(dx * dx + dy * dy + dz * dz) * 3) + 1; String ax = Math.abs(dy) >= Math.abs(dx) && Math.abs(dy) >= Math.abs(dz) ? "y" : Math.abs(dx) >= Math.abs(dz) ? "x" : "z";
            for (int s = 0; s <= n; s++) { double k = (double) s / n, cx = a[0] + dx * k, cy = a[1] + dy * k, cz = a[2] + dz * k, r = a[3] + (b[3] - a[3]) * k; boolean foot = p == TRUNK && i == 0;
                for (int x = (int) Math.floor(cx - r); x <= cx + r + 1; x++) for (int y = (int) Math.floor(cy - r); y <= cy + r + 1; y++) for (int z = (int) Math.floor(cz - r); z <= cz + r + 1; z++) {
                    double e = foot ? Math.abs(y - cy) > .5 ? 99 : Math.hypot(x - cx, z - cz) : Math.sqrt((x - cx) * (x - cx) + (y - cy) * (y - cy) + (z - cz) * (z - cz)); if (e > r || y < 0 || at(x, z) == ' ' || held(v, x, z) && y < 4) continue;
                    if (v.get(x, F + y, z) == null || is(v, x, F + y, z, "leaves")) v.set(x, F + y, z, "bark[axis=" + ax + "]"); } }
        }
    }
    /** Leaf cloud with a loose edge and an open heart. */
    static void cloud(View v, double cx, double cy, double cz, double rx, double ry, double rz, int low, int high, String leaf) {
        for (int x = (int) (cx - rx - 1); x <= cx + rx + 1; x++) for (int y = (int) (cy - ry - 1); y <= cy + ry + 1; y++) for (int z = (int) (cz - rz - 1); z <= cz + rz + 1; z++) {
            double e = Math.pow((x - cx) / rx, 2) + Math.pow((y - cy) / ry, 2) + Math.pow((z - cz) / rz, 2); int c = v.rnd.nextInt(10); if (e > 1 || e < .16 || e > .7 && c < 3 || y < low || y > high || at(x, z) == ' ') continue; air(v, x, y, z, leaf); }
    }

    // ------------------------------------------------------------------------------------------------ spring, aqueduct, mill
    private static int rock(int x, int z) { if (at(x, z) != 'R') return 0; double e = Math.abs(z + 27) * 1.1 + Math.max(0, x + 63) * 1.3; return e < 1.2 ? 9 : e < 2.4 ? 7 : e < 3.6 ? 5 : 4; }
    private static void spring(View v) {
        v.cells((x, z) -> { int h = rock(x, z); for (int y = 0; y < h; y++) v.set(x, F + y, z, y == h - 1 ? "moss" : Math.floorMod(x * 5 + y * 3 + z * 7, 11) < 3 ? "moss" : Math.floorMod(x * 3 + y * 5 + z, 7) < 3 ? "hull" : "titanium_tile"); if (h > 0) air(v, x, F + h, z, hash(x, z) % 3 == 0 ? "leaves_deep" : "fern"); return null; });
        // the spring breaks out of the rock and falls into the race
        for (int y = 3; y < 8; y++) v.set(-62, F + y, MZ, "water_block"); v.set(-62, F + 8, MZ, "hull"); v.set(-62, F + 9, MZ, "leaves_deep");
        // race: one block of water between ivory rims, on two piers with an arch for the forest trail
        for (int x = -61; x <= -57; x++) for (int z = MZ - 1; z <= MZ + 1; z++) {
            boolean rim = z != MZ, pier = x >= -59; v.set(x, F + 3, z, rim ? "ivory" : "water_block"); if (rim) v.set(x, F + 4, z, x == -59 || x == -57 && z > MZ ? "lantern" : hash(x, z) % 2 == 0 ? "fern" : "ivory_slab");
            if (pier) for (int y = 0; y < 3; y++) v.set(x, F + y, z, x == -57 && !rim ? "water_block" : y == 0 ? "titanium" : x == -58 && rim && y > 0 ? "ivory_panel" : "ivory"); else if (rim) v.set(x, F + 2, z, "ivory_stairs[facing=" + (x == -61 ? "west" : "east") + ",half=top]");
        }
        v.set(-57, F + 3, MZ, "water_block"); v.set(-56, F + 3, MZ, "ivory_slab[type=top]");
        for (int z : new int[]{MZ - 1, MZ + 1}) { v.set(-56, F + 3, z, "ivory_slab[type=top]"); vine(v, -58, F + 2, z + (z < MZ ? -1 : 1), 2); vine(v, -60, F + 3, z + (z < MZ ? -1 : 1), 1); }
    }
    private static void mill(View v) {
        for (int z : new int[]{MZ - 2, MZ + 3}) { if (v.get(MX, F - 1, z) == null) v.set(MX, F - 2, z, "wood_dark"); for (int y = -1; y < 2; y++) v.set(MX, F + y, z, "wood_dark"); v.set(MX, F + 2, z, z < MZ ? "wood_slab" : "lantern"); }
        v.machine(MX, F + 1, MZ, "cascade", "north"); // the wheel, see MeshNovaGreen
        // gear house: the shaft drives the pump that lifts the water back to the spring
        for (int x = MX - 1; x <= MX + 1; x++) for (int y = 0; y < 4; y++) v.set(x, F + y, MZ - 4, x == MX ? y < 2 ? "greeble" : y == 2 ? "screen_hydro" : "titanium_panel" : y == 3 ? "titanium_slab" : y == 0 ? "titanium" : "titanium_panel");
        for (int y = 4; y < 7; y++) v.set(MX, F + y, MZ - 4, "pipe_hydro"); for (int x = MX - 1; x >= -60; x--) v.set(x, F + 6, MZ - 4, "pipe_hydro"); for (int z = MZ - 3; z <= MZ - 1; z++) v.set(-60, F + 6, z, "pipe_hydro"); for (int y = 5; y >= 4; y--) v.set(-60, F + y, MZ - 1, y == 5 ? "pipe_hydro" : "tank_cap");
    }

    // ------------------------------------------------------------------------------------------------ glass bell
    private static void bell(View v) {
        v.cells((x, z) -> {
            double r = Math.hypot(x - BX, z - BZ), a = Math.atan2(z - BZ, x - BX); if (r >= 4.6) return null; boolean rib = (x - BX) * (z - BZ) == 0 || Math.abs(Math.abs(x - BX) - Math.abs(z - BZ)) < 1;
            if (r >= 3.6) { boolean door = Math.abs(x - BX) == 4 && (x > BX ? z == BZ - 1 || z == BZ : z == BZ || z == BZ + 1); for (int y = 0; y < 5; y++) if (!door || y > 2) v.set(x, F + y, z, y == 4 || door ? y == 3 ? "strip_hydro[axis=z]" : "alu" : !door && y == 0 ? "ivory_panel" : rib && !(Math.abs(x - BX) == 4) ? "ivory" : "glass_clear"); v.set(x, F + 5, z, rib ? "ivory_slab" : null); }
            else { int y = r >= 2.7 ? 5 : r >= 1.5 ? 6 : 7; v.set(x, F + y, z, rib ? "ivory" : "glass_clear"); if (r >= 2.7 && v.get(x, F + 4, z) == null) {} }
            return null;
        });
        for (int x = BX - 1; x <= BX + 1; x++) for (int z = BZ - 1; z <= BZ + 1; z++) if (v.get(x, F + 7, z) == null) v.set(x, F + 7, z, "glass_clear");
        v.set(BX, F + 7, BZ, "strip_hydro"); v.set(BX, F + 8, BZ, "ivory"); v.set(BX, F + 9, BZ, "lantern"); v.set(BX, F + 6, BZ, "chandelier");
    }
    private static void inside(View v) {
        // two-tier racks along the curve, lit violet
        for (int[] q : new int[][]{{-2, -2}, {-1, -3}, {0, -3}, {1, -3}, {2, -2}, {3, 1}, {2, 2}}) rack(v, BX + q[0], BZ + q[1], q[1] < -1 ? "x" : "z");
        v.drawers(BX + 1, BZ + 3, "north", true); v.put(BX, BZ + 3, "counter_hydro[facing=north]"); v.put(BX, F + 1, BZ + 3, "monitor_hydro[facing=north]"); v.put(BX - 1, BZ + 3, "counter_hydro[facing=north]"); v.prop(BX - 1, F + 1, BZ + 3); v.shelf(BX - 2, F, BZ + 2, "east", false);
        v.put(BX - 3, BZ - 1, "tank_cap"); for (int y = 1; y < 4; y++) v.put(BX - 3, F + y, BZ - 1, "tank_life"); v.put(BX - 3, F + 4, BZ - 1, "tank_top");
    }
    private static void rack(View v, int x, int z, String ax) { v.put(x, z, "planter_ivory"); v.put(x, F + 1, z, (x + z) % 3 == 0 ? "fern" : "crop"); v.put(x, F + 2, z, "strip_lab[axis=" + ax + "]"); v.put(x, F + 3, z, "planter_wood"); air(v, x, F + 4, z, (x + z) % 2 == 0 ? "crop" : "flower_violet"); }

    // ------------------------------------------------------------------------------------------------ arcade below the ducts
    private static void arcade(View v) {
        for (int[] q : new int[][]{{-58, -14}, {-58, -10}, {-53, -14}, {-53, -10}, {-48, -14}, {-49, -10}, {-40, -18}, {-36, -18}, {-40, -14}, {-36, -15}, {-40, -5}, {-37, -5}}) {
            if (held(v, q[0], q[1]) || at(q[0], q[1]) == ' ') { v.bad("column", q[0], F, q[1], "reserved"); continue; }
            for (int y = 0; y < 8; y++) v.set(q[0], F + y, q[1], y == 0 ? "titanium" : y == 1 || y == 7 ? "ivory_panel" : y == 4 ? "strip_hydro" : "ivory");
            for (String f : Defs.DIRS) { int x = q[0] + View.dx(f), z = q[1] + View.dz(f); if (v.d.ducts.contains(Deck.key(x, 0, z)) && !held(v, x, z)) air(v, x, F + 7, z, "ivory_stairs[facing=" + View.opp(f) + ",half=top]"); }
        }
    }

    // ------------------------------------------------------------------------------------------------ planting from the plan
    private static final String[] LOW = {"fern", "flower_white", "fern", "crop", "flower_violet", "fern", "flower_magenta", "fern", "flower_amber"};
    private static void beds(View v) {
        v.cells((x, z) -> {
            char c = at(x, z); if ("bwHMVD".indexOf(c) < 0) return null; if (!v.free(x, F, z) || held(v, x, z)) return null;
            v.put(x, z, c == 'w' ? "planter_wood" : "planter_ivory"); int h = hash(x, z);
            if (c == 'b' || c == 'w') { v.put(x, F + 1, z, c == 'w' ? "crop" : LOW[h % 9]); return null; }
            String s = c == 'M' ? "leaves_magenta" : c == 'V' ? "leaves_violet" : c == 'D' ? h % 3 == 0 ? "leaves_green" : "leaves_deep" : h % 4 == 0 ? "leaves_green" : "leaves_deep"; int n = c == 'D' ? 4 + h % 3 : 2; for (int y = 1; y <= n; y++) air(v, x, F + y, z, y == n && c == 'D' && h % 2 == 0 ? "leaves_green" : s);
            return null;
        });
    }
    /** Furrows beside the galley door, watered by the boom. */
    private static void kitchen(View v) {
        for (int x = -50; x <= -46; x++) for (int z = -26; z <= -25; z++) if (v.free(x, F, z)) v.put(x, z, (x + z) % 3 == 0 ? "fern" : "crop");
        v.put(-51, -26, "greeble"); v.put(-51, F + 1, -26, "pipe_hydro"); v.put(-51, F + 2, -26, "greeble"); v.put(-51, F + 3, -26, "pipe_hydro"); for (int x = -50; x <= -46; x++) v.put(x, F + 3, -26, "pipe_hydro"); v.put(-51, F + 4, -26, "lantern"); v.put(-45, F + 3, -26, "tank_cap");
        for (int y = 0; y < 3; y++) v.put(-45, F + y, -26, "rod");
        v.hazard("irrigation", Hazard.Kind.WATER, new double[]{-50, F, -26, -45, F + 2.2, -25}, new double[]{.2, .06, 0}, 180, 30, 40, 0, 0);
        v.drawers(-49, -31, "south", true); v.put(-49, -30, "crate"); v.prop(-49, F + 1, -30); v.put(-43, -26, "crate"); v.prop(-43, F + 1, -26); v.put(-43, -27, "barrel"); v.weapon(-43, F + 1, -27);
    }
    /** Pressed plants and seed cards in the lee of the giant. */
    private static void herbarium(View v) {
        v.put(-63, -24, "bookcase[facing=south]"); v.put(-63, F + 1, -24, "bookcase[facing=south]"); v.put(-63, F + 2, -24, "planter_wood"); v.put(-63, F + 3, -24, "leaves_deep");
        v.shelf(-64, F, -21, "north", true); v.shelf(-64, F + 1, -21, "north", false); v.put(-64, F + 2, -21, "planter_wood"); v.put(-64, F + 3, -21, "fern"); v.put(-61, -21, "drawers[facing=north]"); v.prop(-61, F + 1, -21);
    }
    private static void thicket(View v) {
        v.put(-59, -35, "lantern");  mushroom(v, -53, -34, 3, "leaves_magenta"); mushroom(v, -60, -30, 4, "leaves_violet");
        v.put(-52, -33, "crate"); v.prop(-52, F + 1, -33); v.put(-59, -34, "stool"); v.put(-54, -35, "drawers[facing=west]"); v.weapon(-54, F + 1, -35);
        v.put(-58, -30, "bench[facing=north]"); v.put(-57, -30, "bench[facing=north]"); v.prop(-57, F + .57, -30);
    }
    /** Toadstool taller than a man; the cap keeps a knob so nothing can sit on it. */
    private static void mushroom(View v, int x, int z, int h, String cap) {
        if (!v.free(x, F, z)) return; for (int y = 0; y < h; y++) v.put(x, F + y, z, "ivory_rib"); for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) air(v, x + i, F + h, z + j, cap); air(v, x, F + h + 1, z, cap); air(v, x + 1, F + h - 1, z, "lantern");
    }
    private static void court(View v) {
        blossom(v, -47, -9);
        // flower stall under a striped awning
        for (int x = -43; x <= -41; x++) { v.put(x, -5, x == -42 ? "counter_hydro[facing=north]" : "planter_wood"); if (x == -42) v.prop(x, F + 1, -5); else v.put(x, F + 1, -5, x == -43 ? "flower_magenta" : "flower_amber"); for (int z = -5; z <= -4; z++) v.put(x, F + 3, z, x == -42 ? "ivory_slab" : "wall_hydro_slab"); }
        for (int x : new int[]{-44, -40}) { v.put(x, -4, x == -44 ? "barrel" : "crate"); } v.weapon(-44, F + 1, -4); v.prop(-40, F + 1, -4); for (int x : new int[]{-43, -41}) for (int y = 0; y < 3; y++) v.put(x, F + y, -4, "wood_dark"); v.put(-42, F + 2, -4, "lantern");
    }
    /** Low blossom tree that fits below the duct and turns the walk aside. */
    private static void blossom(View v, int x, int z) {
        for (int y = 1; y < 5; y++) v.set(x, F + y, z, "bark"); cloud(v, x, F + 5.4, z, 2.6, 1.5, 2.4, F + 4, F + 7, "leaves_magenta"); cloud(v, x + 1, F + 4.4, z - 1, 1.8, 1, 1.6, F + 4, F + 7, "leaves_magenta"); air(v, x, F + 5, z, "leaves_magenta");
    }
    private static void bowls(View v) {
        v.set(CX, F - 2, CZ, "ivory"); v.set(CX, F - 1, CZ, "ivory"); v.set(CX, F, CZ, "ivory_panel"); v.machine(CX, F + 1, CZ, "cascade");
    }
    /** Small things along the ways: seats at the water, a potting table, the forgotten lane behind the hedges. */
    private static void corners(View v) {
        v.put(-49, -16, "bench[facing=north]"); v.put(-48, -16, "bench[facing=north]"); v.prop(-48, F + .57, -16);
        v.put(-40, -19, "table_wood"); v.prop(-40, F + 1, -19); v.put(-41, -19, "planter_wood"); v.put(-41, F + 1, -19, "flower_magenta");
        v.put(-35, -18, "crate"); v.prop(-35, F + 1, -18); v.put(-34, -20, "barrel"); v.weapon(-34, F + 1, -20); v.put(-35, -21, "bench[facing=west]"); v.prop(-35, F + .57, -21);
        v.put(-53, -33, "bark"); v.prop(-53, F + 1, -33); v.put(-56, -31, "crate"); v.prop(-56, F + 1, -31); v.put(-57, -31, "barrel"); v.weapon(-57, F + 1, -31);
        v.put(-54, -9, "table_low"); v.prop(-54, F + .5, -9); v.put(-60, -18, "stool"); v.put(-61, -17, "bark"); v.prop(-61, F + 1, -17); v.shelf(-56, F, 2, "north", true);
        v.put(-39, -4, "locker_low[facing=north]"); v.weapon(-39, F + 1, -4); v.put(-37, -4, "crate"); v.prop(-37, F + 1, -4);
    }
    private static void hermit(View v) {
        v.put(-60, 3, "bench[facing=north]"); v.put(-59, 3, "bench[facing=north]"); v.prop(-59, F + .57, 3); v.put(-60, 4, "crate"); v.prop(-60, F + 1, 4);
    }
    /** The walk along the great windows. */
    private static void promenade(View v) {
        for (int[] q : new int[][]{{-66, -11}, {-66, -10}, {-66, -5}, {-66, -4}, {-65, -20}, {-65, -19}}) v.put(q[0], q[1], "bench[facing=east]"); v.prop(-66, F + .57, -11); v.prop(-66, F + .57, -4); v.prop(-65, F + .57, -19);
        v.put(-66, -8, "drawers[facing=east]"); v.weapon(-66, F + 1, -8); v.put(-66, -14, "locker_low[facing=east]"); v.prop(-66, F + 1, -14); v.put(-65, 0, "crate"); v.weapon(-65, F + 1, 0);
        for (int[] q : new int[][]{{-64, -15}, {-62, -10}, {-57, -9}, {-55, -14}, {-45, -16}, {-45, -18}, {-49, -8}}) if (v.free(q[0], F, q[1]) && !held(v, q[0], q[1])) { v.put(q[0], q[1], "wood_dark"); v.put(q[0], F + 1, q[1], "lantern"); }
    }

    // ------------------------------------------------------------------------------------------------ forest
    private static void trees(View v) {
        pine(v, -60, -32, 19); pine(v, -52, -31, 16);
        birch(v, -61, -16, 14); birch(v, -58, -16, 11); birch(v, -60, -10, 15); birch(v, -62, -18, 9);
        palm(v, -46, -7, 13, 1); palm(v, -40, -3, 11, -1); palm(v, -41, -16, 15, -1); palm(v, -57, 2, 14, 0);
        round(v, -62, -9, 9, "leaves_violet"); round(v, -58, 4, 8, "leaves_magenta"); round(v, -45, -29, 8, "leaves_green");
    }
    private static boolean spot(View v, int x, int z) { if (v.free(x, F, z) && !held(v, x, z) || is(v, x, F, z, "planter")) return true; v.bad("tree", x, F, z, "no ground"); return false; }
    private static void leaf(View v, int x, int y, int z, String s) { if (at(x, z) != ' ' && y < SKY - 1) air(v, x, y, z, s); }
    private static void stem(View v, int x, int z, int h, String s) { for (int y = 0; y < h; y++) if (v.get(x, F + y, z) == null || is(v, x, F + y, z, "leaves") || y > 0) v.set(x, F + y, z, s); }
    /** Conifer: whorls of dark needles that get narrower towards the tip. */
    private static void pine(View v, int x, int z, int h) {
        if (!spot(v, x, z)) return; stem(v, x, z, h - 1, "bark"); leaf(v, x, F + h - 1, z, "leaves_deep"); leaf(v, x, F + h, z, "leaves_deep");
        for (int y = 5; y < h; y++) { int k = h - y; double r = Math.min(3.3, .7 + k * .26) * (k % 3 == 0 ? 1 : k % 3 == 2 ? .72 : .45) + .3; for (int i = -3; i <= 3; i++) for (int j = -3; j <= 3; j++) if (Math.hypot(i, j) <= r && (Math.hypot(i, j) < r - .9 || v.rnd.nextInt(5) > 0)) leaf(v, x + i, F + y, z + j, y % 4 == 1 ? "leaves_green" : "leaves_deep"); }
    }
    /** White stem, airy crown in two or three small clouds. */
    private static void birch(View v, int x, int z, int h) {
        if (!spot(v, x, z)) return; stem(v, x, z, h, "ivory_rib"); cloud(v, x, F + h + .4, z, 2.4, 1.9, 2.4, F + 5, SKY - 2, "leaves_green"); cloud(v, x + 1.2, F + h - 2.6, z - 1, 1.9, 1.2, 1.8, F + 5, SKY - 2, "leaves_green"); cloud(v, x - 1.3, F + h - 4.4, z + .8, 1.6, 1, 1.6, F + 5, SKY - 2, "leaves_green"); leaf(v, x, F + h, z, "leaves_green");
    }
    private static void palm(View v, int x, int z, int h, int lean) {
        if (!spot(v, x, z)) return; for (int i = 0; i < h; i++) { int X = x + (i > h * 2 / 3 ? lean : 0); if (i > 0 || v.free(x, F, z)) v.set(X, F + i, z, "bark"); } int X = x + lean, Y = F + h; leaf(v, X, Y, z, "leaves_green");
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) { if (a == 0 && b == 0) continue; boolean dia = a != 0 && b != 0; int n = dia ? 3 : 4; for (int i = 1; i <= n; i++) leaf(v, X + a * i, Y + (i < 3 ? 1 : i == 3 ? 0 : -1), z + b * i, "leaves_green"); if (dia) leaf(v, X + a * 3, Y - 1, z + b * 3, "leaves_green"); else leaf(v, X + a, Y - 1, z + b, "vine_low"); }
    }
    private static void round(View v, int x, int z, int h, String s) {
        if (!spot(v, x, z)) return; stem(v, x, z, h, "bark"); tube(v, new double[][]{{x, h - 3, z, .5}, {x + 2, h, z + 1, .5}}); tube(v, new double[][]{{x, h - 2, z, .5}, {x - 2, h, z - 1, .5}});
        cloud(v, x + 1.6, F + h + .5, z + .8, 2.5, 1.7, 2.4, F + 5, SKY - 2, s); cloud(v, x - 1.6, F + h + .7, z - .8, 2.4, 1.6, 2.3, F + 5, SKY - 2, s); cloud(v, x, F + h + 1.9, z, 2, 1.4, 2, F + 5, SKY - 2, s);
    }

    // ------------------------------------------------------------------------------------------------ roof
    /** The glass roof is one great leaf: a lit midrib from the hall door to the windows, curved veins to both sides. */
    private static String vein(int x, int z) {
        double u = -36 - x, m = -9 - 5 * Math.sin(u * .085), w = z - m; if (Math.abs(w) < .75) return "strip_hydro[axis=x]"; if (Math.abs(w) < 1.7) return "ivory";
        double k = Math.floorMod((long) Math.floor(u + (w > 0 ? 2.5 : 0) - Math.pow(Math.abs(w), .86) * .95), 9L); return k == 0 ? "ivory" : null;
    }
    private static void roof(View v) {
        v.cells((x, z) -> {
            int r = Frame.rim(x, z); String s = vein(x, z); if (r < 2) return null; v.set(x, SKY, z, s == null ? "glass_clear" : s); v.set(x, SKY + 2, z, s == null ? "glass_clear" : "hull");
            if (s != null && v.get(x, SKY - 1, z) == null) v.set(x, SKY - 1, z, s.startsWith("strip") ? null : "ivory"); return null;
        });
    }
    /** The ducts read as hanging gardens: troughs and growth on their roofs, a thread of light along the lower edge, rods to the roof. */
    private static void duct(View v) {
        v.cells((x, z) -> {
            if (!v.d.ducts.contains(Deck.key(x, 0, z))) return null; int Y = Deck.DUCT + 3;
            for (String f : Defs.DIRS) {
                int X = x + View.dx(f), Z = z + View.dz(f), k = f.equals("north") || f.equals("south") ? x : z; if (at(X, Z) == ' ' || v.d.ducts.contains(Deck.key(X, 0, Z))) continue; int m = Math.floorMod(k * 5 + k / 4, 9);
                air(v, x, Y, z, m == 0 ? "ivory" : "planter_wood"); if (m == 0) { air(v, x, Y + 1, z, "lantern"); } else air(v, x, Y + 1, z, m < 4 ? "leaves_deep" : m < 6 ? "leaves_green" : m == 6 ? "flower_magenta" : m == 7 ? "leaves_violet" : "fern");
                int n = m < 6 ? m % 5 : 0; if (m > 0 && m < 6) air(v, X, Y, Z, "leaves_green"); for (int j = 1; j <= n; j++) air(v, X, Y - j, Z, j == n ? "vine_low" : "vine"); if (n < 4 && v.get(X, Deck.GRATE, Z) == null) v.set(X, Deck.GRATE, Z, "neon_hydro[facing=" + f + ",half=bottom]");
            }
            return null;
        });
        for (int[] q : new int[][]{{-55, -12}, {-49, -12}, {-43, -12}, {-38, -15}, {-38, -7}}) for (int s = -1; s <= 1; s += 2) { int x = q[0] + (q[0] == -38 ? s : 0), z = q[1] + (q[0] == -38 ? 0 : s); air(v, x, Deck.DUCT + 3, z, "titanium"); rodUp(v, x, Deck.DUCT + 4, z); }
    }
    private static void hanging(View v) {
        for (int[] b : new int[][]{{-42, -6, 10}, {-48, -4, 14}, {-61, -6, 15}, {-64, -13, 12}, {-55, -8, 12}, {-49, -30, 9}, {-43, -24, 11}, {-41, -28, 9}, {-65, 2, 11}, {-57, 0, 13}, {-52, 1, 10}, {-34, -21, 9}, {-63, -28, 13}, {-55, -35, 10}}) {
            int x = b[0], y = F + b[2], z = b[1]; if (at(x, z) == ' ' || !v.free(x, y, z) || v.get(x, y, z) != null || v.get(x, y + 1, z) != null) continue; v.set(x, y, z, "planter_wood"); for (String f : Defs.DIRS) { leaf(v, x + View.dx(f), y, z + View.dz(f), "leaves_deep"); if (at(x + View.dx(f), z + View.dz(f)) != ' ') vine(v, x + View.dx(f), y - 1, z + View.dz(f), 1 + v.rnd.nextInt(3)); } air(v, x, y - 1, z, "lantern"); v.set(x, y + 1, z, "leaves_green"); rodUp(v, x, y + 2, z);
        }
    }
    /** Climbers on the blind walls towards the other rooms, in drifts, with banners between them. */
    private static void walls(View v) {
        v.cells((x, z) -> {
            if (Frame.rim(x, z) != 1 || shore(x, z)) return null; double n = Math.sin(x * .5 + z * .31) + .6 * Math.sin(x * 1.3 - z * .9); if (n < -.35) return null; int top = F + 19 + hash(x, z) % 2, len = 3 + (int) (n * 5) + hash(z, x) % 4;
            for (int k = 0; k < len; k++) { int y = top - k; if (y < F + 6 || v.get(x, y, z) != null || !v.free(x, y, z) || v.wall(x, y, z) == null) break; v.set(x, y, z, k == len - 1 ? "vine_low" : k < 2 || (k + hash(x, z)) % 5 == 0 ? "leaves_deep" : (k + x) % 7 == 0 ? "leaves_magenta" : "vine"); } return null;
        });
    }
    /** Cells below the great windows. */
    private static boolean shore(int x, int z) { return x < -55 && Math.hypot(x + 14, z + 9) > 49; }

    /** Upper storeys are pictures: wherever three by three blocks of leaves, rock or roof lie flat in the open, something grows there. */
    private static void ledges(View v) {
        for (int pass = 0; pass < 4; pass++) for (int y = F + 3; y < SKY; y++) { int Y = y; v.cells((x, z) -> {
            for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) { if (v.get(x + i, Y, z + j) != null && Defs.boxes(v.get(x + i, Y, z + j)).length > 0 || v.get(x + i, Y + 1, z + j) != null && Defs.boxes(v.get(x + i, Y + 1, z + j)).length > 0) return null; Spec s = v.get(x + i, Y - 1, z + j); if (s == null || Defs.boxes(s).length == 0) return null; if (Y == Deck.DUCT + 3 && v.d.ducts.contains(Deck.key(x + i, 0, z + j))) return null; }
            Spec s = v.get(x, Y - 1, z); v.set(x, Y, z, s.def != null && s.def.id.startsWith("leaves") ? s.def.id : "leaves_deep"); return null; }); }
    }
    /** Keeps growth out of the way of what moves. */
    private static void clearing(View v, int cx, int cz, double r, int h) {
        for (int x = cx - 4; x <= cx + 4; x++) for (int z = cz - 4; z <= cz + 4; z++) if (Math.hypot(x - cx, z - cz) < r) for (int y = 1; y <= h; y++) { Spec s = v.get(x, F + y, z); if (s != null && s.def != null && (s.def.leaves || s.def.plant) && !v.d.ducts.contains(Deck.key(x, 0, z))) v.set(x, F + y, z, null); }
    }
    /** Undergrowth on what is still open lawn. */
    private static void lawn(View v) {
        v.cells((x, z) -> { if (at(x, z) != '.' || water(x, z) || v.get(x, F, z) != null || held(v, x, z) || !is(v, x, F - 1, z, "moss")) return null; double n = Math.sin(x * .55 + z * .23) + Math.sin(z * .61 - x * .31) + .5 * Math.sin(x * 1.7 + z * 1.3); int c = v.rnd.nextInt(6); if (n > -.2 && c < 4) v.set(x, F, z, c == 0 ? LOW[hash(x / 3, z / 3) % 9] : "fern"); return null; });
    }
}

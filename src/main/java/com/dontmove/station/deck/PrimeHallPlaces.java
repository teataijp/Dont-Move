package com.dontmove.station.deck;

/**
 * Everything in the Great Hall at human scale. Each quarter leans towards the pavilion behind it: a coffee terrace by the
 * Cafeteria, a quiet garden by Medical, a parcel market by Cargo, a water court by Life Support. Bays under the fore and aft
 * balconies are a bookshop, a chart room, a waiting room and a games room.
 */
final class PrimeHallPlaces {
    private static final int F = Deck.F, UP = View.UP;
    private PrimeHallPlaces() {}

    static void build(View v) {
        great(v, -11, -1, "leaves_magenta", 11, 1); great(v, 10, -1, "leaves_magenta", 12, 4); great(v, -12, 36, "leaves_amber", 11, 2); great(v, 11, 37, "leaves_amber", 12, 5);
        promenade(v); concierge(v); terrace(v); garden(v); market(v); court(v); bays(v); niches(v); balcony(v); upperTribune(v);
    }

    /** Each place stands on its own floor inside a dark hem. Null is the common floor of the hall. */
    static String ground(int x, int z) {
        double w = PrimeHall.rim(x, z); boolean west = x < 0, north = z < 18; int a = Math.min(x, PrimeHall.mx(x)), b = Math.min(z, PrimeHall.mz(z));
        if (a >= -28 && a <= -19 && b <= (north ? -2 : 1) && b >= -9 && a + b >= -33) { // the four quarters
            boolean hem = a == -19 || b == (north ? -2 : 1) || b == -9 || w < 1; if (hem) return "floor2_atrium";
            if (west && north) return (x + z & 1) == 0 ? "floor_cafeteria" : "floor2_cafeteria"; if (north) return Math.hypot(x - 21, z + 5) < 4.6 ? "floor2_medical" : "floor_medical";
            if (west) return Math.floorMod(x, 4) == 0 || Math.floorMod(z, 4) == 0 ? "floor2_cargo" : "floor_cargo"; return Math.floorMod(x + z, 4) == 0 ? "inlay_life" : Math.floorMod(x + z, 2) == 0 ? "floor2_life" : "floor_life";
        }
        if (a <= -10 && a >= -18 && b <= -10) return b == -10 ? "floor2_atrium" : west == north ? (z & 1) == 0 ? "wood" : "wood_dark" : north ? "floor2_comms" : (x + z & 1) == 0 ? "floor2_lounge" : "floor_lounge";
        if (a <= -26 && b >= 7 && b <= 10) return west && north ? "wood_dark" : west ? "floor2_cargo" : north ? "floor2_medical" : "floor2_life";
        if (a >= -28 && a <= -19 && b >= 2 && b <= 6) return b == 2 || b == 6 ? "floor2_atrium" : (x + z & 1) == 0 ? "ivory_tile" : null; // carpets of stone to the side doors
        if (a >= -14 && a <= -8 && b >= -4 && b <= 4 && z > 18) return (x + z & 1) == 0 ? "floor2_atrium" : "ivory_tile"; // round the southern trees
        return null;
    }

    // ------------------------------------------------------------------ helpers
    /** "id>facing" at a height. */
    private static void at(View v, int x, int y, int z, String s) { int i = s.indexOf('>'); v.put(x, y, z, i < 0 ? s : s.substring(0, i) + "[facing=" + s.substring(i + 1) + "]"); }
    private static void low(View v, int x, int z, String... s) { for (int i = 0; i < s.length; i++) at(v, x, F + i, z, s[i]); }
    private static void high(View v, int x, int z, String... s) { if (v.get(x, UP - 1, z) == null) { v.bad(s[0], x, UP, z, "no balcony"); return; } for (int i = 0; i < s.length; i++) at(v, x, UP + i, z, s[i]); }
    private static void stock(View v, int x, int y, int z, String f, boolean gun) { v.shelf(x, y, z, f, gun); }
    private static void chest(View v, int x, int y, int z, String f, boolean gun) { at(v, x, y, z, "drawers>" + f); if (gun) v.weapon(x, y + 1, z); else v.prop(x, y + 1, z); }
    private static void table(View v, int x, int y, int z, String id) { v.put(x, y, z, id); v.prop(x + .1, y + (id.equals("table_low") ? .5 : 1), z); }
    /** Table for two under a small lamp. */
    private static void pair(View v, int x, int z, boolean alongX) { table(v, x, F, z, "table_ivory"); if (alongX) { low(v, x - 1, z, "chair>east"); low(v, x + 1, z, "chair>west"); } else { low(v, x, z - 1, "chair>south"); low(v, x, z + 1, "chair>north"); } }
    /** Hedge in a stone trough, two or three high: closes the view, not the way. */
    private static void hedge(View v, int x0, int z0, int x1, int z1, String leaf) { for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) { low(v, x, z, "planter_ivory", leaf); if ((x + z & 1) == 0 || x0 != x1 && z0 != z1) v.put(x, F + 2, z, leaf); } }
    private static void lamp(View v, int x, int z) { low(v, x, z, "titanium", "ivory_rib", "ivory_rib", "lantern"); }
    private static void kiosk(View v, int x, int z, String f, boolean gun) {
        String s = View.cw(f); int a = View.dx(s), b = View.dz(s); low(v, x, z, "console_atrium>" + f); chest(v, x + a, F, z + b, f, gun); low(v, x - a, z - b, "titanium_panel", "screen_atrium", "titanium_slab");
    }

    // ------------------------------------------------------------------ trees
    /** A tree in proportion to the hall: forked trunk on a round bed, crown above the carriages. */
    private static void great(View v, int x, int z, String leaf, int h, int seed) {
        for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) { if (Math.abs(i) == 2 && Math.abs(j) == 2) continue; boolean rim = Math.abs(i) == 2 || Math.abs(j) == 2; v.put(x + i, z + j, rim ? "planter_ivory" : "moss"); if (i == 0 && j == 0) continue; int c = v.rnd.nextInt(8); v.put(x + i, F + 1, z + j, !rim && Math.abs(i) + Math.abs(j) == 1 ? c < 3 ? "bark" : "leaves_deep" : c < 4 ? "fern" : c == 4 ? "flower_white" : c == 5 ? "flower_violet" : c == 6 ? "flower_magenta" : "leaves_deep"); }
        for (int y = 1; y <= h; y++) v.put(x, F + y, z, "bark"); for (int y = 2; y < 6; y++) v.put(x + (seed & 1), F + y, z + 1 - (seed & 1), "bark");
        int top = F + h;
        for (int k = 0; k < 5; k++) { double a = k * 1.2566 + seed; for (int i = 1; i <= 4; i++) leaf(v, (int) Math.round(x + Math.cos(a) * i), top - 2 + i / 2 + (k & 1), (int) Math.round(z + Math.sin(a) * i), Math.abs(Math.cos(a)) > .7 ? "bark[axis=x]" : "bark[axis=z]"); }
        for (int l = 0; l < 9; l++) {
            double a = l * 2.4 + seed, q = l == 0 ? 0 : l < 6 ? 3.1 : 1.6, cx = x + Math.cos(a) * q, cz = z + Math.sin(a) * q, cy = top + (l == 0 ? 3 : l < 6 ? (l * 3 + seed) % 3 * .7 : 2.6), w = l == 0 ? 2.4 : 2.3;
            for (int X = (int) (cx - w - 1); X <= cx + w + 1; X++) for (int Z = (int) (cz - w - 1); Z <= cz + w + 1; Z++) for (int Y = (int) cy - 2; Y <= cy + 2; Y++) { double e = sq((X - cx) / w) + sq((Z - cz) / w) + sq((Y - cy) / 1.6); if (e < 1 && (e < .6 || v.rnd.nextInt(4) > 0)) leaf(v, X, Y, Z, leaf); }
        }
    }
    private static double sq(double a) { return a * a; }
    private static void leaf(View v, int x, int y, int z, String s) { if (y < 74 || v.get(x, y, z) != null || !PrimeHall.hall(x, z) || PrimeHall.shaft(x, z)) return; v.set(x, y, z, s); }

    // ------------------------------------------------------------------ the open middle
    private static void promenade(View v) {
        // lamps mark the two long axes
        for (int x : new int[]{-8, 7}) for (int z : new int[]{-9, 44}) lamp(v, x, z);
        // seats with their backs to the carriages, looking at the pool; the middle of each side axis stays open
        for (int s = 0; s < 2; s++) { int x = s == 0 ? -15 : 14, i = s == 0 ? -14 : 13; String f = s == 0 ? "east" : "west";
            for (int[] r : new int[][]{{14, 15}, {20, 21}}) { hedge(v, x, r[0], x, r[1], s == 0 ? "leaves_green" : "leaves_deep"); for (int z = r[0]; z <= r[1]; z++) low(v, i, z, "bench>" + f); } }
        kiosk(v, -8, 25, "south", true); kiosk(v, 7, 25, "south", false);
        // seats on the hems of the tree beds
        for (int x : new int[]{-12, -11, 9, 10}) low(v, x, 2, "bench>south"); for (int x : new int[]{-11, -10, 10, 11}) low(v, x, -4, "bench>north");
        chest(v, -13, F, 2, "south", true); chest(v, 12, F, 2, "south", false); chest(v, 9, F, -4, "north", true); low(v, -9, -4, "planter_ivory", "leaves_deep");
        // chess in the lee of the tribune, opposite its side stair
        for (int[] p : new int[][]{{-11, 32}, {-14, 33}}) { table(v, p[0], F, p[1], "table_wood"); low(v, p[0] - 1, p[1], "stool"); low(v, p[0] + 1, p[1], "stool"); }
        hedge(v, 14, 35, 14, 37, "leaves_deep"); low(v, -9, 37, "bench>east"); low(v, -9, 36, "bench>east"); low(v, 8, 36, "bench>west"); low(v, 8, 37, "bench>west"); chest(v, 8, F, 38, "west", true); low(v, -9, 38, "plant_pot");
    }
    /** Staffed desk below the tribune, opposite the way down to the tunnels. */
    private static void concierge(View v) {
        v.counter(1, 31, 4, 31, "north", 2); low(v, 0, 31, "titanium_panel", "screen_atrium", "titanium_slab"); v.put(4, F + 1, 31, "monitor_atrium[facing=south]"); v.put(2, F + 1, 31, "lantern");
        low(v, 0, 34, "rack_atrium>north", "rack_atrium>north"); stock(v, 1, F, 34, "north", true); stock(v, 1, F + 1, 34, "north", false); low(v, 2, 34, "bookcase>north", "bookcase>north"); stock(v, 3, F, 34, "north", false); stock(v, 3, F + 1, 34, "north", true); low(v, 4, 34, "locker>north", "locker>north"); low(v, 2, 32, "chair>north");
        for (int x = 0; x <= 4; x++) { v.put(x, F, 35, "titanium"); for (int y = 1; y < 5; y++) if (v.free(x, F + y, 35)) v.put(x, F + y, 35, y == 4 ? "panel_atrium" : y == 1 ? "ivory_panel" : "screen_atrium"); if (v.free(x, F + 4, 31)) v.put(x, F + 4, 31, x == 0 || x == 4 ? "ivory" : "screen_atrium"); }
        // the wall behind the way down
        for (int x = -7; x <= -1; x++) if (v.free(x, F, 35)) { low(v, x, 35, "planter_ivory", x % 2 == 0 ? "leaves_green" : "fern"); }
    }

    // ------------------------------------------------------------------ the four quarters outside the line
    private static void terrace(View v) {
        // coffee bar against the slanting wall, terrace tables in front
        for (int z = -7; z <= -3; z++) { low(v, -24, z, "counter_cafeteria>east"); if (z == -7 || z == -5) v.prop(-24, F + 1, z); if (z > -7) low(v, -23, z, "stool"); }
        v.put(-24, F + 1, -3, "lantern"); v.put(-24, F + 1, -6, "plant_pot");
        for (int i = 0; i < 4; i++) low(v, -25 - i, -7 + i, i == 1 ? "stove>south" : i == 2 ? "fridge>south" : "bottle_shelf>south", i == 2 ? "fridge>south" : "bottle_shelf>south"); stock(v, -29, F, -3, "south", true); stock(v, -29, F + 1, -3, "south", false);
        for (int z = -7; z <= -3; z++) if (v.free(-24, F + 4, z)) v.put(-24, F + 4, z, z % 2 == 0 ? "panel_cafeteria" : "screen_cafeteria"); v.put(-24, F + 3, -4, "lightline"); v.put(-24, F + 3, -5, "lightline"); v.put(-24, F + 3, -3, "lightline"); v.put(-24, F + 3, -7, "lightline");
        pair(v, -20, -4, false); pair(v, -19, -8, true); pair(v, -15, -9, true);
        hedge(v, -26, 0, -24, 0, "leaves_magenta"); low(v, -18, -1, "planter_ivory", "leaves_magenta", "leaves_magenta"); low(v, -18, 0, "planter_ivory", "leaves_deep"); low(v, -19, -2, "planter_ivory", "flower_amber");
    }
    private static void garden(View v) {
        // a mound of moss with a birch-like grove, seats turned away from the crowd
        for (int x = 19; x <= 23; x++) for (int z = -7; z <= -3; z++) { if (x == 19 && z == -7 || x == 21 && z == -7 || x == 23 && (z == -7 || z == -6) || x == 19 && z == -3) continue; boolean rim = x == 19 || x == 23 || z == -7 || z == -3 || x == 22 && z == -7; v.put(x, z, rim ? "planter_ivory" : "moss"); int c = v.rnd.nextInt(7); if (!(x == 21 && z == -5 || x == 20 && z == -4 || x == 22 && z == -4)) v.put(x, F + 1, z, c < 3 ? "fern" : c == 3 ? "flower_white" : c == 4 ? "flower_violet" : "leaves_deep"); }
        slim(v, 21, -5, 7, "leaves_green"); slim(v, 20, -4, 4, "leaves_green"); slim(v, 22, -4, 5, "leaves_deep");
        for (int z = -6; z <= -4; z++) low(v, 18, z, z == -5 ? "bench>west" : "bench>west"); low(v, 24, -4, "bench>east"); low(v, 24, -3, "bench>east"); chest(v, 24, F, -5, "east", true);
        // tea and first aid along the slanting wall
        stock(v, 28, F, -3, "south", true); stock(v, 28, F + 1, -3, "south", false); low(v, 27, -4, "drawers>south"); v.prop(27, F + 1, -4); low(v, 26, -5, "sink>south"); low(v, 25, -6, "counter_medical>south"); v.prop(25, F + 1, -6); low(v, 24, -7, "planter_ivory", "leaves_magenta", "leaves_magenta");
        hedge(v, 23, 0, 25, 0, "leaves_green"); low(v, 17, -1, "planter_ivory", "leaves_green", "leaves_green"); low(v, 17, 0, "planter_ivory", "leaves_deep");
    }
    private static void slim(View v, int x, int z, int h, String leaf) {
        for (int y = 1; y <= h; y++) v.put(x, F + y, z, y < 3 || y < h - 2 && y % 2 == 0 ? "bark" : leaf); if (h < 5) return;
        for (int y = 3; y < h; y++) for (String f : Defs.DIRS) { int X = x + View.dx(f), Z = z + View.dz(f); if ((y < h - 1 || v.rnd.nextBoolean()) && v.rnd.nextInt(4) > 0 && v.free(X, F + y, Z) && !PrimeHall.gallery(X, Z) && !PrimeHall.swept(X, Z)) v.put(X, F + y, Z, leaf); }
    }
    private static void market(View v) {
        // freight samples and a parcel counter below the south-west balcony
        v.container(-29, F, 36, -27, 37, "yellow", "east"); v.container(-29, F + 2, 36, -28, 37, "white", "east"); v.container(-26, F, 40, -24, 41, "teal", "east");
        low(v, -25, 38, "crate", "crate"); low(v, -26, 38, "crate"); v.prop(-26, F + 1, 38); low(v, -24, 42, "crate"); v.weapon(-24, F + 1, 42); low(v, -23, 42, "barrel"); low(v, -23, 43, "crate", "crate"); low(v, -22, 43, "barrel");
        for (int z = 35; z <= 38; z++) { low(v, -22, z, "counter_cargo>west"); if (z % 2 == 1) v.prop(-22, F + 1, z); } v.put(-22, F + 1, 36, "monitor_cargo[facing=east]"); v.put(-22, F + 1, 38, "lantern"); for (int z = 35; z <= 38; z++) low(v, -20, z, z == 36 ? "rack_cargo>west" : "bookcase>west", z == 36 ? "rack_cargo>west" : "bookcase>west");
        low(v, -19, 36, "bench>east"); low(v, -19, 35, "bench>east"); chest(v, -19, F, 37, "east", true);
        hedge(v, -19, 43, -18, 43, "leaves_amber"); low(v, -20, 44, "barrel"); low(v, -21, 44, "crate"); v.prop(-21, F + 1, 44);
    }
    private static void court(View v) {
        // lit water columns between low troughs of green
        for (int[] p : new int[][]{{26, 38}, {24, 41}, {22, 43}}) { low(v, p[0], p[1], "titanium_panel", "tank_life", "tank_life", "tank_cap"); for (String f : new String[]{"west", "east"}) { int X = p[0] + View.dx(f); if (v.free(X, F, p[1])) low(v, X, p[1], "planter_ivory", "fern"); } }
        for (int z = 35; z <= 37; z++) { low(v, 23, z, "planter_ivory", z == 36 ? "leaves_deep" : "leaves_green", z == 36 ? "leaves_deep" : "partition"); low(v, 22, z, "bench>west"); low(v, 24, z, "bench>east"); }
        chest(v, 23, F, 38, "west", true); low(v, 20, 36, "table_low"); v.prop(20, F + .5, 36); low(v, 20, 35, "table_low"); v.put(20, F + 1, 35, "plant_pot"); low(v, 18, 35, "chair>east"); low(v, 18, 36, "chair>east");
        stock(v, 28, F, 38, "north", true); stock(v, 28, F + 1, 38, "north", false); low(v, 27, 39, "locker>north", "locker>north");
        hedge(v, 17, 43, 18, 43, "leaves_deep"); low(v, 19, 44, "bench>north"); low(v, 20, 44, "bench>north");
    }

    // ------------------------------------------------------------------ bays under the fore and aft balconies
    private static void bays(View v) {
        // bookshop: walls of books, one stack across the room, a reading corner
        for (int x = -18; x <= -10; x++) { if (x == -14) { chest(v, x, F, -14, "south", true); continue; } if (x == -12 || x == -17) { stock(v, x, F, -14, "south", x == -12); stock(v, x, F + 1, -14, "south", false); } else low(v, x, -14, "bookcase>south", "bookcase>south"); v.put(x, F + 2, -14, x % 3 == 0 ? "plant_pot" : "ivory_slab"); }
        for (int z = -12; z <= -11; z++) { low(v, -16, z, "bookcase>west", "bookcase>west"); low(v, -15, z, "bookcase>east", "bookcase>east"); } low(v, -12, -11, "sofa_atrium>north"); low(v, -11, -11, "sofa_atrium>north"); v.rug(-13, -13, -10, -12); low(v, -10, -11, "drawers>north"); v.put(-10, F + 1, -11, "lantern");
        // chart room: screens over a bank of consoles, a plotting table
        for (int x = 9; x <= 17; x++) { low(v, x, -14, x == 11 || x == 15 ? "rack_atrium>south" : "console_atrium>south"); if (x == 11 || x == 15) v.put(x, F + 1, -14, "rack_atrium[facing=south]"); else v.put(x, F + 1, -14, "monitor_atrium[facing=south]"); }
        for (int x = 11; x <= 14; x++) { low(v, x, -12, x == 11 || x == 14 ? "titanium_panel" : "screen_atrium"); } v.prop(11, F + 1, -12); v.weapon(14, F + 1, -12); v.put(12, F + 1, -12, "glass_frost"); v.put(13, F + 1, -12, "glass_frost"); low(v, 10, -12, "chair>east"); low(v, 15, -12, "chair>west"); v.screen(16, -11, 16, -10, 3); chest(v, 10, F, -10, "south", false); low(v, 11, -10, "planter_ivory", "leaves_green", "leaves_green");
        // waiting room: lockers, two sofas back to back
        for (int x = -18; x <= -10; x++) if (x % 4 == 0) { stock(v, x, F, 49, "north", x == -16); stock(v, x, F + 1, 49, "north", false); } else low(v, x, 49, "locker>north", "locker>north");
        v.rug(-17, 45, -10, 47); v.sofa(-16, 46, -13, 46, "south"); table(v, -15, F, 47, "table_low"); low(v, -11, 46, "planter_ivory", "leaves_deep", "leaves_deep"); low(v, -11, 47, "chair>west"); chest(v, -12, F, 46, "south", true); low(v, -18, 46, "barrel");
        // games room: cabinets on the wall, card tables
        for (int x = 9; x <= 17; x++) { if (x == 13) { stock(v, x, F, 49, "north", true); stock(v, x, F + 1, 49, "north", false); continue; } String c = x % 2 == 0 ? "pink" : "lime"; if (x == 10 || x == 16) low(v, x, 49, "booth>north"); else low(v, x, 49, "arcade_" + c + "_low>north", "arcade_" + c + ">north"); }
        v.rug(9, 45, 17, 47); table(v, 15, F, 46, "table_wood"); low(v, 14, 46, "stool_dark"); low(v, 16, 46, "stool_dark"); table(v, 11, F, 46, "table_wood"); low(v, 10, 46, "stool_dark"); low(v, 11, 45, "stool_dark"); v.divider(13, 45, 13, 47);
        // light over each bay
        for (int x : new int[]{-16, -11, 10, 15}) for (int z : new int[]{-12, 47}) v.set(x, UP - 1, z, "lamp_warm");
    }
    /** Alcoves between the side doors and the portals, behind the stairs. */
    private static void niches(View v) {
        // reading alcove
        for (int z = 7; z <= 10; z++) low(v, -30, z, z == 8 ? "bookcase>east" : "bookcase>east", "bookcase>east"); v.sofa(-26, 7, -26, 9, "west"); table(v, -28, F, 8, "table_low"); low(v, -26, 10, "drawers>west"); v.weapon(-26, F + 1, 10); v.rug(-29, 7, -27, 10); v.put(-30, F + 3, 8, "sconce[facing=east]");
        // apothecary
        for (int z = 7; z <= 10; z++) if (z % 2 == 0) low(v, 29, z, "rack_medical>west", "rack_medical>west"); else { stock(v, 29, F, z, "west", z == 9); stock(v, 29, F + 1, z, "west", false); } low(v, 25, 7, "bench>east"); low(v, 25, 8, "bench>east"); low(v, 25, 9, "planter_ivory", "leaves_magenta", "leaves_magenta"); low(v, 25, 10, "drawers>east"); v.prop(25, F + 1, 10);
        // crew lockers
        for (int z = 25; z <= 28; z++) if (z == 27) { stock(v, -30, F, z, "east", true); stock(v, -30, F + 1, z, "east", false); } else low(v, -30, z, "locker>east", "locker>east"); low(v, -26, 26, "bench>west"); low(v, -26, 27, "bench>west"); low(v, -26, 25, "crate"); v.prop(-26, F + 1, 25); low(v, -26, 28, "barrel");
        // aquarium wall
        for (int z = 25; z <= 28; z++) { low(v, 29, z, "titanium_panel", "water_block", "water_block", "titanium_panel"); } v.set(29, F + 1, 26, "tank_life"); v.set(29, F + 2, 26, "tank_life"); v.sofa(25, 25, 25, 27, "east"); chest(v, 25, F, 28, "east", true); table(v, 27, F, 26, "table_low");
        // the backs of the stairs: timber, screens and a cabinet front instead of bare stone
        for (int z = 7; z <= 9; z++) for (int y = F + 2; y <= F + 3; y++) { v.set(-25, y, z, y == F + 2 ? "wood" : "wood_dark"); v.set(24, y, z, z == 8 ? "screen_medical" : "panel_medical"); v.set(-25, y, z + 19, z == 8 ? "screen_cargo" : "panel_cargo"); v.set(24, y, z + 19, "screen_life"); }
    }

    // ------------------------------------------------------------------ balconies
    private static void balcony(View v) {
        // north-west: a bar with the best view of the pendulum
        for (int x = -16; x <= -12; x++) { high(v, x, -14, x % 2 == 0 ? "bottle_shelf>south" : "drawers>south"); if (x % 2 != 0) { if (x == -13) v.weapon(x, UP + 1, -14); else v.prop(x, UP + 1, -14); } high(v, x, -12, "counter_atrium>south"); if (x != -14) v.prop(x, UP + 1, -12); } v.put(-14, UP + 1, -12, "lantern"); high(v, -15, -11, "stool"); high(v, -13, -11, "stool"); high(v, -10, -14, "planter_ivory", "leaves_magenta", "leaves_magenta");
        // north-east: observation seats
        v.put(11, UP, -14, "sofa_atrium_arm[facing=south]"); high(v, 12, -14, "sofa_atrium>south"); high(v, 13, -14, "sofa_atrium_arm>south"); high(v, 12, -12, "table_low"); v.prop(12, UP + .5, -12); high(v, 15, -14, "console_atrium>south"); high(v, 16, -14, "drawers>south"); v.weapon(16, UP + 1, -14); high(v, 9, -14, "planter_ivory", "leaves_green", "leaves_green");
        // slanting walks: planters and telescopes in the steps of the wall
        for (int s = 0; s < 2; s++) for (int t = 0; t < 2; t++) for (int k = 0; k < 4; k++) { int x = -20 - k * 2, z = -11 + k * 2; if (s == 1) x = PrimeHall.mx(x); if (t == 1) z = PrimeHall.mz(z); if (t == 1 && k > 0 || PrimeHall.rim(x, z) > 1.6 || !v.free(x, UP, z)) continue; if (k == 1) { high(v, x, z, "console_atrium>" + (s == 0 ? "east" : "west")); } else { high(v, x, z, "planter_ivory", (s + t + k) % 3 == 0 ? "leaves_magenta" : (s + k) % 2 == 0 ? "leaves_green" : "leaves_deep"); if (k % 2 == 0 && v.free(x, UP + 2, z)) v.put(x, UP + 2, z, "leaves_green"); } }
        // west walk: library above the door, seats beside the stair heads
        for (int z = 3; z <= 5; z++) high(v, -30, z, "bookcase>east", "bookcase>east"); high(v, -30, 7, "bench>east"); high(v, -30, 8, "bench>east"); high(v, -30, 9, "drawers>east"); v.weapon(-30, UP + 1, 9); high(v, -27, 3, "chair>west"); high(v, -30, 10, "planter_ivory", "leaves_deep", "leaves_deep");
        high(v, -30, 26, "shelf>east"); v.prop(-29.9, UP + .1, 26); v.prop(-29.9, UP + .57, 26); high(v, -30, 27, "bench>east"); high(v, -30, 28, "bench>east"); high(v, -30, 31, "planter_ivory", "leaves_amber", "leaves_amber"); high(v, -30, 32, "sofa_atrium_arm>east"); high(v, -30, 33, "sofa_atrium_arm>east"); high(v, -28, 32, "table_low"); v.prop(-28, UP + .5, 32);
        // east walk
        for (int z = 3; z <= 5; z++) high(v, 29, z, z == 4 ? "console_atrium>west" : "rack_atrium>west"); high(v, 29, 7, "planter_ivory", "leaves_magenta", "leaves_magenta"); high(v, 29, 8, "drawers>west"); v.prop(29, UP + 1, 8); high(v, 29, 9, "bench>west");
        high(v, 29, 26, "bench>west"); high(v, 29, 27, "drawers>west"); v.weapon(29, UP + 1, 27); high(v, 29, 28, "planter_ivory", "leaves_green", "leaves_green"); high(v, 29, 31, "sofa_atrium_arm>west"); high(v, 29, 32, "sofa_atrium>west"); high(v, 29, 33, "sofa_atrium_arm>west"); high(v, 27, 32, "table_low"); v.prop(27, UP + .5, 32);
        // aft: writing desks to the west, a tea corner to the east
        for (int x : new int[]{-16, -13}) { high(v, x, 48, "table_wood"); v.prop(x, UP + 1, 48); high(v, x - 1, 48, "chair>east"); } high(v, -11, 49, "bookcase>north", "bookcase>north"); high(v, -10, 49, "drawers>north"); v.weapon(-10, UP + 1, 49); high(v, -18, 49, "planter_ivory", "leaves_amber", "leaves_amber");
        for (int x = 10; x <= 13; x++) { high(v, x, 49, x == 11 ? "sink>north" : "counter_atrium>north"); if (x != 11) v.prop(x, UP + 1, 49); } high(v, 15, 48, "table_ivory"); v.prop(15, UP + 1, 48); high(v, 14, 48, "chair>east"); high(v, 16, 48, "chair>west"); high(v, 17, 49, "planter_ivory", "leaves_magenta", "leaves_magenta");
        for (int z : new int[]{2, 6, 25, 29, 34}) for (int x : new int[]{-30, 29}) if (v.free(x, UP + 3, z) && !v.d.ducts.contains(Deck.key(x, 0, z)) && v.wall(x, UP + 3, z) != null) v.onWall(x, UP + 3, z, "sconce");
        for (int z : new int[]{-14, 49}) for (int x : new int[]{-15, -9, 8, 14}) if (v.free(x, UP + 3, z) && v.wall(x, UP + 3, z) != null) v.onWall(x, UP + 3, z, "sconce");
        // greens trail from the edge beam
        for (int x = -29; x < 29; x++) for (int z = -13; z < 49; z++) if (PrimeHall.open(x, z) && !PrimeHall.swept(x, z) && !PrimeHall.shaft(x, z) && !v.d.stairs.contains(Deck.key(x, 0, z))) for (String f : Defs.DIRS) { int X = x + View.dx(f), Z = z + View.dz(f); if (!PrimeHall.gallery(X, Z) || PrimeHall.glass(X, Z)) continue; if (Math.floorMod(x * 7 + z * 11, 17) < 6 && v.free(x, UP - 1, z)) PrimeHall.vine(v, x, UP - 1, z, 1 + v.rnd.nextInt(3)); break; }
    }
    private static void upperTribune(View v) {
        // two boxes either side of the axis, the middle free for the view
        high(v, -7, 31, "console_atrium>south"); high(v, -7, 32, "planter_ivory", "leaves_deep", "leaves_deep"); high(v, -6, 34, "sofa_atrium_arm>north"); high(v, -5, 34, "sofa_atrium>north"); high(v, -4, 34, "sofa_atrium_arm>north"); high(v, -5, 32, "table_low"); v.prop(-5, UP + .5, 32); high(v, -7, 34, "drawers>north"); v.weapon(-7, UP + 1, 34);
        high(v, 3, 31, "console_atrium>south"); high(v, 4, 31, "drawers>south"); v.prop(4, UP + 1, 31); high(v, 4, 34, "planter_ivory", "leaves_magenta", "leaves_magenta"); high(v, 5, 34, "bench>north");
    }
}

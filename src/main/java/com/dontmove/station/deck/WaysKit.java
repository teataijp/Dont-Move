package com.dontmove.station.deck;

/** Street furniture and wall groups, one letter per item. */
final class WaysKit {
    static final int F = Deck.F, UP = View.UP;
    private WaysKit() {}

    static String face(String id, String f) { return id + "[facing=" + f + "]"; }
    // ------------------------------------------------------------------ rows of furniture
    /** One piece per letter, standing on y and looking at f. See the switch for the alphabet. */
    static void item(View v, int x, int y, int z, String f, char c, String k) {
        switch (c) {
            case '.', '#', ' ' -> {}
            case 'b' -> v.put(x, y, z, face("bench", f));
            case 'o' -> v.put(x, y, z, face("sofa_" + k, f));
            case 'h' -> v.put(x, y, z, face("chair", f));
            case 's' -> { v.shelf(x, y, z, f, false); }
            case 'S' -> { v.shelf(x, y, z, f, true); v.shelf(x, y + 1, z, f, false); }
            case 'd', 'D' -> { v.put(x, y, z, face("drawers", f)); if (c == 'D') v.weapon(x, y + 1, z); else v.prop(x, y + 1, z); }
            case 'C' -> { v.put(x, y, z, face("counter_" + k, f)); v.prop(x, y + 1, z); }
            case 'n' -> v.put(x, y, z, face("counter_" + k, f));
            case 'k' -> { v.put(x, y, z, face("bookcase", f)); v.put(x, y + 1, z, face("bookcase", f)); }
            case 'w' -> { v.put(x, y, z, face("bottle_shelf", f)); v.put(x, y + 1, z, face("bottle_shelf", f)); }
            case 'l' -> { v.put(x, y, z, face("locker", f)); v.put(x, y + 1, z, face("locker", f)); }
            case 'c' -> v.put(x, y, z, face("console_" + k, f));
            case 'm' -> { v.put(x, y, z, face("rack_" + k, f)); v.put(x, y + 1, z, "screen_" + k); }
            case 'r' -> { v.put(x, y, z, face("rack_" + k, f)); v.put(x, y + 1, z, face("rack_" + k, f)); }
            case 'p' -> { v.put(x, y, z, "planter_ivory"); v.put(x, y + 1, z, "leaves_green"); if (y == F) v.put(x, y + 2, z, "leaves_deep"); }
            case 'v' -> { v.put(x, y, z, "planter_ivory"); v.put(x, y + 1, z, "leaves_magenta"); if (y == F) v.put(x, y + 2, z, "leaves_magenta"); }
            case 'y' -> { v.put(x, y, z, "planter_ivory"); v.put(x, y + 1, z, "leaves_amber"); if (y == F) v.put(x, y + 2, z, "leaves_amber"); }
            case 'f' -> { v.put(x, y, z, "planter_ivory"); v.put(x, y + 1, z, new String[]{"flower_magenta", "fern", "flower_white", "flower_violet", "fern"}[Math.floorMod(x * 3 + z * 7, 5)]); }
            case 'g' -> { v.put(x, y, z, "planter_ivory"); v.put(x, y + 1, z, "leaves_deep"); }
            case 't' -> { v.put(x, y, z, "table_ivory"); v.put(x, y + 1, z, "lantern"); }
            case 'e' -> { v.put(x, y, z, "table_low"); v.prop(x, y + .5, z); }
            case 'T' -> { v.put(x, y, z, "table_ivory"); v.prop(x, y + 1, z); }
            case 'x' -> v.put(x, y, z, "crate");
            case 'X' -> { v.put(x, y, z, "crate"); v.put(x, y + 1, z, "crate"); }
            case 'B' -> v.put(x, y, z, "barrel");
            case 'q' -> { v.put(x, y, z, "tank_cap"); for (int i = 1; i < 5; i++) v.put(x, y + i, z, "tank_" + (k.equals("lab") || k.equals("medical") || k.equals("life") || k.equals("waste") || k.equals("reactor") ? k : "life")); v.put(x, y + 5, z, "tank_top"); }
            case 'L' -> { v.put(x, y, z, "titanium"); v.put(x, y + 1, z, "strip_" + k); v.put(x, y + 2, z, "strip_" + k); v.put(x, y + 3, z, "titanium_slab"); }
            case 'P' -> { v.put(x, y, z, "panel_" + k); v.put(x, y + 1, z, "partition"); v.put(x, y + 2, z, "partition"); }
            case 'W' -> { v.put(x, y, z, "titanium"); v.put(x, y + 1, z, "screen_" + k); v.put(x, y + 2, z, "screen_" + k); v.put(x, y + 3, z, "panel_" + k); }
            case 'M' -> { v.put(x, y, z, "planter_ivory"); v.put(x, y + 1, z, "moss"); v.put(x, y + 2, z, "moss"); v.put(x, y + 3, z, "ivory_slab"); }
            default -> v.bad("item " + c, x, y, z, "unknown letter");
        }
    }
    /** A run of pieces in the direction (dx, dz). */
    static void row(View v, int x, int y, int z, int dx, int dz, String f, String k, String s) { for (int i = 0; i < s.length(); i++) item(v, x + dx * i, y, z + dz * i, f, s.charAt(i), k); }



}

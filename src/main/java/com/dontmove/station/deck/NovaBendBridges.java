package com.dontmove.station.deck;

import static com.dontmove.station.deck.NovaBendKit.*;

/** The five little bridges. Their floor is almost all doorway and grate, so each lives from its two window ends, its glass floor and its ceiling. */
final class NovaBendBridges {
    private NovaBendBridges() {}

    /** x0..x1 by z0..z1 with doors on both long sides at d0..d1 and a grate at gx, gz. */
    private record Span(View v, String name, int x0, int x1, int z0, int z1, int d0, int d1, int gx, int gz, String k) {
        boolean grate(int x, int z) { return Math.abs(x - gx) < 2 && Math.abs(z - gz) < 2; }
        boolean duct(int x, int z) { return NovaBendKit.duct(v, x, z); }
        void end(int z, String f, String items) { for (int i = 0; i < items.length(); i++) PrimeWaysKit.item(v, x0 + i, F, z, f, items.charAt(i), k); }
        void bones(String body, String trim, String light) {
            for (int x = x0 - 1; x <= x1 + 1; x++) for (int z = z0 - 1; z <= z1 + 1; z++) {
                boolean in = View.inZone(x, z, name);
                if (!in) { // walls: panelling with a line of light at lintel height
                    for (int y = F + 1; y < F + 12; y++) { Spec b = v.get(x, y, z); if (b == null || b.def == null || !b.opaque()) continue; String id = b.def.id; if (!id.equals("wall_atrium") && !id.equals("panel_atrium") && !id.equals("strip_atrium")) continue; int h = y - F; v.set(x, y, z, h == 6 && !(z < z0 || z > z1) ? "strip_" + light + "[axis=z]" : h == 1 ? trim.equals("titanium_panel") && k.equals("cargo") ? "hazard" : trim : h == 5 || h == 11 ? trim : body); }
                    continue;
                }
                boolean mid = z >= d0 && z <= d1, rim = x == x0 || x == x1; v.set(x, F + 12, z, duct(x, z) ? trim : rim ? trim : "lamp_warm");
                if (duct(x, z) && !grate(x, z)) soft(v, x, 71, z, z == gz - 2 || z == gz + 2 ? "strip_" + light + "[axis=x]" : trim);
                // stars underfoot, framed
                if (mid && !rim) { for (int y = F - 2; y > F - 10; y--) v.set(x, y, z, null); v.set(x, F - 1, z, "glass_clear"); } else v.floor(x, z, mid ? (z == gz ? "inlay_" + k : trim.startsWith("wood") ? "wood_dark" : "titanium_tile") : "floor2_" + k);
            }
        }
    }

    static void build(View v) { captain(v); signal(v); ember(v); freight(v); harbour(v); }

    /** Charts and a ship in full sail on the way from the bridge to the signal room. */
    private static void captain(View v) {
        Span s = new Span(v, "Captain's Bridge", 6, 9, -54, -48, -53, -49, 8, -51, "command"); s.bones("wood", "wood_dark", "command");
        s.end(-54, "south", "kCDk"); s.end(-48, "north", "yobf");
        // the ship hangs in the window over the chart table
        int z = -54, y = F + 4; v.put(6, y, z, "wood_stairs[facing=east,half=top]"); v.put(7, y, z, "wood_dark"); v.put(8, y, z, "wood_dark"); v.put(9, y, z, "wood_stairs[facing=west,half=top]");
        for (int i = 1; i < 6; i++) { v.put(7, y + i, z, i == 2 || i == 4 ? "ivory_slab[type=bottom]" : "rod"); if (i < 5) v.put(8, y + i, z, i == 1 || i == 3 ? "ivory_slab[type=top]" : "rod"); }
        v.pendant(7, F + 8, -48); v.pendant(8, F + 6, -48);
    }
    /** Two masts of different height listen out of one window, a listener's seat faces the other. */
    private static void signal(View v) {
        Span s = new Span(v, "Signal Bridge", 36, 39, -46, -40, -45, -41, 38, -43, "comms"); s.bones("titanium_tile", "titanium_panel", "comms");
        s.end(-46, "south", "r..m"); s.end(-40, "north", "pcDh");
        for (int i = 0; i < 2; i++) for (int y = 0; y < 10 - i * 4; y++) v.put(37 + i, F + y, -46, y == 0 ? "titanium" : y == 9 - i * 4 ? "strip_comms" : y % 3 == 0 ? "strip_comms" : "ivory_rib[axis=y]");
    }
    /** A bed of embers behind the window rail and a warm seat across from it. */
    private static void ember(View v) {
        Span s = new Span(v, "Ember Bridge", 15, 19, 42, 48, 43, 47, 17, 46, "reactor"); s.bones("titanium_tile", "titanium_panel", "reactor");
        for (int x = 15; x <= 19; x++) { v.put(x, F, 42, x == 15 || x == 19 ? "titanium" : "hotplate"); int h = new int[]{5, 1, 3, 2, 7}[x - 15]; for (int y = 1; y <= h; y++) v.put(x, F + y, 42, x == 15 || x == 19 ? y == h ? "titanium_panel" : "strip_reactor" : "leaves_amber"); }
        s.end(48, "north", "ybobD");
    }
    /** Boxes on their way from the hold to the street. */
    private static void freight(View v) {
        Span s = new Span(v, "Freight Passage", 22, 27, 25, 32, 26, 30, 25, 28, "cargo"); s.bones("titanium_tile", "titanium_panel", "cargo");
        v.container(22, F, 25, 24, 25, "rust", "south"); v.container(22, F + 2, 25, 23, 25, "teal", "south"); v.put(25, 25, "crate"); v.put(26, 25, "barrel"); PrimeWaysKit.item(v, 27, F, 25, "south", 'D', "cargo");
        v.container(24, F, 32, 27, 32, "yellow", "north"); v.container(26, F + 2, 32, 27, 32, "white", "north"); PrimeWaysKit.item(v, 22, F, 32, "north", 'S', "cargo"); v.put(23, 32, "crate");
    }
    /** A rowing boat laid up under lanterns, and a tank of harbour water with light in it. */
    private static void harbour(View v) {
        Span s = new Span(v, "Harbour Bridge", -28, -25, 17, 23, 18, 22, -26, 21, "lounge"); s.bones("wood", "wood_dark", "lounge");
        s.end(17, "south", "BsDf"); int y = F + 5; v.put(-28, y, 17, "wood_stairs[facing=east,half=top]"); v.put(-27, y, 17, "wood_dark"); v.put(-26, y, 17, "wood_dark"); v.put(-25, y, 17, "wood_stairs[facing=west,half=top]"); v.put(-27, y + 1, 17, "lantern"); for (int i = 1; i < 6; i++) v.put(-26, y + i, 17, "rod");
        for (int x = -28; x <= -25; x++) { boolean end = x == -28 || x == -25; v.put(x, F, 23, "wood_dark"); for (int h = 1; h < 5; h++) v.put(x, F + h, 23, end ? "wood_dark" : h == 4 ? "wood_dark" : "water_block"); }
    }
}

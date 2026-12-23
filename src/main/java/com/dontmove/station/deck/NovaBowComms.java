package com.dontmove.station.deck;

/**
 * Communications: a listening room. The signal choir sings under the bow window, the transmitter mast stands on its island in
 * the south-west, the calibration stage with its thick wall is the theatre in the middle and hides the reader corridor behind.
 */
final class NovaBowComms {
    private static final int F = View.F, C = F + 14, PX = 25, PZ = -45;
    private static View v;
    private NovaBowComms() {}

    static void build(View view) {
        v = view; PrimeBow.noBeams(v);
        calibration(); beams(); choir(); mast(); dish(); receiver(); dials(); theatre(); reader();
        ceiling(); floor();
    }
    private static void soft(int x, int y, int z, String s) { if (Frame.zone(x, z) != null && v.free(x, y, z)) v.set(x, y, z, s); }

    // ---- the pad on its stage and the thick wall behind it; the geometry between pad, monitor and reader is the ship's
    private static void calibration() {
        for (int x = 0; x < 3; x++) for (int z = 0; z < 3; z++) {
            String s = x == 1 && z == 1 ? "pad_centre" : x == 1 ? "pad_arrow[facing=" + (z == 0 ? "north" : "south") + "]" : z == 1 ? "pad_arrow[facing=" + (x == 0 ? "west" : "east") + "]" : "pad_corner[facing=" + (z == 0 ? (x == 0 ? "north" : "east") : x == 0 ? "west" : "south") + "]";
            v.put(PX - 1 + x, PZ - 1 + z, s);
        }
        v.reserve2(PX - 2, PZ - 2, PX + 2, PZ + 2);
        for (int x = PX - 2; x <= PX + 2; x++) for (int z = PZ - 2; z <= PZ + 2; z++) if (Math.abs(x - PX) == 2 || Math.abs(z - PZ) == 2) v.floor(x, z, (x + z) % 2 == 0 ? "inlay_comms" : "floor2_comms");
        v.d.tasks.add(v.mark("task/16/pad", PX, F + 1, PZ, "south"));
        for (int x = PX - 4; x <= PX + 4; x++) for (int z = PZ - 6; z <= PZ - 4; z++) {
            boolean edge = x == PX - 4 || x == PX + 4, south = z == PZ - 4, north = z == PZ - 6; int a = Math.abs(x - PX);
            for (int y = 0; y < 11 && v.free(x, F + y, z); y++)
                v.put(x, F + y, z, y == 0 ? "titanium" : y == 7 || y == 10 ? "titanium_rib[axis=x]" : y > 7 ? (a % 2 == 0 ? "panel_comms" : "wall_comms") : edge ? (y < 5 ? "strip_comms" : "panel_comms") : y == 6 ? "panel_comms"
                        : north && y >= 2 && y <= 5 && a < 3 ? "titanium" : south && a == 3 ? "strip_comms" : south && a == 2 && y > 1 && y < 6 ? "screen_comms" : south && a == 0 && y > 1 && y < 6 ? "greeble" : "panel_comms");
        }
        for (int x = PX - 3; x <= PX + 3; x++) { v.put(x, F + 6, PZ - 7, "neon_comms[facing=north,half=bottom]"); v.put(x, F + 7, PZ - 3, "neon_comms[facing=south,half=bottom]"); }
        v.reserve(PX - 2, PZ - 11, PX + 2, PZ - 7);
        v.d.tasks.add(v.mark("task/16/monitor", PX, F, PZ - 7.5, "north")); v.d.tasks.add(v.mark("task/16/reader", PX, F, PZ - 10.5, "north"));
        for (int x = PX - 1; x <= PX + 1; x++) for (int z = PZ - 11; z <= PZ - 10; z++) v.floor(x, z, "floor2_comms");
        // signal lamps along the crest
        for (int x : new int[]{PX - 2, PX, PX + 3}) { v.put(x, F + 11, PZ - 5, "titanium_panel"); v.put(x, F + 12, PZ - 5, x == PX ? "strip_comms" : "lantern"); }
    }

    // ---- ducts as beams
    private static void beams() {
        PrimeBow.casing(v, 12, -54, 22, -54, "panel_comms", 5); PrimeBow.casing(v, 12, -48, 17, -48, "panel_comms", 5); PrimeBow.casing(v, 17, -47, 17, -39, "panel_comms", 5);
        PrimeBow.casing(v, 23, -48, 23, -47, "panel_comms", 5); PrimeBow.casing(v, 23, -46, 33, -46, "panel_comms", 5); PrimeBow.casing(v, 23, -40, 33, -40, "panel_comms", 5);
        for (int z : new int[]{-48, -42}) for (int x = 18; x <= 22; x++) soft(x, Deck.GRATE - 1, z, x == 20 ? "lamp_cool" : "titanium_rib[axis=x]");
        for (int x : new int[]{15, 30}) for (int i = 0; i < 5; i++) soft(x, Deck.GRATE - 1, (x == 15 ? -53 : -45) + i, i == 2 ? "lamp_cool" : "titanium_rib[axis=z]");
    }

    // ---- the choir: thirteen pipes on a stepped plinth against the window, a console for whoever conducts
    private static void choir() {
        for (int x = 12; x <= 20; x++) { int a = Math.abs(x - 16); v.put(x, -58, "titanium"); v.put(x, F + 1, -58, a % 2 == 0 ? "panel_comms" : "inlay_comms"); if (a > 2) { v.put(x, -57, "titanium"); v.put(x, F + 1, -57, a == 4 ? "panel_comms" : "inlay_comms"); } }
        for (int x : new int[]{12, 20}) { v.put(x, -56, "titanium"); v.put(x, F + 1, -56, "panel_comms"); }
        v.machine(16, F + 6, -57, "choir"); v.prop(12, F + 2, -56); v.prop(20, F + 2, -56); v.drawers(12, -54, "east", true);
        for (int x = 15; x <= 17; x++) v.put(x, -55, "console_comms[facing=north]"); v.prop(15, F + .72, -55); v.prop(17, F + .72, -55); v.weapon(16, F + .72, -55); v.put(16, -56, "stool_dark");
        v.area(14, 15, -51);
    }

    // ---- transmitter island
    private static void mast() {
        for (int x = 13; x <= 17; x++) for (int z = -46; z <= -42; z++) { int a = Math.abs(x - 15), b = Math.abs(z + 44); if (a + b == 4) continue; v.put(x, z, a < 2 && b < 2 ? a + b == 0 ? "inlay_comms" : "titanium_panel" : "wall_comms_slab"); }
        v.machine(15, F + 6, -44, "mast");
        v.prop(13, F + .5, -44); v.prop(17, F + .5, -43); v.prop(15, F + .5, -46); v.prop(13, F + .5, -45); v.prop(17, F + .5, -45); v.weapon(15, F + .5, -42);
        v.task("08/screen", 12, -48, "east");
    }
    // ---- receiver behind the mast, back to the south wall
    private static void receiver() {
        v.task("08/receiver", 13, -40, "east");
        for (int z = -41; z <= -39; z++) { v.put(12, z, "rack_comms[facing=east]"); v.put(12, F + 1, z, z == -40 ? "screen_comms" : "rack_comms[facing=east]"); }
        for (int z = -40; z <= -39; z++) for (int y = 0; y < 5; y++) soft(17, F + y, z, y == 0 ? "titanium" : y == 4 ? "panel_comms" : z == -40 ? "strip_comms" : "wall_comms");
        // one call booth between the partition and the south door
        PrimeBow.top(v, 18, F, -39, "drawers[facing=north]", 1, true); v.put(19, -39, "counter_comms[facing=north]"); v.put(19, F + 1, -39, "monitor_comms[facing=north]"); v.put(19, -40, "stool_dark"); 
        for (int y = 0; y < 3; y++) v.put(20, F + y, -39, y == 0 ? "titanium_panel" : "strip_comms");
        v.pot(12, -42, "leaves_magenta");
        // receiver bench: spares on the rack, crates by the partition
        for (int z = -41; z <= -39; z++) v.put(12, F + 2, z, "titanium_slab"); v.prop(12, F + 2.5, -41);
    }

    // ---- dish between the stage and the east door, so that neither sees all of the other; the outer aisle runs behind it
    private static void dish() {
        for (int x = 29; x <= 31; x++) for (int z = -47; z <= -45; z++) v.put(x, z, x == 30 && z == -46 ? "titanium_panel" : "wall_comms_slab");
        v.machine(30, F + 4, -46, "dish"); v.prop(29, F + .5, -47); v.prop(31, F + .5, -47); v.pot(30, -48, "leaves_deep");
        // reading corner under the slanted window
        v.put(30, -55, "sofa_comms_arm[facing=west]"); v.put(29, -55, "table_low"); v.prop(29, F + .5, -55);
        v.sofa(33, -48, 33, -47, "west"); v.put(33, -49, "table_low"); v.prop(33, F + .5, -49); PrimeBow.top(v, 33, F, -50, "drawers[facing=west]", 1, true); v.put(33, -51, "planter_titanium"); v.put(33, F + 1, -51, "leaves_violet"); v.put(33, -52, "rack_comms[facing=west]"); v.put(33, F + 1, -52, "rack_comms[facing=west]"); v.drawers(33, -46, "west", false);
    }

    // ---- dials in an alcove beside the east door
    private static void dials() {
        v.task("08/dials", 30, -40, "west");
        for (int z = -40; z <= -39; z++) { v.put(32, z, "rack_comms[facing=west]"); v.put(32, F + 1, z, "rack_comms[facing=west]"); v.put(32, F + 2, z, "titanium_panel"); v.put(33, z, "titanium_panel"); v.put(33, F + 1, z, "planter_titanium"); v.put(33, F + 2, z, "leaves_magenta"); }
        v.divider(29, -41, 31, -41); v.machine(29, F + 6, -39, "wave", "north");
    }

    // ---- low seats before the stage
    private static void theatre() {
        v.sofa(24, -42, 27, -42, "north"); v.put(28, -42, "table_low"); v.prop(28, F + .5, -42);
        v.shelf(26, F, -39, "north", true); v.shelf(26, F + 1, -39, "north", false); v.put(27, -39, "counter_comms[facing=north]"); v.prop(27, F + 1, -39);
    }
    // ---- behind the wall: racks and a bench for the reader
    private static void reader() {
        v.counter(21, -57, 21, -57, "south", 1); v.put(21, -58, "rack_comms[facing=south]"); v.put(21, F + 1, -58, "rack_comms[facing=south]"); v.shelf(22, F, -58, "south", true); v.shelf(22, F + 1, -58, "south", false);
        PrimeBow.top(v, 28, F, -57, "drawers[facing=west]", 1, true); PrimeBow.top(v, 29, F, -56, "counter_comms[facing=south]", 1, false); v.put(31, -54, "planter_titanium"); v.put(31, F + 1, -54, "leaves_deep");
    }

    private static void ceiling() {
        v.ceiling(C, (x, z) -> { double r = Math.hypot(x - 15, z + 44); int k = (int) r; return r < 1.5 ? "lamp_cool" : k % 4 == 3 ? "inlay_comms" : k % 4 == 1 ? "titanium_tile" : "wall_comms"; });
    }
    private static void floor() {
        v.floors((x, z) -> {
            double m = Math.hypot(x - 15, z + 44), c = Math.hypot(x - 16, z + 60); int k = (int) (m + .3);
            if (m < 9.5 && k % 3 == 0 && k > 0) return k == 3 ? "titanium_tile" : PrimeBow.hash(x, z) % 3 == 0 ? "inlay_comms" : "floor2_comms"; if (c < 11 && (int) c % 3 == 0) return "ivory_tile";
            if (x >= 22 && x <= 28 && z >= -48 && z <= -42) return (x + z & 1) == 0 ? "titanium_tile" : "ivory_tile"; return null;
        });
    }
}

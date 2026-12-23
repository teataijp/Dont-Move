package com.dontmove.station.deck;

import com.dontmove.core.Room;

import static com.dontmove.station.deck.NovaWards.*;
import static com.dontmove.station.deck.PrimeWards.at;
import static com.dontmove.station.deck.PrimeWards.bank;
import static com.dontmove.station.deck.PrimeWards.beam;
import static com.dontmove.station.deck.PrimeWards.bed;
import static com.dontmove.station.deck.PrimeWards.lantern;
import static com.dontmove.station.deck.PrimeWards.pier;
import static com.dontmove.station.deck.PrimeWards.skin;
import static com.dontmove.station.deck.PrimeWards.soft;

/** Life Support, x 9..27, z -2..19: the Green Lung, a glass globe with a living tree, hangs over a round pool; the compressor beats on the east wall; all else is open floor. */
final class NovaWardsLife {
    private static final int GX = 12, GZ = 11, GY = F + 6;
    private NovaWardsLife() {}
    private static double globe(int x, int z) { return Math.hypot(x - GX, z - GZ); }

    static void build(Deck d) {
        View v = new View(d, Room.LIFE_SUPPORT, "engineering");
        water(v); lung(v); compressor(v); spine(v);
        v.task("11/charger1", 9, 3, "east"); v.task("11/charger2", 9, 6, "east"); v.task("11/rack", 19, -2, "south"); v.task("11/socket1", 10, -2, "south"); v.task("11/socket2", 9, 16, "east"); v.task("11/socket3", 17, 18, "north");
        v.task("12/reader", 26, 1, "west"); v.task("12/gauge1", 26, 18, "west"); v.area(14, 22, 4);
        NovaOpen.group(v, 23, -2, "lSlb"); NovaOpen.group(v, 27, -1, "lCl"); NovaOpen.group(v, 9, 1, "CD"); NovaOpen.group(v, 9, 14, "DC"); NovaOpen.group(v, 20, 19, "rCDr"); NovaOpen.group(v, 27, 9, "SCm"); NovaOpen.group(v, 13, -2, "gD"); organ(v); surfaces(v);
    }

    /** Round pool, one block deep, and the channel that drains it to the pumps. */
    private static void water(View v) {
        for (int x = 9; x <= 21; x++) for (int z = 7; z <= 15; z++) {
            double e = globe(x, z); boolean channel = z == GZ && x > GX && x <= 20; if (e > 3.3 && !channel) continue;
            v.set(x, F - 1, z, (String) null); v.set(x, F - 2, z, "water_block"); v.set(x, F - 3, z, (x + z) % 4 == 0 ? "inlay_life" : "panel_life");
            if (e > 3.3 && x >= 16 && x <= 17) v.set(x, F - 1, z, "catwalk");
        }
        // stepping stones from north to south, off the middle
        for (int[] c : new int[][]{{14, 9}, {15, 10}, {15, 12}, {14, 13}}) if (globe(c[0], c[1]) <= 3.3) v.set(c[0], F - 1, c[1], "alu_panel");
    }

    /** The Green Lung. */
    private static void lung(View v) {
        for (int x = GX - 1; x <= GX + 1; x++) for (int z = GZ - 1; z <= GZ + 1; z++) { if (x != GX && z != GZ) continue; boolean mid = x == GX && z == GZ; for (int y = -2; y < 3; y++) v.set(x, F + y, z, mid ? "strip_life" : y == -2 ? "titanium" : y == 2 ? "panel_life" : "titanium_rib"); }
        for (int x = GX - 4; x <= GX + 4; x++) for (int z = GZ - 4; z <= GZ + 4; z++) for (int y = GY - 4; y <= GY + 4; y++) {
            int a = x - GX, b = z - GZ, h = y - GY; double e = Math.sqrt(a * a + b * b + h * h); if (e > 3.75 || y < F + 3 || !v.free(x, y, z)) continue;
            boolean shell = Math.sqrt(Math.pow(Math.abs(a) + 1, 2) + b * b + h * h) > 3.75 || Math.sqrt(a * a + Math.pow(Math.abs(b) + 1, 2) + h * h) > 3.75 || Math.sqrt(a * a + b * b + Math.pow(Math.abs(h) + 1, 2)) > 3.75; String s = null;
            if (shell) s = h == -3 ? "titanium_panel" : h == -2 && (a == 0 || b == 0) ? "alu" : (a == 0 || b == 0) && h > 1 ? "ivory_rib" : h == 3 ? "ivory" : "glass_life";
            else if (h == -2) s = "soil"; else if (h == -1) s = a == 0 && b == 0 ? "bark" : (a * 3 + b * 5 & 3) == 0 ? "moss" : a == 2 || b == -2 ? "fern" : (a + b & 1) == 0 ? "flower_white" : "leaves_green";
            else if (a == 0 && b == 0 && h < 2) s = "bark"; else if (h >= 0) { double c = Math.sqrt(a * a + b * b + (h - 1) * (h - 1) * 1.4); if (c < 2.5 && v.rnd.nextInt(5) > 0) s = v.rnd.nextInt(5) == 0 ? "leaves_deep" : v.rnd.nextInt(4) == 0 ? "leaves_amber" : "leaves_green"; }
            if (s != null) v.set(x, y, z, s);
        }
        for (int[] p : new int[][]{{-2, 0}, {2, 1}, {1, -2}}) v.set(GX + p[0], GY, GZ + p[1], "lantern");
        // roots and creepers over the rim of the tray, a ring of light on its underside
        for (int x = GX - 3; x <= GX + 3; x++) for (int z = GZ - 3; z <= GZ + 3; z++) { double e = globe(x, z); if (e > 2.9 && e < 3.3 && (x + z) % 2 != 0) soft(v, x, F + 3, z, "vine"); if (e > 1.2 && e < 1.5) v.set(x, F + 3, z, "lamp_cool"); }
        // breath of the globe: pipes from its crown into the vault
        for (int y = GY + 4; y < F + 14; y++) for (int[] c : new int[][]{{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}}) soft(v, GX + c[0], y, GZ + c[1], c[0] == 0 && c[1] == 0 ? "strip_life" : y == GY + 4 ? "titanium_panel" : "pipe_life");
        // three braces from the vault
        for (int i = 0; i < 3; i++) { soft(v, GX - 3, F + 9 + i, GZ - 3 + i * 3, "rod"); soft(v, GX - 3, F + 12, GZ - 3 + i * 3, "rod"); soft(v, GX - 3, F + 13, GZ - 3 + i * 3, "rod"); }
    }

    /** The four-cylinder compressor along the east wall; from its cracked feed a jet sweeps the lane beside it. */
    private static void compressor(View v) {
        for (int x = 23; x <= 25; x++) for (int z = 12; z <= 16; z++) for (int y = 0; y < 2; y++) v.put(x, F + y, z, y == 1 ? Math.abs(z - 14) == 2 ? "titanium" : "panel_life" : x != 24 && Math.abs(z - 14) < 2 ? "screen_life" : (x + z) % 3 == 0 ? "greeble" : "titanium_panel");
        v.machine(24, F + 4, 14, "pistons", "east");
        v.put(21, 11, "greeble"); v.put(21, F + 1, 11, "pipe_life"); v.put(21, F + 2, 11, "pipe_life"); v.put(21, F + 3, 11, "greeble"); v.up(21, F + 4, 11, "pipe_life"); v.hazard("burst", Hazard.Kind.WATER, new double[]{21, F, 12, 22, F + 2.2, 18}, new double[]{0, .1, .3}, 160, 24, 40, 0, 1);
        v.put(22, 11, "titanium_panel"); v.put(22, F + 1, 11, at("console_life", "north"));
    }

    private static void spine(View v) {
        beam(v, 15, -2, 15, 19, "alu_panel", "titanium_rib", "panel_life"); beam(v, 21, -2, 21, 19, "alu_panel", "titanium_rib", "panel_life");
    }


    /** An organ of pipes on the high wall over the compressor, and the valve wall below it. */
    private static void organ(View v) {
        int[] low = {9, 7, 5, 8, 4, 6, 5, 8, 10}; for (int i = 0; i < 9; i++) { int z = 11 + i; for (int y = low[i]; y < 13; y++) soft(v, 27, F + y, z, y == low[i] ? "titanium_panel" : i % 3 == 1 ? "tank_life" : i % 3 == 0 ? "pipe_alu" : "pipe_life"); }
    }

    private static void surfaces(View v) {
        lantern(v, 23, F + 9, 7, "chandelier"); lantern(v, 13, F + 9, 2, "tank_top", "tank_life", "titanium"); lantern(v, 25, F + 9, -1, "chandelier"); lantern(v, 12, F + 8, 18, "chandelier");
        for (int z = -2; z <= 19; z++) { soft(v, 23, F + 12, z, "pipe_life"); soft(v, 24, F + 12, z, z % 6 == 0 ? "titanium_rib[axis=x]" : "cable"); }
        skin(v, (a, y) -> y == 1 ? "titanium_panel" : y == 5 || y == 11 ? "panel_life" : y > 5 ? a == 3 ? "titanium_rib" : "alu_panel" : a == 3 ? "titanium_rib" : a == 2 && y == 3 ? "greeble" : null);
        v.floors((x, z) -> {
            double e = globe(x, z); if (e < 4.4) return "alu_panel"; if (e < 5.4 && x < 16) return "floor2_life"; if ((x == 21 || x == 22) && z >= 11 && z <= 18) return x == 21 ? "hazard" : "titanium_tile";
            if (z < 7 && x >= 13 && x <= 17) return x == 15 ? z % 2 == 0 ? "inlay_life" : "alu_panel" : x == 13 || x == 17 ? "floor2_life" : "alu_panel"; if (z >= 5 && z <= 9 && x > 20) return z == 7 ? x % 2 == 0 ? "inlay_life" : "alu_panel" : z == 5 || z == 9 ? "floor2_life" : null;
            if (x > 21 && z > 10) return "titanium_tile"; return (x + z) % 4 == 0 ? "floor2_life" : null;
        });
        int c = F + 14; v.cells((x, z) -> { if (Frame.rim(x, z) < 3) return null; double e = globe(x, z); v.set(x, c, z, e < 1.5 ? "titanium_panel" : e < 2.5 ? "lamp_cool" : e < 3.6 ? "panel_life" : Math.floorMod(z, 4) == 0 ? "titanium_rib[axis=x]" : x == 24 || x == 25 ? "lamp_cool" : "alu_panel"); return null; });
    }
}

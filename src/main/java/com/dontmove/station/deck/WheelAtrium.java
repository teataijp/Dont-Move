package com.dontmove.station.deck;

import com.dontmove.core.Room;

/** Plaza, promenade and balcony. World coordinates (the atrium view is not rotated). */
final class WheelAtrium {
    private static final int F = Deck.F, B = WheelShell.BALCONY + 1;
    private WheelAtrium() {}

    static void build(Deck d) {
        WheelView v = new WheelView(d, Room.ATRIUM, "atrium", "dressing");
        plaza(v); chandelier(v); stairs(v); balcony(v); promenade(v); bulkhead(v);
        for (int i = 0; i < 16; i++) { double a = Math.toRadians(i * 22.5 + 11.25); double x = Math.sin(a) * 9.2, z = -Math.cos(a) * 9.2; d.spawns.add(new Deck.Mark("spawn" + i, Room.ATRIUM, Math.round(x) + .5, F, Math.round(z) + .5, (float) (i * 22.5 + 11.25 + 180) % 360 - 180)); }
    }

    private static String out(int x, int z) { return Math.abs(x) > Math.abs(z) ? (x > 0 ? "east" : "west") : z > 0 ? "south" : "north"; }

    private static void plaza(WheelView v) {
        for (int x = -7; x <= 7; x++) for (int z = -7; z <= 7; z++) {
            double r = Math.hypot(x, z);
            if (r < 4.6) v.put(x, z, r < 1.6 ? "greeble" : r < 2.6 ? "inlay_atrium" : r < 3.6 ? "titanium_panel" : (x * 3 + z) % 2 == 0 ? "ivory_panel" : "strip_atrium");
            else if (r < 5.7) v.put(x, z, "ivory_stairs[facing=" + WheelView.opp(out(x, z)) + "]");
            else if (r < 6.6) v.floor(x, z, "inlay_atrium");
        }
        v.machine(0, 73, 0, "planet");
        for (int x : new int[]{-3, 3}) for (int z : new int[]{-3, 3}) { v.put(x, F + 1, z, "lantern"); }
        for (int[] t : new int[][]{{11, -11}, {15, 3}, {-15, 4}, {-10, -14}, {-11, 11}}) v.tree(t[0], t[1], t[0] == 15 ? "leaves_magenta" : "leaves_green", t[0] == 11 ? 4 : 3, 2);
        // conversation islands between the trees
        v.rug(12, -6, 16, -3); v.row(17, -6, 17, -3, "sofa_atrium[facing=west]"); v.put(14, -5, "table_low"); v.put(14, -4, "table_low"); v.put(14, F + 1, -5, "lantern"); v.prop(14, F + .5, -4); v.put(17, -7, "planter_ivory"); v.put(17, F + 1, -7, "leaves_green");
        v.rug(-6, 12, -2, 15); v.row(-6, 16, -2, 16, "sofa_atrium[facing=north]"); v.put(-4, 14, "table_low"); v.put(-3, 14, "table_low"); v.prop(-4, F + .5, 14); v.put(-3, F + 1, 14, "lantern");
        v.rug(1, -17, 5, -14); v.row(1, -18, 5, -18, "sofa_atrium[facing=south]"); v.put(3, -15, "table_low"); v.prop(3, F + .5, -15);
        v.row(-17, -4, -17, -1, "bench[facing=east]"); v.row(3, 13, 6, 13, "bench[facing=south]");
        // chest-high information kiosks give cover on the open floor
        for (int[] c : new int[][]{{7, 12}, {-13, -7}, {18, 8}}) { v.put(c[0], c[1], "console_atrium[facing=" + out(c[0], c[1]) + "]"); v.put(c[0] + 1, c[1], "drawers[facing=" + out(c[0], c[1]) + "]"); v.weapon(c[0] + 1, F + 1, c[1]); v.prop(c[0] + 1.2, F + 1, c[1] + .2); }
    }

    /** The big suspended light ring over the hologram. */
    private static void chandelier(WheelView v) {
        for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) {
            double r = Math.hypot(x, z);
            if (r >= 6.3 && r < 9.4) {
                boolean rim = r < 7.2 || r >= 8.5;
                v.put(x, 80, z, rim ? "ivory" : "lamp_warm"); v.put(x, 81, z, rim ? (x + z) % 3 == 0 ? "strip_atrium" : "ivory" : "ivory_tile"); if (rim) v.put(x, 82, z, "ivory");
            } else if (r >= 4.2 && r < 5.2) { v.put(x, 83, z, "lamp_warm"); v.put(x, 84, z, "ivory"); }
        }
        for (int[] p : new int[][]{{8, 0}, {-8, 0}, {0, 8}, {0, -8}, {6, 5}, {-6, 5}, {6, -5}, {-6, -5}}) for (int y = 82; y < 88 && v.free(p[0], y, p[1]); y++) v.put(p[0], y, p[1], "rod");
        for (int[] p : new int[][]{{5, 4}, {-5, 4}, {5, -4}, {-5, -4}, {6, 0}, {-6, 0}, {0, 6}, {0, -6}}) for (int y = 77 - (Math.abs(p[0] * 7 + p[1]) % 3); y < 83 && v.free(p[0], y, p[1]); y++) v.put(p[0], y, p[1], "lightline");
    }

    private static void stairs(WheelView v) {
        for (int s : new int[]{-1, 1}) flight(v, s > 0 ? 8 : -10, 21, 0, -1);
        flight(v, -17, -17, 0, 1);
    }
    /** Three wide, seven down, walking toward dz from the balcony edge at z0. */
    private static void flight(WheelView v, int x0, int z0, int dx, int dz) {
        String up = dz < 0 ? "south" : "north";
        for (int i = 0; i < 7; i++) {
            int z = z0 + dz * i, y = WheelShell.BALCONY - i;
            for (int x = x0 - 1; x <= x0 + 3; x++) {
                boolean side = x == x0 - 1 || x == x0 + 3;
                for (int k = F; k < y; k++) v.set(x, k, z, side && k == F ? "titanium" : side && i % 3 == 1 && k < y ? "strip_atrium" : "ivory");
                if (side) { v.set(x, y, z, "ivory"); v.set(x, y + 1, z, "rail_glass"); }
                else { v.set(x, y, z, "ivory_stairs[facing=" + up + "]"); for (int k = y + 1; k < y + 4; k++) v.set(x, k, z, null); }
            }
        }
        for (int x = x0; x <= x0 + 2; x++) { v.d.reserved.add(Deck.key(x, 0, z0 + dz * 7)); v.d.reserved.add(Deck.key(x, 0, z0 + dz * 8)); }
    }

    private static void balcony(WheelView v) {
        Deck d = v.d;
        for (int x = -30; x <= 30; x++) for (int z = -30; z <= 30; z++) {
            double r = Math.hypot(x, z), deg = (Math.toDegrees(Math.atan2(x, -z)) + 360) % 360, gap = Math.abs(deg - 180);
            Spec fl = d.get(x, B - 1, z); if (r > 29.6 || r < 23 || fl == null || !v.free(x, B, z) || !fl.def.id.contains("atrium") && !fl.def.id.equals("ivory")) continue;
            boolean edge = false;
            for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) if (Math.hypot(x + i, z + j) < 29.6 && d.get(x + i, B - 1, z + j) == null) edge = true;
            if (edge && !(gap > 10 && landing(x, z))) v.put(x, B, z, "rail_glass");
            if (r > 26 && r < 27 && Math.abs((deg + 7.5) % 15 - 7.5) * Math.PI / 180 * r < .6 && gap > 20) d.set(x, B - 1, z, "lamp_warm");
        }
        // fascia neon and trailing plants
        for (int b = 0; b < 360; b += 3) {
            double a = Math.toRadians(b); int x = (int) Math.round(Math.sin(a) * 23), z = (int) Math.round(-Math.cos(a) * 23);
            if (Math.abs(b - 180) < 22 || landing(x, z)) continue;
            if (Math.abs((b + 15) % 30 - 15) > 6 && v.rnd.nextInt(5) < 2) { int n = 1 + v.rnd.nextInt(3); if (Math.abs((b + 15) % 30 - 15) > 9 /* clear of the longest room name */) for (int i = 0; i < n; i++) if (v.free(x, WheelShell.BALCONY - i, z)) v.put(x, WheelShell.BALCONY - i, z, i == n - 1 ? "vine_low" : "vine"); }
        }
        // wall dressing above the balcony: each department's colours over its own arch
        for (int i = 0; i < 12; i++) for (int s : new int[]{-1, 1}) {
            double b = i * 30 + s * 6; int x = rx(29, b), z = rz(29, b); String in = WheelView.opp(out(x, z)), key = WheelShell.KEY[i]; if (Math.abs(b - 180) < 9) continue;
            if (!v.free(x, 75, z)) { x -= WheelView.dx(out(x, z)); z -= WheelView.dz(out(x, z)); }
            if (v.free(x, 75, z) && d.opaque(x - WheelView.dx(in), 75, z - WheelView.dz(in))) { v.put(x, 75, z, "banner_" + key + "[facing=" + in + "]"); v.put(x, 74, z, "banner_" + key + "_low[facing=" + in + "]"); }
            double c = i * 30 + s * 10; int u = rx(29, c), w = rz(29, c); if (!v.free(u, 73, w)) { u -= WheelView.dx(out(u, w)); w -= WheelView.dz(out(u, w)); }
            in = WheelView.opp(out(u, w)); if (v.free(u, 73, w) && d.opaque(u - WheelView.dx(in), 73, w - WheelView.dz(in))) v.put(u, 73, w, "sconce[facing=" + in + "]");
        }
        for (int i = 0; i < 12; i++) {
            double b = i * 30 + 15; if (Math.abs(b - 180) < 25) continue;
            int x = rx(27.6, b), z = rz(27.6, b); String in = WheelView.opp(out(x, z));
            switch (i % 4) {
                case 0 -> { v.put(x, B, z, "planter_ivory"); v.put(x, B + 1, z, "leaves_magenta"); v.put(x, B + 2, z, "leaves_magenta"); side(v, x, z, "sofa_atrium[facing=" + in + "]", 2); }
                case 1 -> { v.put(x, B, z, "drawers[facing=" + in + "]"); v.weapon(x, B + 1, z); side(v, x, z, "shelf[facing=" + in + "]", 1); v.prop(x + .25, B + 1, z + .2); }
                case 2 -> { v.put(x, B, z, "table_ivory"); v.put(x, B + 1, z, "lantern"); side(v, x, z, "chair[facing=" + in + "]", 1); }
                default -> { v.put(x, B, z, "planter_ivory"); v.put(x, B + 1, z, "bark"); for (int a = -1; a <= 1; a++) for (int c = -1; c <= 1; c++) for (int y = 2; y < 4; y++) if (v.free(x + a, B + y, z + c) && (a == 0 || c == 0 || y == 2)) v.put(x + a, B + y, z + c, "leaves_green"); side(v, x, z, "console_atrium[facing=" + in + "]", 1); }
            }
        }
    }
    private static int rx(double r, double b) { return (int) Math.round(Math.sin(Math.toRadians(b)) * r); }
    private static int rz(double r, double b) { return (int) Math.round(-Math.cos(Math.toRadians(b)) * r); }
    private static void side(WheelView v, int x, int z, String s, int n) {
        boolean ns = Math.abs(x) <= Math.abs(z);
        for (int k = -n; k <= n; k++) if (k != 0) { int X = x + (ns ? k : 0), Z = z + (ns ? 0 : k); if (v.free(X, B, Z) && Math.hypot(X, Z) < 29.4 && v.get(X, B - 1, Z) != null) { v.put(X, B, Z, s); if (s.startsWith("shelf")) { if (k < 0) v.weapon(X, B + .1, Z); else v.prop(X, B + .1, Z); v.prop(X, B + .57, Z); } } }
    }
    private static boolean landing(int x, int z) { return Math.abs(x) >= 8 && Math.abs(x) <= 10 && z > 20 && z < 24 || x >= -17 && x <= -15 && z < -16 && z > -20; }

    private static void promenade(WheelView v) {
        for (int i = 0; i < 12; i++) {
            double b = i * 30 + 15; int cx = rx(24, b), cz = rz(24, b);
            if (Math.abs(b - 180) > GAPC && i != 10) for (int y = F; y < WheelShell.BALCONY - 1; y++) { v.put(cx, y, cz, y == F ? "titanium" : y == F + 5 - 1 ? "ivory" : "strip_atrium"); }
            int x = rx(28, b), z = rz(28, b); boolean ns = Math.abs(x) <= Math.abs(z); String in = WheelView.opp(out(x, z)); int ux = ns ? 1 : 0, uz = ns ? 0 : 1, ox = WheelView.dx(in), oz = WheelView.dz(in);
            switch (i % 3) {
                case 0 -> { for (int k = -1; k <= 1; k++) soft(v, x + ux * k, z + uz * k, "sofa_atrium" + (k == 0 ? "" : "_arm") + "[facing=" + in + "]"); soft(v, x + ox * 2, z + oz * 2, "table_low"); v.prop(x + ox * 2, F + .5, z + oz * 2); soft(v, x + ux * 2, z + uz * 2, "planter_ivory"); if (v.free(x + ux * 2, F + 1, z + uz * 2)) v.put(x + ux * 2, F + 1, z + uz * 2, "leaves_magenta"); }
                case 1 -> { for (int k = -1; k <= 1; k++) { int X = x + ux * k, Z = z + uz * k; if (!v.free(X, F, Z)) continue; v.put(X, Z, k == 0 ? "shelf[facing=" + in + "]" : "drawers[facing=" + in + "]"); if (k == 0) { v.weapon(X + ox * .1, F + .1, Z + oz * .1); v.prop(X + ox * .1, F + .57, Z + oz * .1); } else if (k > 0) v.weapon(X, F + 1, Z); else v.prop(X, F + 1, Z); } }
                default -> { for (int k = -2; k <= 2; k++) { int X = x + ux * k, Z = z + uz * k; if (!v.free(X, F, Z)) continue; v.put(X, Z, "planter_ivory"); v.put(X, F + 1, Z, k % 2 == 0 ? "leaves_green" : k > 0 ? "leaves_violet" : "flower_magenta"); if (k == 0) v.put(X, F + 2, Z, "leaves_green"); } }
            }
        }
    }
    private static final int GAPC = 20;
    private static void soft(WheelView v, int x, int z, String s) { if (v.free(x, F, z)) v.put(x, z, s); }

    /** The duct spur over the southern gap becomes a clean overhead beam with seats beside the landing. */
    private static void bulkhead(WheelView v) {
        for (int z = 23; z <= 29; z++) for (int x : new int[]{-3, 3}) { v.put(x, 72, z, "strip_atrium[axis=z]"); v.put(x, 73, z, "ivory"); v.put(x, 74, z, "ivory"); v.put(x, 75, z, "ivory"); }
        for (int x = -3; x <= 3; x++) { v.put(x, 72, 22, x == -3 || x == 3 ? "ivory" : "panel_life"); for (int y = 73; y < 76; y++) v.put(x, y, 22, "ivory"); }
        for (int s : new int[]{-1, 1}) { v.row(s * 4, 23, s * 4, 25, "bench[facing=" + (s < 0 ? "east" : "west") + "]"); v.put(s * 4, 26, "planter_ivory"); v.put(s * 4, F + 1, 26, "leaves_deep"); }
    }
}

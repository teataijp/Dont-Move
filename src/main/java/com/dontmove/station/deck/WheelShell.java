package com.dontmove.station.deck;

import com.dontmove.core.Layout;
import com.dontmove.core.Room;

/** Architecture shared by all wedges: floors, ring and radial walls, arches, outer windows, ceilings, roof, hull and drum. */
final class WheelShell {
    static final String[] KEY = {"command", "comms", "lab", "medical", "engineering", "reactor", "life", "waste", "cargo", "cafeteria", "hydro", "lounge"};
    static final int F = Deck.F;
    /** Balcony floor block and the half angle of its southern gap, in degrees. */
    static final int BALCONY = 70; static final double GAP = 17;
    static final double RING0 = 29.6, RING1 = 31.4, OUT0 = 53.6, OUT1 = 55.4;
    private WheelShell() {}

    static Room room(int w) { return Room.values()[w + 1]; }
    static int ceil(int w) { return F + Layout.WHEEL.of(room(w)).ceiling; }
    static int roof(int w) { return Math.max(77, ceil(w) + 2); }
    static boolean dark(int w) { return w == 4 || w == 5 || w == 7 || w == 8; }
    /** Arch height profile in blocks above the floor at a sideways distance, or 0 outside. */
    static double arch(double t, double h) { return Math.abs(t) > 3.6 ? 0 : h * Math.sqrt(1 - t * t / 17.5); }

    static void build(Deck d) {
        for (int x = -60; x <= 60; x++) for (int z = -60; z <= 60; z++) {
            double r = Math.hypot(x, z), deg = Math.toDegrees(Math.atan2(x, -z)); if (deg < 0) deg += 360;
            int w = (int) Math.floor((deg + 15) / 30) % 12; double off = deg - w * 30; if (off > 15) off -= 360;
            hull(d, x, z, r, deg, w);
            if (r < RING0) atrium(d, x, z, r, deg);
            else if (r < RING1) ring(d, x, z, r, off, w);
            else if (r < OUT1) wedge(d, x, z, r, off, w);
            if (r >= RING0 && r < OUT1 + .6) roofs(d, x, z, r, deg, off, w);
        }
        roofscape(d);
    }

    /** Roofscape seen from the shuttle: vaults, solar wings, dishes, stacks and beacons. */
    private static void roofscape(Deck d) {
        for (int w = 0; w < 12; w++) {
            int top = roof(w) + 1; String k = KEY[w]; double b = Math.toRadians(w * 30);
            for (int x = -56; x <= 56; x++) for (int z = -56; z <= 56; z++) {
                double r = Math.hypot(x, z), off = Math.toDegrees(Math.atan2(x, -z)) - w * 30; off = ((off + 540) % 360) - 180; if (Math.abs(off) > 13.2 || r < 33.5 || r > 53) continue;
                double t = Math.sin(Math.toRadians(off)) * r;
                if (w == 10) { if (r > 35.2 && r < 50.6 && Math.abs(off) < 10.5) for (int y = ceil(w) + 1; y <= top; y++) { Spec s = d.get(x, y, z); if (s == null || !s.toString().equals("duct")) d.set(x, y, z, y == top ? null : y == top - 1 ? "glass_clear" : (String) null); } continue; }
                if (Math.abs(t) < 3.4 && r > 35 && r < 51) { d.set(x, top, z, Math.abs(t) > 2.5 || r < 36 || r > 50 ? "hull_dark" : (int) r % 5 == 0 ? "strip_" + k + (Math.abs(Math.sin(b)) > .5 ? "[axis=z]" : "[axis=x]") : "hull"); if (Math.abs(t) < 1.6 && r > 36.5 && r < 49.5) d.set(x, top + 1, z, (int) r % 4 == 0 ? "titanium_rib" : "hull"); }
                else if (Math.abs(off) > 7 && Math.abs(off) < 12 && r > 36 && r < 49 && (int) (r / 1.0) % 5 != 0) d.set(x, top, z, "titanium_tile");
            }
            int mx = (int) Math.round(Math.sin(b) * 52.5), mz = (int) Math.round(-Math.cos(b) * 52.5);
            if (w % 2 == 1) { for (int y = 0; y < 6; y++) d.set(mx, top + y, mz, y == 5 ? "strip_" + k : y == 0 ? "greeble" : "rod"); } else { d.set(mx, top, mz, "greeble"); d.set(mx, top + 1, mz, "lamp_cool"); }
        }
        // floodlights keep the hull readable from the shuttle
        for (int a = 0; a < 360; a += 5) {
            double b = Math.toRadians(a), s = Math.sin(b), c = -Math.cos(b); int w = (int) Math.floor((a + 15) / 30.0) % 12;
            for (int y : new int[]{66, 73}) glow(d, s * 59.5, y + a % 10 / 5 * 2, c * 59.5);
            if (a % 10 == 0) { glow(d, s * 50, roof(w) + 4, c * 50); glow(d, s * 34, 84, c * 34); } if (a % 15 == 0) glow(d, s * 41, roof(w) + 4, c * 41); if (a % 30 == 0) glow(d, s * 25, 91, c * 25);
        }
        // glazed dome over the oculus and a crown of lights around the drum
        for (int x = -32; x <= 32; x++) for (int z = -32; z <= 32; z++) {
            double r = Math.hypot(x, z), rad = Math.abs((Math.toDegrees(Math.atan2(x, -z)) + 367.5) % 15 - 7.5) * Math.PI / 180 * r;
            for (int y = 88; y <= 92; y++) { double e = Math.sqrt(r * r + (y - 86) * (y - 86) * 3.2); if (e >= 10 && e < 11.2 && r > 0) d.set(x, y, z, rad < .5 ? "hull_dark" : "glass_clear"); }
            if (r > 29.2 && r < 31.6) d.set(x, 89, z, rad < 1 ? "lamp_warm" : "hull_dark"); else if (r >= 13 && r < 14.2) d.set(x, 88, z, rad < .8 ? "lamp_cool" : "hull_dark"); else if (r > 20.4 && r < 21.6) d.set(x, 88, z, "strip_atrium");
        }
    }

    private static void glow(Deck d, double x, int y, double z) { int X = (int) Math.round(x), Z = (int) Math.round(z); if (d.get(X, y, Z) == null) d.set(X, y, Z, "light[level=15]"); }

    private static void hull(Deck d, int x, int z, double r, double deg, int w) {
        double rib = Math.abs((deg + 3.75) % 7.5 - 3.75) * Math.PI / 180 * r; int top = roof(w);
        double[] skirt = {57.4, 57.8, 56.6, 54.8, 52, 47.5, 41, 32, 20};
        for (int i = 0; i < skirt.length; i++) {
            double lo = i == 0 ? 0 : i == skirt.length - 1 ? 0 : skirt[i + 1] - 1.6;
            if (r < skirt[i] && r > lo) d.set(x, 63 - i, z, i == 1 && r > 56.6 ? (rib < 1.2 ? "lamp_cool" : "hull_dark") : (i + (rib < .9 ? 1 : 0)) % 2 == 0 ? "hull" : "hull_dark");
        }
        if (r >= OUT1 && r < 57.4 && rib < 1.15) {
            for (int y = 64; y <= top; y++) if (r < 56.4 || y < top - 1) d.set(x, y, z, y == 71 ? "strip_" + KEY[w] : rib < .55 ? "hull_dark" : "hull");
        }
        if (r >= OUT1 && r < 56.4) { d.set(x, 64, z, "hull"); d.set(x, top, z, "hull"); d.set(x, top - 1, z, "hull_dark"); }
    }

    private static void atrium(Deck d, int x, int z, double r, double deg) {
        String fl = "floor_atrium";
        double spoke = Math.abs((deg + 15) % 30 - 15) * Math.PI / 180 * r;
        if (Math.abs(r - 20.2) < .55) fl = (int) (deg / 5) % 6 == 0 ? "floor2_atrium" : "inlay_atrium";
        else if (Math.abs(r - 21.4) < .6 || Math.abs(r - 19) < .6) fl = "floor2_atrium";
        else if (Math.abs(r - 11) < .55) fl = "inlay_atrium";
        else if (r > 21.5 && r < 28.6 && spoke < .8) fl = spoke < .5 && r > 23 ? "inlay_" + KEY[(int) Math.floor((deg + 15) / 30) % 12] : "floor2_atrium";
        else if (r < 6.4) fl = "titanium_tile";
        else if (r > 12 && r < 18.4 && spoke < 1.3) fl = "floor2_atrium";
        d.set(x, 63, z, fl);
        double gap = Math.abs(deg - 180);
        if (r > 23.4 && gap > GAP) {
            d.set(x, BALCONY, z, r < 24.4 ? "ivory" : r > 28.4 ? "floor2_atrium" : "floor_atrium");
            if (r < 24.4) d.set(x, BALCONY - 1, z, "ivory");
        }
        // drum ceiling: stepped dome with a glazed oculus
        int y = r < 9.5 ? 87 : r < 14 ? 86 : r < 21 ? 86 : r < 26 ? 85 : 84;
        double rad = Math.abs((deg + 7.5) % 15 - 7.5) * Math.PI / 180 * r;
        String s = r < 8.6 ? (rad < .55 && r > 2.2 ? "ivory" : "glass_clear") : r < 10.2 ? "lamp_warm" : rad < .7 ? "ivory" : Math.abs(r - 17.5) < 1.2 || Math.abs(r - 23.5) < .8 ? "lamp_warm" : "ivory_tile";
        d.set(x, y, z, s); if (r > 13.5) d.set(x, y + 1, z, "hull"); if (r >= 8.6 && r <= 14) { d.set(x, 87, z, "hull"); d.set(x, 86, z, s); if (r < 10.4) d.set(x, 88, z, "hull_dark"); }
        if (r > 13 && r < 26.5) d.set(x, y + 2, z, r < 20.6 ? "hull" : null); 
        for (double b : new double[]{21, 26}) if (Math.abs(r - b) < .75) for (int yy = y; yy <= y + 2; yy++) if (d.get(x, yy, z) == null) d.set(x, yy, z, "ivory");
    }

    /** The two-block wall between the promenade and the departments, and the drum above it. */
    private static void ring(Deck d, int x, int z, double r, double off, int w) {
        double t = Math.sin(Math.toRadians(off)) * r, h = arch(t, 5.7), edge = 15 - Math.abs(off); String k = KEY[w];
        boolean inner = r < 30.5; double col = edge * Math.PI / 180 * r; int sill = Math.max(78, roof(w) + 1);
        d.set(x, 63, z, Math.abs(t) < 3.6 ? (Math.abs(t) < .6 ? "inlay_" + k : "floor2_" + k) : "titanium");
        for (int y = F; y <= 88; y++) {
            int i = y - F; String s;
            if (i < h) continue;
            boolean frame = i < 7 && Math.abs(t) < 4.7 && i < 6.9 * Math.sqrt(Math.max(0, 1 - t * t / 30));
            if (frame) s = i == 0 && Math.abs(t) > 3.6 ? "titanium" : Math.abs(t) > 3.6 && i < 4 ? "strip_" + k : "panel_" + k;
            else if (inner) {
                if (i == 0) s = "titanium"; else if (y == BALCONY) s = "ivory"; else if (i == 5) s = "panel_atrium";
                else if (y < BALCONY) s = col < 1.1 ? (i < 5 ? "strip_atrium" : "ivory") : "wall_atrium";
                else if (y == 71) s = "titanium"; else if (y == 76) s = "ivory_panel"; else if (y > 71 && y < 76 && col < .8) s = "strip_atrium"; else s = "wall_atrium";
                if (y >= sill && y <= 84 && col < 1 && y % 4 != 0) s = "strip_atrium";
            } else s = i == 0 ? "titanium" : y == ceil(w) - 1 ? "panel_" + k : "wall_" + k;
            // clerestory windows, higher where a neighbouring roof is tall
            double bay = Math.abs((off + 15) % 15 - 7.5) * Math.PI / 180 * r;
            if (y >= sill && y <= 84 && bay < 3.1 && bay > .45) s = inner ? null : "glass_clear";
            if (y > 85) s = "hull"; else if (!inner && y > roof(w) && s != null && s.startsWith("wall")) s = "hull";
            d.set(x, y, z, s);
        }
    }

    private static void wedge(Deck d, int x, int z, double r, double off, int w) {
        double b = Math.sin(Math.toRadians(15 - Math.abs(off))) * r; int c = ceil(w), top = roof(w); String k = KEY[w];
        int n = off > 0 ? (w + 1) % 12 : (w + 11) % 12;
        boolean outer = r >= OUT0;
        double bay = Math.abs((off + 15) % 7.5 - 3.75) * Math.PI / 180 * r;
        if (b < 1.2) {
            double t = r - 43, h = outer ? 0 : arch(t, 5.7); int hi = Math.max(top, roof(n));
            d.set(x, 63, z, h > 0 ? (Math.abs(t) < .6 ? "inlay_" + k : "floor2_" + k) : "titanium");
            for (int y = F; y <= Math.min(top, hi); y++) {
                int i = y - F; if (i < h) continue;
                boolean frame = !outer && Math.abs(t) < 4.8 && i < 6.9 * Math.sqrt(Math.max(0, 1 - t * t / 30));
                String s = frame ? (i == 0 ? "titanium" : Math.abs(t) > 3.5 && i < 5 ? "strip_" + KEY[n] : "panel_" + KEY[n])
                        : i == 0 ? "titanium" : y >= c - 1 && y <= c ? "panel_" + k : i == 4 ? "wall_" + k : "wall_" + k;
                d.set(x, y, z, outer && r > 54.5 ? "hull" : s);
            }
            return;
        }
        if (outer) {
            d.set(x, 63, z, "titanium"); boolean pane = bay < 2.75, solid = w == 5 || w == 7; int hi = solid ? 70 : c - 2;
            for (int y = F; y <= top; y++) {
                String s;
                if (pane && y > F && y < hi && !(solid && y < 67)) s = r < 54.4 ? (r < 54.0 ? null : "glass_clear") : r < 55.05 ? "glass_clear" : null;
                else if (r > 54.6) s = y == F || y == c - 1 ? "hull_dark" : "hull";
                else s = y == F ? "titanium" : y == F + 1 && pane ? "alu" : bay > 3.2 && y < c - 2 ? "strip_" + k : y >= c - 1 ? "panel_" + k : "wall_" + k;
                d.set(x, y, z, s);
            }
            if (d.get(x, 63, z) != null && bay < 2.75 && r < 54.4) d.set(x, F, z, "titanium_panel");
            return;
        }
        // floors: darker border, light field, a glowing arc that lines up with the side arches
        String fl = b < 2.3 || r < 32.4 || r > 52.4 ? "floor2_" + k : "floor_" + k;
        d.set(x, 63, z, fl);
        // ceiling: field tiles, perimeter soffit one block lower with cove light, radial beams
        double beam = Math.abs(Math.abs(off) - 6) * Math.PI / 180 * r; boolean rim = b < 2.7 || r < 33 || r > 52;
        String field = dark(w) ? "titanium_tile" : "wall_" + k;
        boolean lamp = Math.abs(off) < 3.4 && (Math.abs(r - 36.5) < 1.1 || Math.abs(r - 41.5) < 1.1 || Math.abs(r - 51) < .9);
        d.set(x, c, z, lamp ? (k.equals("cafeteria") || k.equals("command") || dark(w) ? "lamp_warm" : "lamp_cool") : field);
        if (rim) d.set(x, c - 1, z, dark(w) ? "titanium_panel" : "panel_" + k);
        else if (beam < .7) d.set(x, c - 1, z, dark(w) ? "titanium_rib[axis=z]" : "alu_panel");
        else if (b < 3.6 || r < 34 || r > 51) d.set(x, c, z, "inlay_" + k);
    }

    private static void roofs(Deck d, int x, int z, double r, double deg, double off, int w) {
        if (r < RING1) return;
        int top = roof(w); double seam = (15 - Math.abs(off)) * Math.PI / 180 * r, rib = Math.abs((deg + 3.75) % 7.5 - 3.75) * Math.PI / 180 * r;
        d.set(x, top, z, seam < 1.3 ? "hull_dark" : Math.abs(r - 42) < .8 || Math.abs(r - 34) < .6 ? "hull_dark" : "hull");
        if (r > 54.2 || seam < 1.3) d.set(x, top + 1, z, r > 54.2 && rib < .8 ? "lamp_cool" : "hull_dark");
        int lo = Math.min(roof((w + 1) % 12), roof((w + 11) % 12));
        if (seam < 1.3 || r < RING1 + 1.2 || r > 53.4) for (int y = lo; y < top; y++) if (d.get(x, y, z) == null) d.set(x, y, z, "hull");
    }
}

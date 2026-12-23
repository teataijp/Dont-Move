package com.dontmove.station.deck;

/** The mirror and the moon of the Round Hall. t is the machine clock in ticks; everything must be a pure function of it. */
final class MeshNovaHall {
    private static final int LIT = Meshes.LIT, GLOW = Meshes.GLOW, HOLO = Meshes.HOLO, GOLD = 0xFFE6B765, DARK = 0xFF6A7080;
    private MeshNovaHall() {}
    /** Half extents of what is drawn around the host block: x/z, down, up. */
    static double[] bounds(String kind) { return kind.equals("heliostat") ? new double[]{23, 3.2, 11.2} : new double[]{3.6, 6.6, 2.6}; }
    static void build(String kind, Meshes.Pen p, double t) { if (kind.equals("heliostat")) heliostat(p, t); else tides(p, t); }

    private static int mix(int a, int b, double k) { k = Math.max(0, Math.min(1, k)); int o = 0xFF; for (int s = 16; s >= 0; s -= 8) o = o << 8 | (int) ((a >> s & 255) * (1 - k) + (b >> s & 255) * k); return o; }
    /** Length of a level ray from the mirror to what it lights: a storey, a pier or the bare wall. */
    private static double reach(double a) {
        double l = ray(a, 18.9), b = (Math.toDegrees(Math.atan2(-1.5 + Math.cos(a) * l, -3.5 + Math.sin(a) * l)) + 360) % 360;
        if (b > 195 && b < 266) return ray(a, 16.2); if (b > 99 && b < 165) return ray(a, 16.9); if (b > 19 && b < 80) return ray(a, 17.4);
        for (double p : NovaHall.PIER) if (NovaHall.turn(p, b) < 5.5) return ray(a, 17.7); return l;
    }
    private static double ray(double a, double r) { double ox = -3.5, oz = -1.5, b = ox * Math.sin(a) + oz * Math.cos(a); return -b + Math.sqrt(b * b + r * r - ox * ox - oz * oz); }
    /** Square tube of light along local z. */
    private static void ray(Meshes.Pen p, double w, double from, double to, int c) {
        p.quad(-w, w, from, 2 * w, 0, 0, 0, 0, to - from, c, null, HOLO); p.quad(-w, -w, from, 2 * w, 0, 0, 0, 0, to - from, c, null, HOLO);
        p.quad(-w, -w, from, 0, 2 * w, 0, 0, 0, to - from, c, null, HOLO); p.quad(w, -w, from, 0, 2 * w, 0, 0, 0, to - from, c, null, HOLO);
    }

    /** A metal hoop round the local y axis; every second piece is a little flatter, so their ends never share a plane. */
    private static void hoop(Meshes.Pen p, double r, double w, double h, int n) {
        double l = r * Math.tan(Math.PI / n) + w * .05;
        for (int i = 0; i < n; i++) { double k = h / 2 - (i & 1) * .025; p.box(-l, -k, r - w / 2, l, k, r + w / 2, GOLD, "alu", LIT); p.yaw(2 * Math.PI / n); }
    }

    /** A round mirror on a turning fork. Sunlight falls on it from the oculus and leaves level, once round the hall in two minutes. */
    private static void heliostat(Meshes.Pen p, double t) {
        double a = t * 2 * Math.PI / 2400;
        // runner on the stone ring, and the fork
        p.at(0, -1.24, 0).yaw(a); hoop(p, 3.72, .34, .3, 28); p.ring(3.72, .12, .42, 28, 0xFFFFD890, null, GLOW, 2);
        for (int s = -1; s <= 1; s += 2) {
            p.at(0, 0, 0).yaw(a); p.box(s * 3.62 - .16, -1.05, -.34, s * 3.62 + .16, .3, .34, DARK, "titanium_panel", LIT); p.box(s * 3.62 - .24, -.24, -.24, s * 3.62 + .24, .24, .24, GOLD, "alu", LIT); p.box(s * 3.2 - .3, -.09, -.09, s * 3.2 + .3, .09, .09, 0xFFB8C4DA, "alu", LIT);
            p.at(s * 3.62 * Math.cos(a), 0, -s * 3.62 * Math.sin(a)).yaw(a).pitch(t * .02 * s); p.box(-.3, -.42, -.06, .3, .42, .06, 0xFFFFC46A, null, GLOW);
        }
        // the dish leans half way between the sun and the wall it lights
        double lean = -Math.PI / 4 + .02 * Math.sin(t * .05);
        int rows = 11; double R = 2.72, h = 2 * R / rows;
        for (int i = 0; i < rows; i++) {
            double y = -R + (i + .5) * h, w = Math.sqrt(R * R - y * y); int n = Math.max(1, (int) Math.round(w / .75));
            for (int k = 0; k < n; k++) { double x0 = -w + 2 * w * k / n, l = 2 * w / n; double gleam = .5 + .5 * Math.sin(k * 1.7 + i * 1.1 + t * .04);
                p.at(0, 0, 0).yaw(a).pitch(lean); p.box(x0 + .02, y - h / 2 + .02, .05, x0 + l - .02, y + h / 2 - .02, .12, mix(0xFFE9B0, 0xFFFFFF, gleam), null, GLOW); }
            p.at(0, 0, 0).yaw(a).pitch(lean); p.box(-w, y - h / 2, -.12, w, y + h / 2, .02, mix(0xC9A45A, 0xF0D090, (i & 1)), "alu", LIT);
        }
        p.at(0, 0, 0).yaw(a).pitch(lean).pitch(Math.PI / 2); hoop(p, 2.9, .22, .34, 28);
        for (int i = 0; i < 4; i++) { p.at(0, 0, 0).yaw(a).pitch(lean).roll(i * Math.PI / 4); p.box(-2.6, -.07, -.32 - i * .03, 2.6, .07, -.15 - i * .03, DARK, "titanium_panel", LIT); }
        // sunlight down, sunlight out
        for (int k = 0; k < 2; k++) { double r = k == 0 ? 2 : 1.1; for (int i = 0; i < 10; i++) { p.at(0, 0, 0).yaw(i * Math.PI / 5 + .1); double w = r * Math.tan(Math.PI / 10); p.quad(-w, .2, r, 2 * w, 0, 0, 0, 10.6, 0, Meshes.alpha(0xFFE2A0, .10 + k * .05), null, HOLO); } }
        double l = reach(a); p.at(0, 0, 0).yaw(a); ray(p, .95, .4, l, Meshes.alpha(0xFFDF98, .10)); p.yaw(0).roll(Math.PI / 4); ray(p, .5, .4, l + .1, Meshes.alpha(0xFFF0C8, .16));
        p.at(0, 0, 0).yaw(a); for (int k = 0; k < 3; k++) { double w = 1 + k * .55; p.quad(-w, -w, l - .1 - k * .05, 2 * w, 0, 0, 0, 2 * w, 0, Meshes.alpha(0xFFE6A8, .3 - k * .08), null, HOLO); }
        // dust in the light
        for (int i = 0; i < 26; i++) { double k = (i * .381 + t * .0011 * (1 + i % 3 * .4)) % 1; p.at(1.3 * Math.sin(i * 2.4 + t * .004), .8 + k * 9, 1.3 * Math.cos(i * 1.9 + t * .005)).yaw(i + t * .02); p.cube(0, 0, 0, .035, Meshes.alpha(0xFFF4D0, .8 * Math.sin(k * Math.PI)), null, HOLO); }
        for (int i = 0; i < 18; i++) { double k = (i * .618 + t * .0016) % 1; p.at(0, 0, 0).yaw(a); p.cube(.7 * Math.sin(i * 2.1 + t * .006), .6 * Math.cos(i * 1.3 + t * .005), 1 + k * (l - 2), .035, Meshes.alpha(0xFFF4D0, .8 * Math.sin(k * Math.PI)), null, HOLO); }
    }

    private static final double DEEP = -5.95;
    /** Height of the water under a moon at bearing m. */
    private static double water(double x, double z, double m, double t) {
        double r = Math.hypot(x, z), a = Math.atan2(z, x); return DEEP + .24 * r / 3.5 * Math.cos(2 * (a - m)) + .035 * Math.sin(r * 3.2 - t * .07) + .03 * Math.sin(x * 1.7 + z * 1.1 + t * .05);
    }
    /** The moon goes round over the pool and the water follows it, high tide below it and on the far side. */
    private static void tides(Meshes.Pen p, double t) {
        double m = t * 2 * Math.PI / 1200;
        for (int i = -7; i < 7; i++) for (int j = -7; j < 7; j++) {
            double x = i * .5, z = j * .5; int cx = (int) Math.floor(x + .5), cz = (int) Math.floor(z + .5); if (cx * cx + cz * cz > 10 || cx == 0 && cz == 0) continue;
            double y = water(x, z, m, t), yx = water(x + .5, z, m, t), yz = water(x, z + .5, m, t), k = (y - DEEP) / .3; int c = mix(0x0E4F78, 0x56E0E6, .45 + .55 * k); if (k > .72) c = mix(c & 0xFFFFFF, 0xF2FFFF, (k - .72) * 2.4);
            p.at(0, 0, 0); p.quad(x, y, z, .5, yx - y, 0, 0, yz - y, .5, c, null, GLOW);
        }
        // hub, two arms and the counterweight
        p.at(0, -.1, 0).yaw(-m); p.box(-.34, -.38, -.34, .34, .2, .34, GOLD, "alu", LIT); p.box(-1.5, -.06, -.07, 1.75, .06, .07, GOLD, "alu", LIT); p.box(-1.95, -.24, -.24, -1.5, .24, .24, DARK, "titanium_panel", LIT); p.box(1.68, -.05, -.05, 1.8, .75, .05, GOLD, "alu", LIT);
        p.ring(1.2, .05, .05, 28, 0xFFFFD890, null, GLOW, 0);
        // moon in slices, lit from the side of the tower, phases run through a month
        double lit = t * 2 * Math.PI / 4800; int n = 9; double R = .92;
        for (int s = -1; s <= 1; s += 2) for (int k = 0; k < 2; k++) { p.at(Math.cos(m) * 1.74, 1.66 + s * (R * Math.cos(Math.PI / n) - .06), Math.sin(m) * 1.74).yaw(k * Math.PI / 4); double w = R * Math.sin(Math.PI / n) * .9; p.box(-w, -.05 - k * .025, -w, w, .05 + k * .025, w, s > 0 ? 0xFFE4E8F4 : 0xFF6A78A8, null, GLOW); }
        p.at(Math.cos(m) * 1.74, 1.66, Math.sin(m) * 1.74).yaw(.3); p.cube(0, 0, 0, .5, 0xFF8C98C0, null, GLOW);
        for (int i = 1; i < n - 1; i++) {
            double b0 = Math.PI * i / n, b1 = Math.PI * (i + 1) / n, y0 = -Math.cos(b0) * R, y1 = -Math.cos(b1) * R, q0 = Math.sin(b0) * R, q1 = Math.sin(b1) * R, q = (q0 + q1) / 2; int s = 14;
            // a slightly smaller skin, half a facet on, closes the seams
            for (int k = 0; k < s; k++) { double w = k * 2 * Math.PI / s, half = q * Math.tan(Math.PI / s), g = .95; p.at(Math.cos(m) * 1.74, 1.66, Math.sin(m) * 1.74).yaw(w); p.quad(-half, y0 * g, q0 * g, 2 * half, 0, 0, 0, (y1 - y0) * g, (q1 - q0) * g, mix(0x33406A, 0xFFFDF0, .5 + Math.cos(w - lit) * Math.sin((b0 + b1) / 2) * 1.2), null, GLOW); }
            for (int k = 0; k < s; k++) {
                double w = (k + .5) * 2 * Math.PI / s, half = q * Math.tan(Math.PI / s) * 1.02; double sun = Math.cos(w - lit) * Math.sin((b0 + b1) / 2); boolean sea = Math.sin(k * 2.3 + i * 1.9) + Math.sin(k * 1.1 - i * 2.7) > .8;
                p.at(Math.cos(m) * 1.74, 1.66, Math.sin(m) * 1.74).yaw(w); p.quad(-half, y0, q0, 2 * half, 0, 0, 0, y1 - y0, q1 - q0, mix(0x33406A, sea ? 0xBFC8E0 : 0xFFFDF0, .5 + sun * 1.2), null, GLOW);
            }
        }
        for (int i = 0; i < 12; i++) { p.at(Math.cos(m) * 1.74, 1.66, Math.sin(m) * 1.74).yaw(i * Math.PI / 6); p.quad(-.34, -.6, 1.12, .68, 0, 0, 0, 1.2, 0, Meshes.alpha(0xBFD8FF, .035), null, HOLO); }
        // light of the moon on the water
        for (int i = 0; i < 5; i++) { double x = Math.cos(m) * (1.1 + i * .38), z = Math.sin(m) * (1.1 + i * .38); p.at(x, water(x, z, m, t) + .09, z).yaw(-m); p.box(-.13, 0, -.3 + i * .04, .13, .02, .3 - i * .04, Meshes.alpha(0xF2FBFF, .55), null, HOLO); }
    }
}

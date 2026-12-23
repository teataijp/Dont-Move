package com.dontmove.station.deck;

import static com.dontmove.station.deck.Meshes.GLOW;
import static com.dontmove.station.deck.Meshes.HOLO;
import static com.dontmove.station.deck.Meshes.LIT;

/** Moving set pieces of the fourth map. t is the machine clock in ticks; everything must be a pure function of it. */
final class MeshNovaGreen {
    private static final double TAU = Math.PI * 2;
    private MeshNovaGreen() {}
    /** Half extents of what is drawn around the host block: x/z, down, up. */
    static double[] bounds(String kind) { return kind.equals("lanterns") ? new double[]{5, 3, 11} : new double[]{4, 3, 12}; }
    static void build(String kind, Meshes.Pen p, double t) { if (kind.equals("lanterns")) lanterns(p, t); else if (p.q == 2) wheel(new Meshes.Pen(p.out, 0), t); else cascade(p, t); }
    /** Flat ring in the local xz plane; every second segment is a little slimmer, so no two of them share a plane where they meet. */
    private static void hoop(Meshes.Pen p, double r, double w, double h, int n, int c, String tex, int mode) {
        double l = r * Math.tan(Math.PI / n) + w * .13; double[] m = {p.m00, p.m01, p.m02, p.m10, p.m11, p.m12, p.m20, p.m21, p.m22};
        for (int i = 0; i < n; i++) { double e = (i & 1) * .02; p.yaw(i * TAU / n); p.box(-l + e, -h / 2 + e, r - w / 2 + e, l - e, h / 2 - e, r + w / 2 - e, c, tex, mode); p.m00 = m[0]; p.m01 = m[1]; p.m02 = m[2]; p.m10 = m[3]; p.m11 = m[4]; p.m12 = m[5]; p.m20 = m[6]; p.m21 = m[7]; p.m22 = m[8]; }
    }
    /**
     * The mill wheel of the aqueduct: "cascade" facing north. Overshot, 4.8 across, turning about the world's z axis; the race pours in from
     * the west, the buckets carry the water down their side and the shaft runs into the gear house behind.
     */
    private static void wheel(Meshes.Pen p, double t) {
        double a = -t * .02; int n = 12;
        for (int s = -1; s <= 1; s += 2) { p.at(0, 0, s * .68).roll(a).pitch(Math.PI / 2); hoop(p, 2.22, .26, .16, n, -1, "wood_dark", LIT); hoop(p, 1.22, .15, .1, n, -1, "alu", LIT); }
        for (int i = 0; i < n; i++) {
            double b = a + i * TAU / n; p.at(0, 0, 0).roll(b); for (int s = -1; s <= 1; s += 2) p.box(-.055, .42, s * .54 - .035, .055, 2.12, s * .54 + .035, -1, "wood", LIT);
            p.box(-.04, 1.66, -.49, .04, 2.4, .49, -1, "wood", LIT); p.box(.04, 1.68, -.47, .46, 1.75, .47, -1, "wood_dark", LIT);
            double w = -b / TAU; w -= Math.floor(w); if (w > .01 && w < .33) { double f = Math.min(1, (w - .01) * 14) * Math.min(1, (.33 - w) * 9); p.box(.06, 1.76, -.44, .42, 1.78 + .36 * f, .44, Meshes.alpha(0x6FE8FF, .55), null, HOLO); }
        }
        p.at(0, 0, 0).roll(a); p.box(-.36, -.36, -.86, .36, .36, .86, -1, "titanium_panel", LIT); p.box(-.13, -.13, -3.55, .13, .13, 2.9, -1, "alu", LIT); p.box(-.3, -.05, .87, .3, .05, .93, 0xFF35E878, null, GLOW); p.box(-.05, -.3, .88, .05, .3, .96, 0xFF35E878, null, GLOW);
        // the lip of the race, spray, the wash below
        p.at(0, 0, 0); for (int i = 0; i < 8; i++) { double u = i / 8.0, f = .5 + .2 * Math.sin(t * .7 - i * 1.3); p.quad(-1.55 + u * 1.7, 2.5 - u * u * .35, -.44, 1.7 / 8, -.35 * (2 * u + .125) / 8, 0, 0, 0, .88, Meshes.alpha(0xA8F4FF, f), null, HOLO); }
        for (int i = 0; i < 26; i++) { double k = (t * .04 + i * .618) % 1, c = i * 2.4; p.at(1.7 + Math.cos(c) * k * .9, -2.2 + k * 1.7 - k * k * 1.9, Math.sin(c) * (.4 + k * .7)); p.cube(0, 0, 0, .04 + i % 3 * .015, Meshes.alpha(0xCFF8FF, .8 * (1 - k)), null, HOLO); }
        for (int i = 0; i < 3; i++) { double k = (t * .02 + i / 3.0) % 1; p.at(.9, -2.45, 0); p.ring(.3 + k * 1.1, .06, .02, 16, Meshes.alpha(0xCFF8FF, .6 * (1 - k)), null, HOLO, 0); }
    }
    private static double ease(double k) { k = Math.max(0, Math.min(1, k)); return k * k * (3 - 2 * k); }

    private static final int[] PAPER = {0xFFFFB85A, 0xFFFFD08A, 0xFFFF9A6A, 0xFFFFE2A8, 0xFFFF86A8};
    /** A paper lantern standing on y 0: lit skin between two wooden caps, ribs, a flame in the open top. */
    private static void lantern(Meshes.Pen p, double s, int c, double glow) {
        p.box(-.34 * s, 0, -.34 * s, .34 * s, .07 * s, .34 * s, -1, "wood_dark", LIT); p.box(-.27 * s, .07 * s, -.27 * s, .27 * s, .66 * s, .27 * s, c, null, GLOW); p.box(-.33 * s, .66 * s, -.33 * s, .33 * s, .73 * s, .33 * s, -1, "wood_dark", LIT);
        for (int i = -1; i <= 1; i += 2) for (int j = -1; j <= 1; j += 2) p.box(i * .265 * s - .032 * s, .05 * s, j * .265 * s - .032 * s, i * .265 * s + .032 * s, .69 * s, j * .265 * s + .032 * s, -1, "wood_dark", LIT);
        p.quad(-.5 * s, .9 * s, 0, s, 0, 0, 0, -1.1 * s, 0, Meshes.alpha(c, .13 * glow), null, HOLO); p.quad(0, .9 * s, -.5 * s, 0, 0, s, 0, -1.1 * s, 0, Meshes.alpha(c, .13 * glow), null, HOLO);
    }
    /** The flotilla: two rounds of floating lanterns turning against each other, and a slow spiral of others that take leave of the water. */
    private static void lanterns(Meshes.Pen p, double t) {
        for (int k = 0; k < 2; k++) { int n = k == 0 ? 4 : 7; double r = k == 0 ? 1.75 : 2.95, w = k == 0 ? .0045 : -.003;
            for (int i = 0; i < n; i++) {
                double a = i * TAU / n + t * w + k, bob = .035 * Math.sin(t * .05 + i * 2.1 + k); p.at(Math.sin(a) * r, -2.44 + bob, Math.cos(a) * r).yaw(a + .3 * Math.sin(t * .01 + i)); lantern(p, .85, PAPER[(i * 2 + k) % 5], .8 + .2 * Math.sin(t * .13 + i * 1.9));
                double q = (t * .011 + i * .37) % 1, e = .4 + q * .5; p.at(Math.sin(a) * r, -2.47, Math.cos(a) * r).yaw(a); int c = Meshes.alpha(0xFFE0A0, .35 * (1 - q)); p.quad(-e, 0, -e, 2 * e, 0, 0, 0, 0, .05, c, null, HOLO); p.quad(-e, 0, e, 2 * e, 0, 0, 0, 0, .05, c, null, HOLO); p.quad(-e, 0, -e, .05, 0, 0, 0, 0, 2 * e, c, null, HOLO); p.quad(e, 0, -e, .05, 0, 0, 0, 0, 2 * e, c, null, HOLO);
            } }
        int n = 11; for (int i = 0; i < n; i++) {
            double k = (t * .00065 + i / (double) n) % 1, a = i * 2.4 + k * 5.2, r = 1.15 + 1.9 * Math.sin(k * Math.PI * .8), s = .95 * ease(k * 9) * ease((1 - k) * 7); if (s < .03) continue;
            p.at(Math.cos(a) * r, -1.4 + k * 9.6 + .1 * Math.sin(t * .03 + i), Math.sin(a) * r).yaw(a * .7).roll(.07 * Math.sin(t * .025 + i * 1.3)); lantern(p, s, PAPER[(i * 3 + 1) % 5], 1); p.box(-.02 * s, -.5 * s, -.02 * s, .02 * s, 0, .02 * s, 0xFFFF6A5A, null, GLOW);
        }
        // the stone lantern on the islet they gather around, with moths of light
        p.at(0, 0, 0); p.box(-.3, -.5, -.3, .3, -.38, .3, -1, "ivory", LIT); p.box(-.16, -.38, -.16, .16, .02, .16, -1, "ivory_panel", LIT); p.box(-.34, .02, -.34, .34, .12, .34, -1, "ivory", LIT); p.box(-.22, .12, -.22, .22, .5, .22, 0xFFFFE2A0, null, GLOW); p.box(-.46, .5, -.46, .46, .62, .46, -1, "titanium", LIT); p.box(-.28, .62, -.28, .28, .74, .28, -1, "titanium", LIT); p.box(-.07, .74, -.07, .07, .95, .07, -1, "ivory", LIT);
        for (int i = -1; i <= 1; i += 2) for (int j = -1; j <= 1; j += 2) p.box(i * .23 - .05, .1, j * .23 - .05, i * .23 + .05, .53, j * .23 + .05, -1, "ivory", LIT);
        for (int i = 0; i < 26; i++) { double a = t * (.006 + i % 5 * .002) + i * 2.4, r = 1.1 + i % 7 * .42, y = -1.2 + i % 9 * .85 + .5 * Math.sin(t * .02 + i * 1.7); p.at(Math.cos(a) * r, y, Math.sin(a) * r); p.cube(0, 0, 0, .035, Meshes.alpha(0xFFF0A8, .45 + .4 * Math.sin(t * .09 + i * 3)), null, HOLO); }
    }

    private static final int BOWLS = 7; private static final double STEP = 1.02, DROP = 1.42, REACH = 1.72, TOP = 9.1, CYCLE = 300;
    /** How far bowl i is tipped (0..1) and how full it is, at time t. Each pours into the next one, a beat later. */
    private static double phase(int i, double t) { double k = t / CYCLE - i * .09; return k - Math.floor(k); }
    private static double tip(double k) { return ease((k - .02) / .06) - ease((k - .15) / .1); }
    private static double fill(double k) { return k < .14 ? 1 - ease((k - .035) / .085) : .06 + .94 * ease((k - .92) / .07) * 0 + .94 * ease((k - .16) / .76) * .35 + .61 * ease((k - .925) / .07); }
    /** The water clock: a mast with a helix of bowls. The top one fills, tips, and the wave runs down from bowl to bowl into the pool. */
    private static void cascade(Meshes.Pen p, double t) {
        // mast: clear pipe in an ivory cage, crown and spout
        p.at(0, 0, 0); p.box(-.42, -.5, -.42, .42, -.2, .42, -1, "ivory_panel", LIT); p.box(-.17, -.2, -.17, .17, TOP + .9, .17, Meshes.alpha(0x5FD8FF, .35), null, HOLO);
        for (int i = -1; i <= 1; i += 2) for (int j = -1; j <= 1; j += 2) p.box(i * .22 - .05, -.2, j * .22 - .05, i * .22 + .05, TOP + .9, j * .22 + .05, -1, "ivory", LIT);
        for (int i = 0; i < 12; i++) { double k = (t * .012 + i / 12.0) % 1, y = -.1 + k * (TOP + .8); p.at(0, y, 0).yaw(t * .03 + i); p.cube(0, 0, 0, .09, Meshes.alpha(0xC8F6FF, .85), null, HOLO); }
        p.at(0, TOP + .9, 0); p.box(-.34, 0, -.34, .34, .16, .34, -1, "alu", LIT); p.at(0, TOP + 1.45, 0).yaw(t * .012).pitch(.6); p.cube(0, 0, 0, .2, 0xFF7CF0C8, null, GLOW); p.at(0, TOP + 1.45, 0).pitch(1.2).yaw(-t * .02); hoop(p, .46, .06, .06, 14, 0xFFE6B765, "alu", LIT);
        for (int i = 0; i < BOWLS; i++) {
            double a = i * STEP, y = TOP - i * DROP, k = phase(i, t), tip = tip(k), full = fill(k), z = REACH, w = .56, wob = .02 * Math.sin(t * .4) * Math.max(0, 1 - Math.abs(k - .27) * 12);
            // collar and arm on the mast; the arm is the hinge
            p.at(0, y, 0).yaw(a); p.box(-.33, -.09, -.33, .33, .09, .33, -1, "alu", LIT); p.box(-.055, -.055, .33, .055, .055, z - w - .04, -1, "alu", LIT); p.box(-.09, -.09, z - w - .2, .09, .09, z - w - .06, 0xFF35E878, null, GLOW);
            p.roll(-(tip * 1.25 + wob)); p.box(-w - .06, -.46, z - w - .06, w + .06, -.38, z + w + .06, -1, "wood_dark", LIT);
            for (int s = -1; s <= 1; s += 2) { double x0 = s < 0 ? -w : w - .08, z0 = s < 0 ? z - w + .02 : z + w - .1; p.box(x0, -.38, z - w, x0 + .08, .12, z + w, -1, "wood", LIT); p.box(-w + .08, -.38, z0, w - .08, .09, z0 + .08, -1, "wood", LIT); }
            if (full > .05) { double h = -.36 + full * .4, q = w - .1; p.quad(-q, h, z - q, 2 * q, 0, 0, 0, 0, 2 * q, 0xFF2FA8D2, null, GLOW); p.quad(-q, h + .03, z - q, 2 * q, 0, 0, 0, 0, 2 * q, Meshes.alpha(0xBFF6FF, .25), null, HOLO); }
            // the pour: a sheet that arcs over the lip into the next bowl, or the pool
            double on = ease((k - .035) / .03) * (1 - ease((k - .11) / .04)); if (on > .02) { double drop = i == BOWLS - 1 ? y + 2.4 : DROP + .1; p.at(0, y, 0).yaw(a); int n = 7; for (int j = 0; j < n; j++) { double u = j / (double) n, u2 = (j + 1) / (double) n, x0 = .42 + 1.02 * u, x1 = .42 + 1.02 * u2, y0 = -.12 - drop * u * u, y1 = -.12 - drop * u2 * u2, q = .34 * on, f = .55 + .25 * Math.sin(t * .9 - j * 1.4); p.quad(x0, y0, z - q, x1 - x0, y1 - y0, 0, 0, 0, 2 * q, Meshes.alpha(0xA8F0FF, f), null, HOLO); p.quad(x0 + .05, y0, z - q * .6, x1 - x0, y1 - y0, 0, 0, 0, 1.2 * q, Meshes.alpha(0xF0FFFF, f * .6), null, HOLO); }
                for (int j = 0; j < 6; j++) { double u = (t * .08 + j / 6.0) % 1; p.at(0, y - drop, 0).yaw(a); p.cube(1.44 + Math.sin(j * 2.1) * u * .5, .15 + .7 * u - .9 * u * u, z + Math.cos(j * 2.1) * u * .5, .045, Meshes.alpha(0xE0FFFF, .9 * (1 - u) * on), null, HOLO); } }
        }
        // spout feeding the first bowl, thin as a thread, and rings where the last one empties
        p.at(0, TOP + .5, 0).yaw(0); p.box(-.05, -.05, .3, .05, .05, REACH - .1, -1, "alu", LIT); p.quad(-.05, -.05, REACH - .16, .1, 0, 0, 0, -.62, 0, Meshes.alpha(0xBFF6FF, .7), null, HOLO); p.quad(0, -.05, REACH - .21, 0, 0, .1, 0, -.62, 0, Meshes.alpha(0xBFF6FF, .7), null, HOLO);
        double a = (BOWLS - 1) * STEP, ex = Math.cos(a) * 1.44 + Math.sin(a) * REACH, ez = -Math.sin(a) * 1.44 + Math.cos(a) * REACH; double k = phase(BOWLS - 1, t);
        for (int i = 0; i < 3; i++) { double q = (k - .06 - i * .035) / .16; if (q <= 0 || q >= 1) continue; p.at(ex * .75, -2.46, ez * .75); p.ring(.15 + q * .75, .05, .012, 14, Meshes.alpha(0xD8FBFF, .7 * (1 - q)), null, HOLO, 0); }
    }
}

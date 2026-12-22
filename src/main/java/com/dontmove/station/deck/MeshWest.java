package com.dontmove.station.deck;

import static com.dontmove.station.deck.Meshes.GLOW;
import static com.dontmove.station.deck.Meshes.HOLO;
import static com.dontmove.station.deck.Meshes.LIT;

/** Moving set pieces of West. t is the machine clock in ticks; everything must be a pure function of it. */
final class MeshWest {
    private static final double TAU = Math.PI * 2;
    private MeshWest() {}
    static double[] bounds(String kind) { return switch (kind) { case "claw" -> new double[]{8, 11, 3}; case "sorter" -> new double[]{5, 2, 6}; default -> new double[]{5, 4, 4}; }; }
    static void build(String kind, Meshes.Pen p, double t) { switch (kind) { case "mill" -> mill(p, t); case "sorter" -> sorter(p, t); default -> claw(p, t); } }

    /** Overshot water wheel, 4.8 across, turning about the local z axis, with the fall breaking over it. */
    private static void mill(Meshes.Pen p, double t) {
        double a = t * .022; int n = 12;
        for (int s = -1; s <= 1; s += 2) { p.at(0, 0, s * .72).roll(a).pitch(Math.PI / 2); p.ring(2.2, .22, .12, n, -1, "wood_dark", LIT, 0); p.ring(1.2, .14, .1, n, -1, "alu", LIT, 0); }
        for (int i = 0; i < n; i++) {
            double b = i * TAU / n; p.at(0, 0, 0).roll(a + b); p.box(-.05, .3, -.76, .05, 2.2, -.66, -1, "wood", LIT); p.box(-.05, .3, .66, .05, 2.2, .76, -1, "wood", LIT);
            p.box(-.04, 1.75, -.66, .04, 2.42, .66, -1, "wood", LIT); p.box(-.45, 1.72, -.66, .04, 1.8, .66, -1, "wood_dark", LIT);
            double up = Math.floorMod((long) Math.floor((a + b) / TAU * 1000), 1000L) / 1000.0; if (up > .02 && up < .36) p.box(-.4, 1.8, -.6, -.04, 2.1, .6, Meshes.alpha(0x6FE8FF, .55), null, HOLO);
        }
        p.at(0, 0, 0).roll(a); p.box(-.34, -.34, -.9, .34, .34, .9, -1, "titanium_panel", LIT); p.box(-.13, -.13, -3.6, .13, .13, 2.9, -1, "alu", LIT); p.box(-.4, -.05, .9, .4, .05, .98, 0xFF35E878, null, GLOW); p.box(-.05, -.4, .9, .05, .4, .98, 0xFF35E878, null, GLOW);
        // the lip of the race and beads of spray
        p.at(0, 0, 0); for (int i = 0; i < 6; i++) { double k = (t * .05 + i / 6.0) % 1; p.quad(-2 + k * 1.9, 2.66 - k * k * .9, -.8, .34, -.2, 0, 0, 0, 1.6, Meshes.alpha(0xA8F4FF, .6 * (1 - k * .5)), null, HOLO); }
        for (int i = 0; i < 22; i++) { double k = (t * .045 + i * .618) % 1, c = i * 2.4; p.at(-1.5 + Math.cos(c) * k * 1.5 + (i % 3) * .5, -1.9 + k * 1.6 - k * k * 1.9, Math.sin(c) * (.5 + k)); p.cube(0, 0, 0, .05 + i % 3 * .015, Meshes.alpha(0xCFF8FF, .8 * (1 - k)), null, HOLO); }
        for (int i = 0; i < 3; i++) { double k = (t * .02 + i / 3.0) % 1; p.at(-1, -2.44, 0); p.ring(.5 + k * 1.6, .06, .02, 16, Meshes.alpha(0xCFF8FF, .6 * (1 - k)), null, HOLO, 0); }
    }
    private static double ease(double k) { k = Math.max(0, Math.min(1, k)); return k * k * (3 - 2 * k); }
    private static double ramp(double k, double a, double b) { return ease((k - a) / (b - a)); }
    private static final String[] PARCEL = {"crate", "container_teal_t", "ivory_panel", "container_rust_t", "container_white_t"};
    private static void parcel(Meshes.Pen p, long n) { int i = (int) Math.floorMod(n, 5L); double h = i % 2 == 0 ? .3 : .24; p.box(-.34, 0, -.3, .34, h * 2, .3, -1, PARCEL[i], LIT); p.box(-.35, h - .04, -.31, .35, h + .04, .31, i == 2 ? 0xFFFF6A3A : 0xFFFFD21C, null, GLOW); }
    /** Two-link arm on a turntable. It lifts a parcel off the inbound belt (z -2) and sets it on the outbound one (z +2). */
    private static void sorter(Meshes.Pen p, double t) {
        double T = 130, k = t / T; long n = (long) Math.floor(k); k -= n;
        double turn = Math.PI * (ramp(k, .28, .5) - ramp(k, .78, 1)), low = 1 - ramp(k, .1, .26) + ramp(k, .5, .64) - ramp(k, .68, .8) + ramp(k, .97, 1.13), belt = -.69;
        if (k < .04) low = Math.min(1, low + ramp(k, -.03, .1)); boolean held = k > .08 && k < .66;
        // parcels riding in and out, two blocks further every cycle
        double in = ramp(k, .3, .75), away = ramp(k, .75, .98);
        for (int i = 0; i < 2; i++) { if (i == 0 && k > .08 && in == 0) {} double x = -2 * i - 2 + 2 * in; if (x > -3.4) { p.at(x, belt, -2); parcel(p, n + 1 + i); } }
        if (!held && k <= .08) { p.at(0, belt, -2); parcel(p, n); }
        if (k >= .66) { p.at(2 * away, belt, 2); parcel(p, n); } if (2 + 2 * away < 3.4) { p.at(2 + 2 * away, belt, 2); parcel(p, n - 1); }
        // shoulder, elbow, wrist
        double r = 2, h = belt + .62 + (1 - low) * 1.7, a = 1.85, b = 1.75, sy = .75, dy = h + .55 - sy, d = Math.min(a + b - .02, Math.hypot(r, dy)), e = Math.acos((a * a + d * d - b * b) / (2 * a * d)) + Math.atan2(dy, r), f = Math.acos((a * a + b * b - d * d) / (2 * a * b));
        p.at(0, 0, 0); p.box(-.5, -.5, -.5, .5, -.2, .5, -1, "hazard", LIT); p.yaw(Math.PI + turn);
        p.box(-.42, -.2, -.42, .42, .3, .42, -1, "titanium_panel", LIT); for (int s = -1; s <= 1; s += 2) p.box(s * .36 - .1, .3, -.25, s * .36 + .1, 1.02, .25, -1, "container_yellow_t", LIT); p.box(-.43, .02, -.43, .43, .08, .43, 0xFFFFD21C, null, GLOW);
        double ez = Math.cos(e) * a, ey = sy + Math.sin(e) * a, g = e + f - Math.PI;
        p.at(0, sy, 0).yaw(Math.PI + turn).pitch(-e); p.box(-.2, -.2, -.3, .2, .2, a + .2, -1, "container_yellow_t", LIT); p.box(-.24, -.05, .3, .24, .05, a - .4, -1, "titanium", LIT); p.box(-.46, -.16, -.16, .46, .16, .16, -1, "titanium", LIT);
        arm(p, turn, ey, ez).pitch(-g); p.box(-.15, -.15, 0, .15, .15, b, -1, "ivory_panel", LIT); p.box(-.3, -.2, -.2, .3, .2, .2, -1, "titanium_panel", LIT); p.box(-.31, -.06, -.06, .31, .06, .06, 0xFFFFD21C, null, GLOW);
        double wz = ez + Math.cos(g) * b, wy = ey + Math.sin(g) * b;
        arm(p, turn, wy, wz); p.box(-.16, -.4, -.16, .16, .16, .16, -1, "titanium", LIT); p.box(-.42, -.52, -.12, .42, -.4, .12, -1, "alu", LIT); double c = held ? .38 : .5; for (int s = -1; s <= 1; s += 2) p.box(s * c - .04, -.95, -.2, s * c + .04, -.45, .2, -1, "hazard", LIT);
        p.cube(0, -.44, .14, .06, held ? 0xFF52F08A : 0xFFFF8A1E, null, GLOW);
        if (held) { arm(p, turn, wy - 1.17, wz); parcel(p, n); }
    }
    private static Meshes.Pen arm(Meshes.Pen p, double turn, double y, double z) { double a = Math.PI + turn; return p.at(Math.sin(a) * z, y, Math.cos(a) * z).yaw(a); }
    /** Grab on a trolley: takes scrap from the pit (x +2.5), drops it on the belt (x -3.5), where it rides off to the crusher. */
    private static void claw(Meshes.Pen p, double t) {
        double T = 300, k = t / T; long n = (long) Math.floor(k); k -= n;
        double pit = 2.5, belt = -3.5, x = pit + (belt - pit) * (ramp(k, .3, .48) - ramp(k, .66, .86)), down = -3.2 - 4.6 * (ramp(k, .02, .14) - ramp(k, .18, .3)) - 2.6 * (ramp(k, .48, .54) - ramp(k, .6, .66));
        double open = 1 - ramp(k, .14, .18) + ramp(k, .555, .575); boolean held = k > .165 && k < .56; double sway = Math.sin(t * .09) * .05 * (ramp(k, .3, .36) - ramp(k, .5, .56) + ramp(k, .66, .7) - ramp(k, .9, 1));
        p.at(x, .5, 0); p.box(-.7, -.5, -.75, .7, .1, .75, -1, "greeble", LIT); p.box(-.72, -.3, -.77, .72, -.2, .77, 0xFFAEFF32, null, GLOW); for (int s = -1; s <= 1; s += 2) for (int r = -1; r <= 1; r += 2) p.box(s * .5 - .16, .02, r * .6 - .1, s * .5 + .16, .34, r * .6 + .1, -1, "titanium", LIT);
        for (int s = -1; s <= 1; s += 2) { double y = down + .5; p.at(x + s * .28, 0, 0).roll(sway); p.box(-.025, y, -.025, .025, 0, .025, 0xFF9098A8, "alu", LIT); }
        double hx = x + sway * -down * .9; p.at(hx, down, 0); p.box(-.5, .1, -.5, .5, .6, .5, -1, "hazard", LIT); p.box(-.3, -.25, -.3, .3, .1, .3, -1, "titanium_panel", LIT); p.cube(0, .36, .52, .07, held ? 0xFFFF4B32 : 0xFFAEFF32, null, GLOW);
        for (int i = 0; i < 4; i++) { p.at(hx, down, 0).yaw(i * Math.PI / 2 + Math.PI / 4).pitch(-.25 - open * .55); p.box(-.13, -1, .22, .13, 0, .36, -1, "alu", LIT); p.pitch(0); p.box(-.13, -1.12, -.12, .13, -.98, .36, -1, "titanium", LIT); }
        if (held) scrap(p.at(hx, down - .72, 0), n);
        else if (k >= .56) { double e = (k - .56) * T, fall = Math.max(-9.3, down - .72 - .02 * e * e), ride = Math.max(0, e - 13) * .055; if (ride < 5.6) scrap(p.at(belt, fall, ride), n); }
        double e = (k + .44) * T - 13; if (e * .055 < 5.6) scrap(p.at(belt, -9.3, e * .055), n - 1);
        // work light on the scrap
        p.at(x, 0, 0); for (int i = 0; i < 4; i++) { p.at(x, .1, 0).yaw(i * Math.PI / 2 + .4); p.quad(-.2, 0, .2, .4, 0, 0, 0, -8, 1.5, Meshes.alpha(0xE8FF9A, .035), null, HOLO); }
    }
    private static void scrap(Meshes.Pen p, long n) { double y = Math.floorMod(n * 7, 6L); p.yaw(y).pitch(.3 * (y % 2)); p.box(-.38, -.3, -.3, .3, .3, .32, -1, n % 2 == 0 ? "greeble" : "container_rust_t", LIT); p.box(-.1, -.42, -.42, .44, .05, .1, -1, n % 3 == 0 ? "alu_panel" : "crate", LIT); p.box(-.5, .02, -.08, .5, .12, .06, -1, "alu", LIT); }
}

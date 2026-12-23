package com.dontmove.station.deck;

import static com.dontmove.station.deck.Meshes.GLOW;
import static com.dontmove.station.deck.Meshes.HOLO;
import static com.dontmove.station.deck.Meshes.LIT;

/** Moving set pieces of the fourth map's yard. t is the machine clock in ticks; everything must be a pure function of it. */
final class MeshNovaYard {
    private static final double TAU = Math.PI * 2;
    private MeshNovaYard() {}
    /** Half extents of what is drawn around the host block: x/z, down, up. */
    static double[] bounds(String kind) { return kind.equals("shredder") ? new double[]{7, 10, 4} : new double[]{8, 8, 5}; }
    static void build(String kind, Meshes.Pen p, double t) { if (kind.equals("shredder")) shredder(p, t); else carousel(p, t); }
    private static double ease(double k) { k = Math.max(0, Math.min(1, k)); return k * k * (3 - 2 * k); }

    // ------------------------------------------------------------------------------------------------ carousel_crates
    /** Oval track: straight half length and bend radius of its middle line; middle of the machine relative to the host. */
    private static final double A = 3.6, R = 2.1, LEN = 4 * A + TAU * R, MX = -.5, MZ = .5;
    private static final int SLOTS = 13;
    private static final String[] BOX = {"container_teal_t", "container_yellow_t", "container_rust_t", "container_white_t"};
    /** Local frame on the track after s blocks: x runs along it, z points outward. */
    private static void track(Meshes.Pen p, double s, double y) {
        s = (s % LEN + LEN) % LEN; double b = Math.PI * R;
        if (s < 2 * A) p.at(MX - A + s, y, MZ + R);
        else if (s < 2 * A + b) { double a = (s - 2 * A) / R; p.at(MX + A + Math.sin(a) * R, y, MZ + Math.cos(a) * R).yaw(a); }
        else if (s < 4 * A + b) p.at(MX + A - (s - 2 * A - b), y, MZ - R).yaw(Math.PI);
        else { double a = Math.PI + (s - 4 * A - b) / R; p.at(MX - A + Math.sin(a) * R, y, MZ + Math.cos(a) * R).yaw(a); }
    }
    /** Four rings of containers around the lift shaft; neighbours step against each other and the lift serves them in turn. */
    private static void carousel(Meshes.Pen p, double t) {
        double pitch = LEN / SLOTS;
        for (int k = 0; k < 4; k++) {
            double y = -7.05 + k * 2.8, T = 150 + k * 22, n = t / T + k * .37, i0 = Math.floor(n), go = (i0 + ease((n - i0) * 1.6)) * pitch * (k % 2 == 0 ? 1 : -1); boolean run = (n - i0) * 1.6 < 1;
            // rail: two straights and two bends of five chords, neighbours a little apart in height
            for (int s = -1; s <= 1; s += 2) {
                p.at(MX, y, MZ + s * R).yaw(s > 0 ? 0 : Math.PI); p.box(-A, -.2, -.22, A, -.05, .22, -1, "titanium_panel", LIT); p.quad(-A, -.09, .24, 2 * A, 0, 0, 0, -.07, 0, run ? 0xFFFFD21C : 0xFF8A6A1C, null, GLOW);
                for (int i = 0; i < 5; i++) { double a = s * Math.PI / 2 + (i - 2) * Math.PI / 5, l = R * Math.tan(Math.PI / 10), h = i % 2 == 0 ? .03 : 0; p.at(MX + s * A, y, MZ).yaw(a); p.box(-l, -.2 - h, R - .2 - h, l, -.05 - h, R + .2 - h, -1, "titanium_panel", LIT); p.quad(-l, -.09 - h, R + .23 - h, 2 * l, 0, 0, 0, -.07, 0, run ? 0xFFFFD21C : 0xFF8A6A1C, null, GLOW); }
                for (int i = -1; i <= 1; i++) { p.at(MX + i * 3, y, MZ).yaw(s > 0 ? 0 : Math.PI); p.box(-.12, -.42, 1.03, .12, -.24, R + .1, -1, "hazard", LIT); }
            }
            for (int i = 0; i < SLOTS; i++) {
                int c = Math.floorMod(i * 7 + k * 5, 13); if (c == 3 || c == 8 && k != 1) continue; track(p, i * pitch + go, y);
                p.box(-.75, .06, -.64, .75, 1.42, .64, -1, BOX[Math.floorMod(c + k, 4)], LIT); p.box(-.6, -.04, -.5, .6, .05, .5, -1, "hazard", LIT);
                p.quad(-.62, 1.3, .665, .3, 0, 0, 0, -.12, 0, c % 3 == 0 ? 0xFF52F08A : 0xFFFFD21C, null, GLOW);
            }
        }
        // lift: rests at each ring for a moment
        double q = t / 90, j = Math.floor(q), a = stop((long) j), b = stop((long) j + 1), y = a + (b - a) * ease((q - j) * 1.8);
        p.at(MX, y, MZ); p.box(-.8, -.2, -.8, .8, 0, .8, -1, "titanium_panel", LIT); p.box(-.84, -.14, -.84, .84, -.06, .84, 0xFFFFD21C, null, GLOW); p.box(-.55, .02, -.5, .55, .95, .5, -1, "container_white_t", LIT); for (int s = -1; s <= 1; s += 2) p.box(s * .72 - .03, .02, -.03, s * .72 + .03, 11.2 - y - 7.4, .03, 0xFF9098A8, "alu", LIT);
    }
    private static double stop(long n) { return -7.05 + 2.8 * new int[]{0, 2, 1, 3, 0, 1}[(int) Math.floorMod(n, 6L)]; }

    // ------------------------------------------------------------------------------------------------ shredder
    private static final double SY = -8.2, SZ = -5.4, UY = .803, UZ = .596, TILT = -Math.atan2(UY, UZ), L = 11.2, DY = -2, DZ = 2.6;
    private static final String[] SCRAP = {"container_rust_t", "greeble", "alu_panel", "crate", "container_teal_t", "titanium_panel"};
    private static Meshes.Pen axis(Meshes.Pen p, double s) { return p.at(0, SY + UY * s, SZ + UZ * s).pitch(TILT); }
    /** Archimedes' screw in an open trough, lifting scrap to a toothed drum that lets the shreds rain down. */
    private static void shredder(Meshes.Pen p, double t) {
        double turn = t * .05; int per = 10; double lead = 1.55; int n = (int) (L / lead * per);
        axis(p, 0).roll(turn); p.box(-.17, -.17, -.1, .17, .17, L + .3, -1, "alu", LIT);
        for (int i = 0; i < n; i++) {
            axis(p, i * lead / per).roll(turn - i * TAU / per); double w = .34, r0 = .1, r1 = .95, d = .035;
            p.quad(-w, r1, d, 2 * w, 0, 0, 0, r0 - r1, 0, -1, "alu_panel", LIT); p.quad(w, r1, -d, -2 * w, 0, 0, 0, r0 - r1, 0, -1, "alu_panel", LIT); p.quad(-w, r1, -d, 2 * w, 0, 0, 0, 0, 2 * d, 0xFFAEFF32, null, GLOW);
        }
        // trough of three planks with hoops
        for (int i = 0; i < 3; i++) for (int k = 0; k < 7; k++) { double o = (i == 1 ? 0 : .03) + (k & 1) * .025; axis(p, k * L / 7).roll((i - 1) * .92); p.box(-.56, -1.2 - o, .01, .56, -1.08 - o, L / 7 - .01, -1, k % 2 == 0 ? "titanium_panel" : "titanium_rib", LIT); }
        for (int k = 1; k < 7; k += 2) for (int s = -1; s <= 1; s += 2) { axis(p, k * L / 7).roll(s * 1.75); p.box(-.35, -1.34, -.09, .35, -1.05, .09, -1, "hazard", LIT); }
        // scrap riding up between the flights, then over the lip
        double adv = turn / TAU * lead, gap = lead;
        for (int i = 0; i < 7; i++) {
            double s = (adv + i * gap) % (7 * gap); long id = (long) Math.floor((adv + i * gap) / (7 * gap)) * 7 + i; if (s < .7 || s > L - .2) continue; double z = .26 + (id % 3) * .04;
            p.at((id % 2 == 0 ? .42 : -.42), SY + UY * s - .28, SZ + UZ * s + .37).pitch(TILT).yaw(id * 1.3).roll(id + .06 * Math.sin(t * .4 + i)); p.box(-z, -z * .8, -z * .7, z, z * .8, z * .7, -1, SCRAP[(int) Math.floorMod(id, 6L)], LIT);
        }
        for (int i = 0; i < 3; i++) { double k = (t / 42 + i / 3.0) % 1; long id = (long) Math.floor(t / 42 + i / 3.0) * 3 + i; p.at(Math.sin(id * 2.4) * .7, SY + UY * L - .1 + .6 * k - 2.9 * k * k, SZ + UZ * L + .5 + 1.2 * k).yaw(id + k * 3).pitch(id * .7 + k * 5); double z = .3 * (1 - .3 * k); p.box(-z, -z * .7, -z * .8, z, z * .7, z * .8, -1, SCRAP[(int) Math.floorMod(id, 6L)], LIT); }
        // drum
        double w = t * .09; int m = 10; for (int i = 0; i < m; i++) { p.at(0, DY, DZ).roll(Math.PI / 2).yaw(w + i * TAU / m); double h = i % 2 == 0 ? 1.35 : 1.3, o = i % 2 == 0 ? 0 : .02; p.box(-.36 + o, -h, .87, .36 - o, h, 1.17 - o, -1, "titanium_panel", LIT); }
        for (int e = -1; e <= 1; e += 2) { p.at(e * 1.41, DY, DZ).roll(Math.PI / 2).yaw(w); p.ring(1.1, .18, .1, m, 0xFFAEFF32, null, GLOW, 2); }
        for (int i = 0; i < m; i++) for (int j = 0; j < 3; j++) { p.at(-.95 + j * .8 + (i % 2) * .3, DY, DZ).pitch(w + (i + j * .33) * TAU / m); p.box(-.17, 1, -.2, .17, 1.42, .2, -1, "container_rust_t", LIT); p.box(-.1, 1.3, -.02, .1, 1.62, .3, -1, "ivory", LIT); }
        for (int i = 0; i < 16; i++) { double k = (t * .024 + i * .618) % 1; p.at(Math.sin(i * 7.1) * 1.15, DY - 1.6 - 4.6 * k * k, DZ - .3 + Math.cos(i * 4.3) * .7).yaw(i + t * .1).pitch(i + t * .13); double q = .07 + i % 4 * .035; p.box(-q, -q * .5, -q, q, q * .5, q, -1, SCRAP[i % 6], LIT); }
        for (int i = 0; i < 16; i++) { double k = (t * .06 + i * .381) % 1; p.at(-1.3 + i * .17, DY + 1.3 + k * 1.3 - k * k * 2.4, DZ - .4 - k * 1.1 * (.4 + i % 5 * .2)); p.quad(-.05, .05, 0, .1, 0, 0, 0, -.1, 0, Meshes.alpha(k < .4 ? 0xFFF0B0 : 0xFF9A3A, 1 - k), null, HOLO); }
    }
}

package com.dontmove.task.logic;

import java.util.*;

/**
 * Generators for every randomised job. Pure data in, pure data out, so thousands of seeds can be checked without a game.
 * d is the host's task difficulty, 0.5 to 2. Each record is the server's secret; jobs decide which part a workstation may show.
 */
public final class Puzzles {
    private Puzzles() {}

    static int scaled(double base, double d, int min, int max) { return (int) Math.max(min, Math.min(max, Math.round(base * d))); }
    static int[] shuffled(Random r, int n) {
        int[] a = new int[n];
        for (int i = 0; i < n; i++) a[i] = i;
        for (int i = n - 1; i > 0; i--) { int j = r.nextInt(i + 1), t = a[i]; a[i] = a[j]; a[j] = t; }
        return a;
    }

    // 01: how many 5 mL doses of each of four ingredients
    public static final int VESSEL = 20;
    public static int[] formula(Random r, double d) {
        int total = scaled(8, d, 4, 15), kinds = total < 6 ? 3 : 4;
        int[] who = shuffled(r, 4), v = new int[4];
        for (int i = 0; i < kinds; i++) v[who[i]] = 1;
        for (int left = total - kinds; left > 0; left--) { int k; do k = who[r.nextInt(kinds)]; while (v[k] >= 5); v[k]++; }
        return v;
    }

    // 02: three coupled valves. Opening one raises its own gauge and bleeds the other two.
    public static final int NOTCH = 4;
    public record Reactor(int[] sockets, int[] start, int[] solution, double tolerance) {
        public double band(int i) { return coupled(i, solution); }
    }
    public static double coupled(int i, int[] a) { return 50 + 6 * a[i] - 2 * a[(i + 1) % 3] - 2 * a[(i + 2) % 3]; }
    public static Reactor reactor(Random r, double d) {
        int[] sol = new int[3], start = new int[3];
        double tol = Math.max(3.5, Math.min(7, 5 / d));
        int off;
        do {
            off = 0;
            for (int i = 0; i < 3; i++) { sol[i] = r.nextInt(2 * NOTCH + 1) - NOTCH; start[i] = r.nextInt(2 * NOTCH + 1) - NOTCH; }
            for (int i = 0; i < 3; i++) if (sol[i] != start[i] && Math.abs(coupled(i, sol) - coupled(i, start)) > tol + 3) off++;
        } while (off < 3);
        return new Reactor(shuffled(r, 3), start, sol, tol);
    }
    /** Slow visible wander, always small enough that the right notches stay inside the band. */
    public static double drift(int i, int tick) { return 1.6 * Math.sin(tick * 0.021 + i * 2.1) + 1.0 * Math.sin(tick * 0.0137 + i * 4.4); }

    // 03: plug i starts under slot i. target[i] is its socket, reach[i] how many slots its cable spans.
    public record Power(int[] target, int[] reach) {
        public boolean reaches(int plug, int socket) { return Math.abs(plug - socket) <= reach[plug]; }
    }
    public static Power power(Random r) {
        int[] t, reach = new int[5];
        int fixed;
        do { t = shuffled(r, 5); fixed = 0; for (int i = 0; i < 5; i++) if (t[i] == i) fixed++; } while (fixed > 1);
        for (int i = 0; i < 5; i++) reach[i] = Math.max(Math.abs(t[i] - i), 1 + r.nextInt(4));
        return new Power(t, reach);
    }

    // 04: 0 bun, 1 lettuce, 2 tomato, 3 cheese, 4 cooked beef, 5 cooked fish. Always bun ... bun with one cooked layer.
    public static int[] recipe(Random r, double d) {
        int fill = scaled(3, d, 2, 5);
        int[] o = new int[fill + 2];
        int cooked = 1 + r.nextInt(fill), last = -1;
        for (int i = 1; i <= fill; i++) {
            if (i == cooked) { o[i] = 4 + r.nextInt(2); last = -1; continue; }
            int k; do k = 1 + r.nextInt(3); while (k == last);
            o[i] = last = k;
        }
        return o;
    }

    // 05: six parcels, three pads. The manifest hides part of each serial but stays unambiguous.
    public record Parcel(String serial, int stripe, int hazard) {
        public boolean matches(Clue c) {
            if (stripe != c.stripe || hazard != c.hazard) return false;
            for (int i = 0; i < serial.length(); i++) if (c.serial.charAt(i) != '?' && c.serial.charAt(i) != serial.charAt(i)) return false;
            return true;
        }
    }
    public record Clue(String serial, int stripe, int hazard) {}
    public record Cargo(Parcel[] parcels, int[] pads, Clue[] clues) {}
    private static final String LETTERS = "ABCDEFHKLNPRTVXY";
    public static Cargo cargo(Random r) {
        while (true) {
            Parcel[] p = new Parcel[6];
            for (int i = 0; i < 6; i++) p[i] = new Parcel(LETTERS.charAt(r.nextInt(16)) + "-" + (100 + r.nextInt(900)), r.nextInt(4), r.nextInt(4));
            // Decoys share stripe and hazard with a target so all three columns matter.
            for (int i = 0; i < 3; i++) if (r.nextInt(3) != 0) p[i + 3] = new Parcel(p[i + 3].serial, p[i].stripe, p[i].hazard);
            int[] at = shuffled(r, 6);
            Parcel[] s = new Parcel[6];
            for (int i = 0; i < 6; i++) s[at[i]] = p[i];
            int[] pads = {at[0], at[1], at[2]};
            Clue[] c = new Clue[3];
            for (int i = 0; i < 3; i++) {
                char[] ch = p[i].serial.toCharArray();
                int hide = 2 + r.nextInt(3), hide2 = r.nextBoolean() ? 0 : hide;
                ch[hide] = '?'; ch[hide2] = '?';
                c[i] = new Clue(new String(ch), p[i].stripe, p[i].hazard);
            }
            boolean ok = true;
            for (int i = 0; i < 3; i++) { int n = 0; for (Parcel q : s) if (q.matches(c[i])) n++; ok &= n == 1 && s[pads[i]].matches(c[i]); }
            if (ok) return new Cargo(s, pads, c);
        }
    }

    // 06: tubes on the rack by weight (1..6), exactly two of two different weights. Slides are codes shape + 3*nuclei + 9*spikes.
    public record Bio(int[] weights, int reference, int[] slides) {
        public int answer() { for (int i = 0; i < slides.length; i++) if (slides[i] == reference) return i; return -1; }
    }
    public static boolean balanced(int[] slots) {
        for (int w : slots) if (w == 0) return false;
        return slots[0] == slots[2] && slots[1] == slots[3];
    }
    public static Bio bio(Random r) {
        int[] w = shuffled(r, 6), rack = {w[0], w[0], w[1], w[1], w[2], w[3]}, order = shuffled(r, 6), out = new int[6];
        for (int i = 0; i < 6; i++) out[i] = rack[order[i]] + 1;
        int[] s = shuffled(r, 18);
        int ref = s[0];
        int[] four = {s[0], s[1], s[2], s[3]}, o = shuffled(r, 4), slides = new int[4];
        // One slide is a near miss: same outline, one feature off.
        int near = ref < 9 ? ref + 9 : ref - 9;
        if (four[1] != near && four[2] != near && four[3] != near) four[1] = near;
        for (int i = 0; i < 4; i++) slides[i] = four[o[i]];
        return new Bio(out, ref, slides);
    }

    // 07: three trays, distinct species, each wanting water, light and nutrients at levels 0..3
    public record Garden(int[] species, int[][] need, int[][] start) {}
    public static Garden garden(Random r) {
        int[] s = shuffled(r, 6);
        int[][] need = new int[3][3], start = new int[3][3];
        for (int t = 0; t < 3; t++) {
            int wrong;
            do {
                wrong = 0;
                for (int k = 0; k < 3; k++) { need[t][k] = r.nextInt(4); start[t][k] = r.nextInt(4); if (need[t][k] != start[t][k]) wrong++; }
            } while (wrong < 2 || need[t][0] + need[t][1] + need[t][2] < 2);
        }
        return new Garden(new int[]{s[0], s[1], s[2]}, need, start);
    }

    // 08: dial ranges frequency 0..7, phase 0..7, amplitude 0..4; then four keys of six
    public static final int[] DIAL = {8, 8, 5};
    public record Comms(int[] target, int[] start, int[] code) {}
    public static Comms comms(Random r) {
        int[] t = new int[3], s = new int[3], c = new int[4];
        int off;
        do { off = 0; for (int i = 0; i < 3; i++) { t[i] = r.nextInt(DIAL[i]); s[i] = r.nextInt(DIAL[i]); off += Math.abs(t[i] - s[i]); } }
        while (off < 5 || t[0] == s[0] || t[1] == s[1]);
        for (int i = 0; i < 4; i++) do c[i] = r.nextInt(6); while (i > 0 && c[i] == c[i - 1]);
        return new Comms(t, s, c);
    }

    // 09: item kinds 0..8, category is kind / 3
    public static int[] waste(Random r, double d) {
        int n = scaled(5, d, 3, 9);
        int[] bag = shuffled(r, 9), o = new int[n];
        do { bag = shuffled(r, 9); for (int i = 0; i < n; i++) o[i] = bag[i]; } while (Arrays.stream(o).map(k -> k / 3).distinct().count() < Math.min(3, n));
        return o;
    }

    // 10: angles in 5 degree steps. Turning a ring drags the next inner ring with it, so work from the outside in.
    public record Orbits(int[] start, int[] target) {}
    public static Orbits orbits(Random r, double d) {
        int[] s = new int[3], t = new int[3];
        for (int i = 0; i < 3; i++) {
            t[i] = r.nextInt(72) * 5;
            int off = 5 * (12 + r.nextInt(18));
            s[i] = Math.floorMod(t[i] + (r.nextBoolean() ? off : -off), 360);
        }
        return new Orbits(s, t);
    }
    public static void turn(int[] angles, int ring, int dir) {
        angles[ring] = Math.floorMod(angles[ring] + 5 * dir, 360);
        if (ring + 1 < angles.length) angles[ring + 1] = Math.floorMod(angles[ring + 1] + 5 * dir, 360);
    }
    public static int gap(int a, int b) { int g = Math.floorMod(a - b, 360); return Math.min(g, 360 - g); }

    // 12: two different pressures on a 0..100 scale in steps of 4
    public record Pressure(int[] target, int[] start) {}
    public static Pressure pressure(Random r) {
        int a = 5 + r.nextInt(16), b, sa, sb;
        do b = 5 + r.nextInt(16); while (Math.abs(a - b) < 3);
        do sa = r.nextInt(26); while (Math.abs(sa - a) < 5);
        do sb = r.nextInt(26); while (Math.abs(sb - b) < 5);
        return new Pressure(new int[]{a * 4, b * 4}, new int[]{sa * 4, sb * 4});
    }

    // 13: part ids are kind + 4 * model, kinds casing 0, gear 1, spring 2, board 3. The casing always goes first.
    public static int[] blueprint(Random r) {
        int[] rest = shuffled(r, 3), o = new int[4];
        o[0] = 4 * r.nextInt(2);
        for (int i = 0; i < 3; i++) o[i + 1] = rest[i] + 1 + 4 * r.nextInt(2);
        return o;
    }

    // 14
    public static int patches(double d) { return scaled(5, d, 3, 9); }

    // 15
    public record Aquarium(int species, int low, int high, int start, int feed, int portions) {}
    public static Aquarium aquarium(Random r, double d) {
        int mid = 18 + r.nextInt(11), half = d > 1.2 ? 1 : 2, start;
        do start = 14 + r.nextInt(19); while (Math.abs(start - mid) < half + 3);
        return new Aquarium(r.nextInt(3), mid - half, mid + half, start, r.nextInt(3), 1 + r.nextInt(3));
    }

    // 16: 0 up, 1 left, 2 down, 3 right. No run longer than two, so nobody can lean on one key.
    public static int arrows(double d) { return scaled(8, d, 4, 16); }
    public static int[] sequence(Random r, int n) {
        int[] s = new int[n];
        for (int i = 0; i < n; i++) do s[i] = r.nextInt(4); while (i > 1 && s[i] == s[i - 1] && s[i] == s[i - 2]);
        return s;
    }
}

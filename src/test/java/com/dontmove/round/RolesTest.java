package com.dontmove.round;

import java.util.*;

public final class RolesTest {
    static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    public static void main(String[] a) {
        int[][] expect = {{1, 0}, {2, 1}, {3, 1}, {6, 1}, {8, 1}, {11, 1}, {12, 2}};
        for (int[] e : expect) check(RoleDraw.alienCount(e[0], 0) == e[1], "default aliens at " + e[0]);
        for (int n = 1; n <= 12; n++) for (int s = 0; s <= 4; s++) {
            int c = RoleDraw.alienCount(n, s);
            check(n == 1 ? c == 0 : c >= 1 && c <= n - 1, "bounds " + n + "/" + s + " -> " + c);
        }
        check(RoleDraw.weight(0) == 1 && RoleDraw.weight(1) == 1.25 && RoleDraw.weight(6) == 2.5 && RoleDraw.weight(50) == 2.5, "weights");

        // 10,000 samples of a single draw: one recent alien, others on long citizen streaks.
        Random rng = new Random(42);
        List<Integer> roster = List.of(0, 1, 2, 3, 4, 5);
        int[] streaks = {0, 6, 6, 6, 2, 0}, hits = new int[6];
        double total = 0;
        for (int s : streaks) total += RoleDraw.weight(s);
        int n = 10_000;
        for (int i = 0; i < n; i++) for (int id : RoleDraw.draw(roster, r -> streaks[r], 1, rng::nextDouble)) hits[id]++;
        for (int i = 0; i < 6; i++) {
            double p = RoleDraw.weight(streaks[i]) / total, sigma = Math.sqrt(n * p * (1 - p));
            check(Math.abs(hits[i] - n * p) < 4.5 * sigma, "player " + i + " drawn " + hits[i] + ", expected " + n * p);
        }
        check(hits[0] * 2 < hits[1], "a recent alien is less likely");
        // Two aliens from twelve: never a duplicate, never short.
        List<Integer> twelve = new ArrayList<>(); for (int i = 0; i < 12; i++) twelve.add(i);
        for (int i = 0; i < n; i++) check(RoleDraw.draw(twelve, r -> r, 2, rng::nextDouble).size() == 2, "two distinct aliens");
        // Extreme random values stay in range.
        check(RoleDraw.draw(roster, r -> 0, 1, () -> 0.0).contains(0) && RoleDraw.draw(roster, r -> 0, 1, () -> Math.nextDown(1.0)).contains(5), "ends of the range");
    }
}

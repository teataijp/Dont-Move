package com.dontmove.task;

import com.dontmove.core.Room;
import com.dontmove.task.logic.Puzzles;
import com.dontmove.task.logic.Roll;

import java.util.*;

public final class PuzzlesTest {
    static final double[] DIFF = {0.5, 1, 1.5, 2};
    static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    public static void main(String[] a) {
        roll();
        for (int seed = 0; seed < 4000; seed++) for (double d : DIFF) {
            Random r = new Random(seed * 31L + (long) (d * 7));
            String at = " seed " + seed + " d " + d;
            int[] f = Puzzles.formula(r, d);
            int sum = Arrays.stream(f).sum();
            check(sum >= 4 && sum <= Puzzles.VESSEL && Arrays.stream(f).filter(x -> x > 0).count() >= 3 && Arrays.stream(f).allMatch(x -> x >= 0 && x <= 5), "formula" + at);
            reactor(Puzzles.reactor(r, d), at);
            power(Puzzles.power(r), at);
            int[] o = Puzzles.recipe(r, d);
            check(o[0] == 0 && o[o.length - 1] == 0 && o.length >= 4 && o.length <= 7, "recipe ends" + at);
            int cooked = 0; for (int i = 1; i < o.length - 1; i++) { check(o[i] >= 1 && o[i] <= 5, "layer" + at); if (o[i] >= 4) cooked++; }
            check(cooked == 1, "one cooked" + at);
            cargo(Puzzles.cargo(r), at);
            bio(Puzzles.bio(r), at);
            garden(Puzzles.garden(r), at);
            var c = Puzzles.comms(r);
            check(!Arrays.equals(c.start(), c.target()), "wave start" + at);
            for (int i = 0; i < 3; i++) check(c.target()[i] >= 0 && c.target()[i] < Puzzles.DIAL[i] && c.start()[i] < Puzzles.DIAL[i], "dial range" + at);
            for (int k : c.code()) check(k >= 0 && k < 6, "code" + at);
            int[] w = Puzzles.waste(r, d);
            check(w.length >= 3 && Arrays.stream(w).distinct().count() == w.length && Arrays.stream(w).allMatch(k -> k >= 0 && k < 9) && Arrays.stream(w).map(k -> k / 3).distinct().count() == 3, "waste" + at);
            orbits(Puzzles.orbits(r, d), at);
            var p = Puzzles.pressure(r);
            check(Math.abs(p.target()[0] - p.target()[1]) >= 12, "pressures differ" + at);
            for (int i = 0; i < 2; i++) check(p.target()[i] % 4 == 0 && p.start()[i] % 4 == 0 && p.target()[i] >= 20 && p.target()[i] <= 80 && p.start()[i] >= 0 && p.start()[i] <= 100 && Math.abs(p.start()[i] - p.target()[i]) >= 20, "pressure reachable" + at);
            int[] b = Puzzles.blueprint(r);
            check(b[0] % 4 == 0 && Arrays.stream(b).map(x -> x % 4).distinct().count() == 4 && Arrays.stream(b).allMatch(x -> x >= 0 && x < 8), "blueprint" + at);
            int n = Puzzles.patches(d); check(n >= 3 && n <= 9, "patches");
            var q = Puzzles.aquarium(r, d);
            check(q.low() >= 10 && q.high() <= 36 && q.start() >= 10 && q.start() <= 36 && (q.start() < q.low() || q.start() > q.high()) && q.portions() >= 1 && q.portions() <= 3 && q.feed() < 3, "aquarium" + at);
            int[] s = Puzzles.sequence(r, Puzzles.arrows(d));
            check(s.length == (int) Math.round(8 * d), "arrow count" + at);
            for (int i = 0; i < s.length; i++) check(s[i] >= 0 && s[i] < 4 && (i < 2 || s[i] != s[i - 1] || s[i] != s[i - 2]), "arrow run" + at);
        }
        Set<String> seqs = new HashSet<>();
        Random r = new Random(5);
        for (int i = 0; i < 2000; i++) seqs.add(Arrays.toString(Puzzles.sequence(r, 8)));
        check(seqs.size() > 1900, "sequences vary");
    }

    static void roll() {
        int two = 0, n = 0;
        int[] seen = new int[17];
        for (int count = 1; count <= 16; count++) for (long seed = 0; seed < 3000; seed++) {
            var x = Roll.roll(seed * 7919 + count, count);
            check(x.jobs().size() == count, "count " + count);
            check(new HashSet<>(x.jobs()).size() == count, "duplicates");
            check(x.jobs().contains(2) || x.jobs().contains(12), "reserved job at count " + count);
            check(x.equals(Roll.roll(seed * 7919 + count, count)), "deterministic");
            check(x.cleaning() != Room.ATRIUM, "cleaning department");
            for (int j : x.jobs()) seen[j]++;
            if (count == 1) { n++; if (x.jobs().get(0) == 2) two++; }
            if (count == 4) {
                // Four jobs always fit in separate rooms.
                Set<Room> rooms = new HashSet<>();
                for (int j : x.jobs()) if (j != 14) check(rooms.add(Roll.room(j)), "room reuse " + x);
            }
        }
        check(Math.abs(two / (double) n - 0.5) < 0.04, "reserved pick uniform " + two + "/" + n);
        for (int j = 1; j <= 16; j++) check(seen[j] > 3000, "job " + j + " reachable");
    }

    static void reactor(Puzzles.Reactor p, String at) {
        int startOk = 0;
        for (int i = 0; i < 3; i++) {
            check(p.band(i) >= 5 && p.band(i) <= 95, "band on dial" + at);
            check(Math.abs(p.solution()[i]) <= Puzzles.NOTCH && Math.abs(p.start()[i]) <= Puzzles.NOTCH, "notch" + at);
            if (Math.abs(Puzzles.coupled(i, p.start()) - p.band(i)) <= p.tolerance()) startOk++;
            for (int t = 0; t < 2000; t += 97) check(Math.abs(Puzzles.drift(i, t)) < p.tolerance(), "drift stays inside the band" + at);
        }
        check(startOk == 0, "not solved at the start" + at);
        check(new HashSet<>(List.of(p.sockets()[0], p.sockets()[1], p.sockets()[2])).equals(Set.of(0, 1, 2)), "marks" + at);
    }

    static void power(Puzzles.Power p, String at) {
        Set<Integer> s = new HashSet<>();
        int moved = 0;
        for (int i = 0; i < 5; i++) { check(s.add(p.target()[i]) && p.target()[i] >= 0 && p.target()[i] < 5, "permutation" + at); check(p.reaches(i, p.target()[i]), "cable reaches" + at); if (p.target()[i] != i) moved++; }
        check(moved >= 3, "not trivial" + at);
    }

    static void cargo(Puzzles.Cargo c, String at) {
        Set<Integer> used = new HashSet<>();
        for (int i = 0; i < 3; i++) {
            check(used.add(c.pads()[i]), "distinct parcels" + at);
            int hits = 0; for (var q : c.parcels()) if (q.matches(c.clues()[i])) hits++;
            check(hits == 1 && c.parcels()[c.pads()[i]].matches(c.clues()[i]), "clue is unambiguous" + at);
            check(c.clues()[i].serial().contains("?"), "partial serial" + at);
        }
    }

    static void bio(Puzzles.Bio b, String at) {
        int[] n = new int[7];
        for (int w : b.weights()) { check(w >= 1 && w <= 6, "weight" + at); n[w]++; }
        List<Integer> pairs = new ArrayList<>();
        for (int w = 1; w <= 6; w++) { check(n[w] <= 2, "weights" + at); if (n[w] == 2) pairs.add(w); }
        check(pairs.size() == 2 && Puzzles.balanced(new int[]{pairs.get(0), pairs.get(1), pairs.get(0), pairs.get(1)}) && !Puzzles.balanced(new int[]{pairs.get(0), pairs.get(0), pairs.get(1), pairs.get(1)}), "balance" + at);
        check(Arrays.stream(b.slides()).distinct().count() == 4 && b.answer() >= 0, "one matching slide" + at);
    }

    static void garden(Puzzles.Garden g, String at) {
        check(Arrays.stream(g.species()).distinct().count() == 3, "species" + at);
        for (int t = 0; t < 3; t++) { check(!Arrays.equals(g.need()[t], g.start()[t]), "tray starts wrong" + at); for (int k = 0; k < 3; k++) check(g.need()[t][k] >= 0 && g.need()[t][k] < 4, "level" + at); }
    }

    /** Solves outside in, exactly as a player would, and counts the turns. */
    static void orbits(Puzzles.Orbits o, String at) {
        int[] a = o.start().clone();
        int turns = 0;
        for (int i = 0; i < 3; i++) {
            check(Puzzles.gap(a[i], o.target()[i]) >= 60, "far from aligned" + at);
        }
        for (int i = 0; i < 3; i++) {
            int dir = Math.floorMod(o.target()[i] - a[i], 360) <= 180 ? 1 : -1;
            while (Puzzles.gap(a[i], o.target()[i]) > 4) { Puzzles.turn(a, i, dir); check(++turns < 120, "solvable" + at); }
        }
        for (int i = 0; i < 3; i++) check(a[i] == o.target()[i], "aligned" + at);
    }
}

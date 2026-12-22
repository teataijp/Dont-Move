package com.dontmove.round;

import com.dontmove.core.Role;
import com.dontmove.core.Stat;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;

import static com.dontmove.core.Stat.*;

/** Humorous end-of-round awards. An award only exists when somebody actually did the thing. Pure. */
public final class Awards {
    /** One finished player. */
    public record Entry(Role role, boolean alive, Map<Stat, Double> stats) {
        double get(Stat s) { return stats.getOrDefault(s, 0.0); }
        boolean alien() { return role == Role.ALIEN; }
        double accuracy() { return get(SHOTS) <= 0 ? 0 : get(HITS) / get(SHOTS); }
    }
    /** player is an index into the entry list; value is what the caption shows. */
    public record Award(Kind kind, int player, double value) {}
    private record Table(List<Entry> all, int duration) {
        int living() { int n = 0; for (Entry e : all) if (e.alive) n++; return n; }
        double firstDeath() { double t = Double.MAX_VALUE; for (Entry e : all) if (!e.alive) t = Math.min(t, e.get(TICKS_SURVIVED)); return t; }
    }

    /** Ordered from most to least memorable. The scorer returns 0 or less for players who do not qualify. */
    public enum Kind {
        FREQUENT_FLYER("m", (e, t) -> atLeast(e.get(THROW_TRAVEL), 6)),
        HUMAN_BOWLING_BALL("", (e, t) -> atLeast(e.get(SECONDARY_HITS), 1)),
        SUSPICIOUSLY_HELPFUL("", (e, t) -> e.alien() ? atLeast(e.get(ALIEN_WORK), 1) : 0),
        FLOOR_INSPECTOR("s", (e, t) -> atLeast(e.get(VOLUNTARY_RAGDOLL_TICKS) / 20, 4)),
        PROFESSIONAL_YAPPER("s", (e, t) -> atLeast(e.get(SPEAKING_TICKS) / 20, 30)),
        WARNING_SHOTS_ONLY("%", (e, t) -> e.get(SHOTS) >= 4 && e.accuracy() < 0.25 ? 100 - e.accuracy() * 100 : 0),
        PERSONAL_SPACE_INVADER("", (e, t) -> atLeast(e.get(GRABS), 2)),
        HANDS_OFF_MY_FRIEND("", (e, t) -> atLeast(e.get(RESCUES), 1)),
        VENTILATION_CRITIC("s", (e, t) -> atLeast(e.get(VENT_TICKS) / 20, 10)),
        EARLY_CHECKOUT("s", (e, t) -> !e.alive && t.all.size() > 2 && e.get(TICKS_SURVIVED) <= t.firstDeath() && e.get(TICKS_SURVIVED) < 1800 ? Math.max(1, e.get(TICKS_SURVIVED) / 20) : 0),
        INTERIOR_DECORATOR("", (e, t) -> atLeast(e.get(THROWS), 10)),
        CRASH_TEST_VOLUNTEER("HP", (e, t) -> atLeast(e.get(DAMAGE_RECEIVED), 30)),
        LOST_TOURIST("m", (e, t) -> e.get(OBJECTIVES) == 0 && !e.alien() ? atLeast(e.get(DISTANCE), 1200) : 0),
        STATUE_IMPRESSION("m", (e, t) -> e.alive && t.duration >= 2400 && e.get(DISTANCE) > 0 && e.get(DISTANCE) < 150 ? 151 - e.get(DISTANCE) : 0),
        STEADY_HANDS("%", (e, t) -> e.get(SHOTS) >= 3 && e.accuracy() >= 0.75 ? e.accuracy() * 100 : 0),
        EMPLOYEE_OF_THE_MONTH("", (e, t) -> e.alien() ? 0 : atLeast(e.get(OBJECTIVES), 2)),
        LAST_ONE_BREATHING("", (e, t) -> e.alive && t.all.size() > 2 && t.living() == 1 ? 1.0 : 0.0);

        public final String unit;
        private final BiFunction<Entry, Table, Double> score;
        Kind(String unit, BiFunction<Entry, Table, Double> score) { this.unit = unit; this.score = score; }
        public String key() { return "award.dontmove." + name().toLowerCase(java.util.Locale.ROOT); }
        /** The number to print for a winning score. */
        double shown(double score) { return this == STATUE_IMPRESSION ? 151 - score : this == WARNING_SHOTS_ONLY ? 100 - score : score; }
    }

    private Awards() {}

    private static double atLeast(double v, double min) { return v >= min ? v : 0; }

    /** Up to max awards. First pass gives everyone at most one so more people get a laugh, then the remainder fill up. */
    public static List<Award> pick(List<Entry> players, int durationTicks, int max) {
        Table table = new Table(players, durationTicks);
        List<Award> all = new ArrayList<>();
        for (Kind k : Kind.values()) {
            int best = -1; double top = 0;
            for (int i = 0; i < players.size(); i++) { double v = k.score.apply(players.get(i), table); if (v > top) { top = v; best = i; } }
            if (best >= 0) all.add(new Award(k, best, k.shown(top)));
        }
        List<Award> out = new ArrayList<>();
        Set<Integer> seen = new HashSet<>();
        for (Award a : all) if (out.size() < max && seen.add(a.player)) out.add(a);
        for (Award a : all) if (out.size() < max && !out.contains(a)) out.add(a);
        out.sort(java.util.Comparator.comparing(Award::kind));
        return out;
    }
}

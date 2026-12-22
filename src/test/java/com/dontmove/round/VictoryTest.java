package com.dontmove.round;

import com.dontmove.core.Role;
import com.dontmove.core.Stat;
import com.dontmove.round.Victory.Cause;

import java.util.*;

public final class VictoryTest {
    static void eq(Object a, Object b, String what) { if (!Objects.equals(a, b)) throw new AssertionError(what + ": expected " + b + " but was " + a); }

    public static void main(String[] x) {
        eq(Victory.resolve(false, 3, 1, false, false), null, "play continues");
        eq(Victory.resolve(true, 3, 1, false, false), Cause.FINAL_OBJECTIVE, "final job");
        eq(Victory.resolve(false, 3, 0, false, false), Cause.ALIENS_ELIMINATED, "aliens dead");
        eq(Victory.resolve(false, 0, 1, false, false), Cause.CITIZENS_ELIMINATED, "citizens dead");
        eq(Victory.resolve(false, 3, 1, true, false), Cause.TIMEOUT, "timeout");
        eq(Victory.resolve(true, 3, 1, true, false), Cause.FINAL_OBJECTIVE, "final job at the buzzer");
        eq(Victory.resolve(false, 2, 0, true, false), Cause.ALIENS_ELIMINATED, "last alien dies at the buzzer");
        eq(Victory.resolve(false, 0, 0, false, false), Cause.CITIZENS_ELIMINATED, "total wipe goes to the aliens");
        eq(Victory.resolve(false, 0, 0, true, false), Cause.CITIZENS_ELIMINATED, "total wipe at the buzzer");
        eq(Victory.resolve(true, 0, 0, true, false), Cause.FINAL_OBJECTIVE, "wipe together with the final job");
        eq(Victory.resolve(false, 1, 0, false, true), null, "a trial has no empty-team victory");
        eq(Victory.resolve(false, 1, 0, true, true), Cause.TIMEOUT, "trial timeout");
        for (Cause c : Cause.values()) eq(c.winner, c == Cause.TRIAL_EXIT ? null : c == Cause.FINAL_OBJECTIVE || c == Cause.ALIENS_ELIMINATED ? Role.CITIZEN : Role.ALIEN, c + " winner");

        // Awards
        var idle = new Awards.Entry(Role.CITIZEN, true, Map.of());
        eq(Awards.pick(List.of(idle, idle), 1000, 5), List.of(), "nobody qualifies");
        var flyer = new Awards.Entry(Role.CITIZEN, false, Map.of(Stat.THROW_TRAVEL, 14.0, Stat.TICKS_SURVIVED, 3000.0));
        var helper = new Awards.Entry(Role.ALIEN, true, Map.of(Stat.ALIEN_WORK, 2.0, Stat.OBJECTIVES, 2.0, Stat.SPEAKING_TICKS, 1300.0));
        var fakeHelper = new Awards.Entry(Role.CITIZEN, true, Map.of(Stat.VOLUNTARY_RAGDOLL_TICKS, 200.0, Stat.SHOTS, 5.0, Stat.HITS, 1.0));
        var got = Awards.pick(List.of(flyer, helper, fakeHelper), 6000, 5);
        eq(got.stream().map(a -> a.kind() + "@" + a.player()).toList(),
                List.of("FREQUENT_FLYER@0", "SUSPICIOUSLY_HELPFUL@1", "FLOOR_INSPECTOR@2", "PROFESSIONAL_YAPPER@1", "WARNING_SHOTS_ONLY@2"), "awards");
        eq(got.get(2).value(), 10.0, "floor time in seconds");
        eq(got.get(4).value(), 20.0, "accuracy shown, not its complement");
        eq(Awards.pick(List.of(flyer, helper, fakeHelper), 6000, 2).size(), 2, "limit");
        if (Awards.Kind.values().length < 12) throw new AssertionError("too few awards");
    }
}

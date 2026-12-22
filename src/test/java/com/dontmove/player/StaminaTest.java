package com.dontmove.player;

import com.dontmove.core.HealthPools;

public final class StaminaTest {
    static void near(double a, double b, double tol, String what) { if (Math.abs(a - b) > tol) throw new AssertionError(what + ": " + a + " != " + b); }
    static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    public static void main(String[] a) {
        Stamina s = new Stamina();
        for (int i = 0; i < 239; i++) s.tick(true);
        check(s.canSprint(), "still running at 11.95 s");
        s.tick(true);
        check(s.value() == 0 && !s.canSprint() && s.tired(), "spent at exactly 12 s");
        for (int i = 0; i < 40; i++) s.tick(false);
        check(s.value() == 0, "nothing back during the 2 s rest");
        for (int i = 0; i < 160; i++) s.tick(false);
        near(s.value(), 1, 1e-4, "full after 8 s more"); check(!s.tired(), "rested");

        s.reset();
        for (int i = 0; i < 240; i++) s.tick(true);
        for (int i = 0; i < 40 + 23; i++) s.tick(false);
        check(!s.canSprint(), "no stutter-sprinting at the bottom");
        for (int i = 0; i < 3; i++) s.tick(false);
        check(s.canSprint(), "sprint returns at 15 percent");

        s.reset();
        for (int i = 0; i < 240; i++) s.tick(true);
        s.feed(0.3f, 100);
        check(s.canSprint() && !s.tired(), "food lifts exhaustion"); near(s.value(), 0.3, 1e-4, "food restores");
        for (int i = 0; i < 100; i++) s.tick(true);
        near(s.value(), 0.3, 1e-4, "no drain while suppressed");
        s.tick(true); check(s.value() < 0.3f, "drain resumes");
        s.feed(5, 0); near(s.value(), 1, 0, "capped"); s.feed(Float.NaN, 0); near(s.value(), 1, 0, "NaN ignored");

        // Rest must be continuous.
        s.reset(); for (int i = 0; i < 100; i++) s.tick(true);
        float low = s.value();
        for (int i = 0; i < 39; i++) s.tick(false);
        s.tick(true); for (int i = 0; i < 40; i++) s.tick(false);
        check(s.value() < low, "a single sprint tick restarts the rest");

        health();
    }

    /** Section 02's worked example and T06. */
    static void health() {
        HealthPools p = new HealthPools(20, 40, 60);
        p.damage(false, 12); near(p.hp(false), 8, 0, "8/20");
        p.damage(true, 16); near(p.hp(true), 24, 0, "24/40"); near(p.hp(false), 8, 0, "inactive pool untouched");
        for (int i = 0; i < 60; i++) p.tick();
        near(p.hp(false), 8, 0, "no early human gain"); near(p.hp(true), 24, 0, "no early creature gain");
        for (int i = 0; i < 40; i++) p.tick();
        near(p.hp(false), 12, 0, "12/20"); near(p.hp(true), 32, 0, "32/40");
        for (int i = 0; i < 500; i++) p.tick();
        near(p.hp(false), 20, 0, "human cap"); near(p.hp(true), 40, 0, "creature cap");

        p = new HealthPools(20, 40, 60);
        p.damage(false, 5);
        for (int i = 0; i < 59; i++) p.tick();
        p.damage(false, 1);
        for (int i = 0; i < 60; i++) p.tick();
        near(p.hp(false), 14, 0, "hit at tick 59 restarts the delay");
        p.tick(); near(p.hp(false), 14.1, 1e-9, "then heals 0.1");
        check(p.damage(false, 99), "lethal"); for (int i = 0; i < 300; i++) p.tick();
        near(p.hp(false), 0, 0, "zero never heals");
    }
}

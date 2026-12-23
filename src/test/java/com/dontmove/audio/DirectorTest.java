package com.dontmove.audio;

import com.dontmove.audio.dynamic.*;
import com.dontmove.audio.dynamic.Stings.Sting;
import com.dontmove.audio.dynamic.Tension.Senses;
import com.dontmove.core.Layout;
import com.dontmove.core.Room;

import java.util.*;

public final class DirectorTest {
    static void check(boolean b, String s) { if (!b) throw new AssertionError(s); }

    public static void main(String[] a) { tension(); hidden(); layers(); stings(); ducks(); spaces(); schedule(); }

    static Senses see(float s) { return new Senses(s, false, false, 0, 0, 1); }

    static void tension() {
        Tension t = new Tension();
        for (int i = 0; i < 40; i++) t.tick(see(1));
        check(t.value() > .85f, "two seconds of a creature in view " + t.value());
        float top = t.value(), last = top;
        for (int i = 0; i < 20 * 20; i++) { t.tick(Senses.CALM); check(t.value() <= last, "only falls"); last = t.value(); }
        check(last > .3f && last < .6f, "still uneasy after 20 s " + last);
        for (int i = 0; i < 90 * 20; i++) t.tick(Senses.CALM);
        check(t.value() < .03f, "calm again after two minutes " + t.value());
        for (int i = 0; i < 4000; i++) t.tick(new Senses(0, false, false, 9, 9, 1));
        check(t.value() < Levels.UNEASE_AT && t.value() > .1f, "alone and late is never a fear layer " + t.value());
        t.reset();
        for (int i = 0; i < 500; i++) { t.feel(.6f, .78f); check(t.value() <= .78f, "noise is capped"); }
        for (int i = 0; i < 100; i++) t.tick(new Senses(1, true, true, 1, 1, 0));
        check(t.value() > .95f && t.value() <= 1, "grabbed");
        t.feel(1, .5f); check(t.value() > .95f, "a small shock never lowers it");
        check(Tension.target(new Senses(0, false, false, 0, 0, .1f)) > .3f, "wounded");
    }

    /** A creature the player cannot see or hear leaves exactly the same value as no creature. */
    static void hidden() {
        double tan = Math.tan(Math.toRadians(35)), wide = tan * 16 / 9;
        check(Tension.sight(5, 0, 0, wide, tan, true) == 1, "in plain view");
        check(Tension.sight(30, 0, 0, wide, tan, true) < .7f, "far off");
        float[] nothing = {Tension.sight(5, 0, 0, wide, tan, false), Tension.sight(-5, 0, 0, wide, tan, true), Tension.sight(5, 9, 0, wide, tan, true), Tension.sight(5, 0, 5, wide, tan, true), Tension.sight(60, 0, 0, wide, tan, true)};
        for (int i = 0; i < nothing.length; i++) {
            Tension with = new Tension(), without = new Tension(); Stings s = new Stings();
            for (int k = 0; k < 600; k++) {
                with.feel(Tension.heard("alien.step", .049f), .78f); with.tick(see(nothing[i])); without.tick(Senses.CALM);
                check(s.tick(nothing[i] > 0, false, false, 1, with.value()) == null, "no stinger for it");
            }
            check(with.value() == without.value() && with.value() == 0, "leak in case " + i);
        }
        check(Tension.heard("alien.lunge_leap", .6f) > Tension.heard("alien.step", .6f) && Tension.heard("alien.step", .6f) > 0, "louder deeds weigh more");
        check(Tension.heard("alien.denied", 1) == 0 && Tension.heard("weapon.shell", 1) == 0 && Tension.heard("door.open", 1) == 0, "harmless noises");
    }

    static void layers() {
        float[] v = new float[4], o = new float[4];
        Stems.levels(0, 0, v); check(v[0] > 0 && v[1] == 0 && v[2] == 0 && v[3] == 0, "only hollow at rest");
        Stems.levels(.5f, 0, v); check(v[1] > 0 && v[2] == 0, "unease");
        Stems.levels(1, 0, v); check(v[1] > 0 && v[2] > 0 && v[3] > 0, "everything");
        for (float t = 0; t <= 1; t += .005f) {
            Stems.levels(t, 40, v); if (t > 0) for (int i = 0; i < 4; i++) check(Math.abs(v[i] - o[i]) < .06f, "jump in layer " + i + " at " + t);
            check(v[0] * v[0] + v[1] * v[1] + v[2] * v[2] + v[3] * v[3] < Levels.SCORE_POWER, "power"); System.arraycopy(v, 0, o, 0, 4);
        }
        check(Stems.bpm(0, 1) == 60 && Math.abs(Stems.bpm(1, 1) - 150) < .01, "heart rate"); check(Stems.heart(.3f, 1) == 0 && Stems.heart(.9f, 1) > .3f && Stems.heart(0, .1f) > .3f, "heart level");
        for (int i = 0; i < 20000; i++) check(Math.abs(Stems.drift(i % 40, i * .7)) <= 1, "drift");
        // 8 streaming channels: four layers and three beds, with prowl and clock never more than seven together
        check(Stems.budget(8) == 7 && Stems.budget(5) == 4 && Stems.budget(2) == 2, "budget");
        for (int score = 1; score <= 6; score++) check(score + Stems.beds(7, score) == 7, "streams with " + score);
    }

    static Sting run(Stings s, int ticks, boolean seen, boolean grabbed, float health, float tension) { Sting r = null; for (int i = 0; i < ticks; i++) { Sting x = s.tick(seen, false, grabbed, health, tension); if (x != null) { check(r == null, "one at a time"); r = x; } } return r; }

    static void stings() {
        Stings s = new Stings();
        check(run(s, 100, false, false, 1, 0) == null, "nothing"); check(run(s, 200, true, false, 1, .9f) == Sting.SIGHT, "first sight");
        check(run(s, 100, false, false, 1, .9f) == null && run(s, 100, true, false, 1, .9f) == null, "a short loss of sight is nothing new");
        check(run(s, 100, false, true, 1, 1) == Sting.GRAB, "grab"); check(run(s, 300, false, false, .2f, .8f) == Sting.HURT, "hurt");
        check(run(s, 300, false, false, 1, .2f) == Sting.RELEASE, "release"); check(run(s, 5000, false, false, 1, .2f) == null, "once");
        check(run(s, 100, true, false, 1, .9f) == Sting.SIGHT_AGAIN, "back again");
        check(s.tick(false, true, false, 1, .5f) == Sting.BODY && s.tick(false, true, false, 1, .5f) == null, "body");
    }

    static void ducks() {
        Ducks d = new Ducks(); d.tick(false, 0, 1); check(d.beds() == 1 && d.score() == 1 && d.all() == 1, "open");
        d.tick(false, .005f, 1); check(d.beds() == 1, "talk too faint to hear must not show");
        for (int i = 0; i < 60; i++) d.tick(true, 0, 1); check(d.score() < .45f && d.beds() < .6f, "announcement");
        for (int i = 0; i < 300; i++) d.tick(false, 0, 1); check(d.beds() > .99f, "recovers");
        d.blast(1); check(d.beds() < .3f, "blast at once"); for (int i = 0; i < 60; i++) d.tick(false, 0, 1); check(d.beds() > .95f, "and gone in three seconds");
        for (int i = 0; i < 200; i++) d.tick(false, 0, .05f); check(d.all() < .85f && d.all() > .75f, "badly hurt, slightly quieter");
    }

    static void spaces() {
        Set<Space> all = new HashSet<>(List.of(Space.CORRIDOR, Space.DUCT, Space.SHUTTLE, Space.OUTSIDE));
        for (Room r : Room.values()) all.add(Space.of(r));
        check(all.size() == Room.values().length + 4, "every room its own");
        for (Space s : all) check(s.density() >= 0 && s.density() <= 1 && s.diffusion() >= 0 && s.diffusion() <= 1 && s.decay() >= .1 && s.decay() <= 20 && s.hf() >= .1 && s.hf() <= 2 && s.bright() <= 1 && s.early() <= 3.16 && s.earlyDelay() <= .3 && s.late() <= 10 && s.lateDelay() <= .1, "inside OpenAL's limits " + s);
        Space s = Space.SHUTTLE; int n = 0; while (s != Space.of(Room.REACTOR) && n < 100) { s = s.toward(Space.of(Room.REACTOR), .2f); n++; }
        check(n > 5 && n < 40, "glides and arrives " + n);
    }

    static void schedule() {
        Set<String> names = new TreeSet<>(); int district = 0, count = 0;
        double[][] vents = {{0, 0}, {-12, -47}, {54, 11}, {36, 47}};
        for (Layout map : Layout.ALL) for (int round = 1; round < 60; round++) {
            StationLife one = new StationLife(round, map, vents), two = new StationLife(round, map, vents), late = new StationLife(round, map, vents);
            int last = -9999; String before = ""; late.poll(9000);
            for (int t = 0; t < 18000; t++) {
                StationLife.Event e = one.poll(t); if (t % 3 == 0) { StationLife.Event f = two.poll(t); if (f != null) check(f.tick() <= t && f.tick() > t - 3, "on time"); }
                if (t > 9000) check(Objects.equals(late.poll(t), e), "a late joiner hears the same");
                if (e == null) continue;
                if (last > 0) check(t - last >= Levels.SHIP_MIN && t - last <= Levels.SHIP_MAX, "gap " + (t - last)); check(!e.name().equals(before), "no repeats");
                last = t; before = e.name(); names.add(e.name()); count++;
                if (e.district()) { district++; Room r = Layout.now() == map ? Room.at(e.x(), e.z()) : map.room(e.x(), e.z()); check(r != null, "inside its district"); continue; }
                boolean over = e.y() > 64 + 8 && map.away(e.x(), e.z()) < 9;
                if (over) for (double[] v : vents) check(Math.hypot(v[0] - e.x(), v[1] - e.z()) >= 8, "above a vent");
                check(e.y() <= 50 || map.away(e.x(), e.z()) > 12 || over && e.y() >= 64 + 8 + 14, "inside the station " + e);
            }
        }
        check(names.size() == 12, "all twelve " + names); check(district > count / 5 && district < count / 2, "share of districts");
        StationLife.Event x = new StationLife.Event(0, "ship.groan", 0, 0, 0, 1, .5f, false); check(StationLife.fits(x, 0) && !StationLife.fits(x, .9f), "quiet when tense");
        check(StationLife.level(5, true) == 0 && StationLife.level(15, false) == 1 && StationLife.level(45, false) > .5 && StationLife.level(200, false) == 0, "distance");
        System.out.println("  " + count + " station events checked");
    }
}

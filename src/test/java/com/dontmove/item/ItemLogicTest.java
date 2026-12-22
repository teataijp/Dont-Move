package com.dontmove.item;

import java.util.SplittableRandom;

/** Ammunition, spawn guarantees, damage curves and rigid body behaviour. */
public final class ItemLogicTest {
    static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    public static void main(String[] a) {
        System.setProperty("dontmove.props", "src/main/resources/dontmove/props.json");
        calc(); ammo(); spawns(); curves(); table(); physics();
    }

    static void calc() {
        String[][] c = {{"12+7=", "19"}, {"5/2=", "2.5"}, {"1/3=", "0.333333333"}, {"2*3+4=", "10"}, {"7/0=", "ERROR"}, {"7/0=C4", "4"}, {"0.1+0.2=", "0.3"}, {"9-12=", "-3"}, {"8008", "8008"}, {"100*2=", "200"}};
        for (String[] t : c) { Calc k = new Calc(); for (char x : t[0].toCharArray()) k.key(x); check(k.text().equals(t[1]), t[0] + " gave " + k.text()); }
    }

    static void ammo() {
        int n = 10_000;
        for (Gun g : Gun.values()) {
            int[] c = new int[9]; int sum = 0;
            for (int i = 1; i <= 7; i++) sum += g.odds(i);
            check(sum == 100, g + " odds total " + sum);
            for (int s = 0; s < n; s++) c[g.rollAmmo(new SplittableRandom(s * 31L + g.ordinal()))]++;
            check(c[0] == 0, "never zero");
            for (int i = 1; i <= 8; i++) {
                double p = g.odds(i) / 100.0, tol = 4 * Math.sqrt(n * p * (1 - p)) + 1;
                check(Math.abs(c[i] - n * p) <= (p == 0 ? 0 : tol), g + " count " + i + " was " + c[i]);
            }
        }
    }

    static void spawns() {
        int n = 10_000, none = 0; int[] c = new int[3];
        for (int s = 0; s < n; s++) {
            boolean[] r = Gun.rollSpawns(new SplittableRandom(s), 45, 65, 80);
            check(r.length == 3 && (r[0] || r[1] || r[2]), "a firearm in every round");
            for (int i = 0; i < 3; i++) if (r[i]) c[i]++;
        }
        double miss = .55 * .35 * .2; double[] base = {.45, .65, .8};
        for (int i = 0; i < 3; i++) {
            double p = base[i] + miss * base[i] / 1.9;
            check(Math.abs(c[i] / (double) n - p) < .02, "spawn rate " + i + " " + c[i]);
        }
        for (int s = 0; s < 2000; s++) {
            boolean[] r = Gun.rollSpawns(new SplittableRandom(s), 0, 0, 0); int k = 0; for (boolean b : r) if (b) k++;
            check(k == 1, "exactly one with zero chances");
            r = Gun.rollSpawns(new SplittableRandom(s), 0, 5, 0); check(!r[0] && r[1] && !r[2], "weighted pick respects zero weights");
        }
    }

    static void curves() {
        check(Curves.impact(.4, 1, .3) == 0, "slow mug harmless");
        PropDef mug = Props.get("mug"), fuel = Props.get("fuel_container"), ball = Props.get("bowling_ball"), plush = Props.get("plush_toy");
        double m = Curves.impact(mug.mass, mug.hard, mug.throwSpeed), f = Curves.impact(fuel.mass, fuel.hard, fuel.throwSpeed);
        check(m > .5 && m < 2.5, "mug barely hurts " + m); check(f >= 20, "fuel container kills " + f);
        double b = Curves.impact(ball.mass, ball.hard, ball.throwSpeed); check(b > 8 && b < 20, "bowling ball " + b);
        check(Curves.impact(plush.mass, plush.hard, 3) == 0, "plush harmless");
        for (double v = 0; v < 3; v += .05) check(Curves.impact(2, 1, v + .05) >= Curves.impact(2, 1, v), "monotonic");
        check(Curves.power(0) == .5 && Curves.power(20) == 1 && Curves.power(500) == 1, "throw power");
        check(Gun.SHOTGUN.falloff(10) == 1 && Gun.SHOTGUN.falloff(35.01) == 0 && Gun.SHOTGUN.falloff(20) < 1, "falloff");
        check(Gun.SHOTGUN.cadence == 25 && Gun.DESERT_EAGLE.cadence == 11 && Gun.TASER.cadence == 40, "cadence");
    }

    static void table() {
        check(Props.ALL.size() >= 70, "roster size");
        for (PropDef d : Props.ALL.values()) {
            check(d.mass > 0 && d.half.length == 3 && d.grip.length == 3 && d.restitution < 1 && d.cooldown > 0, d.id);
            for (float h : d.half) check(h > 0 && h <= 24, d.id + " size");
            for (String r : d.rooms) com.dontmove.core.Room.valueOf(r);
        }
        check(Props.get("knife").melee == 7 && Props.get("knife").reach == 2.3f && Props.get("knife").cooldown == 13, "knife");
        check(Props.get("crowbar").melee == 5 && Props.get("crowbar").reach == 3f && Props.get("crowbar").cooldown == 19, "crowbar");
        for (String banned : new String[]{"flashlight", "radio", "walkie", "helmet"}) check(Props.get(banned) == null, banned);
    }

    static final class Quiet implements PropBody.Listener {
        double max; public boolean impact(double s, double nx, double ny, double nz, double px, double py, double pz) { max = Math.max(max, s); return true; }
        public boolean moved(double x, double y, double z) { return true; }
    }

    static void physics() {
        // floor of separate unit blocks, a wall at x = 6 and a table edge
        java.util.List<double[]> l = new java.util.ArrayList<>();
        for (int x = -14; x < 14; x++) for (int z = -5; z < 5; z++) l.add(new double[]{x, -1, z, x + 1, 0, z + 1});
        for (int z = -5; z < 5; z++) for (int y = 0; y < 5; y++) l.add(new double[]{6, y, z, 7, y + 1, z + 1});
        double[] w = new double[l.size() * 6]; for (int i = 0; i < l.size(); i++) System.arraycopy(l.get(i), 0, w, i * 6, 6);
        SplittableRandom r = new SplittableRandom(4);
        for (PropDef d : Props.ALL.values()) for (int k = 0; k < 6; k++) {
            PropBody b = new PropBody(d);
            b.x = -3; b.y = 1.7; b.z = 0; b.q.rotationXYZ(r.nextDouble() * 6, r.nextDouble() * 6, r.nextDouble() * 6);
            if (k < 3) { b.vx = d.throwSpeed * (k == 0 ? 1.5 : 1); b.vy = .1; b.wx = r.nextDouble() - .5; b.wz = r.nextDouble() - .5; }
            boolean rest = false; int t = 0; Quiet q = new Quiet();
            for (; t < 900 && !rest; t++) { rest = b.tick(w, l.size(), q); check(b.x < 6.01 && b.y > -.02, d.id + " tunnelled at tick " + t + " " + b.x + " " + b.y); if (b.x < -13.5 || Math.abs(b.z) > 4.5) break; }
            if (!rest) { check(d.round() && t < 899 || t < 899, d.id + " never settled, v=" + b.speed()); continue; }
            double low = b.y - b.extent(1);
            check(low > -.07 && low < .06, d.id + " floats or sinks: " + low + " after " + t);
            check(k > 2 || t < 420, d.id + " slow to settle " + t);
        }
        PropBody b = new PropBody(Props.get("basketball")); b.y = 3; Quiet q = new Quiet(); double peak = 0; boolean down = false;
        for (int t = 0; t < 60; t++) { b.tick(w, l.size(), q); if (b.vy > 0) down = true; if (down) peak = Math.max(peak, b.y); }
        check(peak > 1.4 && peak < 2.9, "basketball bounce height " + peak);
        PropBody c = new PropBody(Props.get("traffic_cone")); c.y = 1.4; c.q.rotationXYZ(.9, 0, 0); boolean rest = false;
        for (int t = 0; t < 200 && !rest; t++) rest = c.tick(w, l.size(), q);
        org.joml.Vector3d up = c.q.transform(new org.joml.Vector3d(0, 1, 0)); check(rest && up.y > .95, "dropped cone stands up " + up);
        // glancing ricochet keeps its tangential speed, a square hit does not
        PropBody g = new PropBody(Props.get("wrench")); g.x = 0; g.y = 2; g.vx = .3; g.vz = 0; g.vy = -1;
        for (int t = 0; t < 4; t++) g.tick(w, l.size(), q);
        check(g.vy > -.3 && g.vx > 0, "ricochet");
    }
}

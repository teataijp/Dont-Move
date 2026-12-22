package com.dontmove.player;

public final class MoveMathTest {
    static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    static int reach(MoveMath m, double target) {
        double v = 0; int t = 0;
        while (v < target * 0.98 && t < 200) { m.accelerate(v, 0, target, 0, true, 1, false); v = m.x; t++; }
        for (int i = 0; i < 20; i++) { m.accelerate(v, 0, target, 0, true, 1, false); v = m.x; }
        StaminaTest.near(v, target, 1e-9, "settles exactly on the target speed");
        return t;
    }

    public static void main(String[] a) {
        MoveMath m = new MoveMath();
        int walk = reach(m, MoveMath.WALK), sprint = reach(m, MoveMath.SPRINT);
        reach(m, MoveMath.CROUCH);
        check(walk >= 4 && walk <= 9, "walk start takes 4..9 ticks: " + walk);
        check(sprint > walk && sprint <= 12, "sprint takes longer: " + sprint);
        double v = MoveMath.SPRINT, d = 0; int t = 0;
        while (v > 0 && t < 100) { m.accelerate(v, 0, 0, 0, true, 1, false); v = m.x; d += v; t++; }
        check(d > 0.3 && d < 1.3, "sprint braking distance " + d);
        v = MoveMath.SPRINT; int soft = 0;
        while (v > MoveMath.WALK && soft < 100) { m.accelerate(v, 0, MoveMath.WALK, 0, true, 1, true); v = m.x; soft++; }
        check(soft >= 8, "exhausted sprint fades out slowly: " + soft);
        m.accelerate(0.3, 0, 0, 0, true, 0, false); check(m.x > 0.29, "ice keeps you sliding");
        m.accelerate(0.35, 0, 0, 0, false, 1, false); check(m.x > 0.34, "momentum survives in the air");

        // A runner hits someone standing still: both clients solve their own half, momentum is conserved and handed over.
        MoveMath r = new MoveMath(), s = new MoveMath();
        double closing = r.push(0.35, 0, 0, 0, -0.6, 0); s.push(0, 0, 0.35, 0, 0.6, 0);
        StaminaTest.near(r.x + s.x, 0.35, 1e-9, "momentum conserved");
        check(s.x > 0.15 && r.x < 0.2 && closing > 0.3, "the standing player is shoved");
        check(r.push(0, 0, 0, 0, 0.7, 0) == 0 && r.x == 0, "no force without contact");
        r.push(0, 0, 0, 0, 0.3, 0); check(r.x > 0, "overlap separates");

        gait(); pose(); rate();
    }

    static void gait() {
        Gait g = new Gait(); int steps = 0;
        for (int i = 0; i < 200; i++) if (g.step(MoveMath.WALK, true, true, Gait.Pace.WALK)) steps++;
        check(steps >= 20 && steps <= 24, "walking cadence " + steps);
        g.reset(); for (int i = 0; i < 200; i++) check(!g.step(0.3, false, true, Gait.Pace.SPRINT), "carried without input is silent");
        g.reset(); for (int i = 0; i < 200; i++) check(!g.step(0.3, true, false, Gait.Pace.SPRINT), "no footsteps in the air");
        g.reset(); g.land(64, true); g.land(65, false); g.land(65.25, false); g.land(64.4, false);
        StaminaTest.near(g.land(64, true), 1.25, 1e-9, "jump landing"); check(g.land(64, true) == 0, "once");
        g.land(63.8, false); check(g.land(63.5, true) == 0, "a stair is not a landing");
    }

    /** Applies ModelPart's Rz*Ry*Rx to a hanging limb. */
    static double[] limb(double x, double y) { return new double[]{Math.sin(x) * Math.sin(y), Math.cos(x), Math.sin(x) * Math.cos(y)}; }

    static void pose() {
        java.util.Random r = new java.util.Random(4);
        for (int i = 0; i < 2000; i++) {
            double x = r.nextGaussian(), y = r.nextGaussian(), z = r.nextGaussian(), l = Math.sqrt(x * x + y * y + z * z);
            double[] d = limb(PoseMath.aimPitch(x, y, z), PoseMath.aimYaw(x, y, z));
            StaminaTest.near(d[0], x / l, 1e-5, "x"); StaminaTest.near(d[1], y / l, 1e-5, "y"); StaminaTest.near(d[2], z / l, 1e-5, "z");
        }
        double[] f = PoseMath.toModel(0, 0, 5, 0, 1); StaminaTest.near(f[2], -5, 1e-9, "south-facing model looks down its own -Z"); StaminaTest.near(f[1], 1.501, 1e-9, "feet");
        f = PoseMath.toModel(-5, 0, 0, 90, 1); StaminaTest.near(f[2], -5, 1e-9, "west at yaw 90"); StaminaTest.near(f[0], 0, 1e-9, "centred");
        // Facing south, west (-X) is on the player's right, and the model's right arm sits at negative x.
        f = PoseMath.toModel(-1, 0, 0, 0, 1); check(f[0] < 0, "right side is negative x");
        check(PoseMath.reach(0) == 0 && PoseMath.reach(1) == 0 && PoseMath.reach(0.1f) < 0 && PoseMath.reach(0.5f) > 0.9f, "reach winds up, extends, returns");
    }

    static void rate() {
        RateLimit r = new RateLimit(5, 4); int ok = 0;
        for (int i = 0; i < 50; i++) if (r.allow(100)) ok++;
        check(ok == 5, "burst of five"); check(!r.allow(103) && r.allow(104) && !r.allow(104), "one back every four ticks");
        r = new RateLimit(5, 4); ok = 0; for (int t = 0; t < 200; t++) for (int k = 0; k < 3; k++) if (r.allow(t)) ok++;
        check(ok <= 55 && ok >= 50, "sustained " + ok);
    }
}

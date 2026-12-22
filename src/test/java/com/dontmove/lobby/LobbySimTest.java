package com.dontmove.lobby;

import com.dontmove.lobby.sim.*;

import java.util.Random;

/** Pool, pins, hoop, bag, range and arcade rules. Plain main, throws on failure. */
public final class LobbySimTest {
    static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    public static void main(String[] a) {
        pool(); pins(); hoop(); bag(); range(); arcade();
    }

    static double energy(PoolSim p) { double e = 0; for (int i = 0; i < 16; i++) e += p.vx[i] * p.vx[i] + p.vz[i] * p.vz[i]; return e; }

    static int settle(PoolSim p) {
        int n = 0;
        while (p.moving()) {
            double before = energy(p);
            p.step();
            check(energy(p) <= before + 1e-9, "pool never gains energy");
            for (int i = 0; i < 16; i++) if (!p.down[i]) check(Math.abs(p.x[i]) <= PoolSim.W / 2 + .03 && Math.abs(p.z[i]) <= PoolSim.L / 2 + .03, "ball " + i + " left the table");
            check(++n < 3000, "pool settles");
        }
        return n;
    }

    static void pool() {
        Random r = new Random(5);
        int potted = 0, scratches = 0, longest = 0;
        for (int game = 0; game < 40; game++) {
            PoolSim p = new PoolSim();
            for (int s = 0; s < 25; s++) {
                double ang = s == 0 ? -Math.PI / 2 + r.nextGaussian() * .03 : r.nextDouble() * Math.PI * 2;
                int before = p.remaining();
                check(p.shoot(Math.cos(ang), Math.sin(ang), s == 0 ? 1 : .2 + r.nextDouble() * 2), "shot accepted");
                check(!p.shoot(1, 0, 1), "no second strike while rolling");
                longest = Math.max(longest, settle(p));
                check(before - p.remaining() == p.potted.size(), "pocketed balls counted once");
                potted += p.potted.size(); if (p.scratched) scratches++;
                check(!p.down[0], "cue ball always returns");
                for (int i = 1; i < 16; i++) if (!p.down[i]) check(Math.hypot(p.x[i] - p.x[0], p.z[i] - p.z[0]) > 2 * PoolSim.R - .012, "cue ball returned to a free spot");
            }
        }
        check(potted > 100 && scratches > 3, "balls drop: " + potted + " scratches " + scratches);
        PoolSim p = new PoolSim();
        check(!p.shoot(0, 0, 1) && !p.shoot(Double.NaN, 1, 1) && !p.shoot(1, 0, -1) && !p.shoot(1, 0, Double.NaN), "bad shots refused");
        // straight pot into the corner
        for (int i = 2; i < 16; i++) p.down[i] = true;
        p.x[1] = -.8; p.z[1] = -1.9; p.x[0] = -.5; p.z[0] = -1.6;
        p.shoot(-1, -1, .4); settle(p);
        check(p.down[1] && p.potted.size() == 1, "aimed ball is potted");
        System.out.println("  pool: potted " + potted + ", scratches " + scratches + ", longest shot " + longest + " ticks");
    }

    static int bowl(double x, double vx, double v, double mass) {
        PinSim s = new PinSim();
        double[] vel = {vx, -v}; double px = x, pz = 6;
        for (int i = 0; i < 400; i++) {
            if (pz > -6) {
                double[] d = s.strike(px, pz, vel[0], vel[1], .31, mass);
                vel[0] += d[0]; vel[1] += d[1]; px += vel[0]; pz += vel[1];
                if (Math.hypot(vel[0], vel[1]) < .02) pz = -10;
            }
            s.step();
            if (i > 60 && !s.moving() && pz <= -6) break;
        }
        check(!s.moving(), "pins settle");
        for (int i = 0; i < 10; i++) check(Double.isFinite(s.x[i] + s.z[i] + s.tilt[i]) && Math.abs(s.x[i]) < 2.6 && s.z[i] > -4.6 && s.z[i] < 1.8, "pin stays in the pit area");
        return s.count();
    }

    static void pins() {
        check(bowl(2.1, 0, .6, 7) == 0, "gutter ball scores nothing");
        int strikes = 0, sum = 0, n = 0; StringBuilder b = new StringBuilder();
        for (double x = -1.4; x <= 1.41; x += .1) { int c = bowl(x, 0, .55, 7); b.append(c).append(' '); if (Math.abs(x) < 1.3) { sum += c; n++; } if (c == 10) strikes++; }
        { StringBuilder h = new StringBuilder(); for (double x = 0; x < 1.4; x += .1) for (double vx = -.06; vx < 0; vx += .02) h.append(bowl(x, vx, .7, 7)).append(" "); System.out.println("  hooked: " + h); }
        int side = bowl(-1.3, 0, .55, 7), slow = bowl(.15, 0, .12, 7), wild = bowl(.1, 0, 3, 60);
        System.out.println("  bowling by offset: " + b + "| slow " + slow + " full speed body " + wild);
        check(side >= 1 && side <= 7, "edge ball takes a few: " + side);
        check(sum / (double) n > 5 && sum / (double) n < 9.6 && strikes >= 1, "average " + sum / (double) n + " strikes " + strikes);
        check(wild >= 7, "a tumbling player clears most pins");
        PinSim s = new PinSim(); s.strike(0, 3, 0, -9, .31, 7);
        check(s.moving(), "a very fast ball cannot skip the head pin");
        s = new PinSim(); s.strike(Double.NaN, 0, 1, 1, .3, 7); check(!s.moving(), "bad input ignored");
        s = new PinSim(); s.strike(-1.2, 2, .02, -5, .31, 7); for (int i = 0; i < 300; i++) s.step(); int c = s.count(); s.sweep(); check(s.count() == c, "sweep keeps the count"); s.reset(); check(s.count() == 0, "rack resets");
    }

    static int drop(HoopSim.Pass p, double... path) { int n = 0; for (int i = 3; i + 2 < path.length; i += 3) if (HoopSim.sense(p, path[i - 3], path[i - 2], path[i - 1], path[i], path[i + 1], path[i + 2])) n++; return n; }

    static void hoop() {
        var p = new HoopSim.Pass();
        check(drop(p, 0, 1, 0, 0, -.2, 0, 0, -.5, 0, 0, -1, 0) == 1, "clean basket scores once");
        check(drop(p, 0, 3, 0, 0, -3, 0) == 1, "a very fast ball still trips both sensors");
        check(drop(p, 0, -1, 0, 0, 1, 0, 0, -1, 0) == 0, "up through the rim and back does not count");
        check(drop(p, .8, 1, 0, .8, -1, 0) == 0, "airball");
        check(drop(p, 0, .2, 0, 0, -.2, 0, 1, -.2, 0, 1, -1, 0) == 0, "leaving between the sensors does not count");
        check(drop(p, 1, -.2, 0, 0, -.2, 0, 0, -.6, 0) == 0, "lower sensor alone does not count");
        check(drop(p, 0, .1, 0, 0, -.1, 0, 0, .1, 0, 0, -.1, 0, 0, -.5, 0) <= 1, "bobbing in the rim counts at most once");
        double[] q = {HoopSim.RIM, .15, 0}, v = {0, -.5, 0};
        check(HoopSim.rim(q, v, .22) > .4 && v[1] > 0, "rim bounces the ball");
    }

    static void bag() {
        BagSim b = new BagSim();
        check(BagSim.punch(20, 0) > BagSim.punch(10, 0) && BagSim.punch(20, 0) > BagSim.punch(39, 0), "timing matters");
        for (double w : new double[]{-5, 0, 1e9}) for (double c : new double[]{-1, 0, 1e9, Double.NaN}) { int r = BagSim.punch((int) w, c); check(r >= 1 && r <= 999, "reading bounded " + r); }
        check(BagSim.impact(1e9, 1e9) == 999, "impact bounded");
        check(b.hit(700, 0, 1), "first swing reads"); check(!b.hit(999, 0, 1) && b.peak == 700, "one peak per swing");
        int n = 0; while (!b.ready()) { b.step(); check(++n < 200, "bag rearms"); }
        check(n >= BagSim.SHOW && b.hit(999, 1, 0) && !b.hit(1, 0, 0), "automatic reset");
        System.out.println("  bag rearms after " + n + " ticks");
    }

    static void range() {
        RangeSim r = new RangeSim(1);
        for (int i = 0; i < 12; i++) r.step();
        check(r.up[0], "first target up");
        int now = r.tick; double tx = RangeSim.x(0, now), dz = RangeSim.DIST[0], dx = tx, dy = RangeSim.HEIGHT[0] - 1.6, l = Math.sqrt(dx * dx + dy * dy + dz * dz);
        check(r.fire(0, 1.6, 0, dx / l, dy / l, dz / l, 4, 0) == -1, "wall in the way");
        check(r.fire(0, 1.6, 0, dx / l, dy / l, -dz / l, 60, 0) == -1, "facing away");
        int re = r.fire(0, 1.6, 0, dx / l, dy / l, dz / l, 60, 0);
        check(re == now - r.pop[0] || re >= 0 && re <= 3, "reaction " + re);
        check(r.fire(0, 1.6, 0, dx / l, dy / l, dz / l, 60, 0) == -1, "a target can be hit once per pop");
        int flips = 0; for (int i = 0; i < 2000; i++) if (r.step()) flips++;
        check(flips > 60, "targets keep moving");
        RangeSim.Score s = new RangeSim.Score(); check(s.accuracy() == 0 && s.millis() == 0, "empty score"); s.shots = 12; s.hits = 9; s.reaction = 90; check(s.accuracy() == 75 && s.millis() == 500, "score maths");
    }

    static void arcade() {
        // A perfect player reads the notes from the synced state alone, as a client would.
        Game g = Game.create(0, 3); int guard = 0;
        while (!g.over && guard++ < 3000) { int[] s = g.save(); check(s.length < 80, "bounded state"); for (int i = 7; i + 1 < s.length; i += 2) if (s[i] == g.t) g.key(s[i + 1], 0); g.tick(); }
        check(g.over && g.score > 8000, "perfect rhythm run " + g.score);
        Game idle = Game.create(0, 3); for (int i = 0; i < 3000 && !idle.over; i++) idle.tick(); check(idle.over && idle.score == 0, "idle rhythm run ends");
        Game mash = Game.create(0, 3); for (int i = 0; i < 3000 && !mash.over; i++) { mash.key(i % 4, 0); mash.tick(); } check(mash.over && mash.score < 1000, "mashing fails " + mash.score);
        Game m = Game.create(1, 9); java.util.List<Integer> seen = new java.util.ArrayList<>(); int last = -1, best = 0;
        for (int i = 0; i < 4000 && !m.over; i++) {
            m.tick(); int[] s = m.save();
            if (s[3] == 0 && s[4] >= 0 && s[5] != last) { seen.add(s[4]); last = s[5]; }
            if (s[3] == 1 && !seen.isEmpty() && best < 12) { for (int d : java.util.List.copyOf(seen)) m.key(d, 0); seen.clear(); last = -1; best++; }
        }
        check(best == 12 && m.over && m.score > 500, "memory run " + best + " " + m.score);
        Game d = Game.create(2, 4); int moves = 0;
        for (int i = 0; i < 6000 && !d.over; i++) { d.tick(); d.key(i % 2 == 0 ? 1 : 3, 0); moves++; int[] s = d.save(); check(s[3] >= 0 && s[3] < 7, "ship on screen"); }
        check(d.over, "debris ends eventually after " + moves);
        for (int k = 0; k < 3; k++) { Game c = Game.create(k, 1); c.load(new int[0]); c.load(new int[]{1, 2}); c.key(99, 99); }
    }
}

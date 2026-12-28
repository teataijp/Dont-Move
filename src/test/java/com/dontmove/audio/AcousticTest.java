package com.dontmove.audio;

import java.util.Random;
import com.dontmove.audio.acoustic.*;
import com.dontmove.core.Layout;
import com.dontmove.core.Room;

public final class AcousticTest {
    static void check(boolean b, String s) { if (!b) throw new AssertionError(s); }
    static void near(double a, double b, double t, String s) { if (Math.abs(a - b) > t) throw new AssertionError(s + ": " + a + " expected " + b); }
    static Point polar(double bearing, double r) { return new Point(Math.sin(Math.toRadians(bearing)) * r, 65.6, -Math.cos(Math.toRadians(bearing)) * r); }
    static double bearing(double x, double z) { return (Math.toDegrees(Math.atan2(x, -z)) + 360) % 360; }

    /** Radial walls with 6 wide arches at radius 43, and a ring wall at 30 with 7 wide openings. */
    static int deck(int x, int y, int z) {
        double cx = x + .5, cz = z + .5, r = Math.hypot(cx, cz), b = bearing(cx, cz);
        if (y == 63 || y == 75) return Medium.WALL;
        if (y < 63 || y > 75 || r < 29) return Medium.OPEN;
        double toSide = Math.abs(((b % 30) + 30) % 30 - 15), toMid = 15 - toSide;
        if (r < 31) return Math.toRadians(toMid) * 30 < 3.5 ? Medium.OPEN : Medium.WALL;
        if (r < 55) return Math.sin(Math.toRadians(toSide)) * r < 0.9 && Math.abs(r - 43) > 3 ? Medium.WALL : Medium.OPEN;
        return Medium.WALL;
    }

    public static void main(String[] a) {
        Layout.use(Layout.WHEEL); // the bearings below are measured on the wheel
        Acoustics clearNova = new Acoustics(Medium.EMPTY, Layout.NOVA);
        Acoustics clear = new Acoustics(Medium.EMPTY, Layout.WHEEL), deck = new Acoustics(AcousticTest::deck, Layout.WHEEL);
        Point o = new Point(-15, 65.6, 0);
        for (double d : new double[]{9, 11, 29, 31}) {
            Route r = clear.route(o, o.plus(d, 0, 0));
            near(r.distance(), d, 1e-6, "clear distance"); near(r.transmission(), 1, 1e-6, "clear lane loses nothing");
            check(Hearing.playback(r.distance(), true) > 0 == d < 10, "crouch cap at " + d);
            check(Hearing.playback(r.distance(), false) > 0 == d < 30, "standing cap at " + d);
            check(Hearing.detects(r, Hearing.voiceRadius(3, false), 1, false, 1) == d < 30, "peak speech at " + d);
            check(Hearing.detects(r, Hearing.voiceRadius(0, false), 1, false, 1) == d < 12, "quiet speech at " + d);
            check(Hearing.detects(r, Hearing.voiceRadius(3, true), 1, false, 1) == d < 10, "crouched peak at " + d);
            check(Hearing.detects(r, Hearing.voiceRadius(1, true), 1, true, 1) == d < 14, "listen doubles the crouched base at " + d);
        }
        for (int c = 0; c < 3; c++) for (boolean k : new boolean[]{false, true}) check(Hearing.voiceRadius(c, k) < Hearing.voiceRadius(c + 1, k), "louder is heard further");
        float last = 2;
        for (double d = 0; d < 32; d += .25) { float g = Hearing.playback(d, false); check(g <= last, "monotonic"); last = g; }

        // wall: same distance, far less level and treble
        Room cmd = Room.COMMAND;
        Point s = polar(10, 50), l = polar(20, 50);
        Route wall = deck.route(s, l);
        check(wall != null && wall.transmission() < .85, "wall attenuates " + wall);
        Route air = clear.route(s, l);
        check(air.transmission() == 1 && wall.effective() > air.effective() * 1.3, "wall costs range");
        check(Hearing.cutoff(wall.treble()) < 9000, "wall is dull " + wall);
        // arch: neighbours hear through the opening, and it seems to come from there
        Point as = polar(2, 45), al = polar(27, 38);
        Route arch = deck.route(as, al);
        check(arch.bends() == 1 || arch.bends() == 0 && arch.transmission() > .9, "arch route " + arch);
        Point deepS = polar(3, 52), deepL = polar(27, 52);
        Route around = deck.route(deepS, deepL);
        check(around.bends() == 1, "goes through the arch " + around);
        near(Math.hypot(around.arrival().x(), around.arrival().z()), 43, 3.6, "arrives from the arch");
        near(bearing(around.arrival().x(), around.arrival().z()), 15, 1.5, "arch bearing");
        check(around.distance() > deepS.distance(deepL), "open path is longer");
        // opposite departments go through the promenade and fall out of voice reach
        Route far = deck.route(polar(0, 45), polar(180, 45));
        check(far.distance() >= 90 - 1e-6 && Hearing.playback(far.distance(), false) == 0, "opposite side");
        // continuity while walking past an arch
        double prev = -1;
        for (double b = 16; b < 40; b += .5) { double e = deck.route(polar(0, 40), polar(b, 40)).effective(); if (prev > 0) check(Math.abs(e - prev) < 16, "jump at " + b + " " + prev + " -> " + e); prev = e; }

        // listen doubles the radius and keeps every loss
        Route w2 = around;
        double base = w2.effective();
        check(!Hearing.detects(w2, base * .99, 1, false, 1) && Hearing.detects(w2, base * 1.01, 1, false, 1), "threshold");
        check(Hearing.detects(w2, base * .51, 1, true, 1) && !Hearing.detects(w2, base * .49, 1, true, 1), "listen threshold keeps losses");
        check(Hearing.detects(w2, base * .51, 1, false, 2) && !Hearing.detects(w2, base * .99, .5f, false, 1), "sensitivity and machinery");

        // ducts: no route to another department, none between them; local speech only
        Point duct = polar(12, 43).plus(0, 11, 0);
        check(deck.route(duct, polar(18, 43), true, false) == null, "duct to neighbour");
        check(deck.route(polar(12, 43).plus(0, 11, 0), polar(18, 43).plus(0, 11, 0), true, true) == null, "duct to duct");
        Route below = deck.route(duct, polar(12, 43), true, false);
        check(below != null && below.transmission() < .5, "duct to the room below is muffled");
        // shuttle and station never connect
        check(deck.route(new Point(0, 91, -104), new Point(0, 65, -54)) == null, "shuttle isolation");
        check(deck.route(new Point(0, 91, -110), new Point(5, 91, -120)) != null, "shuttle inside");
        // machinery
        Point re = polar(150, 43);
        near(Hearing.machinery(re, polar(0, 0)), 1 - Room.REACTOR.masking, 1e-5, "reactor masks");
        near(Hearing.machinery(polar(0, 5), polar(0, 10)), 1, 1e-6, "no machine, no masking");
        check(Hearing.machinery(polar(150, 33), polar(0, 0)) > .8, "fades out");

        // Asterion Nova: the wall between Medical and the boulevard with a doorway in it, and a way from every footprint to every other
        Layout.Link gate = Layout.NOVA.links.stream().filter(k -> k.a().room == Room.MEDICAL && k.b().corridor() || k.b().room == Room.MEDICAL && k.a().corridor()).findFirst().orElseThrow();
        check(gate.tx() == 1, "the wall runs east");
        Acoustics nova = new Acoustics((x, y, z) -> z < -16 || z >= -14 ? Medium.OPEN : Math.abs(x + .5 - gate.x()) < gate.half() && y >= 64 && y < 68 ? Medium.OPEN : Medium.WALL, Layout.NOVA);
        Route door = nova.route(new Point(gate.x() + 7, 65.6, -20), new Point(gate.x() + 7, 65.6, -10));
        check(door.bends() == 1 && Math.abs(door.arrival().x() - gate.x()) < gate.half() + .1, "through the doorway " + door);
        for (var a2 : Layout.NOVA.zones) for (var b2 : Layout.NOVA.zones) check(clearNova.route(new Point(a2.cx, 65.6, a2.cz), new Point(b2.cx, 65.6, b2.cz)) != null, a2.name + " to " + b2.name);

        // packet mix survives the float and stays far beyond the voice mod's own curve
        for (int e = 0; e < 16; e++) {
            Mix m = new Mix(.37f, 1200, .2f, 1.8f, e); float f = m.encode(); Mix k = Mix.decode(f);
            check(f >= 1 << 20 && f < 1 << 21 && k.epoch() == e, "range"); near(k.gain(), .37, .006, "gain"); near(k.cutoff(), 1200, 90, "cutoff"); near(k.wet(), .2, .04, "wet"); near(k.decay(), 1.8, .23, "decay");
        }
        check(new Mix(0, 18000, 0, 1, 0).encode() > 0 && Mix.decode(new Mix(0, 18000, 0, 1, 0).encode()).gain() == 0, "silence"); check(Mix.decode(48) == null && Mix.decode(16) == null, "ordinary packets");
        check(Mix.fresh(1, 15) && Mix.fresh(3, 3) && !Mix.fresh(2, 3) && !Mix.fresh(15, 1), "epochs wrap");

        dsp(); echo(); loudness();
        // cost: a full 12 player refresh is 66 pairs
        long t0 = System.nanoTime(); int n = 0;
        for (int i = 0; i < 20000; i++) if (deck.route(polar(i % 360, 35 + i % 17), polar(i * 7 % 360, 33 + i % 19)) != null) n++;
        double us = (System.nanoTime() - t0) / 20000e3;
        System.out.printf("  route %.1f us, %d reachable%n", us, n); check(us < 200, "route cost " + us);
    }

    static double rms(short[] b) { double s = 0; for (short v : b) s += (double) v * v; return Math.sqrt(s / b.length) / 32768; }
    static short[] tone(double hz, double amp, int frame) { short[] b = new short[960]; for (int i = 0; i < 960; i++) b[i] = (short) (Math.sin(2 * Math.PI * hz * (i + frame * 960) / 48000) * amp * 32767); return b; }
    static double run(double hz, float g, float cut, float wet) { VoiceDsp d = new VoiceDsp(); double r = 0; for (int f = 0; f < 20; f++) { short[] b = tone(hz, .3, f); d.process(b, g, cut, wet, 1); r = rms(b); } return r; }

    /** Echo against the voice itself in dB, after the settings went through the packet. */
    static double echo(float wet, float decay) {
        Mix m = Mix.decode(new Mix(1, 18000, wet, decay, 0).encode()); VoiceDsp w = new VoiceDsp(), d = new VoiceDsp(); Random r = new Random(4); double e = 0, v = 0;
        for (int f = 0; f < 150; f++) {
            short[] a = new short[960]; for (int i = 0; i < 960; i++) a[i] = (short) (r.nextGaussian() * 2000); short[] b = a.clone(); w.process(a, 1, 18000, m.wet(), m.decay()); d.process(b, 1, 18000, 0, 1);
            if (f > 60) for (int i = 0; i < 960; i++) { double x = a[i] - b[i]; e += x * x; v += (double) b[i] * b[i]; }
        }
        return 10 * Math.log10(e / v + 1e-9);
    }
    static void echo() {
        for (float room : new float[]{.6f, 1.3f, 2.6f, 3.2f}) {
            StringBuilder o = new StringBuilder("  echo in a room of " + room + " s, before > now:"); double last = -99;
            for (int d : new int[]{1, 3, 5, 8, 12, 16, 20, 26}) {
                double was = echo((float) Math.min(.45, (.05 + .2 * d / 30) * (.4 + room / 2.4)), room), now = echo(Hearing.wet(d, 0, room), Hearing.tail(d, room));
                o.append(String.format("  %dm %.0f>%.0f", d, was, now)); check(now >= last - 1.5, "echo grows with distance at " + d); last = now;
                if (d <= 5) check(now < -22 , "a voice " + d + " blocks away is nearly dry: " + now); if (d <= 8) check(now < was - 8, "far less echo than before at " + d);
            }
            System.out.println(o);
        }
    }

    static void dsp() {
        double in = .3 / Math.sqrt(2);
        near(run(400, 1, 18000, 0), in, .004, "transparent"); near(run(400, .25f, 18000, 0), in / 4, .002, "gain");
        check(run(4000, 1, 500, 0) < in * .05 && run(150, 1, 500, 0) > in * .75, "wall filter removes treble, keeps bass");
        VoiceDsp d = new VoiceDsp(); short[] b = tone(300, .3, 0); d.process(b, 1, 18000, 0, 1);
        check(Math.abs(b[20]) < 400, "fades in");
        for (int f = 1; f < 4; f++) { b = tone(300, .3, f); d.process(b, 1, 18000, 0, 1); }
        b = tone(300, .3, 4); d.process(b, 0, 18000, 0, 1); check(Math.abs(b[959]) < 40, "fades out");
        b = tone(300, .3, 5); d.process(b, 0, 18000, 0, 1); check(rms(b) < 1e-3, "silent past the cap");
        for (int f = 0; f < 40; f++) { b = tone(300, .99, f); d.process(b, 1, 18000, .5f, 3.4f); for (short v : b) check(v > -32768, "no wrap"); }
        d.reset(); d.process(b = new short[960], 1, 18000, .5f, 3); check(rms(b) == 0, "reset clears the tail");
    }

    static short[] noise(java.util.Random r, double db) { short[] b = new short[960]; double a = Math.pow(10, db / 20) * 32768; for (int i = 0; i < 960; i++) b[i] = (short) Math.max(-32767, Math.min(32767, r.nextGaussian() * a)); return b; }

    static void loudness() {
        var r = new java.util.Random(5); Loudness m = new Loudness();
        for (int i = 0; i < 100; i++) check(m.frame(noise(r, -60)) == Loudness.SILENT, "room noise is silent");
        int[] want = {0, 1, 2, 3}; double[] db = {-42, -29, -18, -8};
        for (int c = 0; c < 4; c++) { m.end(); check(m.frame(noise(r, db[c])) == Loudness.SILENT, "one frame is a click"); for (int i = 0; i < 20; i++) check(m.frame(noise(r, db[c])) == want[c], "class " + c); }
        Loudness hiss = new Loudness(); int last = 0;
        for (int i = 0; i < 1500; i++) last = hiss.frame(noise(r, -46)); check(last == Loudness.SILENT, "steady hiss is learned as floor");
        check(hiss.frame(noise(r, -20)) == -1 && hiss.frame(noise(r, -20)) == Loudness.LOUD, "speech over hiss");
        check(hiss.frame(new short[0]) == -1 && hiss.frame(null) == -1, "end of transmission");
    }
}

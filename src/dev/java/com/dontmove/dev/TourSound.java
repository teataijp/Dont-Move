package com.dontmove.dev;

import com.dontmove.api.Services;
import com.dontmove.core.Room;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The dynamic sound layer from the listener's side: a creature behind a wall changes nothing, one in view does. Actor is the alien. */
final class TourSound {
    private static final Vec3 SPOT = new Vec3(.5, 64, 24.5);
    private final Tour o; private final TestCtx t; private final RealClient a, b;
    TourSound(Tour o) { this.o = o; t = o.t; a = o.a; b = o.b; }

    void run() throws InterruptedException {
        o.step("calm", () -> { t.run(() -> { for (Bot x : o.bots) DevRound.tp(x.player, -6 + 3 * o.bots.indexOf(x), 64, -14.5, 0, 0); }); o.place(b.player, SPOT, SPOT.add(0, 1.6, 8)); t.ticks(60); t.check(tension("calm") < .25, "nothing has happened yet"); });
        o.step("morph-far-away", () -> {
            o.place(a.player, Tour.in(Room.values()[1], 43, 0, 64), Tour.in(Room.values()[1], 48, 0, 65)); // the far side of the wheel
            t.until(1300, "transformation unlock", () -> Services.round.activeTicks() >= 1205);
            a.op("key", "key.keyboard.v", "hold", 1);
            t.until(160, "creature form", () -> Services.alien.isCreature(a.player.getUUID())); t.ticks(100);
            t.log("AUDIO alien " + a.state("audio")); t.check(a.state("audio").contains("prowl="), "the creature hears its own layer");
        });
        o.step("creature-behind-wall", () -> {
            o.needCreature();
            Vec3 eye = SPOT.add(0, 1.62, 0);
            Vec3 hide = t.get(() -> {
                Vec3 best = null;
                for (int i = 1; i < Room.values().length; i++) for (double r = 34; r < 50; r += 2) for (double d = -12; d <= 12; d += 3) {
                    Vec3 p = Tour.in(Room.values()[i], r, d, 64);
                    if (!t.level().noCollision(a.player.getDimensions(a.player.getPose()).makeBoundingBox(p)) || best != null && best.distanceTo(eye) <= p.distanceTo(eye)) continue;
                    boolean covered = true;
                    for (double y = .3; y < 3 && covered; y += .4) for (double x = -1; x <= 1 && covered; x += .5) covered = !o.clear(p.add(x, y, 0), eye) && !o.clear(p.add(0, y, x), eye);
                    if (covered) best = p;
                }
                return best;
            });
            t.check(hide != null, "a hidden spot exists");
            double before = tension("before");
            o.place(a.player, hide, eye); o.place(b.player, SPOT, hide.add(0, 1, 0)); t.ticks(100);
            t.log(String.format(Locale.ROOT, "hidden %.1f blocks away", hide.distanceTo(eye)));
            t.check(value("sight") == 0 && tension("hidden") <= Math.max(before, .25), "a hidden creature changed the sound");
            t.run(() -> Services.noise.player(b.player, com.dontmove.core.NoiseKind.SHOTGUN, 1)); t.ticks(4); o.shot(a, "heard-through-wall");   // the listener as the creature hears it: own skin, through the wall
        });
        o.step("creature-in-view", () -> {
            o.needCreature();
            Vec3 at = t.get(() -> { for (double d : new double[]{8, 6, 5, 4}) for (int i = 0; i < 24; i++) { Vec3 p = SPOT.add(Math.sin(i * Math.PI / 12) * d, 0, Math.cos(i * Math.PI / 12) * d); if (o.clear(SPOT.add(0, 1.62, 0), p.add(0, 1.2, 0)) && o.clear(SPOT.add(0, 1.62, 0), p.add(0, 2, 0))) return p; } return SPOT.add(3, 0, 0); });
            o.place(a.player, at, SPOT.add(0, 1.6, 0)); o.place(b.player, SPOT, at.add(0, 1.2, 0)); t.ticks(60);
            double v = tension("in view");
            t.check(value("sight") > 0 && v > .6, "a creature in plain view, tension " + v);
            t.check(b.state("audio").contains("sting sight"), "first sight has its stinger");
        });
        o.step("approach", () -> { a.op("key", "key.keyboard.w", "hold", 50); t.ticks(260); t.log("AUDIO approached " + b.state("audio")); t.check(b.state("audio").contains("hunt="), "the hunting layer plays"); });
        o.step("streams", () -> {
            Matcher m = Pattern.compile("streams (\\d+)/(\\d+)").matcher(b.state("audio"));
            t.check(m.find() && Integer.parseInt(m.group(1)) <= Integer.parseInt(m.group(2)), "streams within the budget: " + b.state("audio"));
        });
    }

    private double tension(String when) { t.log("AUDIO " + when + " " + b.state("audio")); return value("tension"); }
    private double value(String key) { Matcher m = Pattern.compile(key + " ([0-9.]+)").matcher(b.state("audio")); return m.find() ? Double.parseDouble(m.group(1)) : -1; }
}

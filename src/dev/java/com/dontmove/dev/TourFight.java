package com.dontmove.dev;

import com.dontmove.api.Participant;
import com.dontmove.api.Services;
import com.dontmove.api.StationService;
import com.dontmove.body.BodyNet;
import com.dontmove.core.RagdollCause;
import com.dontmove.core.RoundPhase;
import com.dontmove.round.CorpseEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/** HUD, bodies, weapons, vents, death, endings and simulated latency. */
final class TourFight {
    private static final Vec3 PLAZA = new Vec3(.5, 64, 13.5), HALL = new Vec3(13.5, 64, .5);
    private final Tour o; private final TestCtx t; private final RealClient a, b;
    TourFight(Tour o) { this.o = o; t = o.t; a = o.a; b = o.b; }

    void human() throws InterruptedException {
        o.step("hud", this::hud);
        o.step("pickup-throw", this::pickup);
        o.step("ragdoll", () -> { Vec3 d = open(PLAZA); o.place(b.player, PLAZA, PLAZA.add(d.scale(8)).add(0, 1.6, 0)); o.place(a.player, PLAZA.subtract(d.scale(3)), PLAZA.add(d)); t.ticks(8); o.track(a, b.player, 4.6, 1.7, 70); a.op("settle", 8000); fall(b, a, "ragdoll", true); });
        o.step("ragdoll-flight", this::flight);
        o.step("taser", this::taser);
        o.step("shotgun", () -> gun("shotgun", 3, 3.5));
        o.step("desert-eagle", () -> gun("desert_eagle", 2, 5));
        o.step("vent-human", () -> vent("human"));
    }

    void creature() throws InterruptedException { o.step("vent-creature", () -> { o.needCreature(); vent("creature"); }); }

    /** Puts a client back on its feet and clears the bystanders away. */
    private void ready(RealClient c, Vec3 at) throws InterruptedException {
        if (t.get(() -> Services.body.isRagdolled(c.player.getUUID()))) {
            t.log("NOTE " + c.player.getScoreboardName() + " was still on the floor");
            c.op("key", "key.keyboard.space", "hold", 2);
            t.until(160, "standing up", () -> !Services.body.isRagdolled(c.player.getUUID())); t.ticks(12);
        }
        t.run(() -> { int i = 0; for (Bot x : o.bots) DevRound.tp(x.player, -6 + 3 * i++, 64, -14.5, 0, 0); });
        o.place(c.player, at, at.add(open(at).scale(6)).add(0, 1.6, 0)); t.ticks(8);
    }

    void steady() throws InterruptedException { ready(a, PLAZA); }

    /** Horizontal direction with the most free floor from here. */
    private Vec3 open(Vec3 from) {
        return t.get(() -> {
            Vec3 best = new Vec3(1, 0, 0); double far = -1;
            for (int i = 0; i < 24; i++) {
                Vec3 d = new Vec3(Math.sin(i * Math.PI / 12), 0, Math.cos(i * Math.PI / 12)); double reach = 99;
                for (double y : new double[]{.3, 1.5}) for (double side : new double[]{-.5, .5}) {
                    Vec3 s = from.add(-d.z * side, y, d.x * side);
                    reach = Math.min(reach, t.level().clip(new ClipContext(s, s.add(d.scale(14)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, a.player)).getLocation().distanceTo(s));
                }
                if (reach > far) { far = reach; best = d; }
            }
            return best;
        });
    }

    private void hud() throws Exception {
        o.place(a.player, PLAZA, PLAZA.add(open(PLAZA).scale(8)).add(0, 1.6, 0)); t.ticks(8); a.op("settle", 10000);
        o.shot(a, "hud-quiet");
        t.run(() -> Services.health.hurt(a.player, com.dontmove.api.Hit.of(7, com.dontmove.core.DamageKind.DEV, null))); t.ticks(3); o.shot(a, "hud-health-hit");
        t.ticks(75); o.shot(a, "hud-health-healing");
        a.op("key", "key.keyboard.left.control", "down"); a.op("key", "key.keyboard.w", "down"); t.ticks(16); o.shot(a, "hud-stamina-sprint");
        a.op("key", "key.keyboard.w", "up"); a.op("key", "key.keyboard.left.control", "up"); t.ticks(4);
        double left = t.get(() -> (double) Services.round.participant(a.player.getUUID()).stamina);
        t.check(left < 1, "sprinting costs stamina, server says " + left);
        a.op("key", "key.keyboard.left.shift", "down"); t.ticks(8); o.track(b, a.player, 3, 1.2, 60); t.ticks(3); o.shot(b, "crouch"); a.op("key", "key.keyboard.left.shift", "up");
        t.ticks(4); a.op("mouse", 1, "down"); t.ticks(8); o.both("point-first-person", "point"); a.op("mouse", 1, "up");
    }

    private void pickup() throws Exception {
        Vec3 d = open(PLAZA), at = PLAZA.add(d.scale(1.7));
        o.place(a.player, PLAZA, at.add(0, .1, 0));
        t.check(t.get(() -> Services.items.spawn(t.level(), at.add(0, .3, 0), Services.items.stack("wrench"), Vec3.ZERO, null) != null), "a wrench appears"); t.ticks(14);
        o.shot(a, "prompt-pick-up");
        a.op("mouse", 1, "hold", 2); t.ticks(4); o.shot(a, "hud-slots");
        t.check(t.get(() -> !a.player.getMainHandItem().isEmpty()), "right click picks the wrench up");
        o.place(a.player, PLAZA, PLAZA.add(d.scale(8)).add(0, 2.2, 0)); t.ticks(4);
        o.track(b, a.player, 3.6, 1.5, 50); t.ticks(3);
        a.op("key", "key.keyboard.q", "down"); t.ticks(12); o.both("throw-charge-first-person", "throw-charge");
        o.pace(5); var x = b.go("burst", "throw-item", "0,1,2,4,7"); a.op("key", "key.keyboard.q", "up"); x.done(); o.pace(20); t.ticks(10);
        t.check(t.get(() -> a.player.getMainHandItem().isEmpty()), "the wrench left the hand");
    }

    /** Runs, goes limp with Z, gets up with Space. Compares where the body lay with where server and both clients put the player. */
    void fall(RealClient who, RealClient film, String name, boolean pictures) throws Exception {
        who.op("key", "key.keyboard.left.control", "down"); who.op("key", "key.keyboard.w", "down"); t.ticks(12);
        if (pictures) o.pace(6);
        var shots = pictures ? film.go("burst", name, "1,3,5,8,12,17") : null;
        who.op("key", "key.keyboard.z", "hold", 2);
        who.op("key", "key.keyboard.w", "up"); who.op("key", "key.keyboard.left.control", "up");
        if (pictures) { o.shot(who, name + "-first-person"); shots.done(); o.pace(20); }
        t.until(20, "Z starts a ragdoll", () -> Services.body.isRagdolled(who.player.getUUID()));
        rest(who);
        if (pictures) o.shot(film, name + "-rest");
        recover(who, film, name, pictures);
    }

    private void rest(RealClient who) throws InterruptedException {
        Vec3[] was = {null}; int still = 0;
        for (int i = 0; i < 160 && still < 12; i++) { Vec3 p = t.get(() -> Services.body.pelvis(who.player.getUUID())); still = p != null && was[0] != null && p.distanceTo(was[0]) < .004 ? still + 1 : 0; was[0] = p; t.ticks(1); }
        t.ticks(10);
    }

    private void recover(RealClient who, RealClient film, String name, boolean pictures) throws Exception {
        Vec3 pelvis = t.get(() -> Services.body.pelvis(who.player.getUUID()));
        var own = who.go("trace", who.player.getId(), 50); var other = film.go("trace", who.player.getId(), 50);
        var shots = pictures ? film.go("burst", name + "-getting-up", "3,8,14,24") : null;
        who.op("key", "key.keyboard.space", "hold", 2);
        t.until(160, "recovery", () -> !Services.body.isRagdolled(who.player.getUUID()));
        if (shots != null) shots.done();
        String x = own.done(), y = other.done(); t.ticks(10);
        Vec3 server = t.get(() -> who.player.position());
        double s = flat(server, pelvis), c1 = flat(parse(x), pelvis), c2 = flat(parse(y), pelvis);
        t.log(String.format(Locale.ROOT, "RECOVERY %s: distance from the resting body: server %.3f, own client %.3f, other client %.3f blocks; largest step per tick while getting up: own %s, other %s", name, s, c1, c2, x.split(",")[3], y.split(",")[3]));
        t.check(s < .6 && c1 < .6 && c2 < .6, "everyone agrees the player stands where the body lay");
    }
    private static double flat(Vec3 p, Vec3 q) { return Math.hypot(p.x - q.x, p.z - q.z); }
    private static Vec3 parse(String s) { String[] f = s.split(","); return new Vec3(Double.parseDouble(f[0]), Double.parseDouble(f[1]), Double.parseDouble(f[2])); }

    /** The same launch an alien's throw gives, so the body is pictured in the air whatever the grab step does. */
    private void flight() throws Exception {
        Vec3 d = open(PLAZA);
        o.place(b.player, PLAZA, PLAZA.add(d.scale(8)).add(0, 1.6, 0)); t.ticks(8);
        Vec3 side = new Vec3(-d.z, 0, d.x), mid = PLAZA.add(d.scale(4.5)).add(0, 1.4, 0);
        Vec3 eye = t.get(() -> { for (double r : new double[]{7, 6, 5, 4}) for (int s = -1; s <= 1; s += 2) { Vec3 e = mid.add(side.scale(s * r)).add(0, 1.2, 0); if (o.clear(e, mid)) return e; } return mid.add(0, 5, 0); });
        a.op("hud", "off"); a.op("cam", eye.x, eye.y, eye.z, mid.x, mid.y, mid.z); a.op("settle", 8000);
        o.pace(5);
        var film = a.go("burst", "flight", "1,3,5,7,10,14,20"); var own = b.go("burst", "flight-first-person", "4,9");
        t.check(t.get(() -> Services.body.ragdoll(b.player, RagdollCause.THROWN, d.scale(.62).add(0, .42, 0), 0, a.player.getUUID())), "launched");
        film.done(); own.done(); o.pace(20);
        rest(b); recover(b, a, "flight", true);
    }

    private void arm(String item, Bot target, double distance) throws InterruptedException {
        ready(a, PLAZA);
        Vec3 d = open(PLAZA), at = PLAZA.add(d.scale(distance));
        t.run(() -> { ItemStack s = Services.items.stack(item); if (s.isEmpty()) throw new AssertionError("no " + item); DevRound.give(a.player, 0, s); DevRound.tp(target.player, at.x, at.y, at.z, 0, 0); target.look(PLAZA.x, 65.6, PLAZA.z); target.player.yBodyRot = target.player.getYRot(); });
        t.ticks(10);
        Vec3 now = t.get(() -> target.player.position());
        o.place(a.player, PLAZA, now.add(0, 1.1, 0)); t.ticks(6);
        Vec3 mid = PLAZA.add(d.scale(distance / 2)).add(0, 1.2, 0), side = new Vec3(-d.z, 0, d.x);
        Vec3 eye = t.get(() -> { for (double r : new double[]{4.5, 3.8, 3}) for (int s = -1; s <= 1; s += 2) { Vec3 e = mid.add(side.scale(s * r)).add(0, .7, 0); if (o.clear(e, mid)) return e; } return mid.add(0, 3.5, 0); });
        b.op("hud", "off"); b.op("cam", eye.x, eye.y, eye.z, mid.x, mid.y, mid.z); b.op("settle", 6000);
    }

    private void taser() throws Exception {
        Bot v = o.bots.get(4);
        arm("taser", v, 4.5);
        a.op("mouse", 1, "down"); t.ticks(8); o.shot(a, "taser-aim");
        o.pace(2); var x = a.go("burst", "taser-fire", "0,1,2,3,6"); var y = b.go("burst", "taser-film", "0,1,2,4,8,16");
        a.op("mouse", 0, "hold", 2); x.done(); y.done(); o.pace(20); a.op("mouse", 1, "up");
        t.check(t.get(() -> Services.body.isRagdolled(v.id())), "the taser drops its target");
        t.ticks(65);
        t.run(() -> { Participant p = Services.round.participant(v.id()); v.send(new BodyNet.Recover(Services.round.roundId(), p.bodySerial)); });
        t.until(80, "the target gets up after the shock", () -> !Services.body.isRagdolled(v.id()));
    }

    private void gun(String item, int bot, double distance) throws Exception {
        Bot v = o.bots.get(bot);
        arm(item, v, distance);
        double before = t.get(() -> Services.round.participant(v.id()).health.hp(false));
        a.op("mouse", 1, "down"); t.ticks(8);
        o.pace(1); var x = a.go("burst", item + "-fire", "0,1,2,3,5,9,14"); var y = b.go("burst", item + "-film", "0,1,2,3,5,9");
        a.op("mouse", 0, "hold", 2); x.done(); y.done(); o.pace(20); a.op("mouse", 1, "up"); t.ticks(10);
        double after = t.get(() -> Services.round.participant(v.id()).health.hp(false));
        t.log(item + ": target " + before + " -> " + after + " HP, alive " + t.get(() -> Services.round.participant(v.id()).alive));
        t.check(after < before, item + " hits at " + distance + " blocks");
        t.run(() -> { a.player.getInventory().clearContent(); a.player.inventoryMenu.broadcastChanges(); if (Services.round.participant(v.id()).alive) DevRound.kill(v.player, a.player.getUUID()); });
        t.ticks(4); a.op("look", t.get(() -> (double) a.player.getYRot()), 25); t.ticks(3); o.shot(a, item + "-corpse");
    }

    /** Up through a grate, along the duct, and out again. */
    void vent(String form) throws Exception {
        StationService.Vent v = t.get(() -> Services.station.vents().get(0));
        Vec3 g = Vec3.atCenterOf(v.grate()), way = new Vec3(g.x, 0, g.z).normalize();
        o.place(a.player, v.exit(), g); t.ticks(14);
        Vec3 look = v.exit().add(0, 6.2, 0), side = t.get(() -> o.viewpoint(v.exit().add(0, 2.4, 0), 4.5)), eye = new Vec3(side.x, 67.4, side.z);
        b.op("hud", "off"); b.op("cam", eye.x, eye.y, eye.z, look.x, look.y, look.z); b.op("settle", 8000);
        o.shot(a, "vent-" + form + "-prompt");
        o.pace(4); var film = b.go("burst", "vent-" + form + "-enter", "3,5,7,9,11,13,15,17,19,21,23,26");
        a.op("key", "key.keyboard.e", "hold", 2); film.done(); o.pace(20);
        t.until(80, "inside the vent", () -> Services.alien.isInVent(a.player.getUUID())); t.ticks(12);
        double yaw = Math.toDegrees(Math.atan2(-way.x, way.z));
        a.op("look", yaw, 5); t.ticks(4); a.op("key", "key.keyboard.w", "hold", 24); t.ticks(4);
        o.shot(a, "vent-" + form + "-duct-first-person");
        Vec3 me = t.get(() -> a.player.position()), at = me.add(0, .6, 0), cam = me.add(way.scale(3.4)).add(0, 1.1, 0);
        t.log("crawled " + String.format(Locale.ROOT, "%.1f", flat(me, g)) + " blocks along the duct");
        o.film(b, cam, at, "vent-" + form + "-duct");
        a.op("look", yaw + 180, 5); t.ticks(3); o.shot(a, "vent-" + form + "-duct-back");
        t.run(() -> DevRound.tp(a.player, g.x, me.y, g.z, (float) yaw + 180, 60)); t.ticks(8);
        o.shot(a, "vent-" + form + "-exit-prompt"); a.op("look", yaw + 180, 86); t.ticks(4); o.shot(a, "vent-" + form + "-through-the-grate"); a.op("look", yaw + 180, 30); t.ticks(3);
        b.op("cam", eye.x, eye.y, eye.z, look.x, look.y, look.z); b.op("settle", 8000);
        o.pace(4); film = b.go("burst", "vent-" + form + "-exit", form.equals("human") ? "2,4,6,8,10,12,14,16,18,20,22,24,26,28,31" : "4,8,12,16,20,22,24,26,28,30,32,34,36,38,40,42,44,46,48,51,54");
        a.op("key", "key.keyboard.e", "hold", 2); film.done(); o.pace(20);
        t.until(100, "out of the vent", () -> !Services.alien.isInVent(a.player.getUUID()));
        t.ticks(14);
        t.check(!t.get(() -> Services.body.isRagdolled(a.player.getUUID())), "climbing out of a vent does not knock the alien over");
    }

    void death() throws InterruptedException {
        o.step("corpses", () -> {
            ready(a, HALL); Bot v = o.bots.get(1); Vec3 at = HALL.add(open(HALL).scale(3));
            t.run(() -> DevRound.tp(v.player, at.x, at.y, at.z, 40, 0)); t.ticks(6);
            t.check(t.get(() -> DevRound.kill(v.player, a.player.getUUID())), "lethal hit"); t.ticks(6);
            List<Vec3> all = t.get(() -> { var l = new java.util.ArrayList<Vec3>(); for (var e : t.level().getAllEntities()) if (e instanceof CorpseEntity) l.add(e.position()); return l; });
            t.log(all.size() + " corpses");
            for (int i = 0; i < all.size(); i++) {
                Vec3 c = all.get(i).add(0, .25, 0);
                Vec3 low = t.get(() -> { for (int k = 0; k < 16; k++) { Vec3 e = c.add(Math.sin(k * .39) * 2.6, .35, Math.cos(k * .39) * 2.6); if (o.clear(e, c)) return e; } return c.add(0, 2.5, 1); });
                o.film(b, low, c, "corpse-" + (i + 1) + "-side"); o.film(b, c.add(.6, 2.7, 1.2), c, "corpse-" + (i + 1) + "-above");
            }
        });
        o.step("ghosts", () -> {
            ready(a, HALL);
            Vec3 d = open(HALL).yRot(.9f), there = HALL.add(d.scale(2.6));
            o.place(b.player, HALL, there.add(0, 1.4, 0)); t.ticks(6);
            t.check(t.get(() -> DevRound.kill(b.player, a.player.getUUID())), "lethal hit"); t.ticks(16);
            Bot g = o.bots.get(1);
            t.run(() -> { DevRound.tp(g.player, there.x, there.y, there.z, 0, 0); g.look(HALL.x, 65.5, HALL.z); g.player.yBodyRot = g.player.getYRot(); });
            o.place(b.player, HALL, there.add(0, 1, 0)); t.ticks(14); b.op("settle", 8000);
            t.check(b.state("ghost").equals("true"), "the dead client knows it is a ghost");
            o.shot(b, "ghost-sees-ghost"); b.op("view", "back"); t.ticks(4); o.shot(b, "ghost-third-person"); b.op("view", "first");
            o.place(a.player, HALL.subtract(d.scale(.8)), there.add(0, 1, 0)); t.ticks(12); a.op("settle", 8000); o.shot(a, "living-sees-no-ghost");
            b.op("key", "key.keyboard.c", "hold", 2); t.ticks(8); o.shot(b, "ghost-menu"); if (!b.state("screen").equals("none")) b.op("close");
        });
    }

    void endings(Tour.Body secondRound) throws InterruptedException {
        o.step("final-minute", () -> {
            ready(a, new Vec3(-13.5, 64, .5)); o.place(a.player, new Vec3(-13.5, 64, .5), new Vec3(0, 67, .5)); t.ticks(6); a.op("settle", 8000);
            clock(1150); t.ticks(16); o.shot(a, "final-minute");
            a.op("key", "key.keyboard.tab", "down"); t.ticks(10); o.shot(a, "final-minute-map"); a.op("key", "key.keyboard.tab", "up");
            clock(170); t.ticks(12); o.shot(a, "final-seconds");
        });
        o.step("results-aliens", () -> {
            t.until(400, "time runs out", () -> Services.round.phase() == RoundPhase.RESULTS);
            results("aliens");
        });
        o.step("round-citizen", secondRound);
        o.step("results-citizens", () -> {
            t.run(() -> DevRound.completeObjectives(List.of(a.player.getUUID(), o.bots.get(0).id())));
            t.until(10, "results", () -> Services.round.phase() == RoundPhase.RESULTS);
            results("citizens");
        });
        o.step("leaderboard", () -> TourLobby.leaderboard(o, "leaderboard"));
    }

    /** Moves the round clock by writing the engine's own counter; clients follow with the next correction. */
    private void clock(int ticksLeft) {
        t.run(() -> {
            try { var f = Services.round.getClass().getDeclaredField("activeTicks"); f.setAccessible(true); f.setInt(Services.round, (Services.round.settings().durationTicks() - ticksLeft) / 100 * 100 - 1); }
            catch (ReflectiveOperationException e) { throw new AssertionError(e); }
        });
    }

    /** Line-up until tick 60 (aliens change from 18), statistics until 140, awards until 200. */
    private void results(String who) throws Exception {
        var x = a.go("burst", "results-" + who, "6,13,20,34,60,94,103,118,144,172,218,250,286"); var y = b.go("burst", "results-" + who + "-other", "16,46,112,200");
        t.log("results pictures " + x.done() + "/ " + y.done());
        t.until(400, "lobby", () -> Services.round.phase() == RoundPhase.LOBBY);
        t.ticks(10); a.op("settle", 15000); o.shot(a, "lobby-after-" + who);
    }

    /** The recovery test again with the network slowed by the relay in front of the server (tools/relay.py). */
    void latency() throws InterruptedException {
        String file = System.getProperty("dontmove.delayFile", "");
        for (int rtt : new int[]{0, 80, 180}) o.step("latency-" + rtt, () -> {
            if (file.isEmpty() && rtt > 0) throw new DevMod.Skip("no relay in front of the server");
            if (!file.isEmpty()) Files.writeString(Path.of(file), String.valueOf(rtt / 2));
            Thread.sleep(700);
            Vec3 d = open(PLAZA);
            o.place(b.player, PLAZA, PLAZA.add(d.scale(8)).add(0, 1.6, 0)); o.place(a.player, PLAZA.subtract(d.scale(3)), PLAZA.add(d)); t.ticks(20);
            o.track(a, b.player, 4.6, 1.7, 70); a.op("settle", 8000);
            long t0 = System.nanoTime(); for (int i = 0; i < 5; i++) b.op("where", b.player.getId());
            t.log("latency " + rtt + ": answers take " + (System.nanoTime() - t0) / 5_000_000 + " ms, frame time included");
            fall(b, a, "latency-" + rtt, rtt > 0);
        });
        if (!file.isEmpty()) try { Files.writeString(Path.of(file), "0"); } catch (java.io.IOException e) { t.log("relay file: " + e); }
    }
}

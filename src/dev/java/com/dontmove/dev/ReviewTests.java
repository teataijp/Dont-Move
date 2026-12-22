package com.dontmove.dev;

import com.dontmove.alien.AlienNet;
import com.dontmove.alien.AlienServer;
import com.dontmove.api.Participant;
import com.dontmove.api.Services;
import com.dontmove.audio.AudioModule;
import com.dontmove.body.BodyNet;
import com.dontmove.core.Locomotion;
import com.dontmove.core.Role;
import com.dontmove.core.RoundPhase;
import com.dontmove.item.ItemNet;
import com.dontmove.item.PropEntity;
import com.dontmove.item.PropItem;
import com.dontmove.lobby.LobbyNet;
import com.dontmove.player.Payloads;
import com.dontmove.round.CorpseEntity;
import com.dontmove.round.RoundNet;
import com.dontmove.task.TaskFixture;
import com.dontmove.task.TaskItems;
import com.dontmove.task.TaskNet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/** Regressions found by the independent review. Whole rounds with the real modules, nothing stubbed. */
public final class ReviewTests {
    private ReviewTests() {}

    public static void register() {
        DevMod.add("review/carry-components", ReviewTests::carry);
        DevMod.add("review/duct-climb", ReviewTests::climb);
        DevMod.add("review/duct-leaver", ReviewTests::leaver);
        DevMod.add("review/voice-shuttle", ReviewTests::voice);
        DevMod.add("review/morph-key", ReviewTests::morph);
        DevMod.add("review/chaos", ReviewTests::chaos);
    }

    /** n players, the first `aliens` of them aliens, in the first active tick. */
    private static List<Bot> begin(TestCtx t, int n, int aliens) throws InterruptedException {
        t.until(600, "lobby", () -> Services.round.phase() == RoundPhase.LOBBY);
        List<Bot> bots = new ArrayList<>();
        for (int i = 0; i < n; i++) bots.add(t.bot("Rev" + i));
        t.ticks(5);
        start(t, bots, aliens);
        return bots;
    }
    private static void start(TestCtx t, List<Bot> bots, int aliens) throws InterruptedException {
        Set<UUID> ids = new HashSet<>();
        for (int i = 0; i < aliens; i++) ids.add(bots.get(i).id());
        String err = t.get(() -> DevRound.start(t.server, Services.round.host(), ids));
        t.check(err == null, "start: " + err);
        t.until(600, "active", () -> Services.round.phase() == RoundPhase.ACTIVE);
        t.ticks(2);
    }
    private static void end(TestCtx t) throws InterruptedException {
        t.run(() -> DevRound.completeObjectives(DevCommands.living(Role.CITIZEN)));
        t.until(400, "lobby again", () -> Services.round.phase() == RoundPhase.LOBBY);
    }

    private static List<PropEntity> loose(TestCtx t) {
        List<PropEntity> l = new ArrayList<>();
        for (Entity e : t.level().getAllEntities()) if (e instanceof PropEntity p && p.solid()) l.add(p);
        return l;
    }
    private static List<PropEntity> components(TestCtx t) { return loose(t).stream().filter(p -> !(p.stack().getItem() instanceof PropItem)).toList(); }
    private static void act(Bot b, ItemNet.Req r) { b.send(new ItemNet.Action(Services.round.roundId(), r, b.player.getInventory().selected, b.player.getYRot(), b.player.getXRot())); }
    private static boolean bare(ServerPlayer p) { return p.getInventory().isEmpty(); }

    /** Job components obey the same rules as every other item: drop, throw, pick up, and fall exactly once at death or morph. */
    private static void carry(TestCtx t) throws InterruptedException {
        List<Bot> bots = begin(t, 4, 1);
        Bot alien = bots.get(0), b = bots.get(1);
        CompoundTag dose = new CompoundTag(); dose.putIntArray("v", new int[]{1, 2, 3, 4});
        ItemStack flask = t.get(() -> TaskItems.of(TaskItems.FLASK, 1, dose));
        t.run(() -> { DevRound.tp(b.player, 0.5, 64, 24.5, 0, 40); DevRound.give(b.player, 1, TaskItems.of(TaskItems.PARCEL, 3)); DevRound.give(b.player, 0, flask.copy()); });
        t.ticks(3);
        t.run(() -> act(b, ItemNet.Req.DOWN));
        t.check(t.get(() -> !b.player.getInventory().getItem(0).isEmpty()), "attacking with a component does nothing");
        t.run(() -> act(b, ItemNet.Req.DROP));
        t.check(t.get(() -> components(t).size()) == 1 && t.get(() -> b.player.getInventory().getItem(0).isEmpty()), "one flask on the floor, none in the hand");
        t.ticks(30);
        t.run(() -> {
            PropEntity e = components(t).get(0); Vec3 c = e.getBoundingBox().getCenter();
            b.look(c.x, c.y, c.z);
            b.send(new Payloads.Interact(Services.round.roundId(), e.getId(), BlockPos.ZERO, Direction.UP, c));
        });
        t.check(t.get(() -> components(t).isEmpty() && ItemStack.isSameItemSameComponents(b.player.getInventory().getItem(0), flask)), "the same flask is back in the hand");
        t.run(() -> { act(b, ItemNet.Req.CHARGE_ON); act(b, ItemNet.Req.THROW); });
        t.ticks(20);
        t.check(t.get(() -> components(t).size()) == 1, "thrown, not copied");
        t.run(() -> { DevRound.give(b.player, 0, flask.copy()); DevRound.kill(b.player, null); });
        t.check(t.get(() -> components(t).size()) == 3 && t.get(() -> bare(b.player)), "both components fell at death");
        t.run(() -> { DevRound.give(alien.player, 0, flask.copy()); DevRound.give(alien.player, 1, TaskItems.of(TaskItems.CELL, 0)); AlienServer.INSTANCE.dev(alien.player, true); });
        t.check(t.get(() -> components(t).size()) == 5 && t.get(() -> bare(alien.player)), "both components fell at the change");
        t.run(() -> { for (int i = 0; i < 70; i++) Services.items.spawn(t.level(), new Vec3(5 + i % 8, 65, 24), TaskItems.of(TaskItems.CELL, 0), Vec3.ZERO, null); });
        t.check(t.get(() -> components(t).size()) <= 40, "the floor cannot be flooded");
        end(t);
        t.check(t.get(() -> loose(t).isEmpty()), "nothing left after the round");
    }

    /** A disguised alien climbs through every grate and arrives on their feet, unhurt. */
    private static void climb(TestCtx t) throws InterruptedException {
        List<Bot> bots = begin(t, 3, 1);
        Bot a = bots.get(0);
        List<String> bad = new ArrayList<>();
        for (var v : t.get(() -> Services.station.vents())) {
            t.run(() -> DevRound.tp(a.player, v.exit().x, v.exit().y, v.exit().z, 0, 0));
            t.ticks(4);
            t.run(() -> a.send(new AlienNet.AskMsg(Services.round.roundId(), AlienNet.Ask.VENT, 0, 0)));
            t.ticks(24);
            if (!t.get(() -> Services.alien.isInVent(a.id()) && a.player.getY() > v.grate().getY())) { bad.add(v.room() + " cannot enter"); continue; }
            t.run(() -> a.send(new AlienNet.AskMsg(Services.round.roundId(), AlienNet.Ask.VENT, 0, 0)));
            boolean limp = false;
            for (int i = 0; i < 70; i++) { t.ticks(1); limp |= t.get(() -> Services.body.isRagdolled(a.id())); }
            if (limp) bad.add(v.room() + " collapses on arrival");
            if (t.get(() -> Services.alien.isInVent(a.id()))) bad.add(v.room() + " cannot leave");
            if (t.get(() -> Services.round.participant(a.id()).health.hp(false)) < 20) bad.add(v.room() + " hurts");
            t.run(() -> Services.body.clear(a.id()));
        }
        t.check(bad.isEmpty(), bad.toString());
        end(t);
    }

    /** The real key, on the real deck, at the real time: refused before the lock ends, accepted after, items on the floor. */
    private static void morph(TestCtx t) throws InterruptedException {
        List<Bot> bots = begin(t, 3, 1);
        Bot a = bots.get(0);
        Runnable key = () -> a.send(new AlienNet.AskMsg(Services.round.roundId(), AlienNet.Ask.MORPH, 0, 0));
        t.run(() -> { DevRound.give(a.player, 0, Services.items.stack("wrench")); key.run(); });
        t.check(t.get(() -> !Services.alien.isTransformed(a.id()) && !bare(a.player)), "locked at the start");
        t.run(() -> t.server.tickRateManager().requestGameToSprint(1300));
        t.until(1400, "end of the lock", () -> Services.round.activeTicks() > 1205);
        t.run(() -> t.server.tickRateManager().stopSprinting());
        t.run(key);
        t.check(t.get(() -> Services.alien.isTransformed(a.id()) && bare(a.player)), "accepted, and the wrench fell");
        t.until(40, "creature", () -> Services.alien.isCreature(a.id()));
        end(t);
    }

    /** Whoever quits inside a duct leaves the items and the body in the room below. */
    private static void leaver(TestCtx t) throws InterruptedException {
        List<Bot> bots = begin(t, 4, 2);
        Bot a = bots.get(0);
        var v = t.get(() -> Services.station.vents().get(3));
        t.run(() -> { DevRound.tp(a.player, v.exit().x, v.exit().y, v.exit().z, 0, 0); DevRound.give(a.player, 0, Services.items.stack("rubber_duck")); });
        int serial = t.get(() -> PropItem.serial(a.player.getInventory().getItem(0)));
        t.ticks(4);
        t.run(() -> a.send(new AlienNet.AskMsg(Services.round.roundId(), AlienNet.Ask.VENT, 0, 0)));
        t.ticks(24);
        t.check(t.get(() -> Services.alien.isInVent(a.id())), "in the duct");
        t.run(a::disconnect);
        t.ticks(30);
        t.run(() -> {
            PropEntity duck = loose(t).stream().filter(p -> PropItem.serial(p.stack()) == serial).findFirst().orElseThrow(() -> new AssertionError("duck lost"));
            t.check(duck.getY() < v.grate().getY() - 1, "the item is in the room, at " + duck.position());
            for (Entity e : t.level().getAllEntities()) if (e instanceof CorpseEntity) t.check(e.getY() < v.grate().getY() - 1, "so is the body, at " + e.position());
        });
        end(t);
    }

    /** The dead who go back to the shuttle can talk with the late arrivals there, and with nobody on the station. */
    private static void voice(TestCtx t) throws InterruptedException {
        List<Bot> bots = begin(t, 4, 1);
        Bot dead = bots.get(2), ghost = bots.get(3), late = t.bot("RevLate");
        t.run(() -> { DevRound.kill(dead.player, null); });
        t.ticks(2);
        t.run(() -> dead.send(new RoundNet.Action(Services.round.roundId(), RoundNet.Op.SHUTTLE, "", 0)));
        t.ticks(5);
        t.run(() -> { late.player.teleportTo(dead.player.getX() + 2, dead.player.getY(), dead.player.getZ()); });
        t.ticks(8);
        t.run(() -> {
            t.check(heard(dead, late) && heard(late, dead), "both sides hear each other aboard");
            ghost.player.teleportTo(bots.get(1).player.getX() + 2, bots.get(1).player.getY(), bots.get(1).player.getZ());
        });
        t.ticks(8);
        t.check(t.get(() -> heard(ghost, bots.get(1)) && !heard(dead, bots.get(1)) && !heard(late, bots.get(1))), "the living stay among themselves");
        end(t);
    }
    private static boolean heard(Bot speaker, Bot listener) {
        var s = AudioModule.VOICE.speaker(speaker.id());
        return s != null && s.legs().stream().anyMatch(l -> l.listener().equals(listener.id()));
    }

    // ---- everything at once

    /** Eight clients that send every payload in every state, quit, die and come back, while the invariants are checked each tick. */
    private static void chaos(TestCtx t) throws InterruptedException {
        long seed = Long.getLong("dontmove.chaos", 20261222L);
        Random r = new Random(seed);
        List<Bot> bots = new ArrayList<>();
        t.until(600, "lobby", () -> Services.round.phase() == RoundPhase.LOBBY);
        for (int i = 0; i < 8; i++) bots.add(t.bot("Mad" + i));
        t.run(() -> t.server.tickRateManager().requestGameToSprint(1_000_000));
        int[] results = {0};
        try {
            for (int round = 0; round < Integer.getInteger("dontmove.chaosRounds", 6); round++) {
                for (int i = 0; i < 60; i++) { t.run(() -> { for (Bot b : List.copyOf(bots)) for (int k = 0; k < 3; k++) mischief(t, b, r); }); t.ticks(1); }
                settle(t); // one of them may have been the host and pressed Start
                // everybody may have quit
                for (int i = 0; i < bots.size(); i++) if (bots.get(i).player.hasDisconnected()) bots.set(i, t.bot("Mad" + i));
                Set<UUID> aliens = Set.of(bots.get(round % 8).id(), bots.get((round + 3) % 8).id());
                t.check(t.get(() -> Services.round.phase() != RoundPhase.LOBBY || DevRound.start(t.server, Services.round.host(), aliens) == null), "started");
                int id = t.get(() -> Services.round.roundId());
                for (int tick = 0; tick < 1500 && t.get(() -> Services.round.roundId() == id && Services.round.phase() != RoundPhase.LOBBY); tick++) {
                    int now = tick;
                    t.run(() -> {
                        if (Services.round.phase() == RoundPhase.LOBBY) return; // the server ticks on between two calls
                        for (int i = 0; i < bots.size(); i++) {
                            Bot b = bots.get(i);
                            if (b.player.hasDisconnected()) { if (r.nextInt(80) == 0) bots.set(i, Bot.join(t.server, "Mad" + i)); continue; }
                            if (now > 200 && r.nextInt(2500) == 0) { b.disconnect(); continue; }
                            for (int k = r.nextInt(3); k >= 0; k--) mischief(t, b, r);
                        }
                        invariants(t);
                    });
                    t.ticks(1);
                    t.run(() -> invariants(t));
                }
                results[0]++;
                settle(t);
                t.run(() -> {
                    for (Entity e : t.level().getAllEntities()) t.check(!(e instanceof PropEntity || e instanceof CorpseEntity || e instanceof TaskFixture) || e.isRemoved(), "left behind: " + e);
                    for (ServerPlayer p : t.level().players()) {
                        UUID u = p.getUUID();
                        String stuck = (Services.alien.isTransformed(u) ? "transformed " : "") + (Services.alien.isCaptured(u) ? "captured " : "") + (Services.alien.isInVent(u) ? "in a duct " : "") + (Services.body.isRagdolled(u) ? "limp " : "");
                        t.check(stuck.isEmpty(), p.getScoreboardName() + " is still " + stuck);
                    }
                });
            }
        } finally { t.run(() -> t.server.tickRateManager().stopSprinting()); }
        t.log(results[0] + " rounds of chaos, seed " + seed);
    }

    private static void settle(TestCtx t) throws InterruptedException {
        t.until(200, "a running or finished round", () -> Services.round.phase() == RoundPhase.LOBBY || Services.round.phase() == RoundPhase.ACTIVE || Services.round.phase() == RoundPhase.RESULTS);
        t.run(() -> { if (Services.round.phase() == RoundPhase.ACTIVE) for (Role role : Role.values()) DevRound.killRole(t.server, role, null); });
        t.until(600, "lobby after the round", () -> Services.round.phase() == RoundPhase.LOBBY);
    }

    private static void invariants(TestCtx t) {
        Map<Integer, String> where = new HashMap<>();
        for (PropEntity e : loose(t)) seen(where, e.stack(), "loose " + e.getId());
        for (ServerPlayer p : t.level().players()) {
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) seen(where, p.getInventory().getItem(i), p.getScoreboardName() + " slot " + i);
            if (!Double.isFinite(p.getX() + p.getY() + p.getZ())) throw new AssertionError(p + " has no position");
            Participant q = Services.round.participant(p.getUUID());
            if (q == null || Services.round.phase() != RoundPhase.ACTIVE) continue;
            if (!q.alive && !bare(p)) throw new AssertionError("a dead player carries something: " + p.getInventory().items.subList(0, 2));
            if (!q.alive && (q.victim != null || q.capturedBy != null || q.bodySerial >= 0)) throw new AssertionError("a dead player is still paired");
            if (Services.alien.isTransformed(p.getUUID()) && !bare(p)) throw new AssertionError("a creature carries something");
            if (q.alive && q.locomotion == Locomotion.CAPTURED != Services.alien.isCaptured(p.getUUID())) throw new AssertionError("capture state differs for " + p + " " + q.locomotion);
            if (q.alive && q.locomotion == Locomotion.RAGDOLL != Services.body.isRagdolled(p.getUUID())) throw new AssertionError("body state differs for " + p + " " + q.locomotion);
            if (q.victim != null) { Participant v = Services.round.participant(q.victim); if (v == null || !v.alive || !q.uuid.equals(v.capturedBy)) throw new AssertionError("one-sided pair"); }
        }
    }
    private static void seen(Map<Integer, String> where, ItemStack s, String at) {
        int id = PropItem.serial(s);
        if (id == 0) return;
        String old = where.put(id, at);
        if (old != null) throw new AssertionError("item " + s + " exists twice: " + old + " and " + at);
    }

    private static <T extends Enum<T>> T any(Class<T> c, Random r) { T[] v = c.getEnumConstants(); return v[r.nextInt(v.length)]; }
    private static float odd(Random r) { return switch (r.nextInt(12)) { case 0 -> Float.NaN; case 1 -> Float.POSITIVE_INFINITY; case 2 -> 1e30f; default -> r.nextFloat() * 360 - 180; }; }

    private static void mischief(TestCtx t, Bot b, Random r) {
        ServerPlayer p = b.player;
        if (p.hasDisconnected()) return;
        int round = Services.round.roundId() - (r.nextInt(15) == 0 ? 1 : 0);
        UUID id = b.id();
        switch (r.nextInt(17)) {
            case 0 -> b.send(new ItemNet.Action(round, any(ItemNet.Req.class, r), r.nextInt(3), odd(r), odd(r)));
            case 1, 2 -> act(b, any(ItemNet.Req.class, r));
            case 3, 4 -> b.send(new AlienNet.AskMsg(round, any(AlienNet.Ask.class, r), odd(r), odd(r)));
            case 5 -> b.send(new AlienNet.StepMsg(round, odd(r), odd(r), odd(r), odd(r), odd(r), r.nextBoolean(), p.position().add(r.nextGaussian(), odd(r), 0)));
            case 6 -> b.send(new AlienNet.StrainMsg(round, (byte) (r.nextInt(4) - 1)));
            case 7 -> b.send(r.nextInt(3) == 0 ? new BodyNet.Collapse(round, new Vec3(odd(r), odd(r), odd(r))) : new BodyNet.Recover(round, Services.round.participant(id) == null ? r.nextInt(50) : Services.round.participant(id).bodySerial));
            case 8, 9 -> { // whatever is near
                List<Entity> l = t.level().getEntities(p, p.getBoundingBox().inflate(4), e -> e instanceof com.dontmove.api.Interactive);
                if (l.isEmpty()) return;
                Entity e = l.get(r.nextInt(l.size())); Vec3 c = e.getBoundingBox().getCenter();
                b.look(c.x, c.y, c.z);
                if (r.nextInt(3) == 0) { p.getInventory().selected = 1 - p.getInventory().selected; }
                b.send(new Payloads.Interact(round, e.getId(), BlockPos.ZERO, Direction.UP, c));
                if (e instanceof TaskFixture) b.send(new TaskNet.Use(round, e.getId(), r.nextInt(12) - 1));
            }
            case 10 -> b.send(new TaskNet.PadKey(round, r.nextInt(7) - 1));
            case 11 -> { // walk somewhere interesting; a body, a grip or a duct keeps whoever it holds
                b.walk = new Vec3(r.nextGaussian() * .15, 0, r.nextGaussian() * .15);
                if (r.nextInt(6) != 0 || !Services.round.isLiving(p) || Services.body.isRagdolled(id) || AlienServer.INSTANCE.ownsPosition(id) || Services.alien.isInVent(id)) return;
                var tasks = Services.station.taskAnchors(); var vents = Services.station.vents(); var props = Services.station.propAnchors();
                Vec3 to = switch (r.nextInt(4)) { case 0 -> vents.get(r.nextInt(vents.size())).exit(); case 1 -> tasks.get(r.nextInt(tasks.size())).pos(); case 2 -> props.get(r.nextInt(props.size())).pos(); default -> { var o = t.level().players(); yield o.get(r.nextInt(o.size())).position(); } };
                if (to.y < 80) p.teleportTo(to.x + r.nextDouble() - .5, to.y + .1, to.z + 1);
            }
            case 12 -> b.send(new RoundNet.Action(round, r.nextInt(4) == 0 ? any(RoundNet.Op.class, r) : r.nextBoolean() ? RoundNet.Op.OBSERVE : RoundNet.Op.SHUTTLE, r.nextBoolean() ? "DURATION" : id.toString(), odd(r)));
            case 13 -> { // machines aboard
                if (!Services.station.shuttleBounds().contains(p.position())) return;
                BlockPos at = p.blockPosition().offset(r.nextInt(9) - 4, r.nextInt(3) - 1, r.nextInt(9) - 4);
                b.send(new Payloads.Interact(round, -1, at, Direction.UP, Vec3.atCenterOf(at)));
                b.send(new LobbyNet.Act(at, r.nextInt(16), r.nextInt()));
                b.send(new LobbyNet.Gear(r.nextBoolean(), r.nextInt(60) - 10));
            }
            case 14 -> {
                Participant q = Services.round.participant(id);
                if (r.nextInt(12) == 0 && q != null && q.isAlien() && Services.round.isLiving(p) && !Services.body.isRagdolled(id) && !Services.alien.isCaptured(id) && q.locomotion == Locomotion.NORMAL) AlienServer.INSTANCE.dev(p, true);
            }
            case 15 -> { p.getInventory().selected = r.nextInt(2); p.setShiftKeyDown(r.nextBoolean()); p.setSprinting(r.nextBoolean()); }
            default -> b.send(new Payloads.Intent((byte) r.nextInt()));
        }
        if (Services.round.phase() == RoundPhase.ACTIVE && r.nextInt(400) == 0 && Services.round.isLiving(p) && p.getInventory().getItem(0).isEmpty() && !Services.alien.isTransformed(id))
            p.getInventory().setItem(0, Services.items.stack(new String[]{"taser", "shotgun", "knife", "desk_phone", "bowling_ball", "soda", "banana"}[r.nextInt(7)]));
    }
}

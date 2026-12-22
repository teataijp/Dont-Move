package com.dontmove.dev;

import com.dontmove.api.Participant;
import com.dontmove.api.Services;
import com.dontmove.core.*;
import com.dontmove.item.ItemNet;
import com.dontmove.item.PropEntity;
import com.dontmove.player.Payloads;
import com.dontmove.task.Fix;
import com.dontmove.task.Job;
import com.dontmove.task.TaskItems;
import com.dontmove.task.TaskManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Requirements that only show when several real modules meet: nothing here is a stand-in. See docs/COMPLIANCE.md. */
public final class ComplianceTests {
    private ComplianceTests() {}

    public static void register() {
        DevMod.add("compliance/task-components", ComplianceTests::components);
        DevMod.add("compliance/parcel-comes-to-rest", ComplianceTests::parcels);
        DevMod.add("compliance/pools-example", ComplianceTests::pools);
        DevMod.add("compliance/morph-key", ComplianceTests::morph);
    }

    private static List<Bot> begin(TestCtx t, int n) throws InterruptedException {
        List<Bot> bots = new ArrayList<>();
        for (int i = 0; i < n; i++) bots.add(t.bot("Crew" + i));
        t.until(600, "lobby", () -> Services.round.phase() == RoundPhase.LOBBY);
        t.ticks(5);
        String err = t.get(() -> DevRound.start(t.server, Services.round.host(), Set.of(bots.get(0).id())));
        t.check(err == null, "start refused: " + err);
        t.until(600, "active phase", () -> Services.round.phase() == RoundPhase.ACTIVE);
        // A clear patch of plaza floor, one spot per person.
        Vec3 at = t.get(() -> Services.station.spawnAnchors().get(0).pos());
        t.run(() -> { for (Bot b : bots) DevRound.tp(b.player, at.x + bots.indexOf(b) * 0.4, at.y, at.z, 0, 0); });
        t.ticks(8);
        return bots;
    }

    private static void end(TestCtx t) throws InterruptedException {
        t.run(() -> DevRound.completeObjectives(DevCommands.living(Role.CITIZEN)));
        t.until(300, "lobby", () -> Services.round.phase() == RoundPhase.LOBBY);
        t.check(loose(t, TaskItems.PARCEL.get()).isEmpty() && loose(t, TaskItems.CELL.get()).isEmpty(), "no component survives the reset");
    }

    private static List<PropEntity> loose(TestCtx t, net.minecraft.world.item.Item item) {
        return t.get(() -> { List<PropEntity> l = new ArrayList<>(); for (Entity e : t.level().getAllEntities()) if (e instanceof PropEntity p && p.solid() && p.stack().is(item)) l.add(p); return l; });
    }

    private static void act(TestCtx t, Bot b, ItemNet.Req r) { t.run(() -> b.send(new ItemNet.Action(Services.round.roundId(), r, b.player.getInventory().selected, b.player.getYRot(), b.player.getXRot()))); }

    private static CompoundTag mark(String serial) { CompoundTag d = new CompoundTag(); d.putInt("i", 3); d.putString("s", serial); return d; }

    /** Dropping, death and morphing with task components are covered by review/carry-components. Here: other hands, impacts and cable ends. */
    private static void components(TestCtx t) throws InterruptedException {
        var bots = begin(t, 4);
        Bot a = bots.get(1), b = bots.get(2);
        t.run(() -> DevRound.give(a.player, 0, TaskItems.of(TaskItems.PARCEL, 5, mark("K-417"))));
        t.ticks(6);
        act(t, a, ItemNet.Req.DROP);
        t.ticks(25);
        var one = loose(t, TaskItems.PARCEL.get());
        t.check(one.size() == 1 && t.get(() -> a.player.getMainHandItem().isEmpty()), "dropped exactly once, found " + one.size());
        PropEntity p = one.get(0);
        t.run(() -> {
            t.check("K-417".equals(TaskItems.data(p.stack()).getString("s")) && TaskItems.variant(p.stack()) == 5, "same parcel on the floor");
            DevRound.tp(b.player, p.getX(), p.getY() - .2, p.getZ() - 1.3, 0, 40);
            b.look(p.getX(), p.getY(), p.getZ());
            b.send(new Payloads.Interact(Services.round.roundId(), p.getId(), BlockPos.ZERO, Direction.UP, p.position()));
            t.check("K-417".equals(TaskItems.data(b.player.getMainHandItem()).getString("s")), "somebody else picks up the same parcel, holds " + b.player.getMainHandItem());
        });
        t.check(loose(t, TaskItems.PARCEL.get()).isEmpty(), "and it is gone from the floor");
        // Heavy impact: the visible one only.
        t.run(() -> { DevRound.give(b.player, 1, TaskItems.of(TaskItems.CELL, 1)); DevRound.give(b.player, 0, TaskItems.of(TaskItems.SAMPLE, 2)); Services.items.ejectVisible(b.player, new Vec3(0, .2, 0)); });
        t.check(loose(t, TaskItems.SAMPLE.get()).size() == 1 && loose(t, TaskItems.CELL.get()).isEmpty(), "an impact ejects the visible item only");
        // A cable end that is dropped reels in instead of staying behind as a dead copy.
        TaskManager m = (TaskManager) Services.tasks;
        t.run(() -> m.begin(t.level(), 5, List.of(3), Room.CAFETERIA));
        Fix panel = t.get(() -> m.jobs().get(0).fixes.get(0));
        t.run(() -> {
            Vec3 at = panel.pos.add(panel.front().scale(1.6));
            DevRound.tp(a.player, at.x, at.y, at.z, 0, 0); a.player.getInventory().clearContent(); a.player.getInventory().selected = 0;
            t.check(panel.job.use(a.player, panel, 5, ItemStack.EMPTY) && TaskItems.is(a.player.getMainHandItem(), TaskItems.PLUG), "cable end in the hand");
        });
        t.ticks(6);
        act(t, a, ItemNet.Req.DROP);
        t.ticks(1);
        t.check(loose(t, TaskItems.PLUG.get()).size() == 1, "dropped");
        t.ticks(26);
        t.check(loose(t, TaskItems.PLUG.get()).isEmpty() && ((int[]) field(panel.job, "at"))[0] == -1, "the cable is home and nothing lies around");
        end(t);
    }
    private static Object field(Object o, String n) { return TaskTests.field(o, n); }

    /** Task 05: "correct distinct parcels rest on assigned pads", whoever or whatever put them there. */
    private static void parcels(TestCtx t) throws Exception {
        var bots = begin(t, 4);
        TaskManager m = (TaskManager) Services.tasks;
        t.run(() -> m.begin(t.level(), 11, List.of(5), Room.CAFETERIA));
        Job job = t.get(() -> m.jobs().get(0));
        var puzzle = (com.dontmove.task.logic.Puzzles.Cargo) TaskTests.field(job, "puzzle");
        List<Fix> pads = job.fixes.stream().filter(f -> f.kind == com.dontmove.task.Kind.CARGO_PAD).toList();
        java.util.function.BiConsumer<Fix, Integer> toss = (f, i) -> t.run(() -> {
            CompoundTag d = new CompoundTag(); d.putInt("i", i); d.putString("s", puzzle.parcels()[i].serial());
            Services.items.spawn(t.level(), f.pos.add(0, 1.2, 0), TaskItems.of(TaskItems.PARCEL, puzzle.parcels()[i].stripe() * 4 + puzzle.parcels()[i].hazard(), d), new Vec3(0, -.05, 0), bots.get(1).player);
        });
        toss.accept(pads.get(0), puzzle.pads()[1]);
        t.ticks(60);
        t.check(t.get(job::progress) == 0 && loose(t, TaskItems.PARCEL.get()).size() == 1, "the wrong parcel stays a loose object");
        var wrong = loose(t, TaskItems.PARCEL.get());
        t.run(() -> wrong.forEach(Entity::discard));
        for (int i = 0; i < 3; i++) {
            toss.accept(pads.get(i), puzzle.pads()[i]);
            int k = i;
            t.until(120, "pad " + (i + 1) + " accepts the resting parcel", () -> k == 2 ? job.done() : job.progress() > (k + .5f) / 3);
        }
        t.check(t.get(() -> Services.round.phase()) == RoundPhase.RESULTS, "the last objective ends the round");
        t.until(300, "lobby", () -> Services.round.phase() == RoundPhase.LOBBY);
    }

    /** The worked example of section 02 with the real health, alien and round modules. */
    private static void pools(TestCtx t) throws InterruptedException {
        var bots = begin(t, 3);
        Bot alien = bots.get(0);
        Participant p = t.get(() -> Services.round.participant(alien.id()));
        t.run(() -> { Services.health.hurt(alien.player, com.dontmove.api.Hit.of(12, DamageKind.KNIFE, bots.get(1).id())); com.dontmove.alien.AlienServer.INSTANCE.dev(alien.player, true); });
        t.until(40, "creature", () -> Services.alien.isCreature(alien.id()));
        t.near(t.get(() -> p.health.hp(true)), 40, 0, "transforming never heals or hurts");
        int[] at = new int[1];
        t.run(() -> { Services.health.hurt(alien.player, com.dontmove.api.Hit.of(16, DamageKind.SHOTGUN, bots.get(1).id())); at[0] = t.server.getTickCount(); });
        t.near(t.get(() -> p.health.hp(false)), 8, 0, "human pool waits at 8"); t.near(t.get(() -> p.health.hp(true)), 24, 0, "creature pool at 24");
        double[] now = {0, 0, 0};
        while (now[0] < 100) { t.ticks(1); double[] v = t.get(() -> new double[]{t.server.getTickCount() - at[0], p.health.hp(false), p.health.hp(true)}); System.arraycopy(v, 0, now, 0, 3); }
        double over = now[0] - 100;
        t.near(now[1], 12 + over * .1, .101, "human pool after the delay and two seconds"); t.near(now[2], 32 + over * .2, .201, "creature pool after the delay and two seconds");
        t.run(() -> Services.alien.forceRevert(alien.player));
        t.check(t.get(() -> p.form == Form.HUMAN && Math.abs(p.health.hp(false) - now[1]) < 1), "reverting uses the human pool");
        end(t);
    }

    /** V on the real deck with the default settings: refused before the initial lock ends, accepted after it, both items dropped, 30 ticks later a creature. */
    private static void morph(TestCtx t) throws InterruptedException {
        var bots = begin(t, 3);
        Bot alien = bots.get(0), citizen = bots.get(1);
        t.run(() -> { DevRound.give(alien.player, 1, TaskItems.of(TaskItems.CELL, 0)); DevRound.give(alien.player, 0, TaskItems.of(TaskItems.PARCEL, 3, mark("M-1"))); });
        java.util.function.Consumer<Bot> key = b -> t.run(() -> b.send(new com.dontmove.alien.AlienNet.AskMsg(Services.round.roundId(), com.dontmove.alien.AlienNet.Ask.MORPH, 0, 0)));
        key.accept(alien);
        t.ticks(2);
        t.check(!t.get(() -> Services.alien.isTransformed(alien.id())), "refused during the initial lock");
        int lock = t.get(() -> Services.round.settings().ticks(Setting.INITIAL_LOCK));
        t.run(() -> t.server.tickRateManager().requestGameToSprint(lock + 40));
        t.until(lock + 200, "end of the initial lock", () -> Services.round.activeTicks() > lock);
        t.run(() -> t.server.tickRateManager().stopSprinting());
        key.accept(citizen); key.accept(alien);
        t.ticks(2);
        t.check(t.get(() -> Services.alien.isTransformed(alien.id()) && !Services.alien.isTransformed(citizen.id())), "accepted for the alien only");
        t.check(loose(t, TaskItems.CELL.get()).size() == 1 && loose(t, TaskItems.PARCEL.get()).size() == 1 && t.get(() -> alien.player.getInventory().isEmpty()), "both items dropped once");
        t.until(40, "creature form", () -> Services.alien.isCreature(alien.id()));
        end(t);
    }
}

package com.dontmove.dev;

import com.dontmove.api.Participant;
import com.dontmove.api.Services;
import com.dontmove.core.*;
import com.dontmove.item.ItemNet;
import com.dontmove.item.PropEntity;
import com.dontmove.item.PropItem;
import com.dontmove.item.Props;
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
        t.run(() -> DevRound.killRole(t.server, Role.ALIEN, null));
        t.until(300, "lobby", () -> Services.round.phase() == RoundPhase.LOBBY);
        t.check(loose(t, "task_").isEmpty(), "no component survives the reset");
    }

    private static List<PropEntity> loose(TestCtx t, String id) {
        return t.get(() -> { List<PropEntity> l = new ArrayList<>(); for (Entity e : t.level().getAllEntities()) if (e instanceof PropEntity p && p.solid() && p.def().id.startsWith(id)) l.add(p); return l; });
    }

    private static void act(TestCtx t, Bot b, ItemNet.Req r) { t.run(() -> b.send(new ItemNet.Action(Services.round.roundId(), r, b.player.getInventory().selected, b.player.getYRot(), b.player.getXRot()))); }

    private static CompoundTag mark(String serial) { CompoundTag d = new CompoundTag(); d.putInt("i", 3); d.putString("s", serial); return d; }

    /** Task components are ordinary portable objects: G, death, forward morph and heavy impacts move the same instance into the world. */
    private static void components(TestCtx t) throws InterruptedException {
        t.check(Props.CARRIED.size() == 13 && Props.CARRIED.values().stream().allMatch(d -> PropItem.item(d) != net.minecraft.world.item.Items.AIR), "every listed component is a registered item");
        var bots = begin(t, 4);
        Bot alien = bots.get(0), a = bots.get(1), b = bots.get(2);
        t.run(() -> DevRound.give(a.player, 0, TaskItems.of(TaskItems.PARCEL, 5, mark("K-417"))));
        t.ticks(6);
        act(t, a, ItemNet.Req.DROP);
        t.ticks(25);
        var one = loose(t, "task_parcel");
        t.check(one.size() == 1 && t.get(() -> a.player.getMainHandItem().isEmpty()), "dropped exactly once, found " + one.size());
        PropEntity p = one.get(0);
        t.run(() -> {
            t.check("K-417".equals(TaskItems.data(p.stack()).getString("s")) && TaskItems.variant(p.stack()) == 5, "same parcel on the floor");
            DevRound.tp(b.player, p.getX(), p.getY() - .2, p.getZ() - 1.3, 0, 40);
            b.look(p.getX(), p.getY(), p.getZ());
            b.send(new Payloads.Interact(Services.round.roundId(), p.getId(), BlockPos.ZERO, Direction.UP, p.position()));
            t.check("K-417".equals(TaskItems.data(b.player.getMainHandItem()).getString("s")), "somebody else picks up the same parcel, holds " + b.player.getMainHandItem());
        });
        t.check(loose(t, "task_parcel").isEmpty(), "and it is gone from the floor");
        // Thrown: leaves with speed and lands somewhere else.
        t.ticks(8);
        Vec3 from = t.get(() -> { b.player.setXRot(-15); return b.player.position(); });
        act(t, b, ItemNet.Req.CHARGE_ON); t.ticks(15); act(t, b, ItemNet.Req.THROW); t.ticks(40);
        var flown = loose(t, "task_parcel");
        t.check(flown.size() == 1 && t.get(() -> flown.get(0).position()).distanceTo(from) > 1.5, "thrown away from the hand: " + flown.stream().map(Entity::position).toList() + " from " + from);
        // A cable end is tethered and never becomes a loose object.
        CompoundTag serial = new CompoundTag(); serial.putInt("n", 1);
        t.run(() -> DevRound.give(b.player, 0, TaskItems.of(TaskItems.PLUG, 2, serial)));
        t.ticks(6); act(t, b, ItemNet.Req.DROP); t.ticks(2);
        t.check(loose(t, "task_plug").isEmpty() && t.get(() -> b.player.getMainHandItem().isEmpty()), "a dropped cable snaps home");
        // Heavy impact: the visible one only.
        t.run(() -> { DevRound.give(b.player, 1, TaskItems.of(TaskItems.CELL, 1)); DevRound.give(b.player, 0, TaskItems.of(TaskItems.SAMPLE, 2)); Services.items.ejectVisible(b.player, new Vec3(0, .2, 0)); });
        t.check(loose(t, "task_sample").size() == 1 && loose(t, "task_cell").isEmpty(), "an impact ejects the visible item only");
        // Death drops both, once.
        t.run(() -> { DevRound.give(b.player, 0, TaskItems.of(TaskItems.FLASK, 1)); DevRound.kill(b.player, alien.id()); });
        t.ticks(2);
        t.check(loose(t, "task_flask").size() == 1 && loose(t, "task_cell").size() == 1 && t.get(() -> b.player.getInventory().isEmpty()), "death drops both components once and the ghost holds nothing");
        // Forward morph drops both.
        t.run(() -> { DevRound.give(alien.player, 1, TaskItems.of(TaskItems.PART, 3)); DevRound.give(alien.player, 0, TaskItems.of(TaskItems.CARTRIDGE, 1)); });
        int lock = t.get(() -> Services.round.settings().ticks(Setting.INITIAL_LOCK) - Services.round.activeTicks());
        if (lock > 0) { t.run(() -> t.server.tickRateManager().requestGameToSprint(lock + 20)); t.until(lock + 60, "initial lock over", () -> Services.round.activeTicks() > Services.round.settings().ticks(Setting.INITIAL_LOCK)); t.run(() -> t.server.tickRateManager().stopSprinting()); }
        t.run(() -> alien.send(new com.dontmove.alien.AlienNet.AskMsg(Services.round.roundId(), com.dontmove.alien.AlienNet.Ask.MORPH, 0, 0)));
        t.ticks(3);
        t.run(() -> t.check(Services.alien.isTransformed(alien.id()), "morph accepted"));
        t.check(loose(t, "task_part").size() == 1 && loose(t, "task_cartridge").size() == 1 && t.get(() -> alien.player.getInventory().isEmpty()), "the creature carries nothing");
        end(t);
    }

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
        t.check(t.get(job::progress) == 0 && loose(t, "task_parcel").size() == 1, "the wrong parcel stays a loose object");
        t.run(() -> { for (Entity e : loose(t, "task_parcel")) e.discard(); });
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
}

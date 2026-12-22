package com.dontmove.dev;

import com.dontmove.api.Services;
import com.dontmove.core.Room;
import com.dontmove.task.Fix;
import com.dontmove.task.Job;
import com.dontmove.task.Kind;
import com.dontmove.task.TaskFixture;
import com.dontmove.task.TaskManager;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.stream.IntStream;

/** All sixteen jobs in one round: a wide picture with a person at the station, then the station in use, operated by real clicks. */
final class TourTasks {
    private final Tour o; private final TestCtx t; private final RealClient a, b;
    private TaskManager m;
    private int job;
    TourTasks(Tour o) { this.o = o; t = o.t; a = o.a; b = o.b; }

    void run() throws InterruptedException {
        o.step("all-sixteen", () -> {
            m = (TaskManager) Services.tasks;
            t.run(() -> m.begin(t.level(), 99, IntStream.rangeClosed(1, 16).boxed().toList(), Room.CAFETERIA));
            t.ticks(10);
            a.op("key", "key.keyboard.tab", "down"); t.ticks(12); o.shot(a, "tasks-map-sixteen"); a.op("key", "key.keyboard.tab", "up");
        });
        if (m == null) return;
        task(1, Kind.DISPENSER, () -> { click(Kind.DISPENSER, 0, 0); click(Kind.DISPENSER, 0, 0); click(Kind.DISPENSER, 0, 1); shot("use"); click(Kind.DISPENSER, 0, 5); view(Kind.CHEM_TERMINAL, 0, "clue"); click(Kind.ANALYZER, 0, 0); shot("analyzer"); });
        task(2, Kind.CORE, () -> {
            int[] marks = ((com.dontmove.task.logic.Puzzles.Reactor) secret("puzzle")).sockets();
            click(Kind.CARTRIDGE_RACK, 0, marks[0]); shot("cartridge"); click(Kind.CORE, 0, 0); shot("core");
            bot(0, Kind.VALVE, 1, 2); bot(1, Kind.VALVE, 2, 2); click(Kind.VALVE, 0, 2); click(Kind.VALVE, 0, 1); shot("valve"); wide(Kind.VALVE, 0, "valve-wide");
        });
        task(3, Kind.POWER_PANEL, () -> { click(Kind.POWER_PANEL, 0, 5); shot("use"); click(Kind.POWER_PANEL, 0, ((com.dontmove.task.logic.Puzzles.Power) secret("puzzle")).target()[0]); click(Kind.POWER_PANEL, 0, 6); click(Kind.POWER_PANEL, 0, 0); shot("wrong"); view(Kind.POWER_TERMINAL, 0, "terminal"); });
        task(4, Kind.STOVE, () -> { click(Kind.PREP, 0, 4); shot("ingredient"); click(Kind.STOVE, 0, 0); t.ticks(50); aim(Kind.STOVE, 0, 0); shot("cooking"); view(Kind.ORDER, 0, "order"); click(Kind.PREP, 0, 1); click(Kind.PREP, 0, 6); shot("stack"); });
        task(5, Kind.PARCELS, () -> { view(Kind.MANIFEST, 0, "manifest"); click(Kind.PARCELS, 0, ((com.dontmove.task.logic.Puzzles.Cargo) secret("puzzle")).pads()[0]); shot("carry"); click(Kind.CARGO_PAD, 0, 0); shot("pad"); });
        task(6, Kind.CENTRIFUGE, () -> { click(Kind.SAMPLES, 0, 0); shot("sample"); click(Kind.CENTRIFUGE, 0, 0); shot("centrifuge"); view(Kind.MICROSCOPE, 0, "microscope"); });
        task(7, Kind.TRAY, () -> { view(Kind.CARDS, 0, "cards"); click(Kind.TRAY, 0, 0); click(Kind.TRAY, 0, 1); click(Kind.TRAY, 0, 2); shot("use"); });
        task(8, Kind.DIALS, () -> { view(Kind.RECEIVER, 0, "receiver"); for (int i = 0; i < 3; i++) click(Kind.DIALS, 0, 1); shot("use"); view(Kind.WAVE_SCREEN, 0, "waves"); });
        task(9, Kind.INTAKE, () -> { click(Kind.INTAKE, 0, 0); shot("item"); click(Kind.BIN, com.dontmove.task.TaskItems.variant(t.get(() -> a.player.getMainHandItem())) / 3, 0); shot("bin"); view(Kind.LEVER, 0, "lever"); });
        task(10, Kind.RINGS, () -> { for (int i = 0; i < 3; i++) click(Kind.RINGS, 0, 1); shot("use"); });
        task(11, Kind.CHARGER, () -> { click(Kind.CELL_RACK, 0, 0); shot("cell"); click(Kind.CHARGER, 0, 0); t.ticks(60); shot("charging"); view(Kind.CELL_SOCKET, 0, "socket"); });
        task(12, Kind.PRESS_READER, () -> {
            bot(0, Kind.PRESS_GAUGE, 0, 2); bot(1, Kind.PRESS_GAUGE, 1, 2);
            click(Kind.PRESS_READER, 0, 0); t.ticks(10); shot("reader"); wide(Kind.PRESS_GAUGE, 0, "gauge-wide");
            idle(0); idle(1); click(Kind.PRESS_GAUGE, 0, 2); click(Kind.PRESS_GAUGE, 0, 1); shot("gauge");
        });
        task(13, Kind.BENCH, () -> { view(Kind.BLUEPRINT, 0, "blueprint"); int[] plan = secret("plan"); click(Kind.BENCH, 0, plan[0]); shot("part"); click(Kind.BENCH, 0, 8); click(Kind.BENCH, 0, plan[1]); click(Kind.BENCH, 0, 8); shot("assembled"); });
        task(14, Kind.PATCH, () -> { click(Kind.TOOL_STAND, 0, 0); shot("tool"); aim(Kind.PATCH, 0, 0); a.op("mouse", 1, "down"); t.ticks(16); shot("scrub"); wide(Kind.PATCH, 0, "scrub-wide"); a.op("mouse", 1, "up"); });
        task(15, Kind.FILTER, () -> { view(Kind.AQUA_CARD, 0, "card"); click(Kind.FILTER, 0, 0); click(Kind.FILTER, 0, 2); shot("filter"); click(Kind.TEMPERATURE, 0, 1); shot("temperature"); click(Kind.FEEDER, 0, 0); shot("feeder"); });
        task(16, Kind.CAL_PAD, this::calibration);
    }

    private void task(int number, Kind main, Tour.Body body) throws InterruptedException {
        o.step(String.format("task-%02d", number), () -> {
            job = number;
            t.run(() -> { a.player.getInventory().clearContent(); DevRound.select(a.player, 0); a.player.inventoryMenu.broadcastChanges(); });
            aim(main, 0, 0);
            a.op("settle", 15000);
            shot("prompt");
            wide(main, 0, "wide");
            body.run();
            idle(0); idle(1);
        });
    }

    private Job job() { for (Job j : m.jobs()) if (j.number == job) return j; throw new AssertionError("job " + job + " is not in this round"); }
    private Fix fix(Kind k, int index) { return t.get(() -> { for (Fix f : job().fixes) if (f.kind == k && f.index == index) return f; throw new AssertionError("no " + k + " " + index); }); }
    @SuppressWarnings("unchecked") private <T> T secret(String field) { return (T) t.get(() -> TaskTests.field(job(), field)); }
    private void shot(String what) { o.shot(a, String.format("task-%02d-%s", job, what)); }

    /** Where someone stands to use a part. */
    private static Vec3 spot(Fix f, int part) {
        Vec3 c = Kind.toLocal(f.centre(part).subtract(f.pos), f.yaw);
        boolean flat = !f.kind.solid || f.kind == Kind.CAL_PAD;
        return f.at(flat ? 0 : c.x * 16, 0, flat ? 16 : f.kind.d / 2 + 13);
    }
    private void aim(Kind k, int index, int part) throws InterruptedException { Fix f = fix(k, index); o.place(a.player, spot(f, part), f.centre(part)); t.ticks(8); }
    private void click(Kind k, int index, int part) throws InterruptedException { aim(k, index, part); a.op("mouse", 1, "hold", 2); t.ticks(6); }

    /** Reading distance in front of a display. */
    private void view(Kind k, int index, String name) throws InterruptedException {
        Fix f = fix(k, index);
        o.place(a.player, f.at(0, 0, f.kind.d / 2 + 22), f.at(0, f.kind.h * .72, 0));
        t.ticks(12); shot(name);
    }

    /** From behind and beside the person at the station, whichever side has a clear view. */
    private void wide(Kind k, int index, String name) {
        Fix f = fix(k, index);
        Vec3 target = f.pos.add(f.front().scale(.7)).add(0, 1.1, 0);
        Vec3 eye = t.get(() -> {
            Vec3 best = null; double score = -99;
            for (double turn : new double[]{40, -40, 60, -60, 25, -25, 80, -80}) for (double dist : new double[]{4.2, 3.4, 5}) for (double up : new double[]{1.1, 1.8, .5}) {
                Vec3 d = f.front().yRot((float) Math.toRadians(turn)), e = f.pos.add(d.scale(dist)).add(0, 1.1 + up, 0);
                double s = (o.clear(e, target) ? 5 : 0) + (o.clear(e, f.pos.add(0, f.kind.h / 16 + .15, 0)) ? 3 : 0) - Math.abs(Math.abs(turn) - 40) / 40 - Math.abs(dist - 4.2);
                if (s > score && t.level().getBlockState(net.minecraft.core.BlockPos.containing(e)).isAir()) { score = s; best = e; }
            }
            return best == null ? o.viewpoint(target, 4) : best;
        });
        o.film(b, eye, target, String.format("task-%02d-%s", job, name));
    }

    private void bot(int i, Kind k, int index, int part) throws InterruptedException {
        Fix f = fix(k, index); Bot x = o.bots.get(i);
        t.run(() -> {
            Vec3 s = spot(f, part), c = f.centre(part);
            x.physics = false;
            DevRound.tp(x.player, s.x, s.y, s.z, 0, 0); x.look(c.x, c.y, c.z); x.player.yBodyRot = x.player.getYRot();
            for (TaskFixture e : t.level().getEntitiesOfClass(TaskFixture.class, new AABB(f.pos, f.pos).inflate(3))) if (e.kind() == k && e.index() == index && e.job() == job) e.interact(x.player, x.player.getMainHandItem(), new EntityHitResult(e, c));
        });
        t.ticks(3);
    }
    private void idle(int i) { t.run(() -> { Bot x = o.bots.get(i); x.physics = true; DevRound.tp(x.player, 6.5 + i * 2, 64, 12.5, 0, 0); }); }

    /** One client on the pad, the other at the reader position. */
    private void calibration() throws Exception {
        click(Kind.CAL_PAD, 0, 0);
        Fix spot = fix(Kind.CAL_READER, 0), monitor = fix(Kind.CAL_MONITOR, 0), pad = fix(Kind.CAL_PAD, 0);
        b.op("cam", "off"); b.op("hud", "on");
        o.place(b.player, spot.pos, monitor.at(0, 24, 5)); t.ticks(14);
        int[] seq = secret("seq");
        t.check(seq != null, "a sequence starts once both people are in place");
        a.op("look", t.get(() -> (double) a.player.getYRot()), 25);
        o.both("task-16-operator", "task-16-reader");
        String[] key = {"w", "a", "s", "d"};
        for (int i = 0; i < 4; i++) { a.op("key", "key.keyboard." + key[seq[i]], "hold", 2); t.ticks(4); }
        t.check(java.util.Arrays.equals(seq, (int[]) secret("seq")) && (int) secret("at") == 4, "four arrows accepted");
        o.both("task-16-operator-progress", "task-16-reader-progress");
        o.pace(6);
        var x = a.go("burst", "task-16-operator-wrong", "2,5"); var y = b.go("burst", "task-16-reader-wrong", "2,5");
        a.op("key", "key.keyboard." + key[(seq[4] + 1) % 4], "hold", 1); x.done(); y.done(); o.pace(20);
        Vec3 mid = pad.pos.add(monitor.pos).scale(.5).add(0, 1.2, 0);
        Vec3 eye = t.get(() -> { for (double turn = 0; turn < 6.2; turn += .4) for (double r : new double[]{5.5, 4.5}) { Vec3 e = mid.add(Math.sin(turn) * r, 3, Math.cos(turn) * r); if (o.clear(e, pad.pos.add(0, 1.5, 0)) && o.clear(e, spot.pos.add(0, 1.5, 0))) return e; } return mid.add(0, 4.5, 3); });
        o.film(b, eye, mid, "task-16-both");
        // Whatever the operator turns toward, the arrows must stay out of sight.
        for (int turn = 0; turn < 4; turn++) { a.op("look", turn * 90, 0); t.ticks(3); shot("operator-turn-" + turn * 90); }
        a.op("key", "key.keyboard.space", "hold", 2); t.ticks(6);
        t.check(secret("operator") == null, "Space leaves the pad");
        List.of(a, b).forEach(c -> c.op("hud", "on"));
    }
}

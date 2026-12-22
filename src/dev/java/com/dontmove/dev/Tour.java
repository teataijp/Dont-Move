package com.dontmove.dev;

import com.dontmove.DontMove;
import com.dontmove.api.Interactive;
import com.dontmove.api.Services;
import com.dontmove.core.NoiseKind;
import com.dontmove.core.Role;
import com.dontmove.core.Room;
import com.dontmove.core.RoundPhase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The scripted camera tour for two real clients. "Actor" plays, "Camera" films. Runs as fixture tour/all (or tour/quick) on the
 * dedicated server; every step is independent: a failure is logged and the tour goes on, an inert module is a SKIP.
 * Screenshots land in each client's screenshots folder.
 */
public final class Tour {
    private interface Body { void run() throws Exception; }
    private final TestCtx t;
    private final List<String> failed = new ArrayList<>();
    private RealClient a, b;
    private final List<Bot> bots = new ArrayList<>();
    private int ok, skipped;
    private boolean arrived;

    private Tour(TestCtx t) { this.t = t; }

    public static void register() {
        DevMod.addManual("tour/all", t -> new Tour(t).run(true));
        DevMod.addManual("tour/quick", t -> new Tour(t).run(false));
    }

    private void step(String name, Body body) throws InterruptedException {
        long t0 = System.nanoTime();
        try { body.run(); ok++; t.log("STEP OK " + name + " " + (System.nanoTime() - t0) / 1_000_000 + " ms"); }
        catch (DevMod.Skip s) { skipped++; t.log("STEP SKIP " + name + ": " + s.getMessage()); }
        catch (InterruptedException e) { throw e; }
        catch (Throwable e) { failed.add(name); t.log("STEP FAIL " + name + ": " + e); DontMove.LOG.error("tour step {}", name, e); }
        rate(20);
        for (RealClient c : new RealClient[]{a, b}) if (c != null) try { c.op("cam", "off"); c.op("view", "first"); c.op("hud", "on"); } catch (Throwable e) { t.log("client lost: " + e.getMessage()); }
    }

    private void run(boolean full) throws Exception {
        long end = System.nanoTime() + 420_000_000_000L;
        while ((a = client("Actor")) == null | (b = client("Camera")) == null) {
            if (System.nanoTime() > end) throw new AssertionError("real clients did not join: actor=" + (a != null) + " camera=" + (b != null));
            Thread.sleep(500);
        }
        t.log("both clients joined, renderer " + a.state("renderer"));
        try {
            step("shuttle", this::shuttle);
            step("arrival", () -> { DevRound.need(Services.round, "round"); t.check(arrived, "joining players start inside the shuttle"); });
            if (full) step("shuttle-activities", this::activities);
            step("host-panel", this::hostPanel);
            step("round-alien", () -> round(Set.of(a.player.getUUID()), "alien"));
            step("rooms", () -> rooms(full));
            step("map", this::map);
            if (full) {
                step("vents", this::vents);
                step("tasks", this::tasks);
                step("items", this::items);
                step("ragdoll", this::ragdoll);
                step("morph", this::morph);
                step("creature-view", this::creatureView);
                step("surface-crawl", this::crawl);
                step("grab-throw", this::grab);
                step("revert", this::revert);
                step("corpse", this::corpse);
                step("ghost", this::ghost);
                step("results-aliens", () -> results(Role.CITIZEN, "aliens"));
                step("round-citizen", () -> round(Set.of(b.player.getUUID()), "citizen"));
                step("results-citizens", () -> results(Role.ALIEN, "citizens"));
            }
            step("performance", this::performance);
            step("gl-errors", () -> { for (RealClient c : new RealClient[]{a, b}) { String g = c.state("glErrors"); t.log(c.player.getScoreboardName() + " glErrors=" + g + " heapMb=" + c.state("heapMb")); t.check(g.equals("{}"), "OpenGL errors: " + g); } });
        } finally {
            for (RealClient c : new RealClient[]{a, b}) c.quit();
            Thread.sleep(2000);
        }
        t.log("TOUR ok=" + ok + " skipped=" + skipped + " failed=" + failed);
        t.check(failed.isEmpty(), "tour steps failed: " + failed);
    }

    private RealClient client(String name) {
        for (RealClient c : DevNet.CLIENTS.values()) if (c.player.getScoreboardName().equals(name)) return c;
        return null;
    }

    // ---- filming helpers

    private void film(RealClient c, Vec3 eye, Vec3 target, String shot) {
        c.op("hud", "off");
        c.op("cam", eye.x, eye.y, eye.z, target.x, target.y, target.z);
        String s = c.op("settle", 12000);
        t.log("shot " + shot + " " + c.op("shot", shot) + (s.startsWith("ok") ? "" : " (world still loading)"));
    }

    private void track(RealClient c, Entity e, double dist, double height, double side) { c.op("hud", "off"); c.op("track", e.getId(), dist, height, side); }
    private void shot(RealClient c, String name) { t.log("shot " + name + " " + c.op("shot", name)); }

    /** An open-air viewpoint around a target with a clear line to it. Server thread. */
    private Vec3 viewpoint(Vec3 target, double dist) {
        Vec3 best = target.add(dist, 1.2, 0); double score = -1;
        for (int i = 0; i < 16; i++) for (double up : new double[]{1.0, .3, 1.8}) {
            double ang = Math.PI * i / 8;
            Vec3 e = target.add(Math.sin(ang) * dist, up, Math.cos(ang) * dist);
            if (!t.level().getBlockState(BlockPos.containing(e)).isAir()) continue;
            var hit = t.level().clip(new ClipContext(e, target, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, a.player));
            double reached = hit.getType() == HitResult.Type.MISS ? dist : hit.getLocation().distanceTo(e);
            if (reached > score + .05) { score = reached; best = e; }
        }
        return best;
    }

    private void place(ServerPlayer p, Vec3 pos, Vec3 lookAt) {
        t.run(() -> {
            Vec3 v = lookAt.subtract(pos.add(0, 1.62, 0));
            DevRound.tp(p, pos.x, pos.y, pos.z, (float) Math.toDegrees(Math.atan2(-v.x, v.z)), (float) -Math.toDegrees(Math.atan2(v.y, Math.hypot(v.x, v.z))));
        });
    }

    private static Vec3 in(Room r, double radius, double deg, double y) { return new Vec3(r.x(radius, deg) + .5, y, r.z(radius, deg) + .5); }

    private void needRound(RoundPhase p) { if (t.get(() -> Services.round.phase()) != p) throw new DevMod.Skip("round is not " + p); }

    // ---- steps

    private void shuttle() throws Exception {
        AABB s = t.get(() -> Services.station.shuttleBounds());
        Vec3 c = new Vec3(0, 91.5, -125);
        boolean placed = t.get(() -> s.contains(a.player.position()) && s.contains(b.player.position()));
        arrived = placed;
        if (!placed) { t.log("players did not arrive in the shuttle, placing them"); t.run(() -> { int i = 0; for (RealClient rc : new RealClient[]{a, b}) { var x = Services.station.lobbyAnchors().get(3 * i++); DevRound.tp(rc.player, x.pos().x, x.pos().y, x.pos().z, x.yaw(), 0); } }); t.ticks(20); a.op("settle", 12000); }
        shot(a, "shuttle-first-person");
        a.op("view", "back"); a.op("settle", 8000); shot(a, "shuttle-third-person"); a.op("view", "first");
        film(b, c.add(14, 6, 18), c.add(-4, 0, -4), "shuttle-overview-a");
        film(b, c.add(-14, 6, -18), c.add(4, 0, 6), "shuttle-overview-b");
        film(b, c.add(0, 2, 6), new Vec3(0, 80, -40), "shuttle-window");
        film(b, new Vec3(70, 105, -95), new Vec3(0, 78, -60), "exterior");
    }

    /** Films every distinct interactive fixture inside a box: blocks and entities implementing Interactive, or with block entities. */
    private int fixtures(AABB box, String prefix, int max) {
        Map<String, Vec3> found = t.get(() -> {
            Map<String, Vec3> m = new LinkedHashMap<>();
            for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(box.getMinPosition()), BlockPos.containing(box.getMaxPosition()))) {
                BlockState st = t.level().getBlockState(p);
                if (st.isAir()) continue;
                var id = BuiltInRegistries.BLOCK.getKey(st.getBlock());
                if (id.getNamespace().equals("dontmove") && (st.getBlock() instanceof Interactive || st.getBlock() instanceof EntityBlock)) m.putIfAbsent(id.getPath().replace('/', '_'), Vec3.atCenterOf(p));
            }
            for (Entity e : t.level().getEntities((Entity) null, box, e -> !(e instanceof Player)))
                m.putIfAbsent("entity_" + BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath(), e.getBoundingBox().getCenter());
            return m;
        });
        int n = 0;
        for (var e : found.entrySet()) { if (n++ >= max) break; film(b, t.get(() -> viewpoint(e.getValue(), 3.5)), e.getValue(), prefix + e.getKey()); }
        return found.size();
    }

    private void activities() {
        int n = fixtures(t.get(() -> Services.station.shuttleBounds()).deflate(1), "lobby-", 24);
        if (n == 0) throw new DevMod.Skip("no interactive fixtures in the shuttle yet");
        t.log(n + " distinct lobby fixtures");
    }

    private void hostPanel() throws Exception {
        for (RealClient c : new RealClient[]{a, b}) {
            c.op("key", "key.keyboard.q", "hold", 2); t.ticks(10);
            String screen = c.state("screen");
            if (screen.equals("none")) continue;
            shot(c, "host-panel");
            for (int i = 0; i < 3; i++) { c.op("cursor", .5, .6); c.op("scroll", -3); }
            t.ticks(4); shot(c, "host-panel-scrolled");
            c.op("key", "key.keyboard.escape", "hold", 2); t.ticks(4);
            if (!c.state("screen").equals("none")) c.op("close");
            return;
        }
        throw new DevMod.Skip("Q opened no screen on either client");
    }

    private void round(Set<java.util.UUID> aliens, String tag) throws Exception {
        t.get(() -> { DevRound.need(Services.round, "round"); return 0; });
        t.until(400, "lobby", () -> Services.round.phase() == RoundPhase.LOBBY);
        while (bots.size() < 5) bots.add(t.bot("Bot" + bots.size()));
        t.ticks(20);
        String err = t.get(() -> DevRound.start(t.server, Services.round.host(), aliens));
        t.check(err == null, "start refused: " + err);
        t.until(400, "reveal or active", () -> Services.round.phase() == RoundPhase.REVEAL || Services.round.phase() == RoundPhase.ACTIVE);
        t.ticks(20);
        shot(a, "reveal-" + tag + "-actor"); shot(b, "reveal-" + tag + "-camera");
        t.until(600, "active", () -> Services.round.phase() == RoundPhase.ACTIVE);
        t.ticks(10);
        shot(a, "active-" + tag);
        String want = aliens.contains(a.player.getUUID()) ? "ALIEN" : "CITIZEN";
        t.check(a.state("role").equals(want), "client role " + a.state("role") + ", expected " + want);
        t.check(b.state("fellowAliens").equals("0"), "no fellow aliens in a one-alien round");
    }

    private void rooms(boolean all) {
        b.op("fov", 90);
        film(b, new Vec3(0, 72, 17), new Vec3(0, 66, -10), "room-00-atrium");
        film(b, new Vec3(22, 69, 22), new Vec3(0, 67, 0), "room-00-atrium-b");
        if (all) for (Room r : Room.values()) if (r != Room.ATRIUM) {
            String n = String.format("room-%02d-%s", r.wedge + 1, r.name().toLowerCase());
            film(b, in(r, 33, 0, 67.5), in(r, 48, 0, 65.5), n + "-in");
            film(b, in(r, 52, 8, 68), in(r, 38, -4, 65), n + "-out");
        }
        b.op("fov", 70);
        place(a.player, new Vec3(.5, 64, 12.5), new Vec3(0, 66, 0));
        a.op("settle", 10000); shot(a, "atrium-first-person");
    }

    private void map() throws Exception {
        a.op("key", "key.keyboard.tab", "down"); t.ticks(12);
        shot(a, "tab-map");
        a.op("key", "key.keyboard.tab", "up"); t.ticks(4);
        shot(a, "tab-map-closed");
    }

    private void vents() {
        var v = t.get(() -> Services.station.vents());
        if (v.isEmpty()) throw new DevMod.Skip("station has no vents yet");
        t.check(v.size() == 13, "13 vents, found " + v.size());
        for (int i : new int[]{0, 5}) { var x = v.get(i); film(b, x.exit().add(2.5, 1.6, 2.5), Vec3.atCenterOf(x.grate()), "vent-" + x.room().name().toLowerCase()); }
    }

    private void tasks() throws Exception {
        needRound(RoundPhase.ACTIVE);
        List<String> list = new ArrayList<>();
        for (String l : a.op("state").split("\n")) if (l.startsWith("task=")) list.add(l.substring(5));
        if (list.isEmpty()) throw new DevMod.Skip("client received no task list");
        for (String s : list) {
            String[] f = s.split(",");
            Vec3 at = new Vec3(Double.parseDouble(f[3]), Double.parseDouble(f[4]), Double.parseDouble(f[5]));
            Vec3 eye = t.get(() -> viewpoint(at, 2.2));
            String n = f[0].replaceAll("[^a-z0-9_]", "_");
            film(b, t.get(() -> viewpoint(at, 4.5)), at, "task-" + n);
            place(a.player, new Vec3(eye.x, Math.floor(at.y), eye.z), at);
            t.run(() -> a.player.getInventory().clearContent());
            t.ticks(8); shot(a, "task-" + n + "-prompt");
            a.op("mouse", 1, "hold", 3); t.ticks(10);
            shot(a, "task-" + n + "-use");
            a.op("key", "key.keyboard.space", "hold", 3);
            if (!a.state("screen").equals("none")) a.op("close");
        }
    }

    private void items() throws Exception {
        List<String> ids = t.get(() -> {
            List<String> l = new ArrayList<>();
            for (var id : BuiltInRegistries.ITEM.keySet()) if (id.getNamespace().equals("dontmove") && !Services.items.stack(id.getPath()).isEmpty()) l.add(id.getPath());
            return l;
        });
        if (ids.isEmpty()) throw new DevMod.Skip("item module provides no stacks yet");
        t.log(ids.size() + " items: " + ids);
        place(a.player, new Vec3(.5, 64, 12.5), new Vec3(6, 65, 24)); t.ticks(5);
        for (String id : ids) {
            boolean weapon = id.matches(".*(shotgun|eagle|pistol|taser|knife|crowbar).*");
            t.run(() -> { ItemStack s = Services.items.stack(id); DevRound.give(a.player, 0, s); });
            t.ticks(6);
            shot(a, "item-" + id + "-fp");
            if (!weapon) continue;
            track(b, a.player, 2.4, 1.5, 35); t.ticks(4); shot(b, "item-" + id + "-tp");
            a.op("mouse", 1, "down"); t.ticks(10); shot(a, "item-" + id + "-aim"); shot(b, "item-" + id + "-aim-tp"); a.op("mouse", 1, "up"); t.ticks(4);
            a.op("mouse", 0, "down"); shot(a, "item-" + id + "-fire"); a.op("mouse", 0, "up"); t.ticks(4); shot(b, "item-" + id + "-fire-tp"); t.ticks(20);
        }
        t.run(() -> { a.player.getInventory().clearContent(); a.player.inventoryMenu.broadcastChanges(); });
    }

    /** B collapses by key, slides, recovers with Space where the body landed. Filmed by A. */
    private void ragdoll() throws Exception {
        t.get(() -> { DevRound.need(Services.body, "body"); return 0; });
        place(b.player, new Vec3(.5, 64, 14.5), new Vec3(10, 65, 14)); place(a.player, new Vec3(4.5, 64, 20.5), new Vec3(2, 65, 14)); t.ticks(10);
        track(a, b.player, 4.5, 1.8, 60);
        b.op("key", "key.keyboard.w", "down"); t.ticks(12);
        b.op("key", "key.keyboard.z", "hold", 2); b.op("key", "key.keyboard.w", "up"); t.ticks(6);
        shot(a, "ragdoll-start"); shot(b, "ragdoll-first-person"); t.ticks(30); shot(a, "ragdoll-rest");
        t.check(t.get(() -> Services.body.isRagdolled(b.player.getUUID())), "Z starts a ragdoll");
        Vec3 pelvis = t.get(() -> Services.body.pelvis(b.player.getUUID()));
        b.op("key", "key.keyboard.space", "hold", 2); t.ticks(8); shot(a, "ragdoll-recovering");
        t.until(100, "recovery", () -> !Services.body.isRagdolled(b.player.getUUID()));
        t.ticks(25); shot(a, "ragdoll-recovered");
        double err = t.get(() -> Math.hypot(b.player.getX() - pelvis.x, b.player.getZ() - pelvis.z));
        t.log(String.format("recovery error %.3f blocks", err));
        t.near(err, 0, .6, "recovered where the body landed");
    }

    private void morph() throws Exception {
        needRound(RoundPhase.ACTIVE);
        t.get(() -> { DevRound.need(Services.alien, "alien"); return 0; });
        t.until(1300, "transformation unlock", () -> Services.round.activeTicks() >= 1205);
        place(a.player, new Vec3(.5, 64, 12.5), new Vec3(8, 65, 14)); t.ticks(5);
        track(b, a.player, 5.2, 1.5, 40); t.ticks(4);
        rate(4);
        a.op("key", "key.keyboard.v", "hold", 1);
        t.until(20, "morph accepted", () -> Services.alien.isTransformed(a.player.getUUID()));
        // one picture per stage: hunch, spine and shoulders, claws, skull, tail
        int[] at = {3, 9, 15, 21, 27}; int[] age = {0};
        for (int i = 0; i < 5; i++) { while (age[0] < at[i]) { t.ticks(1); age[0]++; } long k = t.get(() -> (long) t.server.getTickCount()); shot(b, "morph-" + (i + 1)); age[0] += (int) (t.get(() -> (long) t.server.getTickCount()) - k); }
        rate(20);
        t.until(120, "creature form", () -> Services.alien.isCreature(a.player.getUUID()));
        t.ticks(10); shot(b, "creature-front"); track(b, a.player, 5.5, 2.2, 200); t.ticks(4); shot(b, "creature-back");
        track(b, a.player, 6, 1.4, 95); a.op("key", "key.keyboard.w", "hold", 14); shot(b, "creature-side");
        rate(5);
        a.op("mouse", 0, "hold", 1); t.ticks(3); shot(b, "creature-claw"); t.ticks(12);
        a.op("key", "key.keyboard.r", "hold", 1); t.ticks(9); shot(b, "creature-tail"); t.ticks(12);
        rate(20);
    }

    /** Slows server and clients together, so a software renderer still gets several frames per tick of a short action. */
    private void rate(float tps) { t.run(() -> t.server.tickRateManager().setTickRate(tps)); }

    private void needCreature() { if (!t.get(() -> Services.alien.isCreature(a.player.getUUID()))) throw new DevMod.Skip("actor is not a creature"); }

    private void creatureView() throws Exception {
        needCreature();
        Bot v = bots.get(0);
        place(a.player, new Vec3(.5, 64, 12.5), new Vec3(12, 65, 12)); t.run(() -> DevRound.tp(v.player, 10.5, 64, 12.5, 90, 0)); t.ticks(30);
        shot(a, "creature-fp-silent");
        t.run(() -> Services.noise.player(v.player, NoiseKind.SPRINT, 1)); t.ticks(4);
        shot(a, "creature-fp-pulse");
        a.op("key", "key.keyboard.f", "hold", 2); t.ticks(10); shot(a, "creature-fp-listen");
        t.ticks(110);
    }

    private void crawl() throws Exception {
        needCreature();
        ServerPlayer p = a.player;
        // a wall in a real room that leads all the way up to a ceiling
        AlienTests.Climb way = t.get(() -> {
            Vec3 back = p.position(); float yaw = p.getYRot(), pitch = p.getXRot();
            AlienTests.Climb best = null;
            for (Room room : new Room[]{Room.LOUNGE, Room.CAFETERIA, Room.COMMAND, Room.CARGO, Room.HYDROPONICS}) for (double o = -12; o <= 12; o += 1) {
                AlienTests.Climb c = AlienTests.climb(p, room, o);
                if (c.end().equals("ceiling") && c.height() > 4 && (best == null || c.height() > best.height())) best = c;
            }
            p.setPos(back); p.setYRot(yaw); p.setXRot(pitch); p.refreshDimensions();
            return best;
        });
        t.check(way != null, "a climbable wall exists");
        Vec3 from = way.from(), wall = from.add(way.dir().scale(3)).add(0, 2.5, 0), in = from.subtract(way.dir().scale(4.5));
        place(p, from, wall); t.ticks(12);
        b.op("hud", "off"); b.op("cam", in.x, in.y + 1.8, in.z, wall.x, wall.y + 1.5, wall.z); b.op("settle", 8000);
        a.op("key", "key.keyboard.w", "down"); t.ticks(8); a.op("key", "key.keyboard.space", "hold", 2);
        t.until(30, "attached with Space", () -> com.dontmove.alien.AlienServer.INSTANCE.attachedTo(p.getUUID()) != null);
        t.until(60, "climbing", () -> p.getY() > from.y + 2.2);
        a.op("key", "key.keyboard.w", "up"); t.ticks(12);
        shot(b, "crawl-wall"); shot(a, "crawl-wall-fp");
        a.op("key", "key.keyboard.w", "down");
        t.until(160, "on the ceiling", () -> { Vec3 n = com.dontmove.alien.AlienServer.INSTANCE.attachedTo(p.getUUID()); return n != null && n.y < -.5; });
        t.ticks(10); a.op("key", "key.keyboard.w", "up"); t.ticks(12);
        Vec3 up = t.get(p::position), eye = up.subtract(way.dir().scale(4)).add(0, -2.6, 0);
        b.op("cam", eye.x, eye.y, eye.z, up.x, up.y + .6, up.z); b.op("settle", 6000);
        shot(b, "crawl-ceiling"); shot(a, "crawl-ceiling-fp");
        a.op("key", "key.keyboard.space", "hold", 2);
        t.until(30, "let go", () -> com.dontmove.alien.AlienServer.INSTANCE.attachedTo(p.getUUID()) == null); t.ticks(30);
    }

    /** A grabs B, carries, throws; B recovers at the landing point. */
    private void grab() throws Exception {
        needCreature();
        place(a.player, new Vec3(.5, 64, 12.5), new Vec3(6, 65, 12.5)); place(b.player, new Vec3(2.6, 64, 12.5), new Vec3(.5, 65.6, 12.5)); t.ticks(16);
        t.check(t.get(() -> a.player.distanceTo(b.player)) < 3, "actor and victim stand together");
        a.op("mouse", 1, "hold", 3);
        t.until(40, "captured", () -> Services.alien.isCaptured(b.player.getUUID()));
        shot(b, "grab-victim-fp"); track(b, a.player, 4.5, 1.6, 70); t.ticks(4); shot(b, "grab-third-person"); shot(a, "grab-alien-fp");
        a.op("mouse", 0, "hold", 3); t.ticks(4); shot(b, "throw-release"); track(b, b.player, 5, 2, 60); t.ticks(8); shot(b, "throw-flight");
        t.ticks(50); shot(b, "throw-rest");
        b.op("key", "key.keyboard.space", "hold", 2);
        t.until(160, "victim recovery", () -> !Services.body.isRagdolled(b.player.getUUID()));
        t.ticks(20); shot(b, "throw-recovered");
    }

    private void revert() throws Exception {
        needCreature();
        track(b, a.player, 4.5, 1.6, 40);
        t.run(() -> Services.alien.forceRevert(a.player)); t.ticks(12); shot(b, "revert-mid");
        t.until(120, "human form", () -> !Services.alien.isTransformed(a.player.getUUID()));
        t.ticks(5); shot(b, "revert-done");
    }

    private void corpse() throws Exception {
        needRound(RoundPhase.ACTIVE);
        Bot v = bots.get(1);
        t.run(() -> DevRound.tp(v.player, 4.5, 64, 14.5, 0, 0)); t.ticks(5);
        t.check(t.get(() -> DevRound.kill(v.player, a.player.getUUID())), "dev hit landed");
        t.ticks(8); film(b, new Vec3(7, 66.5, 17), new Vec3(4.5, 64.2, 14.5), "corpse");
    }

    private void ghost() throws Exception {
        needRound(RoundPhase.ACTIVE);
        place(b.player, new Vec3(.5, 64, 16.5), new Vec3(4.5, 65, 14.5));
        t.check(t.get(() -> DevRound.kill(b.player, a.player.getUUID())), "dev hit landed");
        t.ticks(20); shot(b, "ghost-first-person"); b.op("view", "back"); t.ticks(4); shot(b, "ghost-self"); shot(a, "ghost-hidden-from-living");
        t.check(b.state("ghost").equals("true"), "client knows it is a ghost");
    }

    private void results(Role loser, String tag) throws Exception {
        needRound(RoundPhase.ACTIVE);
        t.run(() -> DevRound.killRole(t.server, loser, null));
        t.until(40, "results", () -> Services.round.phase() == RoundPhase.RESULTS);
        t.ticks(25); shot(a, "results-" + tag + "-lineup"); shot(b, "results-" + tag + "-lineup-b");
        t.ticks(70); shot(a, "results-" + tag + "-stats"); t.ticks(65); shot(a, "results-" + tag + "-awards");
        t.until(400, "lobby", () -> Services.round.phase() == RoundPhase.LOBBY);
        t.ticks(30); shot(a, "lobby-after-" + tag);
    }

    private void performance() throws Exception {
        for (Room r : new Room[]{Room.ATRIUM, Room.REACTOR}) {
            Vec3 eye = r == Room.ATRIUM ? new Vec3(0, 67, 17) : in(r, 33, 0, 67), at = r == Room.ATRIUM ? new Vec3(0, 66, 0) : in(r, 48, 0, 65);
            for (RealClient c : new RealClient[]{a, b}) { c.op("hud", "off"); c.op("cam", eye.x, eye.y, eye.z, at.x, at.y, at.z); c.op("settle", 8000); }
            for (RealClient c : new RealClient[]{a, b}) c.op("perf", "start");
            t.ticks(120);
            for (RealClient c : new RealClient[]{a, b}) t.log("PERF " + r + " " + c.player.getScoreboardName() + " " + c.op("perf", "stop"));
        }
        long[] ns = t.server.getTickTimesNanos().clone(); java.util.Arrays.sort(ns);
        t.log(String.format("PERF server tick p50=%.2f ms p95=%.2f ms max=%.2f ms", ns[ns.length / 2] / 1e6, ns[(int) (ns.length * .95)] / 1e6, ns[ns.length - 1] / 1e6));
    }
}

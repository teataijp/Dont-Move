package com.dontmove.dev;

import com.dontmove.DontMove;
import com.dontmove.api.Services;
import com.dontmove.core.NoiseKind;
import com.dontmove.core.Room;
import com.dontmove.core.RoundPhase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The scripted camera tour for two real clients. "Actor" plays, "Camera" films. Split into parts that run as separate jobs:
 * tour/lobby, tour/tasks, tour/items, tour/fight, plus tour/quick as a short check. Every step is independent: a failure is logged and the tour goes on, an inert module is a SKIP.
 * Screenshots land in each client's screenshots folder.
 */
public final class Tour {
    interface Body { void run() throws Exception; }
    final TestCtx t;
    private final List<String> failed = new ArrayList<>();
    RealClient a, b;
    final List<Bot> bots = new ArrayList<>();
    private int ok, skipped;

    private Tour(TestCtx t) { this.t = t; }

    public static void register() {
        for (String part : new String[]{"lobby", "tasks", "items", "fight", "vents", "ship", "prime", "nova", "sound", "quick"}) DevMod.addManual("tour/" + part, t -> new Tour(t).run(part));
    }

    void step(String name, Body body) throws InterruptedException {
        long t0 = System.nanoTime();
        try { body.run(); ok++; t.log("STEP OK " + name + " " + (System.nanoTime() - t0) / 1_000_000 + " ms"); }
        catch (DevMod.Skip s) { skipped++; t.log("STEP SKIP " + name + ": " + s.getMessage()); }
        catch (InterruptedException e) { throw e; }
        catch (Throwable e) { failed.add(name); t.log("STEP FAIL " + name + ": " + e); DontMove.LOG.error("tour step {}", name, e); }
        pace(20);
        for (RealClient c : new RealClient[]{a, b}) if (c != null) try { c.op("cam", "off"); c.op("view", "first"); c.op("hud", "on"); } catch (Throwable e) { t.log("client lost: " + e.getMessage()); }
    }

    private void run(String part) throws Exception {
        long end = System.nanoTime() + 420_000_000_000L;
        while ((a = client("Actor")) == null | (b = client("Camera")) == null) {
            if (System.nanoTime() > end) throw new AssertionError("real clients did not join: actor=" + (a != null) + " camera=" + (b != null));
            Thread.sleep(500);
        }
        t.log("both clients joined, renderer " + a.state("renderer"));
        Set<java.util.UUID> actor = Set.of(a.player.getUUID()), camera = Set.of(b.player.getUUID());
        try {
            step("arrival", () -> t.check(t.get(() -> Services.station.shuttleBounds().contains(a.player.position()) && Services.station.shuttleBounds().contains(b.player.position())), "joining players start inside the shuttle"));
            if (!part.equals("nova") && !part.equals("lobby")) step("first map", () -> { StationTests.use(t, com.dontmove.core.Layout.WHEEL); a.op("settle", 40000); b.op("settle", 40000); }); // these parts walk fixed ways on it
            switch (part) {
                case "lobby" -> { step("shuttle", this::shuttle); step("host-panel", this::hostPanel); new TourLobby(this).run(); }
                case "tasks" -> { step("round", () -> round(camera, "citizen", false)); new TourTasks(this).run(); }
                case "items" -> {
                    step("round", () -> round(camera, "citizen", false));
                    step("rooms", () -> rooms(true)); step("map", this::map); step("vents", this::vents); step("items", this::items);
                    step("performance", this::performance);
                    new TourFight(this).latency();
                }
                case "nova" -> new TourNova(this).run();
                case "sound" -> { step("round-alien", () -> round(actor, "alien", false)); new TourSound(this).run(); }
                case "vents" -> { TourFight f = new TourFight(this); step("round-alien", () -> round(actor, "alien", true)); step("vent-human", () -> f.vent("human")); step("morph", this::morph); f.creature(); }
                case "fight" -> {
                    TourFight f = new TourFight(this);
                    step("round-alien", () -> round(actor, "alien", true));
                    f.human();
                    step("steady", f::steady); step("morph", this::morph); step("creature-view", this::creatureView); step("surface-crawl", this::crawl); step("grab-throw", this::grab);
                    f.creature();
                    step("revert", this::revert);
                    f.death();
                    f.endings(() -> round(camera, "citizen", true));
                }
                default -> { step("shuttle", this::shuttle); step("host-panel", this::hostPanel); step("round-alien", () -> round(actor, "alien", true)); step("rooms", () -> rooms(false)); step("map", this::map); step("performance", this::performance); }
            }
            step("gl-errors", () -> { for (RealClient c : new RealClient[]{a, b}) { String g = c.state("glErrors"); t.log(c.player.getScoreboardName() + " glErrors=" + g + " heapMb=" + c.state("heapMb")); t.check(g.equals("{}"), "OpenGL errors: " + g); } });
        } finally {
            for (RealClient c : new RealClient[]{a, b}) c.quit();
            Thread.sleep(4000);
        }
        t.log("TOUR ok=" + ok + " skipped=" + skipped + " failed=" + failed);
        t.check(failed.isEmpty(), "tour steps failed: " + failed);
    }

    private RealClient client(String name) {
        for (RealClient c : DevNet.CLIENTS.values()) if (c.player.getScoreboardName().equals(name)) return c;
        return null;
    }

    // ---- filming helpers

    void film(RealClient c, Vec3 eye, Vec3 target, String shot) {
        c.op("hud", "off");
        c.op("cam", eye.x, eye.y, eye.z, target.x, target.y, target.z);
        String s = c.op("settle", 12000);
        t.log("shot " + shot + " " + c.op("shot", shot) + (s.startsWith("ok") ? "" : " (world still loading)"));
    }

    void track(RealClient c, Entity e, double dist, double height, double side) { c.op("hud", "off"); c.op("track", e.getId(), dist, height, side); }
    void shot(RealClient c, String name) { t.log("shot " + name + " " + c.op("shot", name)); }

    /** Slow motion: software rendering manages about three pictures a second, so fast things are played slower. 20 is normal. */
    void pace(double ticksPerSecond) { t.run(() -> t.server.tickRateManager().setTickRate((float) ticksPerSecond)); }

    /** One picture on both clients at the same moment. */
    void both(String nameA, String nameB) { var x = a.go("shot", nameA); var y = b.go("shot", nameB); t.log("shot " + nameA + " " + x.done()); t.log("shot " + nameB + " " + y.done()); }

    /** True when nothing solid is between two points. Server thread. */
    boolean clear(Vec3 from, Vec3 to) {
        return t.level().getBlockState(BlockPos.containing(from)).isAir() && t.level().clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, a.player)).getLocation().distanceTo(to) < .6;
    }

    /** Moves a wanted camera position aside until it stands in the open and sees some distance toward the target. */
    private Vec3 inOpen(Vec3 eye, Vec3 target) {
        Vec3 best = eye; double score = -1;
        for (double back : new double[]{0, 1.5, 3, 5}) for (double side : new double[]{0, 1.5, -1.5, 3, -3, 5, -5}) for (double up : new double[]{0, 1, -1}) {
            Vec3 f = target.subtract(eye).multiply(1, 0, 1).normalize(), e = eye.add(f.scale(back)).add(-f.z * side, up, f.x * side);
            boolean free = true;
            for (int i = 0; i < 8 && free; i++) free = t.level().getBlockState(BlockPos.containing(e.add(i % 2 * .8 - .4, i / 2 % 2 * .6 - .3, i / 4 * .8 - .4))).isAir();
            if (!free) continue;
            double see = 0;
            for (double turn : new double[]{-.35, 0, .35}) {
                Vec3 d = target.subtract(e).yRot((float) turn), to = e.add(d);
                see += Math.min(12, t.level().clip(new ClipContext(e, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, a.player)).getLocation().distanceTo(e));
            }
            double v = see - (Math.abs(side) + back + Math.abs(up)) * .6;
            if (v > score) { score = v; best = e; }
        }
        return best;
    }

    /** An open-air viewpoint around a target with a clear line to it. Server thread. */
    Vec3 viewpoint(Vec3 target, double dist) {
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

    void place(ServerPlayer p, Vec3 pos, Vec3 lookAt) {
        t.run(() -> {
            Vec3 v = lookAt.subtract(pos.add(0, 1.62, 0));
            DevRound.tp(p, pos.x, pos.y, pos.z, (float) Math.toDegrees(Math.atan2(-v.x, v.z)), (float) -Math.toDegrees(Math.atan2(v.y, Math.hypot(v.x, v.z))));
        });
    }

    static Vec3 in(Room r, double radius, double deg, double y) { return new Vec3(Wheel.x(r, radius, deg) + .5, y, Wheel.z(r, radius, deg) + .5); }

    void needRound(RoundPhase p) { if (t.get(() -> Services.round.phase()) != p) throw new DevMod.Skip("round is not " + p); }

    // ---- steps

    private void shuttle() throws Exception {
        Vec3 c = new Vec3(0, 91.5, -125);
        a.op("settle", 20000); b.op("settle", 20000);
        shot(a, "shuttle-first-person");
        a.op("view", "back"); a.op("settle", 8000); shot(a, "shuttle-third-person"); a.op("view", "first");
        film(b, c.add(14, 6, 18), c.add(-4, 0, -4), "shuttle-overview-a");
        film(b, c.add(-14, 6, -18), c.add(4, 0, 6), "shuttle-overview-b");
        film(b, c.add(0, 2, 6), new Vec3(0, 80, -40), "shuttle-window");
        film(b, new Vec3(70, 105, -95), new Vec3(0, 78, -60), "exterior");
    }

    private void hostPanel() throws Exception {
        java.util.UUID host = t.get(() -> Services.round.host());
        RealClient h = b.player.getUUID().equals(host) ? b : a, other = h == a ? b : a;
        t.check(h.player.getUUID().equals(host), "one of the clients is the host");
        while (bots.size() < 3) bots.add(t.bot("Bot" + bots.size()));
        t.ticks(10);
        h.op("key", "key.keyboard.c", "hold", 2); t.ticks(12);
        t.check(h.state("screen").endsWith(".HostScreen"), "C opens the host panel, but the screen is " + h.state("screen"));
        shot(h, "host-panel");
        for (int i = 0; i < 6; i++) { h.op("cursor", .5, .6); h.op("scroll", -2); if (i == 2) { t.ticks(3); shot(h, "host-panel-middle"); } }
        t.ticks(3); shot(h, "host-panel-end");
        h.op("key", "key.keyboard.escape", "hold", 2); t.ticks(6);
        t.check(h.state("screen").equals("none"), "Escape closes the host panel, but " + h.state("screen") + " stays");
        other.op("key", "key.keyboard.c", "hold", 2); t.ticks(12); shot(other, "host-panel-as-guest");
        if (!other.state("screen").equals("none")) other.op("close");
    }

    void round(Set<java.util.UUID> aliens, String tag, boolean reveal) throws Exception {
        t.until(400, "lobby", () -> Services.round.phase() == RoundPhase.LOBBY);
        while (bots.size() < 5) bots.add(t.bot("Bot" + bots.size()));
        t.ticks(20);
        String err = t.get(() -> DevRound.start(t.server, Services.round.host(), aliens));
        t.check(err == null, "start refused: " + err);
        t.until(400, "reveal", () -> Services.round.phase() == RoundPhase.REVEAL);
        t.ticks(24);
        if (reveal) both("reveal-" + tag + "-actor", "reveal-" + tag + "-camera");
        t.until(600, "active", () -> Services.round.phase() == RoundPhase.ACTIVE);
        if (reveal) both("control-" + tag + "-actor", "control-" + tag + "-camera"); // exactly what people see when the reveal ends
        a.op("settle", 40000); b.op("settle", 40000);
        for (RealClient c : new RealClient[]{a, b}) t.log("DECK " + c.player.getScoreboardName() + " " + c.state("deck"));
        shot(a, "active-" + tag);
        String want = aliens.contains(a.player.getUUID()) ? "ALIEN" : "CITIZEN";
        t.check(a.state("role").equals(want), "client role " + a.state("role") + ", expected " + want);
        t.check(b.state("fellowAliens").equals("0"), "no fellow aliens in a one-alien round");
    }

    private void rooms(boolean all) {
        b.op("fov", 90);
        film(b, new Vec3(0, 72, 17), new Vec3(0, 66, -10), "room-00-atrium");
        { Vec3 mid = new Vec3(0, 68, 0); film(b, t.get(() -> inOpen(new Vec3(-17, 72, 5), mid)), mid, "room-00-atrium-b"); }
        if (all) for (Room r : Room.values()) if (r != Room.ATRIUM) {
            String n = String.format("room-%02d-%s", r.ordinal(), r.name().toLowerCase());
            Vec3 out = in(r, 48, 0, 65.5), back = in(r, 38, -4, 65);
            film(b, t.get(() -> inOpen(in(r, 33, 0, 67.5), out)), out, n + "-in");
            film(b, t.get(() -> inOpen(in(r, 51, 8, 68), back)), back, n + "-out");
        }
        b.op("fov", 70);
        place(a.player, new Vec3(.5, 64, 12.5), new Vec3(0, 66, 0));
        a.op("settle", 10000); shot(a, "atrium-first-person");
    }

    private void map() throws Exception {
        a.op("key", "key.keyboard.tab", "down"); t.ticks(12);
        shot(a, "tab-map");
        float yaw = t.get(() -> a.player.getYRot()), pitch = t.get(() -> a.player.getXRot());
        for (int s = 1; s <= 6; s++) { a.op("look", yaw + s * 15, pitch); t.ticks(2); } t.ticks(12); shot(a, "tab-map-turned-right");
        for (int s = 5; s >= -6; s--) { a.op("look", yaw + s * 15, pitch + 20); t.ticks(2); } t.ticks(12); shot(a, "tab-map-turned-left");
        a.op("key", "key.keyboard.tab", "up"); t.ticks(4);
        shot(a, "tab-map-closed");
    }

    private void vents() {
        var v = t.get(() -> Services.station.vents());
        if (v.isEmpty()) throw new DevMod.Skip("station has no vents yet");
        t.check(v.size() >= 13, "13 vents, found " + v.size());
        for (int i : new int[]{0, 5}) { var x = v.get(i); film(b, x.exit().add(2.5, 1.6, 2.5), Vec3.atCenterOf(x.grate()), "vent-" + x.room().name().toLowerCase()); }
    }

    private void items() throws Exception {
        List<String> ids = t.get(() -> {
            List<String> l = new ArrayList<>();
            for (var id : BuiltInRegistries.ITEM.keySet()) if (id.getNamespace().equals("dontmove") && !Services.items.stack(id.getPath()).isEmpty()) l.add(id.getPath());
            return l;
        });
        if (ids.isEmpty()) throw new DevMod.Skip("item module provides no stacks yet");
        t.log(ids.size() + " items: " + ids);
        place(a.player, new Vec3(.5, 64, 12.5), new Vec3(6, 65.4, 24)); t.ticks(5); a.op("settle", 12000);
        for (String id : ids) {
            boolean weapon = id.matches(".*(shotgun|eagle|pistol|taser|knife|crowbar).*");
            t.run(() -> { ItemStack s = Services.items.stack(id); DevRound.give(a.player, 0, s); });
            t.ticks(6);
            shot(a, "item-" + id + "-fp");
            if (!weapon) continue;
            track(b, a.player, 2.4, 1.5, 35); t.ticks(4); shot(b, "item-" + id + "-tp");
            a.op("mouse", 1, "down"); t.ticks(10); both("item-" + id + "-aim", "item-" + id + "-aim-tp");
            pace(4);
            var x = a.go("burst", "item-" + id + "-use", "0,1,2,3,5,8"); var y = b.go("burst", "item-" + id + "-use-tp", "0,1,2,3,5,8");
            a.op("mouse", 0, "hold", 2); x.done(); y.done();
            pace(20); a.op("mouse", 1, "up"); t.ticks(24);
        }
        t.run(() -> { a.player.getInventory().clearContent(); a.player.inventoryMenu.broadcastChanges(); });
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

    void needCreature() { if (!t.get(() -> Services.alien.isCreature(a.player.getUUID()))) throw new DevMod.Skip("actor is not a creature"); }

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
        try {
            for (int i = 0; ; i++) {
                Vec3 n = t.get(() -> com.dontmove.alien.AlienServer.INSTANCE.attachedTo(p.getUUID())); if (n != null && n.y < -.5) break;
                if (i % 5 == 0) t.log("climb " + i * 4 + " at " + t.get(p::position) + " on " + n + " yaw " + p.getYRot() + " pitch " + p.getXRot() + " way " + way);
                t.check(i < 60, "never reached the ceiling"); t.ticks(4);
            }
        } catch (AssertionError e) { a.op("key", "key.keyboard.w", "up"); throw e; }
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
        // the longest open lane from here, so the flight is a flight
        float lane = t.get(() -> {
            float best = -90; double far = 0;
            for (int d = -180; d < 180; d += 10) {
                double r = Math.toRadians(d); Vec3 dir = new Vec3(-Math.sin(r), 0, Math.cos(r)), from = a.player.position().add(0, .45, 0);
                var box = new net.minecraft.world.phys.AABB(from.x - .3, from.y, from.z - .3, from.x + .3, from.y + 1.8, from.z + .3);
                double free = Entity.collideBoundingBox(a.player, dir.scale(14), box, t.level(), List.of()).horizontalDistance();
                // a sweep slides along walls; only straight progress counts
                Vec3 end = Entity.collideBoundingBox(a.player, dir.scale(free), box, t.level(), List.of());
                double straight = end.x * dir.x + end.z * dir.z;
                if (straight > far) { far = straight; best = d; }
            }
            return best;
        });
        a.op("mouse", 1, "hold", 3);
        t.until(40, "captured", () -> Services.alien.isCaptured(b.player.getUUID()));
        // the captive is free after six seconds: from here on time runs slowly, and nothing waits longer than it must
        pace(5);
        t.ticks(7); shot(b, "grab-victim-fp"); track(b, a.player, 4.5, 1.6, 70); t.ticks(1); both("grab-alien-fp", "grab-third-person");
        a.op("look", lane, -14); t.ticks(3);
        t.check(t.get(() -> Services.alien.isCaptured(b.player.getUUID())), "still held when the throw starts");
        a.op("mouse", 0, "hold", 1);
        t.until(20, "thrown", () -> Services.body.isRagdolled(b.player.getUUID()));
        Vec3 off = t.get(b.player::position);
        shot(b, "throw-release"); track(b, b.player, 5, 2, 60); t.ticks(3); shot(b, "throw-flight"); t.ticks(3); shot(b, "throw-flight-2");
        pace(20);
        Vec3[] was = {off}; int[] calm = {0};
        t.until(200, "body at rest", () -> { Vec3 p = Services.body.pelvis(b.player.getUUID()); if (p == null) return true; calm[0] = p.distanceTo(was[0]) < .01 ? calm[0] + 1 : 0; was[0] = p; return calm[0] >= 8; });
        Vec3 rest = t.get(() -> Services.body.pelvis(b.player.getUUID()));
        t.check(rest != null, "the body waits for Space");
        double flew = Math.hypot(rest.x - off.x, rest.z - off.z);
        t.log(String.format("throw: lane %.0f, flew %.2f blocks", lane, flew));
        shot(b, "throw-rest");
        t.check(flew > 3, "a real throw, flew " + flew);
        b.op("key", "key.keyboard.space", "hold", 2);
        t.until(160, "victim recovery", () -> !Services.body.isRagdolled(b.player.getUUID()));
        Vec3 up = t.get(b.player::position);
        double error = Math.hypot(up.x - rest.x, up.z - rest.z);
        t.log(String.format("recovery error %.3f blocks", error));
        t.ticks(20); shot(b, "throw-recovered");
        t.check(error < .75 && Math.abs(up.y - rest.y) < 1.2, "stands where the body lay: off by " + error);
    }

    private void revert() throws Exception {
        needCreature();
        track(b, a.player, 4.5, 1.6, 40);
        t.run(() -> Services.alien.forceRevert(a.player)); t.ticks(12); shot(b, "revert-mid");
        t.until(120, "human form", () -> !Services.alien.isTransformed(a.player.getUUID()));
        t.ticks(5); shot(b, "revert-done");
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

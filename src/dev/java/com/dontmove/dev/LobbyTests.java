package com.dontmove.dev;

import com.dontmove.api.*;
import com.dontmove.core.RagdollCause;
import com.dontmove.core.RoundPhase;
import com.dontmove.lobby.*;
import com.dontmove.lobby.sim.RangeSim;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** Shuttle layout, every activity end to end through real payloads and interactions, and the separation from rounds. */
public final class LobbyTests {
    private static final LobbyItem.Kind BASKET = LobbyItem.Kind.BASKETBALL, BOWL = LobbyItem.Kind.BOWLING_BALL, GUN = LobbyItem.Kind.PRACTICE_GUN;

    // ---------------------------------------------------------------- helpers
    private static void put(TestCtx t, Bot b, double x, double y, double z) throws InterruptedException {
        t.run(() -> { b.player.teleportTo(t.level(), x, y, z, 0, 0); b.player.setOldPosAndRot(); t.level().getChunkSource().move(b.player); });
        t.ticks(2);
    }
    private static <T extends Machine> T m(TestCtx t, Class<T> c) { T m = t.get(() -> Shuttle.machine(t.level(), c)); t.check(m != null, c.getSimpleName() + " placed and loaded"); return m; }
    private static List<Shuttle.Spot> spots(Machine.Kind k) { return Shuttle.spots().stream().filter(s -> s.kind() == k).toList(); }
    private static Machine at(TestCtx t, Shuttle.Spot s) { return ((MachineEntity) t.level().getBlockEntity(s.pos())).machine(); }
    private static boolean click(TestCtx t, Bot b, BlockPos p) {
        return t.get(() -> t.level().getBlockState(p).getBlock() instanceof Interactive i && i.interact(b.player, b.player.getMainHandItem(), new BlockHitResult(Vec3.atCenterOf(p), Direction.UP, p, false)));
    }
    private static boolean take(TestCtx t, Bot b, LobbyBall ball) { return t.get(() -> ball.interact(b.player, b.player.getMainHandItem(), new EntityHitResult(ball))); }
    private static LobbyItem.Kind held(TestCtx t, Bot b) { return t.get(() -> LobbyItem.kind(b.player.getMainHandItem())); }
    private static List<LobbyBall> balls(TestCtx t, LobbyItem.Kind k) { return t.get(() -> Lobby.balls(t.level(), k)); }
    private static void gear(TestCtx t, Bot b, boolean drop, int ticks) { t.run(() -> b.send(new LobbyNet.Gear(drop, ticks))); }
    private static void act(TestCtx t, Bot b, Machine m, int code, int arg) { t.run(() -> b.send(new LobbyNet.Act(m.pos(), code, arg))); }
    /** Closes and reopens so that every fixture starts from the same place. */
    private static Bot fresh(TestCtx t, String name) throws InterruptedException {
        Bot b = t.bot(name);
        put(t, b, .5, 90, -116.5);
        t.ticks(10);
        t.run(() -> { Services.lobby.close(t.level()); Services.lobby.open(t.level()); });
        for (int i = 0; i < 60 && balls(t, null).size() != 6; i++) t.ticks(5);
        t.check(balls(t, null).size() == 6, "stocked: " + balls(t, null).size() + " ticking " + t.get(() -> Shuttle.homes(BASKET).stream().map(h -> t.level().isPositionEntityTicking(BlockPos.containing(h))).toList()) + b.player.position());
        return b;
    }
    /** A ball flying from a point with a velocity. */
    private static LobbyBall shot(TestCtx t, LobbyItem.Kind k, Vec3 centre, Vec3 vel) {
        return t.get(() -> { LobbyBall b = new LobbyBall(k == BASKET ? LobbyContent.BASKETBALL.get() : LobbyContent.BOWLING_BALL.get(), t.level(), k); b.setPos(centre.x, centre.y - b.radius, centre.z); b.setOldPosAndRot(); b.velocity(vel); t.level().addFreshEntity(b); return b; });
    }

    public static void register() {
        DevMod.add("lobby/layout", t -> {
            fresh(t, "Ada"); t.ticks(40);
            t.run(() -> {
                ServerLevel l = t.level();
                List<StationService.Anchor> a = LobbyModule.lobbyAnchors(), all = new ArrayList<>(a);
                t.check(a.size() >= 12, "at least 12 anchors");
                for (int i = 0; i < a.size(); i++) for (int j = 0; j < i; j++) t.check(a.get(i).pos().distanceTo(a.get(j).pos()) > 1.2, "anchors separated " + i + "," + j);
                for (int i = 0; i < 12; i++) { double r = Math.PI * i / 6; all.add(new StationService.Anchor("ring" + i, com.dontmove.core.Room.ATRIUM, new Vec3(Math.sin(r) * 5 + .5, 90, -125 - Math.cos(r) * 5 + .5), 0)); }
                if (Services.station.lobbyAnchors() != null) all.addAll(Services.station.lobbyAnchors());
                Set<BlockPos> walk = walkable(l, BlockPos.containing(a.get(0).pos()));
                for (var x : all) {
                    t.check(l.noCollision(null, body(x.pos())), x.name() + " is clear");
                    t.check(!l.noCollision(null, body(x.pos().add(0, -.1, 0))), x.name() + " has a floor");
                    t.check(walk.contains(BlockPos.containing(x.pos())), x.name() + " is connected");
                }
                int dark = 0, low = 15; BlockPos worst = null; StringBuilder where = new StringBuilder();
                for (BlockPos p : walk) {
                    t.check(Shuttle.INTERIOR.contains(Vec3.atBottomCenterOf(p)), "nobody can walk out of the hull at " + p.toShortString());
                    int v = l.getBrightness(LightLayer.BLOCK, p); if (v < low) { low = v; worst = p; } if (v < 4) { dark++; if (where.length() < 200) where.append(p.toShortString()).append("; "); }
                }
                t.log(walk.size() + " standing places, darkest " + low + " at " + worst);
                t.check(dark == 0, dark + " places below light 4: " + where);
                for (Shuttle.Spot s : Shuttle.spots()) {
                    t.check(l.getBlockEntity(s.pos()) instanceof MachineEntity, s.kind() + " exists");
                    boolean near = false; for (BlockPos p : walk) near |= p.distSqr(s.pos()) < 3.6 * 3.6;
                    t.check(near || s.kind() == Machine.Kind.LANE || s.kind() == Machine.Kind.RANGE, s.kind() + " can be reached");
                }
                for (LobbyItem.Kind k : new LobbyItem.Kind[]{BASKET, BOWL}) for (Vec3 h : Shuttle.homes(k)) { boolean near = false; for (BlockPos p : walk) near |= Vec3.atBottomCenterOf(p).distanceTo(h) < 2.5; t.check(near, "cradle reachable"); }
                boolean gw = false, ge = false, stage = false, mic = false, booth = false;
                for (BlockPos p : walk) { if (p.getY() == 96) { gw |= p.getX() < -12; ge |= p.getX() > 12; } Vec3 c = Vec3.atBottomCenterOf(p); stage |= Shuttle.STAGE.contains(c); mic |= Shuttle.MIC_BOOTH.contains(c); booth |= Shuttle.MIRROR_ZONE.contains(c); }
                t.check(gw && ge && stage && mic && booth, "both galleries, stage, booth and mirror are reachable");
                int soft = 0; for (BlockPos p : BlockPos.betweenClosed(-22, 84, -150, 22, 112, -100)) { var s = l.getBlockState(p); if (s.isAir()) continue; t.check(BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath().startsWith("shuttle_"), "no graybox left at " + p.toShortString() + " " + s); if (s.getDestroySpeed(l, p) >= 0) soft++; }
                t.check(soft == 0, "nothing aboard can be broken");
                // The whole interior is sealed: every open cell that touches the outside would show up as an escape for a ball.
                Set<BlockPos> air = new HashSet<>(); Deque<BlockPos> q = new ArrayDeque<>(); BlockPos s0 = new BlockPos(0, 96, -118); q.add(s0); air.add(s0);
                while (!q.isEmpty()) { BlockPos p = q.poll(); for (Direction d : Direction.values()) { BlockPos n = p.relative(d); if (!air.contains(n) && l.getBlockState(n).getCollisionShape(l, n).isEmpty()) { t.check(Shuttle.BOUNDS.contains(Vec3.atCenterOf(n)), "hull leak near " + p.toShortString()); air.add(n); q.add(n); } } }
            });
        });

        DevMod.add("lobby/basketball", t -> {
            Bot a = fresh(t, "Ada");
            Hoop h = m(t, Hoop.class); Vec3 rim = Shuttle.RIM;
            for (LobbyItem.Kind k : new LobbyItem.Kind[]{BASKET, BOWL}) for (Vec3 spot : Shuttle.homes(k)) t.run(() -> {
                BlockPos p = BlockPos.containing(spot); Vec3 c = Vec3.atCenterOf(p);
                t.check(t.level().getBlockState(p).is(LobbyContent.BALL_RACK.get()) && Math.hypot(spot.x - c.x, spot.z - c.z) < .12, k + " sits in the middle of its cradle, " + spot);
            });
            t.check(balls(t, BASKET).size() == Shuttle.homes(BASKET).size() && balls(t, BOWL).size() == Shuttle.homes(BOWL).size(), "cradles are stocked");
            LobbyBall b = shot(t, BASKET, rim.add(0, 1.2, 0), Vec3.ZERO); t.ticks(30);
            t.check(h.total() == 1, "dropped through the hoop scores once: " + h.total()); t.run(b::discard);
            b = shot(t, BASKET, rim.add(0, 6, 0), new Vec3(0, -2.4, 0)); t.ticks(40); t.check(h.total() == 2, "a very fast ball scores exactly once: " + h.total()); t.run(b::discard);
            b = shot(t, BASKET, rim.add(0, -1.4, 0), new Vec3(0, .42, 0)); t.ticks(40); t.check(h.total() == 2, "up through the rim and back scores nothing"); t.run(b::discard);
            b = shot(t, BASKET, rim.add(1.1, 1, .2), Vec3.ZERO); t.ticks(30); t.check(h.total() == 2, "beside the hoop scores nothing"); t.run(b::discard);
            // A player can really make a basket: scan sensible aims from the free throw line with full payload flow.
            int made = 0, tries = 0;
            for (int charge = 8; charge <= 11; charge++) for (int pitch = -41; pitch <= -17; pitch += 4) {
                put(t, a, .5, 90, -135.2);
                t.run(() -> { a.player.getInventory().selected = 0; a.player.getInventory().setItem(0, LobbyItem.stack(BASKET)); a.player.setYRot(180); });
                int p = pitch; t.run(() -> a.player.setXRot(p));
                int before = h.total(); gear(t, a, false, charge); t.ticks(5);
                t.check(held(t, a) == null, "ball left the hand"); t.ticks(45);
                if (h.total() > before) { made++; t.log("basket with charge " + charge + "/20 at pitch " + pitch); }
                tries++; t.run(() -> Lobby.balls(t.level(), BASKET).stream().filter(x -> !x.resting()).forEach(LobbyBall::discard));
            }
            t.log(made + " of " + tries + " scanned throws scored"); t.check(made >= 2, "baskets can be made by throwing");
        });

        DevMod.add("lobby/ball-abuse", t -> {
            Bot a = fresh(t, "Ada"); Random r = new Random(3);
            t.run(() -> { a.player.getInventory().clearContent(); });
            List<LobbyBall> all = new ArrayList<>();
            for (int i = 0; i < 40; i++) { double an = r.nextDouble() * 6.28, el = r.nextDouble() * 2.4 - 1.2; all.add(shot(t, i % 3 == 0 ? BOWL : BASKET, new Vec3(r.nextInt(9) - 4, 92 + r.nextInt(5), -112 - r.nextInt(20)), new Vec3(Math.cos(an) * Math.cos(el), Math.sin(el), Math.sin(an) * Math.cos(el)).scale(50))); }
            shot(t, BASKET, new Vec3(0, 93, -114), new Vec3(Double.NaN, 0, 0)); shot(t, BASKET, new Vec3(0, 93, -114), new Vec3(1e300, 1e300, 0));
            for (int i = 0; i < 160; i++) {
                t.run(() -> { for (LobbyBall b : Lobby.balls(t.level(), null)) {
                    t.check(Shuttle.INTERIOR.inflate(.1).contains(b.centre()), "ball tunnelled to " + b.centre()); t.check(b.velocity().length() <= 2.51, "speed bounded " + b.velocity());
                    if (!b.resting()) t.check(t.level().noCollision(b, b.getBoundingBox().deflate(.02)), b.kind + " stuck in a wall at " + b.centre() + " " + t.level().getBlockState(b.blockPosition()));
                } });
                if (i % 20 == 0) for (LobbyBall b : all) { double an = r.nextDouble() * 6.28; t.run(() -> { if (!b.isRemoved()) b.velocity(new Vec3(Math.cos(an) * 9, r.nextDouble() * 3, Math.sin(an) * 9)); }); }
                t.ticks(1);
            }
            t.ticks(30); t.check(balls(t, null).size() == 6, "surplus balls are cleared, stock is exact: " + balls(t, null).size());
            // thrown with the face against a wall: the ball must stay on the player's side
            put(t, a, 18.6, 96, -124.5);
            for (LobbyItem.Kind k : new LobbyItem.Kind[]{BASKET, BOWL}) { t.run(() -> { a.player.getInventory().setItem(0, LobbyItem.stack(k)); a.player.setYRot(-90); a.player.setXRot(0); }); gear(t, a, false, 20); t.ticks(6); for (LobbyBall b : balls(t, k)) t.check(b.centre().x < 19, "ball stays aboard"); }
        });

        DevMod.add("lobby/bowling", t -> {
            Bot a = fresh(t, "Ada"), b = t.bot("Ben"); BowlingLane lane = m(t, BowlingLane.class);
            put(t, b, .5, 90, -116.5);
            LobbyBall ball = balls(t, BOWL).get(0);
            put(t, a, ball.getX() + 1.2, 90, ball.getZ()); t.check(take(t, a, ball), "ball picked up"); t.check(held(t, a) == BOWL, "in hand"); t.check(!take(t, a, balls(t, BOWL).get(0)), "only one ball fits a hand");
            int best = 0;
            for (int frame = 0; frame < 6; frame++) {
                t.until(200, "lane ready", lane::ready);
                int sum = 0;
                for (int roll = 0; roll < 2; roll++) {
                    double x = -14.5 + (frame - 2.5) * .12; put(t, a, x, 90, -121.4);
                    t.run(() -> { a.player.getInventory().setItem(0, LobbyItem.stack(BOWL)); a.player.setYRot(180); a.player.setXRot(4); });
                    gear(t, a, false, 14 + frame);
                    t.until(300, "roll judged", () -> !lane.call().isEmpty()); sum += t.get(lane::lastResult);
                    t.log("frame " + frame + " roll " + roll + ": " + lane.call());
                    if (lane.call().equals("STRIKE!")) break;
                    t.until(100, "next ball", () -> lane.call().isEmpty());
                }
                best = Math.max(best, sum); t.check(sum <= 10, "never more than ten");
            }
            t.check(best >= 7, "a straight ball does well: " + best);
            t.until(300, "rack resets", lane::ready);
            // gutter
            put(t, a, -12.6, 90, -121.4); t.run(() -> { a.player.getInventory().setItem(0, LobbyItem.stack(BOWL)); a.player.setYRot(180); }); gear(t, a, false, 20);
            t.until(400, "gutter judged", () -> !lane.call().isEmpty()); t.check(lane.call().equals("GUTTER") && lane.lastResult() == 0, "gutter ball: " + lane.call());
            t.run(lane::close);
            // a tumbling player counts, a strolling one is a foul
            BodyService real = Services.body; Vec3[] pel = {null};
            try {
                Services.body = new BodyService() { public boolean isRagdolled(UUID id) { return pel[0] != null && id.equals(b.id()); } public Vec3 pelvis(UUID id) { return isRagdolled(id) ? pel[0] : null; } };
                for (double z = -132; z > -141.5; z -= .5) { double zz = z; t.run(() -> pel[0] = new Vec3(-14.4, 90.4, zz)); t.ticks(1); }
                t.until(300, "tumble judged", () -> !lane.call().isEmpty()); t.log("tumble: " + lane.call()); t.check(lane.lastResult() >= 6, "a tumbling player clears pins: " + lane.lastResult()); t.run(() -> pel[0] = null);
            } finally { Services.body = real; }
            t.until(300, "ready", () -> { if (lane.call().isEmpty()) lane.close(); return lane.ready(); });
            put(t, a, -14.5, 90, -134.5); t.run(() -> a.walk = new Vec3(0, 0, -.22)); t.ticks(22); t.run(() -> a.walk = Vec3.ZERO);
            t.until(300, "foul judged", () -> !lane.call().isEmpty()); t.check(lane.call().equals("FOUL") && lane.lastResult() == 0, "walking in is a foul: " + lane.call());
            put(t, a, .5, 90, -116.5); t.until(400, "resets after a foul", lane::ready); t.until(400, "balls are returned", () -> Lobby.balls(t.level(), BOWL).stream().filter(LobbyBall::resting).count() == 3);
        });

        DevMod.add("lobby/pool", t -> {
            Bot a = fresh(t, "Ada"), b = t.bot("Ben"); PoolTable p = m(t, PoolTable.class); BlockPos side = new BlockPos(-14, 96, -138), end = new BlockPos(-15, 96, -141);
            put(t, a, -12.5, 96, -137.5); put(t, b, -12.5, 96, -139.5);
            t.check(!click(t, a, new BlockPos(0, 90, -110)), "plain floor does nothing");
            t.check(click(t, a, side), "any part of the table seats the player"); t.check(p.uses(a.player), "seated"); t.check(!click(t, b, end), "second player has to wait");
            act(t, b, p, Machine.SHOOT, 100); t.ticks(2); t.check(!p.sim().moving(), "only the seated player shoots");
            act(t, a, p, Machine.SHOOT, -5); act(t, a, p, 77, 1 << 30); t.ticks(1); t.check(!p.sim().moving(), "nonsense shots ignored");
            t.run(() -> a.player.setYRot(180.7f)); act(t, a, p, Machine.SHOOT, Integer.MAX_VALUE); t.ticks(2); t.check(p.sim().moving(), "break shot"); act(t, a, p, Machine.SHOOT, 50);
            t.until(400, "balls settle", () -> !p.sim().moving());
            int left = p.sim().remaining(); t.log("break left " + left + " balls, call '" + p.call() + "'");
            Random r = new Random(8); for (int i = 0; i < 30 && p.sim().remaining() > 8; i++) { float y = r.nextFloat() * 360; t.run(() -> a.player.setYRot(y)); act(t, a, p, Machine.SHOOT, 60 + r.nextInt(41)); t.ticks(2); t.until(400, "settle", () -> !p.sim().moving()); t.check(!p.sim().down[0], "cue ball is always back"); }
            t.check(p.sim().remaining() < 15, "balls get pocketed");
            act(t, a, p, Machine.LEAVE, 0); t.ticks(1); t.check(p.user() == null, "Space leaves"); t.check(click(t, b, end), "table is free again");
            put(t, b, .5, 90, -116.5); t.ticks(3); t.check(p.user() == null, "walking off gives up the table");
            put(t, a, -12.5, 96, -137.5); t.run(() -> a.player.setShiftKeyDown(true)); t.check(click(t, a, side), "sneak click racks"); t.run(() -> a.player.setShiftKeyDown(false)); t.check(p.sim().remaining() == 15 && p.user() == null, "fresh rack");
        });

        DevMod.add("lobby/range", t -> {
            Bot a = fresh(t, "Ada"); PracticeRange g = m(t, PracticeRange.class); BlockPos rack = spots(Machine.Kind.RACK).get(0).pos();
            t.run(() -> t.level().players().forEach(p -> p.getInventory().clearContent()));
            put(t, a, 15.5, 90, -119.5); t.check(click(t, a, rack) && held(t, a) == GUN, "rack hands out a gun"); t.run(() -> a.player.getInventory().selected = 1); t.check(!click(t, a, rack), "one gun per person"); t.run(() -> a.player.getInventory().selected = 0);
            int hits = 0, shots = 0;
            for (int i = 0; i < LobbyItem.SHOTS; i++) {
                boolean miss = i % 4 == 3;
                t.until(200, "a target is up", () -> { for (int k = 0; k < RangeSim.N; k++) if (g.sim().up[k] && g.sim().tick - g.sim().pop[k] > 3 && g.sim().tick - g.sim().pop[k] < 50) return true; return false; });
                t.run(() -> { for (int k = 0; k < RangeSim.N; k++) if (g.sim().up[k] && g.sim().tick - g.sim().pop[k] > 3) { Vec3 o = Shuttle.RANGE_ORIGIN; if (miss) a.look(o.x, 99, o.z); else a.look(o.x + RangeSim.x(k, g.sim().tick), o.y + RangeSim.HEIGHT[k], o.z - RangeSim.DIST[k]); break; } a.send(new LobbyNet.Gear(false, 0)); });
                shots++; if (!miss) hits++;
                if (i < LobbyItem.SHOTS - 1) { var s = t.get(() -> g.session(a.id())); t.check(s.shots == shots && s.hits == hits, "shot " + i + " counted: " + s.hits + "/" + s.shots + " wanted " + hits + "/" + shots); }
                t.ticks(6);
            }
            t.check(t.get(() -> LobbyItem.charges(a.player.getMainHandItem())) == 0 && g.session(a.id()) == null && g.onBoard("Ada"), "empty gun closes the session and posts it");
            gear(t, a, false, 0); t.ticks(1); t.check(g.session(a.id()) == null, "an empty gun does nothing");
            t.check(click(t, a, rack) && t.get(() -> LobbyItem.charges(a.player.getMainHandItem())) == LobbyItem.SHOTS, "rack swaps it for a full one"); t.check(click(t, a, rack) && held(t, a) == null, "a full gun is taken back");
        });

        DevMod.add("lobby/arcade", t -> {
            Bot a = fresh(t, "Ada"), b = t.bot("Ben");
            for (Shuttle.Spot s : spots(Machine.Kind.ARCADE)) {
                Arcade c = (Arcade) t.get(() -> at(t, s)); put(t, a, 17.2, 96, s.pos().getZ() + .5); put(t, b, 16.4, 96, s.pos().getZ() + .5);
                t.check(click(t, a, s.pos().above()), "cabinet starts from its screen too"); t.check(c.playing() && c.uses(a.player), "playing"); t.check(!click(t, b, s.pos()), "taken");
                act(t, b, c, Machine.KEY, 0); act(t, a, c, Machine.KEY + 9, 0);
                if (s.variant() == 0) t.until(1500, "rhythm run scores", () -> { int[] n = c.game().save(); for (int i = 7; i + 1 < n.length; i += 2) if (n[i] == c.game().t) a.send(new LobbyNet.Act(c.pos(), Machine.KEY + n[i + 1], 0)); return c.game().score > 1500; });
                else if (s.variant() == 2) t.until(600, "debris run scores", () -> c.game().score > 0 || !c.playing());
                else { int[] st = {-1, 0}; List<Integer> seq = new ArrayList<>(); t.until(1500, "memory run scores", () -> { int[] n = c.game().save(); if (n[3] == 0 && n[4] >= 0 && n[5] != st[0]) { seq.add(n[4]); st[0] = n[5]; } if (n[3] == 1 && !seq.isEmpty()) { for (int d : seq) a.send(new LobbyNet.Act(c.pos(), Machine.KEY + d, 0)); seq.clear(); st[0] = -1; } return c.game().score > 60; }); }
                t.until(3000, "run ends", () -> { if (s.variant() == 1) a.send(new LobbyNet.Act(c.pos(), Machine.KEY + (c.game().t & 3), 0)); return !c.playing(); });
                t.log(c.game().title() + " score " + c.game().score + " best " + c.best()); t.check(c.best() == c.game().score, "local record kept"); int best = c.best();
                t.ticks(25); act(t, a, c, Machine.KEY, 0); t.ticks(1); t.check(c.playing(), "up restarts"); act(t, a, c, Machine.LEAVE, 0); t.ticks(1); t.check(!c.playing() && c.user() == null, "Space leaves");
                t.run(() -> { MachineEntity e = (MachineEntity) t.level().getBlockEntity(s.pos()); CompoundTag n = e.saveCustomOnly(t.level().registryAccess()); MachineEntity copy = new MachineEntity(s.pos(), e.getBlockState()); copy.loadCustomOnly(n, t.level().registryAccess()); t.check(((Arcade) copy.machine()).best() == best, "scores survive a save"); });
            }
        });

        DevMod.add("lobby/photobooth", t -> {
            Bot a = fresh(t, "Ada"), b = t.bot("Ben"), c = t.bot("Cy"); PhotoBooth p = m(t, PhotoBooth.class);
            put(t, a, 13.2, 96, -128.5); t.check(click(t, a, p.pos()), "countdown starts"); t.check(!click(t, a, p.pos()), "not twice"); t.ticks(90); t.check(p.photos().isEmpty(), "an empty stage takes no picture"); t.ticks(30);
            put(t, b, 16.5, 96, -130.5); put(t, c, 16.5, 96, -128.5); t.run(() -> { b.look(12, 97, -130); c.look(12, 97, -130); });
            act(t, b, p, Machine.POSE, 0); act(t, b, p, Machine.POSE, 0); act(t, a, p, Machine.POSE, 0); t.ticks(1); t.check(p.pose(b.id()) == 2 && p.pose(a.id()) == 0, "poses belong to people on stage");
            put(t, a, 16.2, 96, -129.5); put(t, a, 13.2, 96, -128.5); t.check(click(t, a, p.pos()), "again"); put(t, a, 16.2, 96, -129.5);
            t.until(100, "photo taken", () -> p.photos().size() == 1); var f = p.photos().get(0); t.check(f.size() == 3, "everyone on stage is in it: " + f.size());
            for (Figure x : f) t.check(Math.abs(x.x()) < 3 && Math.abs(x.z()) < 2 && (!x.name().equals("Ben") || x.pose() == 2), "figure placed " + x);
            t.run(() -> { for (int i = 0; i < 6; i++) p.photos().add(f); while (p.photos().size() > PhotoBooth.KEEP) p.photos().remove(PhotoBooth.KEEP); });
            t.run(() -> { MachineEntity e = (MachineEntity) t.level().getBlockEntity(p.pos()); CompoundTag n = e.saveCustomOnly(t.level().registryAccess()); MachineEntity q = new MachineEntity(p.pos(), e.getBlockState()); q.loadCustomOnly(n, t.level().registryAccess()); t.check(((PhotoBooth) q.machine()).photos().size() == PhotoBooth.KEEP && ((PhotoBooth) q.machine()).photos().get(0).equals(f), "wall survives a restart"); n.putByteArray("photos", new byte[]{9, 9, 9}); q.loadCustomOnly(n, t.level().registryAccess()); t.check(((PhotoBooth) q.machine()).photos().isEmpty(), "damaged save is harmless"); });
        });

        DevMod.add("lobby/strength", t -> {
            Bot a = fresh(t, "Ada"), b = t.bot("Ben"); StrengthBag s = m(t, StrengthBag.class);
            put(t, a, -14.2, 96, -128.5); put(t, b, -15.5, 96, -126.9); t.run(() -> { a.look(-15.5, 97.3, -128.5); b.look(-15.5, 97.3, -128.5); });
            act(t, a, s, Machine.PUNCH, 99999); t.ticks(1); t.check(s.peak() == 0, "a release without a wind-up is nothing");
            act(t, a, s, Machine.WINDUP, 0); t.ticks(20); act(t, a, s, Machine.PUNCH, 0); t.ticks(1); int first = s.peak(); t.check(first > 550 && first <= 999, "well timed punch reads " + first);
            act(t, b, s, Machine.WINDUP, 0); t.ticks(2); act(t, b, s, Machine.PUNCH, 0); t.ticks(1); t.check(s.peak() == first, "one reading per swing");
            t.until(200, "rearms", s::ready); act(t, b, s, Machine.WINDUP, 0); t.ticks(3); act(t, b, s, Machine.PUNCH, 0); t.ticks(1); t.check(s.peak() < first && s.peak() > 0, "a rushed punch reads less: " + s.peak());
            t.until(200, "rearms", s::ready); t.run(() -> a.player.setYRot(a.player.getYRot() + 180)); t.check(!click(t, a, s.pos()), "facing away misses");
            int was = s.peak(); put(t, a, .5, 90, -116.5); shot(t, BOWL, new Vec3(-13.2, 97.4, -128.5), new Vec3(-2, .05, 0)); t.ticks(8); t.check(s.peak() != was && s.peak() > 300, "a flying ball registers: " + s.peak());
        });

        DevMod.add("lobby/gear-separation", t -> {
            Bot a = fresh(t, "Ada"), b = t.bot("Ben"); put(t, b, 2.5, 90, -116.5);
            t.run(() -> { a.player.getInventory().setItem(0, LobbyItem.stack(BASKET)); a.player.getInventory().setItem(1, LobbyItem.stack(GUN)); b.player.getInventory().setItem(20, LobbyItem.stack(LobbyItem.Kind.FIZZ)); b.player.containerMenu.setCarried(LobbyItem.stack(BOWL)); });
            t.run(() -> t.level().addFreshEntity(new ItemEntity(t.level(), .5, 91, -116, LobbyItem.stack(GUN)))); t.check(t.get(() -> t.level().getEntitiesOfClass(ItemEntity.class, Shuttle.BOUNDS)).isEmpty(), "gear never becomes a loose vanilla item");
            t.ticks(25); t.check(balls(t, BASKET).size() == 2, "carried balls count toward stock");
            t.run(() -> Services.lobby.close(t.level()));
            t.run(() -> { for (Bot x : List.of(a, b)) { for (int i = 0; i < x.player.getInventory().getContainerSize(); i++) t.check(!(x.player.getInventory().getItem(i).getItem() instanceof LobbyItem), "slot " + i + " is clean"); t.check(x.player.containerMenu.getCarried().isEmpty(), "cursor is clean"); } });
            t.ticks(2); t.check(balls(t, null).isEmpty(), "no ball survives close"); t.check(!click(t, a, spots(Machine.Kind.VENDING).get(0).pos()) && !click(t, a, spots(Machine.Kind.RACK).get(0).pos()), "nothing is handed out while closed");
            t.run(() -> a.player.getInventory().setItem(0, LobbyItem.stack(GUN))); t.ticks(3); t.check(t.get(() -> a.player.getInventory().getItem(0).isEmpty()), "gear smuggled in afterwards vanishes");
            shot(t, BASKET, new Vec3(0, 93, -114), Vec3.ZERO); t.ticks(2); t.check(balls(t, null).isEmpty(), "balls cannot exist while closed"); t.ticks(40); t.check(balls(t, null).isEmpty(), "and are not restocked");
            t.run(() -> Services.lobby.open(t.level())); t.ticks(2); t.check(balls(t, null).size() == 6, "opening restocks: " + balls(t, null).size());
            RoundService real = Services.round;
            try { t.run(() -> { Services.round = new RoundService() { public RoundPhase phase() { return RoundPhase.ACTIVE; } }; a.player.getInventory().setItem(0, LobbyItem.stack(GUN)); }); t.ticks(2); t.check(t.get(() -> a.player.getInventory().getItem(0).isEmpty()), "gear cannot exist in an active round even without close()"); }
            finally { Services.round = real; }
            t.run(() -> a.player.getInventory().setItem(0, LobbyItem.stack(BASKET))); put(t, a, .5, 64, 9.5); t.ticks(3); t.check(t.get(() -> a.player.getInventory().getItem(0).isEmpty()), "gear cannot leave the shuttle");
            put(t, a, .5, 90, -116.5); t.run(() -> a.player.getInventory().setItem(1, LobbyItem.stack(GUN))); t.run(a::disconnect); t.ticks(2); Bot again = t.bot("Ada"); t.check(t.get(() -> again.player.getInventory().isEmpty()), "gear does not come back with a reconnect");
        });

        DevMod.add("lobby/return", t -> {
            Bot a = fresh(t, "Ada"); a.physics = false; Vec3[] from = {null};
            BodyService real = Services.body; int[] cleared = {0};
            try {
                Services.body = new BodyService() { public void clear(UUID id) { cleared[0]++; } };
                put(t, a, 18.5, 96, -120.5); t.run(() -> { a.player.setPos(24, 95, -120.5); }); t.ticks(2);
                from[0] = t.get(() -> a.player.position()); t.check(Shuttle.INTERIOR.contains(from[0]) && t.get(() -> t.level().noCollision(a.player)), "slipped outside: brought back to a clear spot " + from[0]); t.check(cleared[0] > 0, "body retired first");
                put(t, a, 3, 40, -125); t.ticks(2); t.check(Shuttle.INTERIOR.contains(t.get(() -> a.player.position())), "falling below the shuttle returns");
                put(t, a, .5, 64, 9.5); t.ticks(5); t.check(t.get(() -> a.player.getZ()) > 0, "being on the station is left alone");
            } finally { Services.body = real; }
            put(t, a, .5, 90, -116.5); a.physics = true;
            LobbyBall b = shot(t, BASKET, new Vec3(0, 92, -112), Vec3.ZERO); t.run(() -> b.setPos(0, 40, 20)); t.ticks(3); t.check(b.isRemoved() || b.resting(), "lost ball goes home");
            LobbyBall far = balls(t, BASKET).get(0); t.run(() -> { far.setPos(0, 90, -106); far.velocity(new Vec3(.05, 0, 0)); }); put(t, a, 14.5, 96, -122.5); t.until(700, "forgotten ball rolls home", () -> far.resting() || far.isRemoved());
        });

        DevMod.add("lobby/amenities", t -> {
            Bot a = fresh(t, "Ada"); a.clearInbox();
            for (Shuttle.Spot s : spots(Machine.Kind.VENDING)) { put(t, a, -16.4, 90, s.pos().getZ() + .5); t.run(() -> a.player.getInventory().clearContent()); t.check(click(t, a, s.pos().above()), "vends"); t.check(!click(t, a, s.pos()), "busy"); t.ticks(30); LobbyItem.Kind k = held(t, a); t.check(k != null && k.snack(), "snack in hand"); gear(t, a, false, 0); t.ticks(12); t.check(held(t, a) == null, "eaten"); }
            t.run(() -> { a.player.getInventory().setItem(0, new ItemStack(net.minecraft.world.item.Items.STICK)); a.player.getInventory().setItem(1, new ItemStack(net.minecraft.world.item.Items.STICK)); }); t.check(!click(t, a, spots(Machine.Kind.VENDING).get(0).pos()), "full hands are refused"); t.run(() -> a.player.getInventory().clearContent());
            put(t, a, 16.5, 90, -114.5); t.ticks(12); Amenities.Mic mic = (Amenities.Mic) t.get(() -> at(t, spots(Machine.Kind.MIC).get(0))); t.check(mic.occupants().containsKey(a.id()), "microphone booth notices its visitor");
            put(t, a, 14.2, 90, -107.5); t.check(click(t, a, spots(Machine.Kind.TERMINAL).get(0).pos()), "terminal answers");
            t.run(() -> LobbyModule.showResults(t.level(), net.minecraft.network.chat.Component.literal("Citizens win"), Collections.nCopies(30, net.minecraft.network.chat.Component.literal("x".repeat(200))))); t.check(m(t, Amenities.Board.class).lines().size() == 12, "results board is bounded");
            // hostile messages
            t.run(() -> { a.send(new LobbyNet.Act(new BlockPos(30_000_000, 90, 0), 1, 1)); a.send(new LobbyNet.Act(new BlockPos(0, 89, -110), -1, -1)); a.send(new LobbyNet.Gear(false, Integer.MIN_VALUE)); a.send(new LobbyNet.Gear(true, Integer.MAX_VALUE)); for (Shuttle.Spot s : Shuttle.spots()) for (int c = -2; c < 16; c++) a.send(new LobbyNet.Act(s.pos(), c, c * 7919)); });
            put(t, a, .5, 64, 9.5); PoolTable p = m(t, PoolTable.class); t.check(!click(t, a, p.pos()), "no remote play from the station");
        });

        DevMod.add("lobby/load", t -> {
            Bot[] b = new Bot[12]; b[0] = fresh(t, "P0"); for (int i = 1; i < 12; i++) b[i] = t.bot("P" + i);
            for (int i = 0; i < 12; i++) { var a = Shuttle.ANCHORS.get(i).pos(); put(t, b[i], a.x, a.y, a.z); }
            put(t, b[0], -12.5, 96, -137.5); click(t, b[0], new BlockPos(-14, 96, -138)); for (int i = 0; i < 4; i++) { Shuttle.Spot s = spots(Machine.Kind.ARCADE).get(i); put(t, b[i + 1], 17.2, 96, s.pos().getZ() + .5); click(t, b[i + 1], s.pos()); }
            PoolTable p = m(t, PoolTable.class); Random r = new Random(1); long[] ns = new long[1]; int n = 200;
            for (int i = 0; i < n; i++) {
                int k = i;
                t.run(() -> {
                    if (k % 60 == 0) { b[0].send(new LobbyNet.Act(p.pos(), Machine.SHOOT, 100)); for (LobbyBall x : Lobby.balls(t.level(), null)) x.velocity(new Vec3(r.nextGaussian(), .6, r.nextGaussian())); }
                    for (Bot x : b) x.clearInbox();
                    var cpu = java.lang.management.ManagementFactory.getThreadMXBean(); long t0 = cpu.getCurrentThreadCpuTime();
                    Lobby.tick(t.level()); for (Machine m : Shuttle.machines(t.level())) m.tick(t.level()); for (LobbyBall x : Lobby.balls(t.level(), null)) x.tick();
                    ns[0] += cpu.getCurrentThreadCpuTime() - t0;
                });
                t.ticks(1);
            }
            double ms = ns[0] / 1e6 / n; t.log(String.format("whole shuttle with 12 players and everything in motion: %.2f ms per tick", ms)); t.check(ms < 6, "shuttle tick cost " + ms);
            Path f = Files.createTempFile("lobby", ".json"); t.run(() -> { try { LobbyDump.write(t.level(), f, Lobby.balls(t.level(), null)); } catch (Exception e) { throw new RuntimeException(e); } }); t.check(Files.size(f) > 100_000, "every machine draws in a busy state"); Files.delete(f);
        });

        // Last, because it leaves scores and photos behind.
        DevMod.add("lobby/dump", t -> {
            String to = System.getProperty("dontmove.lobbydump");
            if (to != null) demo(t, Path.of(to));
        });
    }

    private static AABB body(Vec3 p) { return new AABB(p.x - .3, p.y + .001, p.z - .3, p.x + .3, p.y + 1.8, p.z + .3); }

    /** Standing cells reachable by walking, jumping one block and dropping. */
    private static Set<BlockPos> walkable(ServerLevel l, BlockPos start) {
        Map<BlockPos, Double> seen = new HashMap<>(); Deque<BlockPos> q = new ArrayDeque<>(); seen.put(start, (double) start.getY()); q.add(start);
        while (!q.isEmpty()) {
            BlockPos p = q.poll(); double y = seen.get(p);
            for (Direction d : Direction.Plane.HORIZONTAL) for (int dy = 1; dy >= -7; dy--) {
                BlockPos n = p.relative(d).above(dy);
                var below = l.getBlockState(n.below()).getCollisionShape(l, n.below()); var in = l.getBlockState(n).getCollisionShape(l, n);
                double top = !in.isEmpty() && in.max(Direction.Axis.Y) < 1 ? n.getY() + in.max(Direction.Axis.Y) : !below.isEmpty() ? n.getY() - 1 + below.max(Direction.Axis.Y) : -1;
                if (top < 0 || top < n.getY() || top - y > 1.2) continue;
                double x = n.getX() + .5, z = n.getZ() + .5;
                if (!l.noCollision(null, body(new Vec3(x, top, z))) || !l.noCollision(null, body(new Vec3((x + p.getX() + .5) / 2, Math.max(top, y), (z + p.getZ() + .5) / 2)))) { if (dy <= 0 && !in.isEmpty()) break; continue; }
                if (seen.putIfAbsent(n, top) == null) q.add(n);
                break;
            }
        }
        return seen.keySet();
    }

    /** Plays a little of everything so that the offline previews show the shuttle in use. */
    private static void demo(TestCtx t, Path out) throws Exception {
        Bot a = fresh(t, "Ada"), b = t.bot("Ben"), c = t.bot("Cleo");
        put(t, b, 16.6, 96, -130.8); put(t, c, 16.4, 96, -128.2); put(t, a, 16.2, 96, -129.5); PhotoBooth p = m(t, PhotoBooth.class);
        t.run(() -> { for (Bot x : List.of(a, b, c)) { x.look(12, 97.4, -129.5); x.player.yBodyRot = x.player.getYRot(); } });
        for (int k = 0; k < 4; k++) { for (int i = 0; i <= k; i++) { act(t, b, p, Machine.POSE, 0); act(t, c, p, Machine.POSE, 0); act(t, c, p, Machine.POSE, 0); } act(t, a, p, Machine.POSE, 0); t.run(() -> p.interact(a.player, ItemStack.EMPTY, null)); t.ticks(115); }
        t.run(() -> LobbyModule.showResults(t.level(), net.minecraft.network.chat.Component.literal("CITIZENS WIN"), java.util.stream.Stream.of("Reactor Cooling\tcompleted 04:12", "Ada\t3 objectives, 1 rescue", "Ben\tFrequent Flyer, 41 blocks", "Cleo\tAlien, 2 eliminations", "Dov\tFloor Inspector, 38 s").map(s -> (net.minecraft.network.chat.Component) net.minecraft.network.chat.Component.literal(s)).toList()));
        PoolTable pool = m(t, PoolTable.class); put(t, a, -12.5, 96, -137.5); click(t, a, new BlockPos(-14, 96, -138)); t.run(() -> a.player.setYRot(181)); act(t, a, pool, Machine.SHOOT, 100); t.ticks(3); t.until(400, "settle", () -> !pool.sim().moving()); t.run(() -> a.player.setYRot(150)); t.ticks(4);
        int i = 0; for (Shuttle.Spot s : spots(Machine.Kind.ARCADE)) if (i++ < 3 && i != 2) { Bot x = i == 1 ? b : c; put(t, x, 17.2, 96, s.pos().getZ() + .5); click(t, x, s.pos()); }
        LobbyBall s1 = shot(t, BASKET, Shuttle.RIM.add(0, 1, 0), Vec3.ZERO); t.ticks(14);
        StrengthBag bag = m(t, StrengthBag.class); shot(t, BOWL, new Vec3(-13, 97.4, -128.5), new Vec3(-1.6, .05, 0)); t.ticks(50);
        shot(t, BOWL, new Vec3(-14.4, 90.3, -134), new Vec3(0, 0, -.6)); t.ticks(10);
        Bot d = t.bot("Dov"); put(t, d, 15.5, 90, -120.7); t.run(() -> d.player.getInventory().setItem(0, LobbyItem.stack(GUN))); PracticeRange g = m(t, PracticeRange.class);
        t.run(() -> LobbyDump.copy(t.level(), g.pos()));
        t.until(200, "a target", () -> { for (int k = 0; k < 2; k++) if (g.sim().up[k] && g.sim().tick - g.sim().pop[k] > 3 && g.sim().tick - g.sim().pop[k] < 50) { Vec3 q = Shuttle.RANGE_ORIGIN; d.look(q.x + RangeSim.x(k, g.sim().tick), q.y + RangeSim.HEIGHT[k], q.z - RangeSim.DIST[k]); d.send(new LobbyNet.Gear(false, 0)); d.player.setYRot(d.player.getYRot() + 4); d.send(new LobbyNet.Gear(false, 0)); return g.session(d.id()) != null && g.session(d.id()).hits > 0; } return false; });
        t.run(() -> { try { LobbyDump.write(t.level(), out, Lobby.balls(t.level(), null)); } catch (Exception e) { throw new RuntimeException(e); } });
    }
}

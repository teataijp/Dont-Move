package com.dontmove.dev;

import com.dontmove.api.*;
import com.dontmove.body.BodyNet;
import com.dontmove.core.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Living bodies on real blocks. Fake round, health and item services record what the module asks for. */
public final class BodyTests {
    static final int X = 400, Y = 100, Z = 400; // feet level of the arena floor
    record Hurt(UUID victim, Hit hit) {}

    static final class World implements AutoCloseable {
        final TestCtx t; final ServerLevel level;
        final List<Hurt> hurts = new ArrayList<>(); final List<UUID> ejected = new ArrayList<>(), thudded = new ArrayList<>();
        final Map<UUID, EnumMap<Stat, Double>> stats = new HashMap<>();
        final Set<UUID> creatures = new HashSet<>(), captured = new HashSet<>(), ghosts = new HashSet<>(), staggered = new HashSet<>();
        RoundPhase phase = RoundPhase.ACTIVE; int round = 7; boolean lethal; RoundSettings settings = RoundSettings.DEFAULT;
        final RoundService r0 = Services.round; final HealthService h0 = Services.health; final ItemService i0 = Services.items; final AlienService a0 = Services.alien; final NoiseService n0 = Services.noise;

        World(TestCtx t, int radius, int height) throws InterruptedException {
            this.t = t; level = t.level();
            t.run(() -> { for (int x = X - 40 >> 4; x <= X + 40 >> 4; x++) for (int z = Z - 40 >> 4; z <= Z + 40 >> 4; z++) level.setChunkForced(x, z, true); });
            for (int i = 0; i < 200 && !t.get(() -> level.getChunkSource().getChunkNow(X - 40 >> 4, Z - 40 >> 4) != null && level.getChunkSource().getChunkNow(X + 40 >> 4, Z + 40 >> 4) != null); i++) t.ticks(1);
            t.run(() -> {
                Services.round = new RoundService() {
                    @Override public RoundPhase phase() { return phase; }
                    @Override public int roundId() { return round; }
                    @Override public RoundSettings settings() { return settings; }
                    @Override public boolean isLiving(ServerPlayer p) { return phase == RoundPhase.ACTIVE && !ghosts.contains(p.getUUID()); }
                    @Override public boolean isGhost(UUID id) { return ghosts.contains(id); }
                    @Override public void stat(UUID id, Stat s, double v) { stats.computeIfAbsent(id, k -> new EnumMap<>(Stat.class)).merge(s, v, Double::sum); }
                };
                Services.health = new HealthService() {
                    @Override public boolean hurt(ServerPlayer v, Hit h) { hurts.add(new Hurt(v.getUUID(), h)); if (lethal) { ghosts.add(v.getUUID()); Services.body.clear(v.getUUID()); } return true; }
                };
                Services.items = new ItemService() { @Override public void ejectVisible(ServerPlayer p, Vec3 v) { ejected.add(p.getUUID()); } };
                Services.alien = new AlienService() {
                    @Override public boolean isCreature(UUID id) { return creatures.contains(id); }
                    @Override public boolean isTransformed(UUID id) { return creatures.contains(id); }
                    @Override public boolean isCaptured(UUID id) { return captured.contains(id); }
                    @Override public void stagger(ServerPlayer a, float s) { staggered.add(a.getUUID()); }
                };
                Services.noise = new NoiseService() { @Override public void player(Entity e, NoiseKind k, float s) { if (k == NoiseKind.IMPACT) thudded.add(e.getUUID()); } };
                fill(-radius - 1, -9, -radius - 1, radius + 1, height, radius + 1, Blocks.AIR.defaultBlockState());
                fill(-radius, -1, -radius, radius, -1, radius, Blocks.SMOOTH_STONE.defaultBlockState());
            });
        }

        void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
            for (BlockPos p : BlockPos.betweenClosed(X + x0, Y + y0, Z + z0, X + x1, Y + y1, Z + z1)) level.setBlock(p, s, 2 | 16);
        }
        void set(int x, int y, int z, BlockState s) { level.setBlock(new BlockPos(X + x, Y + y, Z + z), s, 2 | 16); }
        void joined(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) { // panes and bars need their neighbours
            for (int pass = 0; pass < 2; pass++) for (BlockPos p : BlockPos.betweenClosed(X + x0, Y + y0, Z + z0, X + x1, Y + y1, Z + z1))
                level.setBlock(p, net.minecraft.world.level.block.Block.updateFromNeighbourShapes(s, level, p), 2);
        }

        Bot bot(String n, double x, double y, double z) {
            Bot b = t.bot(n);
            put(b, x, y, z);
            return b;
        }
        void put(Bot b, double x, double y, double z) { t.run(() -> { b.walk = Vec3.ZERO; b.player.teleportTo(X + x, Y + y, Z + z); }); }
        Vec3 at(Bot b) { return t.get(() -> b.player.position().subtract(X, Y, Z)); }
        boolean down(Bot b) { return t.get(() -> Services.body.isRagdolled(b.id())); }
        Vec3 pelvis(Bot b) { return t.get(() -> { Vec3 p = Services.body.pelvis(b.id()); return p == null ? null : p.subtract(X, Y, Z); }); }
        boolean limp(Bot b, RagdollCause c, Vec3 v, int lock, UUID src) { return t.get(() -> Services.body.ragdoll(b.player, c, v, lock, src)); }
        int serial(Bot b) { return t.get(() -> b.received(BodyNet.Start.class).stream().filter(s -> s.player().equals(b.id())).mapToInt(BodyNet.Start::serial).max().orElse(-1)); }
        void space(Bot b) { int s = serial(b); t.run(() -> b.send(new BodyNet.Recover(round, s))); }

        /** Waits until the body has stopped moving. */
        Vec3 settle(Bot b) throws InterruptedException {
            Vec3 last = null; int same = 0;
            for (int i = 0; i < 400; i++) {
                Vec3 p = pelvis(b);
                if (p == null) throw new AssertionError("body vanished while settling");
                same = last != null && p.distanceToSqr(last) < 1e-8 ? same + 1 : 0;
                if (same > 5) return p;
                last = p; t.ticks(1);
            }
            throw new AssertionError("never settled, at " + last);
        }

        /** Presses Space on a resting body and checks the whole contract in the same server tick. */
        Vec3 stand(Bot b) {
            int s = serial(b);
            return t.get(() -> {
                Vec3 pelvis = Services.body.pelvis(b.id());
                b.send(new BodyNet.Recover(round, s));
                if (Services.body.isRagdolled(b.id())) return null;
                check(b, pelvis);
                return b.player.position().subtract(X, Y, Z);
            });
        }

        void check(Bot b, Vec3 pelvis) {
            ServerPlayer p = b.player;
            Vec3 f = p.position();
            String where = b.player.getScoreboardName() + " pelvis " + pelvis.subtract(X, Y, Z) + " feet " + f.subtract(X, Y, Z) + " " + p.getPose();
            t.check(level.noCollision(p, p.getBoundingBox().deflate(1e-4)), "stands inside something: " + where);
            t.check(!level.noCollision(p, p.getBoundingBox().move(0, -0.05, 0)), "stands on nothing: " + where);
            double off = f.subtract(pelvis).horizontalDistance();
            if (off > 0.25) {
                AABB low = new AABB(pelvis.x - 0.3, pelvis.y - 0.29, pelvis.z - 0.3, pelvis.x + 0.3, pelvis.y + 1.2, pelvis.z + 0.3);
                t.check(!level.noCollision(p, low.deflate(1e-3)), "moved " + off + " although the exact spot was clear: " + where);
            }
            t.check(off <= 2.05, "moved too far: " + where);
            t.check(Math.abs(f.y - (pelvis.y - 0.3)) < 0.35, "changed level: " + where);
            t.check(p.getForcedPose() == null && p.getDeltaMovement().lengthSqr() == 0 && p.fallDistance == 0, "old momentum left: " + where);
            BodyNet.End e = b.last(BodyNet.End.class);
            t.check(e != null && e.recovered() && e.feet().distanceTo(f) < 1e-6, "no reliable final transform: " + where);
        }

        double stat(Bot b, Stat s) { return t.get(() -> stats.getOrDefault(b.id(), new EnumMap<>(Stat.class)).getOrDefault(s, 0.0)); }
        double hp(Bot b) { return t.get(() -> hurts.stream().filter(h -> h.victim.equals(b.id())).mapToDouble(h -> h.hit.hp()).sum()); }
        long hits(Bot b) { return t.get(() -> hurts.stream().filter(h -> h.victim.equals(b.id())).count()); }

        @Override public void close() {
            t.run(() -> {
                Services.body.clearAll();
                Services.round = r0; Services.health = h0; Services.items = i0; Services.alien = a0; Services.noise = n0;
                t.server.tickRateManager().setTickRate(20);
            });
        }
    }

    static BlockState bottomSlab() { return Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState(); }
    static BlockState topSlab() { return bottomSlab().setValue(SlabBlock.TYPE, SlabType.TOP); }
    static BlockState stairs(Direction ascending) { return Blocks.QUARTZ_STAIRS.defaultBlockState().setValue(StairBlock.FACING, ascending); }

    interface Script { void run(TestCtx t, World w) throws Exception; }
    static void add(String name, int radius, int height, Script s) {
        DevMod.add("body/" + name, t -> { try (World w = new World(t, radius, height)) { s.run(t, w); } });
    }

    public static void register() {
        add("clear-floor", 12, 6, (t, w) -> {
            Bot a = w.bot("Ada", -8, 0, 0);
            t.ticks(10);
            Vec3 start = w.at(a);
            t.check(w.limp(a, RagdollCause.VOLUNTARY, new Vec3(0.5, 0.35, 0.1), 0, null), "collapsed");
            t.ticks(4);
            t.check(t.get(() -> Services.body.pelvis(a.id()).distanceTo(a.player.position().add(0, 0.3, 0))) < 1e-6, "hidden player travels with the pelvis");
            t.check(t.get(() -> a.player.getBoundingBox().getYsize()) < 0.61, "low hitbox while limp");
            // a client that still believes it stands at the launch point may look around, nothing more
            var stale = new net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot(X + start.x, Y, Z, 77, 10, true);
            Vec3 flying = w.pelvis(a);
            t.run(() -> { a.player.connection.handleMovePlayer(stale); t.near(a.player.getYRot(), 77, 0.01, "look accepted"); t.check(a.player.position().distanceTo(new Vec3(X + start.x, Y, Z)) > 0.5, "position refused"); });
            t.check(w.pelvis(a).x >= flying.x, "body unaffected");
            Vec3 rest = w.settle(a), feet = w.stand(a);
            t.check(feet != null, "recovered at once");
            t.run(() -> a.player.connection.handleMovePlayer(stale));
            t.check(w.at(a).distanceTo(feet) < 0.01, "late movement from before the recovery is dropped");
            t.near(feet.subtract(rest).horizontalDistance(), 0, 1e-6, "exact horizontal spot");
            t.check(feet.distanceTo(start) > 3, "far from the launch point, " + feet.distanceTo(start));
            t.ticks(20);
            t.near(w.at(a).distanceTo(feet), 0, 0.01, "no snapback afterwards");
            t.check(w.hits(a) == 0, "a voluntary flop is harmless");
            t.check(w.stat(a, Stat.VOLUNTARY_RAGDOLL_TICKS) > 10 && w.stat(a, Stat.RAGDOLL_TICKS) == w.stat(a, Stat.VOLUNTARY_RAGDOLL_TICKS), "stats");
            t.check(t.get(() -> w.ejected.isEmpty()), "items kept");
            int serial = w.serial(a);
            w.limp(a, RagdollCause.VOLUNTARY, Vec3.ZERO, 0, null);
            t.check(w.serial(a) > serial, "fresh serial");
            t.run(() -> a.send(new BodyNet.Recover(w.round, serial)));
            t.run(() -> a.send(new BodyNet.Recover(w.round - 1, serial + 1)));
            t.ticks(30);
            t.check(w.down(a), "stale serial and stale round rejected");
            w.settle(a); t.check(w.stand(a) != null, "current serial accepted");
        });

        add("doorway", 10, 5, (t, w) -> {
            t.run(() -> { w.fill(0, 0, -10, 0, 4, 10, Blocks.IRON_BLOCK.defaultBlockState()); w.fill(0, 0, 0, 0, 1, 0, Blocks.AIR.defaultBlockState()); });
            Bot a = w.bot("Ada", -4.5, 0, 0.5);
            t.ticks(5);
            w.limp(a, RagdollCause.THROWN, new Vec3(0.75, 0.18, 0), 0, null);
            w.settle(a);
            Vec3 f = w.stand(a);
            t.check(f != null && f.x > 1, "came to rest beyond the doorway: " + f);
            // stop right inside the frame
            w.put(a, 0.5, 0, 0.5); t.ticks(3);
            w.limp(a, RagdollCause.VOLUNTARY, Vec3.ZERO, 0, null);
            Vec3 p = w.settle(a); f = w.stand(a);
            t.check(f != null && f.subtract(p).horizontalDistance() < 0.01, "stands in the doorway");
        });

        add("stairs", 14, 10, (t, w) -> {
            t.run(() -> {
                for (int i = 0; i < 6; i++) { w.fill(-2 - i, 0, -2, -2 - i, i, 2, Blocks.QUARTZ_BLOCK.defaultBlockState()); w.fill(-2 - i, i, -2, -2 - i, i, 2, stairs(Direction.WEST)); }
                w.fill(-14, 5, -2, -8, 5, 2, Blocks.QUARTZ_BLOCK.defaultBlockState());
            });
            Bot a = w.bot("Ada", -8.5, 6, 0.5);
            for (int i = 0; i < 4; i++) {
                w.put(a, -8.5, 6, 0.5); t.ticks(5);
                w.limp(a, RagdollCause.KNOCKDOWN, new Vec3(0.45 + i * 0.12, 0.05 * i, 0.02 * i), 0, null);
                Vec3 rest = w.settle(a), f = w.stand(a);
                t.log("stairs run " + i + " rests " + rest);
                t.check(f != null, "stands after the stairs");
                t.check(f.x > -7.6 && f.y < 5.6, "went down the stairs, " + f);
                if (i == 3) t.check(f.y < 0.1, "a hard shove reaches the bottom, " + f);
                t.ticks(10);
                t.check(w.at(a).distanceTo(f) < 0.1, "stays there");
            }
        });

        add("tabletop", 10, 6, (t, w) -> {
            t.run(() -> { w.fill(-2, 0, -2, 2, 0, 2, topSlab()); });
            Bot a = w.bot("Ada", 0, 4, 0);
            w.limp(a, RagdollCause.KNOCKDOWN, Vec3.ZERO, 0, null);
            Vec3 rest = w.settle(a), f = w.stand(a);
            t.near(rest.y, 1.3, 0.01, "rests on the table"); t.near(f.y, 1, 0.01, "stands on the table, not below it");
            // rolls under the same table and must come out beside it, on the floor
            w.put(a, -5, 0, 0.5); t.ticks(5);
            t.run(() -> w.fill(-2, 0, -2, 2, 0, 2, Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP).setValue(SlabBlock.WATERLOGGED, false)));
            t.run(() -> { w.fill(-2, 0, -2, 2, 0, 2, Blocks.AIR.defaultBlockState()); w.fill(-2, 0, -2, 2, 0, 2, Blocks.OAK_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP)); });
            w.limp(a, RagdollCause.VOLUNTARY, new Vec3(0.42, 0, 0), 0, null);
            rest = w.settle(a); f = w.stand(a);
            t.log("under the table at " + rest + ", stands " + f);
            t.check(rest.x > -2.3 && rest.x < 3.3, "slid below the table");
            t.check(f != null && f.y < 0.01 && (f.x < -2.29 || f.x > 3.29 || Math.abs(f.z - 0.5) > 2.79), "out from under it on the same floor");
        });

        add("balcony", 12, 12, (t, w) -> {
            t.run(() -> { w.fill(-12, 5, -4, -2, 5, 4, Blocks.QUARTZ_BLOCK.defaultBlockState()); });
            Bot a = w.bot("Ada", -5, 6, 0.5);
            t.ticks(5);
            w.limp(a, RagdollCause.THROWN, new Vec3(0.7, 0.2, 0), 0, null);
            Vec3 rest = w.settle(a), f = w.stand(a);
            t.check(f.y < 0.01 && f.x > -1, "lower floor, " + f);
            t.check(w.hits(a) == 1, "one damage event for one fall, " + w.hits(a));
            // rests at the very edge upstairs: stays upstairs
            w.put(a, -1.25, 6, 0.5); t.ticks(3);
            w.limp(a, RagdollCause.VOLUNTARY, Vec3.ZERO, 0, null);
            rest = w.settle(a); f = w.stand(a);
            t.check(f.y > 5.9, "balcony edge keeps its level, " + f);
            w.put(a, -0.85, 6, 0.5);
            w.limp(a, RagdollCause.VOLUNTARY, Vec3.ZERO, 0, null);
            t.check(w.settle(a).y < 1, "past its balance point it tips over the edge");
        });

        add("moving-obstacle", 8, 5, (t, w) -> {
            Bot a = w.bot("Ada", 0.5, 0, 0.5);
            t.ticks(3);
            w.limp(a, RagdollCause.KNOCKDOWN, Vec3.ZERO, 0, null);
            Vec3 rest = w.settle(a);
            // machinery closes on the sleeping body from one side, block by block
            t.run(() -> w.fill(-1, 0, -1, 0, 1, 1, Blocks.IRON_BLOCK.defaultBlockState()));
            t.ticks(10);
            Vec3 pushed = w.settle(a), f = w.stand(a);
            t.check(pushed.distanceTo(rest) > 0.3 && pushed.distanceTo(rest) < 1.4, "shoved aside, " + pushed);
            t.check(f != null, "stands beside the machine");
            // a solid moving entity pushes and carries
            net.minecraft.world.entity.monster.Shulker s = t.get(() -> {
                var e = net.minecraft.world.entity.EntityType.SHULKER.create(w.level);
                e.setNoAi(true); e.setPos(X + 4.5, Y, Z + 4.5); w.level.addFreshEntity(e); return e;
            });
            w.put(a, 4.5, 1, 4.5); t.ticks(3);
            w.limp(a, RagdollCause.KNOCKDOWN, Vec3.ZERO, 0, null);
            t.near(w.settle(a).y, 1.3, 0.02, "rests on the machine");
            t.run(s::discard); t.ticks(3);
            t.near(w.settle(a).y, 0.3, 0.02, "drops when its support goes");
            // rides a moving platform, and stands up on it
            net.minecraft.world.entity.vehicle.Boat cart = t.get(() -> {
                var e = new net.minecraft.world.entity.vehicle.Boat(w.level, X - 5, Y, Z - 5);
                w.level.addFreshEntity(e); return e;
            });
            w.put(a, -5, 0.9, -5);
            w.limp(a, RagdollCause.KNOCKDOWN, Vec3.ZERO, 0, null);
            t.ticks(12);
            Vec3 aboard = w.pelvis(a); double cx = t.get(() -> cart.getX());
            t.check(aboard.y > 0.7, "lies on the cart, " + aboard);
            for (int i = 0; i < 30; i++) { t.run(() -> cart.setDeltaMovement(0.12, 0, 0)); t.ticks(1); }
            t.ticks(10);
            Vec3 rode = w.pelvis(a); double moved = t.get(() -> cart.getX()) - cx;
            t.check(moved > 1.5 && Math.abs(rode.x - aboard.x - moved) < 0.2, "carried " + (rode.x - aboard.x) + " of " + moved);
            t.check(w.stand(a) != null && w.at(a).y > 0.4, "stands on the cart");
        });

        add("corner", 8, 5, (t, w) -> {
            t.run(() -> { w.fill(3, 0, -8, 3, 4, 8, Blocks.IRON_BLOCK.defaultBlockState()); w.fill(-8, 0, 3, 8, 4, 3, Blocks.IRON_BLOCK.defaultBlockState()); });
            Bot a = w.bot("Ada", 0, 0, 0); t.ticks(3);
            w.limp(a, RagdollCause.THROWN, new Vec3(0.9, 0.15, 0.9), 0, null);
            w.settle(a); Vec3 f = w.stand(a);
            t.check(f != null && f.x <= 2.7001 && f.z <= 2.7001, "stays inside the corner " + f);
            w.put(a, 2.7, 0, 2.7);
            w.limp(a, RagdollCause.VOLUNTARY, Vec3.ZERO, 0, null);
            Vec3 p = w.settle(a); f = w.stand(a);
            t.near(f.distanceTo(new Vec3(p.x, 0, p.z)), 0, 0.01, "exact spot in the corner");
        });

        add("furniture-gap", 8, 5, (t, w) -> {
            t.run(() -> { w.fill(-3, 0, 0, -1, 1, 6, Blocks.OAK_PLANKS.defaultBlockState()); w.fill(1, 0, 0, 3, 1, 6, Blocks.OAK_FENCE.defaultBlockState()); w.fill(0, 1, 2, 0, 1, 6, Blocks.OAK_PLANKS.defaultBlockState()); });
            Bot a = w.bot("Ada", 0.5, 0, -4); t.ticks(3);
            w.limp(a, RagdollCause.THROWN, new Vec3(0, 0.1, 0.62), 0, null);
            Vec3 p = w.settle(a), f = w.stand(a);
            t.log("gap: pelvis " + p + " feet " + f);
            t.check(f != null && f.y < 0.01, "back out on the floor, " + f);
        });

        add("low-overhead", 8, 5, (t, w) -> {
            t.run(() -> { w.fill(-6, 1, -6, 6, 1, 6, topSlab()); }); // 1.5 high everywhere
            Bot a = w.bot("Ada", 0.5, 0, 0.5);
            w.limp(a, RagdollCause.KNOCKDOWN, Vec3.ZERO, 0, null);
            Vec3 p = w.settle(a), f = w.stand(a);
            t.check(f != null && f.subtract(p).horizontalDistance() < 0.01, "crouches where it lay");
            t.check(t.get(() -> a.player.getPose()) == net.minecraft.world.entity.Pose.CROUCHING, "crouched");
            t.run(() -> w.fill(-6, 0, -6, 6, 1, 6, topSlab())); // half a block of clearance
            t.run(() -> { w.fill(-6, 1, -6, 6, 1, 6, Blocks.IRON_BLOCK.defaultBlockState()); w.fill(-6, 0, -6, 6, 0, 6, Blocks.AIR.defaultBlockState()); });
            w.put(a, 0.5, 0, 0.5);
            t.run(() -> a.player.setPose(net.minecraft.world.entity.Pose.SWIMMING));
            w.limp(a, RagdollCause.KNOCKDOWN, Vec3.ZERO, 0, null);
            p = w.settle(a);
            w.space(a); t.ticks(2);
            t.check(w.down(a), "enclosed bodies wait instead of teleporting");
            t.check(t.get(() -> a.last(BodyNet.Ack.class)) != null, "and say so");
            t.until(80, "crawl fallback", () -> !Services.body.isRagdolled(a.id()));
            t.check(w.at(a).subtract(p).horizontalDistance() < 0.01, "crawls exactly there");
        });

        add("knock-on", 10, 5, (t, w) -> {
            Bot thrower = w.bot("Zed", -9, 0, 5), a = w.bot("Ada", -5, 0, 0.5), b = w.bot("Ben", 0, 0, 0.5), c = w.bot("Cy", 1.6, 0, 0.5);
            t.ticks(5);
            w.limp(a, RagdollCause.THROWN, new Vec3(1.1, 0.1, 0), 0, thrower.id());
            t.until(20, "second person knocked over", () -> Services.body.isRagdolled(b.id()));
            t.ticks(60);
            t.check(w.hits(a) == 1 && w.hits(b) >= 1, "both hurt once: " + w.hits(a) + " " + w.hits(b));
            t.check(t.get(() -> w.hurts.stream().allMatch(h -> thrower.id().equals(h.hit.attacker()))), "thrower credited");
            t.check(w.hp(b) <= 12 && w.hp(a) < 9, "bounded: " + w.hp(a) + " " + w.hp(b));
            t.check(w.stat(a, Stat.SECONDARY_HITS) >= 1, "bowling ball stat");
            t.check(w.stat(a, Stat.THROW_TRAVEL) > 3, "throw stats");
            t.check(t.get(() -> w.ejected.stream().filter(a.id()::equals).count()) == 1, "visible item ejected once");
            for (Bot x : List.of(a, b, c)) if (w.down(x)) { w.settle(x); t.check(w.stand(x) != null, "everyone gets up"); }
            // creatures stagger, never flop
            t.run(() -> w.creatures.add(b.id()));
            t.check(!w.limp(b, RagdollCause.IMPACT, new Vec3(1, 0, 0), 0, null), "creature refused");
            w.put(a, -5, 0, 0.5); w.put(b, 0, 0, 0.5); w.put(c, 8, 0, 8); t.ticks(8);
            w.limp(a, RagdollCause.THROWN, new Vec3(1.1, 0.1, 0), 0, null); t.ticks(20);
            t.check(!w.down(b) && t.get(() -> w.staggered.contains(b.id())), "creature staggers instead");
        });

        add("two-bodies", 12, 6, (t, w) -> {
            Bot a = w.bot("Ada", -6, 0, 0.5), b = w.bot("Ben", 6, 0, 0.5); t.ticks(5);
            w.limp(a, RagdollCause.THROWN, new Vec3(0.8, 0.25, 0), 0, null); w.limp(b, RagdollCause.THROWN, new Vec3(-0.8, 0.25, 0), 0, null);
            Vec3 pa = w.settle(a), pb = w.settle(b);
            Vec3 fa = w.stand(a), fb = w.stand(b);
            t.check(fa != null && fb != null, "both stand");
            t.check(w.serial(a) != w.serial(b) || t.get(() -> a.received(BodyNet.Start.class).size()) >= 2, "separate records");
            t.check(w.hits(a) <= 2 && w.hits(b) <= 2, "no repeated damage " + w.hits(a) + " " + w.hits(b));
            t.log("met in mid-air, rest " + pa + " and " + pb);
        });

        add("taser-lock", 8, 5, (t, w) -> {
            Bot a = w.bot("Ada", 0, 0, 0); t.ticks(5);
            long start = t.get(() -> { Services.body.ragdoll(a.player, RagdollCause.TASER, Vec3.ZERO, 60, null); return (long) t.server.getTickCount(); });
            w.space(a);
            t.check(t.get(() -> a.last(BodyNet.Ack.class)).reason() == BodyNet.ACK_STUNNED, "acknowledged and queued");
            t.until(80, "queued recovery", () -> !Services.body.isRagdolled(a.id()));
            long took = t.get(() -> (long) t.server.getTickCount()) - start;
            t.check(took >= 60 && took <= 64, "locked for 60 ticks, was " + took);
        });

        add("queued-space", 14, 8, (t, w) -> {
            Bot a = w.bot("Ada", -8, 0, 0); t.ticks(5);
            w.limp(a, RagdollCause.THROWN, new Vec3(0.8, 0.35, 0), 0, null);
            w.space(a); w.space(a); t.ticks(4);
            t.check(w.down(a) && w.pelvis(a).y > 1, "Space never cancels a throw in flight");
            t.until(200, "gets up after landing", () -> !Services.body.isRagdolled(a.id()));
            Vec3 f = w.at(a);
            t.check(f.x > -3, "at the landing point " + f);
            t.check(t.get(() -> a.received(BodyNet.End.class).size()) == 1, "exactly one recovery");
        });

        add("throw-distances", 16, 24, (t, w) -> {
            t.run(() -> w.fill(13, 0, -3, 13, 23, 3, Blocks.IRON_BLOCK.defaultBlockState()));
            double last = 99;
            Bot a = w.bot("Ada", 0, 16, 0);
            for (double d : new double[]{1, 2, 5, 8, 12}) {
                t.run(w.hurts::clear);
                w.put(a, 13 - 0.3 - d, 14, 0.5);
                w.limp(a, RagdollCause.THROWN, new Vec3(1.3, 0.3, 0), 0, null);
                t.until(30, "wall hit", () -> !w.hurts.isEmpty());
                double hp = t.get(() -> (double) w.hurts.get(0).hit.hp()); DamageKind k = t.get(() -> w.hurts.get(0).hit.kind());
                t.log("wall at " + d + " costs " + hp);
                t.check(k == DamageKind.THROW_IMPACT && hp < last, "monotonic at " + d);
                t.near(hp, DamageCurves.throwFull(d), 0.8, "table value at " + d);
                last = hp;
                t.run(() -> Services.body.clearAll());
            }
            // glancing along a wall is a brush, then the settling costs nothing
            t.run(w.hurts::clear);
            w.put(a, 13 - 0.35, 0, -8); t.run(() -> w.fill(13, 0, -16, 13, 5, 16, Blocks.IRON_BLOCK.defaultBlockState())); t.ticks(5);
            w.limp(a, RagdollCause.THROWN, new Vec3(0.12, 0.1, 0.8), 0, null);
            w.settle(a);
            t.check(w.hp(a) < 2, "glancing contact is nearly free: " + w.hp(a));
            t.check(w.hits(a) <= 1, "one event");
            // host settings
            t.run(() -> { w.hurts.clear(); Services.body.clearAll(); w.settings = RoundSettings.DEFAULT.with(Setting.IMPACT_DAMAGE, 0.5); });
            w.put(a, 13 - 0.3 - 1, 14, 0.5);
            w.limp(a, RagdollCause.THROWN, new Vec3(1.3, 0.3, 0), 0, null); t.until(30, "hit", () -> !w.hurts.isEmpty());
            t.near(t.get(() -> (double) w.hurts.get(0).hit.hp()), 8, 0.3, "impact damage setting");
        });

        add("falls", 8, 34, (t, w) -> {
            Bot a = w.bot("Ada", 0, 0, 0);
            double[][] cases = {{1.25, 0, 0}, {3, 0, 0}, {4, 0, 0}, {4.6, 1, 0}, {8, 1, 1}, {14, 1, 1}};
            double last = 0;
            for (double[] c : cases) {
                t.run(() -> { w.hurts.clear(); a.clearInbox(); a.walk = new Vec3(0.05, 0, 0); });
                w.put(a, 0, c[0], 0);
                t.run(() -> a.walk = new Vec3(0.05, 0, 0));
                t.ticks(45);
                t.run(() -> a.walk = Vec3.ZERO);
                t.check(w.down(a) == (c[1] == 1), "drop of " + c[0] + (c[1] == 1 ? " ragdolls" : " is an ordinary landing"));
                t.check((w.hits(a) == 1) == (c[2] == 1), "drop of " + c[0] + " damage events " + w.hits(a));
                if (c[2] == 1) { t.log("drop " + c[0] + " costs " + w.hp(a)); t.check(w.hp(a) > last, "higher hurts more"); last = w.hp(a); }
                if (w.down(a)) { w.settle(a); Vec3 f = w.stand(a); t.check(f != null && f.x > 0.2, "momentum kept " + f); }
            }
            t.check(t.get(() -> a.player.getHealth() == a.player.getMaxHealth()), "no vanilla fall damage on top");
        });

        add("refusals", 8, 6, (t, w) -> {
            Bot a = w.bot("Ada", 0, 0, 0); t.ticks(5);
            t.run(() -> w.ghosts.add(a.id())); t.check(!w.limp(a, RagdollCause.IMPACT, Vec3.ZERO, 0, null), "ghost"); t.run(w.ghosts::clear);
            t.run(() -> w.captured.add(a.id())); t.check(!w.limp(a, RagdollCause.VOLUNTARY, Vec3.ZERO, 0, null), "captured"); t.run(w.captured::clear);
            t.run(() -> w.phase = RoundPhase.REVEAL); t.check(!w.limp(a, RagdollCause.VOLUNTARY, Vec3.ZERO, 0, null), "reveal");
            t.run(() -> w.phase = RoundPhase.LOBBY);
            t.run(() -> a.send(new BodyNet.Collapse(w.round, new Vec3(50, 50, 50)))); t.ticks(2);
            t.check(w.down(a), "Z works in the lobby");
            t.check(w.pelvis(a).y < 1.2 && w.pelvis(a).horizontalDistance() < 0.4, "claimed velocity is bounded: " + w.pelvis(a));
            w.put(a, 0, 5, 0); t.ticks(2);
            t.check(w.pelvis(a).y > 3.5, "a deliberate teleport moves the body");
            w.limp(a, RagdollCause.THROWN, new Vec3(1.5, 0, 0), 0, null); t.ticks(40);
            t.check(w.hits(a) == 0, "no lobby damage");
            t.run(() -> w.captured.add(a.id())); t.ticks(2); t.check(!w.down(a), "capture takes the player out of the body");
        });

        for (int ms : new int[]{80, 180}) add("latency-" + ms, 24, 7, (t, w) -> {
            int half = Math.round(ms / 100f) + 1; // ticks one way, rounded up
            Bot a = w.bot("Ada", 0, 0, 0);
            t.run(() -> a.physics = false);
            Lagged c = new Lagged(t, w, a, half, 5);
            // sprint, go limp in full stride, and keep believing in the old position until told otherwise
            for (int round = 0; round < 6; round++) {
                w.put(a, -18, 0, round * 2 - 5); c.sync(new Vec3(-18, 0, round * 2 - 5));
                c.walk = new Vec3(0.35, 0, 0);
                for (int i = 0; i < 25 + round; i++) c.tick();
                Vec3 pressed = c.pos;
                t.run(a::clearInbox);
                c.later(() -> a.send(new BodyNet.Collapse(w.round, new Vec3(0.35, 0, 0))));
                for (int i = 0; i < 40 && !w.down(a); i++) c.tick();
                c.walk = Vec3.ZERO;
                t.check(w.down(a), "went limp");
                BodyNet.Start s = t.get(() -> a.last(BodyNet.Start.class));
                t.near(s.vel().x, 0.35, 0.02, "full sprint carried over, round " + round);
                for (int i = 0; i < 3 * half + 6; i++) c.tick(); // old walking packets keep coming
                Vec3 rest = w.settle(a);
                t.check(rest.x > pressed.x + 1.2, "slid on from " + pressed.x + " to " + rest.x);
                int serial = w.serial(a);
                c.later(() -> { Vec3 p = Services.body.pelvis(a.id()); a.send(new BodyNet.Recover(w.round, serial)); w.check(a, p); });
                for (int i = 0; i < 20 && w.down(a); i++) c.tick();
                Vec3 f = w.at(a);
                t.near(f.subtract(rest).horizontalDistance(), 0, 1e-6, "stands where it lay");
                for (int i = 0; i < 2 * half + 8; i++) { c.tick(); if (!c.synced) t.near(w.at(a).distanceTo(f), 0, 1e-6, "no snapback before the client has caught up"); }
                t.check(c.synced && c.pos.distanceTo(f) < 1e-6, "client agrees: " + c.pos + " " + f);
                c.walk = new Vec3(0.2, 0, 0);
                for (int i = 0; i < 20 + half; i++) c.tick();
                t.check(w.at(a).x > f.x + 2, "walks on from there");
            }
            // thrown while its own packets are stuck in a lump, Space pressed in flight
            c.walk = new Vec3(-0.2, 0, 0);
            for (int i = 0; i < 12; i++) c.tick();
            Vec3 from = w.at(a);
            w.limp(a, RagdollCause.THROWN, new Vec3(0, 0.35, 0.8), 0, null);
            int serial = w.serial(a);
            c.later(() -> a.send(new BodyNet.Recover(w.round, serial)));
            Vec3 last = null;
            for (int i = 0; i < 200 && w.down(a); i++) { Vec3 p = w.pelvis(a); if (p != null) last = p; c.tick(); }
            Vec3 f = w.at(a);
            t.check(!w.down(a) && f.z > from.z + 3 && f.subtract(last).horizontalDistance() < 0.25, "lands and stands at " + f + ", last seen " + last);
        });

        DevMod.add("body/ragdollified-quiet", t -> {
            t.check(t.get(() -> !com.raiiiden.ragdollified.config.RagdollifiedConfig.ENABLE_PLAYER_RAGDOLLS.get() && !com.raiiiden.ragdollified.config.RagdollifiedConfig.ENABLE_MOB_RAGDOLLS.get()), "its own death and mob ragdolls are off");
            Bot a = t.bot("Ada"); t.ticks(5);
            t.run(() -> {
                a.clearInbox();
                t.server.getCommands().performPrefixedCommand(t.server.createCommandSourceStack(), "spawnragdoll Ada");
                Services.body.ragdoll(a.player, RagdollCause.KNOCKDOWN, Vec3.ZERO, 0, null);
            });
            t.ticks(5);
            t.check(t.get(() -> !com.raiiiden.ragdollified.api.RagdollifiedServerApi.isLiveRagdoll(a.player.getId())), "no second, streamed body");
            t.check(t.get(() -> a.received(com.raiiiden.ragdollified.network.RagdollSpawnPacket.class).isEmpty()), "no foreign spawn packets");
        });

        add("ending", 10, 6, (t, w) -> {
            Bot a = w.bot("Ada", 0, 0, 0), b = w.bot("Ben", 4, 0, 4), c = w.bot("Cy", -4, 0, 4); t.ticks(5);
            w.limp(a, RagdollCause.THROWN, new Vec3(0.6, 0.3, 0), 0, null); t.ticks(3);
            t.run(a::disconnect); t.ticks(2);
            t.check(!w.down(a) && t.get(() -> b.last(BodyNet.End.class)) != null, "disconnect removes the body everywhere");
            w.limp(b, RagdollCause.KNOCKDOWN, Vec3.ZERO, 0, null); w.limp(c, RagdollCause.KNOCKDOWN, Vec3.ZERO, 0, null); t.ticks(2);
            t.run(() -> Services.body.clearAll());
            t.check(!w.down(b) && !w.down(c) && t.get(() -> b.player.getForcedPose() == null), "clearAll");
            Bot late = w.bot("Dee", 0, 0, -4);
            w.limp(b, RagdollCause.KNOCKDOWN, Vec3.ZERO, 0, null); t.ticks(2);
            t.run(() -> w.round++); t.ticks(2);
            t.check(!w.down(b), "bodies do not survive their round");
            w.limp(c, RagdollCause.KNOCKDOWN, Vec3.ZERO, 0, null); t.ticks(1);
            Bot later = w.bot("Eve", 2, 0, -4); t.ticks(2);
            t.check(t.get(() -> later.last(BodyNet.Start.class)) != null, "late joiner learns about the body");
            // fatal damage cancels recovery
            t.run(() -> { w.lethal = true; Services.body.clearAll(); });
            w.put(late, 0, 0, 0);
            t.run(() -> w.fill(3, 0, -6, 3, 4, 6, Blocks.IRON_BLOCK.defaultBlockState()));
            w.limp(late, RagdollCause.THROWN, new Vec3(1.3, 0.1, 0), 0, null); w.space(late); t.ticks(30);
            t.check(!w.down(late) && t.get(() -> late.received(BodyNet.End.class).stream().noneMatch(e -> e.recovered())), "died, never recovered");
            t.check(w.at(late).x > 1, "stays where the body was");
        });

        add("no-tunnelling", 12, 8, (t, w) -> {
            t.run(() -> { t.server.tickRateManager().setTickRate(100); w.joined(4, 0, -12, 4, 7, 12, Blocks.GLASS_PANE.defaultBlockState());
                BlockState wall = Blocks.IRON_BLOCK.defaultBlockState(); w.fill(-12, 0, -12, -12, 7, 12, wall); w.fill(-12, 0, -12, 12, 7, -12, wall); w.fill(-12, 0, 12, 12, 7, 12, wall); w.fill(-12, 8, -12, 12, 8, 12, wall); });
            Bot a = w.bot("Ada", 0, 0, 0);
            for (int i = 0; i < 24; i++) {
                double an = (i - 12) * 0.09;
                w.put(a, 1.5 - i * 0.1, 0.2 + i % 4, 0.4); t.ticks(2);
                w.limp(a, RagdollCause.THROWN, new Vec3(Math.cos(an) * 3, 0.1, Math.sin(an) * 3), 0, null);
                for (int k = 0; k < 40; k++) { t.ticks(1); Vec3 p = w.pelvis(a); t.check(p != null && p.x < 4.2, "through the glass at " + p); }
                w.settle(a); t.check(w.stand(a) != null, "stands");
            }
        });

        add("random", 14, 7, BodyTests::random);
    }

    /** A walking client behind a slow, bursty connection: both directions are late, and its packets arrive in lumps, always in order. */
    static final class Lagged {
        final TestCtx t; final World w; final Bot bot; final int half, lump;
        final ArrayDeque<Runnable> out = new ArrayDeque<>(); final ArrayDeque<Integer> due = new ArrayDeque<>();
        Vec3 pos = Vec3.ZERO, walk = Vec3.ZERO; boolean synced = true; int now, teleport = -1, heard;

        Lagged(TestCtx t, World w, Bot bot, int half, int lump) { this.t = t; this.w = w; this.bot = bot; this.half = half; this.lump = lump; }

        void later(Runnable r) { out.add(r); due.add(now + half); }

        /** Starts from an agreed position, as after joining. */
        void sync(Vec3 at) {
            out.clear(); due.clear(); pos = at; synced = true;
            t.run(() -> { var p = bot.last(net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket.class); teleport = p.getId();
                bot.player.connection.handleAcceptTeleportPacket(new net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket(teleport)); });
        }

        void tick() throws InterruptedException {
            now++;
            boolean free = true;
            var p = t.get(() -> bot.last(net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket.class));
            if (p != null && p.getId() != teleport) {
                synced = false; // sent, but still on its way to the client
                if (heard == 0) heard = now + half;
                if (now >= heard) {
                    heard = 0; teleport = p.getId(); synced = true; free = false;
                    pos = new Vec3(p.getX() - X, p.getY() - Y, p.getZ() - Z);
                    int id = teleport;
                    later(() -> bot.player.connection.handleAcceptTeleportPacket(new net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket(id)));
                }
            }
            if (free) pos = pos.add(walk);
            Vec3 at = pos.add(X, Y, Z);
            later(() -> bot.player.connection.handleMovePlayer(new net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos(at.x, at.y, at.z, true)));
            if (now % lump == 0) {
                List<Runnable> batch = new ArrayList<>();
                while (!due.isEmpty() && due.peek() <= now) { due.poll(); batch.add(out.poll()); }
                t.run(() -> batch.forEach(Runnable::run));
            }
            t.ticks(1);
        }
    }

    /** Two sealed rooms full of clutter, split by glass panes, bars and a wall. */
    static void random(TestCtx t, World w) throws Exception {
        Random r = new Random(4242);
        t.run(() -> {
            t.server.tickRateManager().setTickRate(200);
            BlockState wall = Blocks.IRON_BLOCK.defaultBlockState();
            w.fill(-14, 0, -14, 14, 6, -14, wall); w.fill(-14, 0, 14, 14, 6, 14, wall); w.fill(-14, 0, -14, -14, 6, 14, wall); w.fill(14, 0, -14, 14, 6, 14, wall);
            w.fill(-14, 7, -14, 14, 7, 14, wall);
            for (int i = 0; i < 70; i++) {
                int x = r.nextInt(27) - 13, z = r.nextInt(27) - 13;
                if (Math.abs(x) <= 1) continue;
                switch (r.nextInt(9)) {
                    case 0 -> w.fill(x, 0, z, x, 1 + r.nextInt(3), z, wall);
                    case 1 -> w.set(x, 0, z, topSlab());
                    case 2 -> w.set(x, 0, z, stairs(Direction.from2DDataValue(r.nextInt(4))));
                    case 3 -> w.set(x, 0, z, Blocks.OAK_FENCE.defaultBlockState());
                    case 4 -> w.set(x, 1, z, bottomSlab());
                    case 5 -> w.set(x, 0, z, Blocks.OAK_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP));
                    case 6 -> w.set(x, 0, z, Blocks.LANTERN.defaultBlockState());
                    case 7 -> w.set(x, 1, z, topSlab());
                    default -> w.set(x, 0, z, Blocks.CAULDRON.defaultBlockState());
                }
            }
            w.joined(0, 0, -13, 0, 6, -5, Blocks.GLASS_PANE.defaultBlockState());
            w.joined(0, 0, -4, 0, 6, 4, Blocks.IRON_BARS.defaultBlockState());
            w.fill(0, 0, 5, 0, 6, 13, wall);
        });
        Bot[] bots = new Bot[6];
        for (int i = 0; i < bots.length; i++) bots[i] = w.bot("Rnd" + i, i % 2 == 0 ? -4 : 5, 4, i * 2 - 5);
        int throwsDone = 0, fallback = 0, waited = 0; double maxOff = 0, travel = 0;
        for (int round = 0; round < 42; round++) {
            Vec3[] launch = new Vec3[bots.length];
            for (int i = 0; i < bots.length; i++) {
                Bot b = bots[i];
                int side = i % 2 == 0 ? -1 : 1;
                launch[i] = t.get(() -> {
                    for (int tries = 0; tries < 200; tries++) {
                        Vec3 p = new Vec3(X + side * (1.5 + r.nextDouble() * 11.5), Y + r.nextInt(5) + 0.05, Z + r.nextDouble() * 25 - 12.5);
                        if (!w.level.noCollision(b.player, new AABB(p.x - 0.3, p.y, p.z - 0.3, p.x + 0.3, p.y + 1.8, p.z + 0.3))) continue;
                        b.player.teleportTo(p.x, p.y, p.z);
                        double a = r.nextDouble() * Math.PI * 2, v = 0.3 + r.nextDouble() * 1.7;
                        Services.body.ragdoll(b.player, RagdollCause.THROWN, new Vec3(Math.cos(a) * v, r.nextDouble() * 0.7 - 0.2, Math.sin(a) * v), 0, null);
                        return p;
                    }
                    throw new AssertionError("no launch point");
                });
            }
            for (int i = 0; i < bots.length; i++) {
                Bot b = bots[i]; Vec3 from = launch[i]; boolean left = i % 2 == 0;
                if (!w.down(b)) continue;
                w.settle(b);
                Vec3 pelvis = w.pelvis(b), feet = w.stand(b);
                if (feet == null) { // enclosed spot: must resolve on its own without leaving it
                    waited++;
                    for (int k = 0; k < 120 && w.down(b); k++) { pelvis = w.pelvis(b) == null ? pelvis : w.pelvis(b); t.ticks(1); }
                    t.check(!w.down(b), "still stuck at " + pelvis);
                    feet = w.at(b);
                    t.check(feet.subtract(pelvis).horizontalDistance() < 2.05, "left its spot");
                }
                t.check(left ? feet.x < 0.36 : feet.x > 0.64, "wrong side of the partition: " + feet + " from " + from);
                t.check(Math.abs(feet.x) < 13.71 || feet.x > 0 && feet.x < 13.71, "outside: " + feet);
                t.check(feet.y > -0.01 && feet.y < 6, "vertical: " + feet);
                double off = feet.subtract(pelvis).horizontalDistance(), moved = from.subtract(X, Y, Z).distanceTo(feet);
                if (off > 0.25) fallback++; else maxOff = Math.max(maxOff, off);
                if (pelvis.distanceTo(from.subtract(X, Y, Z)) > 2.5) t.check(moved > 0.45, "back at the launch point");
                travel += moved; throwsDone++;
            }
        }
        t.log(throwsDone + " throws, mean displacement " + String.format("%.2f", travel / throwsDone) + ", exact error max " + maxOff + ", legal fallbacks " + fallback + ", waited " + waited);
        t.check(throwsDone >= 200, "enough throws: " + throwsDone);
    }
}

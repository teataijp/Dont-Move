package com.dontmove.dev;

import com.dontmove.alien.*;
import com.dontmove.alien.AlienNet.*;
import com.dontmove.api.*;
import com.dontmove.core.*;
import com.stalker.StalkerMod;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

import java.util.*;

/** T07 timing, T12, T13 and the attack table, on hand-placed blocks with stand-in services. */
public final class AlienTests {
    /** Replaces every service this module talks to, records the calls and restores the real ones afterwards. */
    private static final class Rig implements AutoCloseable {
        final TestCtx t;
        final Map<UUID, Participant> parts = new LinkedHashMap<>();
        final Map<UUID, Integer> drops = new HashMap<>(), taskReleases = new HashMap<>();
        final List<Hit> hits = new ArrayList<>();
        final List<UUID> hitWho = new ArrayList<>();
        final List<String> ragdolls = new ArrayList<>(), listens = new ArrayList<>();
        Vec3 thrown;
        final List<StationService.Vent> vents = new ArrayList<>();
        final Map<BlockPos, net.minecraft.nbt.CompoundTag> data = new HashMap<>();
        final Map<BlockPos, BlockState> undo = new LinkedHashMap<>();
        volatile int base = 5000, since;
        volatile boolean frozen;
        final RoundService r0 = Services.round; final HealthService h0 = Services.health; final BodyService b0 = Services.body; final ItemService i0 = Services.items;
        final TaskService k0 = Services.tasks; final NoiseService n0 = Services.noise; final StationService s0 = Services.station;
        private static int rounds = 9000;
        final int id = ++rounds;

        Rig(TestCtx t) {
            this.t = t;
            t.run(() -> {
                since = t.server.getTickCount();
                Services.round = new RoundService() {
                    @Override public RoundPhase phase() { return RoundPhase.ACTIVE; }
                    @Override public int roundId() { return id; }
                    @Override public int activeTicks() { return now(); }
                    @Override public Participant participant(UUID u) { return parts.get(u); }
                    @Override public Collection<Participant> participants() { return parts.values(); }
                    @Override public boolean isLiving(ServerPlayer p) { Participant q = parts.get(p.getUUID()); return q != null && q.alive; }
                };
                Services.health = new HealthService() {
                    @Override public boolean hurt(ServerPlayer v, Hit h) {
                        Participant q = parts.get(v.getUUID());
                        if (q == null || !q.alive) return false;
                        hits.add(h); hitWho.add(v.getUUID());
                        if (q.health.damage(q.form.creaturePool(), h.hp())) { q.alive = false; Services.alien.release(q.uuid); }
                        return true;
                    }
                };
                Services.body = new BodyService() {
                    @Override public boolean ragdoll(ServerPlayer p, RagdollCause c, Vec3 v, int l, UUID s) { ragdolls.add(c + ":" + p.getGameProfile().getName()); if (c == RagdollCause.THROWN) thrown = v; return true; }
                };
                Services.items = new ItemService() { @Override public void dropAll(ServerPlayer p) { drops.merge(p.getUUID(), 1, Integer::sum); } };
                Services.tasks = new TaskService() { @Override public void releaseAll(UUID p) { taskReleases.merge(p, 1, Integer::sum); } };
                Services.noise = new NoiseService() { @Override public void setListening(UUID a, int n) { listens.add(n + "@" + now()); } };
                Services.station = new StationService() {
                    @Override public boolean isStation(Level l) { return s0.isStation(l); }
                    @Override public List<Vent> vents() { return vents; }
                };
            });
        }
        /** Runs at the very end of every server tick, so lengths are counted in real ticks whatever the test thread is doing. */
        volatile Runnable probe = () -> {};
        final java.util.function.Consumer<net.neoforged.neoforge.event.tick.ServerTickEvent.Post> onTick = e -> { for (Participant q : parts().values()) q.health.tick(); probe.run(); };
        { net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, false, net.neoforged.neoforge.event.tick.ServerTickEvent.Post.class, onTick); }

        private Map<UUID, Participant> parts() { return parts; }
        int now() { return frozen ? base : base + t.server.getTickCount() - since; }
        void clock(int v, boolean freeze) { t.run(() -> { base = v; since = t.server.getTickCount(); frozen = freeze; }); }

        Bot join(String n, Role role, double x, double y, double z) {
            Bot b = t.bot(n);
            t.run(() -> { parts.put(b.id(), new Participant(b.id(), n, role, new HealthPools(20, 40, 60))); place(b, x, y, z); });
            return b;
        }
        void place(Bot b, double x, double y, double z) { b.player.teleportTo(x, y, z); b.player.connection.resetPosition(); b.player.setDeltaMovement(Vec3.ZERO); }
        Participant part(Bot b) { return parts.get(b.id()); }
        void ask(Bot b, Ask a) { t.run(() -> b.send(new AskMsg(id, a, b.player.getYRot(), b.player.getXRot()))); }
        void set(int x, int y, int z, Block b) { BlockPos p = new BlockPos(x, y, z); var be = t.level().getBlockEntity(p); if (undo.putIfAbsent(p, t.level().getBlockState(p)) == null && be != null) data.put(p, be.saveWithFullMetadata(t.level().registryAccess())); t.level().setBlock(p, b.defaultBlockState(), 2); }
        void box(int x0, int y0, int z0, int x1, int y1, int z1, Block b) { t.run(() -> { for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) set(x, y, z, b); }); }
        /** An empty flat hall in place of the plaza furniture; close() restores the deck. */
        void arena() { box(-6, 64, -6, 34, 79, 22, Blocks.AIR); box(-6, 63, -6, 34, 63, 22, Blocks.WHITE_CONCRETE); }
        /** Skips straight to the finished creature. */
        void beast(Bot b) throws InterruptedException {
            ask(b, Ask.MORPH);
            t.until(40, "creature form", () -> Services.alien.isCreature(b.id()));
        }
        @Override public void close() {
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(onTick);
            t.run(() -> {
                Services.alien.clearAll();
                Services.round = r0; Services.health = h0; Services.body = b0; Services.items = i0; Services.tasks = k0; Services.noise = n0; Services.station = s0;
                undo.forEach((p, s) -> t.level().setBlock(p, s, 2));
                data.forEach((p, d) -> { var be = t.level().getBlockEntity(p); if (be != null) be.loadWithComponents(d, t.level().registryAccess()); });
            });
        }
    }

    interface Body { void run(TestCtx t, Rig r) throws Exception; }
    private static void add(String n, Body b) { DevMod.add("alien/" + n, t -> { try (Rig r = new Rig(t)) { r.arena(); b.run(t, r); } }); }
    /** On the authored deck as it is. */
    private static void addOnDeck(String n, Body b) { DevMod.add("alien/" + n, t -> { try (Rig r = new Rig(t)) { b.run(t, r); } }); }

    record Climb(String end, double height, Vec3 from, Vec3 dir) {}

    /** Walks a creature-sized body at the wall on a bearing, attaches and holds forward. Moves p; the caller puts it back. */
    static Climb climb(ServerPlayer p, Room room, double off) {
        Level level = p.level();
        double x = Math.sin(Math.toRadians(Wheel.bearing(room) + off)), z = -Math.cos(Math.toRadians(Wheel.bearing(room) + off)), r0 = room == Room.ATRIUM ? 24 : 40;
        Vec3 dir = new Vec3(x, 0, z);
        var hit = level.clip(new net.minecraft.world.level.ClipContext(new Vec3(x * r0, 65.6, z * r0), new Vec3(x * 58, 65.6, z * 58), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p));
        Vec3 w = hit.getLocation(), at = new Vec3(w.x - x * 2.2, 64, w.z - z * 2.2);
        p.setPos(at); p.refreshDimensions();
        if (hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS || !level.noCollision(p)) return new Climb("skipped", 0, at, dir);
        p.setYRot((float) Math.toDegrees(Math.atan2(-x, z))); p.setXRot(0);
        for (int i = 0; i < 9; i++) p.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(x * .22, -.2, z * .22));
        // furniture deflected the walk: nothing upright in front of the chest, so nothing to attach to
        if (level.noCollision(p, new net.minecraft.world.phys.AABB(p.getX() - .6, p.getY() + .7, p.getZ() - .6, p.getX() + .6, p.getY() + 1.9, p.getZ() + .6).move(x * .4, 0, z * .4))) return new Climb("skipped", 0, at, dir);
        SurfaceMover s = SurfaceMover.attach(p);
        if (s == null) com.dontmove.DontMove.LOG.info("[DMTEST] no hold {} {} at {} facing {} wall {}", room, off, p.position(), dir, w);
        if (s == null) return new Climb("NO-HOLD", 0, p.position(), dir);
        double start = s.feet().y, last = start;
        int idle = 0;
        for (int i = 0; i < 260; i++) {
            String was = s.c + " up " + s.basis.up + " fwd " + s.basis.fwd;
            SurfaceMover.Result q = s.step(p, 1, 0, SurfaceMover.WALK);
            double h = s.feet().y - start;
            if (!SurfaceMover.free(p, s.feet())) com.dontmove.DontMove.LOG.info("[DMTEST] clip {} {} from {} to {} up {}", room, off, was, s.c, s.basis.up);
            if (!SurfaceMover.free(p, s.feet())) return new Climb("CLIPPED", h, at, dir);
            if (q == SurfaceMover.Result.LOST) return new Climb("LOST", h, at, dir);
            if (q == SurfaceMover.Result.LANDED) return new Climb("top", h, at, dir);
            if (s.basis.up.y < -.5) return new Climb("ceiling", h, at, dir);
            idle = Math.abs(s.feet().y - last) < 1e-3 ? idle + 1 : 0;
            last = s.feet().y;
            if (idle > 30) return new Climb("stuck", h, at, dir);
        }
        return new Climb("stuck", last - start, at, dir);
    }

    static int last(Bot b, Act a) { int n = 0; for (ActMsg m : b.received(ActMsg.class)) if (m.act() == a.ordinal()) n++; return n; }

    private static software.bernie.geckolib.cache.object.GeoBone bone(software.bernie.geckolib.cache.object.GeoBone parent, String n, float x, float y, float z) {
        var b = new software.bernie.geckolib.cache.object.GeoBone(parent, n, false, 0.0, false, false);
        b.updatePivot(x, y, z); b.updateScale(1, 1, 1);
        return b;
    }

    public static void register() {
        // Only with a jar whose client mixins were moved to the common list: proves every injection point against the real classes.
        if (Boolean.getBoolean("dontmove.clientmixins")) DevMod.add("alien/client-mixins", t -> {
            List<String> bad = new ArrayList<>();
            for (String c : new String[]{"BoneMath", "BoneMath$Frame", "BoneVisibility", "ClapperAnimatable", "ClapperModel", "Rope", "StalkerCamera", "StalkerVision", "TailPhysics", "TongueRenderer", "ClientEvents", "Morph"}) {
                Class<?> k;
                // defining the class runs the mixins; a missing target or injection point throws here
                try { k = Class.forName("com.stalker.client." + c, false, AlienTests.class.getClassLoader()); }
                catch (Throwable e) { t.log(c + " NOT APPLIED " + e); bad.add(c); continue; }
                if (c.equals("TongueRenderer") && !java.lang.reflect.Modifier.isPublic(k.getModifiers())) bad.add(c);
                try {
                    int merged = 0;
                    for (var m : k.getDeclaredMethods()) if (m.getName().contains("dontmove$")) merged++;
                    if (merged == 0 && !c.equals("BoneMath")) bad.add(c);
                    if (c.equals("BoneMath") && !java.lang.reflect.Modifier.isPublic(k.getModifiers())) bad.add(c);
                    Class.forName(k.getName(), true, k.getClassLoader());
                    t.log(c + " applied, " + merged + " merged, verified");
                } catch (VerifyError e) { t.log(c + " " + e); bad.add(c); }
                catch (Throwable e) { t.log(c + " applied; not initialised here: " + e.getMessage()); }
            }
            Class.forName("com.stalker.network.ClientState");
            // the carrying arm, with the model's real joints, under a bent and turned chest
            var chest = bone(null, "chest", 0, 37.5f, 1.8f);
            chest.updateRotation(0.5f, 0.3f, -0.2f);
            var upper = bone(chest, "upper", 12.2f, 41.6f, 1.6f); var elbow = bone(upper, "elbow", 12.8f, 29.6f, 1.8f); var fore = bone(elbow, "fore", 12.8f, 29.6f, 1.8f);
            var wrist = bone(fore, "wrist", 12.6f, 17.6f, 1.6f); var hand = bone(wrist, "hand", 12.6f, 16.6f, 1.6f);
            for (double[] to : new double[][]{{4, 24, -20}, {-4, 30, -18}, {10, 40, -16}}) {
                com.dontmove.alien.client.ArmReach.solve(upper, elbow, fore, wrist, hand, to);
                double[] palm = com.dontmove.alien.client.ArmReach.at(com.dontmove.alien.mixin.BoneMathAccess.boneMatrix(hand), 12.6, 16.6 - com.dontmove.alien.client.ArmReach.PALM, 1.6);
                for (int i = 0; i < 3; i++) t.near(palm[i], to[i], 0.05, "palm reaches the captive, axis " + i);
            }
            t.check(bad.isEmpty(), "failed " + bad);
        });
        add("t07-initial-lock", (t, r) -> {
            Bot a = r.join("Alma", Role.ALIEN, 0.5, 64, 0.5), c = r.join("Cid", Role.CITIZEN, 4.5, 64, 0.5);
            t.ticks(3);
            r.clock(1, true);
            r.ask(a, Ask.MORPH);
            t.check(!t.get(() -> Services.alien.isTransformed(a.id())), "denied at tick 1");
            r.clock(1199, true);
            r.ask(a, Ask.MORPH);
            t.check(!t.get(() -> Services.alien.isTransformed(a.id())), "denied at 1199");
            t.check(r.drops.isEmpty(), "a refused morph keeps the items");
            r.clock(1200, true);
            r.ask(c, Ask.MORPH);
            t.check(!t.get(() -> Services.alien.isTransformed(c.id())), "citizens never morph");
            r.ask(a, Ask.MORPH);
            t.check(t.get(() -> r.part(a).form) == Form.MORPHING, "accepted at 1200");
        });

        add("t12-morph", (t, r) -> {
            Bot a = r.join("Alma", Role.ALIEN, 0.5, 64, 0.5), c = r.join("Cid", Role.CITIZEN, 6.5, 64, 0.5);
            t.ticks(3);
            t.run(() -> { a.clearInbox(); c.clearInbox(); });
            int[] n = {0};
            t.run(() -> r.probe = () -> { if (r.part(a).form == Form.MORPHING) n[0]++; });
            r.ask(a, Ask.MORPH);
            t.check(r.drops.getOrDefault(a.id(), 0) == 1 && r.taskReleases.getOrDefault(a.id(), 0) == 1, "drops and task release at acceptance");
            r.ask(a, Ask.MORPH); r.ask(a, Ask.CLAW); r.ask(a, Ask.LISTEN);
            float w = t.get(() -> a.player.getBbHeight());
            t.ticks(3);
            t.check(t.get(() -> a.player.getSpeed()) < 0.02, "movement almost stopped");
            t.until(60, "finished", () -> r.part(a).form == Form.CREATURE);
            t.check(n[0] == 29, "the form switches on the 30th tick, was " + (n[0] + 1));
            t.check(w < 2 && t.get(() -> a.player.getBbHeight()) > 2.8f, "hitbox switched on completion");
            t.check(r.drops.get(a.id()) == 1, "dropped once");
            t.check(r.hits.isEmpty(), "no attack during the transition");
            // bots have no negotiated channel, so what everyone sees is asserted on the server fields
            int done = t.get(r::now);
            Participant p = r.part(a);
            t.near(p.minStayUntil, done + 300, 2, "minimum stay starts at completion");
            r.clock(p.minStayUntil - 1, true);
            r.ask(a, Ask.MORPH);
            t.check(p.form == Form.CREATURE, "minimum stay holds");
            r.ask(a, Ask.CLAW);
            t.ticks(14);
            t.check(p.attackLockUntil == r.now() + 200, "attack lock");
            t.run(() -> Services.health.hurt(a.player, Hit.of(16, DamageKind.PISTOL, c.id())));
            r.clock(r.now() + 100, true);
            t.ticks(1);
            t.check(p.damageLockUntil >= r.now() + 198, "damage lock " + p.damageLockUntil);
            t.near(p.health.hp(true), 24, 1e-6, "creature pool only"); t.near(p.health.hp(false), 20, 1e-6, "human pool untouched");
            r.clock(p.damageLockUntil - 1, true);
            r.ask(a, Ask.MORPH);
            t.check(p.form == Form.CREATURE, "damage lock holds after the attack lock ran out");
            r.clock(p.damageLockUntil, true);
            r.ask(a, Ask.MORPH);
            t.check(p.form == Form.REVERTING && p.form.creaturePool(), "reverting");
            t.run(() -> { n[0] = 0; r.probe = () -> { if (p.form == Form.REVERTING) n[0]++; }; });
            t.until(60, "reverted", () -> p.form == Form.HUMAN);
            t.near(n[0], 29, 1, "reversion length");
            t.check(p.form == Form.HUMAN && p.nextMorph == r.now() + 900, "cooldown from completion");
            t.check(t.get(() -> a.player.getBbHeight()) < 2, "human hitbox back");
            t.check(r.drops.get(a.id()) == 1, "reverting drops nothing");
            r.clock(p.nextMorph, true);
            r.beast(a);
            t.run(() -> Services.alien.forceRevert(a.player));
            t.check(p.form == Form.HUMAN && p.nextMorph == r.now() + 900, "taser reverts at once and starts the cooldown");
        });

        add("t12-fit", (t, r) -> {
            r.box(8, 64, 8, 12, 66, 12, Blocks.STONE);
            r.box(9, 64, 10, 11, 64, 10, Blocks.AIR);
            Bot a = r.join("Alma", Role.ALIEN, 10.5, 64, 10.5);
            t.run(() -> { a.physics = false; a.player.setPose(net.minecraft.world.entity.Pose.SWIMMING); });
            t.ticks(2);
            r.ask(a, Ask.MORPH);
            t.check(t.get(() -> r.part(a).form) == Form.HUMAN && r.drops.isEmpty(), "no room, nothing committed");
        });

        add("t12-surfaces", (t, r) -> {
            // closed room, interior 10..17 x 64..69 x 10..17
            r.box(9, 64, 9, 18, 70, 18, Blocks.STONE);
            r.box(10, 64, 10, 17, 69, 17, Blocks.AIR);
            Bot a = r.join("Alma", Role.ALIEN, 14.0, 64, 17.0);
            t.ticks(2);
            r.beast(a);
            t.run(() -> { a.physics = false; a.look(14, 65, 30); a.player.setYRot(0); a.player.setXRot(0); });
            t.ticks(2);
            r.ask(a, Ask.SURFACE);
            SurfaceMover[] m = {t.get(() -> SurfaceMover.attach(a.player))};
            t.check(t.get(() -> r.part(a).locomotion) == Locomotion.SURFACE, "attached to the south wall");
            SurfaceMover s = new SurfaceMover(t.get(() -> a.player.position()), new SurfaceBasis(new Vector3d(0, 0, -1), new Vector3d(0, 1, 0)));
            List<String> seen = new ArrayList<>();
            SurfaceMover.Result res = SurfaceMover.Result.OK;
            for (int i = 0; i < 400 && res == SurfaceMover.Result.OK; i++) {
                res = t.get(() -> {
                    float hx = (float) s.basis.fwd.x, hy = (float) s.basis.fwd.y, hz = (float) s.basis.fwd.z;
                    s.basis.setHeading(new Vector3d(hx, hy, hz));
                    SurfaceMover.Result q = s.step(a.player, 1, 0, SurfaceMover.WALK);
                    a.send(new StepMsg(r.id, hx, hy, hz, 1, 0, false, s.feet()));
                    return q;
                });
                String up = Math.round(s.basis.up.x) + "," + Math.round(s.basis.up.y) + "," + Math.round(s.basis.up.z);
                if (seen.isEmpty() || !seen.get(seen.size() - 1).equals(up)) seen.add(up);
                t.ticks(1);
                Vec3 server = t.get(() -> a.player.position());
                t.check(server.distanceTo(s.feet()) < 0.15, "server follows the prediction at step " + i + ": " + server + " vs " + s.feet());
            }
            t.log("circuit " + seen);
            t.check(seen.equals(List.of("0,0,-1", "0,-1,0", "0,0,1", "0,1,0")), "wall, ceiling, far wall, floor: " + seen);
            t.check(res == SurfaceMover.Result.LANDED && s.basis.fwd.distance(new Vector3d(0, 0, 1)) < 1e-3, "heading matches after the circuit " + s.basis.fwd);
            t.check(t.get(() -> r.part(a).locomotion) == Locomotion.NORMAL, "walking again");
            t.check(t.get(() -> t.level().noCollision(a.player, a.player.getBoundingBox().deflate(1e-3))), "not inside a wall");
        });

        add("t12-convex", (t, r) -> {
            // free-standing pillar 3x3, 5 high: go around its vertical edges and over its top
            r.box(12, 64, 12, 14, 68, 14, Blocks.STONE);
            Bot a = r.join("Alma", Role.ALIEN, 13.5, 64, 11.2);
            t.ticks(2);
            r.beast(a);
            t.run(() -> { a.physics = false; r.place(a, 13.5, 64, 11.2); a.player.setYRot(0); a.player.setXRot(0); });
            r.ask(a, Ask.SURFACE);
            t.check(t.get(() -> r.part(a).locomotion) == Locomotion.SURFACE, "attached to the pillar");
            SurfaceMover s = new SurfaceMover(t.get(() -> a.player.position()), new SurfaceBasis(new Vector3d(0, 0, -1), new Vector3d(0, 1, 0)));
            Set<String> ups = new LinkedHashSet<>();
            t.run(() -> {
                for (int i = 0; i < 90; i++) {
                    if (s.step(a.player, 0, 1, SurfaceMover.WALK) != SurfaceMover.Result.OK) throw new AssertionError("lost the pillar at " + s.feet() + " after " + ups);
                    ups.add(Math.round(s.basis.up.x) + "," + Math.round(s.basis.up.z));
                    if (!SurfaceMover.free(a.player, s.feet())) throw new AssertionError("clipped at " + s.feet());
                }
            });
            t.check(ups.size() == 4, "all four sides visited: " + ups);
            t.run(() -> {
                SurfaceMover.Result q = SurfaceMover.Result.OK;
                for (int i = 0; i < 60 && q == SurfaceMover.Result.OK; i++) q = s.step(a.player, 1, 0, SurfaceMover.WALK);
                if (q != SurfaceMover.Result.LANDED || Math.abs(s.feet().y - 69) > 0.15) throw new AssertionError("over the top: " + q + " " + s.feet());
            });
            // a forged claim through the pillar is refused
            Vec3 before = t.get(() -> a.player.position());
            t.run(() -> a.send(new StepMsg(r.id, 0, 1, 0, 0, 0, false, new Vec3(13.5, 64, 16))));
            t.check(t.get(() -> a.player.position()).distanceTo(before) < 0.2, "teleport claim ignored");
        });

        add("t12-vents", (t, r) -> {
            // ceiling at 72 with two grates, a duct three wide and two high between them, like the real deck
            r.box(8, 72, 8, 24, 75, 14, Blocks.STONE);
            r.box(9, 73, 10, 23, 74, 12, Blocks.AIR);
            t.run(() -> { r.set(10, 72, 11, Blocks.IRON_BLOCK); for (int x = 21; x <= 23; x++) for (int z = 10; z <= 12; z++) r.set(x, 72, z, Blocks.IRON_TRAPDOOR);
                r.vents.add(new StationService.Vent(0, Room.CARGO, new BlockPos(10, 72, 11), new Vec3(10.5, 64, 11.5)));
                r.vents.add(new StationService.Vent(1, Room.WASTE, new BlockPos(22, 72, 11), new Vec3(22.5, 64, 11.5))); });
            Bot a = r.join("Alma", Role.ALIEN, 10.7, 64, 11.4), c = r.join("Cid", Role.CITIZEN, 10.5, 64, 11.5), z = r.join("Zoe", Role.ALIEN, 10.2, 64, 11.5);
            t.ticks(2);
            r.ask(c, Ask.VENT);
            t.check(!t.get(() -> Services.alien.isInVent(c.id())), "citizens cannot enter");
            r.ask(a, Ask.VENT);
            r.ask(z, Ask.VENT);
            t.check(t.get(() -> Services.alien.isInVent(a.id())) && !t.get(() -> Services.alien.isInVent(z.id())), "one body per grate at a time");
            t.ticks(20);
            t.near(t.get(() -> a.player.getY()), 73, 0.05, "resting in the duct");
            t.check(t.get(() -> a.player.getBbHeight()) < 0.7f, "human lies flat");
            t.run(() -> a.walk = new Vec3(0.12, 0, 0));
            t.until(200, "crawl to the second grate", () -> a.player.getX() > 22.2);
            t.run(() -> a.walk = Vec3.ZERO);
            t.check(t.get(() -> t.level().noCollision(a.player, a.player.getBoundingBox().deflate(1e-3))) && t.get(() -> a.player.getY()) >= 72.1, "real duct movement");
            r.ask(a, Ask.VENT);
            t.until(80, "human climbs out", () -> !Services.alien.isInVent(a.id()));
            t.near(t.get(() -> a.player.getY()), 64, 0.05, "standing below");
            // creature form through the same ducts
            r.beast(a);
            t.run(() -> r.place(a, 22.5, 64, 11.5));
            r.ask(a, Ask.VENT);
            t.ticks(22);
            t.check(t.get(() -> Services.alien.isInVent(a.id()) && a.player.getBbHeight() < 1.4), "creature squeezed into the duct");
            t.run(() -> { r.place(c, 22.6, 64, 11.5); r.place(z, 2, 64, 2); });
            t.ticks(2);
            double y0 = t.get(() -> a.player.getY());
            int[] held = {0}; double[] last = {y0}, fall = {0}; StringBuilder trace = new StringBuilder();
            // a real client leaves its body to the server on the way through a grate
            t.run(() -> { a.physics = false; r.probe = () -> { if (Math.abs(a.player.getY() - y0) < 0.001) held[0]++; fall[0] = Math.max(fall[0], last[0] - a.player.getY()); last[0] = a.player.getY(); trace.append(String.format(" %.2f", last[0])); }; a.send(new AskMsg(r.id, Ask.VENT, 0, 0)); });
            t.ticks(12);
            t.near(t.get(() -> a.player.getY()), y0, 0.01, "body waits while the tail hangs out");
            t.check(t.get(() -> t.level().getBlockState(new BlockPos(22, 72, 11)).getValue(net.minecraft.world.level.block.TrapDoorBlock.OPEN)), "louvres open for the tail");
            t.until(30, "body released", () -> a.player.getY() < 72);
            t.check(held[0] == 19, "tail visible for exactly 20 ticks before the body moves: " + (held[0] + 1));
            r.ask(a, Ask.GRAB);
            t.until(30, "caught in passing", () -> Services.alien.isCaptured(c.id()));
            t.until(30, "lands", () -> !Services.alien.isInVent(a.id()) && Math.abs(a.player.getY() - 64) < 0.05);
            t.run(() -> { r.probe = () -> {}; a.physics = true; });
            t.check(fall[0] < .9, "it slides out over the rim without a jump, fastest tick " + fall[0] + trace);
            t.check(!t.get(() -> t.level().getBlockState(new BlockPos(22, 72, 11)).getValue(net.minecraft.world.level.block.TrapDoorBlock.OPEN)), "louvres shut again");
            t.check(t.get(() -> Services.alien.isCaptured(c.id())), "still held after landing");
            r.ask(a, Ask.VENT);
            t.check(!t.get(() -> Services.alien.isInVent(a.id())), "no vent transport while carrying");
            t.run(() -> Services.alien.release(c.id()));
            // sidestep
            r.clock(r.now() + 1000, false);
            t.run(() -> { r.place(a, 22.5, 64, 11.5); r.place(c, 25.5, 64, 11.5); });
            t.ticks(10);
            r.ask(a, Ask.VENT);
            t.ticks(22);
            r.ask(a, Ask.VENT);
            t.until(30, "drop starts", () -> a.player.getY() < 72);
            r.ask(a, Ask.GRAB);
            t.ticks(36);
            t.check(!t.get(() -> Services.alien.isCaptured(c.id())) && Math.abs(t.get(() -> a.player.getY()) - 64) < 0.05, "a sidestep means a normal landing");
            r.ask(a, Ask.GRAB);
            t.ticks(14);
            t.run(() -> r.place(c, 22.5, 64, 13.2));
            t.check(!t.get(() -> Services.alien.isCaptured(c.id())), "the missed grab spent its cooldown");
            // involuntary reversion in a duct
            t.run(() -> r.place(a, 22.5, 64, 11.5));
            t.ticks(10);
            r.ask(a, Ask.VENT);
            t.ticks(22);
            t.check(t.get(() -> Services.alien.isInVent(a.id())), "back inside");
            t.run(() -> Services.alien.forceRevert(a.player));
            t.check(t.get(() -> a.player.position()).distanceTo(new Vec3(22.5, 64, 11.5)) < 0.01 && !t.get(() -> Services.alien.isInVent(a.id())), "released beneath the opening");
            // dying in a duct
            t.ticks(3);
            r.ask(a, Ask.VENT);
            t.ticks(24);
            t.check(t.get(() -> Services.alien.isInVent(a.id())) && t.get(() -> a.player.getY()) > 72, "human form back in the duct");
            t.run(() -> Services.health.hurt(a.player, Hit.of(99, DamageKind.HEAT, null)));
            t.check(t.get(() -> a.player.position()).distanceTo(new Vec3(22.5, 64, 11.5)) < 0.01, "the body is found beneath the opening");
            t.ticks(2);
            t.check(!t.get(() -> Services.alien.isInVent(a.id())) && t.get(() -> a.player.getForcedPose()) == null, "nothing left behind");
        });

        // Every room's outer wall and pillars, climbed the way a player does it: walk up, press Space, hold W.
        addOnDeck("deck-walls", (t, r) -> {
            Bot a = r.join("Alma", Role.ALIEN, 0.5, 64, 0.5);
            Vec3 open = r.s0.spawnAnchors().get(0).pos();
            t.run(() -> r.place(a, open.x, open.y, open.z)); t.ticks(3);
            r.beast(a);
            t.run(() -> a.physics = false);
            Map<String, Integer> n = new TreeMap<>();
            for (Room room : Room.values()) {
                StringBuilder line = new StringBuilder();
                for (double off = -14; off <= 14; off += 1) for (double base : room == Room.ATRIUM ? new double[]{0, 60, 120, 180, 240, 300} : new double[]{0}) {
                    double o = off + base;
                    Climb c = t.get(() -> climb(a.player, room, o));
                    n.merge(c.end, 1, Integer::sum);
                    if (!c.end.equals("skipped")) line.append(String.format(" %.0f:%s+%.0f", o, c.end, c.height));
                }
                t.log(room.name() + line);
            }
            t.log("totals " + n);
            t.check(!n.containsKey("NO-HOLD") && !n.containsKey("CLIPPED") && !n.containsKey("LOST"), "walls that refuse or drop the creature: " + n);
            t.check(n.getOrDefault("ceiling", 0) + n.getOrDefault("top", 0) > 3.5 * n.getOrDefault("stuck", 0), "climbs mostly get somewhere " + n);
        });

        // The authored deck, once the station module is present: every grate must work both ways for both bodies, joined by real ducts.
        addOnDeck("real-vents", (t, r) -> {
            t.run(() -> r.vents.addAll(r.s0.vents()));
            if (r.vents.size() != 13) { t.log("graybox deck without vents, nothing to check"); return; }
            Bot a = r.join("Alma", Role.ALIEN, 0.5, 64, 0.5);
            t.ticks(2);
            List<String> bad = new ArrayList<>();
            for (boolean beast : new boolean[]{false, true}) {
                if (beast) { r.clock(20000, false); Vec3 open = r.s0.spawnAnchors().get(0).pos(); t.run(() -> r.place(a, open.x, open.y, open.z)); t.ticks(3); r.beast(a); }
                t.log((beast ? "creature" : "human") + " pass, problems so far " + bad);
                for (StationService.Vent v : r.vents) {
                    String n = (beast ? "creature " : "human ") + v.room();
                    t.run(() -> r.place(a, v.exit().x, v.exit().y, v.exit().z));
                    t.ticks(8);
                    r.ask(a, Ask.VENT);
                    t.ticks(24);
                    if (!t.get(() -> Services.alien.isInVent(a.id())) || t.get(() -> a.player.getY()) < v.grate().getY() + 0.9) { bad.add(n + " cannot enter, at " + a.player.position()); continue; }
                    if (!t.get(() -> t.level().noCollision(a.player, a.player.getBoundingBox().deflate(1e-3)))) bad.add(n + " stuck in the duct");
                    Vec3 in = t.get(() -> a.player.position());
                    if (v == r.vents.get(0)) {
                        // walk the whole network with this body's own box
                        Set<Integer> met = t.get(() -> {
                            double w = a.player.getBbWidth() / 2, h = a.player.getBbHeight();
                            Set<Long> seen = new HashSet<>(); ArrayDeque<int[]> q = new ArrayDeque<>(); Set<Integer> out = new TreeSet<>();
                            q.add(new int[]{0, 0}); seen.add(0L);
                            while (!q.isEmpty()) {
                                int[] c = q.poll();
                                double x = in.x + c[0] * .5, z = in.z + c[1] * .5;
                                for (StationService.Vent g : r.vents) if (Math.hypot(x - g.grate().getX() - .5, z - g.grate().getZ() - .5) < 0.8) out.add(g.index());
                                for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                                    int i = c[0] + d[0], j = c[1] + d[1];
                                    double X = in.x + i * .5, Z = in.z + j * .5;
                                    if (seen.add((long) i << 32 | j & 0xffffffffL) && t.level().noCollision(a.player, new net.minecraft.world.phys.AABB(X - w, in.y + .01, Z - w, X + w, in.y + h, Z + w))) q.add(new int[]{i, j});
                                }
                            }
                            return out;
                        });
                        if (met.size() != 13) bad.add(n + " reaches only vents " + met);
                    }
                    t.run(() -> r.place(a, in.x, in.y, in.z));
                    t.ticks(8);
                    r.ask(a, Ask.VENT);
                    t.ticks(beast ? 60 : 56);
                    if (t.get(() -> Services.alien.isInVent(a.id())) || t.get(() -> a.player.position()).distanceTo(v.exit()) > 1.2) bad.add(n + " did not come out, at " + a.player.position());
                }
            }
            t.check(bad.isEmpty(), String.join("; ", bad));
        });

        // 0 to 180 ms: the creature sees and aims at where the victim was, and the press arrives late, while the victim walks or sprints off.
        add("grab-latency", (t, r) -> {
            Bot a = r.join("Alma", Role.ALIEN, 0.5, 64, 0.5), c = r.join("Cid", Role.CITIZEN, 0.5, 64, 2.6);
            t.ticks(2);
            r.beast(a);
            StringBuilder out = new StringBuilder();
            int missed = 0;
            for (int lag : new int[]{0, 2, 4}) for (double[] w : new double[][]{{0, 0}, {.215, 0}, {0, .215}, {.15, .15}, {.35, 0}}) for (double miss : new double[]{-12, 12}) {
                r.clock(r.now() + 1000, false);
                t.run(() -> { c.walk = Vec3.ZERO; r.place(a, 0.5, 64, 0.5); r.place(c, 0.5, 64, 2.7); });
                t.ticks(16);
                int[] tick = {0};
                t.run(() -> { r.place(c, 0.5, 64, 2.7); c.walk = new Vec3(w[0], 0, w[1]); a.look(0.5, 65.2, 2.7); a.player.setYRot(a.player.getYRot() + (float) miss); a.player.setYHeadRot(a.player.getYRot());
                    r.probe = () -> { if (++tick[0] == lag + 1) a.send(new AskMsg(r.id, Ask.GRAB, a.player.getYRot(), a.player.getXRot())); }; });
                t.ticks(lag + 14);
                boolean got = t.get(() -> Services.alien.isCaptured(c.id()));
                if (!got) { missed++; out.append(" lag").append(lag * 50).append("ms walk").append(Arrays.toString(w)).append(" aim").append(miss); }
                t.run(() -> { r.probe = () -> {}; Services.alien.release(c.id()); });
            }
            t.log("missed " + missed + " of 30:" + out);
            t.check(!out.toString().contains("[0.0, 0.0]") && missed <= 6, "grabs that should land:" + out);
        });

        add("teleport-off-wall", (t, r) -> {
            r.box(4, 64, 3, 12, 70, 3, Blocks.STONE);
            Bot a = r.join("Alma", Role.ALIEN, 8.5, 64, 2.2);
            t.ticks(2);
            r.beast(a);
            t.run(() -> { r.place(a, 8.5, 64, 2.2); a.player.setYRot(0); a.player.setXRot(0); });
            r.ask(a, Ask.SURFACE);
            t.ticks(5);
            t.check(t.get(() -> AlienServer.INSTANCE.attachedTo(a.id())) != null, "attached");
            t.run(() -> r.place(a, 0.5, 64, 12.5));
            t.ticks(5);
            t.check(t.get(() -> a.player.position()).distanceTo(new Vec3(0.5, 64, 12.5)) < 0.3 && t.get(() -> AlienServer.INSTANCE.attachedTo(a.id())) == null, "a teleport takes the creature off the wall");
        });

        add("t13-struggle", (t, r) -> {
            Bot a = r.join("Alma", Role.ALIEN, 0.5, 64, 0.5), c = r.join("Cid", Role.CITIZEN, 0.5, 64, 2.6);
            t.ticks(2);
            r.beast(a);
            int[] want = {120, 60, 115};
            for (int mode = 0; mode < 3; mode++) {
                int md = mode;
                r.clock(r.now() + 1000, false);
                t.run(() -> { r.place(c, 0.5, 64, 2.6); a.look(0.5, 65, 5); });
                t.ticks(16);
                t.run(() -> r.place(c, 0.5, 64, 2.6));
                int[] n = {0};
                t.run(() -> r.probe = () -> {
                    if (!Services.alien.isCaptured(c.id())) return;
                    n[0]++;
                    if (md == 1) c.send(new StrainMsg(r.id, (byte) (n[0] % 2 * 2 - 1)));
                    if (md == 2) c.send(new StrainMsg(r.id, (byte) -1));
                    if (n[0] == 20 && c.player.position().distanceTo(a.player.position()) > 2.2) throw new AssertionError("carried in front");
                });
                r.ask(a, Ask.GRAB);
                t.until(20, "grab", () -> Services.alien.isCaptured(c.id()));
                t.check(r.part(c).capturedBy.equals(a.id()) && c.id().equals(r.part(a).victim) && r.part(c).locomotion == Locomotion.CAPTURED, "both sides linked");
                t.until(200, "escape", () -> !Services.alien.isCaptured(c.id()));
                t.run(() -> r.probe = () -> {});
                t.log("mode " + md + " escaped after " + n[0]);
                t.near(n[0], want[md], 0, "escape ticks in mode " + md);
                t.check(r.part(c).capturedBy == null && r.part(a).victim == null && r.part(c).locomotion == Locomotion.NORMAL && r.part(a).locomotion == Locomotion.NORMAL, "both sides cleared");
            }
        });

        add("t13-releases", (t, r) -> {
            Bot a = r.join("Alma", Role.ALIEN, 0.5, 64, 0.5), c = r.join("Cid", Role.CITIZEN, 0.5, 64, 2.6);
            t.ticks(2);
            r.beast(a);
            String[] how = {"throw", "taser", "heavy", "light", "same-tick", "one-tick-earlier", "death", "disconnect"};
            for (String h : how) {
                if (!t.get(() -> Services.alien.isCreature(a.id()))) { r.clock(r.now() + 2000, false); r.beast(a); }
                r.clock(r.now() + 2000, false);
                t.ticks(24);
                t.run(() -> { r.place(a, 0.5, 64, 0.5); r.place(c, 0.5, 64, 2.6); a.look(0.5, 65.4, 9); });
                r.probe = () -> {};
                r.ask(a, Ask.GRAB);
                t.until(20, "grab for " + h, () -> Services.alien.isCaptured(c.id()));
                r.ragdolls.clear(); r.thrown = null;
                r.ask(a, Ask.STAB);
                r.ask(a, Ask.MORPH);
                t.check(t.get(() -> r.part(a).form) == Form.CREATURE && r.hits.isEmpty(), "carrying allows nothing but a throw");
                switch (h) {
                    case "throw" -> { r.ask(a, Ask.CLAW); t.ticks(8); t.check(r.ragdolls.equals(List.of("THROWN:Cid")) && r.thrown.z > 1, "thrown once along the aim " + r.ragdolls + r.thrown); }
                    case "taser" -> { t.run(() -> Services.alien.forceRevert(a.player)); t.check(r.part(a).form == Form.HUMAN, "taser"); }
                    case "heavy" -> t.run(() -> Services.alien.stagger(a.player, 1));
                    case "light" -> { t.run(() -> Services.alien.stagger(a.player, 0.5f)); t.check(t.get(() -> Services.alien.isCaptured(c.id())), "a light blow does not free"); t.run(() -> Services.alien.release(a.id())); }
                    case "same-tick" -> {
                        // the throw would let go on exactly the tick the meter fills: the escape wins
                        // asked at 114 the hands would open on tick 120, exactly when the meter fills; the escape is processed first
                        r.probe = () -> { if (AlienServer.INSTANCE.strained(c.id()) == 114) a.send(new AskMsg(r.id, Ask.CLAW, 0, 0)); };
                        t.until(130, "free", () -> !Services.alien.isCaptured(c.id()));
                        t.ticks(8);
                        t.check(r.ragdolls.isEmpty(), "the escape is processed before the throw " + r.ragdolls);
                    }
                    case "one-tick-earlier" -> {
                        r.probe = () -> { if (AlienServer.INSTANCE.strained(c.id()) == 113) a.send(new AskMsg(r.id, Ask.CLAW, 0, 0)); };
                        t.until(130, "free", () -> !Services.alien.isCaptured(c.id()));
                        t.check(r.ragdolls.equals(List.of("THROWN:Cid")), "thrown on tick 119 " + r.ragdolls);
                    }
                    case "death" -> t.run(() -> Services.health.hurt(a.player, Hit.of(99, DamageKind.SHOTGUN, c.id())));
                    default -> { t.run(() -> { r.part(a).alive = true; }); t.run(c::disconnect); }
                }
                t.check(!t.get(() -> Services.alien.isCaptured(c.id())), h + " releases");
                t.check(r.part(c).capturedBy == null && r.part(a).victim == null, h + " clears both sides");
                if (h.equals("death")) { t.ticks(2); t.check(r.part(a).form == Form.HUMAN, "dead creature is a human again"); r.parts.put(a.id(), new Participant(a.id(), "Alma", Role.ALIEN, new HealthPools(20, 40, 60))); r.hits.clear(); }
            }
        });

        add("t13-listen", (t, r) -> {
            Bot a = r.join("Alma", Role.ALIEN, 0.5, 64, 0.5);
            t.ticks(2);
            r.beast(a);
            int[] n = {0};
            boolean[] moved = {false};
            t.run(() -> { r.probe = () -> { if (AlienServer.INSTANCE.listening(a.id()) > 0) { n[0]++; moved[0] |= n[0] > 2 && a.player.getSpeed() != 0; } }; a.send(new AskMsg(r.id, Ask.LISTEN, 0, 0)); });
            t.until(130, "listening ends", () -> AlienServer.INSTANCE.listening(a.id()) == 0);
            t.check(n[0] == 99 && !moved[0], "hears for ticks 1 to 100 and ends on the 100th: " + n[0] + " moved " + moved[0]);
            t.check(r.listens.size() == 1 && r.listens.get(0).startsWith("100@"), "one request for 100 ticks " + r.listens);
            r.ask(a, Ask.LISTEN);
            t.check(r.listens.size() == 1, "cooldown");
        });

        add("attacks", (t, r) -> {
            Bot a = r.join("Alma", Role.ALIEN, 0.5, 64, 0.5), c = r.join("Cid", Role.CITIZEN, 0.5, 64, 2.8), d = r.join("Dot", Role.CITIZEN, 0.5, 64, 12);
            t.ticks(2);
            r.beast(a);
            t.run(() -> { a.look(0.5, 65, 3); r.place(c, 0.5, 64, 2.8); });
            r.ask(a, Ask.CLAW); r.ask(a, Ask.CLAW);
            t.ticks(14);
            t.check(r.hits.size() == 1 && r.hits.get(0).hp() == 6 && r.hits.get(0).kind() == DamageKind.CLAW, "one claw hit " + r.hits);
            r.hits.clear(); r.hitWho.clear();
            t.run(() -> { r.parts.get(c.id()).health.damage(false, 0); r.place(c, 0.5, 64, 5.3); a.look(0.5, 65, 5.3); });
            r.ask(a, Ask.STAB);
            t.ticks(20);
            t.check(r.hits.size() == 1 && r.hits.get(0).hp() == 12, "stab at five blocks " + r.hits);
            r.hits.clear();
            r.parts.put(c.id(), new Participant(c.id(), "Cid", Role.CITIZEN, new HealthPools(20, 40, 60)));
            t.run(() -> { r.place(c, 0.5, 64, 7.5); });
            r.ask(a, Ask.STAB);
            t.check(r.hits.isEmpty(), "stab cooldown");
            r.clock(r.now() + 500, false);
            r.ask(a, Ask.STAB);
            t.ticks(20);
            t.check(r.hits.isEmpty(), "stab stops at five blocks");
            t.run(() -> { r.place(c, 3.2, 64, 0.5); r.place(d, 0.5, 64, -2.5); });
            r.ask(a, Ask.SWEEP);
            t.ticks(22);
            t.check(r.hits.size() == 2 && r.hits.get(0).hp() == 5 && r.ragdolls.size() == 2 && r.ragdolls.get(0).startsWith("KNOCKDOWN"), "sweep hits everyone around once " + r.hits + r.ragdolls);
            r.hits.clear(); r.hitWho.clear();
            t.run(() -> { r.place(a, 0.5, 64, 0.5); r.place(c, 0.5, 64, 6.5); r.place(d, 30, 64, 0); a.look(0.5, 65, 6.5); a.physics = false; });
            r.ask(a, Ask.LUNGE);
            t.ticks(20);
            t.check(r.hits.size() == 1 && r.hits.get(0).hp() == 10, "lunge lands " + r.hits + " at " + a.player.position());
            // a wall between them stops the claws
            r.hits.clear();
            a.physics = true;
            r.box(-2, 64, 2, 3, 68, 2, Blocks.STONE);
            t.run(() -> { r.place(a, 0.5, 64, 0.7); r.place(c, 0.5, 64, 3.4); a.look(0.5, 65, 4); });
            t.ticks(10);
            r.ask(a, Ask.CLAW);
            t.ticks(14);
            t.check(r.hits.isEmpty(), "no hits through walls");
        });

        add("stalker-neutral", (t, r) -> {
            Bot a = r.join("Alma", Role.ALIEN, 0.5, 64, 0.5), c = r.join("Cid", Role.CITIZEN, 3.5, 64, 0.5);
            t.ticks(2);
            t.run(() -> { a.player.setData(StalkerMod.IS_STALKER, true); a.clearInbox(); });
            t.check(!t.get(() -> StalkerMod.isStalker(a.player)), "saved flag has no meaning here");
            t.run(() -> { com.stalker.NoiseHandler.makeNoise(c.player); com.stalker.network.StalkerNetwork.broadcastState(a.player, true); com.stalker.network.StalkerNetwork.sendAllStatesTo(a.player); });
            t.check(t.get(() -> a.received(com.stalker.network.StalkerNetwork.PulsePayload.class).size() + a.received(com.stalker.network.StalkerNetwork.StatePayload.class).size()) == 0, "no Stalker packets");
            t.run(() -> t.server.getCommands().performPrefixedCommand(t.server.createCommandSourceStack(), "stalker become Cid"));
            t.check(!t.get(() -> Services.alien.isTransformed(c.id()) && r.part(c).form != Form.HUMAN), "the command ran without a crash");
        });
    }
}

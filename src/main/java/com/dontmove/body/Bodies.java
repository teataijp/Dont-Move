package com.dontmove.body;

import com.dontmove.DontMove;
import com.dontmove.api.*;
import com.dontmove.core.*;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import javax.annotation.Nullable;

import java.util.*;

/**
 * The single owner of every living ragdoll. Voluntary collapses, impacts, tasers, throws and falls all pass through
 * {@link #ragdoll}, all move through {@link Core}, and all end in {@link #recover} or {@link #retire}.
 */
final class Bodies implements BodyService, Core.Hooks {
    static final boolean DEV = Boolean.getBoolean("dontmove.dev");
    private static final int CRAWL_AFTER = 40;

    private final Map<UUID, Body> bodies = new LinkedHashMap<>();
    private final Map<UUID, Motion> motions = new HashMap<>();
    private int serials;

    // ------------------------------------------------------------------ service

    @Override public boolean ragdoll(ServerPlayer p, RagdollCause cause, Vec3 velocity, int lockTicks, @Nullable UUID source) {
        return start(p, cause, velocity, lockTicks, source, 0);
    }

    @Override public boolean isRagdolled(UUID id) { return bodies.containsKey(id); }
    @Override public @Nullable Vec3 pelvis(UUID id) { Body b = bodies.get(id); return b == null ? null : b.pos; }

    @Override public void impulse(UUID id, Vec3 v) {
        Body b = bodies.get(id);
        if (b != null) { push(b, v); return; }
        ServerPlayer p = online(id);
        if (p == null || !allowed(p, RagdollCause.IMPACT)) return;
        if (v.length() >= DamageCurves.KNOCKDOWN) start(p, RagdollCause.IMPACT, motion(p).velocity().add(v), 0, null, 0);
        else shove(p, v);
    }

    @Override public void clear(UUID id) { Body b = bodies.get(id); if (b != null) retire(b); }
    @Override public void clearAll() { for (Body b : new ArrayList<>(bodies.values())) retire(b); motions.clear(); }

    // ------------------------------------------------------------------ requests

    void onCollapse(ServerPlayer p, BodyNet.Collapse c) {
        if (c.round() != Services.round.roundId() || bodies.containsKey(p.getUUID())) return;
        start(p, RagdollCause.VOLUNTARY, motion(p).bounded(c.vel(), p.position(), !p.level().noCollision(p, p.getBoundingBox().expandTowards(0, -0.1, 0))), 0, null, 0);
    }

    void onRecover(ServerPlayer p, BodyNet.Recover r) {
        Body b = bodies.get(p.getUUID());
        if (b == null || b.serial != r.serial() || r.round() != Services.round.roundId()) return;
        b.queued = true;
        if (!attempt(p.serverLevel(), b))
            Net.to(p, new BodyNet.Ack(b.serial, (byte) (b.stunned() ? BodyNet.ACK_STUNNED : b.blockedTicks > 0 ? BodyNet.ACK_BLOCKED : BodyNet.ACK_MOVING)));
    }

    void onJoin(ServerPlayer p) { for (Body b : bodies.values()) Net.to(p, startPacket(b)); }
    void onLeave(UUID id) { clear(id); motions.remove(id); }

    // ------------------------------------------------------------------ start

    private static boolean allowed(ServerPlayer p, RagdollCause cause) {
        UUID id = p.getUUID();
        RoundPhase phase = Services.round.phase();
        return Services.station.isStation(p.level()) && p.isAlive() && !p.isSpectator() && !p.hasDisconnected() && !p.getAbilities().flying
                && (phase == RoundPhase.LOBBY || phase == RoundPhase.ACTIVE && Services.round.isLiving(p))
                && !Services.round.isGhost(id) && !Services.alien.isTransformed(id) && !Services.alien.isInVent(id)
                && (cause == RagdollCause.THROWN || !Services.alien.isCaptured(id));
    }

    private boolean start(ServerPlayer p, RagdollCause cause, Vec3 v, int lock, @Nullable UUID source, int chain) {
        if (!allowed(p, cause)) return false;
        Body b = bodies.get(p.getUUID());
        v = Core.clamp(v);
        if (b == null) {
            // a taser cuts the legs from under a runner, it does not stop them dead
            if (cause == RagdollCause.TASER && v.lengthSqr() < 1e-6) v = motion(p).velocity().scale(0.7);
            p.stopRiding();
            Services.tasks.releaseAll(p.getUUID());
            b = new Body(p, ++serials, Services.round.roundId(), p.position().add(0, cause == RagdollCause.FALL ? Body.HALF : Math.max(Body.HALF, p.getBbHeight() / 2), 0));
            bodies.put(b.id, b);
            BodyGate.SERVER.add(b.id);
            p.setForcedPose(Pose.SWIMMING); p.setPose(Pose.SWIMMING);
            Participant part = Services.round.participant(b.id);
            if (part != null) { part.bodySerial = b.serial; part.locomotion = Locomotion.RAGDOLL; }
            b.launch(cause, v, source, chain);
        } else if (cause == RagdollCause.VOLUNTARY) {
            return false;
        } else if (relocated(b) || cause == RagdollCause.THROWN || !b.thrown || b.struck) {
            boolean keep = cause == RagdollCause.TASER;
            b.launch(cause, keep ? b.vel.add(v) : v, source, chain);
        } else {
            push(b, v); // hit in mid-throw: still the same throw
        }
        b.lockUntil = Math.max(b.lockUntil, b.age + Math.max(0, lock));
        place(b);
        if (DEV) DontMove.LOG.info("[body] #{} {} release {} cause {} velocity {}", b.serial, p.getScoreboardName(), show(b.release), b.cause, show(b.vel));
        Net.level(p.serverLevel(), startPacket(b));
        return true;
    }

    /** Only a deliberate teleport can separate the player from the body; the body then goes along and starts from rest. */
    private static boolean relocated(Body b) {
        if (b.placed == null || b.player.position().distanceToSqr(b.placed) <= 0.25) return false;
        b.pos = b.player.position().add(0, Body.HALF, 0);
        b.launch(b.cause, Vec3.ZERO, b.source, b.chain);
        b.thrown = false;
        b.placed = b.feet();
        return true;
    }

    private static BodyNet.Start startPacket(Body b) {
        return new BodyNet.Start(b.serial, b.player.getId(), b.id, (byte) b.cause.ordinal(), b.pos, b.vel, b.yaw, Math.max(0, b.lockUntil - b.age));
    }

    private static void push(Body b, Vec3 v) { b.vel = Core.clamp(b.vel.add(v)); b.asleep = false; b.still = 0; }

    // ------------------------------------------------------------------ tick

    void tick(MinecraftServer server) {
        ServerLevel level = server.overworld();
        if (!Services.station.isStation(level)) return;
        for (ServerPlayer p : level.players()) {
            if (bodies.containsKey(p.getUUID())) continue;
            Motion m = motion(p);
            m.sample(p.position());
            falling(p, m);
        }
        if (bodies.isEmpty()) return;
        for (Body b : new ArrayList<>(bodies.values())) if (live(b)) tick(level, b);
    }

    private void falling(ServerPlayer p, Motion m) {
        double drop = m.peakY - p.getY();
        if (drop < 0.6) return;
        boolean landed = !p.level().noCollision(p, p.getBoundingBox().expandTowards(0, -0.1, 0));
        boolean soft = p.isInWater() || p.isPassenger() || p.getAbilities().flying || Services.alien.isTransformed(p.getUUID())
                || Services.alien.isCaptured(p.getUUID()) || Services.alien.isInVent(p.getUUID()); // carried or climbing is not falling
        if (landed || soft) m.peakY = p.getY();
        if (soft || drop < DamageCurves.RAGDOLL_DROP) return;
        // also when this tick's movement already reached the floor: the body then meets it with the speed of the drop
        m.peakY = p.getY();
        Vec3 v = m.velocity();
        double down = DamageCurves.landing(drop);
        if (landed) down = down / 0.98 - 0.08; // the body's first step adds one more tick of gravity
        start(p, RagdollCause.FALL, new Vec3(v.x, -down, v.z), 0, null, 0);
    }

    private void tick(ServerLevel level, Body b) {
        ServerPlayer p = b.player;
        if (p.hasDisconnected() || p.level() != level || b.roundId != Services.round.roundId() || !allowed(p, b.age < 5 ? b.cause : RagdollCause.IMPACT)) { retire(b); return; }
        relocated(b);
        b.age++;
        b.pairs.values().removeIf(until -> until < b.age);
        Core.step(level, b, this);
        if (!live(b)) return;
        if (b.pos.y < level.getMinBuildHeight() - 8) { lost(level, b); return; }
        if (b.thrown && !b.struck && b.landed && b.calm()) finishThrow(b);
        place(b);
        scrape(b);
        if (++b.pendingTicks >= 20) flush(b);
        if (b.queued && attempt(level, b)) return;
        if (!b.asleep || b.age % 10 == 0)
            Net.level(level, new BodyNet.Frame(b.serial, b.id, ++b.sequence, b.pos, b.vel, b.yaw, (byte) ((b.grounded ? BodyNet.GROUNDED : 0) | (b.asleep ? BodyNet.ASLEEP : 0))));
    }

    /** Voice, hits, noise, hazards and chunk loading all read the hidden player, so it goes wherever the pelvis goes. */
    private static void place(Body b) {
        ServerPlayer p = b.player;
        Vec3 f = b.feet();
        p.setPos(f.x, f.y, f.z);
        b.placed = f;
        p.setDeltaMovement(b.vel);
        p.setOnGround(b.grounded);
        p.resetFallDistance();
        if (p.connection instanceof BodyGate.Link link) { link.dontmove$yieldToBody(); p.connection.resetPosition(); }
        if (!b.asleep) p.serverLevel().getChunkSource().move(p);
    }

    private void lost(ServerLevel level, Body b) {
        ServerPlayer p = b.player;
        if (Services.round.phase() == RoundPhase.ACTIVE) Services.health.hurt(p, new Hit(1000, DamageKind.HAZARD, attacker(b), Vec3.ZERO, false));
        if (!live(b)) return;
        retire(b);
        List<StationService.Anchor> home = Services.station.lobbyAnchors();
        if (Services.round.phase() == RoundPhase.LOBBY && !home.isEmpty()) {
            StationService.Anchor a = home.get(Math.floorMod(b.serial, home.size()));
            p.connection.teleport(a.pos().x, a.pos().y, a.pos().z, a.yaw(), 0);
            motion(p).reset();
        }
    }

    // ------------------------------------------------------------------ contacts

    @Override public boolean live(Body b) { return bodies.get(b.id) == b; }

    @Override public void contact(Body b, Vec3 into, double speed) {
        boolean floor = into.y < -0.7;
        fx(b, speed);
        double hp = 0;
        DamageKind kind = floor ? DamageKind.FALL : DamageKind.COLLISION;
        if (b.thrown && !b.struck) {
            if (speed < (floor ? DamageCurves.THROW_FLOOR : DamageCurves.THROW_WALL)) return;
            hp = Math.max(DamageCurves.thrown(b.travelled, speed), into.y < 0 ? DamageCurves.fall(-into.y * speed) : 0); // thrown off a balcony: the worse of the two, never both
            kind = DamageKind.THROW_IMPACT;
            finishThrow(b);
        } else if (!b.hurtBefore || b.age - b.hurtTick >= 10 && (floor ? b.peakY - b.pos.y >= 2.5 : b.travelled - b.hurtTravel >= 3)) {
            hp = DamageCurves.fall(speed);
        }
        if (hp > 0) episode(b);
        if (speed >= DamageCurves.EJECT) eject(b, into, speed);
        hurt(b.player, hp, kind, attacker(b), b.vel);
    }

    private static void episode(Body b) { b.hurtBefore = true; b.hurtTick = b.age; b.hurtTravel = b.travelled; }

    private void finishThrow(Body b) {
        b.struck = true;
        episode(b);
        stat(b.id, Stat.THROW_TRAVEL, b.travelled);
        if (DEV) DontMove.LOG.info("[body] #{} first impact {} after {} blocks", b.serial, show(b.pos), String.format(Locale.ROOT, "%.2f", b.travelled));
    }

    private void eject(Body b, Vec3 into, double speed) {
        if (b.ejected || b.voluntary()) return;
        b.ejected = true;
        Services.items.ejectVisible(b.player, new Vec3(-into.x * 0.2 + b.vel.x * 0.5, 0.22, -into.z * 0.2 + b.vel.z * 0.5));
    }

    /** One hit per pair until they have separated, whoever moved into whom. */
    @Override public void sweepPlayers(Body b, Vec3 from, Vec3 to) {
        for (ServerPlayer o : b.player.serverLevel().players()) {
            if (o == b.player || o.position().distanceToSqr(from) > 36) continue;
            UUID id = o.getUUID();
            Body ob = bodies.get(id);
            AABB box = (ob != null ? ob.box() : o.getBoundingBox()).inflate(Body.HALF);
            boolean inside = box.contains(from);
            if (!inside && box.clip(from, to).isEmpty()) continue;
            if (!solid(o)) continue;
            Integer known = b.pairs.get(id);
            if (known != null || inside && b.travelled < 0.05 || id.equals(b.source) && b.travelled < 2) { b.pairs.put(id, b.age + 10); continue; }
            Vec3 ov = ob != null ? ob.vel : motion(o).velocity();
            AABB real = ob != null ? ob.box() : o.getBoundingBox();
            Vec3 n = new Vec3(clamp(from.x, real.minX, real.maxX) - from.x, clamp(from.y, real.minY, real.maxY) - from.y, clamp(from.z, real.minZ, real.maxZ) - from.z);
            if (n.lengthSqr() < 1e-6) n = to.subtract(from);
            if (n.lengthSqr() < 1e-9) continue;
            n = n.normalize();
            double vn = b.vel.subtract(ov).dot(n);
            if (vn < DamageCurves.BRUSH) continue;
            b.pairs.put(id, b.age + 10);
            if (ob != null) ob.pairs.put(b.id, ob.age + 10);
            collide(b, o, ob, ov, n, vn);
            return;
        }
    }

    private void collide(Body b, ServerPlayer o, @Nullable Body ob, Vec3 ov, Vec3 n, double vn) {
        UUID culprit = b.source != null ? b.source : b.voluntary() ? b.id : null;
        fx(b, vn);
        double self = DamageCurves.collision(vn, b.chain), other = self;
        DamageKind kind = DamageKind.COLLISION;
        if (b.thrown && !b.struck && vn >= DamageCurves.THROW_WALL) {
            self = Math.max(self, DamageCurves.thrown(b.travelled, vn) * 0.5); // a person is softer than a wall
            kind = DamageKind.THROW_IMPACT;
            finishThrow(b);
        } else if (self > 0) episode(b);
        stat(b.id, Stat.SECONDARY_HITS, 1);
        Vec3 before = b.vel;
        if (vn >= DamageCurves.EJECT) eject(b, n, vn);
        if (Services.alien.isTransformed(o.getUUID())) {
            b.vel = b.vel.subtract(n.scale(1.25 * vn));
            Services.alien.stagger(o, (float) (vn / 0.8));
            hurt(o, other, DamageKind.COLLISION, culprit, n.scale(vn * 0.2));
        } else {
            // equal masses, mostly inelastic, so every link of a chain has less energy than the last
            Vec3 j = n.scale(0.6 * vn);
            b.vel = b.vel.subtract(j);
            b.asleep = false;
            hurt(o, other, DamageKind.COLLISION, culprit, Vec3.ZERO); // the momentum is applied below, once
            if (ob != null) {
                if (live(ob)) { push(ob, j); ob.chain = Math.max(ob.chain, b.chain + 1); if (ob.source == null) ob.source = culprit; }
            } else if (vn >= DamageCurves.KNOCKDOWN && b.chain < DamageCurves.MAX_CHAIN && start(o, RagdollCause.KNOCKDOWN, ov.add(j).add(0, 0.08, 0), 0, culprit, b.chain + 1)) {
                Body fresh = bodies.get(o.getUUID());
                if (fresh != null) fresh.pairs.put(b.id, 10);
            } else if (solid(o)) shove(o, ov.add(j.scale(0.8)));
        }
        if (live(b)) hurt(b.player, self, kind, attacker(b), before);
    }

    private static boolean solid(ServerPlayer o) {
        UUID id = o.getUUID();
        return o.isAlive() && !o.isSpectator() && !Services.round.isGhost(id) && !Services.alien.isInVent(id) && !Services.alien.isCaptured(id)
                && (Services.round.phase() != RoundPhase.ACTIVE || Services.round.isLiving(o));
    }

    private static void shove(ServerPlayer p, Vec3 v) { p.connection.send(new ClientboundSetEntityMotionPacket(p.getId(), new Vec3(v.x, Math.max(v.y, 0.05), v.z))); }

    private static void hurt(ServerPlayer p, double hp, DamageKind kind, @Nullable UUID attacker, Vec3 impulse) {
        hp *= Services.round.settings().get(Setting.IMPACT_DAMAGE);
        if (hp < 0.25 || Services.round.phase() != RoundPhase.ACTIVE) return;
        Services.health.hurt(p, new Hit((float) hp, kind, p.getUUID().equals(attacker) ? null : attacker, impulse, false));
    }

    private static @Nullable UUID attacker(Body b) { return b.id.equals(b.source) ? null : b.source; }

    private static void fx(Body b, double speed) {
        if (b.age - b.fxTick < 4 && speed < 0.6) return;
        b.fxTick = b.age;
        ServerLevel level = b.player.serverLevel();
        float pitch = 0.92f + level.random.nextFloat() * 0.16f;
        Sfx.play(level, b.pos, speed >= DamageCurves.EJECT ? "body.impact" : "body.thud", (float) Math.min(1, 0.25 + speed * 0.8), pitch);
        Services.noise.player(b.player, NoiseKind.IMPACT, (float) Math.max(0.3, Math.min(1.25, speed / 0.8)));
    }

    private static void scrape(Body b) {
        if (!b.grounded || b.asleep || b.age % 8 != 0 || b.vel.horizontalDistanceSqr() < 0.08 * 0.08) return;
        Sfx.play(b.player.level(), b.pos, "body.scrape", (float) Math.min(0.7, 0.2 + b.vel.horizontalDistance()), 0.9f + b.player.getRandom().nextFloat() * 0.2f);
        Services.noise.player(b.player, NoiseKind.WALK, 0.8f);
    }

    // ------------------------------------------------------------------ end

    private boolean attempt(ServerLevel level, Body b) {
        if (b.stunned() || !b.calm() || b.age < b.retryAt) return false;
        Recovery.Spot s = Recovery.find(level, b, b.blockedTicks >= CRAWL_AFTER);
        if (s != null) { recover(level, b, s); return true; }
        if (b.blockedTicks == 0) {
            Net.to(b.player, new BodyNet.Ack(b.serial, (byte) BodyNet.ACK_BLOCKED));
            if (DEV) DontMove.LOG.info("[body] #{} no legal standing point near {} ({}), retrying", b.serial, show(b.pos), b.trapped ? "penetrating" : "enclosed");
        }
        b.blockedTicks += 5; b.retryAt = b.age + 5;
        return false;
    }

    /** One transaction: remove the record, stand the player on the spot, tell everyone the reliable final transform. */
    private void recover(ServerLevel level, Body b, Recovery.Spot s) {
        ServerPlayer p = b.player;
        if (DEV) DontMove.LOG.info("[body] #{} pelvis {} support {} stands {} as {} moved {}{}", b.serial, show(b.pos),
                level.getBlockState(net.minecraft.core.BlockPos.containing(s.feet().x, s.feet().y - 0.05, s.feet().z)).getBlock().getDescriptionId(), show(s.feet()), s.pose(),
                String.format(Locale.ROOT, "%.3f", s.displacement()), s.why() == null ? "" : " because " + s.why());
        release(b, s.feet(), s.pose(), true);
        Sfx.play(level, s.feet(), "body.getup", 0.5f, 1);
        Services.noise.player(p, NoiseKind.CROUCH, 1);
    }

    /** Removes the body without standing it up. The player stays where the body was. */
    private void retire(Body b) { release(b, b.feet(), b.player.isAlive() ? Pose.STANDING : b.player.getPose(), false); }

    private void release(Body b, Vec3 feet, Pose pose, boolean recovered) {
        if (!bodies.remove(b.id, b)) return;
        BodyGate.SERVER.remove(b.id);
        flush(b);
        ServerPlayer p = b.player;
        Participant part = Services.round.participant(b.id);
        if (part != null && part.bodySerial == b.serial) {
            part.bodySerial = -1;
            if (part.locomotion == Locomotion.RAGDOLL) part.locomotion = Locomotion.NORMAL;
        }
        p.setForcedPose(null);
        if (recovered) p.setPose(pose);
        p.setDeltaMovement(Vec3.ZERO);
        p.resetFallDistance();
        p.yBodyRot = p.yBodyRotO = b.yaw;
        Net.level(p.serverLevel(), new BodyNet.End(b.serial, b.id, recovered, feet, b.yaw, (byte) pose.ordinal()));
        if (!p.hasDisconnected()) {
            p.connection.teleport(feet.x, feet.y, feet.z, p.getYRot(), p.getXRot(), EnumSet.of(RelativeMovement.X_ROT, RelativeMovement.Y_ROT));
            p.setOnGround(true);
        }
        motion(p).reset();
    }

    private static void flush(Body b) {
        if (b.pendingTicks > 0) {
            stat(b.id, Stat.RAGDOLL_TICKS, b.pendingTicks);
            if (b.voluntary()) stat(b.id, Stat.VOLUNTARY_RAGDOLL_TICKS, b.pendingTicks);
        }
        b.pendingTicks = 0;
    }

    // ------------------------------------------------------------------ helpers

    private Motion motion(ServerPlayer p) { return motions.computeIfAbsent(p.getUUID(), k -> { Motion m = new Motion(); m.reset(); return m; }); }
    private static @Nullable ServerPlayer online(UUID id) {
        MinecraftServer s = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        return s == null ? null : s.getPlayerList().getPlayer(id);
    }
    private static void stat(@Nullable UUID id, Stat s, double v) {
        if (id != null && v > 0 && Services.round.phase() == RoundPhase.ACTIVE) Services.round.stat(id, s, v);
    }
    private static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }
    private static String show(Vec3 v) { return String.format(Locale.ROOT, "(%.3f, %.3f, %.3f)", v.x, v.y, v.z); }

    /** Dev fixtures only. */
    @Nullable Body body(UUID id) { return bodies.get(id); }
}

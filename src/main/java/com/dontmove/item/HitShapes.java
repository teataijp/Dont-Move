package com.dontmove.item;

import com.dontmove.api.Participant;
import com.dontmove.api.Services;
import com.dontmove.core.RoundPhase;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Body and head regions with a short history, so shots land where the shooter saw the target. */
final class HitShapes {
    private HitShapes() {}
    private static final int DEPTH = 12;
    /** head is null for a ragdoll, whose limbs are posed on clients. */
    record Shape(AABB body, @Nullable AABB head) {}
    private static final class Track { final Shape[] ring = new Shape[DEPTH]; int tick = -1; Vec3 pos = Vec3.ZERO, vel = Vec3.ZERO; }
    private static final Map<UUID, Track> TRACKS = new HashMap<>();
    private static int now;

    /** kind as in ItemNet.Shot. */
    record Trace(Vec3 end, int kind, double dist, @Nullable ServerPlayer player, boolean head, @Nullable PropEntity prop, @Nullable BlockHitResult block) {}

    static void record(List<ServerPlayer> players) {
        now++;
        for (ServerPlayer p : players) {
            Track t = TRACKS.computeIfAbsent(p.getUUID(), k -> new Track());
            Vec3 pos = p.position(), d = pos.subtract(t.pos);
            t.vel = t.tick == now - 1 && d.lengthSqr() < 4 ? d : Vec3.ZERO;
            t.pos = pos; t.tick = now; t.ring[now % DEPTH] = shape(p);
        }
        if (now % 200 == 0) TRACKS.values().removeIf(t -> t.tick < now - 100);
    }

    static Vec3 velocity(ServerPlayer p) { Track t = TRACKS.get(p.getUUID()); return t == null ? Vec3.ZERO : t.vel; }

    static Shape shape(ServerPlayer p) {
        Vec3 pelvis = Services.body.isRagdolled(p.getUUID()) ? Services.body.pelvis(p.getUUID()) : null;
        if (pelvis != null) return new Shape(new AABB(pelvis.x - .5, pelvis.y - .32, pelvis.z - .5, pelvis.x + .5, pelvis.y + .32, pelvis.z + .5), null);
        AABB b = p.getBoundingBox();
        if (creature(p)) {
            Vec3 e = p.getEyePosition(), f = Vec3.directionFromRotation(0, p.getYRot());
            return new Shape(b, AABB.ofSize(e.add(f.scale(.3)), .74, .74, .74));
        }
        double cx = (b.minX + b.maxX) / 2, cz = (b.minZ + b.maxZ) / 2, top = b.maxY;
        AABB head = new AABB(cx - .25, top - .47, cz - .25, cx + .25, top + .03, cz + .25);
        return new Shape(new AABB(b.minX, b.minY, b.minZ, b.maxX, top - .47, b.maxZ), head);
    }

    static boolean creature(ServerPlayer p) {
        Participant q = Services.round.participant(p.getUUID());
        return q != null && q.form.creaturePool() || Services.alien.isCreature(p.getUUID());
    }

    /** Living bodies that can be struck now. Practice hits in the shuttle react but never damage. */
    static boolean target(ServerPlayer p) {
        if (p.isSpectator() || !p.isAlive() || Services.alien.isInVent(p.getUUID())) return false;
        RoundPhase ph = Services.round.phase();
        return ph == RoundPhase.ACTIVE ? Services.round.isLiving(p) : ph == RoundPhase.LOBBY;
    }

    static Shape at(ServerPlayer p, int rewind) {
        Track t = TRACKS.get(p.getUUID());
        if (t == null || t.tick != now) return shape(p);
        Shape s = t.ring[Math.floorMod(now - rewind, DEPTH)];
        // a teleport or a fresh join must not leave a ghost target behind
        return s != null && s.body.getCenter().distanceToSqr(shape(p).body.getCenter()) < 9 ? s : shape(p);
    }

    static int rewind(ServerPlayer shooter) { return Math.max(0, Math.min(8, Math.round(shooter.connection.latency() / 50f) + (shooter.connection.latency() > 0 ? 2 : 0))); }

    /** First surface along a ray: wall, body part or loose object. */
    static Trace trace(ServerLevel level, @Nullable ServerPlayer shooter, Vec3 from, Vec3 dir, double max, double grow, int rewind) {
        Vec3 to = from.add(dir.scale(max));
        BlockHitResult b = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter != null ? net.minecraft.world.phys.shapes.CollisionContext.of(shooter) : net.minecraft.world.phys.shapes.CollisionContext.empty()));
        double best = max; Vec3 end = to; int kind = 6; ServerPlayer who = null; boolean head = false; PropEntity prop = null;
        if (b.getType() != HitResult.Type.MISS) { end = b.getLocation(); best = end.distanceTo(from); kind = b.getDirection().get3DDataValue(); }
        for (ServerPlayer p : level.players()) {
            if (p == shooter || !target(p) || p.distanceToSqr(from) > (max + 6) * (max + 6)) continue;
            Shape s = at(p, rewind);
            double db = hit(s.body, from, to, grow), dh = s.head == null ? 1e9 : hit(s.head, from, to, 0);
            double d = Math.min(db, dh);
            if (d < best) { best = d; who = p; head = dh <= db; kind = 7; }
        }
        AABB ray = new AABB(from, from.add(dir.scale(best))).inflate(.6);
        for (PropEntity e : level.getEntitiesOfClass(PropEntity.class, ray, PropEntity::solid)) {
            double d = hit(e.getBoundingBox(), from, to, .02 + grow * .5);
            if (d < best) { best = d; prop = e; who = null; head = false; kind = 8; }
        }
        return new Trace(kind == 7 || kind == 8 ? from.add(dir.scale(best)) : end, kind, best, who, head, prop, kind < 6 ? b : null);
    }

    private static double hit(AABB a, Vec3 from, Vec3 to, double grow) {
        if (grow != 0) a = a.inflate(grow);
        if (a.contains(from)) return 0;
        return a.clip(from, to).map(v -> v.distanceTo(from)).orElse(1e9);
    }

    static void clear() { TRACKS.clear(); }
}

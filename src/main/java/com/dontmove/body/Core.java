package com.dontmove.body;

import com.dontmove.core.DamageCurves;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The authoritative swept body: one 0.6 cube with gravity, bounces, friction and tipping over edges. */
final class Core {
    static final double MAX_SPEED = 3, SUBSTEP = 0.2;
    private static final double GRAVITY = 0.08, BOUNCE_FLOOR = 0.28, BOUNCE_WALL = 0.3, LOW_STEP = 0.26;
    private static final double[][] RING = new double[8][];
    static { for (int i = 0; i < 8; i++) RING[i] = new double[]{Math.cos(i * Math.PI / 4), Math.sin(i * Math.PI / 4)}; }

    interface Hooks {
        /** The body hit something solid. into is the unit direction it was travelling, speed the incoming normal speed. */
        void contact(Body b, Vec3 into, double speed);
        /** Tests this segment against other people. May change b.vel. */
        void sweepPlayers(Body b, Vec3 from, Vec3 to);
        boolean live(Body b);
    }

    private Core() {}

    static void step(ServerLevel level, Body b, Hooks hooks) {
        // an unloaded chunk has no floor: wait for it instead of falling through
        if (level.getChunkSource().getChunkNow(BlockPos.containing(b.pos).getX() >> 4, BlockPos.containing(b.pos).getZ() >> 4) == null) return;
        if (!b.asleep) {
            b.vel = clamp(new Vec3(b.vel.x * 0.99, (b.vel.y - GRAVITY) * 0.98, b.vel.z * 0.99));
        }
        Space space = new Space(level, b.player, b.box().expandTowards(b.vel).inflate(1));
        unstick(b, space);
        if (b.trapped) return;
        carry(level, b, space);
        if (b.asleep) {
            if (space.drop(b.box(), 0.05) < 0.04) return;
            b.asleep = false; b.still = 0;
        }
        Vec3 start = b.pos;
        double speed = b.vel.length();
        int n = Math.max(1, (int) Math.ceil(speed / SUBSTEP));
        for (int i = 0; i < n; i++) {
            hooks.sweepPlayers(b, b.pos, b.pos.add(b.vel.scale(1.0 / n)));
            if (!hooks.live(b)) return;
            advance(b, space, b.vel.scale(1.0 / n), hooks);
            if (!hooks.live(b)) return;
        }
        b.peakY = Math.max(b.peakY, b.pos.y);
        b.grounded = b.vel.y <= 0.05 && space.drop(b.box(), 0.03) < 0.029;
        boolean tipping = false;
        if (b.grounded) {
            b.landed = true;
            tipping = tip(b, space);
            brake(level, b);
        }
        turn(b);
        boolean moving = b.pos.distanceToSqr(start) > 0.004 * 0.004;
        b.still = b.grounded && !moving ? b.still + 1 : 0;
        if (b.still >= (tipping ? 20 : 4)) { b.asleep = true; b.vel = Vec3.ZERO; }
    }

    static Vec3 clamp(Vec3 v) {
        double l = v.length();
        if (!(l < 1e6)) return Vec3.ZERO;
        return l > MAX_SPEED ? v.scale(MAX_SPEED / l) : v;
    }

    private static void advance(Body b, Space space, Vec3 d, Hooks hooks) {
        AABB box = b.box();
        Vec3 m = space.move(box, d);
        boolean bx = Math.abs(m.x - d.x) > 1e-6, by = Math.abs(m.y - d.y) > 1e-6, bz = Math.abs(m.z - d.z) > 1e-6;
        if ((bx || bz) && b.vel.y <= 0.1 && d.horizontalDistanceSqr() > 0.001) {
            // carpets, thresholds and door sills must not stop a sliding body
            double up = space.move(box, new Vec3(0, LOW_STEP, 0)).y;
            AABB lifted = box.move(0, up, 0);
            Vec3 over = space.move(lifted, new Vec3(d.x, 0, d.z));
            if (over.horizontalDistance() > m.horizontalDistance() + 0.01) {
                double down = space.drop(lifted.move(over), up - Math.min(0, m.y));
                if (down < up - 1e-6 && space.free(lifted.move(over.x, -down, over.z))) {
                    m = new Vec3(over.x, up - down, over.z);
                    bx = Math.abs(m.x - d.x) > 1e-6; bz = Math.abs(m.z - d.z) > 1e-6; by = true;
                    b.vel = new Vec3(b.vel.x * 0.92, b.vel.y, b.vel.z * 0.92);
                }
            }
        }
        b.pos = b.pos.add(m);
        b.travelled += m.length();
        if (!bx && !by && !bz) return;
        Vec3 v = b.vel, hit = new Vec3(bx ? v.x : 0, by ? v.y : 0, bz ? v.z : 0);
        double speed = hit.length();
        if (by) {
            double in = Math.abs(v.y), t = v.horizontalDistance(), keep = t < 1e-6 ? 1 : Math.max(0.5, 1 - 0.4 * in / t);
            boolean floor = v.y < 0;
            v = new Vec3(v.x * (in > 0.12 ? keep : 1), in > 0.2 ? -v.y * BOUNCE_FLOOR : 0, v.z * (in > 0.12 ? keep : 1));
            if (floor) b.contactTick = b.age;
        }
        if (bx) v = new Vec3(Math.abs(v.x) > 0.15 ? -v.x * BOUNCE_WALL : 0, v.y, v.z * 0.9);
        if (bz) v = new Vec3(v.x * 0.9, v.y, Math.abs(v.z) > 0.15 ? -v.z * BOUNCE_WALL : 0);
        b.vel = v;
        if (speed >= DamageCurves.BRUSH) hooks.contact(b, hit.scale(1 / speed), speed);
        if (by && hit.y < 0) b.peakY = b.pos.y;
    }

    private static void unstick(Body b, Space space) {
        if (space.free(b.box())) { b.trapped = false; return; }
        Vec3 push = space.pushOut(b.box(), 0.85);
        if (push == null) { b.trapped = true; b.vel = Vec3.ZERO; return; }
        b.trapped = false; b.asleep = false; b.still = 0;
        b.pos = b.pos.add(push);
        // whatever shoved us keeps shoving: take on its speed along the push
        Vec3 n = push.normalize();
        double along = b.vel.dot(n), want = Math.min(0.12, push.length());
        if (along < want) b.vel = b.vel.add(n.scale(want - along));
    }

    /** Riding a crane, lift or cart. */
    private static void carry(ServerLevel level, Body b, Space space) {
        if (!b.grounded) return;
        AABB below = new AABB(b.pos.x - Body.HALF, b.pos.y - Body.HALF - 0.08, b.pos.z - Body.HALF, b.pos.x + Body.HALF, b.pos.y - Body.HALF + 0.05, b.pos.z + Body.HALF);
        for (Entity e : level.getEntities(b.player, below, Entity::canBeCollidedWith)) {
            Vec3 d = new Vec3(e.getX() - e.xo, Math.min(0, e.getY() - e.yo), e.getZ() - e.zo);
            if (d.lengthSqr() < 1e-8 || d.lengthSqr() > 1) continue;
            b.pos = b.pos.add(space.move(b.box(), d));
            return;
        }
    }

    /** A body balanced past an edge slides off it. That is what makes it tumble down a staircase instead of parking on a corner. */
    private static boolean tip(Body b, Space space) {
        if (space.drop(pad(b, 0, 0, 0.05), 0.1) < 0.09) return false;
        double x = 0, z = 0;
        for (double[] r : RING) if (space.drop(pad(b, r[0] * 0.22, r[1] * 0.22, 0.08), 0.1) >= 0.09) { x += r[0]; z += r[1]; }
        double l = Math.hypot(x, z);
        if (l < 0.5) return false;
        b.vel = b.vel.add(x / l * 0.045, 0, z / l * 0.045);
        b.still = Math.min(b.still, 19);
        return true;
    }

    private static AABB pad(Body b, double dx, double dz, double half) {
        double y = b.pos.y - Body.HALF;
        return new AABB(b.pos.x + dx - half, y, b.pos.z + dz - half, b.pos.x + dx + half, y + 0.1, b.pos.z + dz + half);
    }

    private static void brake(ServerLevel level, Body b) {
        double t = b.vel.horizontalDistance();
        if (t < 1e-9) return;
        BlockPos under = BlockPos.containing(b.pos.x, b.pos.y - Body.HALF - 0.1, b.pos.z);
        double grip = Math.max(0.1, Math.min(1, (1 - level.getBlockState(under).getFriction(level, under, b.player)) / 0.4));
        double keep = Math.max(0, t - 0.03 * grip) / t;
        b.vel = new Vec3(b.vel.x * keep, b.vel.y, b.vel.z * keep);
    }

    /** Last stable torso heading: follows real travel, never twitches at rest. */
    private static void turn(Body b) {
        if (b.vel.horizontalDistanceSqr() < 0.1 * 0.1) return;
        float want = (float) Math.toDegrees(Math.atan2(-b.vel.x, b.vel.z));
        float diff = net.minecraft.util.Mth.wrapDegrees(want - b.yaw);
        b.yaw += diff * 0.25f;
    }
}

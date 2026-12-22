package com.dontmove.alien;

import com.dontmove.core.SurfaceBasis;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

import javax.annotation.Nullable;

/**
 * Walks a cube-shaped body over walls and ceilings. The client predicts with this class and the server replays the same
 * inputs with it, so both sides agree and nothing about the route has to be trusted. Every displacement is a collision sweep.
 */
public final class SurfaceMover {
    public enum Result { OK, LANDED, LOST }
    public static final double HALF = 0.6, WALK = 0.25, RUN = 0.36;
    private static final double STICK = 0.3, PROBE = HALF + 0.35;
    /** Tolerance for "the whole displacement is free". Always add the swept result, never the wish: vanilla collision ignores blocks already overlapped by 1e-7. */
    private static final double EXACT = 1e-5;
    private static final int TURN_COOLDOWN = 5;

    /** Centre of the body cube. */
    public final Vector3d c;
    public final SurfaceBasis basis;
    private int turnCooldown;

    public SurfaceMover(Vec3 feet, SurfaceBasis basis) { c = new Vector3d(feet.x, feet.y + HALF, feet.z); this.basis = basis; }

    /** Entity position: bottom centre of the cube. */
    public Vec3 feet() { return new Vec3(c.x, c.y - HALF, c.z); }

    private static AABB cube(Vector3d p, double h) { return new AABB(p.x - h, p.y - h, p.z - h, p.x + h, p.y + h, p.z + h); }

    private static Vector3d sweep(Player p, Vector3d from, Vector3d d, double half) {
        if (d.lengthSquared() < 1e-14) return new Vector3d();
        AABB box = cube(from, half);
        Vec3 want = new Vec3(d.x, d.y, d.z);
        // solid entities count as well: task consoles, the crane's load
        Vec3 r = Entity.collideBoundingBox(p, want, box, p.level(), p.level().getEntityCollisions(p, box.expandTowards(want)));
        return new Vector3d(r.x, r.y, r.z);
    }

    /** Is there something solid behind the middle of the body, within reach along -normal? */
    private static boolean solid(Player p, Vector3d from, Vector3d normal, double reach) {
        Vector3d d = new Vector3d(normal).mul(-reach);
        return sweep(p, from, d, 0.12).distance(d) > 0.01;
    }

    public static boolean free(Player p, Vec3 feet) { return p.level().noCollision(p, cube(new Vector3d(feet.x, feet.y + HALF, feet.z), HALF - 1e-4)); }

    /** f and s are -1..1 along the heading and to its right. */
    public Result step(Player p, double f, double s, double speed) {
        if (turnCooldown > 0) turnCooldown--;
        Vector3d wish = new Vector3d(basis.fwd).mul(f).fma(s, basis.right());
        double len = wish.length();
        if (len > 1) wish.div(len);
        wish.mul(speed);
        Vector3d before = new Vector3d(c), moved = sweep(p, c, wish, HALF);
        c.add(moved);
        if (len > 0.05 && moved.length() < wish.length() * 0.4) {
            Vector3d dir = new Vector3d(wish).normalize();
            if (hop(p, dir)) return Result.OK;
            if (turnCooldown == 0) {
                Vector3d n = inner(p, new Vector3d(wish).sub(moved), speed * Math.min(1, len));
                if (n != null) return turn(n);
            }
            slip(p, dir, speed);
        }
        boolean centre = solid(p, c, basis.up, PROBE);
        if (!centre && turnCooldown == 0 && len > 0.05) {
            if (recess(p, new Vector3d(wish).normalize())) return Result.OK;
            Vector3d n = outer(p, wish);
            if (n != null) return turn(n);
        }
        Vector3d stick = new Vector3d(basis.up).mul(-STICK), stuck = sweep(p, c, stick, HALF);
        boolean contact = stuck.distance(stick) > 1e-3;
        if (contact || centre) { c.add(stuck); return Result.OK; }
        // an edge nobody can round: hold on to the last good spot instead of dropping off
        if (len > 0.05 && (solid(p, before, basis.up, PROBE) || sweep(p, before, stick, HALF).distance(stick) > 1e-3)) { c.set(before); return Result.OK; }
        return Result.LOST;
    }

    /** Climbs over a lip or trim up to a block proud of the surface, keeping the same surface. */
    private boolean hop(Player p, Vector3d dir) {
        for (double h : new double[]{0.3, 0.65, 1.1}) {
            Vector3d out = new Vector3d(basis.up).mul(h), on = new Vector3d(dir).mul(HALF + 0.15);
            Vector3d off = sweep(p, c, out, HALF);
            if (off.distance(out) > EXACT) return false;
            Vector3d q = new Vector3d(c).add(off), along = sweep(p, q, on, HALF);
            if (along.distance(on) > EXACT) continue;
            if (settle(p, q.add(along), h + 0.4)) return true;
        }
        return false;
    }

    /** Crosses into a recess or over a ledge up to a block deep, keeping the same surface. */
    private boolean recess(Player p, Vector3d dir) {
        Vector3d on = new Vector3d(dir).mul(HALF);
        Vector3d got = sweep(p, c, on, HALF);
        return got.distance(on) <= EXACT && settle(p, new Vector3d(c).add(got), 1.15);
    }

    /** Presses the body from q onto the current surface within the given depth and takes that place when it holds. */
    private boolean settle(Player p, Vector3d q, double depth) {
        Vector3d in = new Vector3d(basis.up).mul(-depth), got = sweep(p, q, in, HALF);
        if (got.distance(in) < 1e-3) return false;
        q.add(got);
        if (!solid(p, q, basis.up, PROBE)) return false;
        c.set(q);
        return true;
    }

    /** Something catches only one shoulder: slide sideways past it. */
    private void slip(Player p, Vector3d dir, double speed) {
        Vector3d side = new Vector3d(dir).cross(basis.up);
        for (int s = -1; s <= 1; s += 2) {
            Vector3d over = new Vector3d(side).mul(s * HALF), on = new Vector3d(dir).mul(0.3);
            // stay on the wall while doing it
            Vector3d beside = new Vector3d(c).add(over);
            if (!solid(p, beside, basis.up, PROBE)) continue;
            if (sweep(p, c, over, HALF).distance(over) > EXACT || sweep(p, new Vector3d(c).add(over), on, HALF).distance(on) > 0.01) continue;
            c.add(sweep(p, c, over.normalize(speed), HALF));
            return;
        }
    }

    private Result turn(Vector3d n) {
        basis.cross(n);
        turnCooldown = TURN_COOLDOWN;
        return n.y > 0.5 ? Result.LANDED : Result.OK;
    }

    /** Pushing into an inside corner: the obstacle becomes the new surface. */
    private @Nullable Vector3d inner(Player p, Vector3d blocked, double speed) {
        int axis = largest(blocked);
        double v = blocked.get(axis);
        if (Math.abs(v) < speed * 0.6) return null;
        Vector3d n = new Vector3d().setComponent(axis, -Math.signum(v));
        return Math.abs(n.dot(basis.up)) < 0.5 && solid(p, c, n, HALF + 0.15) ? n : null;
    }

    /** Walking off an outside corner: rotate around the contact point onto the side just passed, if the whole route is clear. */
    private @Nullable Vector3d outer(Player p, Vector3d wish) {
        Vector3d rest = new Vector3d(wish);
        for (int i = 0; i < 2; i++) {
            int axis = largest(rest);
            double v = rest.get(axis);
            if (Math.abs(v) < 0.02) return null;
            rest.setComponent(axis, 0);
            Vector3d n = new Vector3d().setComponent(axis, Math.signum(v));
            Vector3d out = new Vector3d(n).mul(HALF), down = new Vector3d(basis.up).mul(-HALF), in = new Vector3d(n).mul(-HALF - 0.1);
            Vector3d gone = sweep(p, c, out, HALF);
            if (gone.distance(out) > 0.05) continue;
            Vector3d q = new Vector3d(c).add(gone);
            Vector3d fall = sweep(p, q, down, HALF);
            if (fall.distance(down) > 0.15) continue;
            q.add(fall);
            Vector3d back = sweep(p, q, in, HALF);
            if (back.distance(in) < 1e-3 || !solid(p, q, n, HALF + 0.6)) continue;
            c.set(q.add(back));
            return n;
        }
        return null;
    }

    private static int largest(Vector3d v) { return v.maxComponent(); }

    /** The best wall or ceiling within reach of a standing creature, or null. */
    public static @Nullable SurfaceMover attach(Player p) {
        Vec3 look = p.getLookAngle();
        double h = p.getBbHeight();
        SurfaceMover best = null;
        double bestScore = 0;
        for (Direction d : Direction.values()) {
            if (d == Direction.DOWN) continue;
            boolean ceiling = d == Direction.UP;
            if (ceiling && look.y < 0.35 && p.onGround()) continue;
            Vector3d into = new Vector3d(d.getStepX(), d.getStepY(), d.getStepZ()), n = new Vector3d(into).negate();
            for (double height : ceiling || h < 2 ? new double[]{Math.max(HALF, h - HALF)} : new double[]{1.3, 0.75, 2.0}) {
            Vector3d mid = new Vector3d(p.getX(), p.getY() + height, p.getZ());
            if (!p.level().noCollision(p, cube(mid, HALF - 1e-7))) continue;
            // on stepped, curved walls only a shoulder may touch: look a little to either side for a proper hold
            for (double shift : ceiling ? new double[]{0} : new double[]{0, 0.35, -0.35, 0.7, -0.7}) {
            Vector3d slide = new Vector3d(into.z, 0, -into.x).mul(shift), slid = sweep(p, mid, slide, HALF), from = new Vector3d(mid).add(slid);
            if (slid.distance(slide) > EXACT) continue;
            Vector3d reach = new Vector3d(into).mul(ceiling ? 1.3 : 0.8), got = sweep(p, from, reach, HALF);
            if (got.distance(reach) < 1e-3) continue;
            Vector3d at = new Vector3d(from).add(got);
            if (!solid(p, at, n, PROBE)) continue;
            double score = 1.5 + look.x * into.x + look.y * into.y + look.z * into.z - got.length() * 0.5 - Math.abs(shift) * 0.4 - (ceiling ? 0 : Math.abs(height - 1.3) * 0.3);
            if (score <= bestScore) continue;
            SurfaceBasis b = SurfaceBasis.floor(p.getYRot());
            b.cross(n);
            // walking up to a wall means wanting to go up it, not slanting off along a curved one
            if (!ceiling && look.x * into.x + look.z * into.z > 0.6 * Math.hypot(look.x, look.z)) b.setHeading(new Vector3d(0, 1, 0));
            best = new SurfaceMover(new Vec3(at.x, at.y - HALF, at.z), b);
            bestScore = score;
            }
            }
        }
        return best;
    }
}

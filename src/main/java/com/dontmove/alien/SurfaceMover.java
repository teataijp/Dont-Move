package com.dontmove.alien;

import com.dontmove.core.SurfaceBasis;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

import java.util.List;
import javax.annotation.Nullable;

/**
 * Walks a cube-shaped body over walls and ceilings. The client predicts with this class and the server replays the same
 * inputs with it, so both sides agree and nothing about the route has to be trusted. Every displacement is a collision sweep.
 */
public final class SurfaceMover {
    public enum Result { OK, LANDED, LOST }
    public static final double HALF = 0.6, WALK = 0.215, RUN = 0.33;
    private static final double STICK = 0.3, PROBE = HALF + 0.35;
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
        Vec3 r = Entity.collideBoundingBox(p, new Vec3(d.x, d.y, d.z), cube(from, half), p.level(), List.of());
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
        Vector3d moved = sweep(p, c, wish, HALF);
        c.add(moved);
        if (turnCooldown == 0 && len > 0.05) {
            Vector3d n = inner(p, new Vector3d(wish).sub(moved), speed * Math.min(1, len));
            if (n != null) return turn(n);
        }
        boolean centre = solid(p, c, basis.up, PROBE);
        if (!centre && turnCooldown == 0 && len > 0.05) {
            Vector3d n = outer(p, wish);
            if (n != null) return turn(n);
        }
        Vector3d stick = new Vector3d(basis.up).mul(-STICK), stuck = sweep(p, c, stick, HALF);
        boolean contact = stuck.distance(stick) > 1e-3;
        if (contact || centre) c.add(stuck);
        return contact || centre ? Result.OK : Result.LOST;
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
            if (sweep(p, c, out, HALF).distance(out) > 0.05) continue;
            Vector3d q = new Vector3d(c).add(out);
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
            Vector3d from = new Vector3d(p.getX(), p.getY() + (ceiling ? Math.max(HALF, h - HALF) : Math.max(HALF, Math.min(1.3, h - HALF))), p.getZ());
            if (!p.level().noCollision(p, cube(from, HALF - 1e-4))) continue;
            Vector3d reach = new Vector3d(into).mul(ceiling ? 1.3 : 0.8), got = sweep(p, from, reach, HALF);
            if (got.distance(reach) < 1e-3) continue;
            Vector3d at = new Vector3d(from).add(got);
            if (!solid(p, at, n, PROBE)) continue;
            double score = 1.5 + look.x * into.x + look.y * into.y + look.z * into.z - got.length() * 0.5;
            if (score <= bestScore) continue;
            SurfaceBasis b = SurfaceBasis.floor(p.getYRot());
            b.cross(n);
            best = new SurfaceMover(new Vec3(at.x, at.y - HALF, at.z), b);
            bestScore = score;
        }
        return best;
    }
}

package com.dontmove.body;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Finds where a body can stand up. It never leaves the support the pelvis rests on and never passes through anything solid. */
final class Recovery {
    static final double REACH = 2.0, SUPPORT_REACH = 0.6, LEVEL = 0.3;
    private static final double STEP = 0.1;
    private static final int DIRS = 24;

    /** feet is a legal standing point. why is null for the exact pelvis spot, otherwise what was in the way. */
    record Spot(Vec3 feet, Pose pose, String why, double displacement) {}

    private Recovery() {}

    /** Null while there is nowhere legal; the caller keeps tracking the body and asks again. */
    static Spot find(ServerLevel level, Body b, boolean allowCrawl) {
        AABB core = b.box();
        Space space = new Space(level, b.player, core.inflate(REACH + 0.4, 0, REACH + 0.4).expandTowards(0, 1.6, 0).expandTowards(0, -1, 0));
        double drop = space.drop(core, SUPPORT_REACH);
        if (drop >= SUPPORT_REACH - 1e-4 || !space.free(core)) return null;
        double floor = core.minY - drop;
        Vec3 here = new Vec3(b.pos.x, floor, b.pos.z);
        Pose p = clearance(space, here);
        if (p != null) return new Spot(here, p, p == Pose.STANDING ? null : "low overhead, crouched", 0);

        Vec3 best = null; Pose bestPose = null; double bestDist = REACH + 1;
        for (int i = 0; i < DIRS; i++) {
            double a = i * Math.PI * 2 / DIRS, dx = Math.cos(a), dz = Math.sin(a);
            double y = floor;
            for (double r = STEP; r <= REACH && r < bestDist - 1e-6; r += STEP) {
                AABB at = box(b.pos.x + dx * r, y, b.pos.z + dz * r, 0.6);
                if (!space.free(at)) break;
                double d = space.drop(at, LEVEL);
                if (d >= LEVEL - 1e-4 || Math.abs(y - d - floor) > LEVEL) break;
                y -= d;
                Vec3 feet = new Vec3(b.pos.x + dx * r, y, b.pos.z + dz * r);
                Pose q = clearance(space, feet);
                if (q != null) { best = feet; bestPose = q; bestDist = r; break; }
            }
        }
        if (best != null) return new Spot(best, bestPose, "blocked overhead at the pelvis", bestDist);
        return allowCrawl ? new Spot(here, Pose.SWIMMING, "enclosed, crawling in place", 0) : null;
    }

    private static Pose clearance(Space s, Vec3 feet) {
        if (s.free(box(feet.x, feet.y, feet.z, 1.8))) return Pose.STANDING;
        return s.free(box(feet.x, feet.y, feet.z, 1.5)) ? Pose.CROUCHING : null;
    }

    private static AABB box(double x, double y, double z, double h) {
        return new AABB(x - 0.3, y, z - 0.3, x + 0.3, y + h, z + 0.3);
    }
}

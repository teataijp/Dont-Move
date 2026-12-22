package com.dontmove.body;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

/** Snapshot of every solid box near a body: blocks with their real partial or modded shapes, solid entities and the border. */
final class Space {
    private static final double EPS = 1e-7;
    private final List<AABB> solid = new ArrayList<>();

    Space(Level level, Entity self, AABB area) {
        for (VoxelShape s : level.getCollisions(self, area)) for (AABB a : s.toAabbs()) if (a.intersects(area)) solid.add(a);
    }

    boolean free(AABB box) {
        AABB b = box.deflate(1e-5);
        for (int i = 0; i < solid.size(); i++) if (solid.get(i).intersects(b)) return false;
        return true;
    }

    /** How far the box can really travel. Swept per axis, vertical first, so nothing is ever skipped. */
    Vec3 move(AABB box, Vec3 d) {
        double y = axis(box, 1, d.y);
        if (y != 0) box = box.move(0, y, 0);
        double x, z;
        if (Math.abs(d.x) >= Math.abs(d.z)) { x = axis(box, 0, d.x); z = axis(box.move(x, 0, 0), 2, d.z); }
        else { z = axis(box, 2, d.z); x = axis(box.move(0, 0, z), 0, d.x); }
        return new Vec3(x, y, z);
    }

    double drop(AABB box, double max) { return -axis(box, 1, -max); }

    private double axis(AABB b, int axis, double d) {
        if (Math.abs(d) < EPS) return 0;
        for (int i = 0; i < solid.size(); i++) {
            AABB s = solid.get(i);
            boolean x = s.maxX - b.minX > EPS && b.maxX - s.minX > EPS, y = s.maxY - b.minY > EPS && b.maxY - s.minY > EPS,
                    z = s.maxZ - b.minZ > EPS && b.maxZ - s.minZ > EPS;
            double lo, hi, bl, bh;
            if (axis == 0) { if (!y || !z) continue; lo = s.minX; hi = s.maxX; bl = b.minX; bh = b.maxX; }
            else if (axis == 1) { if (!x || !z) continue; lo = s.minY; hi = s.maxY; bl = b.minY; bh = b.maxY; }
            else { if (!x || !y) continue; lo = s.minZ; hi = s.maxZ; bl = b.minZ; bh = b.maxZ; }
            if (d > 0) { double gap = lo - bh; if (gap >= -EPS) d = Math.min(d, Math.max(0, gap)); }
            else { double gap = hi - bl; if (gap <= EPS) d = Math.max(d, Math.min(0, gap)); }
        }
        return Math.abs(d) < EPS ? 0 : d;
    }

    /** Shortest straight push that frees an overlapped box, or null. Under a block, so it cannot come out the far side of a wall. */
    Vec3 pushOut(AABB box, double max) {
        Vec3 best = null; double bestCost = Double.MAX_VALUE;
        for (int dir = 0; dir < 6; dir++) {
            int axis = dir / 2; double sign = (dir & 1) == 0 ? 1 : -1, total = 0;
            AABB b = box; boolean ok = false;
            for (int round = 0; round < 4 && !ok; round++) {
                double need = 0; AABB t = b.deflate(1e-5);
                for (int i = 0; i < solid.size(); i++) {
                    AABB s = solid.get(i);
                    if (!s.intersects(t)) continue;
                    double n = axis == 0 ? (sign > 0 ? s.maxX - b.minX : b.maxX - s.minX) : axis == 1 ? (sign > 0 ? s.maxY - b.minY : b.maxY - s.minY)
                            : (sign > 0 ? s.maxZ - b.minZ : b.maxZ - s.minZ);
                    need = Math.max(need, n);
                }
                if (need == 0) { ok = true; break; }
                total += need;
                if (total > max) break;
                b = box.move(axis == 0 ? total * sign : 0, axis == 1 ? total * sign : 0, axis == 2 ? total * sign : 0);
            }
            if (!ok) continue;
            double cost = total - (axis == 1 && sign > 0 ? 0.08 : 0);
            if (cost < bestCost) { bestCost = cost; best = new Vec3(axis == 0 ? total * sign : 0, axis == 1 ? total * sign : 0, axis == 2 ? total * sign : 0); }
        }
        return best;
    }
}

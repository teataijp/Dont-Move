package com.dontmove.alien;

import com.dontmove.api.Services;
import com.dontmove.api.StationService.Vent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import javax.annotation.Nullable;

import java.util.List;

/** Geometry around ceiling grates, shared by the prompt on the client and the validation on the server. */
public final class Vents {
    private static final double SIDE = 1.6;
    private Vents() {}

    public static @Nullable Vent byIndex(int i) {
        for (Vent v : Services.station.vents()) if (v.index() == i) return v;
        return null;
    }

    private static double side(Player p, Vent v) { return Math.hypot(p.getX() - v.grate().getX() - .5, p.getZ() - v.grate().getZ() - .5); }

    /** The grate directly overhead with an open column, or null. */
    public static @Nullable Vent above(Player p) {
        for (Vent v : Services.station.vents()) {
            BlockPos g = v.grate();
            if (side(p, v) > SIDE || p.getY() > g.getY() - 1.5 || p.getY() < v.exit().y - 2.5) continue;
            double x = g.getX() + .5, z = g.getZ() + .5;
            if (duct(p, v) != null && p.level().noCollision(p, new AABB(x - .4, p.getY() + .6, z - .4, x + .4, g.getY() - .05, z + .4))) return v;
        }
        return null;
    }

    /** The grate a player in the ducts is lying on, or null. */
    public static @Nullable Vent below(Player p) {
        for (Vent v : Services.station.vents())
            if (side(p, v) <= SIDE && p.getY() >= v.grate().getY() - .1 && p.getY() < v.grate().getY() + 2.6) return v;
        return null;
    }

    /** Resting place inside the duct on top of the grate, or null when it is obstructed. */
    static @Nullable Vec3 duct(Player p, Vent v) {
        for (int dy = 1; dy <= 2; dy++) {
            Vec3 at = v.grate().getBottomCenter().add(0, dy, 0);
            AABB box = box(at, 1.2, 1.3);
            if (p.level().noCollision(p, box.deflate(1e-3))) return at.add(Entity.collideBoundingBox(p, new Vec3(0, -1, 0), box, p.level(), List.of()));
        }
        return null;
    }

    /** Where a body of this size comes to rest when it leaves through the grate, or null when there is no room. */
    static @Nullable Vec3 landing(Player p, Vent v, double width, double height) {
        for (double x : new double[]{0, .3, -.3}) for (double z : new double[]{0, .3, -.3}) {
            Vec3 top = v.grate().getBottomCenter().add(x, -height - .02, z);
            AABB box = box(top, width, height);
            if (!p.level().noCollision(p, box)) continue;
            Vec3 d = Entity.collideBoundingBox(p, new Vec3(0, -40, 0), box, p.level(), List.of());
            if (d.y > -39.9) return top.add(d);
        }
        return null;
    }

    static @Nullable Vent nearest(Player p) {
        Vent best = null;
        for (Vent v : Services.station.vents()) if (best == null || side(p, v) < side(p, best)) best = v;
        return best;
    }

    /** Which way a body lies in the duct while it goes through a grate: the straight stretch of duct closest to where the player faces. */
    static float heading(Player p, Vent v) {
        float best = 0; double score = -1e9;
        for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            int free = 0;
            while (free < 3) { BlockPos b = v.grate().relative(d, 2 + free); if (!p.level().getBlockState(b.above()).getCollisionShape(p.level(), b.above()).isEmpty() || !p.level().getBlockState(b.above(2)).getCollisionShape(p.level(), b.above(2)).isEmpty()) break; free++; }
            double s = free * 1000 - Math.abs(net.minecraft.util.Mth.wrapDegrees(d.toYRot() - p.getYRot()));
            if (s > score) { score = s; best = d.toYRot(); }
        }
        return best;
    }

    /** Swings the louvres of a grate that has them. */
    static void louvres(net.minecraft.world.level.Level level, @Nullable Vent v, boolean open) {
        if (v == null) return;
        var s = level.getBlockState(v.grate());
        var o = net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN;
        if (s.hasProperty(o) && s.getValue(o) != open) level.setBlock(v.grate(), s.setValue(o, open), 3);
    }

    static AABB box(Vec3 feet, double w, double h) { return new AABB(feet.x - w / 2, feet.y, feet.z - w / 2, feet.x + w / 2, feet.y + h, feet.z + w / 2); }
}

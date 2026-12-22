package com.dontmove.alien;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Where a carried player hangs. Server and every client compute it from the carrier, so no per-tick positions are sent. */
public final class Grip {
    /** The hand holds the upper torso, this far above the victim's feet. */
    public static final double TORSO = 1.2;
    private static final double REACH = 1.55, LIFT = 0.4;
    public static final int RELEASE = 6;
    /** Forward offset of the hands on each tick of a throw: draw back, then drive through until the release. */
    private static final double[] SWING = {0, -0.2, -0.45, -0.5, -0.1, 0.35, 0.6};

    private Grip() {}

    /** throwTick is -1 while simply carrying. */
    public static Vec3 feet(Player carrier, Vec3 at, float yaw, int throwTick) {
        double reach = REACH + (throwTick < 0 ? 0 : SWING[Math.min(throwTick, SWING.length - 1)]);
        double r = yaw * Mth.DEG_TO_RAD;
        Vec3 start = at.add(0, LIFT, 0);
        AABB box = new AABB(start.x - .3, start.y, start.z - .3, start.x + .3, start.y + 1.8, start.z + .3);
        if (!carrier.level().noCollision(carrier, box)) return at;
        return start.add(Entity.collideBoundingBox(carrier, new Vec3(-Math.sin(r) * reach, 0, Math.cos(r) * reach), box, carrier.level(), List.of()));
    }
}

package com.dontmove.alien;

import net.minecraft.world.phys.Vec3;

/** A short authored move through a grate: straight under or over the opening first, then along the column. Same curve on both sides. */
public record VentPath(Kind kind, int vent, Vec3 from, Vec3 to, int ticks) {
    public enum Kind { ENTER, CLIMB, DROP }

    public Vec3 at(int t) {
        if (t >= ticks) return to;
        boolean up = kind == Kind.ENTER;
        double lead = kind == Kind.DROP ? 0 : Math.min(3, ticks / 3.0);
        double side = lead == 0 ? 1 : Math.min(1, t / lead), k = Math.max(0, (t - (up ? 0 : lead)) / (ticks - (up ? 0 : lead)));
        double y = switch (kind) {
            case ENTER -> 1 - (1 - k) * (1 - k);
            case CLIMB -> k;
            case DROP -> k * k;
        };
        return new Vec3(from.x + (to.x - from.x) * side, from.y + (to.y - from.y) * y, from.z + (to.z - from.z) * side);
    }
}

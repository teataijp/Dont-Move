package com.dontmove.player;

/** Turns travelled distance into footfalls and airborne height into landings. Pure; used by the server and for the player's own steps. */
public final class Gait {
    public enum Pace { CROUCH(1.3), WALK(1.95), SPRINT(2.45); final double stride; Pace(double s) { stride = s; } }
    /** A normal jump peaks at 1.25 blocks; stairs and slabs stay below this and remain silent. */
    public static final double LAND_MIN = 0.7;
    private double travelled = 0.7, peak = Double.NaN;

    /** Returns true on a footfall. Pass moving=false when the player gives no movement input: being carried or sliding is not walking. */
    public boolean step(double horizontal, boolean moving, boolean grounded, Pace pace) {
        if (!moving) { travelled = 0.7; return false; }
        if (!grounded) return false;
        travelled += horizontal / pace.stride;
        if (travelled < 1) return false;
        travelled = Math.min(travelled - 1, 0.5);
        return true;
    }

    /** Returns the drop height in blocks on the tick of a landing worth hearing, else 0. */
    public double land(double y, boolean grounded) {
        if (!grounded) { peak = Double.isNaN(peak) ? y : Math.max(peak, y); return 0; }
        double drop = Double.isNaN(peak) ? 0 : peak - y;
        peak = Double.NaN;
        return drop >= LAND_MIN ? drop : 0;
    }

    public void reset() { travelled = 0.7; peak = Double.NaN; }
}

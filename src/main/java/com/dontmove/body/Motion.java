package com.dontmove.body;

import net.minecraft.world.phys.Vec3;

/**
 * What a walking player has really been doing, from server positions only. Packets come in bursts: a client drawing few frames
 * or behind a poor connection is still for many ticks and then covers them all at once, so a stall is never read as stopping.
 */
final class Motion {
    private static final int N = 40;
    /** Nobody on foot is faster: sprinting is 0.35, a sprint jump and a shove add a little. */
    static final double LEGAL = 0.6, JUMP = 0.42;
    private final Vec3[] ring = new Vec3[N];
    private int count;
    double peakY;

    /** One server tick. Returns false after a teleport, when the history restarts. */
    boolean sample(Vec3 now) {
        boolean jump = count > 0 && (Math.abs(ago(0).y - now.y) > 4 || ago(0).subtract(now).horizontalDistanceSqr() > 64);
        if (jump) reset();
        ring[count++ % N] = now;
        if (count == 1) peakY = now.y;
        peakY = Math.max(peakY, now.y);
        return !jump;
    }

    void reset() { count = 0; peakY = -1e9; }
    private Vec3 ago(int ticks) { return ring[(count - 1 - ticks) % N]; }

    /** Mean velocity over the last few ticks, or over the last complete burst when positions arrive in lumps. */
    Vec3 velocity() {
        int have = Math.min(count, N) - 1, last = 0;
        while (last < have && ago(last).equals(ago(last + 1))) last++;
        if (last >= have) return Vec3.ZERO;
        int from = last + 1; // the oldest step used starts here
        while (from < have && from - last < 4 && !ago(from).equals(ago(from + 1))) from++;
        if (from - last < 4) { // a step after a stall covers the stall as well
            int stall = from;
            while (stall < have && ago(stall).equals(ago(stall + 1))) stall++;
            double moved = ago(last).subtract(ago(from)).horizontalDistance();
            if (moved / (from - last) > LEGAL) from = Math.min(stall, last + Math.max(from - last, (int) Math.ceil(moved / 0.3)));
        }
        if (last > Math.max(3, from - last)) return Vec3.ZERO; // still for longer than the lumps are apart: really stopped
        Vec3 v = ago(last).subtract(ago(from)).scale(1.0 / (from - last));
        double h = v.horizontalDistance();
        if (h > LEGAL) v = new Vec3(v.x * LEGAL / h, v.y, v.z * LEGAL / h);
        return new Vec3(v.x, Math.max(-3, Math.min(JUMP, v.y)), v.z);
    }

    /**
     * The client knows its velocity exactly, so its word counts within what a person on foot could be doing: no faster than it
     * was recently seen to move, never beyond the legal speed, no quicker up than a jump and no quicker down than its fall.
     * now is the position after every packet that arrived before the request, which the last tick has not sampled yet.
     */
    Vec3 bounded(Vec3 claim, Vec3 now, boolean supported) {
        if (!(claim.lengthSqr() < 100)) return velocity();
        double seen = 0;
        for (int k = 0; k < Math.min(count, N); k++) seen = Math.max(seen, now.subtract(ago(k)).horizontalDistance() / (k + 1));
        for (int k = 0; k + 1 < Math.min(count, N); k++) seen = Math.max(seen, ago(k).subtract(ago(k + 1)).horizontalDistance());
        double max = Math.min(LEGAL, seen * 1.25 + 0.08), h = claim.horizontalDistance();
        Vec3 flat = h <= max ? claim : claim.scale(max / h);
        double down = supported ? 0.1 : com.dontmove.core.DamageCurves.landing(Math.max(0, peakY - now.y)) + 0.25;
        return new Vec3(flat.x, Math.max(-down, Math.min(JUMP, claim.y)), flat.z);
    }
}

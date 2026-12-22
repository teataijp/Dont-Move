package com.dontmove.body;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** What a walking player has really been doing, from server positions only. Clients report no trustworthy velocity. */
final class Motion {
    private static final int N = 6;
    private final Vec3[] ring = new Vec3[N];
    private int count;
    double peakY;

    /** Returns false after a teleport, when the history restarts. */
    boolean sample(ServerPlayer p) {
        Vec3 now = p.position();
        boolean jump = count > 0 && last().distanceToSqr(now) > 16;
        if (jump) reset();
        ring[count++ % N] = now;
        if (count == 1) peakY = now.y;
        peakY = Math.max(peakY, now.y);
        return !jump;
    }

    void reset() { count = 0; peakY = -1e9; }
    private Vec3 last() { return ring[(count - 1) % N]; }

    /** Horizontal average over the window (packets arrive in bursts), vertical from the last two ticks. */
    Vec3 velocity() {
        int n = Math.min(count, N);
        if (n < 2) return Vec3.ZERO;
        Vec3 now = last();
        int back = Math.min(n - 1, 4), up = Math.min(n - 1, 2);
        Vec3 a = ring[(count - 1 - back) % N], b = ring[(count - 1 - up) % N];
        return new Vec3((now.x - a.x) / back, (now.y - b.y) / up, (now.z - a.z) / back);
    }

    /** The client knows its velocity exactly, so take its word inside what it was seen doing plus a small margin. */
    Vec3 bounded(Vec3 claim) {
        Vec3 seen = velocity();
        if (!(claim.lengthSqr() < 100)) return seen;
        double max = seen.horizontalDistance() * 1.25 + 0.08, h = claim.horizontalDistance();
        Vec3 flat = h <= max ? claim : claim.scale(max / h);
        double y = Math.max(Math.min(seen.y, 0) - 0.25, Math.min(Math.max(seen.y, 0) + 0.25, claim.y));
        return new Vec3(flat.x, y, flat.z);
    }
}

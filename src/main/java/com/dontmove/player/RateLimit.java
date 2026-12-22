package com.dontmove.player;

/** Token bucket in server ticks. */
public final class RateLimit {
    private final int burst, refillTicks;
    private int tokens;
    private long last;

    public RateLimit(int burst, int refillTicks) { this.burst = burst; this.refillTicks = refillTicks; tokens = burst; }

    public boolean allow(long tick) {
        long gained = Math.max(0, (tick - last) / refillTicks);
        if (gained > 0) { tokens = (int) Math.min(burst, tokens + gained); last = tokens == burst ? tick : last + gained * refillTicks; }
        if (tokens <= 0) return false;
        tokens--;
        return true;
    }
}

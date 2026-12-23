package com.dontmove.audio.dynamic;

/** Decides when a moment deserves a stinger. One call per tick, at most one answer. */
public final class Stings {
    public enum Sting { SIGHT, SIGHT_AGAIN, BODY, GRAB, HURT, RELEASE }

    private static final int SPACING = 80, UNSEEN = 45 * 20, BODY_REST = 30 * 20, HURT_REST = 45 * 20, GRAB_REST = 8 * 20, RELEASE_REST = 90 * 20, SAFE = 10 * 20;
    private static final int NEVER = -1_000_000;
    private int now, any = NEVER, seen = NEVER, body = NEVER, grab = NEVER, hurt = NEVER, release = NEVER;
    private boolean met, held, low, peaked;

    public void reset() { now = 0; any = seen = body = grab = hurt = release = NEVER; met = held = low = peaked = false; }

    /** creature: one is in plain view. found: a body came into view that this player had not seen before. */
    public Sting tick(boolean creature, boolean found, boolean grabbed, float health, float tension) {
        now++;
        boolean fresh = creature && now - seen > UNSEEN, caught = grabbed && !held, dropped = health < 0.35f && !low;
        if (creature || grabbed) seen = now;
        held = grabbed; low = health < (low ? 0.5f : 0.35f);
        if (tension > 0.7f) peaked = true;
        if (caught && now - grab > GRAB_REST) { grab = now; met = true; return play(Sting.GRAB); }
        if (now - any < SPACING) return null;
        if (fresh) { boolean first = !met; met = true; return play(first ? Sting.SIGHT : Sting.SIGHT_AGAIN); }
        if (found && now - body > BODY_REST) { body = now; return play(Sting.BODY); }
        if (dropped && health > 0 && now - hurt > HURT_REST) { hurt = now; return play(Sting.HURT); }
        if (peaked && tension < 0.32f && now - seen > SAFE) { peaked = false; if (now - release > RELEASE_REST) { release = now; return play(Sting.RELEASE); } }
        return null;
    }

    private Sting play(Sting s) { any = now; return s; }
}

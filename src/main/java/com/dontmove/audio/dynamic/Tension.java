package com.dontmove.audio.dynamic;

/** How frightened this player has reason to be, 0 to 1. Fed only with what the player has seen, heard and felt. */
public final class Tension {
    /** Lasting causes. sight 0..1 from {@link #sight}, alone and hurry 0..1, health as a share of the maximum. */
    public record Senses(float sight, boolean grabbed, boolean corpse, float alone, float hurry, float health) {
        public static final Senses CALM = new Senses(0, false, false, 0, 0, 1);
    }

    private static final float RISE = 0.07f, DECAY = 1 / 380f, SEE_RANGE = 48;
    private static final int HOLD = 60;
    private float value;
    private int hold;

    public float value() { return value; }
    public void reset() { value = 0; hold = 0; }

    /** What the lasting causes add up to. Being alone and short of time never reach the first fear layer by themselves. */
    public static float target(Senses s) {
        float calm = (1 - 0.95f * clamp(s.sight)) * (s.corpse ? 0.6f : 1) * (1 - 0.08f * clamp(s.alone)) * (1 - 0.12f * clamp(s.hurry)) * (1 - 0.35f * clamp((0.5f - s.health) / 0.4f));
        return s.grabbed ? 1 : 1 - calm;
    }

    public float tick(Senses s) {
        float t = target(s);
        if (t >= value) { if (t > value + 0.01f) hold = HOLD; value += (t - value) * (s.grabbed ? RISE * 2 : RISE); }
        else if (hold > 0) hold--;
        else value += (t - value) * DECAY;
        return value = clamp(value);
    }

    /** A moment: takes the given share of the way to cap, never past it. */
    public void feel(float share, float cap) {
        if (share <= 0 || value >= cap) return;
        value += (Math.min(1, cap) - value) * clamp(share);
        hold = HOLD;
    }

    /**
     * Impression of a creature. forward, side and up are its position in camera space, tanX and tanY the half view angles,
     * clear is the result of the line-of-sight test. Zero unless it is really on screen with nothing in between.
     */
    public static float sight(double forward, double side, double up, double tanX, double tanY, boolean clear) {
        if (!clear || !inView(forward, side, up, tanX, tanY)) return 0;
        double d = Math.sqrt(forward * forward + side * side + up * up);
        return d >= SEE_RANGE ? 0 : (float) (1 - 0.65 * Math.max(0, d - 6) / (SEE_RANGE - 6));
    }

    public static boolean inView(double forward, double side, double up, double tanX, double tanY) {
        return forward > 0.05 && Math.abs(side) < forward * tanX && Math.abs(up) < forward * tanY;
    }

    /** What a received sound adds, from its level at the ear after distance and walls. Too quiet to notice is nothing. */
    public static float heard(String name, float loudness) {
        float w = name.equals("alien.denied") ? 0
                : name.startsWith("alien.") ? switch (name.substring(6)) { case "step", "crawl_step", "breath", "joint", "tail_drag", "tail_drop", "tail_rattle", "tail_scrape", "skull_click", "struggle" -> 0.22f; case "vent_enter", "vent_exit", "vent_move" -> 0.3f; default -> 0.6f; }
                : name.startsWith("weapon.") ? name.endsWith("_fire") || name.endsWith("_far") ? 0.45f : name.endsWith("_hit") ? 0.25f : 0 : 0;
        return loudness < 0.05f ? 0 : w * clamp(loudness * 1.5f);
    }

    static float clamp(float v) { return v > 0 ? Math.min(1, v) : 0; }
}

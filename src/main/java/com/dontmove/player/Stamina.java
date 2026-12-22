package com.dontmove.player;

/** Sprint budget, stepped identically by the server (authority) and the owning client (prediction). Section 02: 12 s, 2 s rest, 8 s. */
public final class Stamina {
    public static final int DRAIN_TICKS = 240, REST_TICKS = 40, RECOVER_TICKS = 160;
    /** After running dry, sprinting needs this much back so the key cannot stutter at zero. */
    public static final float RESTART = 0.15f;
    /** Below this the player is audibly and visibly tired; the cue clears at TIRED_CLEAR. */
    public static final float TIRED = 0.22f, TIRED_CLEAR = 0.45f;

    private float value = 1;
    private int rest = REST_TICKS, suppress;
    private boolean spent, tired;

    public void tick(boolean sprinting) {
        if (sprinting && canSprint()) {
            rest = 0;
            if (suppress == 0) value = Math.max(0, value - 1f / DRAIN_TICKS);
            if (value < 1e-5f) { value = 0; spent = true; }
        } else if (rest < REST_TICKS) rest++;
        else if (value < 1) value = Math.min(1, value + 1f / RECOVER_TICKS);
        if (suppress > 0) suppress--;
        settle();
    }

    private void settle() {
        if (value >= RESTART || suppress > 0) spent = false;
        tired = suppress == 0 && value < (tired ? TIRED_CLEAR : TIRED);
    }

    public void feed(float amount, int suppressTicks) {
        if (!(amount >= 0)) amount = 0;
        value = Math.min(1, value + amount);
        suppress = Math.max(suppress, suppressTicks);
        settle();
    }

    /** Client side correction. Small drift is left alone so the meter never jitters. */
    public void reconcile(float serverValue, int serverSuppress) {
        if (Math.abs(serverValue - value) > 0.04f || serverValue == 0) value = serverValue;
        if (value < 1e-5f && serverSuppress == 0) spent = true;
        suppress = serverSuppress;
        settle();
    }

    public void reset() { value = 1; rest = REST_TICKS; suppress = 0; spent = tired = false; }
    public boolean canSprint() { return suppress > 0 || !spent && value > 0; }
    public float value() { return value; }
    public int suppressed() { return suppress; }
    public boolean tired() { return tired; }
}

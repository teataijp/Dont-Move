package com.dontmove.audio.dynamic;

/** Every level, threshold and time of the dynamic sound layer in one place, for the mix. Levels are linear gains, times are ticks. */
public final class Levels {
    private Levels() {}

    // ---- score (Music slider)
    public static final float HOLLOW = 0.55f, UNEASE = 0.6f, DREAD = 0.7f, HUNT = 0.8f, CLOCK = 0.7f, PROWL = 0.6f;
    /** Tension at which each fear layer enters, and how much more it takes until it is fully there. */
    public static final float UNEASE_AT = 0.25f, DREAD_AT = 0.55f, HUNT_AT = 0.8f, LAYER_WIDTH = 0.18f;
    /** Share of the hollow layer left at no tension at all, and how far it swells and sinks by itself. */
    public static final float HOLLOW_REST = 0.35f, HOLLOW_DRIFT = 0.45f;
    /** Added power of all fear layers never exceeds this, in units of one full layer. */
    public static final float SCORE_POWER = 2;
    public static final float HOLLOW_LOBBY = 0.1f, HOLLOW_RESULTS = 0.08f, HOLLOW_GHOST = 0.3f;
    /** What the other layers keep while the clock runs. */
    public static final float UNDER_CLOCK = 0.75f;
    /** Share of the remaining way per tick. */
    public static final float SCORE_UP = 0.05f, SCORE_DOWN = 0.018f;
    public static final int CLOCK_TICKS = 1200;

    // ---- stingers (Music slider)
    public static final float STING_SIGHT = 0.9f, STING_AGAIN = 0.55f, STING_BODY = 0.75f, STING_GRAB = 0.95f, STING_HURT = 0.6f, STING_RELEASE = 0.5f;

    // ---- private body (Players slider)
    public static final float HEART = 0.7f, HEART_FROM = 0.4f, HEART_HEALTH = 0.4f;
    public static final float BREATH_TIRED = 0.4f, BREATH_FEAR = 0.3f, BREATH_HURT = 0.4f, TINNITUS = 0.35f;
    public static final float FEAR_BREATH_FROM = 0.6f, HURT_BREATH_BELOW = 0.35f;

    // ---- room beds and station life (Ambient slider)
    public static final float BED_ROOM = 0.8f, BED_DECK = 0.35f, BED_SHUTTLE = 0.5f;
    /** Slow wandering of level and brightness, and what high tension takes away: the station holds its breath. */
    public static final float BED_DRIFT = 0.2f, BED_TONE_DRIFT = 0.3f, BED_HOLD = 0.6f, BED_HOLD_FROM = 0.3f, BED_HOLD_FULL = 0.8f;
    public static final float SHIP = 0.6f, SHIP_NEAR = 20, SHIP_GONE = 130;
    public static final int SHIP_MIN = 25 * 20, SHIP_MAX = 70 * 20;

    // ---- ducking: share taken away at full effect
    public static final float PA_SCORE = 0.6f, PA_BEDS = 0.45f, SPEECH_SCORE = 0.45f, SPEECH_BEDS = 0.3f, BLAST_BEDS = 0.75f, BLAST_SCORE = 0.5f, HURT_ALL = 0.2f;
    /** Voice level after distance and walls that counts as somebody talking near you. */
    public static final float SPEECH_FROM = 0.006f, SPEECH_FULL = 0.04f;

    // ---- shaping of effects
    public static final double AIR_FROM = 15, AIR_LOSS = 0.022, GUN_FAR = 25;

    // ---- menus
    public static final float UI_CLICK = 0.5f, UI_BACK = 0.45f;
}

package com.dontmove.audio.dynamic;

import com.dontmove.core.Room;

/**
 * Character of a room's reverb. density stands for size (low is small and ringing), diffusion for how broken up the walls are,
 * hf for how fast treble dies, bright for the colour of the whole tail, early and late for the balance of first reflections and
 * tail, with their delays in seconds; wet scales how much of every sound reaches it.
 */
public record Space(float density, float diffusion, float decay, float hf, float bright, float early, float earlyDelay, float late, float lateDelay, float wet) {
    public static final Space
            CORRIDOR = new Space(0.35f, 0.55f, 1.3f, 0.6f, 0.65f, 0.5f, 0.007f, 0.8f, 0.016f, 1),
            DUCT = new Space(0.05f, 0.25f, 0.9f, 0.45f, 0.55f, 1.4f, 0.002f, 1.2f, 0.004f, 1.5f),
            SHUTTLE = new Space(0.3f, 0.85f, 0.6f, 0.5f, 0.55f, 0.35f, 0.005f, 0.6f, 0.01f, 0.8f),
            OUTSIDE = new Space(1, 1, 0.9f, 0.5f, 0.4f, 0.05f, 0.02f, 0.4f, 0.03f, 0.5f);

    private static final Space[] ROOMS = new Space[Room.values().length];
    static { for (Room r : Room.values()) ROOMS[r.ordinal()] = make(r); }

    /** Always the same object for a room, so an arrived space compares by identity. */
    public static Space of(Room r) { return ROOMS[r.ordinal()]; }

    private static Space make(Room r) {
        return switch (r) {
            case ATRIUM -> room(r, 1, 0.85f, 0.65f, 0.7f, 0.08f, 0.035f, 0.95f, 0.045f, 1);            // tall, far walls, late soft tail
            case COMMAND -> room(r, 0.6f, 0.9f, 0.6f, 0.7f, 0.2f, 0.012f, 0.75f, 0.02f, 0.85f);
            case COMMUNICATIONS -> room(r, 0.3f, 0.95f, 0.35f, 0.4f, 0.15f, 0.006f, 0.5f, 0.01f, 0.6f);  // padded, close
            case LABORATORY -> room(r, 0.55f, 0.6f, 0.85f, 0.95f, 0.4f, 0.01f, 0.85f, 0.018f, 1);       // glass and tile
            case MEDICAL -> room(r, 0.45f, 0.65f, 0.8f, 0.9f, 0.45f, 0.008f, 0.8f, 0.014f, 0.95f);
            case ENGINEERING -> room(r, 0.8f, 0.6f, 0.6f, 0.65f, 0.3f, 0.018f, 0.95f, 0.028f, 1);
            case REACTOR -> room(r, 1, 0.7f, 0.5f, 0.55f, 0.15f, 0.03f, 1.1f, 0.04f, 1.1f);            // deep, dark, longest
            case LIFE_SUPPORT -> room(r, 0.5f, 0.5f, 0.55f, 0.6f, 0.4f, 0.01f, 0.9f, 0.018f, 1);
            case WASTE -> room(r, 0.6f, 0.4f, 0.55f, 0.55f, 0.55f, 0.014f, 1, 0.022f, 1.1f);           // bare steel, flutter
            case CARGO -> room(r, 0.95f, 0.5f, 0.6f, 0.65f, 0.25f, 0.026f, 1, 0.036f, 1.05f);
            case CAFETERIA -> room(r, 0.6f, 0.75f, 0.7f, 0.75f, 0.25f, 0.012f, 0.8f, 0.018f, 0.9f);
            case HYDROPONICS -> room(r, 0.85f, 1, 0.4f, 0.45f, 0.06f, 0.02f, 0.55f, 0.025f, 0.7f);     // leaves swallow it
            case LOUNGE -> room(r, 0.55f, 0.95f, 0.45f, 0.5f, 0.12f, 0.011f, 0.6f, 0.016f, 0.7f);
        };
    }

    private static Space room(Room r, float density, float diffusion, float hf, float bright, float early, float earlyDelay, float late, float lateDelay, float wet) {
        return new Space(density, diffusion, r.reverb, hf, bright, early, earlyDelay, late, lateDelay, wet);
    }

    public Space toward(Space o, float k) {
        if (near(o)) return o;
        return new Space(mix(density, o.density, k), mix(diffusion, o.diffusion, k), mix(decay, o.decay, k), mix(hf, o.hf, k), mix(bright, o.bright, k), mix(early, o.early, k), mix(earlyDelay, o.earlyDelay, k), mix(late, o.late, k), mix(lateDelay, o.lateDelay, k), mix(wet, o.wet, k));
    }
    private boolean near(Space o) {
        return Math.abs(density - o.density) + Math.abs(diffusion - o.diffusion) + Math.abs(decay - o.decay) + Math.abs(hf - o.hf) + Math.abs(bright - o.bright) + Math.abs(early - o.early)
                + 10 * Math.abs(earlyDelay - o.earlyDelay) + Math.abs(late - o.late) + 10 * Math.abs(lateDelay - o.lateDelay) + Math.abs(wet - o.wet) < 0.04f;
    }
    private static float mix(float a, float b, float k) { return a + (b - a) * k; }
}

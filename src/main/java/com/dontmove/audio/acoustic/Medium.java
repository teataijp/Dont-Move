package com.dontmove.audio.acoustic;

/** What fills a block, as far as sound is concerned. Implementations must be cheap and must return OPEN when unknown. */
@FunctionalInterface
public interface Medium {
    int OPEN = 0, SOFT = 1, GLASS = 2, PANEL = 3, WALL = 4;
    /** Level kept by the first block of a run, by every further block, and the treble kept per run. */
    float[] FIRST = {1f, 0.72f, 0.42f, 0.34f, 0.25f}, MORE = {1f, 0.85f, 0.7f, 0.62f, 0.55f}, TREBLE = {1f, 0.6f, 0.45f, 0.3f, 0.18f};

    int at(int x, int y, int z);

    Medium EMPTY = (x, y, z) -> OPEN;
}

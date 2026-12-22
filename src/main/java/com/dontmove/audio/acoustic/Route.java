package com.dontmove.audio.acoustic;

/**
 * How sound gets from a source to a listener. transmission (0..1) is what walls and corners leave of the level, treble what
 * they leave of the high frequencies, arrival is the point it seems to come from (the source, or the last visible opening).
 */
public record Route(double distance, float transmission, float treble, Point arrival, int bends) {
    /** Distance at which an unobstructed source would seem equally loud. */
    public double effective() { return distance / Math.max(1e-4, transmission); }
}

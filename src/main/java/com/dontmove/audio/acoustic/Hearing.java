package com.dontmove.audio.acoustic;

import com.dontmove.core.Room;

/** Audibility rules built on a Route: what an alien detects and what a human ear gets. */
public final class Hearing {
    public static final double STANDING_CAP = 30, CROUCH_CAP = 10;
    /** Detection radii for quiet, normal, loud and peak speech. */
    private static final float[] STANDING = {12, 20, 26, 30}, CROUCHED = {5, 7, 9, 10};
    private static final double MACHINE_REACH = 14;

    private Hearing() {}

    /** The hunting test: path distance <= radius x transmission x machinery x listen x sensitivity. */
    public static boolean detects(Route r, double radius, float machinery, boolean listening, double sensitivity) {
        return r != null && r.distance() <= radius * r.transmission() * machinery * (listening ? 2 : 1) * sensitivity;
    }

    public static float voiceRadius(int loudness, boolean crouched) {
        return (crouched ? CROUCHED : STANDING)[Math.max(0, Math.min(3, loudness))];
    }

    /** Detection left near running machinery, from the strongest masker close to either end, fading out with distance. */
    public static float machinery(Point source, Point listener) {
        return 1 - Math.max(mask(source), mask(listener));
    }

    private static float mask(Point p) {
        Room r = Room.at(p.x(), p.z());
        if (r == null || r.masking <= 0 || p.y() > 85) return 0;
        double d = Math.hypot(p.x() - r.cx(), p.z() - r.cz());
        double k = Math.max(0, Math.min(1, (MACHINE_REACH - d) / (MACHINE_REACH - 5)));
        return (float) (r.masking * k);
    }

    public static double cap(boolean crouched) { return crouched ? CROUCH_CAP : STANDING_CAP; }

    /** Playback level at a path distance. Follows natural spreading and reaches exactly zero at the cap. */
    public static float playback(double distance, boolean crouched) {
        double cap = cap(crouched);
        if (distance >= cap) return 0;
        double ref = crouched ? 1.6 : 3, spread = Math.pow(ref / Math.max(ref, distance), 0.75), e = distance / cap, w = 1 - e * e * e * e;
        return (float) (spread * w * (crouched ? 0.8 : 1));
    }

    /** 0 for a voice next to you, 1 from 24 blocks: how much of the room comes with it. */
    private static double far(double distance) { double t = Math.max(0, Math.min(1, (distance - 3) / 21)); return t * t * (3 - 2 * t); }

    /** Echo level of a voice. Someone in the same conversation is nearly dry; the room takes over with distance. */
    public static float wet(double distance, int bends, float decay) {
        return (float) (Math.min(0.45, (0.05 + 0.2 * distance / STANDING_CAP + 0.05 * bends) * (0.4 + decay / 2.4)) * (0.1 + 0.9 * far(distance)));
    }

    /** Echo length in seconds, shorter up close as well. */
    public static float tail(double distance, float decay) { return (float) (decay * (0.4 + 0.6 * far(distance))); }

    /** Low-pass corner for a treble fraction. */
    public static float cutoff(float treble) { return (float) (18000 * Math.pow(420 / 18000.0, 1 - Math.max(0, Math.min(1, treble)))); }
}

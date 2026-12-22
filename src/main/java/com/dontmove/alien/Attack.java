package com.dontmove.alien;

import com.dontmove.core.DamageKind;

/**
 * Timelines in ticks, read off the supplied animation clips: from..to is the window in which the hand or blade really
 * travels through the target. clipSpeed is the playback rate used for the clip.
 */
public enum Attack {
    CLAW(12, 3, 6, 6, 17, 0.15, DamageKind.CLAW, 0.6),
    LUNGE(18, 7, 13, 10, 160, 0.6, DamageKind.LUNGE, 1),
    GRAB(14, 5, 10, 0, 300, 0.8, null, 1.6),
    STAB(18, 9, 11, 12, 200, 0.6, DamageKind.TAIL_STAB, 1),
    SWEEP(20, 8, 14, 5, 240, 0.5, DamageKind.TAIL_SWEEP, 1),
    THROW(12, Grip.RELEASE, Grip.RELEASE, 0, 0, 0.3, null, 1);

    public final int ticks, from, to, cooldown;
    public final float hp;
    public final double slow, clipSpeed;
    public final DamageKind kind;

    Attack(int ticks, int from, int to, float hp, int cooldown, double slow, DamageKind kind, double clipSpeed) {
        this.ticks = ticks; this.from = from; this.to = to; this.hp = hp; this.cooldown = cooldown; this.slow = slow; this.kind = kind; this.clipSpeed = clipSpeed;
    }
}

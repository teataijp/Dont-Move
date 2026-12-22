package com.dontmove.item;

/** Damage and throw curves for ordinary objects. Pure. */
public final class Curves {
    private Curves() {}
    /** Below this contact speed nothing is ever hurt. */
    public static final double SAFE_SPEED = .25;
    public static final double DAMAGE_PER_KG = 3.2;
    /** Momentum (kg x blocks/tick) that knocks a human over, and that knocks the held item loose. */
    public static final double KNOCKDOWN = 3.2, DISARM = 2.1;
    /** Chance that something thrown at a head knocks its owner over. */
    public static final float HEAD_KNOCKDOWN = .7f;
    public static final int CHARGE_MIN = 5, CHARGE_FULL = 20;

    /** Health lost to a free-flying object: mass x hardness x speed above the safe speed. */
    public static double impact(double mass, double hard, double speed) {
        double hp = DAMAGE_PER_KG * mass * hard * Math.max(0, speed - SAFE_SPEED);
        return hp < .4 ? 0 : Math.min(40, hp);
    }

    /** Fraction of full throw speed for a hold of this many ticks. */
    public static double power(int ticks) {
        double t = Math.max(0, Math.min(1, (ticks - CHARGE_MIN) / (double) (CHARGE_FULL - CHARGE_MIN)));
        return .5 + .5 * t;
    }

    public static double creatureSeverity(double momentum) { return momentum / KNOCKDOWN; }
}

package com.dontmove.core;
/** Open-air detection radius (blocks) and pulse length (ticks), section 08. */
public enum NoiseKind {
    CROUCH(4, 6), WALK(12, 14), SPRINT(30, 24), LAND(20, 20), DROP(15, 16), METAL(30, 24),
    SHOTGUN(90, 40), PISTOL(80, 40), TASER(25, 30), VOICE(20, 12), BUZZER(18, 16), MACHINE(20, 16), IMPACT(24, 20), TASK(8, 10);
    public final float radius; public final int ticks;
    NoiseKind(float radius, int ticks) { this.radius = radius; this.ticks = ticks; }
}

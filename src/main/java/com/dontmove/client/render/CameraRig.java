package com.dontmove.client.render;

/**
 * Small first-person camera offsets: shake, recoil recovery, lean, acceleration lag and landing compression. Pure maths,
 * driven once per frame. Outputs are degrees and blocks.
 */
public final class CameraRig {
    public float pitch, yaw, roll, drop;

    private float shake, kickP, kickY, extraRoll, lean, lag, land, landV, time;

    /**
     * side and forward are velocity in blocks/tick relative to the view, accel is the smoothed change of forward speed.
     * The impulse arguments are consumed (added on top of what is still decaying). body false keeps only shake and recoil.
     */
    public void step(float dt, float addShake, float addKickP, float addKickY, float addRoll, float landing, float side, float forwardAccel, boolean body, float intensity) {
        dt = Math.max(0, Math.min(num(dt), .1f)); addShake = num(addShake); landing = num(landing);
        time += dt;
        shake = Math.max(shake, Math.min(2, addShake)) * (float) Math.exp(-dt * 4.2);
        if (shake < .002f) shake = 0;
        float rec = (float) Math.exp(-dt * 8.5);
        kickP = clamp((kickP + addKickP) * rec, 14); kickY = clamp((kickY + addKickY) * rec, 9);
        extraRoll = clamp((extraRoll + addRoll) * (float) Math.exp(-dt * 5), 12);
        float k = 1 - (float) Math.exp(-dt * 7);
        lean += ((body ? clamp(side * 5.5f, 1.3f) : 0) - lean) * k;
        lag += ((body ? clamp(-forwardAccel * 9, 1.1f) : 0) - lag) * k;
        // Critically damped knee bend, integrated in small steps so low frame rates stay stable.
        if (body) landV += Math.min(1.5f, landing) * 2.3f;
        for (float left = dt; left > 0; left -= .008f) {
            float h = Math.min(left, .008f);
            landV += (-190 * land - 27.5f * landV) * h;
            land += landV * h;
        }
        if (!body) { land *= rec; landV *= rec; }
        float s = shake * Math.min(1.2f, .35f + shake) * intensity, scale = .35f + .65f * intensity;
        pitch = noise(time * 13.7f, 1) * 2.1f * s - kickP * scale + lag + land * 9 * scale;
        yaw = noise(time * 12.1f, 2) * 1.8f * s + kickY * scale;
        roll = noise(time * 10.3f, 3) * 2.3f * s + extraRoll * intensity + lean;
        drop = Math.max(0, Math.min(.22f, land * 1.35f * scale));
    }

    public void reset() { pitch = yaw = roll = drop = shake = kickP = kickY = extraRoll = lean = lag = land = landV = 0; }

    /** Smooth value noise in -1..1. */
    static float noise(float t, int seed) {
        int i = (int) Math.floor(t); float f = t - i; f = f * f * (3 - 2 * f);
        return h(i, seed) + (h(i + 1, seed) - h(i, seed)) * f;
    }
    private static float h(int i, int s) { int n = i * 374761393 + s * 668265263; n = (n ^ n >>> 13) * 1274126177; return ((n ^ n >>> 16) & 0xFFFF) / 32767.5f - 1; }
    private static float num(float v) { return Float.isFinite(v) ? v : 0; }
    private static float clamp(float v, float m) { return v != v ? 0 : Math.max(-m, Math.min(m, v)); }
}

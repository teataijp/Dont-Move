package com.dontmove.client;

/** Additive first-person camera impulses. Anyone may push; the client render module applies, decays and scales them. */
public final class CameraFx {
    public static float shake, kickPitch, kickYaw, roll, landing;
    /** Player-adjustable shake intensity, 0..1. */
    public static float intensity = 1f;
    private CameraFx() {}
    public static void shake(float amount) { shake = Math.min(2f, Math.max(shake, amount)); }
    /** Recoil in degrees. */
    public static void kick(float pitch, float yaw) { kickPitch += pitch; kickYaw += yaw; }
}

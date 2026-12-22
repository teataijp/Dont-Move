package com.dontmove.client.render;

import com.dontmove.client.CameraFx;
import com.dontmove.client.ClientState;
import com.dontmove.core.Form;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** Feeds {@link CameraRig} from the local player and {@link CameraFx}. Offsets only the picture, never the aim. */
public final class CameraEvents {
    private CameraEvents() {}
    private static final CameraRig RIG = new CameraRig();
    private static long last;
    private static float side, forward, accel, fall, pendingLanding;
    private static boolean grounded = true;

    /** Other modules own the view while ragdolled, captured or in creature form; then only shake and recoil are layered on. */
    private static boolean ordinary(Minecraft mc, LocalPlayer p) {
        return mc.getCameraEntity() == p && mc.options.getCameraType().isFirstPerson() && !p.isPassenger() && !p.isSleeping() && !ClientState.ghost
                && !ClientState.bodies.containsKey(p.getUUID()) && !ClientState.captures.containsKey(p.getUUID()) && ClientState.form(p.getUUID()) == Form.HUMAN;
    }

    static void tick(LocalPlayer p) {
        Vec3 v = p.getDeltaMovement();
        double yaw = Math.toRadians(p.getYRot()), sin = Math.sin(yaw), cos = Math.cos(yaw);
        double vx = p.getX() - p.xo, vz = p.getZ() - p.zo;
        if (vx * vx + vz * vz > 4) vx = vz = 0; // teleport
        float f = (float) (-vx * sin + vz * cos), s = (float) (vx * cos + vz * sin);
        accel += (f - forward - accel) * .5f;
        forward = f; side = s;
        boolean g = p.onGround();
        if (g && !grounded && fall < -.36f) pendingLanding = Math.min(1.4f, (-fall - .30f) * 1.5f);
        fall = g ? 0 : (float) v.y; grounded = g;
    }

    static void angles(ViewportEvent.ComputeCameraAngles e) {
        Minecraft mc = Minecraft.getInstance(); LocalPlayer p = mc.player;
        if (p == null || !Compat.onStation()) { RIG.reset(); last = 0; return; }
        long now = System.nanoTime(); float dt = last == 0 ? 0 : (now - last) / 1e9f; last = now;
        boolean body = ordinary(mc, p);
        float landing = Math.max(CameraFx.landing, pendingLanding);
        RIG.step(dt, CameraFx.shake, CameraFx.kickPitch, CameraFx.kickYaw, CameraFx.roll, landing, side, accel, body, CameraFx.intensity);
        CameraFx.shake = CameraFx.kickPitch = CameraFx.kickYaw = CameraFx.roll = CameraFx.landing = 0; pendingLanding = 0;
        if (mc.getCameraEntity() != p) return;
        float pitch = e.getPitch();
        // Keep the horizon from flipping, but leave an already inverted creature view alone.
        e.setPitch(Math.abs(pitch) <= 90 ? Mth.clamp(pitch + RIG.pitch, -90, 90) : pitch + RIG.pitch);
        e.setYaw(e.getYaw() + RIG.yaw);
        e.setRoll(e.getRoll() + RIG.roll);
    }

    /** Eye height offset for the knee bend, 0 unless this is the ordinary first person view. */
    public static float drop() {
        Minecraft mc = Minecraft.getInstance(); LocalPlayer p = mc.player;
        return RIG.drop > .0005f && p != null && Compat.onStation() && ordinary(mc, p) ? RIG.drop : 0;
    }

    public static boolean steadyWorld() { return Compat.onStation(); }

    /** Multiplier for vanilla view bobbing. */
    public static float bob() { return !Compat.onStation() ? 1 : PostFx.focusRequested() ? .25f : .6f; }
}

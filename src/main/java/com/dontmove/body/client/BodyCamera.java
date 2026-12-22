package com.dontmove.body.client;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Third-person view of your own limp body. It follows the pelvis, never its rotation, and glides back into the eyes. */
public final class BodyCamera {
    private static final double DISTANCE = 3.1, IN = 0.28, OUT = 0.38;
    private static double mix, reach = 0.5;
    private static long clock;
    private static Vec3 focus, orbit;

    public record View(Vec3 pos, float yaw, float pitch, boolean detached) {}
    private BodyCamera() {}

    static void reset() { mix = 0; reach = 0.5; focus = orbit = null; }

    /** Null when the ordinary camera should be left alone. */
    public static View frame(Camera camera, float partial) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        if (me == null || camera.getEntity() != me) { reset(); return null; }
        Limp l = BodyClient.local();
        if (l == null && mix <= 0) return null;
        long now = System.nanoTime();
        double dt = Math.min(0.1, (now - clock) / 1e9);
        clock = now;
        Vec3 eye = camera.getPosition();
        float yaw = me.getViewYRot(partial), pitch = me.getViewXRot(partial);
        if (l != null) {
            Vec3 want = l.at(partial).add(0, 0.4, 0);
            focus = focus == null || focus.distanceToSqr(want) > 16 ? want : focus.lerp(want, 1 - Math.exp(-dt * 13));
            double open = clear(me, focus, Vec3.directionFromRotation(pitch, yaw).scale(-DISTANCE));
            reach = open < reach ? open : reach + (open - reach) * (1 - Math.exp(-dt * 6));
            orbit = focus.subtract(Vec3.directionFromRotation(pitch, yaw).scale(reach));
            mix = Math.min(1, mix + dt / IN);
        } else {
            mix = Math.max(0, mix - dt / OUT);
            if (mix <= 0 || orbit == null || orbit.distanceToSqr(eye) > 64) { reset(); return null; }
        }
        Vec3 pos = eye.lerp(orbit, Mth.smoothstep(mix));
        if (l == null) {
            double full = pos.distanceTo(eye);
            if (full > 1e-3) pos = eye.add(pos.subtract(eye).scale(clear(me, eye, pos.subtract(eye)) / full));
        }
        return new View(pos, yaw, pitch, pos.distanceToSqr(eye) > 0.7 * 0.7 || l != null && mix > 0.5);
    }

    /** Open distance along a ray, tested at the corners of the near plane so walls never slice the view. */
    private static double clear(LocalPlayer me, Vec3 from, Vec3 ray) {
        double best = ray.length();
        for (int i = 0; i < 8; i++) {
            Vec3 o = from.add(((i & 1) * 2 - 1) * 0.12, ((i >> 1 & 1) * 2 - 1) * 0.12, ((i >> 2 & 1) * 2 - 1) * 0.12);
            HitResult h = me.level().clip(new ClipContext(o, o.add(ray), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, me));
            if (h.getType() != HitResult.Type.MISS) best = Math.min(best, Math.max(0.15, h.getLocation().distanceTo(o) - 0.1));
        }
        return best;
    }
}

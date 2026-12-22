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
    private static final double DISTANCE = 3.1, START = 1.6, CLOSE = 0.9, OUT = 0.38;
    /** Other places to look from when a wall, floor or ceiling is right behind: turned aside and tilted down, nearest first. */
    private static final float[][] ASIDE = {{0, 20}, {40, 15}, {-40, 15}, {0, 50}, {85, 20}, {-85, 20}, {60, 50}, {-60, 50}, {0, 80}, {135, 25}, {-135, 25}, {180, 25}};
    private static double mix, reach = START;
    private static float turn, tilt;
    private static boolean inside;
    private static long clock;
    private static Vec3 focus, orbit;

    public record View(Vec3 pos, float yaw, float pitch, boolean detached) {}
    private BodyCamera() {}

    static void reset() { mix = 0; reach = START; turn = tilt = 0; inside = false; focus = orbit = null; }

    /** So cramped that the view is within the body: it must not be drawn for its owner. */
    static boolean inside() { return inside; }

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
            Vec3 hips = l.at(partial), want = hips.add(0, Math.max(0, clear(me, hips, new Vec3(0, 0.5, 0)) - 0.1), 0);
            boolean cut = focus == null || focus.distanceToSqr(want) > 16;
            focus = cut ? want : focus.lerp(want, 1 - Math.exp(-dt * 13));
            float aside = 0, down = 0;
            double open = clear(me, focus, back(pitch, yaw));
            for (int i = 0; i < ASIDE.length && open < START; i++) {
                float p = Math.max(pitch, ASIDE[i][1]);
                double o = clear(me, focus, back(p, yaw + ASIDE[i][0]));
                if (o > open + 0.2) { open = o; aside = ASIDE[i][0]; down = p - pitch; }
            }
            float ease = cut ? 1 : (float) (1 - Math.exp(-dt * 7));
            turn += Mth.wrapDegrees(aside - turn) * ease; tilt += (down - tilt) * ease;
            pitch += tilt; yaw += turn;
            open = clear(me, focus, back(pitch, yaw)); // the direction really used, part way through a turn
            reach = open < reach ? open : reach + (open - reach) * (1 - Math.exp(-dt * 5));
            orbit = focus.add(back(pitch, yaw).scale(reach / DISTANCE));
            inside = reach < CLOSE;
            Ragdolls.veil(l.entity, inside);
            mix = 1; // a clean cut to behind the head, then it draws back: gliding out of the eyes would pass through the skull
        } else {
            inside = false;
            mix = Math.max(0, mix - dt / OUT);
            if (mix <= 0 || orbit == null || orbit.distanceToSqr(eye) > 64) { reset(); return null; }
        }
        Vec3 pos = eye.lerp(orbit, Mth.smoothstep(mix));
        if (l == null) {
            double full = pos.distanceTo(eye);
            if (full > 1e-3) pos = eye.add(pos.subtract(eye).scale(clear(me, eye, pos.subtract(eye)) / full));
        }
        return new View(pos, yaw, pitch, l != null ? !inside : pos.distanceToSqr(eye) > CLOSE * CLOSE);
    }

    private static Vec3 back(float pitch, float yaw) { return Vec3.directionFromRotation(pitch, yaw).scale(-DISTANCE); }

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

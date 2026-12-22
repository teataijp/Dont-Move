package com.dontmove.lobby.client;

import com.dontmove.client.ClientState;
import com.dontmove.lobby.PoolTable;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Where the shooter's eyes go: over the cue, behind the cue ball, following the mouse round it. Looking down raises the view. */
public final class PoolView {
    public record View(Vec3 pos, float yaw, float pitch) {}
    private static float blend, wide;
    private static Vec3 focus;
    private static long last;

    private PoolView() {}

    static boolean active() { return blend > .05f; }

    public static View frame(Camera cam, Entity viewer, boolean third, float pt) {
        long now = System.nanoTime();
        float dt = Math.min(.1f, (now - last) / 1e9f);
        last = now;
        PoolTable t = !third && viewer == Minecraft.getInstance().player && Controls.machine() instanceof PoolTable p ? p : null;
        // Third person, a ragdoll or a new world ends the lean at once; stepping back from the table eases out.
        if (third || viewer != Minecraft.getInstance().player || ClientState.bodies.containsKey(viewer.getUUID()) || focus != null && focus.distanceToSqr(viewer.position()) > 144) { blend = 0; focus = null; return null; }
        blend = Mth.clamp(blend + (t != null ? dt : -dt) * 3.5f, 0, 1);
        if (blend <= 0) { focus = null; return null; }
        if (t != null) {
            wide += ((t.rolling() ? 1 : 0) - wide) * (1 - (float) Math.exp(-4 * dt));
            Vec3 cue = t.cueBall(pt);
            // While balls roll the view stays where the shot was taken from.
            if (focus == null) focus = cue; else if (!t.rolling()) focus = focus.lerp(cue, 1 - Math.exp(-9 * dt));
        }
        if (focus == null) return null;
        float yaw = viewer.getViewYRot(pt), lift = Mth.clamp((viewer.getViewXRot(pt) - 5) / 60, 0, 1);
        double r = Math.toRadians(yaw), dx = -Math.sin(r), dz = Math.cos(r);
        double up = .62 + 1.1 * lift + .5 * wide, back = 1.3 - .3 * lift + .35 * wide;
        Vec3 pos = new Vec3(Mth.clamp(focus.x - dx * back, -17.6, -11.4), focus.y + up, focus.z - dz * back);
        float pitch = (float) Math.toDegrees(Math.atan2(up, back + 1));
        float k = blend * blend * (3 - 2 * blend);
        return new View(cam.getPosition().lerp(pos, k), yaw, Mth.lerp(k, cam.getXRot(), pitch));
    }
}

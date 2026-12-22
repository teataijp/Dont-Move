package com.dontmove.alien.client;

import com.dontmove.alien.Grip;
import com.dontmove.core.Form;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;

/** Procedural layer on top of the keyframed clips: staged growth, head following the look, and arms that really hold the captive. */
public final class Rig {
    private static final String[] SPINE = {"ribcage", "shoulder_armor_l", "shoulder_armor_r"}, ARMS = {"upper_arm_l", "upper_arm_r"}, TAIL = {"tail_base"};
    private static float neckX = Float.NaN, neckY = Float.NaN;
    private static boolean dirty;

    private Rig() {}

    private static float span(float t, float from, float to) { float k = Mth.clamp((t - from) / (to - from), 0, 1); return k * k * (3 - 2 * k); }

    /** Order out: hunch, spine and shoulders, claws, skull, tail. Order back: tail first, then skull, claws and spine. */
    private static float stage(AlienView v, float partial, int part) {
        float t = v.formTime(partial);
        if (v.form == Form.MORPHING) return switch (part) { case 0 -> span(t, 6, 14); case 1 -> span(t, 11, 20); case 2 -> span(t, 17, 26); default -> span(t, 22, 30); };
        if (v.form == Form.REVERTING) return 1 - switch (part) { case 0 -> span(t, 12, 20); case 1 -> span(t, 9, 16); case 2 -> span(t, 5, 13); default -> span(t, 0, 8); };
        return 1;
    }

    /** Overall size: a hunched person at 0.52, the full creature at 1. */
    static float growth(AlienView v, float partial) {
        float t = v.formTime(partial);
        return Mth.lerp(v.form == Form.MORPHING ? span(t, 7, 25) : 1 - span(t, 6, 21), 0.52f, 1);
    }
    /** How far the human body is bent forward, 0..1. */
    static float hunch(AlienView v, float partial) { float t = v.formTime(partial); return v.form == Form.MORPHING ? span(t, 0, 8) : v.form == Form.REVERTING ? 1 - span(t, 21, 30) : 0; }
    static boolean showsHuman(AlienView v) { return v.form == Form.MORPHING ? v.formTick < 9 : v.form != Form.REVERTING || v.formTick >= 20; }

    private static void scale(GeoModel<?> m, String[] bones, float k) { for (String b : bones) m.getBone(b).ifPresent(x -> x.updateScale(k, k, k)); }

    public static void apply(GeoModel<?> model, Entity e, float partial) {
        AlienView v = AlienViews.station && e instanceof Player ? AlienViews.get(e.getUUID()) : null;
        if (v == null) { if (dirty) { grow(model, 1, 1, 1, 1); dirty = false; } return; }
        boolean moving = v.transition();
        if (moving || dirty) {
            dirty = moving;
            grow(model, stage(v, partial, 0), stage(v, partial, 1), stage(v, partial, 2), stage(v, partial, 3));
        }
        Player p = (Player) e;
        if (v.surface == null && ClapperRender.pass == ClapperRender.Pass.FULL) neck(model, p, partial);
        if (v.passage() != null && v.passage().gripping(v.passed(partial))) climb(model, v, p, partial);
        else if (v.holding != null && AlienViews.player(v.holding) instanceof Player held) {
            Vec3 at = new Vec3(Mth.lerp(partial, held.xo, held.getX()), Mth.lerp(partial, held.yo, held.getY()) + Grip.TORSO, Mth.lerp(partial, held.zo, held.getZ()));
            Vec3 side = Vec3.directionFromRotation(0, p.getViewYRot(partial) + 90).scale(0.24);
            reach(model, p, partial, "_r", at.add(side));
            reach(model, p, partial, "_l", at.subtract(side));
        }
    }

    /** Legs hang and search for a hold while both hands stay on the rim of the opening. */
    private static void climb(GeoModel<?> model, AlienView v, Player p, float partial) {
        com.dontmove.alien.VentPath w = v.passage();
        double t = v.passed(partial), a = Math.toRadians(w.tilt(t));
        float loose = w.kind() == com.dontmove.alien.VentPath.Kind.TAIL ? 0 : span((float) w.progress(t), .02f, .35f), kick = (float) (t * .62);
        for (int i = 0; i < 2; i++) {
            float swing = Mth.sin(kick + i * Mth.PI), bend = .5f + .5f * Mth.cos(kick + i * Mth.PI);
            turn(model, "thigh_" + (i == 0 ? "l" : "r"), loose, -.12f + swing * .42f, (i == 0 ? -.05f : .05f));
            turn(model, "shin_" + (i == 0 ? "l" : "r"), loose, .25f + bend * .55f, 0);
        }
        Vec3 d = Vec3.directionFromRotation(0, w.yaw()), side = Vec3.directionFromRotation(0, w.yaw() + 90);
        // along the duct: hands stay under the shoulders until those reach the edge, then the edge is all there is to hold
        double shoulders = (1.9 - w.hang() * w.progress(t)) * Math.cos(a), hold = Math.max(.76, shoulders);
        for (int i = 0; i < 2; i++) {
            Vec3 at = w.rim().add(d.scale(hold)).add(side.scale(i == 0 ? .55 : -.55)).add(0, .06, 0);
            reach(model, p, partial, i == 0 ? "_r" : "_l", at);
        }
    }
    private static void turn(GeoModel<?> model, String bone, float k, float x, float z) {
        model.getBone(bone).ifPresent(b -> { if (k >= .999f) b.updateRotation(x, 0, z); else if (k > 0) b.updateRotation(Mth.lerp(k, b.getRotX(), x), Mth.lerp(k, b.getRotY(), 0), Mth.lerp(k, b.getRotZ(), z)); });
    }

    private static void grow(GeoModel<?> model, float spine, float arms, float bell, float tail) {
        scale(model, SPINE, Math.max(0.02f, spine));
        scale(model, ARMS, Mth.lerp(arms, 0.42f, 1));
        scale(model, TAIL, Math.max(0.01f, tail));
        // the hood grows around the face; the face itself keeps its size
        float k = Mth.lerp(bell, 0.12f, 1);
        model.getBone("bell_head").ifPresent(b -> b.updateScale(k, k, k));
        model.getBone("human_skull").ifPresent(b -> b.updateScale(1 / k, 1 / k, 1 / k));
    }

    private static void neck(GeoModel<?> model, Player p, float partial) {
        GeoBone n = model.getBone("neck").orElse(null);
        // several passes share one evaluation per frame; the offset must only be added to a freshly animated bone
        if (n == null || n.getRotX() == neckX && n.getRotY() == neckY) return;
        float yaw = Mth.clamp(Mth.wrapDegrees(p.getViewYRot(partial) - AlienView.bodyYaw(p, partial)), -60, 60), pitch = Mth.clamp(p.getViewXRot(partial), -45, 45);
        n.setRotY(n.getRotY() - yaw * 0.7f * Mth.DEG_TO_RAD);
        n.setRotX(n.getRotX() - pitch * 0.5f * Mth.DEG_TO_RAD);
        neckX = n.getRotX(); neckY = n.getRotY();
    }

    /** Two-bone reach from the shoulder to a world point. */
    private static void reach(GeoModel<?> model, Player p, float partial, String s, Vec3 world) {
        GeoBone upper = model.getBone("upper_arm" + s).orElse(null), elbow = model.getBone("elbow" + s).orElse(null), fore = model.getBone("forearm" + s).orElse(null),
                wrist = model.getBone("wrist" + s).orElse(null), hand = model.getBone("hand" + s).orElse(null);
        if (upper == null || elbow == null || fore == null || wrist == null || hand == null) return;
        ArmReach.solve(upper, elbow, fore, wrist, hand, toModel(p, partial, world));
    }

    /** World point to model units, undoing the placement used for this pass. */
    private static double[] toModel(Player p, float partial, Vec3 w) {
        AlienView.Pose f = ClapperRender.frame(p, partial);
        Vector3f q = new Vector3f((float) (w.x - Mth.lerp(partial, p.xo, p.getX())), (float) (w.y - Mth.lerp(partial, p.yo, p.getY())), (float) (w.z - Mth.lerp(partial, p.zo, p.getZ())));
        if (f != null) { q.sub(f.shift()); f.turn().transformInverse(q); q.div(f.scale()); }
        double t = Math.toRadians(180.0 - AlienView.bodyYaw(p, partial)), c = Math.cos(t), s = Math.sin(t);
        return new double[]{(q.x * c - q.z * s) * 16, q.y * 16, (q.x * s + q.z * c) * 16};
    }
}

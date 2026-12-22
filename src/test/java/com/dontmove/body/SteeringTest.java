package com.dontmove.body;

import com.dontmove.body.client.Steering;
import com.raiiiden.ragdollified.MobModelHelper;
import com.raiiiden.ragdollified.RagdollBodyFactory;
import com.raiiiden.ragdollified.physics.*;
import com.raiiiden.ragdollified.physics.jbullet.JBulletWorld;
import net.minecraft.world.phys.Vec3;

import javax.vecmath.Quat4f;
import javax.vecmath.Vector3f;
import java.util.ArrayList;
import java.util.List;

/** Runs the real Ragdollified body on its own solver, steered along a server path that hits a wall, falls and slides to rest. */
public final class SteeringTest {
    static void ok(boolean b, String s) { if (!b) throw new AssertionError(s); }

    static boolean jolt;
    record Rest(double worst, double error, double torso, double torsoUp, double limbUp, double speed) {}

    public static void main(String[] a) throws java.io.IOException {
        // the game's own logging setup would leave a logs folder in the project
        java.nio.file.Path quiet = java.nio.file.Files.createTempFile("dm-log", ".xml");
        java.nio.file.Files.writeString(quiet, "<Configuration status=\"OFF\"><Loggers><Root level=\"OFF\"/></Loggers></Configuration>");
        System.setProperty("log4j2.configurationFile", quiet.toUri().toString());
        com.raiiiden.zarith.core.jolt.ZarithJolt.setGameDirectory(java.nio.file.Path.of(System.getProperty("java.io.tmpdir"), "dm-jolt"));
        jolt = com.raiiiden.zarith.core.jolt.ZarithJolt.load();
        java.util.Random r = new java.util.Random(Integer.getInteger("seed", 7));
        int n = 80, folded = 0; double worst = 0, error = 0;
        for (int i = 0; i < n; i++) {
            double dir = r.nextDouble() * Math.PI * 2, speed = i % 4 == 0 ? 0.08 : i % 4 == 1 ? 0.35 : r.nextDouble() * 1.3, up = i % 4 < 2 ? 0 : r.nextDouble() * 0.45;
            Rest e = run(new Vec3(Math.cos(dir) * speed, up, Math.sin(dir) * speed), 6, i % 5 == 0 ? 4 : 0, r);
            worst = Math.max(worst, e.worst); error = Math.max(error, e.error);
            if (VERBOSE && e.error > 0.05) System.out.println("  off #" + i + " " + e);
            if (e.torsoUp > 0.45 || e.torso > 0.45) // on the back, the front or a side is all natural
                { folded++; if (VERBOSE) System.out.println("  folded #" + i + " " + e); }
            ok(e.speed < 0.3, "comes to rest: " + e);
        }
        System.out.printf("  %s: %d bodies, torso off the path %.3f worst in motion, %.3f at rest, %d not lying flat%n", jolt ? "Jolt" : "JBullet", n, worst, error, folded);
        ok(error < 0.12, "torso error at rest " + error);
        ok(worst < 1, "torso error in motion " + worst);
        ok(folded <= 2, folded + " bodies stayed folded");
    }
    static final boolean VERBOSE = Boolean.getBoolean("verbose");

    static Rest run(Vec3 v, double wall, double height, java.util.Random r) {
        PhysicsWorld w = jolt ? new com.raiiiden.ragdollified.physics.jolt.JoltWorld(1) : new JBulletWorld();
        w.setStaticFriction(0.65f);
        w.setGravity(0, -28, 0);
        slab(w, 0, -1, 0, 40, 1, 40); slab(w, wall + 1, 5, 0, 1, 10, 40);
        List<PhysicsBody> parts = new ArrayList<>(); List<PhysicsConstraint> joints = new ArrayList<>();
        Vec3 pos = new Vec3(0, height + 0.9, 0);
        RagdollBodyFactory.build(w, parts, joints, MobModelHelper.ModelType.HUMANOID_STANDARD, new Vector3f(0, (float) height, 0), new Quat4f(0, 1, 0, 0), 1, new Vector3f((float) v.x * 20, (float) v.y * 20, (float) v.z * 20), null);
        for (PhysicsBody b : parts) b.setAngularVelocity(new Vector3f((float) r.nextGaussian() * 3, (float) r.nextGaussian(), (float) r.nextGaussian() * 2)); // mid-stride
        double worst = 0; int still = 0, calm = 0; boolean grounded, spin = v.length() > 0.45;
        for (int tick = 0; still < 110; tick++) {
            ok(tick < 500, "path never rests");
            v = new Vec3(v.x * 0.99, (v.y - 0.08) * 0.98, v.z * 0.99);
            Vec3 next = pos.add(v);
            if (next.x > wall - 0.3) { next = new Vec3(wall - 0.3, next.y, next.z); v = new Vec3(-v.x * 0.3, v.y, v.z * 0.9); }
            grounded = next.y <= 0.3;
            if (grounded) { next = new Vec3(next.x, 0.3, next.z); v = new Vec3(v.x, v.y < -0.2 ? -v.y * 0.28 : 0, v.z); double t = v.horizontalDistance(), k = t < 1e-9 ? 0 : Math.max(0, t - 0.03) / t; v = new Vec3(v.x * k, v.y, v.z * k); grounded = v.y == 0; }
            Vec3 from = pos;
            pos = next;
            still = grounded && v.lengthSqr() < 1e-6 ? still + 1 : 0;
            calm = grounded && pos.distanceToSqr(from) < 0.06 * 0.06 ? calm + 1 : 0;
            Steering.follow(parts, new Steering.Target(from, pos, grounded, still > 4, calm, 1), tick == 0 && spin);
            w.step(0.05f, StepQuality.HIGH);
            Vector3f p = new Vector3f(); parts.get(0).getCenterOfMassPosition(p);
            double e = Math.hypot(p.x - pos.x, p.z - pos.z);
            ok(Double.isFinite(e), "blew up");
            if (tick > 2) worst = Math.max(worst, e);
            ok(p.y > -0.05 && p.x < wall + 0.1, "torso left the world: " + p);
        }
        Vector3f p = new Vector3f(), q = new Vector3f(); parts.get(0).getCenterOfMassPosition(p); parts.get(0).getLinearVelocity(q);
        double limbs = 0; // against the wall an arm fits between it and the chest, hence the allowance below
        for (int i = 2; i < parts.size(); i++) limbs = Math.max(limbs, Math.abs(up(parts.get(i))));
        Rest e = new Rest(worst, Math.max(0, Math.hypot(p.x - pos.x, p.z - pos.z) - (pos.x > wall - 0.6 ? 0.2 : 0)), p.y, Math.abs(up(parts.get(0))), limbs, q.length());
        if (VERBOSE && (e.torsoUp > 0.45 || e.torso > 0.45 || e.error > 0.1)) for (PhysicsBody b : parts) {
            Quat4f o = new Quat4f(); b.getRotation(o); b.getCenterOfMassPosition(p);
            org.joml.Quaternionf j = new org.joml.Quaternionf(o.x, o.y, o.z, o.w);
            org.joml.Vector3f u = j.transform(new org.joml.Vector3f(0, 1, 0)), f = j.transform(new org.joml.Vector3f(0, 0, -1));
            System.out.printf("      part %.2f %.2f %.2f  up %.2f %.2f %.2f  front %.2f %.2f %.2f%n", p.x - pos.x, p.y, p.z - pos.z, u.x, u.y, u.z, f.x, f.y, f.z);
        }
        w.destroy();
        return e;
    }

    static double up(PhysicsBody part) {
        Quat4f q = new Quat4f(); part.getRotation(q);
        return new org.joml.Quaternionf(q.x, q.y, q.z, q.w).transform(new org.joml.Vector3f(0, 1, 0)).y;
    }

    static void slab(PhysicsWorld w, double x, double y, double z, double hx, double hy, double hz) {
        PhysTransform t = new PhysTransform(); t.setIdentity(); t.origin.set((float) x, (float) y, (float) z);
        w.addBody(w.createStaticBody(w.createBoxShape((float) hx, (float) hy, (float) hz), t));
    }
}

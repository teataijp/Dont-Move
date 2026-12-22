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

    public static void main(String[] a) {
        run(new Vec3(0.9, 0.25, 0), 6, 0);
        run(new Vec3(0.3, 0, 0.1), 6, 0);
        run(new Vec3(1.8, 0.4, 0.2), 9, 6);
        run(Vec3.ZERO, 6, 0);
    }

    static void run(Vec3 v, double wall, double height) {
        PhysicsWorld w = new JBulletWorld();
        w.setGravity(0, -28, 0);
        slab(w, 0, -1, 0, 40, 1, 40); slab(w, wall + 1, 5, 0, 1, 10, 40);
        List<PhysicsBody> parts = new ArrayList<>(); List<PhysicsConstraint> joints = new ArrayList<>();
        Vec3 pos = new Vec3(0, height + 0.9, 0);
        RagdollBodyFactory.build(w, parts, joints, MobModelHelper.ModelType.HUMANOID_STANDARD, new Vector3f(0, (float) height, 0), new Quat4f(0, 1, 0, 0), 1, new Vector3f((float) v.x * 20, (float) v.y * 20, (float) v.z * 20), null);
        double worst = 0, sum = 0; int n = 0, still = 0; boolean grounded = false;
        for (int tick = 0; tick < 160; tick++) {
            v = new Vec3(v.x * 0.99, (v.y - 0.08) * 0.98, v.z * 0.99);
            Vec3 next = pos.add(v);
            if (next.x > wall - 0.3) { next = new Vec3(wall - 0.3, next.y, next.z); v = new Vec3(-v.x * 0.3, v.y, v.z * 0.9); }
            grounded = next.y <= 0.3;
            if (grounded) { next = new Vec3(next.x, 0.3, next.z); v = new Vec3(v.x, v.y < -0.2 ? -v.y * 0.28 : 0, v.z); double t = v.horizontalDistance(), k = t < 1e-9 ? 0 : Math.max(0, t - 0.03) / t; v = new Vec3(v.x * k, v.y, v.z * k); grounded = v.y == 0; }
            Vec3 from = pos;
            pos = next;
            still = grounded && v.lengthSqr() < 1e-6 ? still + 1 : 0;
            Steering.follow(parts, new Steering.Target(from, pos, grounded, still > 4, 1), tick == 0 && v.length() > 0.45);
            w.step(0.05f, StepQuality.HIGH);
            Vector3f p = new Vector3f(); parts.get(0).getCenterOfMassPosition(p);
            double e = Math.hypot(p.x - pos.x, p.z - pos.z);
            ok(Double.isFinite(e), "blew up");
            if (tick > 2) { worst = Math.max(worst, e); sum += e; n++; }
            ok(p.y > -0.05 && p.x < wall + 0.1, "torso left the world: " + p);
        }
        Vector3f p = new Vector3f(), q = new Vector3f(); parts.get(0).getCenterOfMassPosition(p); parts.get(0).getLinearVelocity(q);
        double end = Math.hypot(p.x - pos.x, p.z - pos.z);
        System.out.printf("  steering: worst %.3f mean %.3f final %.3f torso height %.3f speed %.3f%n", worst, sum / n, end, p.y, q.length());
        ok(end < 0.12, "final torso error " + end);
        ok(worst < 0.7, "worst torso error " + worst);
        ok(p.y < 0.55, "lies down, torso at " + p.y);
        ok(q.length() < 0.3, "comes to rest, " + q.length());
    }

    static void slab(PhysicsWorld w, double x, double y, double z, double hx, double hy, double hz) {
        PhysTransform t = new PhysTransform(); t.setIdentity(); t.origin.set((float) x, (float) y, (float) z);
        w.addBody(w.createStaticBody(w.createBoxShape((float) hx, (float) hy, (float) hz), t));
    }
}

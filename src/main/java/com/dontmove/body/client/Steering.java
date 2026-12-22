package com.dontmove.body.client;

import com.raiiiden.ragdollified.physics.PhysicsBody;
import net.minecraft.world.phys.Vec3;

import javax.vecmath.Vector3f;
import java.util.List;

/** Keeps the articulated torso on the accepted pelvis path without a visible snap. Runs before a solver step; metres and seconds. */
public final class Steering {
    /** The path segment to cover in this step. */
    public record Target(Vec3 from, Vec3 pos, boolean grounded, boolean asleep, int serial) { Vec3 vel() { return pos.subtract(from); } }

    private Steering() {}

    /** Steers one set of jointed parts (torso first) for the coming step. */
    public static void follow(List<PhysicsBody> parts, Target t, boolean tumble) {
        PhysicsBody torso = parts.get(0);
        Vec3 d = t.vel();
        Vector3f p = new Vector3f(), v = new Vector3f();
        torso.getCenterOfMassPosition(p);
        torso.getLinearVelocity(v);
        double ex = t.from.x - p.x, ey = t.from.y - p.y, ez = t.from.z - p.z;
        if (t.grounded) ey = ey > 0.45 ? ey - 0.3 : ey < -0.5 ? ey + 0.3 : 0; // a lying chest rests where its own contacts put it
        double err = Math.sqrt(ex * ex + ey * ey + ez * ez);

        if (err > 0.55) {
            // separated by an obstacle or a late packet: slide the whole body over, instantly only when it is far off
            float k = err > 2 ? 1 : 0.22f;
            Vector3f shift = new Vector3f((float) ex * k, (float) ey * k, (float) ez * k);
            for (PhysicsBody b : parts) b.translate(shift);
            ex *= 1 - k; ey *= 1 - k; ez *= 1 - k;
        }
        if (t.asleep && err < 0.08) return;
        double pull = t.grounded ? 5 : 8;
        double x = d.x * 20 + ex * pull - v.x, y = d.y * 20 + ey * pull - v.y, z = d.z * 20 + ez * pull - v.z;
        if (t.grounded) { x *= 0.7; z *= 0.7; if (ey == 0) y = 0; }
        add(torso, x, y, z, 1);
        for (int i = 1; i < parts.size(); i++) add(parts.get(i), x, y, z, t.grounded ? 0.4 : 0.85);

        if (tumble) {
            double h = Math.max(1e-6, Math.hypot(d.x, d.z)), rate = Math.min(7, d.length() * 6);
            torso.setAngularVelocity(new Vector3f((float) (d.z / h * rate), 0, (float) (-d.x / h * rate)));
        }
    }

    private static void add(PhysicsBody b, double x, double y, double z, double k) {
        Vector3f v = new Vector3f();
        b.getLinearVelocity(v);
        v.x += (float) (x * k); v.y += (float) (y * k); v.z += (float) (z * k);
        b.setLinearVelocity(v);
        b.activate();
    }
}

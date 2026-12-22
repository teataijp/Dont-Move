package com.dontmove.body.client;

import com.raiiiden.ragdollified.physics.PhysicsBody;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import javax.vecmath.Quat4f;
import javax.vecmath.Vector3f;
import java.util.List;

/** Keeps the articulated torso on the accepted pelvis path without a visible snap. Runs before a solver step; metres and seconds. */
public final class Steering {
    /** How long a body that has stopped takes to lie down properly. */
    static final int LAY = 50;

    /** The path segment to cover in this step. calm counts ticks spent on the ground at a crawl. */
    public record Target(Vec3 from, Vec3 pos, boolean grounded, boolean asleep, int calm, int serial) { Vec3 vel() { return pos.subtract(from); } }

    private static final float GRIP = 0.65f;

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
        boolean laying = t.grounded && t.calm > 0 && t.calm <= (err > 0.1 ? 2 * LAY : LAY);
        if (laying) lay(parts, Math.max(0, 1 - (float) t.calm / LAY), ex, ez);
        for (PhysicsBody b : parts) b.setFriction(laying ? 0.02f : GRIP);
        if (t.asleep && !laying && err < 0.08) return;
        double pull = t.grounded ? 5 : 8;
        double x = d.x * 20 + ex * pull - v.x, y = d.y * 20 + ey * pull - v.y, z = d.z * 20 + ez * pull - v.z;
        if (t.grounded) { x *= 0.7; z *= 0.7; if (ey == 0) y = 0; }
        add(torso, x, y, z, 1);
        for (int i = 1; i < parts.size(); i++) add(parts.get(i), x, y, z, laying ? 0.08 : t.grounded ? 0.4 : 0.85);

        if (tumble) {
            double h = Math.max(1e-6, Math.hypot(d.x, d.z)), rate = Math.min(7, d.length() * 6);
            torso.setAngularVelocity(new Vector3f((float) (d.z / h * rate), 0, (float) (-d.x / h * rate)));
        }
    }

    /**
     * Joint friction can leave a body propped up on its hands, sitting, or folded with the hips in the air. While it comes to
     * rest the ground is slippery and every part turns towards lying along the body, so it slides open under its own weight.
     * Only rotation is touched: where the torso is stays the business of the path.
     */
    private static void lay(List<PhysicsBody> parts, float fresh, double ex, double ez) {
        float gain = 0.6f + 0.4f * fresh;
        Quaternionf q = rotation(parts.get(0));
        org.joml.Vector3f up = q.transform(new org.joml.Vector3f(0, 1, 0)), front = q.transform(new org.joml.Vector3f(0, 0, -1));
        org.joml.Vector3f along = new org.joml.Vector3f(up.x, 0, up.z);
        if (along.lengthSquared() < 0.05f) along.set(front.x, 0, front.z);
        if (along.lengthSquared() < 1e-4f) return;
        along.normalize();
        double off = Math.hypot(ex, ez);
        if (off > 0.1) {
            // something in the way holds the torso off its spot, usually a wall at the head or feet: lie alongside it
            float nx = (float) (ex / off), nz = (float) (ez / off), into = (along.x * nx + along.z * nz) * (float) Math.min(1, off / 0.15);
            along.sub(nx * into, 0, nz * into);
            if (along.lengthSquared() < 0.01f) along.set(-nz, 0, nx);
            along.normalize();
        }
        org.joml.Vector3f side = new org.joml.Vector3f(along.z, 0, -along.x);
        Vector3f hip = new Vector3f(), p = new Vector3f();
        parts.get(0).getCenterOfMassPosition(hip);
        for (int i = 0; i < parts.size(); i++) {
            PhysicsBody b = parts.get(i);
            b.getCenterOfMassPosition(p);
            float out = (p.x - hip.x) * side.x + (p.z - hip.z) * side.z, splay = i < 2 ? 0 : i < 4 ? 0.12f : off > 0.1 ? 0 : 0.4f; // arms in when there is a wall in the way
            org.joml.Vector3f want = new org.joml.Vector3f(along).add(new org.joml.Vector3f(side).mul(out > 0 ? -splay : splay)).normalize();
            Quaternionf r = i == 0 ? q : rotation(b);
            org.joml.Vector3f turn = r.transform(new org.joml.Vector3f(0, 1, 0)).cross(want).mul(14 * gain);
            if (i == 0) turn.add(new org.joml.Vector3f(front).cross(0, front.y < 0 ? -1 : 1, 0).mul(4 * gain));
            Vector3f w = new Vector3f();
            b.getAngularVelocity(w);
            w.set(w.x * 0.4f + turn.x * 0.6f, w.y * 0.4f + turn.y * 0.6f, w.z * 0.4f + turn.z * 0.6f);
            b.setAngularVelocity(w);
            b.activate();
        }
    }

    private static Quaternionf rotation(PhysicsBody b) {
        Quat4f q = new Quat4f();
        b.getRotation(q);
        return new Quaternionf(q.x, q.y, q.z, q.w);
    }

    private static void add(PhysicsBody b, double x, double y, double z, double k) {
        Vector3f v = new Vector3f();
        b.getLinearVelocity(v);
        v.x += (float) (x * k); v.y += (float) (y * k); v.z += (float) (z * k);
        b.setLinearVelocity(v);
        b.activate();
    }
}

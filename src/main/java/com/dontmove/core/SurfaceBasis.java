package com.dontmove.core;

import org.joml.Matrix3d;
import org.joml.Quaternionf;
import org.joml.Vector3d;

/**
 * Orientation of a creature on any surface: the surface normal and a unit heading tangent to it. Crossing a seam rotates
 * the heading by the smallest rotation between the two normals, so a full floor, wall, ceiling, wall, floor circuit
 * returns exactly the heading it started with.
 */
public final class SurfaceBasis {
    public final Vector3d up = new Vector3d(0, 1, 0), fwd = new Vector3d(0, 0, -1);

    public SurfaceBasis() {}
    public SurfaceBasis(Vector3d up, Vector3d fwd) { this.up.set(up); setHeading(fwd); }

    public static SurfaceBasis floor(double yawDegrees) {
        double a = Math.toRadians(yawDegrees);
        return new SurfaceBasis(new Vector3d(0, 1, 0), new Vector3d(-Math.sin(a), 0, Math.cos(a)));
    }

    public Vector3d right() { return new Vector3d(fwd).cross(up); }

    /** Projects onto the surface. A heading along the normal is ignored. */
    public boolean setHeading(Vector3d h) {
        double d = h.dot(up);
        Vector3d t = new Vector3d(h).fma(-d, up);
        if (!(t.lengthSquared() > 1e-6) || !t.isFinite()) return false;
        fwd.set(t.normalize());
        return true;
    }

    /** Crosses a seam onto a surface with another normal. Opposite normals (dropping off a ceiling) roll around the heading. */
    public void cross(Vector3d to) {
        double cos = up.dot(to);
        if (cos > 0.9999) return;
        if (cos > -0.9999) {
            Vector3d axis = new Vector3d(up).cross(to).normalize();
            fwd.rotateAxis(Math.acos(Math.max(-1, Math.min(1, cos))), axis.x, axis.y, axis.z);
        }
        up.set(to);
        setHeading(new Vector3d(fwd));
    }

    /** Positive turns right, seen from outside the surface, like Minecraft yaw. */
    public void turn(double degrees) {
        fwd.rotateAxis(-Math.toRadians(degrees), up.x, up.y, up.z);
        setHeading(new Vector3d(fwd));
    }

    /** World look direction for a pitch relative to this surface (positive looks at the surface). */
    public Vector3d look(double pitchDegrees) {
        double p = Math.toRadians(pitchDegrees);
        return new Vector3d(fwd).mul(Math.cos(p)).fma(-Math.sin(p), up);
    }

    public Quaternionf rotation() { return rotation(fwd, up); }

    /** Rotation taking -Z to forward and +Y to up. Both must be unit length and perpendicular. */
    public static Quaternionf rotation(Vector3d f, Vector3d u) {
        Vector3d r = new Vector3d(f).cross(u);
        return new Quaternionf().setFromNormalized(new Matrix3d(r, u, new Vector3d(f).negate()));
    }

    /** Full camera rotation for a pitch relative to this surface. */
    public Quaternionf view(double pitchDegrees) { return rotation().rotateX((float) Math.toRadians(-pitchDegrees)); }

    /** Minecraft camera yaw, pitch and roll in degrees for a rotation whose -Z looks forward. */
    public static float[] cameraAngles(Quaternionf q) {
        org.joml.Vector3f e = q.getEulerAnglesYXZ(new org.joml.Vector3f());
        return new float[]{180 - (float) Math.toDegrees(e.y), -(float) Math.toDegrees(e.x), -(float) Math.toDegrees(e.z)};
    }

    public static double yaw(Vector3d look) { return Math.toDegrees(Math.atan2(-look.x, look.z)); }
    public static double pitch(Vector3d look) { return -Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, look.y)))); }
}

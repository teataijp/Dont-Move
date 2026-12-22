package com.dontmove.alien;

import com.dontmove.core.SurfaceBasis;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;

public final class SurfaceBasisTest {
    static void near(Vector3d a, Vector3d b, String s) { if (a.distance(b) > 1e-6) throw new AssertionError(s + ": " + a + " != " + b); }
    public static void main(String[] args) {
        Vector3d floor = new Vector3d(0, 1, 0), ceil = new Vector3d(0, -1, 0);
        for (int[] w : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) for (int yaw = 0; yaw < 360; yaw += 23) {
            SurfaceBasis b = SurfaceBasis.floor(yaw);
            Vector3d start = new Vector3d(b.fwd), wall = new Vector3d(w[0], 0, w[1]), far = new Vector3d(wall).negate();
            for (Vector3d n : new Vector3d[]{wall, ceil, far, floor}) {
                b.cross(n);
                if (Math.abs(b.fwd.dot(b.up)) > 1e-9 || Math.abs(b.fwd.length() - 1) > 1e-9) throw new AssertionError("not orthonormal");
                // the camera built from the basis walks where the basis walks
                Quaternionf v = b.view(0);
                Vector3f f = v.transform(new Vector3f(0, 0, -1)), r = v.transform(new Vector3f(1, 0, 0));
                near(new Vector3d(f), b.fwd, "camera forward"); near(new Vector3d(r), b.right(), "camera right");
            }
            near(b.fwd, start, "round trip yaw " + yaw);
        }
        // the yaw, pitch and roll handed to the game rebuild the same view on every surface, inverted ones included
        for (double[] n : new double[][]{{0, 1, 0}, {0, -1, 0}, {1, 0, 0}, {0, 0, -1}}) for (int yaw = 5; yaw < 360; yaw += 40) for (int pitch = -80; pitch <= 80; pitch += 40) {
            SurfaceBasis c = SurfaceBasis.floor(yaw); c.cross(new Vector3d(n[0], n[1], n[2]));
            Quaternionf want = c.view(pitch);
            float[] a = SurfaceBasis.cameraAngles(want);
            float d = (float) Math.PI / 180;
            Quaternionf got = new Quaternionf().rotationYXZ((float) Math.PI - a[0] * d, -a[1] * d, -a[2] * d); // exactly what Camera.setRotation does
            if (Math.abs(Math.abs(got.dot(want)) - 1) > 1e-4) throw new AssertionError("camera angles " + yaw + " " + pitch);
        }
        // walking into a wall turns the heading up the wall; over its top edge it turns onto the roof
        SurfaceBasis b = SurfaceBasis.floor(180);
        b.cross(new Vector3d(0, 0, 1)); near(b.fwd, new Vector3d(0, 1, 0), "up the wall");
        b.cross(new Vector3d(0, 1, 0)); near(b.fwd, new Vector3d(0, 0, -1), "onto the top");
        // turning right by 90 on the floor facing north faces east, looking down is down
        b.turn(90); near(b.fwd, new Vector3d(1, 0, 0), "turn right");
        near(b.look(90), new Vector3d(0, -1, 0), "look down");
        near(new Vector3d(b.view(30).transform(new Vector3f(0, 0, -1))), b.look(30), "view pitch");
        if (Math.abs(SurfaceBasis.yaw(b.look(30)) + 90) > 1e-4 || Math.abs(SurfaceBasis.pitch(b.look(30)) - 30) > 1e-4) throw new AssertionError("yaw/pitch");
    }
}

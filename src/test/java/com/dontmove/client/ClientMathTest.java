package com.dontmove.client;

import com.dontmove.client.render.CameraRig;
import com.dontmove.client.render.Mesh;
import com.dontmove.client.render.OrbitEffects;
import com.dontmove.client.render.ProjInfo;
import com.dontmove.client.render.SpaceTraffic;
import com.dontmove.client.ui.MapMesh;
import com.dontmove.client.ui.MapView;
import com.dontmove.client.ui.Ui;
import com.dontmove.core.Layout;
import com.dontmove.core.Plan;
import com.dontmove.core.Room;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;

public class ClientMathTest {
    public static void main(String[] a) { projection(); camera(); layout(); mesh(); traffic(); text(); }

    static void ok(boolean b, String m) { if (!b) throw new AssertionError(m); }
    static void near(double x, double y, double e, String m) { ok(Math.abs(x - y) <= e, m + ": " + x + " vs " + y); }

    /** Depth and direction survive a projection with view bob multiplied in. */
    static void projection() {
        Matrix4f p = new Matrix4f().setPerspective(1.2f, 1.6f, .05f, 768).translate(.05f, -.08f, 0).rotateZ(.03f).rotateX(.05f), v = new Matrix4f().rotateX(.4f).rotateY(2.1f);
        ProjInfo i = new ProjInfo().set(p, v);
        near(i.tanY, Math.tan(.6), 1e-4, "tanY"); near(i.tanX, Math.tan(.6) * 1.6, 1e-4, "tanX");
        Matrix4f bob = new Matrix4f().translate(.05f, -.08f, 0).rotateZ(.03f).rotateX(.05f);
        for (float d : new float[]{.5f, 3, 40, 300}) {
            Vector4f world = new Vector4f(-.3f, .2f, -1, 0).normalize().mul(d); world.w = 1;
            new Matrix4f(v).invert().transform(world);
            Vector4f clip = new Matrix4f(p).mul(v).transform(new Vector4f(world)), cam = new Matrix4f(bob).mul(v).transform(new Vector4f(world));
            near(i.linear(clip.z / clip.w * .5f + .5f), -cam.z, d * .02, "linear depth at " + d);
            Vector3f at = i.rotation.transform(new Vector3f(world.x, world.y, world.z)).add(i.offset); // where shadows and lights are placed
            near(at.distance(cam.x, cam.y, cam.z), 0, .002 + d * 1e-4, "camera space point at " + d);
        }
        Vector3f s = i.screen(new Matrix4f(v).invert().transformDirection(new Vector3f(0, 0, -1)), new Vector3f());
        ok(s.z > .9f && Math.abs(s.x - .5f) < .1f && Math.abs(s.y - .5f) < .1f, "forward is near the centre " + s);
        ok(i.screen(new Matrix4f(v).invert().transformDirection(new Vector3f(0, 0, 1)), s).z < 0, "behind is flagged");
    }

    static void camera() {
        for (float fps : new float[]{20, 60, 240}) {
            CameraRig r = new CameraRig(); float peak = 0, dip = 0;
            r.step(1 / fps, 0, 6, 1, 0, 1.4f, 0, 0, true, 1);
            for (int i = 0; i < fps * 3; i++) { r.step(1 / fps, i == 0 ? 2 : 0, 0, 0, 0, 0, 0, 0, true, 1); peak = Math.max(peak, Math.abs(r.pitch)); dip = Math.max(dip, r.drop); }
            ok(peak > 1 && peak < 16, "bounded peak " + peak); ok(dip > .02f && dip <= .22f, "landing dip " + dip);
            ok(Math.abs(r.pitch) + Math.abs(r.yaw) + Math.abs(r.roll) + r.drop < .05f, "settles at " + fps + " fps");
        }
        CameraRig still = new CameraRig();
        for (int i = 0; i < 100; i++) still.step(.016f, 2, 0, 0, 0, 0, 0, 0, true, 0);
        near(still.pitch, 0, 1e-4, "shake intensity 0 removes shake");
        still.step(Float.NaN, Float.NaN, Float.NaN, 0, 0, 0, Float.NaN, 0, true, 1); still.step(.016f, 0, 0, 0, 0, 0, 0, 0, true, 1);
        ok(still.yaw == still.yaw, "NaN input does not stick");
    }

    /** Every supported window: labels, pins and panel stay on screen and labels never overlap each other. */
    static void layout() {
        for (Layout map : Layout.ALL) { Layout.use(map); layout(map.title + " "); }
        Layout.use(Layout.WHEEL);
    }
    static void layout(String map) {
        int[][] sizes = {{1280, 720}, {1920, 1080}, {2560, 1080}, {3440, 1440}, {3840, 2160}, {5120, 1440}, {1024, 768}};
        for (int[] z : sizes) for (int s = 1; s <= 6; s++) {
            if (z[0] / s < 320 || z[1] / s < 240) continue; // vanilla never picks these
            for (int turn = -1; turn <= 1; turn++) {
            int w = z[0] / s, h = z[1] / s; MapView m = new MapView(); m.layout(w, h, s);
            for (int k = 0; k < 40; k++) m.look(turn * 20, turn * 20, .1f);
            near(m.turn(), turn * MapView.TURN, .1, "the turn is limited");
            String at = map + w + "x" + h + "@" + s + " turned " + turn;
            ok(m.x >= 0 && m.y >= 20 && m.listX + m.listW <= w && m.y + m.h <= h && m.x + m.w <= m.listX, "areas " + at);
            List<MapView.Label> l = new ArrayList<>(); for (Room r : Room.values()) l.add(new MapView.Label(r, r.title.length() * 5.7f));
            m.place(l, List.of());
            for (MapView.Label p : l) {
                ok(p.scale * s >= .85, "label too small " + at);
                ok(p.cx - p.w / 2 >= m.x - 1 && p.cx + p.w / 2 <= m.x + m.w + 1, "label inside " + at);
                for (MapView.Label q : l) if (p != q) ok(Math.abs(p.cx - q.cx) > (p.w + q.w) / 2 - 1.5 || Math.abs(p.cy - q.cy) > (p.h + q.h) / 2 - 1.5, "overlap " + p.room + "/" + q.room + " " + at);
            }
            Vector3f n = m.project(0, 64, -55, new Vector3f()), c = m.project(0, 64, 0, new Vector3f()), e = m.project(55, 64, 0, new Vector3f());
            ok(n.y < c.y && e.x > c.x, "north up, east right " + at);
            for (Plan.Zone z2 : Layout.now().zones) for (int a = 0; a < z2.outline.length; a += 2) { Vector3f q = m.project((float) z2.outline[a], 64, (float) z2.outline[a + 1], new Vector3f()); ok(q.x >= m.x && q.x <= m.x + m.w && q.y >= m.y && q.y <= m.y + m.h, "the deck stays in its area " + at); }
            }
        }
    }

    static void mesh() {
        MapMesh.Result r = MapMesh.build(Layout.WHEEL, (x, y, z) -> {
            double d = Math.hypot(x, z);
            return d <= 56 && (y == 63 || y == 75 || d > 55 && y < 75 || y == 64 && x > 5 && x < 9 && z > 5 && z < 9 || y == 70 && d > 24 && d < 28);
        });
        ok(r.mesh().vertices() > 2000 && r.mesh().vertices() < 120_000, "size " + r.mesh().vertices()); ok(r.faint() < r.mesh().vertices(), "walkway layer found");
        int[] v = r.mesh().trimmed();
        for (int i = 0; i < v.length; i += Mesh.STRIDE) { float y = Float.intBitsToFloat(v[i + 1]); ok(y >= 57 && y <= 72, "ceiling left out, y=" + y); }
        ok(MapMesh.build(Layout.WHEEL, (x, y, z) -> false).mesh().vertices() > 0, "empty deck still has outlines");
        // Outward winding.
        Mesh b = new Mesh(); b.box(-1, -1, -1, 1, 1, 1, 0, 0); int[] q = b.trimmed();
        for (int i = 0; i < q.length; i += 15) {
            Vector3f p0 = at(q, i), p1 = at(q, i + 5), p2 = at(q, i + 10), n = new Vector3f(p1).sub(p0).cross(new Vector3f(p2).sub(p0));
            ok(n.dot(p0) > 0, "face winds outwards");
        }
    }
    static Vector3f at(int[] d, int i) { return new Vector3f(Float.intBitsToFloat(d[i]), Float.intBitsToFloat(d[i + 1]), Float.intBitsToFloat(d[i + 2])); }

    static void traffic() {
        List<SpaceTraffic.Body> x = SpaceTraffic.create(), y = SpaceTraffic.create();
        for (double t : new double[]{0, 31.5, 900, 86_000}) for (int i = 0; i < x.size(); i++) {
            x.get(i).update(t); y.get(i).update(t);
            ok(x.get(i).pos.equals(y.get(i).pos), "same sky for everyone");
            ok(x.get(i).fade == 0 || Math.hypot(x.get(i).pos.x, x.get(i).pos.z + 60) > 150, "keeps clear of station and shuttle: " + x.get(i).pos);
        }
    }

    static void text() {
        ok(Ui.clock(0).equals("0:00") && Ui.clock(1).equals("0:01") && Ui.clock(1200).equals("1:00") && Ui.clock(12_000).equals("10:00"), "clock");
        ok(Ui.luminance(Ui.legible(0x176BFF)) > .4f, "deep blue is lifted for text"); ok(Ui.alpha(0xFF123456, .5f) == 0x80123456, "alpha");
        float last = -1; for (int i = 0; i <= 15; i++) { float c = OrbitEffects.curve(i / 15f); ok(c > last, "light curve rises"); last = c; } near(last, 1, 1e-5, "full light");
    }
}

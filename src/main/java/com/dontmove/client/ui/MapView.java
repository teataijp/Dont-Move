package com.dontmove.client.ui;

import com.dontmove.core.Room;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.List;

/** Camera, layout and label placement of the station map. North is up, leaning a little towards where the player looks. Pure maths, GUI units, no Minecraft types. */
public final class MapView {
    static final float PITCH = 47, FOV = 30;
    /** Most the model turns and tips away from north-up, and how much taller than life it is drawn. */
    public static final float TURN = 26, TIP = 9;
    static final float TALL = 1.7f;
    /** Map area, checklist panel. */
    public int x, y, w, h, listX, listY, listW, listH;
    public float textScale;
    public final Matrix4f matrix = new Matrix4f();
    private float distance = 200, turn, tip, wantTurn, wantTip;
    private final Vector4f tmp = new Vector4f();

    /** Lays everything out for a GUI of the given size; guiScale keeps text at a readable physical size. */
    public void layout(int gw, int gh, double guiScale) {
        int m = Math.max(6, gh / 60);
        listW = Math.max(108, Math.min(210, gw * 27 / 100));
        int total = Math.min(gw - 2 * m, (int) (gh * 1.75f) + listW), left = (gw - total) / 2;
        listX = left + total - listW;
        x = left; w = listX - m - left; y = m + 24; h = gh - y - m;
        listY = y; listH = h;
        textScale = Math.max((float) Math.min(1, 1.25 / guiScale), Math.min(2, w / 430f));
        fit();
    }

    private void fit() {
        float lo = 60, hi = 900;
        for (int i = 0; i < 24; i++) { float d = (lo + hi) / 2; if (inside(d, 0, -TIP) && inside(d, 0, TIP) && inside(d, -TURN, TIP) && inside(d, TURN, TIP)) hi = d; else lo = d; }
        distance = hi; aim(distance, turn, tip);
    }

    public float turn() { return turn; }

    /** Feeds the change of view since the last frame, in degrees. The model answers at once whichever way the head turns, and stops at its limits. */
    public void look(float yaw, float pitch, float dt) {
        wantTurn = Math.max(-TURN, Math.min(TURN, wantTurn + yaw * .3f)); wantTip = Math.max(-TIP, Math.min(TIP, wantTip + pitch * .22f));
        float k = 1 - (float) Math.exp(-Math.max(0, dt) * 11);
        aim(distance, turn += (wantTurn - turn) * k, tip += (wantTip - tip) * k);
    }
    /** Back to north-up, for the moment the map is opened. */
    public void straighten() { turn = tip = wantTurn = wantTip = 0; aim(distance, 0, 0); }

    private void aim(float distance, float turn, float tip) {
        double p = Math.toRadians(PITCH + tip);
        matrix.setPerspective((float) Math.toRadians(FOV), Math.max(.2f, (float) w / h), 10, 1500)
                .lookAt(0, 64 + (float) Math.sin(p) * distance, (float) Math.cos(p) * distance, 0, 64, 0, 0, 1, 0)
                .rotateY((float) Math.toRadians(turn)).translate(0, 64, 0).scale(1, TALL, 1).translate((float) -com.dontmove.core.Layout.now().midX, -64, (float) -com.dontmove.core.Layout.now().midZ);
    }

    private boolean inside(float d, float turn, float tip) {
        aim(d, turn, tip);
        Vector3f v = new Vector3f();
        for (com.dontmove.core.Plan.Zone q : com.dontmove.core.Layout.now().zones) for (int i = 0; i < q.outline.length; i += 2) {
            double mx = com.dontmove.core.Layout.now().midX, mz = com.dontmove.core.Layout.now().midZ, ox = q.outline[i] - mx, oz = q.outline[i + 1] - mz, k = 1 + 2.5 / Math.max(1, Math.hypot(ox, oz)); // outer wall
            project((float) (mx + ox * k), 64, (float) (mz + oz * k), v);
            if (v.x < x + 4 || v.x > x + w - 4 || v.y < y + 8 || v.y > y + h - 12) return false;
        }
        return true;
    }

    /** World position to GUI position; z grows with distance from the map camera. */
    public Vector3f project(float px, float py, float pz, Vector3f out) {
        matrix.transform(tmp.set(px, py, pz, 1));
        return out.set(x + (tmp.x / tmp.w * .5f + .5f) * w, y + (.5f - tmp.y / tmp.w * .5f) * h, tmp.w);
    }

    public static final class Label {
        public final Room room;
        public final float text;
        public float cx, cy, w, h, depth, scale, anchorX, anchorY;
        private float dx, dy; private boolean settled;
        public Label(Room r, float width) { room = r; text = w = width; h = 9; }
        /** Where to draw it: the free spot found this frame is approached, never jumped to. */
        public void settle(float dt) {
            float k = settled ? 1 - (float) Math.exp(-dt * 9) : 1; settled = true;
            dx += (cx - anchorX - dx) * k; dy += (cy - anchorY - dy) * k;
            cx = anchorX + dx; cy = anchorY + dy;
        }
    }

    /** Positions labels at room centres, sizes them by depth, then separates overlaps with each other and with task pins. */
    public void place(List<Label> labels, List<float[]> fixed) {
        Vector3f v = new Vector3f(); float near = Float.MAX_VALUE, far = 0;
        for (Label l : labels) {
            project((float) l.room.cx(), 64, (float) l.room.cz(), v);
            l.anchorX = l.cx = v.x; l.anchorY = l.cy = v.y; l.depth = v.z; near = Math.min(near, v.z); far = Math.max(far, v.z);
        }
        for (Label l : labels) {
            float t = far > near ? (l.depth - near) / (far - near) : 0;
            l.scale = textScale * (1.08f - .20f * t); l.w = l.text * l.scale + 6; l.h = 9 * l.scale + 3;
        }
        for (int pass = 0; pass < 60; pass++) {
            boolean moved = false;
            for (int i = 0; i < labels.size(); i++) for (int j = i + 1; j < labels.size(); j++) {
                Label a = labels.get(i), b = labels.get(j);
                float ox = (a.w + b.w) / 2 + 2 - Math.abs(a.cx - b.cx), oy = (a.h + b.h) / 2 + 1 - Math.abs(a.cy - b.cy);
                if (ox <= 0 || oy <= 0) continue;
                moved = true;
                if (oy <= ox) { float s = a.cy <= b.cy ? .5f : -.5f; a.cy -= s * oy; b.cy += s * oy; } else { float s = a.cx <= b.cx ? .5f : -.5f; a.cx -= s * ox; b.cx += s * ox; }
            }
            // Task pins (centre x, centre y, width, height) stay put, names step aside.
            for (Label l : labels) for (float[] f : fixed) {
                float ox = (l.w + f[2]) / 2 + 1 - Math.abs(l.cx - f[0]), oy = (l.h + f[3]) / 2 + 1 - Math.abs(l.cy - f[1]);
                if (ox <= 0 || oy <= 0) continue;
                moved = true;
                if (oy <= ox) l.cy += (l.cy < f[1] ? -1 : 1) * oy * .7f; else l.cx += (l.cx < f[0] ? -1 : 1) * ox * .7f;
            }
            for (Label l : labels) {
                l.cx = Math.max(x + l.w / 2, Math.min(x + w - l.w / 2, l.cx)); l.cy = Math.max(y + l.h / 2, Math.min(y + h - l.h / 2, l.cy));
            }
            if (!moved) break;
        }
    }

    /** Checklist row height that fits n entries; under 15 the rows become single lines. */
    public int rowHeight(int n, int available) { return Math.max(8, Math.min(24, available / Math.max(1, n))); }
}

package com.dontmove.item;

import org.joml.Quaterniond;
import org.joml.Vector3d;

/**
 * A small rigid body: swept core box (never tunnels), oriented contact points with impulses, friction, rolling and sleep.
 * Works on plain numbers so it can be tested without a game. Blocks and ticks throughout.
 */
public final class PropBody {
    public static final double GRAVITY = .045;

    public interface Listener {
        /** Strongest contact of a substep. speed is the incoming normal speed. Return false to stop simulating this tick. */
        boolean impact(double speed, double nx, double ny, double nz, double px, double py, double pz);
        /** After each substep's motion. Return false to stop. */
        boolean moved(double ox, double oy, double oz);
    }

    public final double mass, restitution, friction, drag;
    public final double[] half = new double[3];
    private final int cyl; private final boolean sphere; private final boolean upright;
    /** Set while an object is being put down: objects with a base land on it. Cleared by throws and blows. */
    public boolean righting;
    private final double[] invI = new double[3];
    private final double core, reach;
    private final double[] pts;
    private final double[] cpt = new double[3 * 24];

    public double x, y, z, vx, vy, vz, wx, wy, wz;
    public final Quaterniond q = new Quaterniond();
    public boolean contact;
    public int still, age;
    /** Outward thrust applied each tick along the body's +Y axis (burst can). */
    public double thrust;

    private double[] box; private int boxes;
    private final Vector3d t1 = new Vector3d(), t2 = new Vector3d();
    private double impSpeed, inx, iny, inz, ipx, ipy, ipz;

    public PropBody(PropDef d) {
        mass = d.mass; restitution = d.restitution; friction = d.friction; drag = d.drag; cyl = d.cylAxis(); sphere = d.sphere(); upright = righting = d.upright;
        for (int i = 0; i < 3; i++) half[i] = d.h(i);
        double a = half[0] * half[0], b = half[1] * half[1], c = half[2] * half[2], k = 3.0;
        invI[0] = k / Math.max(1e-4, b + c); invI[1] = k / Math.max(1e-4, a + c); invI[2] = k / Math.max(1e-4, a + b); // per unit mass
        double min = Math.min(half[0], Math.min(half[1], half[2]));
        core = Math.max(.012, Math.min(.3, min * .7));
        reach = Math.sqrt(a + b + c);
        pts = points();
    }

    private double[] points() {
        if (sphere) return new double[0];
        java.util.ArrayList<double[]> l = new java.util.ArrayList<>();
        if (cyl >= 0) {
            int u = (cyl + 1) % 3, v = (cyl + 2) % 3;
            for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 8; i++) {
                double[] p = new double[3]; double ang = Math.PI * i / 4;
                p[cyl] = s * half[cyl]; p[u] = Math.cos(ang) * half[u]; p[v] = Math.sin(ang) * half[v]; l.add(p);
            }
        } else {
            for (int i = 0; i < 8; i++) l.add(new double[]{(i & 1) == 0 ? -half[0] : half[0], (i & 2) == 0 ? -half[1] : half[1], (i & 4) == 0 ? -half[2] : half[2]});
            int long_ = half[0] >= half[1] && half[0] >= half[2] ? 0 : half[1] >= half[2] ? 1 : 2, u = (long_ + 1) % 3, v = (long_ + 2) % 3;
            for (int i = 0; i < 4; i++) { double[] p = new double[3]; p[u] = (i & 1) == 0 ? -half[u] : half[u]; p[v] = (i & 2) == 0 ? -half[v] : half[v]; l.add(p); }
            for (int i = 0; i < 6; i++) { double[] p = new double[3]; p[i / 2] = (i & 1) == 0 ? -half[i / 2] : half[i / 2]; l.add(p); }
        }
        double[] out = new double[l.size() * 3];
        for (int i = 0; i < l.size(); i++) System.arraycopy(l.get(i), 0, out, i * 3, 3);
        return out;
    }

    public double reach() { return reach; }
    public double speed() { return Math.sqrt(vx * vx + vy * vy + vz * vz); }

    /** World axis-aligned half extent along axis for the current orientation. */
    public double extent(int axis) { return extent(q, half, axis, cyl, sphere); }

    public static double extent(Quaterniond q, double[] h, int axis, int cyl, boolean sphere) {
        if (sphere) return h[0];
        double x = q.x, y = q.y, z = q.z, w = q.w, a, b, c;
        if (axis == 0) { a = 1 - 2 * (y * y + z * z); b = 2 * (x * y - z * w); c = 2 * (x * z + y * w); }
        else if (axis == 1) { a = 2 * (x * y + z * w); b = 1 - 2 * (x * x + z * z); c = 2 * (y * z - x * w); }
        else { a = 2 * (x * z - y * w); b = 2 * (y * z + x * w); c = 1 - 2 * (x * x + y * y); }
        if (cyl >= 0) { double k = Math.abs(cyl == 0 ? a : cyl == 1 ? b : c); return k * h[cyl] + Math.sqrt(Math.max(0, 1 - k * k)) * h[(cyl + 1) % 3]; }
        return Math.abs(a) * h[0] + Math.abs(b) * h[1] + Math.abs(c) * h[2];
    }

    /** boxes: count x (minX minY minZ maxX maxY maxZ). Returns true when the body has come to rest. */
    public boolean tick(double[] solid, int count, Listener l) {
        box = solid; boxes = count; age++;
        contact = false;
        double sp = Math.max(speed(), Math.sqrt(wx * wx + wy * wy + wz * wz) * reach);
        int n = (int) Math.max(2, Math.min(10, Math.ceil(sp / Math.max(.05, Math.min(.16, core * 3)))));
        double dt = 1.0 / n;
        if (upright && righting && speed() < .55) { // self-righting objects land on their base
            t1.set(0, 1, 0); q.transform(t1);
            wx = wx * .8 - t1.z * .12; wz = wz * .8 + t1.x * .12;
        }
        if (thrust > 0) { t1.set(0, 1, 0); q.transform(t1); vx -= t1.x * thrust; vy -= t1.y * thrust; vz -= t1.z * thrust; wx += Math.sin(age * 1.7) * .08; wz += Math.cos(age * 2.3) * .08; }
        for (int i = 0; i < n; i++) {
            vy -= GRAVITY * dt;
            double ox = x, oy = y, oz = z;
            impSpeed = 0;
            sweep(vx * dt, vy * dt, vz * dt, true);
            spin(dt);
            contacts();
            if (!l.moved(ox, oy, oz)) return false;
            if (impSpeed > 0 && !l.impact(impSpeed, inx, iny, inz, ipx, ipy, ipz)) return false;
        }
        double air = 1 - drag; vx *= air; vz *= air; vy *= drag > .02 ? air : .995;
        if (drag > .02 && !contact) { // sheets flutter
            double a = age * .33; vx += Math.sin(a) * .012; vz += Math.cos(a * .8) * .012; wx += Math.cos(a) * .035; wz -= Math.sin(a * .8) * .035;
        }
        double ad = contact ? sphere ? .985 : cyl >= 0 ? .97 : .82 : .992; wx *= ad; wy *= contact ? .85 : .992; wz *= ad;
        if (contact && round()) { vx *= .985; vz *= .985; }
        if (contact && thrust <= 0 && speed() < .07) ease();
        double w = Math.sqrt(wx * wx + wy * wy + wz * wz) * reach, v = speed();
        if (contact && thrust <= 0 && v < .05 && w < .12) { vx *= .8; vz *= .8; wx *= .7; wy *= .7; wz *= .7; }
        if (w > 1.4) { double k = 1.4 / w; wx *= k; wy *= k; wz *= k; }
        if (v > 3) { double k = 3 / v; vx *= k; vy *= k; vz *= k; }
        if (thrust <= 0 && contact && v < .024 && w < .035) still++; else still = Math.max(0, still - 2);
        if (still >= 5 || age > 160 && contact && v < .06 && w < .12) { settle(); return true; }
        return false;
    }

    private boolean round() { return sphere || cyl >= 0; }

    private void spin(double dt) {
        double a = Math.sqrt(wx * wx + wy * wy + wz * wz) * dt;
        if (a < 1e-7) return;
        double s = Math.sin(a / 2) / (a / dt);
        q.premul(new Quaterniond(wx * s, wy * s, wz * s, Math.cos(a / 2))).normalize();
    }

    /** Moves the core box, stopping at surfaces. With impulses it also bounces or slides. */
    private void sweep(double dx, double dy, double dz, boolean impulse) {
        double cy = clip(1, dy); y += cy;
        boolean xFirst = Math.abs(dx) >= Math.abs(dz);
        double cx, cz;
        if (xFirst) { cx = clip(0, dx); x += cx; cz = clip(2, dz); z += cz; } else { cz = clip(2, dz); z += cz; cx = clip(0, dx); x += cx; }
        if (!impulse) return;
        if (cy != dy) hit(0, -Math.signum(dy), 0, 0, -Math.signum(dy) * -core, 0);
        if (cx != dx) hit(-Math.signum(dx), 0, 0, Math.signum(dx) * core, 0, 0);
        if (cz != dz) hit(0, 0, -Math.signum(dz), 0, 0, Math.signum(dz) * core);
    }

    private double clip(int ax, double d) {
        if (d == 0) return 0;
        for (int i = 0; i < boxes; i++) {
            int o = i * 6;
            double a0 = pos(ax) - core, a1 = pos(ax) + core;
            int u = (ax + 1) % 3, v = (ax + 2) % 3;
            if (pos(u) + core <= box[o + u] + 1e-7 || pos(u) - core >= box[o + 3 + u] - 1e-7 || pos(v) + core <= box[o + v] + 1e-7 || pos(v) - core >= box[o + 3 + v] - 1e-7) continue;
            if (d > 0 && a1 <= box[o + ax] + 1e-7) d = Math.min(d, Math.max(0, box[o + ax] - a1));
            else if (d < 0 && a0 >= box[o + 3 + ax] - 1e-7) d = Math.max(d, Math.min(0, box[o + 3 + ax] - a0));
        }
        return d;
    }

    private double pos(int a) { return a == 0 ? x : a == 1 ? y : z; }

    /** Impulse at offset r with outward normal n. */
    private void hit(double nx, double ny, double nz, double rx, double ry, double rz) {
        contact = true;
        double pvx = vx + wy * rz - wz * ry, pvy = vy + wz * rx - wx * rz, pvz = vz + wx * ry - wy * rx;
        double vn = pvx * nx + pvy * ny + pvz * nz;
        if (vn >= 0) return;
        if (-vn > impSpeed) { impSpeed = -vn; inx = nx; iny = ny; inz = nz; ipx = x + rx; ipy = y + ry; ipz = z + rz; }
        double e = -vn > .055 ? restitution : 0;
        double j = -(1 + e) * vn / (1 + angular(rx, ry, rz, nx, ny, nz));
        push(rx, ry, rz, nx * j, ny * j, nz * j);
        double tx = pvx - vn * nx, ty = pvy - vn * ny, tz = pvz - vn * nz, tl = Math.sqrt(tx * tx + ty * ty + tz * tz);
        if (tl < 1e-6) return;
        tx /= tl; ty /= tl; tz /= tl;
        double jt = Math.min(friction * j, tl / (1 + angular(rx, ry, rz, tx, ty, tz)));
        push(rx, ry, rz, -tx * jt, -ty * jt, -tz * jt);
    }

    /** Impulses are per unit mass. */
    public void push(double rx, double ry, double rz, double jx, double jy, double jz) {
        vx += jx; vy += jy; vz += jz;
        t1.set(ry * jz - rz * jy, rz * jx - rx * jz, rx * jy - ry * jx); inertia(t1);
        wx += t1.x; wy += t1.y; wz += t1.z;
    }

    private double angular(double rx, double ry, double rz, double nx, double ny, double nz) {
        double cx = ry * nz - rz * ny, cy = rz * nx - rx * nz, cz = rx * ny - ry * nx;
        t2.set(cx, cy, cz); inertia(t2);
        return cx * t2.x + cy * t2.y + cz * t2.z;
    }

    private void inertia(Vector3d v) { q.transformInverse(v); v.mul(invI[0], invI[1], invI[2]); q.transform(v); }

    private void contacts() {
        double px = 0, py = 0, pz = 0; // positional correction per axis, largest magnitude wins
        if (sphere) {
            double r = half[0];
            for (int i = 0; i < boxes; i++) {
                int o = i * 6;
                double qx = Math.max(box[o], Math.min(x, box[o + 3])), qy = Math.max(box[o + 1], Math.min(y, box[o + 4])), qz = Math.max(box[o + 2], Math.min(z, box[o + 5]));
                double dx = x - qx, dy = y - qy, dz = z - qz, d2 = dx * dx + dy * dy + dz * dz;
                if (d2 >= r * r || d2 < 1e-12) continue;
                double d = Math.sqrt(d2); dx /= d; dy /= d; dz /= d;
                if (dy < .95 && dy > .05 && inside(qx, qy + 1e-4, qz) ) continue;
                hit(dx, dy, dz, -dx * r, -dy * r, -dz * r);
                double p = r - d; px = max(px, dx * p); py = max(py, dy * p); pz = max(pz, dz * p);
            }
        } else {
            int n = pts.length; double[] src = pts;
            if (cyl >= 0) { n = rolling(); if (n > 0) src = cpt; else { n = pts.length; } }
            for (int i = 0; i < n; i += 3) {
                double rx = src[i], ry = src[i + 1], rz = src[i + 2];
                if (src == pts) { t1.set(rx, ry, rz); q.transform(t1); rx = t1.x; ry = t1.y; rz = t1.z; }
                double wxp = x + rx, wyp = y + ry, wzp = z + rz;
                for (int b = 0; b < boxes; b++) {
                    int o = b * 6;
                    if (wxp <= box[o] || wxp >= box[o + 3] || wyp <= box[o + 1] || wyp >= box[o + 4] || wzp <= box[o + 2] || wzp >= box[o + 5]) continue;
                    double best = 1e9; int ax = -1, sg = 0;
                    for (int a = 0; a < 3; a++) {
                        double c = pos(a), pw = a == 0 ? wxp : a == 1 ? wyp : wzp, d; int s;
                        if (c >= box[o + 3 + a]) { d = box[o + 3 + a] - pw; s = 1; } else if (c <= box[o + a]) { d = pw - box[o + a]; s = -1; } else continue;
                        if (d >= best) continue;
                        double e = (d + 1e-4) * s; // ignore seams between touching boxes
                        if (inside(wxp + (a == 0 ? e : 0), wyp + (a == 1 ? e : 0), wzp + (a == 2 ? e : 0))) continue;
                        best = d; ax = a; sg = s;
                    }
                    if (ax < 0) continue;
                    hit(ax == 0 ? sg : 0, ax == 1 ? sg : 0, ax == 2 ? sg : 0, rx, ry, rz);
                    if (ax == 0) px = max(px, best * sg); else if (ax == 1) py = max(py, best * sg); else pz = max(pz, best * sg);
                }
            }
        }
        if (px != 0 || py != 0 || pz != 0) sweep(px, py, pz, false);
    }

    private boolean inside(double a, double b, double c) {
        for (int i = 0; i < boxes; i++) { int o = i * 6; if (a > box[o] && a < box[o + 3] && b > box[o + 1] && b < box[o + 4] && c > box[o + 2] && c < box[o + 5]) return true; }
        return false;
    }

    private static double max(double a, double b) { return Math.abs(b) > Math.abs(a) ? b : a; }

    /** Lowest rim points toward each world direction, so a lying cylinder rolls smoothly. Returns 0 when it stands up. */
    private int rolling() {
        t1.set(cyl == 0 ? 1 : 0, cyl == 1 ? 1 : 0, cyl == 2 ? 1 : 0); q.transform(t1);
        double ax = t1.x, ay = t1.y, az = t1.z;
        if (Math.abs(ay) > .75) return 0;
        double r = half[(cyl + 1) % 3], h = half[cyl]; int n = 0;
        for (int d = 0; d < 6; d++) {
            double s = (d & 1) == 0 ? -1 : 1, dx = d < 2 ? s : 0, dy = d >= 2 && d < 4 ? s : 0, dz = d >= 4 ? s : 0;
            double k = dx * ax + dy * ay + dz * az; dx -= k * ax; dy -= k * ay; dz -= k * az;
            double l = Math.sqrt(dx * dx + dy * dy + dz * dz); if (l < .2) continue;
            for (int e = -1; e <= 1; e += 2) { cpt[n++] = dx / l * r + ax * h * e; cpt[n++] = dy / l * r + ay * h * e; cpt[n++] = dz / l * r + az * h * e; }
        }
        return n;
    }

    /** The small rotation that would lay the body flat on a face or on its side, or null when it is not nearly flat. */
    private Quaterniond flat(double minUp, double maxTilt) {
        if (sphere) return null;
        for (int a = 0; a < 3; a++) {
            if (cyl >= 0 && a != cyl) continue;
            t1.set(a == 0 ? 1 : 0, a == 1 ? 1 : 0, a == 2 ? 1 : 0); q.transform(t1);
            if (Math.abs(t1.y) > minUp) { double s = Math.signum(t1.y); return new Quaterniond().rotationTo(t1.x * s, t1.y * s, t1.z * s, 0, 1, 0); }
            if (a == cyl && Math.abs(t1.y) < maxTilt) { double l = Math.hypot(t1.x, t1.z); return new Quaterniond().rotationTo(t1.x, t1.y, t1.z, t1.x / l, 0, t1.z / l); }
        }
        return null;
    }

    /** Impulses alone let light objects see-saw between their ends; ease the last few degrees instead. */
    private void ease() {
        Quaterniond f = flat(.975, .16);
        if (f == null) return;
        q.premul(new Quaterniond().slerp(f, .4)).normalize();
        double keep = 0, ax = 0, ay = 0, az = 0;
        if (cyl >= 0) { t1.set(cyl == 0 ? 1 : 0, cyl == 1 ? 1 : 0, cyl == 2 ? 1 : 0); q.transform(t1); ax = t1.x; ay = t1.y; az = t1.z; keep = (wx * ax + wy * ay + wz * az) * .85; }
        wx = wx * .15 + ax * keep; wz = wz * .15 + az * keep; wy = cyl >= 0 ? wy * .15 + ay * keep : wy * .8;
    }

    /** Snaps small residual tilts flat and seats the body on the surface below. */
    public void settle() {
        vx = vy = vz = wx = wy = wz = 0; still = 0;
        Quaterniond f = flat(.97, .2);
        if (f != null) q.premul(f).normalize();
        double h = extent(1), top = -1e9, ex = Math.min(core, extent(0)), ez = Math.min(core, extent(2));
        for (int i = 0; i < boxes; i++) { int o = i * 6; if (x + ex > box[o] && x - ex < box[o + 3] && z + ez > box[o + 2] && z - ez < box[o + 5] && box[o + 4] <= y && box[o + 4] > top) top = box[o + 4]; }
        if (Math.abs(top + h - y) < .08) y = top + h;
    }
}

package com.dontmove.audio.acoustic;

import com.dontmove.core.Room;

/**
 * The one acoustic model of the station, shared by voice, sound effects and hunting. Rooms are joined by 24 permanently
 * open arches: one between neighbouring departments and one from each department to the promenade. For a source and a
 * listener it compares the straight line (attenuated by whatever it crosses) with the shortest way through open arches.
 * Ducts are not part of the graph. The shuttle and the station never connect. Immutable, so any thread may query it.
 */
public final class Acoustics {
    public static final double MAX_RANGE = 200;
    private static final double EAR = 65.6;
    private static final float ROOM_FILL = 0.65f, FLOOR = 0.004f;

    private enum Zone { STATION, SHUTTLE, NONE }

    /** An open arch: centre, half width and horizontal tangent. */
    private record Arch(Room a, Room b, double x, double z, double half, double tx, double tz) {
        Point at(double t) { return new Point(x + tx * t, EAR, z + tz * t); }
        /** Where the shortest line from p to q bends around this opening. */
        Point cross(Point p, Point q) {
            double nx = -tz, nz = tx;
            double dp = Math.abs((p.x() - x) * nx + (p.z() - z) * nz), dq = Math.abs((q.x() - x) * nx + (q.z() - z) * nz);
            double sp = (p.x() - x) * tx + (p.z() - z) * tz, sq = (q.x() - x) * tx + (q.z() - z) * tz;
            double t = dp + dq < 1e-6 ? (sp + sq) / 2 : sp + (sq - sp) * dp / (dp + dq);
            return at(Math.max(-half, Math.min(half, t)));
        }
    }

    private final Medium medium;
    private final Arch[] arches = new Arch[24];
    private final double[][] dist = new double[24][24];
    private final int[][] next = new int[24][24];
    private final int[][] ofRoom = new int[Room.values().length][];

    public Acoustics(Medium medium) {
        this.medium = medium;
        for (int i = 0; i < 12; i++) {
            Room r = Room.values()[i + 1], n = Room.values()[(i + 1) % 12 + 1];
            arches[i] = side(r, n);
            arches[12 + i] = promenade(r);
        }
        for (Room r : Room.values()) {
            int c = 0; int[] tmp = new int[24];
            for (int i = 0; i < 24; i++) if (arches[i].a == r || arches[i].b == r) tmp[c++] = i;
            ofRoom[r.ordinal()] = java.util.Arrays.copyOf(tmp, c);
        }
        for (int i = 0; i < 24; i++) for (int j = 0; j < 24; j++) {
            next[i][j] = j;
            boolean share = arches[i].a == arches[j].a || arches[i].a == arches[j].b || arches[i].b == arches[j].a || arches[i].b == arches[j].b;
            dist[i][j] = i == j ? 0 : share ? arches[i].at(0).distance(arches[j].at(0)) : 1e9;
        }
        for (int k = 0; k < 24; k++) for (int i = 0; i < 24; i++) for (int j = 0; j < 24; j++)
            if (dist[i][k] + dist[k][j] < dist[i][j] - 1e-9) { dist[i][j] = dist[i][k] + dist[k][j]; next[i][j] = next[i][k]; }
    }

    /** Finds the real opening on the radial wall between two neighbours; falls back to the design position. */
    private Arch side(Room r, Room n) {
        double from = Double.NaN, best = 0, c = 43;
        for (double d = 31; d <= 54.01; d += 0.5) {
            boolean open = d < 54 && open(r.x(d, 15), r.z(d, 15));
            if (open && Double.isNaN(from)) from = d;
            if (!open && !Double.isNaN(from)) { if (d - from > best) { best = d - from; c = (d + from - 0.5) / 2; } from = Double.NaN; }
        }
        if (best < 2 || best > 16) { best = 6; c = 43; }
        double sx = r.x(1, 15), sz = r.z(1, 15);
        return new Arch(r, n, sx * c, sz * c, Math.max(0.5, best / 2 - 0.5), sx, sz);
    }

    private Arch promenade(Room r) {
        double from = Double.NaN, best = 0, c = 0;
        for (double o = -14; o <= 14.01; o++) {
            boolean open = o < 14 && open(r.x(29.6, o), r.z(29.6, o)) && open(r.x(30.4, o), r.z(30.4, o)) && open(r.x(31.2, o), r.z(31.2, o));
            if (open && Double.isNaN(from)) from = o;
            if (!open && !Double.isNaN(from)) { if (o - from > best) { best = o - from; c = (o + from - 1) / 2; } from = Double.NaN; }
        }
        double half = Math.toRadians(best) * 30 / 2;
        if (half < 1 || best > 26) { half = 3; c = 0; }
        return new Arch(r, Room.ATRIUM, r.x(30, c), r.z(30, c), Math.max(0.5, half - 0.5), Math.cos(Math.toRadians(r.bearing() + c)), Math.sin(Math.toRadians(r.bearing() + c)));
    }

    private boolean open(double x, double z) {
        int bx = floor(x), bz = floor(z);
        return medium.at(bx, 64, bz) == Medium.OPEN && medium.at(bx, 65, bz) == Medium.OPEN;
    }

    private static Zone zone(Point p) {
        if (p.z() < -98 && p.y() > 80) return Zone.SHUTTLE;
        return p.x() * p.x() + p.z() * p.z() < 58 * 58 && p.y() > 40 && p.y() < 110 ? Zone.STATION : Zone.NONE;
    }

    public Route route(Point s, Point l) { return route(s, l, false, false); }

    /**
     * Null when nothing at all gets through. sDuct / lDuct mark an end inside the ventilation: such an end only has its
     * direct line, and only to the room it is above, so ducts never carry a voice from one department to another.
     */
    public Route route(Point s, Point l, boolean sDuct, boolean lDuct) {
        Zone z = zone(s);
        double d = s.distance(l);
        if (z == Zone.NONE || z != zone(l) || d > MAX_RANGE) return null;
        Room rs = z == Zone.STATION ? Room.at(s.x(), s.z()) : null, rl = z == Zone.STATION ? Room.at(l.x(), l.z()) : null;
        boolean duct = sDuct || lDuct;
        if (duct && rs != rl) return null;
        Route best = direct(s, l, d);
        if (best.transmission() > 0.999f) return best;
        if (z == Zone.SHUTTLE || rs == rl && !duct) {
            Route fill = new Route(d * 1.1, ROOM_FILL, 0.6f, s, 1);
            if (fill.effective() < best.effective()) best = fill;
        }
        if (z == Zone.STATION && !duct && rs != null && rl != null && rs != rl) {
            Route open = around(s, l, rs, rl);
            if (open != null && open.effective() < best.effective()) best = open;
        }
        return best.transmission() <= FLOOR ? null : best;
    }

    private Route direct(Point s, Point l, double d) {
        float[] out = new float[2];
        open(s, l, out);
        return new Route(d, out[0], out[1], s, 0);
    }

    /** Best of the straight line and three close alternatives, so that small obstacles do not shadow but walls do. */
    private void open(Point s, Point l, float[] out) {
        out[0] = out[1] = 1;
        cast(s, l, out);
        double dx = l.x() - s.x(), dz = l.z() - s.z(), h = Math.max(1e-3, Math.hypot(dx, dz)), ox = -dz / h * 0.6, oz = dx / h * 0.6;
        if (out[0] >= 1 || h < 1) return;
        float[] alt = new float[2];
        for (int i = 0; i < 3; i++) {
            double k = i == 0 ? 0 : i == 1 ? 1 : -1, up = i == 0 ? 1.1 : 0;
            alt[0] = alt[1] = 1;
            cast(s.plus(ox * k, up, oz * k), l.plus(ox * k, up, oz * k), alt);
            alt[0] *= 0.92f; alt[1] *= 0.85f;
            if (alt[0] > out[0]) { out[0] = alt[0]; out[1] = alt[1]; }
        }
    }

    /** Grid walk between two points. The cells holding the end points are ignored. */
    private void cast(Point a, Point b, float[] out) {
        int x = floor(a.x()), y = floor(a.y()), z = floor(a.z()), ex = floor(b.x()), ey = floor(b.y()), ez = floor(b.z());
        double dx = b.x() - a.x(), dy = b.y() - a.y(), dz = b.z() - a.z();
        int sx = dx > 0 ? 1 : -1, sy = dy > 0 ? 1 : -1, sz = dz > 0 ? 1 : -1;
        double ix = dx == 0 ? 1e9 : Math.abs(1 / dx), iy = dy == 0 ? 1e9 : Math.abs(1 / dy), iz = dz == 0 ? 1e9 : Math.abs(1 / dz);
        double tx = dx == 0 ? 1e9 : (dx > 0 ? x + 1 - a.x() : a.x() - x) * ix, ty = dy == 0 ? 1e9 : (dy > 0 ? y + 1 - a.y() : a.y() - y) * iy, tz = dz == 0 ? 1e9 : (dz > 0 ? z + 1 - a.z() : a.z() - z) * iz;
        float level = 1, treble = 1; int prev = Medium.OPEN;
        for (int n = Math.abs(ex - x) + Math.abs(ey - y) + Math.abs(ez - z); n > 1; n--) {
            if (tx <= ty && tx <= tz) { x += sx; tx += ix; } else if (ty <= tz) { y += sy; ty += iy; } else { z += sz; tz += iz; }
            int m = medium.at(x, y, z);
            if (m != Medium.OPEN) {
                if (prev == Medium.OPEN) { level *= Medium.FIRST[m]; treble *= Medium.TREBLE[m]; } else level *= Medium.MORE[m];
                if (level < FLOOR) { out[0] = 0; out[1] = 0; return; }
            }
            prev = m;
        }
        out[0] = level; out[1] = treble;
    }

    private Route around(Point s, Point l, Room rs, Room rl) {
        double best = 1e8; int bi = -1, bj = -1;
        for (int i : ofRoom[rs.ordinal()]) {
            double a = s.distance(arches[i].cross(s, l));
            for (int j : ofRoom[rl.ordinal()]) {
                double t = i == j ? a + arches[j].cross(s, l).distance(l) : a + dist[i][j] + arches[j].at(0).distance(l);
                if (t < best) { best = t; bi = i; bj = j; }
            }
        }
        if (bi < 0) return null;
        Arch[] via = new Arch[26]; int n = 0;
        for (int i = bi; ; i = next[i][bj]) { via[n++] = arches[i]; if (i == bj || n > 24) break; }
        Point[] p = new Point[n + 2];
        p[0] = s; p[n + 1] = l;
        for (int i = 0; i < n; i++) p[i + 1] = via[i].at(0);
        for (int pass = 0; pass < 4; pass++) for (int i = 1; i <= n; i++) p[i] = via[i - 1].cross(p[i - 1], p[i + 1]);
        double len = 0; float level = 1, treble = 1; float[] leg = new float[2];
        for (int i = 0; i <= n; i++) {
            len += p[i].distance(p[i + 1]);
            open(p[i], p[i + 1], leg);
            level *= Math.max(0.75f, leg[0]); treble *= Math.max(0.7f, leg[1]);   // furniture in the way is walked around
            if (i > 0) {
                double ax = p[i].x() - p[i - 1].x(), az = p[i].z() - p[i - 1].z(), bx = p[i + 1].x() - p[i].x(), bz = p[i + 1].z() - p[i].z();
                double cos = (ax * bx + az * bz) / Math.max(1e-6, Math.hypot(ax, az) * Math.hypot(bx, bz));
                float bend = (float) (Math.acos(Math.max(-1, Math.min(1, cos))) / Math.PI);
                level *= 1 - 0.4f * bend; treble *= 1 - 0.8f * bend;
            }
        }
        return new Route(len, level, treble, p[n], n);
    }

    private static int floor(double v) { return (int) Math.floor(v); }

    /** Measured openings, for diagnostics and layout tests: rooms, distance from the deck centre and half width. */
    public java.util.List<String> describe() {
        java.util.List<String> out = new java.util.ArrayList<>();
        for (Arch a : arches) out.add(String.format(java.util.Locale.ROOT, "%s-%s r=%.1f half=%.1f", a.a, a.b, Math.hypot(a.x, a.z), a.half));
        return out;
    }
}

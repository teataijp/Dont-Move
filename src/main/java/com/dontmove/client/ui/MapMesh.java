package com.dontmove.client.ui;

import com.dontmove.client.render.Mesh;
import com.dontmove.core.Room;

/**
 * Low poly hologram of the main deck, extracted from the authored template: every solid column becomes a merged floor,
 * furniture or wall block, walkways overhead become a faint second layer. Ceilings are left off. Works on any solidity source.
 */
public final class MapMesh {
    private MapMesh() {}
    public interface Solid { boolean at(int x, int y, int z); }
    /** Vertices from faint on are drawn blended after everything else. */
    public record Result(Mesh mesh, int faint) {}

    static final int R = 58, N = R * 2 + 1, FLOOR = 63, CAP = 5, HULL = 0x8FA3C4;
    private static final int FURNITURE = 1, WALL = 2, WALKWAY = 3, OUTLINE = 4;

    public static Result build(Solid s) {
        // top[x][z]: 0 nothing, otherwise surface height above y=60 (floor 63 gives 4).
        int[] top = new int[N * N], room = new int[N * N];
        for (int z = 0; z < N; z++) for (int x = 0; x < N; x++) {
            int wx = x - R, wz = z - R, i = x + z * N;
            Room r = Room.at(wx + .5, wz + .5);
            room[i] = r == null ? -1 : r.ordinal();
            if (wx * wx + wz * wz > R * R) continue;
            int y = FLOOR;
            if (!s.at(wx, y, wz)) { while (y > FLOOR - 3 && !s.at(wx, y, wz)) y--; if (!s.at(wx, y, wz)) continue; }
            while (y < FLOOR + CAP && s.at(wx, y + 1, wz)) y++;
            top[i] = y - 59;
        }
        Mesh m = new Mesh();
        surfaces(m, top, room);
        outlines(m);
        int faint = m.vertices();
        walkways(m, s);
        return new Result(m, faint);
    }

    private static int kind(int h) { return h <= 4 ? 0 : h <= 6 ? FURNITURE : WALL; }
    private static int color(int room) { return Mesh.color(room < 0 ? HULL : Room.values()[room].color, 255); }

    private static void surfaces(Mesh m, int[] top, int[] room) {
        boolean[] done = new boolean[N * N];
        for (int z = 0; z < N; z++) for (int x = 0; x < N; x++) {
            int i = x + z * N, h = top[i], r = room[i];
            if (h == 0 || done[i]) continue;
            int w = 1; while (x + w < N && same(top, room, done, i + w, h, r)) w++;
            int d = 1; grow: while (z + d < N) { for (int k = 0; k < w; k++) if (!same(top, room, done, i + k + d * N, h, r)) break grow; d++; }
            for (int a = 0; a < d; a++) for (int b = 0; b < w; b++) done[i + b + a * N] = true;
            m.face(1, true, 60 + h, z - R, x - R, z - R + d, x - R + w, color(r), kind(h));
        }
        for (int axis = 0; axis < 3; axis += 2) for (int dir = -1; dir <= 1; dir += 2) for (int line = 0; line < N; line++) for (int k = 0; k < N; ) {
            int a = axis == 0 ? line + k * N : k + line * N, o = line + dir, h = top[a];
            int low = o < 0 || o >= N ? 0 : top[axis == 0 ? o + k * N : k + o * N];
            if (h <= low) { k++; continue; }
            int e = k + 1;
            while (e < N) {
                int b = axis == 0 ? line + e * N : e + line * N, l2 = o < 0 || o >= N ? 0 : top[axis == 0 ? o + e * N : e + o * N];
                if (top[b] != h || l2 != low || room[b] != room[a]) break;
                e++;
            }
            float at = line - R + (dir > 0 ? 1 : 0), y0 = low == 0 ? Math.max(60, 60 + h - 2) : 60 + low, y1 = 60 + h;
            if (axis == 0) m.face(0, dir > 0, at, y0, k - R, y1, e - R, color(room[a]), kind(h));
            else m.face(2, dir > 0, at, k - R, y0, e - R, y1, color(room[a]), kind(h));
            k = e;
        }
    }
    private static boolean same(int[] top, int[] room, boolean[] done, int i, int h, int r) { return !done[i] && top[i] == h && room[i] == r; }

    /** Room borders from the shared Room polar layout, just above the floor. */
    private static void outlines(Mesh m) {
        for (Room r : Room.values()) {
            if (r == Room.ATRIUM) { arc(m, r, Room.PROMENADE_RADIUS - .7, 0, 360); continue; }
            arc(m, r, Room.PROMENADE_RADIUS + .5, -14, 14); arc(m, r, Room.OUTER_RADIUS - .6, -14.3, 14.3);
            for (int s = -1; s <= 1; s += 2) strip(m, r, Room.PROMENADE_RADIUS + .5, s * 14, Room.OUTER_RADIUS - .6, s * 14.3);
        }
    }
    private static void arc(Mesh m, Room r, double radius, double from, double to) {
        int n = (int) Math.ceil((to - from) / 4);
        for (int i = 0; i < n; i++) strip(m, r, radius, from + (to - from) * i / n, radius, from + (to - from) * (i + 1) / n);
    }
    private static void strip(Mesh m, Room r, double r0, double d0, double r1, double d1) {
        float ax = (float) r.x(r0, d0), az = (float) r.z(r0, d0), bx = (float) r.x(r1, d1), bz = (float) r.z(r1, d1), y = 64.12f;
        float dx = bx - ax, dz = bz - az, l = (float) Math.sqrt(dx * dx + dz * dz), nx = -dz / l * .22f, nz = dx / l * .22f;
        m.quad(ax + nx, y, az + nz, bx + nx, y, bz + nz, bx - nx, y, bz - nz, ax - nx, y, az - nz, color(r.ordinal()), Mesh.normal(0, 1, 0, OUTLINE));
    }

    /** Slabs with headroom above and below and a roof over them, ignoring small bits. */
    private static void walkways(Mesh m, Solid s) {
        int[] level = new int[N * N], room = new int[N * N];
        for (int z = 0; z < N; z++) for (int x = 0; x < N; x++) {
            int wx = x - R, wz = z - R; Room r = Room.at(wx + .5, wz + .5);
            if (r == null || wx * wx + wz * wz > 54 * 54) continue;
            room[x + z * N] = r.ordinal();
            for (int y = 67; y <= 75; y++) if (s.at(wx, y, wz) && !s.at(wx, y + 1, wz) && !s.at(wx, y + 2, wz) && !s.at(wx, y + 3, wz) && !s.at(wx, y - 2, wz) && !s.at(wx, y - 3, wz)) {
                boolean roof = false;
                for (int k = y + 4; k < y + 26 && !roof; k++) roof = s.at(wx, k, wz);
                if (roof) { level[x + z * N] = y + 1; break; }
            }
        }
        boolean[] seen = new boolean[N * N]; int[] stack = new int[N * N];
        for (int i = 0; i < level.length; i++) if (level[i] != 0 && !seen[i]) {
            int n = 0, head = 0; stack[n++] = i; seen[i] = true;
            while (head < n) {
                int c = stack[head++], x = c % N, z = c / N;
                for (int d = 0; d < 4; d++) {
                    int nx = x + (d == 0 ? 1 : d == 1 ? -1 : 0), nz = z + (d == 2 ? 1 : d == 3 ? -1 : 0), k = nx + nz * N;
                    if (nx >= 0 && nz >= 0 && nx < N && nz < N && !seen[k] && level[k] == level[i]) { seen[k] = true; stack[n++] = k; }
                }
            }
            if (n < 24) for (int k = 0; k < n; k++) level[stack[k]] = 0;
        }
        boolean[] done = new boolean[N * N];
        for (int z = 0; z < N; z++) for (int x = 0; x < N; x++) {
            int i = x + z * N, h = level[i], r = room[i];
            if (h == 0 || done[i]) continue;
            int w = 1; while (x + w < N && same(level, room, done, i + w, h, r)) w++;
            for (int b = 0; b < w; b++) done[i + b] = true;
            m.face(1, true, h, z - R, x - R, z - R + 1, x - R + w, color(r), WALKWAY);
        }
    }
}

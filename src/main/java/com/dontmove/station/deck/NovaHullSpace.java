package com.dontmove.station.deck;

import com.dontmove.core.Plan;

/** What floats round the station: the unfinished ring in the east, the branch of solar leaves in the west, drives aft, the comet at the bow, lanterns in the small gaps and the keel. */
final class NovaHullSpace extends NovaHullPen {
    NovaHullSpace(NovaHullPen o) { super(o); }
    void draw() { ring(); leaves(); comet(); drives(); gaps(); keel(); }

    /** Somebody ran out of money: a great habitation ring, sound in the north, bare ribs in the south. */
    private void ring() {
        double cx = 8, cz = 6, R = 91; double a0 = -39, a1 = 61, done = 26;
        for (int x = 44; x <= EDGE; x++) for (int z = -62; z < 100; z++) {
            double r = Math.hypot(x + .5 - cx, z + .5 - cz) - R; if (Math.abs(r) > 4) continue; double a = Math.toDegrees(Math.atan2(z + .5 - cz, x + .5 - cx)); if (a < a0 || a > a1) continue; double run = (a - a0) * R * Math.PI / 180; double yc = 74 + 23 * ease((a - a0) / (a1 - a0)); boolean bare = a > done; int seg = mod((int) run, 12); if (bare && a > 48 && seg > 1 && mod((int) run / 12, 2) == 0) continue;
            for (int y = (int) yc - 4; y <= yc + 4; y++) {
                double h = y + .5 - yc, w = Math.pow(Math.pow(Math.abs(r) / 4, 3) + Math.pow(Math.abs(h) / 3.5, 3), 1 / 3.0); if (w > 1) continue; boolean skin = w > .77; if (!skin) { if (!bare && Math.abs(r) < .6 && Math.abs(h) < .6 && mod((int) run, 6) == 3) set(x, y, z, "lamp_warm"); continue; } String s;
                boolean corner = Math.abs(r) > 2.2 && Math.abs(h) > 1.7;
                if (bare) s = seg < 2 ? w > .86 ? seg == 0 ? "ivory" : "hull" : "hull_dark" : Math.abs(r) > 2.4 && Math.abs(h) > 1.9 ? seg == 7 ? "strip_reactor" : "alu" : null;
                else s = a - a0 < 1.2 || a > done - .8 ? "hull_dark" : seg == 0 ? "hull_dark" : Math.abs(h) < 1 ? seg > 2 && seg < 11 ? mod(seg, 4) == 2 ? "titanium" : "glass_clear" : "titanium_panel" : h > 2.4 ? Math.abs(r) < 1 ? "strip_engineering" : "hull" : h < -2.4 ? Math.abs(r) < 1 ? "strip_engineering" : Math.abs(r) < 2 ? "hull_dark" : "hull" : seg == 6 ? "panel_engineering" : "hull";
                if (s != null) set(x, y, z, s);
            }
        }
        for (double a = a0 + 2; a < a1; a += 6) { double c = Math.cos(Math.toRadians(a)), s = Math.sin(Math.toRadians(a)), y = 74 + 23 * ease((a - a0) / (a1 - a0)); for (double r : new double[]{R - 7, R + 7}) light(cx + c * r, y + 2, cz + s * r); light(cx + c * R, y + 6, cz + s * R); light(cx + c * R, y - 6, cz + s * R); }
        // a round lookout closes the northern end
        double e = Math.toRadians(a0 - 2.2), ex = cx + Math.cos(e) * R, ez = cz + Math.sin(e) * R, ey = 74.5; shell(ex, ey, ez, 5.4, 5.4, 5.4, 1.2, 68, (x, y, z, r) -> Math.abs(y + .5 - ey) < 2 ? rib(x + .5 - ex, z + .5 - ez, 8, 0) < .55 ? "titanium" : "glass_clear" : y + .5 - ey > 4 ? "strip_engineering" : Math.abs(y + .5 - ey) < 3 ? "hull_dark" : "hull"); set((int) ex, 74, (int) ez, "lamp_warm"); ringLights(ex, 76, ez, 8, 6);
        // spokes to the station, below the windows
        truss(69, 59.5, -32, 89, 72, -36, "engineering"); truss(69, 59.5, 9, 95.5, 80, 11, "lab"); truss(51, 61, 57, 70, 92, 69, "reactor"); light(78, 70, -33); light(82, 63, -33); light(82, 75, 10); light(84, 65, 10); light(60, 82, 62); light(64, 76, 66);
        // a crane at the raw end and plates that never got mounted
        int kx = 63, kz = 76; for (int y = 97; y < 110; y++) add(kx, y, kz, mod(y, 4) == 0 ? "strip_reactor" : "panel_command"); for (int i = -4; i < 11; i++) add(kx - i, 110, kz + i / 2, i == 10 ? "strip_reactor" : "panel_command"); for (int y = 101; y < 110; y++) add(kx - 9, y, kz + 4, "cable"); box(kx - 11, 100, kz + 2, kx - 7, 100, kz + 6, "hull"); light(kx - 9, 103, kz + 1); light(kx + 3, 104, kz);
    }

    /** One leaf in the plane that faces the shuttle, tip swept outwards, solar cells between glowing veins. */
    private void leaf(double bx, double by, double bz, double L, double W, double lean, double cup) {
        for (int k = 0; k <= L * 2; k++) { double u = k / (L * 2), y = by + L * u * (1 - .12 * u), mid = bx - lean * L * u * u, w = W * Math.pow(Math.sin(Math.PI * Math.pow(u * .97 + .015, .72)), .8), left = w * 1.15, right = w * .8;
            for (double v = -left; v <= right; v += .5) { int x = (int) Math.floor(mid + v), Y = (int) Math.floor(y), z = (int) Math.floor(bz - cup * (Math.pow(v / W, 2) + u * u * 1.4)); if (!empty(x, Y, z)) continue; boolean edge = v < -left + 1 || v > right - 1, vein = Math.abs(v) < .8, side = mod((int) Math.floor(Y - Math.abs(v) * .8), 7) == 0; add(x, Y, z, edge ? "ivory" : vein ? "strip_hydro" : side ? "wall_hydro" : "panel_comms"); if (vein) add(x, Y, z + 1, "titanium_rib"); }
            if (k % 14 == 7) { for (int s = -1; s <= 1; s++) { light(mid + s * W * .7, y, bz - cup - 4); light(mid + s * W * .7, y, bz + 4); } } }
    }
    private void leaves() {
        double[][] stem = curve(new double[]{-69, 58.5, -8}, new double[]{-77, 57, -10}, new double[]{-86, 57, -20}, new double[]{-88, 59, -34}), twig = curve(new double[]{-77, 57, -10}, new double[]{-85, 56.5, 2}, new double[]{-84, 58, 18});
        sweep(stem, s -> 3 - 1.2 * s, (x, y, z, s, q, e) -> q < .8 ? "titanium" : mod((int) (s * 60), 10) == 0 ? "strip_hydro" : e > 1.3 ? null : mod((int) (s * 60), 10) == 5 ? "hull_dark" : "hull"); sweep(twig, s -> 2.1 - .8 * s, (x, y, z, s, q, e) -> !empty(x, y, z) ? null : mod((int) (s * 50), 10) == 0 ? "strip_hydro" : "hull");
        leaf(-87, 59, -35, 48, 10, .16, 5); leaf(-87, 57, -14, 34, 8.5, .3, 4); leaf(-84, 58, 18, 25, 6.5, -.1, 3);
        for (int i = 0; i < stem.length; i += 12) { light(stem[i][0], 53, stem[i][2]); light(stem[i][0] - 4, 60, stem[i][2] - 3); } for (int i = 0; i < twig.length; i += 14) light(twig[i][0] - 4, 58, twig[i][2]);
    }

    /** A captured comet on a mast in the notch between Cafeteria and Hydroponics; the stone and its tail are a machine. */
    private void comet() {
        double cx = -51.5, cz = -41.5;
        for (int y = 50; y <= 91; y++) { int Y = y; double w = y < 57 ? .8 + (y - 50) * .25 : y < 63 ? 2.6 : y < 88 ? 1.5 : 1.5 + (y - 87) * .5; drum(cx, cz, w, y, y, (x, yy, z, r) -> Y > 51 && Y < 90 && r < w - 1.45 ? null : Y == 91 ? r > w - 1 ? "strip_life" : "titanium" : Y == 90 || Y == 63 || Y == 57 ? "hull_dark" : Y > 63 && Y < 88 ? mod(Y, 6) == 0 ? "strip_life" : "ivory" : "hull"); }
        set(-52, 92, -42, "machine[facing=west,kind=" + Meshes.index("comet") + "]");
        bar(-51.5, 60, -40, -50.5, 60, -34, 1, (x, y, z, l) -> mod((int) l, 4) == 0 ? "strip_life" : "hull"); for (int y = 58; y < 94; y += 7) { light(cx - 4, y, cz - 2); light(cx + 3, y, cz - 3); } light(cx, 94, cz); light(cx - 6, 98, cz - 3); light(cx + 6, 98, cz - 3);
    }

    /** Drive along z: banded body, waist and a flaring bell with a burning throat. */
    private void engine(double cx, double cy, double r, int z0, int z1, String band) {
        int bell = z1 - (int) (r * 1.1); light(cx, cy, z1 - 1); light(cx, cy, z1 - 2);
        tube(false, cx, cy, r + 1.6, z0, z1, (x, y, z, q) -> {
            double nose = z - z0, R = z >= bell ? r * .7 + (z - bell) * (r * .3 + 1.6) / (z1 - bell) : z > bell - 3 ? r * .74 : nose < 5 ? r - (4 - nose) * r * .13 : r; if (q > R) return null; int m = mod(z - z0, 13);
            if (z >= bell) return q > R - 1.3 ? z == z1 ? "titanium" : z == z1 - 2 ? "strip_reactor[axis=z]" : mod(z, 2) == 0 ? "hull_dark" : "titanium_rib[axis=z]" : z < bell + 2 ? q < R * .42 ? "lamp_cool" : q < R * .56 ? "titanium" : "strip_atrium" : null;
            if (z > bell - 3) return q > R - 1.7 ? "greeble" : null; if (nose > 0 && q < R - (nose < 5 ? .8 + r * .13 : 1.15)) return null; boolean stripe = rib(x + .5 - cx, y + .5 - cy, 8, Math.PI / 8) < .6;
            return m == 0 ? "hull_dark" : m == 7 || m == 8 ? "panel_" + band : stripe && m > 8 ? "strip_" + band + "[axis=z]" : stripe ? "titanium_panel" : "hull";
        });
        for (int z = z0 + 4; z < z1 + 2; z += 7) ringLights(cx, cy, z, r + 3.4, 1); for (int z = z0 + 2; z < z1; z += 7) for (int i = 0; i < 5; i++) light(cx + Math.cos(i * 1.257 + 1.57) * (r + 3.4), cy + Math.sin(i * 1.257 + 1.57) * (r + 3.4), z);
    }
    /** One huge drive, two middling and a small one, wherever there was room. */
    private void drives() {
        engine(39, 62, 9.8, 70, 105, "reactor"); engine(5, 58, 6, 61, 90, "waste"); engine(-29, 57, 5, 46, 74, "lounge"); engine(59, 57.5, 4, 29, 48, "lab");
        for (int x = 33; x < 46; x++) for (int z = 62; z < 71; z++) for (int y = 57; y < 63; y++) add(x, y, z, y == 62 || y == 57 ? "hull_dark" : x == 33 || x == 45 ? mod(z, 3) == 0 ? "strip_reactor" : "hull" : null); for (int x = 34; x < 45; x += 5) for (int y = 58; y < 62; y++) for (int z = 62; z < 71; z++) add(x, y, z, "titanium");
        truss(4.5, 60, 56, 5, 58, 63, "waste"); truss(-24, 60, 34, -28, 58, 48, "cargo"); truss(58, 60, 24, 59, 58, 31, "lab");
        // a dorsal fin on the great one, leaning to one side
        for (int y = 72; y <= 98; y++) { int h = y - 72, a = 78 + h * 3 / 4, b = 101 + h / 5; double lean = 39 + h * .28; for (int z = a; z <= b; z++) if (h < 5 || h > 11 && h < 20 || h > 23 || z < a + 4 || z > b - 4) for (int i = 0; i < 2; i++) set((int) Math.floor(lean) + i, y, z, y == 98 || z == a ? "hull_dark" : z == b ? mod(y, 4) == 0 ? "titanium" : "strip_reactor" : h > 14 && h < 19 ? "panel_reactor" : mod(h, 6) == 5 ? "hull_dark" : "hull"); if (h % 8 == 4) for (int z = a + 3; z < b; z += 9) { light(lean - 4, y, z); light(lean + 5, y, z); } } set(46, 99, 105, "strip_reactor");
    }

    /** Slim lanterns in the narrow shafts between the rooms: seen only through windows, each one different. */
    private void lantern(double cx, double cz, int y0, int y1, double r, String glass, String lamp, String strip) {
        for (int y = y0; y <= y1; y++) { int Y = y, h = y1 - y; double w = y < y0 + 5 ? r * (y - y0 + 1.5) / 6 : h < 3 ? r * (h + 1) / 4 : r; drum(cx, cz, Math.max(.75, w), y, y, (x, yy, z, q) -> !empty(x, Y, z) ? null : h == 0 ? lamp : Y < y0 + 5 ? "hull" : Y == y0 + 5 || h == 3 ? "hull_dark" : mod(Y - y0, 7) == 0 ? "titanium" : mod(Y - y0, 7) == 1 ? strip : q < .8 ? lamp : glass); } for (int y = y0 + 4; y < y1; y += 8) { light(cx + r + 1, y, cz); light(cx - r - 1, y, cz); }
    }
    private void gaps() {
        lantern(37, -31, 50, 84, 1.7, "glass_medical", "lamp_cool", "strip_medical"); lantern(37, -23, 54, 76, 1.3, "glass_cafeteria", "lamp_warm", "strip_engineering"); lantern(37, -17.5, 52, 70, .8, "glass_medical", "lamp_cool", "strip_medical");
        lantern(4.2, 8.5, 50, 88, 1.3, "glass_life", "lamp_cool", "strip_life"); lantern(18, 38.3, 50, 82, 1.3, "glass_cafeteria", "lamp_warm", "strip_cargo"); lantern(6, -21, 52, 86, 1.1, "glass_cafeteria", "lamp_warm", "strip_command");
    }

    /** Underside: a long off-centre blade of a keel, a lit medallion under every room. */
    private void keel() {
        for (Plan.Zone q : Frame.map.zones) if (!q.corridor() && q.index > 1) { String k = Frame.key(q.room); double R = 6 + mod(q.index, 3); drum(q.cx, q.cz, R, 48, 60, (x, y, z, r) -> { int b = bottom(x, z); return r > 2.8 && r < R - 2.2 ? null : y == b - 1 ? r > R - 1 ? "titanium" : r > 2 ? "strip_" + k : "lamp_cool" : y == b - 2 && r > R - 1 ? "hull_dark" : null; }); light(q.cx, bottom((int) q.cx, (int) q.cz) - 4, q.cz); light(q.cx + 7, 51, q.cz); light(q.cx - 7, 51, q.cz); }
        for (int y = 48; y < 58; y++) { int Y = y; double w = 3 + (y - 48) * 1.15, cx = -14 - (57 - y) * .5, cz = -9 + (57 - y) * .5; drum(cx, cz, w, y, y, (x, yy, z, r) -> r < w - 1.6 && Y > 48 ? null : mod(Y, 3) == 0 ? "hull_dark" : rib(x + .5 - cx, z + .5 - cz, 12, Y * .1) < .8 ? "strip_atrium" : "hull"); } ringLights(-16, 51, -7, 14, 8);
        // a sharp little foredeck, pointing past the shuttle
        for (int z = WALL; z < -56; z++) { double w = .8 + (z - WALL) * .72, cx = -5 - (z - WALL) * .42; for (int x = -30; x < 8; x++) for (int i = 0; i < 5; i++) { double t = Math.abs(x + .5 - cx), h = w - i * 1.3; if (t > h) continue; boolean edge = t > h - 1; add(x, 61 - i, z, i == 0 ? edge ? mod(z, 3) == 0 ? "lamp_warm" : "hull_dark" : t < 1 ? "inlay_command" : mod(z, 5) == 0 ? "hull_dark" : "hull" : i == 1 && edge ? "strip_command[axis=z]" : mod(i, 2) == 0 ? "hull" : "hull_dark"); } }
        mast(-6, 62, 67, -71, "strip_reactor"); light(-12, 65, -66); light(-14, 58, -69); light(-2, 58, -67); light(-12, 65, -63);
    }
}

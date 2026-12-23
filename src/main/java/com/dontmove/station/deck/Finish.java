package com.dontmove.station.deck;

/** Final passes: neighbour-dependent states for stairs, panes and pipes, and anchor sanity. */
final class Finish {
    private Finish() {}

    static void connect(Deck d) {
        for (int y = Deck.Y0; y < Deck.Y0 + Deck.H; y++) for (int z = Deck.MIN; z < Deck.MIN + Deck.SIZE; z++) for (int x = Deck.MIN; x < Deck.MIN + Deck.SIZE; x++) {
            Spec s = d.get(x, y, z); if (s == null || s.def == null) continue;
            switch (s.def.kind) {
                case "stairs" -> d.set(x, y, z, s.with("shape", stair(d, s, x, y, z)));
                case "pane" -> {
                    for (String f : Defs.DIRS) { Spec o = d.get(x + View.dx(f), y, z + View.dz(f)); s = s.with(f, String.valueOf(o != null && o.def != null && (o.def.kind.equals("pane") || o.opaque()))); }
                    d.set(x, y, z, s);
                }
                case "pipe" -> d.set(x, y, z, pipe(d, s, x, y, z));
                default -> {}
            }
        }
    }

    /** Every sign and clock gets as much width as is really free, so its plate never runs into a wall, a column or another sign. */
    static void fitSigns(Deck d) {
        java.util.List<int[]> all = new java.util.ArrayList<>();
        for (int y = Deck.Y0; y < Deck.Y0 + Deck.H; y++) for (int z = Deck.MIN; z < Deck.MIN + Deck.SIZE; z++) for (int x = Deck.MIN; x < Deck.MIN + Deck.SIZE; x++) { Spec s = d.get(x, y, z); if (s != null && s.def != null && (s.def.kind.equals("sign") || s.def.kind.equals("clock"))) all.add(new int[]{x, y, z}); }
        java.util.Set<Long> taken = new java.util.HashSet<>();
        for (int[] p : all) {
            Spec s = d.get(p[0], p[1], p[2]); boolean sign = s.def.kind.equals("sign"); double full = sign ? Meshes.signHalf(Integer.parseInt(s.get("room"))) : Meshes.CLOCK_HALF; int want = Math.min(7, (int) Math.ceil(full * 2)), best = 0, up = 0;
            d.set(p[0], p[1], p[2], (Spec) null);
            int rot = Integer.parseInt(s.get("rot")), ox = p[0], oz = p[2]; double a = Math.toRadians(rot * 15), rx = -Math.cos(a), rz = -Math.sin(a), nx = Math.sin(a), nz = -Math.cos(a);
            for (int side = 0; side < (sign ? 5 : 21) && best < 2; side++) { // straight above the spot first, then along the same wall
                int t = (side + 1) / 2 * ((side & 1) == 0 ? 1 : -1), X = (int) Math.round(ox + rx * t), Z = (int) Math.round(oz + rz * t);
                if (t != 0) { Spec wall = d.get((int) Math.round(X - nx), p[1], (int) Math.round(Z - nz)); if (wall == null || !wall.opaque()) continue; }
                for (int k : new int[]{0, 1, 2, 3, -1, 4, 5}) {
                    if (d.get(X, p[1] + k, Z) != null) continue; int f = want; while (f > 0 && !plateFree(d, X, p[1] + k, Z, rot, Math.min(full, f * .5), Math.min(1, f * .5 / full), taken)) f--;
                    if (f > best) { best = f; up = k; p[0] = X; p[2] = Z; } if (f == want) break;
                }
            }
            if (best < 2) { if (sign) d.problems.add("no room for " + s + " at " + p[0] + "," + p[1] + "," + p[2]); continue; }
            double hw = Math.min(full, best * .5); plate(p[0], p[1] + up, p[2], Integer.parseInt(s.get("rot")), hw, Math.min(1, hw / full), (x, y, z) -> { taken.add(Deck.key(x, y, z)); return true; });
            d.set(p[0], p[1] + up, p[2], s.with("fit", String.valueOf(best)));
        }
    }
    interface Cells { boolean at(int x, int y, int z); }
    /** Visits every cell the plate and the small one below it pass through; false as soon as one says no. */
    static boolean plate(int x, int y, int z, int rot, double half, double scale, Cells c) {
        double a = Math.toRadians(rot * 15), rx = -Math.cos(a), rz = -Math.sin(a), nx = Math.sin(a), nz = -Math.cos(a), low = .5 * scale + .04 + .5 * Math.max(.6, scale), tag = Math.max(half, .05 * 13 * 6 * Math.max(.6, scale) / 2 + .15);
        for (double t : new double[]{-.11, .04}) for (double v = .5 * scale - .01; ; v = Math.max(v - .2, -low)) {
            double w = v < -.5 * scale ? tag : half;
            for (double u = -w; ; u = Math.min(w, u + .15)) { if (!c.at((int) Math.floor(x + .5 + rx * u + nx * t), (int) Math.floor(y + .5 + v), (int) Math.floor(z + .5 + rz * u + nz * t))) return false; if (u >= w) break; }
            if (v <= -low) break;
        }
        return true;
    }
    private static boolean plateFree(Deck d, int x, int y, int z, int rot, double half, double scale, java.util.Set<Long> taken) {
        return plate(x, y, z, rot, half, scale, (a, b, c) -> { Spec s = d.get(a, b, c); return !taken.contains(Deck.key(a, b, c)) && (s == null || s.def == null || s.def.decal); });
    }

    private static final int[][] D6 = {{0, 0, -1}, {1, 0, 0}, {0, 0, 1}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}};
    private static final String[] N6 = {"north", "east", "south", "west", "up", "down"};
    private static Spec pipe(Deck d, Spec s, int x, int y, int z) {
        boolean[] c = new boolean[6]; int n = 0;
        for (int i = 0; i < 6; i++) { Spec o = d.get(x + D6[i][0], y + D6[i][1], z + D6[i][2]); if (o != null && o.def == s.def) { c[i] = true; n++; } }
        // a loose end runs into whatever solid block lies straight ahead
        if (n <= 1) for (int i = 0; i < 6; i++) { int o = i < 4 ? i ^ 2 : i ^ 1; if ((n == 0 || c[o]) && !c[i] && d.opaque(x + D6[i][0], y + D6[i][1], z + D6[i][2])) { c[i] = true; if (n == 0) break; } }
        for (int i = 0; i < 6; i++) s = s.with(N6[i], String.valueOf(c[i]));
        return s;
    }

    /** Same rule as vanilla stairs, so a neighbour update in the live world changes nothing. */
    private static String stair(Deck d, Spec s, int x, int y, int z) {
        String f = s.get("facing"); int fi = Defs.dir(f);
        Spec a = d.get(x + View.dx(f), y, z + View.dz(f));
        if (like(a, s)) { int ai = Defs.dir(a.get("facing")); if ((ai & 1) != (fi & 1) && can(d, s, x, y, z, ai ^ 2)) return ai == (fi + 3 & 3) ? "outer_left" : "outer_right"; }
        Spec b = d.get(x - View.dx(f), y, z - View.dz(f));
        if (like(b, s)) { int bi = Defs.dir(b.get("facing")); if ((bi & 1) != (fi & 1) && can(d, s, x, y, z, bi)) return bi == (fi + 3 & 3) ? "inner_left" : "inner_right"; }
        return "straight";
    }
    private static boolean like(Spec o, Spec s) { return o != null && o.def != null && o.def.kind.equals("stairs") && o.get("half").equals(s.get("half")); }
    private static boolean can(Deck d, Spec s, int x, int y, int z, int dir) {
        String f = Defs.DIRS[dir]; Spec o = d.get(x + View.dx(f), y, z + View.dz(f));
        return !like(o, s) || !o.get("facing").equals(s.get("facing"));
    }

    static void checkAnchors(Deck d) {
        // lamps and screens standing on a counter take that spot
        d.props.removeIf(m -> { int y = (int) Math.floor(m.y() + .02); Spec s = d.get((int) Math.floor(m.x()), y, (int) Math.floor(m.z())); return s != null && m.y() - y < .05 && Defs.boxes(s).length > 0; });
        for (Deck.VentAt v : d.vents) for (int y = Deck.F; y < Deck.GRATE; y++) for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
            Spec s = d.get(v.x() + i, y, v.z() + j);
            if (s != null && Defs.boxes(s).length > 0) d.problems.add("vent " + v.room() + " drop blocked by " + s + " at y " + y);
        }
    }
}

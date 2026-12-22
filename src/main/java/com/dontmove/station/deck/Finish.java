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
            if (s != null && Defs.boxes(s).length > 0) View.PROBLEMS.add("vent " + v.room() + " drop blocked by " + s + " at y " + y);
        }
    }
}

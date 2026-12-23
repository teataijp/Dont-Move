package com.dontmove.station.deck;

import static com.dontmove.station.deck.PrimeWaysKit.*;

/**
 * The fifteen glass bridges. Each is a small place of its own named after what it links. The plans below are drawn from above: one
 * string per row across the bridge (north or west wall first), one letter per block along it, letters as in {@link PrimeWaysKit#item}.
 */
final class PrimeWaysBridges {
    private PrimeWaysBridges() {}

    interface Special { void at(int a, int b, char c); }

    /** A bridge seven wide. a runs along it from its low end, b (0..6) across from the north or west wall. */
    private record Span(View v, boolean alongX, int a0, int b0, int n, String k) {
        int x(int a, int b) { return alongX ? a0 + a : b0 + b; }
        int z(int a, int b) { return alongX ? b0 + b : a0 + a; }
        void put(int a, int y, int b, String s) { v.put(x(a, b), y, z(a, b), s); }
        void set(int a, int y, int b, String s) { v.set(x(a, b), y, z(a, b), s); }
        boolean free(int a, int y, int b) { return v.free(x(a, b), y, z(a, b)); }
        String in(int b) { return b < 3 ? alongX ? "south" : "east" : alongX ? "north" : "west"; }
        String on() { return alongX ? "east" : "south"; }
        String along() { return alongX ? "x" : "z"; }
        String across() { return alongX ? "z" : "x"; }
        boolean pier(int a) { return rib(a0 + a); }
        Span with(String k) { return new Span(v, alongX, a0, b0, n, k); }

        void plan(Special sp, String... rows) {
            if (rows.length != 7) v.bad("plan", a0, 0, b0, "rows"); for (int b = 0; b < 7; b++) { if (rows[b].length() != n) v.bad("plan row " + b, a0, 0, b0, "is " + rows[b].length() + " not " + n);
                for (int a = 0; a < rows[b].length(); a++) { char c = rows[b].charAt(a); if ((b == 0 || b == 6) && pier(a)) continue; if (c >= '0' && c <= '9') { if (sp != null) sp.at(a, b, c); } else item(v, x(a, b), F, z(a, b), in(b), c, k); } }
        }
        /** Portal ribs on the piers, light under the duct, glass over the two open edges. */
        void bones(String body, String foot, String light) {
            for (int a = 0; a < n; a++) {
                boolean rib = pier(a);
                for (int b : new int[]{0, 6}) {
                    v.set(x(a, b), F + 13, z(a, b), rib ? body : "glass_clear"); if (!rib) v.set(x(a, b), F + 15, z(a, b), "glass_clear");
                    if (rib) for (int y = 0; y < 13; y++) if (free(a, F + y, b)) set(a, F + y, b, y == 0 ? "titanium" : y == 1 ? foot : y < 5 ? "strip_" + light : y == 5 || y == 12 ? foot : body);
                }
                if (rib) for (int b = 1; b < 6; b++) if (free(a, F + 7, b)) set(a, F + 7, b, b == 1 || b == 5 ? face(body.startsWith("wood") ? "wood_stairs" : body.startsWith("titanium") ? "titanium_stairs" : "ivory_stairs", alongX ? b == 1 ? "north" : "south" : b == 1 ? "west" : "east").replace("]", ",half=top]") : foot);
                if (!rib) { if (free(a, F + 7, 3)) set(a, F + 7, 3, "strip_" + light + "[axis=" + along() + "]"); for (int b : new int[]{2, 4}) if (free(a, F + 7, b)) set(a, F + 7, b, "titanium_slab[type=top]"); }
            }
            walls(body, foot, light);
        }
        /** Piers and end walls take the materials of the bridge. */
        private void walls(String body, String foot, String light) {
            for (int a = -1; a <= n; a++) for (int b = -1; b <= 7; b++) if (a < 0 || a == n || b < 0 || b > 6) for (int y = F + 1; y < F + 13; y++) {
                Spec s = v.get(x(a, b), y, z(a, b)); if (s == null || s.def == null || !s.def.id.equals("wall_atrium") && !s.def.id.equals("panel_atrium")) continue; int h = y - F;
                set(a, y, b, h == 8 ? "titanium_panel" : h == 1 || h == 5 ? foot : body);
            }
        }
        void floor(View.Cell c) { for (int a = 0; a < n; a++) for (int b = 0; b < 7; b++) { String s = c.at(a, b); if (s != null) v.floor(x(a, b), z(a, b), s); } }
        void rug(int a0, int b0, int a1, int b1) { for (int a = a0; a <= a1; a++) for (int b = b0; b <= b1; b++) if (free(a, F, b)) set(a, F, b, "rug_" + k); }
        /** Glass let into the floor with the keel opened below it: stars underfoot. */
        void glass(int a, int b) { for (int y = F - 2; y > F - 10; y--) set(a, y, b, null); set(a, F - 1, b, "glass_clear"); }
        /** An arch of slats overhead with leaves or lamps on it. */
        void arch(int a, String post, String leaf) {
            for (int b : new int[]{0, 6}) for (int y = 0; y < 5; y++) if (free(a, F + y, b)) set(a, F + y, b, y == 0 && leaf != null ? "planter_wood" : post);
            for (int b = 0; b < 7; b++) { if (free(a, F + 5, b)) set(a, F + 5, b, b == 0 || b == 6 ? post : post.equals("bark") ? "bark[axis=" + across() + "]" : post); if (leaf != null) { if (free(a, F + 6, b)) set(a, F + 6, b, leaf); if ((b == 1 || b == 5) && free(a, F + 4, b)) set(a, F + 4, b, leaf); } }
        }
    }
    private static Span x(View v, int x0, int x1, int z0, String k) { return new Span(v, true, x0, z0, x1 - x0 + 1, k); }
    private static Span z(View v, int z0, int z1, int x0, String k) { return new Span(v, false, z0, x0, z1 - z0 + 1, k); }

    static void build(View v) {
        rose(x(v, -30, -12, -28, "cafeteria")); mercy(x(v, 11, 29, -28, "medical")); captain(x(v, -36, -25, -62, "command")); signal(x(v, 24, 37, -62, "comms"));
        velvet(z(v, -38, -33, -50, "lounge")); echo(z(v, -36, -33, 46, "comms")); garden(z(v, -38, -17, -73, "hydro")); turbine(z(v, -36, -17, 68, "engineering"));
        scrap(z(v, 72, 79, -50, "waste")); ember(x(v, -34, -25, 98, "reactor")); helix(z(v, 68, 73, 46, "lab")); core(x(v, 24, 35, 94, "reactor"));
        specimen(z(v, 52, 73, 66, "lab")); freight(x(v, -30, -12, 56, "cargo")); water(x(v, 11, 29, 56, "life"));
    }

    /** A pergola in flower between the dining hall and the avenue. */
    private static void rose(Span s) {
        s.plan((a, b, c) -> { if (c == '1') { s.put(a, F, b, "planter_wood"); s.put(a, F + 1, b, a == 9 && b == 5 ? "bark" : (a + b & 1) == 0 ? "flower_magenta" : "leaves_deep"); } },
                "#ffvv##.bbD.##bbvf#",
                "....v..............",
                "....v..............",
                "..............g....",
                "........111...v....",
                "........111...v....",
                "#vbbf##.111f##vCtf#");
        for (int y = 2; y < 4; y++) s.put(9, F + y, 5, "bark"); crown(s.v, s.x(9, 5), F + 4.6, s.z(9, 5), "leaves_magenta", 2.6, 1.9, 3);
        for (int a : new int[]{3, 8, 15}) s.arch(a, "wood", "leaves_magenta"); s.bones("wood", "wood_dark", "cafeteria");
        s.floor((a, b) -> b == 0 || b == 6 ? "wood_dark" : b == 3 ? s.pier(a) ? "inlay_cafeteria" : "floor2_cafeteria" : (a + b) % 4 == 0 ? "wood_dark" : "wood");
    }
    /** Still water, lanterns and white stone on the way to the wards. */
    private static void mercy(Span s) {
        View v = s.v;
        s.plan((a, b, c) -> { if (c == '1') { s.put(a, F, b, "ivory_panel"); s.put(a, F + 1, b, "lantern"); } },
                "##fbbf##1f1.##fbbp#",
                "........1f1........",
                "...................",
                "...................",
                "....p.........p....",
                "....g.........q....",
                "##DbM1##bobf##M1Sf#");
        for (int a = 5; a < 15; a++) for (int b = 2; b < 5; b++) if (v.free(s.x(a, b), F, s.z(a, b)) && b == 3) pool(v, s.x(a, b), s.z(a, b));
        // two folded wings of white slabs rise over the lanterns
        for (int i = 0; i < 4; i++) for (int a : new int[]{8, 10}) if (s.free(a, F + 2 + i, 0)) s.put(a, F + 2 + i, 0, i == 3 ? "ivory_slab" : "ivory"); s.put(9, F + 2, 0, "strip_medical"); s.put(9, F + 3, 0, "strip_medical"); s.put(9, F + 4, 0, "ivory_slab");
        s.bones("ivory", "ivory_panel", "medical"); s.floor((a, b) -> b == 0 || b == 6 ? "floor2_medical" : s.pier(a) ? "ivory_tile" : b == 3 ? "inlay_medical" : "floor_medical");
    }
    /** The captains' gallery: books, banners and a model of the first ship that ever left a harbour. */
    private static void captain(Span s) {
        s.plan((a, b, c) -> s.put(a, F, b, c == '1' ? "wood_dark" : "wood"),
                "#ykSf##bbDy#",
                "............",
                "............",
                "....111.....",
                "....CDC.....",
                "............",
                "#yotd##kksy#");
        // an old sailing ship with wooden hull and white sails, log books on the desk behind it
        s.put(4, F + 1, 3, "wood_stairs[facing=east,half=top]"); s.put(5, F + 1, 3, "wood"); s.put(6, F + 1, 3, "wood_stairs[facing=west,half=top]"); s.put(5, F + 2, 3, "rod"); s.put(5, F + 3, 3, "ivory_slab[type=bottom]"); s.put(5, F + 4, 3, "rod"); s.put(5, F + 5, 3, "ivory_slab[type=bottom]"); s.put(4, F + 2, 3, "rod"); s.put(4, F + 3, 3, "ivory_slab[type=bottom]"); s.put(6, F + 2, 3, "lantern");
        s.bones("wood", "wood_dark", "command");
        for (int a : new int[]{0, 5, 6, 11}) for (int b : new int[]{1, 5}) if (s.free(a, F + 5, b)) { s.put(a, F + 5, b, face("banner_command", s.in(b))); s.put(a, F + 4, b, face("banner_command_low", s.in(b))); }
        s.floor((a, b) -> b == 0 || b == 6 ? "wood_dark" : b == 1 || b == 5 ? "wood" : b == 3 ? "inlay_command" : "floor2_command"); s.rug(2, 2, 9, 2);
    }
    /** Receivers on both sides of a glass deck; the listening mast stands in the open. */
    private static void signal(Span s) {
        s.plan((a, b, c) -> { s.put(a, F, b, "titanium_panel"); for (int y = 1; y < 7; y++) s.put(a, F + y, b, y == 3 || y == 5 ? "strip_comms" : "pipe_alu"); },
                "#rmrD##crmc##p",
                "....W.........",
                "..............",
                "......1.......",
                ".........W....",
                ".........W....",
                "#pbbf##Srdb##.");
        for (int[] o : new int[][]{{5, 3}, {7, 3}, {6, 2}, {6, 4}}) { s.put(o[0], F + 4, o[1], "alu_slab"); }
        s.bones("titanium_tile", "panel_comms", "comms");
        s.floor((a, b) -> b == 0 || b == 6 ? "floor2_comms" : s.pier(a) ? "titanium_tile" : b == 1 || b == 5 ? "inlay_comms" : "floor_comms"); for (int a = 2; a < 12; a++) if (!s.pier(a)) for (int b = 2; b < 5; b++) if (a != 6) s.glass(a, b);
    }
    /** Six blocks of deep carpet and soft light between the salon and the kitchens. */
    private static void velvet(Span s) {
        s.plan(null, "o##wDv", "......", "......", "......", "......", "......", "y##obt");
        s.bones("wood_dark", "panel_lounge", "lounge"); for (int b : new int[]{1, 5}) if (s.free(1, F + 5, b)) { s.put(1, F + 5, b, face("banner_lounge", s.in(b))); s.put(1, F + 4, b, face("banner_lounge_low", s.in(b))); }
        s.floor((a, b) -> b == 0 || b == 6 ? "wood_dark" : b == 1 || b == 5 ? "inlay_lounge" : "floor2_lounge"); s.rug(0, 2, 5, 4);
    }
    /** Organ pipes along both panes: whatever is said here comes back a moment later. */
    private static void echo(Span s) {
        s.plan((a, b, c) -> { int h = b == 0 ? 3 + a * 2 : 10 - a * 2; s.put(a, F, b, "titanium_panel"); for (int y = 1; y < h; y++) s.put(a, F + y, b, y == h - 1 ? "strip_comms" : "ivory_rib[axis=y]"); s.put(a, F + h, b, "ivory_slab"); }, "#111", "....", "....", "....", "....", "....", "#1C1");
        s.bones("titanium_tile", "panel_comms", "comms"); s.floor((a, b) -> b == 0 || b == 6 ? "titanium_tile" : Math.abs(b - 3) == a % 3 ? "inlay_comms" : "floor2_comms");
    }
    /** A walk through a hanging wood, with a brook let into the boards. */
    private static void garden(Span s) {
        View v = s.v;
        s.plan((a, b, c) -> { s.put(a, F, b, "planter_wood"); if (c == '1' && !((a == 6 || a == 17) && b == 5 || a == 10 && b == 0)) s.put(a, F + 1, b, (a * 3 + b) % 4 == 0 ? "flower_white" : (a + b) % 3 == 0 ? "leaves_deep" : "fern"); },
                "f##gbbf##f11f##ffMp##f",
                "......................",
                "......................",
                "................1.....",
                ".....11..........1....",
                ".....111........111...",
                "p##Mf11p##DbbM##111p##");
        for (int y = 1; y < 5; y++) { s.put(6, F + y, 5, "bark"); s.put(10, F + y, 0, "bark"); s.put(17, F + y, 5, "bark"); }
        crown(v, s.x(6, 5), F + 5.6, s.z(6, 5), "leaves_green", 3, 1.9, 1); crown(v, s.x(10, 0), F + 5.6, s.z(10, 0), "leaves_magenta", 2.8, 1.9, 2); crown(v, s.x(17, 5), F + 5.6, s.z(17, 5), "leaves_green", 3.2, 1.9, 5);
        s.bones("ivory", "panel_hydro", "hydro"); for (int a : new int[]{3, 11, 18}) for (int b = 0; b < 7; b++) if (s.free(a, F + 6, b)) s.set(a, F + 6, b, b % 2 == 0 ? "vine" : "leaves_green");
        s.floor((a, b) -> b == 0 || b == 6 ? "floor2_hydro" : (a + b) % 3 == 0 ? "wood_dark" : "wood"); int[] brook = {3, 3, 2, 2, 2, 2, 3, 3, 3, 4, 4, 4, 3, 3, 2, 2, 2, 3, 3, 3}; for (int a = 1; a < 21; a++) { int b = brook[a - 1]; pool(v, s.x(a, b), s.z(a, b)); }
    }
    /** Pipes, dials and a running rotor on its test stand. */
    private static void turbine(Span s) {
        View v = s.v;
        s.plan((a, b, c) -> s.put(a, F, b, a == 8 || a == 11 ? "hazard" : "titanium_panel"),
                "#cmrD##BxXC##bbSB##.",
                "....X...............",
                "....X...............",
                "....................",
                "........1111........",
                "........1111..W.....",
                "#bbdl##.1111##Crlc##");
        s.put(8, F + 1, 5, "titanium_rib[axis=y]"); s.put(11, F + 1, 5, "titanium_rib[axis=y]"); s.put(8, F + 2, 5, "titanium_panel"); s.put(11, F + 2, 5, "titanium_panel"); v.machine(s.x(9, 5), F + 2, s.z(9, 5), "turbine", "west");
        for (int a = 0; a < s.n; a++) for (int y : new int[]{8, 10}) { if (s.free(a, F + y, 0)) s.set(a, F + y, 0, "pipe_engineering"); if (s.free(a, F + y, 6)) s.set(a, F + y, 6, "pipe_reactor"); }
        s.bones("titanium_tile", "panel_engineering", "engineering"); s.floor((a, b) -> b == 0 || b == 6 ? "titanium_tile" : b == 1 || b == 5 ? s.pier(a) ? "hazard" : "floor2_engineering" : b == 3 && a % 3 == 1 ? "inlay_engineering" : "floor_engineering");
    }
    /** What the recyclers kept: a totem of crushed cubes and odd finds. */
    private static void scrap(Span s) {
        String[] t = {"container_rust_b", "crate", "panel_waste", "greeble", "container_teal_t", "hazard"};
        s.plan((a, b, c) -> { int h = c - '0'; for (int y = 0; y < h; y++) s.put(a, F + y, b, t[(a * 5 + b * 3 + y * 2) % 6]); }, "#BXSD#.p", "........", "........", "........", "...31...", "...62...", "#bb31##B");
        s.bones("titanium_tile", "panel_waste", "waste"); s.floor((a, b) -> b == 0 || b == 6 ? "titanium_tile" : (a * 3 + b * 5) % 7 == 0 ? "hazard" : (a + b) % 3 == 0 ? "titanium_tile" : "floor2_waste");
    }
    /** Braziers that never go out, on the way between furnace and core. */
    private static void ember(Span s) {
        s.plan((a, b, c) -> { s.put(a, F, b, "titanium_panel"); s.put(a, F + 1, b, "reactor_core"); s.put(a, F + 2, b, "titanium_slab"); }, "bDP##P1by#", "..........", "...1......", "..........", "......1...", "..........", "y1b##bPSl#");
        s.bones("titanium_tile", "panel_reactor", "reactor"); s.floor((a, b) -> b == 0 || b == 6 ? "titanium_tile" : (a + b) % 5 == 0 ? "hotplate" : b == 3 ? "inlay_reactor" : "floor2_reactor");
    }
    /** Two strands of glass and light wind round each other from floor to duct. */
    private static void helix(Span s) {
        s.plan(null, "qbb##q", "......", "......", "......", "......", "......", "vCS##v");
        s.put(2, F, 3, "titanium_panel"); s.put(2, F + 1, 3, "ivory_slab"); s.v.machine(s.x(2, 3), F + 4, s.z(2, 3), "samples");
        s.bones("ivory", "panel_lab", "lab"); s.floor((a, b) -> b == 0 || b == 6 ? "floor2_lab" : b == 3 || Math.abs(b - 3) == 2 && a % 3 == 1 || Math.abs(b - 3) == 1 && a % 3 == 2 ? "inlay_lab" : "ivory_tile");
    }
    /** Fuel rods sleep in glass wells; the light in the floor keeps the pulse of the core. */
    private static void core(Span s) {
        s.plan((a, b, c) -> { if (c == '1') { s.put(a, F, b, "titanium_panel"); s.put(a, F + 1, b, "tank_reactor"); s.put(a, F + 2, b, "tank_reactor"); s.put(a, F + 3, b, "tank_top"); } else s.put(a, F, b, "titanium_panel"); },
                "#qcD.##.bbq#", "............", "............", "....11......", "....11......", "............", "#pbb.##mSrq#");
        for (int a = 4; a < 6; a++) for (int b = 3; b < 5; b++) for (int y = 4; y < 7; y++) s.put(a, F + y, b, y == 4 ? "panel_reactor" : y == 5 ? "strip_reactor" : "titanium_panel");
        s.bones("titanium_tile", "panel_reactor", "reactor"); s.floor((a, b) -> b == 0 || b == 6 ? "titanium_tile" : a > 2 && a < 7 && b > 1 && b < 6 ? "inlay_reactor" : (a + b & 1) == 0 ? "floor_reactor" : "floor2_reactor");
    }
    /** Cases of living specimens from the greenhouse worlds, and the skeleton of something that was not on any list. */
    private static void specimen(Span s) {
        View v = s.v;
        s.plan((a, b, c) -> { s.put(a, F, b, c == '1' ? "tank_cap" : "ivory_panel"); if (c == '1') { s.put(a, F + 1, b, "soil"); s.put(a, F + 2, b, new String[]{"leaves_violet", "crop", "fern", "leaves_deep"}[(a + b) % 4]); s.put(a, F + 3, b, "glass_lab"); } },
                "b##1111##q1qD##b1SC##p",
                "....W.................",
                "....W.................",
                ".........222222.......",
                "................W.....",
                "................W.....",
                "p##Dbb1##....f##1111##");
        // the skeleton: a spine on props, ribs arched to both sides, a long skull
        for (int a = 9; a < 15; a++) { s.put(a, F + 1, 3, a == 10 || a == 13 ? "rod" : "ivory_slab[type=top]"); s.put(a, F + 2, 3, "ivory_slab"); if (a > 9 && a < 14) s.put(a, F + 3, 3, "ivory_slab[type=bottom]"); }
        s.bones("ivory", "panel_lab", "lab"); s.floor((a, b) -> b == 0 || b == 6 ? "floor2_lab" : a > 7 && a < 16 && b > 1 && b < 5 ? b == 3 ? "ivory_tile" : "inlay_lab" : s.pier(a) ? "floor2_lab" : "floor_lab");
    }
    /** Containers pushed to the side, a belt with the last parcels, a jib over it. */
    private static void freight(Span s) {
        View v = s.v;
        s.plan((a, b, c) -> { if (c == '1') { s.put(a, F, b, face("conveyor", "east")); } else s.put(a, F, b, "hazard"); },
                "#BbbX##....s##xDbB#",
                "....X..............",
                "...................",
                "...................",
                ".............X.....",
                ".......11111.X.....",
                "#XSCc##.....##BlbX#");
        v.container(s.x(7, 0), F, s.z(7, 0), s.x(10, 1), s.z(10, 1), "teal", "west"); v.container(s.x(8, 0), F + 2, s.z(8, 0), s.x(10, 0), s.z(10, 0), "yellow", "west");
        s.put(8, F + 1, 5, "crate"); s.put(10, F + 1, 5, "crate"); v.prop(s.x(7, 5), F + .82, s.z(7, 5)); for (int b = 1; b < 7; b++) if (s.free(9, F + 6, b)) s.put(9, F + 6, b, b == 5 ? "greeble" : "titanium_rib[axis=" + s.across() + "]"); s.put(9, F + 5, 5, "rod"); s.put(9, F + 4, 5, "rod"); s.put(9, F + 3, 5, "crate");
        s.bones("titanium_tile", "panel_cargo", "cargo"); s.floor((a, b) -> b == 0 || b == 6 ? "titanium_tile" : b == 1 || b == 5 ? (a & 1) == 0 ? "hazard" : "floor2_cargo" : b == 3 && a % 4 == 2 ? "inlay_cargo" : "floor_cargo");
    }
    /** Standing columns of water and a stream under glass. */
    private static void water(Span s) {
        View v = s.v;
        s.plan((a, b, c) -> { s.put(a, F, b, "titanium_panel"); s.put(a, F + 1, b, "water_block"); s.put(a, F + 2, b, "water_block"); s.put(a, F + 3, b, "titanium_slab"); },
                "##qbbq##f.f.##qSCf#",
                "....1..............",
                "....1..............",
                "........q.q........",
                "...................",
                "..............1....",
                "##fDbb##bbqp##1obf#");
        for (int a = 1; a < 18; a++) if (v.free(s.x(a, 3), F, s.z(a, 3))) pool(v, s.x(a, 3), s.z(a, 3));
        s.bones("ivory", "panel_life", "life"); s.floor((a, b) -> b == 0 || b == 6 ? "floor2_life" : b == 2 || b == 4 ? "ivory_tile" : s.pier(a) ? "inlay_life" : "floor_life");
    }
}

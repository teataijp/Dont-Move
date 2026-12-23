package com.dontmove.station.deck;

/** Moving set pieces of Wards. t is the machine clock in ticks; everything must be a pure function of it. */
final class MeshWards {
    private static final int LIT = Meshes.LIT, GLOW = Meshes.GLOW, HOLO = Meshes.HOLO, MINT = 0xFF63FFD1, TEAL = 0xFF2EF2E0, VIOLET = 0xFFB05CFF;
    private MeshWards() {}
    static double[] bounds(String kind) { return switch (kind) { case "surgeon" -> new double[]{4, 8, 3}; case "cryo" -> new double[]{3, 5, 4}; default -> new double[]{4, 4, 3}; }; }
    static void build(String kind, Meshes.Pen p, double t) { switch (kind) { case "surgeon" -> surgeon(p, t); case "cryo" -> cryo(p, t); default -> pistons(p, t); } }

    /** Smooth 0..1..0 bump of the given length somewhere in a repeating period. */
    private static double pulse(double t, double period, double start, double length) { double k = ((t - start) % period + period) % period / length; return k < 1 ? Math.sin(k * Math.PI) : 0; }
    /** A square bar from a to b. */
    private static void bar(Meshes.Pen p, double ax, double ay, double az, double bx, double by, double bz, double w, int c, String tex, int mode) {
        double dx = bx - ax, dy = by - ay, dz = bz - az, h = Math.hypot(dx, dz);
        p.at(ax, ay, az).yaw(Math.atan2(dx, dz)).pitch(-Math.atan2(dy, h)); p.box(-w, -w, 0, w, w, Math.sqrt(h * h + dy * dy), c, tex, mode);
    }

    /** Ceiling-hung surgical robot over the table: a carriage on rails, a lamp and four arms at work on whoever lies there. Origin 7.5 above the floor. */
    private static void surgeon(Meshes.Pen p, double t) {
        double cz = -.6 + .45 * Math.sin(t * .011), hub = -2.1;
        p.at(0, 0, 0); for (int s = -1; s <= 1; s += 2) { p.box(s * .8 - .12, 2.05, -2.9, s * .8 + .12, 2.5, 2.4, -1, "titanium_panel", LIT); p.box(s * .8 - .05, 2.0, -2.8, s * .8 + .05, 2.08, 2.3, MINT, null, GLOW); }
        p.at(0, 0, cz); p.box(-1.05, 1.65, -.5, 1.05, 2.05, .5, -1, "greeble", LIT); p.box(-.2, hub, -.2, .2, 1.65, .2, -1, "alu", LIT); p.box(-.28, .3, -.28, .28, .9, .28, -1, "titanium", LIT);
        p.at(0, hub, cz).yaw(t * .006); p.box(-.55, -.25, -.55, .55, .3, .55, -1, "ivory_panel", LIT); p.box(-.57, -.02, -.57, .57, .06, .57, MINT, null, GLOW);
        p.at(0, hub - .3, cz); p.ring(1.0, .34, .16, 12, -1, "ivory", LIT, 0); for (int i = 0; i < 12; i += 2) { p.at(0, hub - .4, cz).yaw(i * Math.PI / 6); p.box(-.13, -.02, .87, .13, .0, 1.13, 0xFFF4FFFC, null, GLOW); }
        // light cone on the table
        for (int i = 0; i < 6; i++) { p.at(0, hub - .4, cz).yaw(i * Math.PI / 3); p.quad(-.5, 0, .8, 1, 0, 0, 0, -4.2, -.2, 0x12E8FFF8, null, HOLO); }
        double[][] arm = {{.75, .55, .021, 0}, {2.35, .5, .017, 1}, {3.95, .6, .027, 2}, {5.45, .5, .013, 3}};
        for (double[] a : arm) {
            double f = a[0] + .16 * Math.sin(t * a[2] * .7 + a[0]), sr = .55, sy = hub, tr = a[1] + .28 * Math.sin(t * a[2] + a[0] * 2), ty = -6.0 + .35 * Math.abs(Math.sin(t * a[2] * 1.9 + a[0])), l1 = 2.35, l2 = 2.55;
            double dr = tr - sr, dy = ty - sy, d = Math.min(l1 + l2 - .02, Math.hypot(dr, dy)), base = Math.atan2(-dy, dr), al = Math.acos((l1 * l1 + d * d - l2 * l2) / (2 * l1 * d)), up = base - al, er = sr + l1 * Math.cos(up), ey = sy - l1 * Math.sin(up), sx = Math.sin(f), c = Math.cos(f);
            bar(p, sx * sr, sy, cz + c * sr, sx * er, ey, cz + c * er, .13, -1, "ivory", LIT); bar(p, sx * er, ey, cz + c * er, sx * tr, ty, cz + c * tr, .085, -1, "alu", LIT);
            p.at(sx * er, ey, cz + c * er).yaw(f); p.cube(0, 0, 0, .2, -1, "titanium", LIT); p.box(-.22, -.07, -.07, .22, .07, .07, MINT, null, GLOW);
            p.at(sx * tr, ty, cz + c * tr).yaw(f);
            switch ((int) a[3]) {
                case 0 -> { p.box(-.05, -.5, -.05, .05, 0, .05, 0xFFFF4B62, null, GLOW); if (Math.sin(t * .09) > .1) p.box(-.015, -.95, -.015, .015, -.5, .015, 0xC0FF4B62, null, HOLO); }
                case 1 -> { p.at(sx * tr, ty - .25, cz + c * tr).yaw(f).pitch(t * .9); p.box(-.03, -.3, -.3, .03, .3, .3, -1, "alu", LIT); p.pitch(.785); p.box(-.05, -.3, -.3, .05, .3, .3, 0xFFD8DEE8, "alu", LIT); }
                case 2 -> { double g = .05 + .1 * Math.abs(Math.sin(t * .05)); for (int s = -1; s <= 1; s += 2) p.box(s * g - .03, -.45, -.05, s * g + .03, 0, .05, -1, "titanium_panel", LIT); }
                default -> { p.box(-.09, -.3, -.09, .09, 0, .09, 0xD063FFD1, null, HOLO); p.box(-.015, -.7, -.015, .015, -.3, .015, -1, "alu", LIT); }
            }
        }
        // the patient, under a sheet; now and then a hand moves
        double b = .02 * Math.sin(t * .05), j = pulse(t, 700, 0, 14) * .22; int sheet = 0xFFE6F4EF;
        p.at(0, -6.9, 0); p.box(-.26, 0, -1.35, .26, .36, -.98, 0xFFC9B7A6, "ivory", LIT); p.box(-.4, 0, -.95, .4, .34 + b, -.1, sheet, "white", LIT); p.box(-.33, 0, -.1, .33, .26, .45, sheet, "white", LIT);
        p.box(-.44, -.02, -.9, .44, .1, .48, sheet, "white", LIT); p.box(-.12, .33 + b, -.72, .12, .36 + b, -.36, 0xFFB01E2E, null, LIT);
        p.at(.5, -6.85, -.5).roll(-.5 + j).pitch(j); p.box(-.07, -.55, -.08, .07, .1, .08, 0xFFC9B7A6, "ivory", LIT); p.box(-.08, -.72, -.09, .08, -.55, .09, 0xFFC9B7A6, "ivory", LIT);
        // vital signs floating beside the lamp, for the gallery
        p.at(-1.9, -2.7, cz * .5).yaw(1.2 + .2 * Math.sin(t * .01)); p.quad(-.95, .55, 0, 1.9, 0, 0, 0, -1.1, 0, 0x40103830, null, HOLO);
        for (int i = 0; i < 36; i++) { double k = ((i + t * .35) % 18) / 18, y = k > .4 && k < .46 ? .4 : k >= .46 && k < .52 ? -.3 : k > .7 && k < .78 ? .1 : 0; p.box(-.9 + i * .05, Math.min(0, y) - .015, -.01, -.86 + i * .05, Math.max(0, y) + .015, .01, 0xE063FFD1, null, HOLO); }
    }

    /** What the cold store keeps: something long-armed adrift in a glass tube. It opens its eyes on a clock of its own. Origin 4.5 above the floor. */
    private static void cryo(Meshes.Pen p, double t) {
        double wake = Math.min(1, pulse(t, 1300, 200, 190) * 2.2), sway = Math.sin(t * .013), y = -.35 + .16 * Math.sin(t * .021), turn = sway * .5 * (1 - wake); int skin = 0xFF8E9FB4, bone = 0xFFD9E2EA;
        // body, facing south
        p.at(0, y, 0).yaw(turn).pitch(.18); p.box(-.36, -.5, -.2, .36, .55, .16, skin, "ivory", LIT); for (int i = 0; i < 4; i++) p.box(-.32 + i * .02, .38 - i * .22, .16, .32 - i * .02, .46 - i * .22, .2, bone, "ivory", LIT);
        p.box(-.24, -.95, -.16, .24, -.5, .12, skin, "ivory", LIT); for (int i = 0; i < 6; i++) p.box(-.05, .5 - i * .25, -.28, .05, .62 - i * .25, -.2, bone, "ivory", LIT);
        p.at(0, y + .72, .16).yaw(turn * 1.3).pitch(.38 * (1 - wake)); p.box(-.3, 0, -.32, .3, .56, .26, bone, "ivory", LIT); p.box(-.22, -.18, -.1, .22, .02, .24, bone, "ivory", LIT);
        for (int s = -1; s <= 1; s += 2) { p.box(s * .15 - .1, .2, .255, s * .15 + .1, .4, .27, 0xFF0C1018, null, GLOW); if (wake > .15) p.box(s * .15 - .045 * wake, .3 - .045 * wake, .27, s * .15 + .045 * wake, .3 + .045 * wake, .28, 0xFFFF3040, null, GLOW); }
        for (int i = -2; i <= 2; i++) p.box(i * .08 - .02, -.02, .255, i * .08 + .02, .08, .27, 0xFF0C1018, null, GLOW);
        // arms: folded while it sleeps, palms on the glass when it wakes
        for (int s = -1; s <= 1; s += 2) {
            double ex = s * (.72 + .1 * wake), ey = y - .3 + .4 * wake, ez = .15 + .35 * wake, hx = s * (.2 + .42 * wake), hy = y - .75 + 1.15 * wake, hz = .55 + .55 * wake;
            bar(p, s * .4, y + .45, 0, ex, ey, ez, .1, skin, "ivory", LIT); bar(p, ex, ey, ez, hx, hy, hz, .08, skin, "ivory", LIT);
            p.at(hx, hy, hz).pitch(-.9 * (1 - wake)); p.box(-.17, -.1, -.05, .17, .24, .06, bone, "ivory", LIT); for (int i = 0; i < 4; i++) p.box(-.16 + i * .095, .24, -.04, -.1 + i * .095, .62 - Math.abs(i - 1.5) * .05, .04, bone, "ivory", LIT);
            bar(p, s * .15, y - .9, 0, s * .22, y - 1.75, .35 + .06 * Math.sin(t * .02 + s), .11, skin, "ivory", LIT); bar(p, s * .22, y - 1.75, .35, s * .2, y - 2.45, -.05 + .08 * Math.sin(t * .02 + s), .08, skin, "ivory", LIT);
        }
        // lines from the lid
        for (int i = 0; i < 4; i++) { double a = i * 1.57 + .6; bar(p, Math.sin(a) * .9, 2.6, Math.cos(a) * .9, Math.sin(a) * .3, y + .5, -.2 + Math.cos(a) * .15, .035, 0xFF3A4258, "titanium", LIT); }
        // fluid, bubbles, a reading ring that stops when it is awake
        p.at(0, -2.9 + (1 - wake) * (2.4 + 2.3 * Math.sin(t * .017)), 0); for (int i = 0; i < 4; i++) { p.yaw(Math.PI / 2); p.box(-1.36, -.03, 1.3, 1.36, .03, 1.36, wake > .1 ? 0xE0FF3040 : 0xD0B4E8FF, null, HOLO); }
        for (int i = 0; i < 22; i++) { double k = (t * .006 * (1 + i % 3 * .35) + i * .317) % 1, a = i * 2.4; p.at(Math.sin(a) * (.5 + i % 4 * .2), -3.3 + k * 5.7, Math.cos(a) * (.5 + i % 4 * .2)); p.cube(.05 * Math.sin(t * .09 + i), 0, 0, .025 + i % 3 * .015, 0xA0DDF4FF, null, HOLO); }
        // frost creeping over the floor around the tube
        for (int i = 0; i < 14; i++) { double a = i * .449 + t * .002, r = 1.9 + .35 * Math.sin(t * .012 + i * 1.7), k = .5 + .5 * Math.sin(t * .015 + i * 2.3); p.at(Math.sin(a) * r, -4.3 + .1 * k, Math.cos(a) * r).yaw(a); p.quad(-.7, 0, -.5, 1.4, 0, 0, 0, .05, 1, Meshes.alpha(0xBFE8FF, .1 + .1 * k), null, HOLO); }
    }

    /** Four-cylinder oxygen compressor on the pump block. Origin 2.5 above the block's lid; the shaft runs along x. */
    private static void pistons(Meshes.Pen p, double t) {
        double w = t * .055, cy = .95, r = .5, l = 1.45;
        for (int s = -1; s <= 1; s += 2) {
            p.at(s * 2.36, 0, 0); p.box(-.13, -2.5, -.45, .13, cy - .2, .45, -1, "titanium_panel", LIT); p.box(-.17, cy - .3, -.32, .17, cy + .3, .32, -1, "titanium", LIT);
            p.at(s * 2.72, cy, 0).roll(Math.PI / 2).yaw(0); p.ring(1.05, .24, .2, 16, -1, "panel_life", LIT, 0); p.ring(1.18, .05, .22, 16, TEAL, null, GLOW, 2);
            for (int i = 0; i < 3; i++) { p.at(s * 2.72, cy, 0).pitch(w + i * Math.PI / 3); double h = .02 + .02 * i; p.box(-h, -.98, -.07, h, .98, .07, -1, "alu", LIT); }
            p.at(s * 2.72, cy, 0).pitch(w); p.box(-.14, .6, -.17, .14, 1.0, .17, TEAL, null, GLOW);
        }
        // the shaft is open at every throw, so the rods swing past it
        p.at(0, cy, 0).pitch(w); for (int i = 0; i < 5; i++) p.box(i == 0 ? -2.8 : -2.51 + i * 1.1, -.09, -.09, i == 4 ? 2.8 : -1.89 + i * 1.1, .09, .09, -1, "alu", LIT);
        for (int i = 0; i < 4; i++) {
            double x = -1.65 + i * 1.1, a = w + (i == 0 ? 0 : i == 1 ? Math.PI : i == 2 ? Math.PI * .5 : Math.PI * 1.5), py = cy + r * Math.cos(a), pz = r * Math.sin(a), hy = py - Math.sqrt(l * l - pz * pz);
            for (int s = -1; s <= 1; s += 2) { p.at(x + s * .24, cy, 0).pitch(a); p.box(-.06, -.32, -.2, .06, r + .16, .2, -1, "titanium", LIT); }
            p.at(x, py, pz); p.box(-.2, -.1, -.1, .2, .1, .1, TEAL, null, GLOW);
            bar(p, x, hy, 0, x, py, pz, .085, -1, "ivory", LIT);
            // piston crown and the open-fronted cylinder it runs in
            p.at(x, 0, 0); p.box(-.3, hy - .5, -.3, .3, hy, .3, -1, "alu", LIT); p.box(-.31, hy - .2, -.31, .31, hy - .12, .31, TEAL, null, GLOW);
            p.box(-.44, -2.5, -.44, -.32, -.75, .44, -1, "titanium_panel", LIT); p.box(.32, -2.5, -.44, .44, -.75, .44, -1, "titanium_panel", LIT);
            for (int k = 0; k < 3; k++) for (int s = -1; s <= 1; s += 2) p.box(-.46, -2.3 + k * .62, s * .41 - .05, .46, -2.15 + k * .62, s * .41 + .05, -1, "alu", LIT);
            double fill = Math.max(.05, hy - .5 + 2.45); p.box(-.3, -2.46, -.28, .3, -2.46 + fill, .28, Meshes.alpha(0x2EF2E0, .12 + .22 * Math.max(0, Math.sin(a))), null, HOLO);
        }
    }
}

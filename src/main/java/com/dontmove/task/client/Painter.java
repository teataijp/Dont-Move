package com.dontmove.task.client;

import org.joml.Vector3f;

import static com.dontmove.task.client.Draw.*;

/** Look of every workstation. All colour coding is doubled by a shape, a word or a number. */
public final class Painter {
    private Painter() {}

    // icon sheet
    static final int ARROW = 6, OUTLINE = 7, DROP = 8, SUN = 9, SPROUT = 10, CHECK = 11, CROSS = 12, LOCK = 13, FLAME = 14, SKULL = 15, GLASS = 16, FEET = 17, HAND = 18,
            FISH = 19, SPLAT = 22, BOLT = 25, ORGANIC = 26, METAL = 27, CHEM = 28, SOFT = 29, RING = 30, STRIPE = 31, CELL = 35, NUCLEUS = 38, SPIKES = 39, SPECIES = 40, FEED = 46,
            GEAR = 49, FOOD = 53, EXIT = 59, PERSON = 60, WAVE = 61, GRAD = 62, VIGNETTE = 63;
    static final int[] SPECIES_COLOR = {0xFF9BDCFF, 0xFFFF8A4C, 0xFFFFFFFF, 0xFFE07FEA, 0xFFFFC93A, 0xFFB79CFF};
    static final int[] LAYER_COLOR = {0xFFE9A95A, 0xFF86DA55, 0xFFF0523F, 0xFFFFCB45, 0xFFB5683A, 0xFFFFC4A3};
    static final int[] STRIPE_COLOR = {0xFF3D8BFF, 0xFFFF4B5C, 0xFF43E07A, 0xFFB06CFF};
    static final int[] HAZARD_ICON = {-1, FLAME, SKULL, GLASS}, HAZARD_COLOR = {0, 0xFFFF7F45, 0xFFA6F23A, 0xFF6FD0FF};
    static final int[] BIN_ICON = {ORGANIC, METAL, CHEM}, BIN_COLOR = {0xFF6FE06A, 0xFF9FC6F5, 0xFFFFB03A};
    static final int[] FEED_COLOR = {0xFFFFA552, 0xFF8FD35A, 0xFFFF8C9E};

    public static void paint(Draw d, View v) {
        switch (v.kind) {
            case DISPENSER -> dispenser(d, v);
            case ANALYZER -> analyzer(d, v);
            case DELIVERY -> { d.model("delivery"); if (v.i("in") != 0) d.push().to(0, 10 + 14 * Math.min(1, 1 - v.pulse("in", 30)), 0).size(0.9); else d.push(); if (v.i("in") != 0 && v.pulse("in", 30) > 0) d.item("flask", 1); d.pop(); d.icon(v.done() ? CHECK : CHEM, 0, 28.4, 3, 7.05, v.done() ? GREEN : lit(v, WHITE)); d.glass("delivery_glass"); }
            case CHEM_TERMINAL -> { kiosk(d, v, "kiosk"); if (v.clue != null) formula(d, v); else idle(d, v, CHEM); d.pop(); }
            case VALVE -> valve(d, v);
            case CARTRIDGE_RACK -> { d.model("rack"); for (int i = 0; i < 3; i++) { d.push().to(-9 + 9 * i, 7, 0); d.item("cartridge", i); d.pop(); } }
            case CORE -> core(d, v);
            case POWER_PANEL -> panel(d, v);
            case POWER_TERMINAL -> breaker(d, v);
            case STOVE -> stove(d, v);
            case PREP -> prep(d, v);
            case SERVE -> serve(d, v);
            case ORDER -> { kiosk(d, v, "kiosk"); if (v.clue != null) ticket(d, v); else idle(d, v, FOOD); d.pop(); }
            case MANIFEST -> { kiosk(d, v, "kiosk"); if (v.clue != null) manifest(d, v); else idle(d, v, 2); d.pop(); }
            case CARGO_PAD -> cargoPad(d, v);
            case PARCELS -> parcels(d, v);
            case CENTRIFUGE -> centrifuge(d, v);
            case MICROSCOPE -> microscope(d, v);
            case SAMPLES -> samples(d, v);
            case TRAY -> tray(d, v);
            case CARDS -> { kiosk(d, v, "kiosk"); if (v.clue != null) cards(d, v); else idle(d, v, SPROUT); d.pop(); }
            case HARVEST -> harvest(d, v);
            case DIALS -> dials(d, v);
            case RECEIVER -> receiver(d, v);
            case WAVE_SCREEN -> waves(d, v);
            case BIN -> bin(d, v);
            case LEVER -> lever(d, v);
            case INTAKE -> intake(d, v);
            case RINGS -> rings(d, v);
            case CHARGER -> charger(d, v);
            case CELL_RACK -> { d.model("rack"); for (int i = 0; i < 3; i++) { d.push().to(-9 + 9 * i, 7, 0); d.item("cell", i * 2); d.pop(); } }
            case CELL_SOCKET -> socket(d, v);
            case PRESS_READER -> pressReader(d, v);
            case PRESS_GAUGE -> pressGauge(d, v);
            case BENCH -> bench(d, v);
            case BLUEPRINT -> blueprint(d, v);
            case TOOL_STAND -> { d.model("tool_stand"); d.push().to(0, 6.4, 0); d.item("scrubber", 0); d.pop(); d.icon(SPLAT + 1, 0, 4.3, 2.6, 5.45, WHITE); }
            case PATCH -> patch(d, v);
            case FILTER -> filter(d, v);
            case TEMPERATURE -> temperature(d, v);
            case FEEDER -> feeder(d, v);
            case AQUA_CARD -> { kiosk(d, v, "kiosk"); if (v.clue != null) careCard(d, v); else idle(d, v, FISH); d.pop(); }
            case CAL_PAD -> pad(d, v);
            case CAL_MONITOR -> monitor(d, v);
            case CAL_READER -> { d.model("cal_reader"); d.push().to(0, 1.05, 0).rx(-90); d.icon(FEET, 0, 0, 12, 0, alpha(v.i("occ") != 0 ? GREEN : CYAN, v.i("occ") != 0 ? 1 : 0.45 + 0.4 * v.wave(0.12))); if (v.i("occ") != 0) d.arc(0, 0, 0.02, 9, 9.8, 0, 360, alpha(GREEN, 0.8)); d.pop(); }
        }
    }

    // ---- shared pieces

    static int lit(View v, int c) { return v.done() ? GREEN : v.bad() > 0 ? mix(c, RED, v.bad() * 1.6) : v.good() > 0 ? mix(c, GREEN, v.good() * 1.4) : c; }
    private static int spread(int[] a, int i) { return i < a.length ? a[i] : 0; }

    /** Leaves the origin at the middle of the leaning screen, which is 23 by 13. Caller pops. */
    static void kiosk(Draw d, View v, String model) {
        d.model(model);
        d.push().to(0, 15, -1).rx(-22.5).to(0, 7.5, 1.8);
        backdrop(d, v, 11.6, 6.5);
    }
    /** Middle of a wall display, 29 by 21. Caller pops. */
    static void wall(Draw d, View v) { d.model("wall"); d.push().to(0, 20.2, 1.7); backdrop(d, v, 14.4, 10.4); }

    static void backdrop(Draw d, View v, double hw, double hh) {
        d.screen(hw, hh);
        int c = 0xFF000000 | v.color;
        d.rect(-hw, -hh, hw, hh, 0, mix(0xFF071220, c, 0.07));
        d.frame(-hw, -hh, hw, hh, 0.02, 0.16, alpha(lit(v, c), 0.75));
        double y = hh - (v.time * 0.09 % (2 * hh));
        d.rect(-hw, y - 0.35, hw, y, 0.01, alpha(c, 0.12));
        if (v.bad() > 0) d.rect(-hw, -hh, hw, hh, 0.04, alpha(RED, v.bad() * 0.35));
    }
    /** What everybody else sees: which machine this is, and that it wants a reader up close. */
    static void idle(Draw d, View v, int icon) {
        int c = 0xFF000000 | v.color;
        if (v.done()) { complete(d, 0, 0, 7); return; }
        d.icon(icon, 0, 1.4, 5.4, 0.1, alpha(c, 0.55 + 0.3 * v.wave(0.08)));
        d.fit(v.tr("task.dontmove.ui.closer"), 0, -4, 0.1, 1.5, d.half * 2 - 2, alpha(WHITE, 0.6));
    }
    static void complete(Draw d, double x, double y, double size) {
        d.icon(SOFT, x, y, size * 1.9, 0.08, alpha(GREEN, 0.35));
        d.icon(CHECK, x, y, size, 0.12, GREEN);
    }
    static void person(Draw d, View v, double x, double y, double z, double s) {
        boolean on = v.i("occ") != 0;
        d.icon(PERSON, x, y, s, z, on ? GREEN : alpha(DIM, 0.55 + 0.35 * v.wave(0.1)));
    }
    static void pips(Draw d, double x, double y, double z, int n, int of, double w, int c) {
        for (int i = 0; i < of; i++) { double a = x + (i - (of - 1) / 2.0) * w; d.rect(a - w * 0.36, y - 0.45, a + w * 0.36, y + 0.45, z, i < n ? c : 0xFF2A3A4C); }
    }

    // ---- 01

    private static void dispenser(Draw d, View v) {
        d.model("dispenser");
        int[] a = v.a("v");
        double y = 6.2;
        float n = v.pulse("n", 9);
        for (int i = 0; i < 4; i++) {
            float q = v.ease("q" + i, spread(a, i), 0.3);
            if (q > 0.02) { d.box(-4.2, y, -3, 4.2, y + q * 0.55, 4.2, MARK[i], false); d.rect(-4.2, y, 4.2, y + 0.12, 4.25, alpha(WHITE, 0.5)); if (q > 0.8) d.icon(i + 1, 3, y + q * 0.275, Math.min(1.6, q * 0.5), 4.3, alpha(WHITE, 0.85)); y += q * 0.55; }
            d.text(spread(a, i) * 5 + " mL", -10.8 + 7.2 * i, 24.4, 6.55, 1.25, 0xFF14202E);
        }
        if (n > 0) { double x = -3.6 + 2.4 * v.i("last"); d.box(x - 0.28, y, -0.28, x + 0.28, 17.8, 0.28, MARK[v.i("last") & 3], true); }
        d.icon(DROP, 12.1, 11.4, 2.4, 6.65, WHITE, 180, 1);
        d.glass("dispenser_glass");
    }
    private static void analyzer(Draw d, View v) {
        d.model("analyzer");
        int res = v.i("res");
        if (v.i("in") != 0) {
            d.push().to(0, 9.4, 0).ry(v.time * 2.5); d.item("flask", res == 1 ? 1 : 0); d.pop();
            if (res == 0) { double y = 9.6 + 12 * v.wave(0.35); d.box(-6.4, y, -4, 6.4, y + 0.25, 4.6, alpha(CYAN, 0.75), true); }
        }
        int c = res == 1 ? GREEN : res == 2 ? RED : v.i("in") != 0 ? AMBER : 0xFF000000 | v.color;
        d.icon(res == 1 ? CHECK : res == 2 ? CROSS : CHEM, 0, 25.7, 2.8, 6.05, alpha(c, res == 0 && v.i("in") != 0 ? 0.4 + 0.6 * v.wave(0.5) : 1));
        d.fit(v.tr(res == 1 ? "task.dontmove.ui.exact" : res == 2 ? "task.dontmove.ui.wrong_mix" : v.i("in") != 0 ? "task.dontmove.ui.scanning" : "task.dontmove.ui.insert"), 0, 5.3, 8.5, 1.7, 16, c);
    }
    private static void formula(Draw d, View v) {
        int[] a = v.clue.getIntArray("v");
        d.text(v.tr("task.dontmove.ui.formula"), 0, 5.1, 0.1, 1.4, alpha(WHITE, 0.7));
        for (int i = 0; i < 4; i++) {
            double x = -8.4 + 5.6 * i; int n = spread(a, i);
            d.icon(i + 1, x, 2, 3.4, 0.1, n > 0 ? MARK[i] : alpha(MARK[i], 0.25));
            d.text(n > 0 ? String.valueOf(n * 5) : "-", x, -1.6, 0.1, 2.8, n > 0 ? WHITE : DIM);
            d.text("mL", x, -3.6, 0.1, 1.1, DIM);
            for (int k = 0; k < n; k++) d.rect(x - 2 + k * 0.85, -5.6, x - 1.3 + k * 0.85, -4.7, 0.1, MARK[i]);
        }
    }

    // ---- 02

    private static void needle(Draw d, double cx, double cy, double z, double r, double value, int c) {
        double a = Math.toRadians(225 - value * 2.7), x = Math.cos(a), y = Math.sin(a);
        d.bar(cx - x * r * 0.2, cy - y * r * 0.2, cx + x * r, cy + y * r, z, r * 0.11, c);
        d.icon(3, cx, cy, r * 0.42, z + 0.05, c);
    }
    private static void ticks(Draw d, double cx, double cy, double z, double r, boolean numbers) {
        d.arc(cx, cy, z, r * 0.94, r, -45, 225, 0xFF35506B);
        for (int i = 0; i <= 20; i++) {
            double a = Math.toRadians(225 - i * 13.5), c = Math.cos(a), s = Math.sin(a), in = i % 2 == 0 ? 0.8 : 0.88;
            d.bar(cx + c * r * in, cy + s * r * in, cx + c * r * 0.95, cy + s * r * 0.95, z + 0.03, i % 2 == 0 ? 0.24 : 0.13, 0xFFBFD3E6);
            if (numbers && i % 4 == 0) d.text(String.valueOf(i * 5), cx + c * r * 0.63, cy + s * r * 0.63, z + 0.03, r * 0.17, 0xFFBFD3E6);
        }
    }
    private static void valve(Draw d, View v) {
        d.model("valve");
        float g = v.ease("g", v.i("g") / 10.0, 0.25), band = v.i("band") / 10f, tol = v.i("tol") / 10f;
        boolean in = Math.abs(g - band) <= tol;
        double z = 2.85;
        ticks(d, 0, 27.4, z, 6.4, false);
        d.arc(0, 27.4, z + 0.05, 4.2, 5.7, 225 - (band + tol) * 2.7, 225 - (band - tol) * 2.7, alpha(GREEN, 0.9));
        double m = Math.toRadians(225 - band * 2.7);
        d.icon(ARROW, Math.cos(m) * 3.5, 27.4 + Math.sin(m) * 3.5, 1.5, z + 0.08, GREEN, 90 - (225 - band * 2.7), 1);
        needle(d, 0, 27.4, z + 0.1, 5, g, in ? GREEN : v.done() ? GREEN : 0xFFFF6A5A);
        d.icon(v.done() || in ? CHECK : OUTLINE, 0, 23.2, 2, z + 0.1, in ? GREEN : AMBER, v.done() || in ? 0 : g > band ? 180 : 0, 1);
        d.push().to(0, 12.5, 3.4).rz(-v.ease("a", v.i("a") * 45, 0.25)); d.model("m_wheel"); d.pop();
        person(d, v, -5.6, 3.8, 5.05, 2.1);
        pips(d, 2.4, 3.8, 5.05, v.done() ? 5 : v.i("hold"), 5, 1.9, GREEN);
    }
    private static void core(Draw d, View v) {
        d.model("core");
        int[] m = v.a("m"), f = v.a("f");
        for (int i = 0; i < 3 && m.length == 3 && f.length == 3; i++) {
            double x = -9.3 + 9.3 * i;
            d.icon(m[i] + 1, x, 5.4, 2.6, 9.55, MARK[m[i]]);
            if (f[i] != 0) { d.push().to(x, 9, 4.6); d.item("cartridge", m[i]); d.pop(); }
            else { d.icon(m[i] + 1, x, 16.5, 4.2, 3.1, alpha(MARK[m[i]], 0.35 + 0.35 * v.wave(0.12))); d.frame(x - 2.8, 12.6, x + 2.8, 20.4, 3.06, 0.2, alpha(MARK[m[i]], 0.6)); }
        }
        pips(d, 0, 26.5, 6.05, v.done() ? 5 : v.i("hold"), 5, 4.4, GREEN);
        for (int k = 0; k < 2; k++) {
            d.push().to(0, 33 + k * 1.8, -2).ry(v.time * (v.done() ? 5 : 1.6) * (k == 0 ? 1 : -1)).rx(-90);
            int c = v.done() ? GREEN : 0xFF000000 | v.color;
            for (int s = 0; s < 4; s++) { d.arc(0, 0, 0, 3.6 - k, 4.6 - k, s * 90, s * 90 + 60, alpha(c, 0.85)); d.push().rx(180); d.arc(0, 0, 0, 3.6 - k, 4.6 - k, s * 90 + 30, s * 90 + 90, alpha(c, 0.85)); d.pop(); }
            d.pop();
        }
    }

    // ---- 03

    private static void panel(Draw d, View v) {
        d.model("power_panel");
        int[] mark = v.a("mark"), at = v.a("at"), who = v.a("who"), reach = v.a("reach");
        if (mark.length != 5 || at.length != 5) return;
        for (int i = 0; i < 5; i++) {
            double x = -12 + 6 * i;
            d.icon(mark[i] + 1, x, 28.8, 3.4, 2.1, MARK[mark[i]]);
            boolean on = false; for (int a : at) on |= a == i;
            d.rect(x - 2, 20.1, x + 2, 20.7, 2.1, v.done() ? GREEN : on ? AMBER : 0xFF2A3A4C);
        }
        for (int i = 0; i < 5; i++) {
            double x = -12 + 6 * i;
            for (int k = 0; k < spread(reach, i); k++) d.rect(x - 2 + k * 1.05, 3.05, x - 1.2 + k * 1.05, 3.6, 3.25, alpha(MARK[i], 0.8));
            Vector3f root = new Vector3f((float) x, 9.4f, 3.4f), end;
            int cable = mix(MARK[i], 0xFF101018, 0.25);
            if (at[i] >= 0) {
                double sx = -12 + 6 * at[i];
                d.push().to(sx, 23.8, 9.6).rx(-90).size(0.55); d.item("plug", i); d.pop();
                end = new Vector3f((float) sx, 23.6f, 10);
                d.cable(root, end, 2.5f, 0.9f, cable);
            } else if (at[i] == -2) {
                end = v.hand(spread(who, i));
                if (end == null) end = new Vector3f((float) x, 8, 14);
                d.cable(root, end, 5, 0.9f, cable);
            } else {
                d.push().to(x, 11.4, 4.6).size(0.62); d.item("plug", i); d.pop();
                d.cable(root, new Vector3f((float) x, 11, 4.8f), -1, 0.9f, cable);
            }
        }
        if (v.bad() > 0) for (int k = 0; k < 6; k++) { double q = v.time * 7 + k * 61; d.icon(BOLT, Math.sin(q) * 13, 24 + Math.cos(q * 1.7) * 6, 3 + 3 * v.bad(), 8 + k * 0.1, alpha(k % 2 == 0 ? WHITE : AMBER, v.bad()), q * 40, 1); }
    }
    private static void breaker(Draw d, View v) {
        kiosk(d, v, "kiosk_breaker");
        int[] at = v.a("at");
        boolean ready = at.length == 5; for (int a : at) ready &= a >= 0;
        if (v.clue != null) {
            int[] t = v.clue.getIntArray("t"), r = v.clue.getIntArray("r");
            for (int i = 0; i < 5; i++) {
                double x = -8.8 + 4.4 * i, y = -8.8 + 4.4 * spread(t, i);
                d.bar(x, -3, y, 3, 0.06, 0.45, alpha(MARK[i], 0.75));
                d.icon(i + 1, x, -4.1, 2.4, 0.12, MARK[i]); d.icon(i + 1, y, 4.1, 2.4, 0.12, MARK[i]);
                for (int k = 0; k < spread(r, i); k++) d.rect(x - 1.7 + k * 0.9, -6.1, x - 1 + k * 0.9, -5.65, 0.1, MARK[i]);
            }
        } else idle(d, v, BOLT);
        d.pop();
        float down = v.done() ? 1 : Math.max(0, 1.6f * v.pulse("throw", 16) - 0.2f);
        d.push().to(15.8, 14, 2.6).rx(20 + 95 * Math.min(1, v.ease("arm", down, 0.4))); d.model("m_breaker"); d.pop();
        d.icon(BOLT, 15, 4.2, 2.6, 2.05, v.done() ? GREEN : ready ? alpha(AMBER, 0.5 + 0.5 * v.wave(0.4)) : 0xFF52606F);
    }

    // ---- 04

    private static void stove(Draw d, View v) {
        d.model("stove");
        double full = (90 + Math.max(20, v.i("w"))) / 5.0;
        for (int i = 0; i < 2; i++) {
            double x = i == 0 ? -7.2 : 7.2;
            int food = v.i("p" + i), c = v.i("c" + i);
            boolean on = food >= 0;
            int state = c < 18 ? 0 : c < full ? 1 : 2;
            d.push().to(x, 15.1 + (on && state < 2 ? 0.08 * Math.sin(v.time * 1.7) : 0), 0); d.model("m_pan");
            if (on) { d.push().to(0, -0.9, 0).size(0.82); d.item("food", food * 3 + state); d.pop(); }
            d.pop();
            double x0 = x - 4.4, w = 8.8, s = w / (full * 1.2);
            d.rect(x0, 17, x0 + 18 * s, 18.2, -7.1, 0xFF4F7BA8); d.rect(x0 + 18 * s, 17, x0 + full * s, 18.2, -7.1, 0xFF38C26F); d.rect(x0 + full * s, 17, x0 + w, 18.2, -7.1, 0xFFC93A3A);
            d.icon(CHECK, x0 + (18 + full) / 2 * s, 19.3, 1.7, -7.05, GREEN); d.icon(FLAME, x0 + (full * 1.1) * s, 19.3, 1.6, -7.05, RED);
            if (on) { double m = x0 + Math.min(w, v.ease("m" + i, c, 0.3) * s); d.rect(m - 0.25, 16.5, m + 0.25, 18.8, -7, WHITE);
                for (int k = 0; k < 3; k++) { double t = (v.time * 0.03 + k / 3.0) % 1; d.push().to(x + Math.sin(k * 9 + t * 4) * 1.6, 17.5 + t * 8, 0.5); d.icon(SOFT, 0, 0, 2.5 + t * 3, 0, alpha(state == 2 ? 0xFF3A3A40 : WHITE, 0.32 * (1 - t))); d.pop(); } }
        }
    }
    /** One layer of the sandwich, returns its thickness. */
    private static double layer(Draw d, int kind, double y, boolean top) {
        double[] h = {1.4, 0.5, 0.7, 0.35, 1.1, 0.9};
        double w = kind == 1 ? 3.7 : kind == 3 ? 3.4 : kind == 0 ? 3.4 : 3.2;
        d.box(-w, y, -w * 0.8, w, y + h[kind], w * 0.8, LAYER_COLOR[kind], false);
        d.box(-w * 0.8, y + 0.01, -w, w * 0.8, y + h[kind] - 0.01, w, LAYER_COLOR[kind], false);
        if (top && kind == 0) { d.box(-w * 0.7, y + h[0], -w * 0.7, w * 0.7, y + h[0] + 0.6, w * 0.7, LAYER_COLOR[0], false); return 2; }
        return h[kind];
    }
    private static void prep(Draw d, View v) {
        d.model("prep");
        int[] s = v.a("s");
        d.push().to(0, 14.7, 5);
        double y = 0;
        for (int i = 0; i < s.length; i++) { int k = Math.max(0, Math.min(5, s[i])); y += layer(d, k, y + (i == s.length - 1 ? v.pulseLen("s", 6) * 3 : 0), i > 0); }
        d.pop();
        for (int i = 0; i < 6; i++) d.icon(FOOD + i, -13.3 + 5.33 * i, 14.9, 1.7, -1.35, LAYER_COLOR[i]);
        d.push().to(12.7, 14.35, 5).rx(-90); d.icon(CROSS, 0, 0, 3.6, 0, 0xFFCF5A5A); d.pop();
    }
    private static void serve(Draw d, View v) {
        d.model("serve");
        if (v.done()) { d.push().to(-1, 13.4, 0.8); d.item("meal", 0); d.pop(); }
        else { d.push().to(-1, 13.45, 0.8).rx(-90); d.arc(0, 0, 0, 3.4, 3.9, 0, 360, alpha(lit(v, AMBER), 0.5 + 0.4 * v.wave(0.12))); d.pop(); }
        d.icon(v.done() ? CHECK : FOOD, 0, 6.7, 4.4, 8.05, lit(v, WHITE));
    }
    private static void ticket(Draw d, View v) {
        int[] a = v.clue.getIntArray("v");
        double w = 21.0 / Math.max(5, a.length);
        for (int i = 0; i < a.length; i++) {
            double x = (i - (a.length - 1) / 2.0) * w; int k = Math.max(0, Math.min(5, a[i]));
            d.icon(FOOD + k, x, 0.6, Math.min(3.7, w * 0.9), 0.1, LAYER_COLOR[k]);
            d.text(String.valueOf(i + 1), x, 3.6, 0.1, 1.5, WHITE);
            if (k >= 4) { d.icon(FLAME, x, -2.6, 1.8, 0.1, 0xFFFF7F45); }
        }
        d.text(v.tr("task.dontmove.ui.bottom"), -8, 5.3, 0.1, 1.2, DIM); d.text(v.tr("task.dontmove.ui.top"), 8.6, 5.3, 0.1, 1.2, DIM);
        d.bar(-4, 5.3, 5, 5.3, 0.1, 0.2, DIM); d.icon(ARROW, 5.4, 5.3, 1.2, 0.1, DIM, 90, 1);
        String cooked = v.tr("task.dontmove.ui.cooked"); double cw = Math.min(17, d.width(cooked, 1.2));
        d.icon(FLAME, -cw / 2 - 0.4, -4.9, 1.5, 0.1, 0xFFFF7F45); d.fit(cooked, 1, -4.9, 0.1, 1.2, cw, DIM);
    }

    // ---- 05

    private static void hazard(Draw d, double x, double y, double s, double z, int h) {
        if (h > 0) d.icon(HAZARD_ICON[h & 3], x, y, s, z, HAZARD_COLOR[h & 3]); else d.bar(x - s * 0.3, y, x + s * 0.3, y, z, 0.3, DIM);
    }
    private static void manifest(Draw d, View v) {
        d.text(v.tr("task.dontmove.ui.pad"), -9.9, 5.35, 0.1, 0.85, DIM); d.text(v.tr("task.dontmove.ui.serial"), -4.3, 5.35, 0.1, 0.85, DIM); d.text(v.tr("task.dontmove.ui.stripe"), 3.4, 5.35, 0.1, 0.85, DIM); d.text(v.tr("task.dontmove.ui.hazard"), 8.8, 5.35, 0.1, 0.85, DIM);
        for (int i = 0; i < 3; i++) {
            double y = 2.6 - i * 3.6; int q = v.clue.getInt("v" + i);
            d.rect(-11.2, y - 1.6, 11.2, y + 1.6, 0.05, 0x28FFFFFF);
            d.text(String.valueOf(i + 1), -10, y, 0.1, 2.2, WHITE);
            d.fit(v.clue.getString("s" + i), -4.3, y, 0.1, 1.9, 8, 0xFFFFE08A);
            d.rect(1.2, y - 1.3, 5.6, y + 1.3, 0.08, 0xFFCDB08A); d.icon(STRIPE + (q >> 2 & 3), 2.3, y, 2.2, 0.12, STRIPE_COLOR[q >> 2 & 3]); d.icon(STRIPE + (q >> 2 & 3), 4.5, y, 2.2, 0.12, STRIPE_COLOR[q >> 2 & 3]);
            hazard(d, 8.8, y, 2.4, 0.1, q & 3);
        }
    }
    private static void cargoPad(Draw d, View v) {
        d.model("cargo_pad");
        int p = v.i("p"), c = p >= 0 ? GREEN : lit(v, 0xFFFFD21C);
        d.push().to(0, 1.5, 0).rx(-90);
        d.frame(-10.6, -10.6, 10.6, 10.6, 0, 0.5, alpha(c, 0.8));
        d.text(String.valueOf(v.index + 1), 0, 0.4, 0, 13, alpha(c, p >= 0 ? 0.35 : 0.9));
        d.pop();
        if (p >= 0) {
            d.push().to(0, 1.5 + 8 * v.pulse("p", 8), 0).ry(8).size(1.35); d.item("parcel", p & 15); d.pop();
            for (int s = -1; s <= 1; s += 2) d.box(s * 8.4 - 0.7, 1.5, -2, s * 8.4 + 0.7, 5.5, 2, 0xFF7C8795, false);
            d.icon(CHECK, 0, 14.8 + v.wave(0.1), 4, 0, GREEN);
        } else {
            double y = 2 + (v.time * 0.12 % 9);
            d.push().to(0, y, 0).rx(-90); d.frame(-8, -8, 8, 8, 0, 0.25, alpha(c, 0.35 * (1 - (y - 2) / 9))); d.pop();
        }
    }
    private static void parcels(Draw d, View v) {
        d.model("parcels");
        for (int i = 0; i < 6; i++) {
            double x = -10.5 + 10.3 * (i % 3), y = i < 3 ? 3 : 18.4;
            if ((v.i("out") >> i & 1) == 0) { d.push().to(x, y + 0.2, 0.4).size(0.86); d.item("parcel", v.i("v" + i) & 15); d.pop(); }
            else d.frame(x - 4, y + 1, x + 4, y + 8, 2, 0.2, alpha(DIM, 0.4));
            d.text(v.s.getString("s" + i), x, i < 3 ? 16.4 : 30.4, 6.4, 1.35, WHITE);
        }
    }

    // ---- 06

    private static void centrifuge(Draw d, View v) {
        d.model("centrifuge");
        int[] s = v.a("s"); int spin = v.i("spin");
        float speed = v.ease("speed", spin == 1 ? 1 : spin == 2 ? 0.45 : 0, 0.08), angle = v.i("spin") == 0 && speed < 0.03 ? v.turn("spin", 0, 0.2) : v.accumulate("spin", speed * 42);
        d.push().to(spin == 2 ? Math.sin(v.time * 2.9) * 0.7 : 0, 13.3, spin == 2 ? Math.cos(v.time * 3.3) * 0.7 : 0).ry(angle);
        d.model("m_rotor");
        double[][] at = {{0, -6}, {6, 0}, {0, 6}, {-6, 0}};
        for (int i = 0; i < 4 && s.length == 4; i++) {
            d.push().to(at[i][0], 0.4, at[i][1]);
            if (s[i] > 0) { d.push().size(0.62); d.item("sample", s[i] - 1); d.pop(); d.push().to(0, 7.8, 0).rx(-90); d.rect(-1.2, -1.2, 1.2, 1.2, 0, 0xFFF2F6F8); d.text(String.valueOf(s[i]), 0, 0, 0.05, 1.9, INK); d.pop(); }
            else { d.push().to(0, 1.55, 0).rx(-90); d.arc(0, 0, 0, 1.6, 2, 0, 360, alpha(i % 2 == 0 ? CYAN : AMBER, 0.5 + 0.4 * v.wave(0.1))); d.pop(); }
            d.pop();
        }
        // Opposite holders are drawn as a pair, one with a bar and one with dots.
        d.push().to(0, 1.6, 0).rx(-90); d.bar(0, -3.6, 0, 3.6, 0, 0.4, alpha(CYAN, 0.7)); for (int k = -3; k <= 3; k++) d.icon(3, k * 1.1, 0, 0.6, 0.02, alpha(AMBER, 0.9)); d.pop();
        d.pop();
        boolean sep = v.i("sep") != 0;
        d.fit(v.tr(sep ? "task.dontmove.ui.separated" : spin == 2 ? "task.dontmove.ui.unbalanced" : "task.dontmove.ui.spin"), 0, 6, 13.85, 1.35, 10.6, sep ? GREEN : spin == 2 ? RED : WHITE);
        d.icon(sep ? CHECK : RING, 0, 8.6, 2.6, 13.85, sep ? GREEN : spin == 2 ? RED : AMBER);
    }
    private static void slide(Draw d, int code, double x, double y, double r, float t) {
        int shape = code % 3, n = code / 3 % 3 + 1;
        d.icon(SOFT, x, y, r * 2.6, 0.06, alpha(0xFF63FFD1, 0.25));
        if (code >= 9) d.icon(SPIKES, x, y, r * 2.3, 0.08, 0xFFFF8FB0, t * 0.4, 1);
        d.icon(CELL + shape, x, y, r * 1.75, 0.1, 0xFF7FF0D0);
        double[][] at = n == 1 ? new double[][]{{0, 0}} : n == 2 ? new double[][]{{-0.32, 0.06}, {0.32, -0.06}} : new double[][]{{0, 0.3}, {-0.32, -0.2}, {0.32, -0.2}};
        for (double[] q : at) d.icon(NUCLEUS, x + q[0] * r, y + q[1] * r, r * 0.5, 0.14, 0xFFB45CF0);
    }
    private static void microscope(Draw d, View v) {
        d.model("microscope");
        for (int i = 0; i < 3; i++) { double x = i == 0 ? -11.5 : i == 1 ? 11.5 : 0; d.push().to(x, 13.85, 5.2).rx(-90); d.icon(i == 2 ? CHECK : ARROW, 0, 0, 2.6, 0, i == 2 ? 0xFF0B4D2B : INK, i == 0 ? -90 : i == 1 ? 90 : 0, 1); d.pop(); }
        d.push().to(6.4, 21.7, -1.15);
        backdrop(d, v, 7.9, 6.6);
        if (v.done()) complete(d, 0, 0, 7);
        else if (v.clue != null) {
            int[] s = v.clue.getIntArray("s");
            d.rect(-7.6, -6.3, -2.6, 6.3, 0.03, 0x30FFFFFF);
            d.text(v.tr("task.dontmove.ui.find"), -5.1, 5, 0.1, 1.2, AMBER); slide(d, v.clue.getInt("ref"), -5.1, 0.6, 2, 0);
            d.icon(ARROW, -5.1, -4, 1.6, 0.1, AMBER, 90, 1);
            slide(d, spread(s, v.i("view") & 3), 2.7, 0.9, 3.6, v.time);
            for (int i = 0; i < 4; i++) { boolean on = i == (v.i("view") & 3); d.icon(on ? 2 : RING, -0.6 + i * 2.2, -5, on ? 1.7 : 1.2, 0.1, on ? WHITE : DIM); }
        } else if (v.i("sep") != 0) idle(d, v, CELL);
        else { d.icon(RING, 0, 1.4, 4.6, 0.1, alpha(AMBER, 0.6)); d.icon(LOCK, 0, 1.4, 2, 0.12, AMBER); d.fit(v.tr("task.dontmove.ui.spin_first"), 0, -3.6, 0.1, 1.2, d.half * 2 - 2, DIM); }
        d.pop();
    }
    private static void samples(Draw d, View v) {
        d.model("samples");
        int[] w = v.a("w");
        for (int i = 0; i < 6 && w.length == 6; i++) {
            double x = -12.5 + 5 * i;
            if ((v.i("out") >> i & 1) == 0) { d.push().to(x, 9.4, 0.6); d.item("sample", w[i] - 1); d.pop(); }
            d.fit(w[i] + " g", x, 5.8, 5.45, 1.8, 3.3, WHITE);
        }
    }

    // ---- 07

    private static void tray(Draw d, View v) {
        d.model("tray");
        int sp = Math.floorMod(v.i("sp"), 6); int[] l = v.a("l");
        float g = v.ease("g", v.i("g") / 18.0, 0.06); boolean ok = v.i("ok") != 0;
        float droop = v.ease("droop", ok ? 0 : 1, 0.05);
        for (int i = 0; i < 3; i++) {
            d.push().to(-8.6 + 8.6 * i, 12.6, (i % 2) * 2.4 - 1.4).rz(Math.sin(v.time * 0.05 + i) * 2 + droop * (i % 2 == 0 ? 24 : -26)).size((0.35 + 0.85 * g) * (1 - droop * 0.12));
            d.item("crop", sp); d.pop();
        }
        if (v.i("g") >= 18) { d.icon(SOFT, 0, 22, 14, 6, alpha(GREEN, 0.12 + 0.1 * v.wave(0.15))); d.icon(CHECK, 0, 28 + v.wave(0.1), 3.4, 6.2, GREEN); }
        d.rect(-2.6, 10.6, 2.6, 13.6, 9.05, 0xFF10231A); d.icon(SPECIES + sp, 0, 12.1, 2.6, 9.1, SPECIES_COLOR[sp]);
        int[] c = {0xFF5FB4FF, 0xFFFFD75A, 0xFF7FE08A};
        for (int i = 0; i < 3; i++) {
            double x = -9.4 + 9.4 * i; int n = spread(l, i);
            d.icon(DROP + i, x - 2.3, 6.7, 3, 9.45, c[i]);
            for (int k = 0; k < 3; k++) d.rect(x + 0.2, 4 + k * 2, x + 2, 5.5 + k * 2, 9.45, k < n ? c[i] : 0xFF33414F);
            d.text(String.valueOf(n), x + 3.1, 6.7, 9.45, 1.9, WHITE);
        }
    }
    private static void cards(Draw d, View v) {
        int[] sp = v.clue.getIntArray("sp"), c = {0xFF5FB4FF, 0xFFFFD75A, 0xFF7FE08A};
        for (int k = 0; k < 3; k++) d.icon(DROP + k, -3.2 + 5.4 * k, 5, 2.2, 0.1, c[k]);
        for (int i = 0; i < 3; i++) {
            double y = 2.2 - i * 3.6; int s = Math.floorMod(spread(sp, i), 6), n[] = v.clue.getIntArray("n" + i);
            d.rect(-11.2, y - 1.6, 11.2, y + 1.6, 0.05, 0x28FFFFFF);
            d.icon(SPECIES + s, -8.6, y, 3, 0.1, SPECIES_COLOR[s]);
            for (int k = 0; k < 3; k++) { double x = -4.2 + 5.4 * k; d.text(String.valueOf(spread(n, k)), x - 0.4, y, 0.1, 1.9, WHITE); for (int q = 0; q < 3; q++) d.rect(x + 1 + q * 0.8, y - 0.7, x + 1.6 + q * 0.8, y + 0.7, 0.1, q < spread(n, k) ? c[k] : 0xFF33414F); }
        }
    }
    private static void harvest(Draw d, View v) {
        d.model("harvest");
        int[] sp = v.a("sp"), in = v.a("in");
        for (int i = 0; i < 3 && sp.length == 3 && in.length == 3; i++) {
            double x = -6.2 + 6.2 * i; int s = Math.floorMod(sp[i], 6);
            d.icon(SPECIES + s, x, 20, 4.4, -6.95, in[i] != 0 ? SPECIES_COLOR[s] : alpha(SPECIES_COLOR[s], 0.45));
            if (in[i] != 0) { d.icon(CHECK, x + 1.6, 18, 2.2, -6.9, GREEN); d.push().to(x, 6.4, 0).rz(i * 9 - 9).size(1); d.item("crop", s); d.pop(); }
        }
    }

    // ---- 08

    static void key(Draw d, int k, double x, double y, double s, double z, int c) { d.icon(k == 5 ? RING : k + 1, x, y, s, z, c); }
    static int keyColor(int k) { return k == 5 ? 0xFFFFFFFF : MARK[Math.max(0, Math.min(4, k))]; }
    private static void dials(Draw d, View v) {
        d.model("dials");
        int[] a = v.a("d"), c = v.a("c"); boolean lock = v.i("lock") != 0;
        String[] n = {"task.dontmove.ui.freq", "task.dontmove.ui.phase", "task.dontmove.ui.amp"};
        for (int i = 0; i < 3; i++) {
            double x = -11 + 11 * i;
            d.fit(v.tr(n[i]), x, 27, 2.9, 0.95, 9.6, lock ? GREEN : WHITE);
            d.text(String.valueOf(spread(a, i) + 1), x, 17.6, 2.9, 1.5, lock ? GREEN : AMBER);
            int of = i == 2 ? 5 : 8;
            for (int k = 0; k < of; k++) { double q = Math.toRadians(135 - k * 270.0 / (of - 1) + 90); d.icon(3, x + Math.cos(q) * 3.6, 22.1 + Math.sin(q) * 3.6, 0.6, 2.9, k == spread(a, i) ? WHITE : 0xFF51708C); }
            d.push().to(x, 22.1, 2.8).size(0.76).rz(v.ease("d" + i, 135 - spread(a, i) * 270.0 / (of - 1), 0.35)); d.model("m_dial"); d.pop();
            if (!lock) { d.icon(ARROW, x - 4.6, 18.2, 1.3, 2.95, DIM, -90, 1); d.icon(ARROW, x + 4.6, 18.2, 1.3, 2.95, DIM, 90, 1); }
        }
        for (int k = 0; k < 6; k++) {
            double x = -12.5 + 5 * k;
            d.text(String.valueOf(k + 1), x - 1, 12.3, 4.05, 2.1, lock ? INK : 0xFF66727E); key(d, k, x + 1, 12.3, 1.8, 4.05, lock ? mix(keyColor(k), INK, k == 5 ? 0.8 : 0.25) : 0xFF8C98A4);
        }
        for (int k = 0; k < 4; k++) {
            double x = -4.8 + 3.2 * k; d.rect(x - 1.2, 28.75, x + 1.2, 29.85, 3.02, 0xFF16222F);
            if (k < c.length) key(d, c[k], x, 29.3, 1.1, 3.06, keyColor(c[k]));
        }
        if (v.bad() > 0) d.rect(-6.4, 28.7, 6.4, 29.9, 3.1, alpha(RED, v.bad() * 0.8));
    }
    private static void receiver(Draw d, View v) {
        kiosk(d, v, "receiver");
        if (v.clue != null && v.clue.contains("c")) {
            int[] c = v.clue.getIntArray("c");
            d.fit(v.tr("task.dontmove.ui.code"), 0, 5.1, 0.1, 1.3, 21, GREEN);
            for (int i = 0; i < c.length; i++) { double x = -8.1 + 5.4 * i; d.rect(x - 2.4, -5.4, x + 2.4, 3.9, 0.05, 0x30FFFFFF); d.text(String.valueOf(c[i] + 1), x, 1.7, 0.1, 3.2, WHITE); key(d, c[i], x, -2.9, 3.4, 0.1, keyColor(c[i])); }
        } else if (v.done() || v.i("lock") != 0) idle(d, v, WAVE);
        else {
            for (int i = 0; i < 26; i++) { double x = -10.6 + i * 0.85, h = 0.3 + 2.4 * Math.abs(Math.sin(i * 12.9 + Math.floor(v.time / 3) * 4.1)); d.rect(x - 0.25, 1 - h, x + 0.25, 1 + h, 0.1, alpha(DIM, 0.55)); }
            d.fit(v.tr("task.dontmove.ui.no_signal"), 0, -4.2, 0.1, 1.5, d.half * 2 - 2, AMBER);
        }
        d.pop();
    }
    private static void wave(Draw d, int[] w, double hw, double z, double thick, int c, boolean dash) {
        if (w.length != 3) return;
        double f = 0.16 + w[0] * 0.075, ph = w[1] * Math.PI / 4, a = 1.4 + w[2] * 1.45, px = 0, py = 0;
        for (int i = 0; i <= 120; i++) {
            double x = -hw + 2 * hw * i / 120, y = a * Math.sin(x * f * 2 + ph);
            if (i > 0 && (!dash || i % 5 < 3)) d.bar(px, py, x, y, z, thick, c);
            px = x; py = y;
        }
    }
    private static void waves(Draw d, View v) {
        wall(d, v);
        for (int i = -3; i <= 3; i++) d.rect(-14, i * 3 - 0.04, 14, i * 3 + 0.04, 0.03, 0x305FA8E8);
        for (int i = -6; i <= 6; i++) d.rect(i * 2.2 - 0.04, -10, i * 2.2 + 0.04, 10, 0.03, 0x305FA8E8);
        boolean lock = v.i("lock") != 0;
        int[] now = v.a("d");
        if (v.clue != null && !lock) wave(d, v.clue.getIntArray("t"), 14, 0.1, 0.6, AMBER, true);
        wave(d, now, 14, 0.14, 0.42, lock ? GREEN : CYAN, false);
        if (lock) { d.rect(-6.5, -10, 6.5, -7.6, 0.16, 0xF0103020); d.fit(v.tr("task.dontmove.ui.locked"), 0, -8.8, 0.2, 1.6, 12.2, GREEN); }
        else {
            d.bar(-13.4, 9.2, -11, 9.2, 0.16, 0.42, CYAN); d.text(v.tr("task.dontmove.ui.yours"), -7.6, 9.2, 0.16, 1.2, CYAN);
            for (int k = 0; k < 3; k++) d.bar(-0.2 + k, 9.2, 0.3 + k, 9.2, 0.16, 0.7, AMBER);
            d.fit(v.tr("task.dontmove.ui.wanted"), 8.4, 9.2, 0.16, 1.2, 10.4, AMBER);
        }
        d.pop();
    }

    // ---- 09

    private static void bin(Draw d, View v) {
        d.model("bin");
        int i = Math.floorMod(v.index, 3), jam = v.i("jam");
        d.rect(-7.6, 4.4, 7.6, 14.6, 8.45, mix(BIN_COLOR[i], INK, 0.72));
        d.icon(BIN_ICON[i], 0, 10.6, 6.4, 8.5, BIN_COLOR[i]);
        d.fit(v.tr("task.dontmove.ui.bin." + i), 0, 5.9, 8.5, 1.6, 13, WHITE);
        d.push().to(0, 20.4, 8.4).rx(-(jam == 2 ? 28 + 5 * Math.sin(v.time * 1.4) : 70 * Math.max(v.pulse("got", 12), 0))); d.model("m_flap"); d.pop();
        if (jam == 2) { d.icon(CROSS, 0, 26.2, 4, -3.4, alpha(RED, 0.4 + 0.6 * v.wave(0.5))); d.text(v.tr("task.dontmove.ui.jam"), 0, 18.4, 9.6, 1.7, RED); }
        else d.icon(jam == 1 ? LOCK : v.done() ? CHECK : ARROW, 0, 26.2, 3, -3.4, jam == 1 ? AMBER : v.done() ? GREEN : alpha(BIN_COLOR[i], 0.5 + 0.5 * v.wave(0.12)), jam == 0 && !v.done() ? 180 : 0, 1);
    }
    private static void lever(Draw d, View v) {
        d.model("lever");
        d.push().to(0, 17, -0.6).rx(-32 + 85 * Math.min(1, 1.6 * v.pulse("pull", 18))); d.model("m_lever"); d.pop();
        boolean jam = v.i("jam") != 0, full = v.i("full") != 0, run = v.i("run") != 0;
        int c = v.done() ? GREEN : jam ? RED : full ? GREEN : AMBER;
        if (jam || full) d.icon(v.done() ? CHECK : jam ? CROSS : GEAR, 0, 9.4, 3.2, 6.85, alpha(c, 0.5 + 0.5 * v.wave(0.4)), run ? v.time * 12 : 0, 1);
        else d.text(String.valueOf(v.i("left")), 0, 9.3, 6.85, 3.2, c);
        d.fit(v.tr(v.done() ? "task.dontmove.ui.done" : jam ? "task.dontmove.ui.pull" : full ? "task.dontmove.ui.dispose" : "task.dontmove.ui.to_sort"), 0, 6.2, 6.85, 1.2, 10, c);
        if (run && !v.done()) for (int s = -1; s <= 1; s += 2) d.box(s * 6.4 - 2.2, 25 + 2 * v.wave(1.2), -6.8, s * 6.4 + 2.2, 26 + 2 * v.wave(1.2), -4, 0xFFFFB03A, true);
    }
    private static void intake(Draw d, View v) {
        d.model("intake");
        int k = v.i("k");
        for (int i = 0; i < 9; i++) { double x = -15.5 + (i * 3.6 + (k >= 0 ? 0 : v.time * 0.12)) % 31; d.box(x, 11, -7.2, x + 0.7, 11.12, 7.2, 0xFF3A424E, false); }
        if (k < 0) return;
        float in = 1 - v.pulse("k", 14);
        d.push().to(-12 + 16 * in, 11.2, 0).ry(v.time * 0.8); d.item("refuse", Math.floorMod(k, 9)); d.pop();
        int c = k / 3 % 3;
        if (in > 0.9) { d.push().to(4, 23.5 + 0.4 * v.wave(0.1), 0); d.rect(-3, -2, 3, 2, 0, 0xE0102030); d.frame(-3, -2, 3, 2, 0.02, 0.18, BIN_COLOR[c]); d.icon(BIN_ICON[c], 0, 0, 3.2, 0.05, BIN_COLOR[c]); d.pop(); }
    }

    // ---- 10

    private static void rings(Draw d, View v) {
        d.model("rings");
        int[] a = v.a("a"), t = v.a("t");
        double[] r = {13, 9.7, 6.4};
        int gold = 0xFFFFD36B;
        d.push().to(0, 28.5, -2);
        int all = 0;
        for (int i = 0; i < 3 && a.length == 3 && t.length == 3; i++) {
            float at = v.turn("a" + i, a[i], 0.35);
            int gap = Math.floorMod(a[i] - t[i], 360); boolean ok = Math.min(gap, 360 - gap) <= 4; if (ok) all++;
            int c = ok ? GREEN : gold;
            d.arc(0, 0, 0, r[i] - 0.3, r[i] + 0.3, 0, 360, alpha(c, 0.75));
            for (int k = 0; k < 12; k++) { double q = Math.toRadians(at + k * 30); d.bar(Math.cos(q) * (r[i] - 0.9), Math.sin(q) * (r[i] - 0.9), Math.cos(q) * (r[i] - 0.3), Math.sin(q) * (r[i] - 0.3), 0.02, 0.18, alpha(c, 0.6)); }
            // Fixed gate: two brackets with the ring's number of notches. The planet must sit inside it.
            double g = Math.toRadians(t[i]), gx = Math.cos(g), gy = Math.sin(g);
            d.arc(0, 0, 0.1, r[i] - 1.5, r[i] - 1.1, t[i] - 60 / r[i], t[i] + 60 / r[i], ok ? GREEN : WHITE); d.arc(0, 0, 0.1, r[i] + 1.1, r[i] + 1.5, t[i] - 60 / r[i], t[i] + 60 / r[i], ok ? GREEN : WHITE);
            d.icon(RING, gx * r[i], gy * r[i], 2.6, 0.12, alpha(ok ? GREEN : WHITE, 0.5 + 0.5 * v.wave(0.12)));
            double q = Math.toRadians(at);
            d.push().to(Math.cos(q) * r[i], Math.sin(q) * r[i], 0.5); planet(d, 0.95 + 0.12 * (2 - i), ok ? GREEN : new int[]{0xFFFF8A4C, 0xFF5FB4FF, 0xFFE07FEA}[i], v.time * (3 + i)); d.pop();
            d.text(String.valueOf(i + 1), Math.cos(q) * r[i], Math.sin(q) * r[i], 2.1, 1.3, INK);
        }
        planet(d, 2.2, all == 3 ? GREEN : gold, v.time);
        d.icon(SOFT, 0, 0, 9, -0.6, alpha(all == 3 ? GREEN : gold, 0.35));
        if (v.done()) d.arc(0, 0, 0.3, 14.6, 15.2, v.time * 3, v.time * 3 + 300, GREEN);
        d.pop();
        d.push().to(0, 6, 8).rx(-22.5).to(0, -6, -8);
        for (int i = 0; i < 3; i++) { double x = -9.5 + 9.5 * i; d.icon(ARROW, x - 2.15, 9.4, 2.4, 13.05, INK, -90, 1); d.icon(ARROW, x + 2.15, 9.4, 2.4, 13.05, INK, 90, 1); d.rect(x - 0.9, 6.95, x + 0.9, 8.6, 13.1, INK); d.text(String.valueOf(i + 1), x, 7.8, 13.15, 1.4, gold); }
        d.pop();
    }
    private static void planet(Draw d, double r, int c, double spin) {
        d.push().rx(20).ry(spin); d.box(-r, -r * 0.7, -r * 0.7, r, r * 0.7, r * 0.7, c, true); d.box(-r * 0.7, -r, -r * 0.7, r * 0.7, r, r * 0.7, c, true); d.box(-r * 0.7, -r * 0.7, -r, r * 0.7, r * 0.7, r, c, true); d.pop();
    }

    // ---- 11

    private static void charger(Draw d, View v) {
        d.model("charger");
        int m = v.i("m"), q = v.i("q"); boolean full = q >= 20, hot = v.i("hot") != 0;
        if (m >= 0) { d.push().to(-0.5, 9, 0.4); d.item("cell", (m % 3) * 2 + (full ? 1 : 0)); d.pop(); }
        else { d.frame(-4.2, 10, 3.2, 21, -3.3, 0.25, alpha(CYAN, 0.35 + 0.4 * v.wave(0.12))); d.icon(BOLT, -0.5, 15.5, 5, -3.3, alpha(CYAN, 0.5)); }
        int c = hot ? mix(AMBER, RED, v.wave(0.7)) : full ? GREEN : AMBER;
        for (int i = 0; i < 10; i++) { boolean on = m >= 0 && i * 2 < q; d.rect(5.4, 9.2 + i * 1.8, 7.8, 10.6 + i * 1.8, -2.15, on ? c : m >= 0 && i * 2 < q + 2 && !full ? alpha(AMBER, v.wave(0.4)) : 0xFF26323E); }
        d.icon(hot ? FLAME : full ? CHECK : BOLT, 0, 5.3, 2.8, 6.85, m < 0 ? DIM : c);
        if (m >= 0) d.text(q * 5 + "%", -0.4, 29, 4.05, 1.5, c);
        if (hot) for (int k = 0; k < 3; k++) { double t = (v.time * 0.04 + k / 3.0) % 1; d.icon(SOFT, -2 + k * 1.6, 21 + t * 8, 3 + t * 3, 2, alpha(WHITE, 0.4 * (1 - t))); }
    }
    private static void socket(Draw d, View v) {
        d.model("socket");
        int m = Math.floorMod(v.i("m"), 3); boolean on = v.i("on") != 0;
        if (on) { d.push().to(0, 9, 1); d.item("cell", m * 2 + 1); d.pop(); d.icon(SOFT, 0, 16, 15, 3.8, alpha(MARK[m], 0.2 + 0.15 * v.wave(0.15))); }
        else { d.icon(m + 1, 0, 16.5, 5.4, -1.3, alpha(MARK[m], 0.6 + 0.4 * v.wave(0.1))); d.frame(-4.4, 10, 4.4, 24, -1.3, 0.25, alpha(MARK[m], 0.6)); }
        d.icon(m + 1, -4, 5.4, 2.8, 5.45, MARK[m]); d.icon(on ? CHECK : BOLT, 4, 5.4, 2.6, 5.45, on ? GREEN : v.bad() > 0 ? RED : 0xFF46525F);
    }

    // ---- 12

    private static void pressReader(Draw d, View v) {
        kiosk(d, v, "kiosk_plate");
        if (v.clue != null) {
            int[] t = v.clue.getIntArray("t"), g = v.clue.getIntArray("g"); int occ = v.clue.getInt("occ"), ok = v.clue.getInt("ok");
            for (int i = 0; i < 2; i++) {
                double x = -5.8 + 11.6 * i; boolean good = (ok >> i & 1) != 0, on = (occ >> i & 1) != 0; int c = good ? GREEN : AMBER;
                d.rect(x - 5.4, -6.1, x + 5.4, 6.1, 0.04, 0x24FFFFFF);
                d.fit(v.tr("task.dontmove.ui.gauge") + " " + (i + 1), x - 1, 4.9, 0.1, 1.25, 8, WHITE); d.icon(PERSON, x + 4.4, 4.9, 1.6, 0.1, on ? GREEN : DIM);
                d.text(String.valueOf(spread(t, i)), x - 0.4, 1.7, 0.1, 4, WHITE);
                d.rect(x - 4.8, -2.4, x + 4.8, -1.2, 0.08, 0xFF26323E);
                double n = x - 4.8 + spread(g, i) * 0.096, w = x - 4.8 + spread(t, i) * 0.096;
                d.rect(x - 4.8, -2.4, n, -1.2, 0.1, c); d.rect(w - 0.2, -2.9, w + 0.2, -0.7, 0.14, WHITE);
                d.fit(v.tr("task.dontmove.ui.now") + " " + spread(g, i), x - 1.3, -4.4, 0.1, 1.5, 7, c);
                d.icon(good ? CHECK : ARROW, x + 3.8, -4.4, 1.8, 0.1, c, good ? 0 : spread(g, i) < spread(t, i) ? 0 : 180, 1);
            }
        } else if (v.done()) complete(d, 0, 0, 7);
        else { for (int i = 0; i < 3; i++) d.icon(PERSON, -4.6 + 4.6 * i, 1.6, 3.6, 0.1, alpha(i == 0 ? CYAN : DIM, 0.6 + 0.4 * v.wave(0.1))); d.fit(v.tr("task.dontmove.ui.hand"), 0, -3.4, 0.1, 1.3, d.half * 2 - 2, WHITE); }
        d.pop();
        d.icon(HAND, 0, 11.4, 4.2, 4.9, v.i("occ") != 0 ? GREEN : alpha(CYAN, 0.45 + 0.5 * v.wave(0.12)));
        pips(d, 0, 8.7, 4.9, v.done() ? 6 : v.i("hold"), 6, 1.4, GREEN);
    }
    private static void pressGauge(Draw d, View v) {
        d.model("press_gauge");
        float g = v.ease("g", v.i("g") / 10.0, 0.4);
        ticks(d, 0, 26.6, 2.45, 8.8, true);
        needle(d, 0, 26.6, 2.6, 6.6, g, v.done() ? GREEN : 0xFFFF6A5A);
        d.rect(-2.4, 19.6, 2.4, 22.2, 2.6, 0xFF050B14); d.text(String.valueOf(Math.round(g)), 0, 20.9, 2.7, 2, WHITE);
        d.push().to(0, 10, 3.2).rz(-v.ease("s", v.i("s") * 7, 0.3)); d.model("m_wheel"); d.pop();
        d.text(v.tr("task.dontmove.ui.gauge") + " " + (v.index + 1), 2, 4.2, 5.65, 1.6, 0xFF14202E); person(d, v, -7, 4.3, 5.65, 2.2);
        pips(d, 0, 18.7, 2.7, v.done() ? 6 : v.i("hold"), 6, 1.1, GREEN);
        if (v.i("occ") != 0) d.icon(PERSON, -7, 4.3, 2.2, 5.7, 0xFF0E8F4A);
    }

    // ---- 13

    private static double partHeight(int v) { return switch (v) { case 0, 4 -> 1.4; case 1, 5 -> 1.9; case 2 -> 5.8; case 6 -> 10.3; default -> 1.4; }; }
    private static void bench(Draw d, View v) {
        d.model("bench");
        for (int i = 0; i < 8; i++) { d.push().to(-12 + 8 * (i % 4), i < 4 ? 17 : 23.6, -5.6).rx(i % 4 == 2 ? 0 : 38).size(i == 6 ? 0.42 : 0.5); d.item("part", i); d.pop(); }
        int[] s = v.a("s");
        d.push().to(0, 14, 4.5).size(0.72);
        for (int i = 0; i < s.length; i++) { double drop = i == s.length - 1 ? v.pulseLen("s", 7) * 5 : 0; d.push().to(0, drop, 0); d.item("part", s[i] & 7); d.pop(); d.to(0, partHeight(s[i] & 7) * 0.92, 0); }
        d.pop();
        if (s.length == 0) { d.push().to(0, 14.1, 4.5).rx(-90); d.arc(0, 0, 0, 3.2, 3.7, 0, 360, alpha(AMBER, 0.4 + 0.4 * v.wave(0.1))); d.pop(); }
        d.push().to(-12, 14.65, 6).rx(-90); d.icon(ARROW, 0, 0.7, 3, 0, INK, -90, 1); d.text(v.tr("task.dontmove.ui.undo"), 0, -2, 0, 1.3, INK); d.pop();
        float t = v.pulse("drive", 18);
        d.push().to(12, 13.9 + (t > 0 ? Math.sin(t * 20) * 0.4 : 0), 6).ry(t * 900); d.model("m_driver"); d.pop();
        for (int i = 0; i < 4; i++) d.rect(-3.6 + i * 1.9, 11.5, -2.2 + i * 1.9, 12.5, 10.65, v.done() ? GREEN : i < s.length ? AMBER : 0xFF5A4632);
        if (v.done()) { d.icon(CHECK, 0, 25 + v.wave(0.1), 5, 5, GREEN); }
        else if (v.bad() > 0) d.icon(CROSS, 0, 23, 5, 5, alpha(RED, v.bad()));
    }
    private static void blueprint(Draw d, View v) {
        wall(d, v);
        d.rect(-14.2, -10.2, 14.2, 10.2, 0.03, 0xFF123A7A);
        for (int i = -6; i <= 6; i++) { d.rect(i * 2.2 - 0.04, -10, i * 2.2 + 0.04, 10, 0.05, 0x40BFE0FF); if (i > -5 && i < 5) d.rect(-14, i * 2.2 - 0.04, 14, i * 2.2 + 0.04, 0.05, 0x40BFE0FF); }
        if (v.clue == null) { idle(d, v, GEAR); d.pop(); return; }
        int[] s = v.clue.getIntArray("v");
        for (int k = 0; k < 9; k++) d.bar(-7, -8.6 + k * 1.9, -7, -7.6 + k * 1.9, 0.1, 0.16, WHITE);
        for (int i = 0; i < s.length; i++) {
            double y = -7.6 + i * 4.9; int q = s[i] & 7;
            d.push().to(-7, y, 2.6).rx(24).size(q == 6 ? 0.36 : q == 2 ? 0.5 : 0.62); d.item("part", q); d.pop();
            d.bar(-2.6, y + 1, 0.2, y + 1, 0.12, 0.16, WHITE);
            d.icon(3, 1.6, y + 1, 2.4, 0.12, WHITE); d.text(String.valueOf(i + 1), 1.6, y + 1, 0.16, 1.6, 0xFF123A7A);
            String[] w = v.tr("item.dontmove.task_part." + q).split(" ", 2);
            d.fit(w[0], 8.5, y + 1.9, 0.12, 1.4, 10.4, 0xFFFFE08A); if (w.length > 1) d.fit(w[1], 8.5, y + 0.1, 0.12, 1.4, 10.4, WHITE);
        }
        d.pop();
    }

    // ---- 14

    private static void patch(Draw d, View v) {
        int left = v.i("d"), k = Math.floorMod(v.i("k"), 3);
        float a = v.ease("d", left / 6.0, 0.3);
        if (a < 0.02) { float p = v.pulse("d", 24); if (p > 0) for (int i = 0; i < 5; i++) d.icon(5, Math.sin(i * 2.4) * 6, 2 + (1 - p) * 9 + i, 2.2 * p, Math.cos(i * 2.4) * 6, alpha(CYAN, p)); return; }
        int[] base = {0xFF241A3C, 0xFFE0752E, 0xFFB9B4A6}, rim = {0xFFB06CFF, 0xFFFFC95C, 0xFFEAF7FF};
        d.push().to(0, 0.35, 0).rx(-90);
        d.icon(SOFT, 0, 0, 26, 0, alpha(rim[k], 0.32 + 0.2 * v.wave(0.1)));
        d.icon(SPLAT + k, 0, 0, 19 * (0.75 + 0.25 * a), 0.1, alpha(base[k], 0.35 + 0.65 * a));
        if (k == 0) { d.icon(SPLAT, 0.6, 0.6, 13 * a, 0.14, alpha(0xFF6A4BD0, 0.45)); d.icon(SPLAT, -1, 1.4, 7 * a, 0.17, alpha(0xFF3AD0C8, 0.4)); }
        if (k == 1) d.icon(SPLAT + 1, 1, -1, 12, 0.14, alpha(0xFF8FD35A, 0.8 * a), 70, 1);
        d.arc(0, 0, 0.2, 10.2, 10.8, 0, 360, alpha(rim[k], 0.35)); d.arc(0, 0, 0.24, 10, 11, 90 - 360 * (1 - a), 90, a < 0.99 ? GREEN : 0);
        d.pop();
    }

    // ---- 15

    private static void filter(Draw d, View v) {
        d.model("filter");
        int st = v.i("st");
        if (st != 1) { d.push().to(0, 8, 0); d.item("filter", st == 0 ? 1 : 0); d.pop(); }
        else { d.frame(-3.6, 8.4, 3.6, 20, -4.9, 0.25, alpha(CYAN, 0.4 + 0.5 * v.wave(0.12))); d.icon(ARROW, 0, 14, 4, -4.9, alpha(CYAN, 0.6), 180, 1); }
        for (int i = 0; i < 7; i++) { double t = (v.time * (st == 2 ? 0.03 : 0.008) + i * 0.37) % 1; d.icon(RING, Math.sin(i * 5) * 3.4, 7 + t * 17, 0.7 + (i % 3) * 0.3, 4.6, alpha(st == 0 ? 0xFF8A8F4A : 0xFFBFEFFF, st == 1 ? 0 : 0.7)); }
        d.icon(st == 2 ? CHECK : st == 0 ? CROSS : ARROW, 0, 26, 1.9, 4.05, st == 2 ? GREEN : st == 0 ? RED : AMBER, st == 1 ? 180 : 0, 1);
        d.push().to(11.2, 9, 1.6); d.item("filter", 0); d.pop();
        d.text(v.tr("task.dontmove.ui.clean"), 11.2, 7.3, 6.05, 1.4, 0xFF14506E); d.icon(ARROW, -11.2, 11.2, 3, 6.45, INK, 180, 1); d.text(v.tr("task.dontmove.ui.used"), -11.2, 8.4, 6.45, 1.4, INK);
    }
    private static void temperature(Draw d, View v) {
        d.model("temperature");
        float t = v.ease("t", v.i("t") / 10.0, 0.3);
        double b = 17, s = 0.4;
        d.box(-2.4, 16, -0.4, -0.6, 29.4, 0.6, 0xFFDCEBF2, false); d.box(-2.2, 16.2, 0, -0.8, b + (t - 10) * s, 0.75, 0xFFF0424E, true); d.icon(3, -1.5, 16.6, 3, 0.85, 0xFFF0424E);
        for (int i = 10; i <= 35; i += 5) { double y = b + (i - 10) * s; d.rect(0, y - 0.1, 1.2, y + 0.1, -0.3, WHITE); d.text(String.valueOf(i), 2.7, y, -0.3, 1.2, WHITE); }
        double y = b + (v.i("s") - 10) * s;
        d.icon(ARROW, -4, y, 1.8, -0.3, AMBER, 90, 1);
        d.text(Math.round(t) + "\u00b0", 4, 29.6, -0.3, 1.6, v.done() ? GREEN : WHITE); d.text(v.i("s") + "\u00b0", -4, 29.6, -0.3, 1.4, AMBER);
        d.text("-", -5, 8.4, 5.05, 5, WHITE); d.text("+", 5, 8.3, 5.05, 5, WHITE);
    }
    private static void feeder(Draw d, View v) {
        d.model("feeder");
        int sp = Math.floorMod(v.i("sp"), 3); int[] fed = v.a("fed"), tint = {0xFF7FE8FF, 0xFFFFC04D, 0xFFFFA3D0};
        int total = 0; for (int q : fed) total += q;
        for (int i = 0; i < 4; i++) {
            double t = v.time * (0.018 + i * 0.004) + i * 1.9, x = Math.sin(t) * (11 - i), y = 9 + i * 2.5 + Math.sin(t * 2.3) * 0.8, z = -4 + i * 2.4;
            boolean right = Math.cos(t) > 0;
            d.push().to(x, y, z); if (right) d.ry(180);
            d.ry(Math.sin(v.time * 0.5 + i) * 12); d.icon(FISH + sp, 0, 0, 4.2 - i * 0.3, 0, tint[sp]); d.push().ry(180); mirrored(d, FISH + sp, 4.2 - i * 0.3, tint[sp]); d.pop(); d.pop();
        }
        for (int i = 0; i < 8; i++) { double t = (v.time * 0.012 + i * 0.29) % 1; d.icon(RING, -13 + (i % 3) * 0.8, 6 + t * 13, 0.6, 2 + i % 3, alpha(WHITE, 0.6)); }
        int n = 0;
        for (int f = 0; f < 3; f++) for (int k = 0; k < spread(fed, f); k++, n++) { double q = n * 2.4; d.icon(FEED + f, -10.4 + 10.4 * f + Math.sin(q) * 3, 18.4 - 1.2 * (1 - v.pulse("n", 12)) + 0.3 * Math.sin(v.time * 0.1 + n), 2, 4 + (n % 3), FEED_COLOR[f]); }
        for (int i = 0; i < 3; i++) {
            double x = -10.4 + 10.4 * i;
            d.box(x - 2.8, 23.2, -3.2, x + 2.8, 28.6, 3.2, mix(FEED_COLOR[i], INK, 0.25), false);
            d.rect(x - 2.4, 24, x + 2.4, 28.6, 4.1, 0xF0F4F8FA); d.icon(FEED + i, x, 26.4, 4, 4.15, mix(FEED_COLOR[i], INK, 0.3));
            d.text("x" + spread(fed, i), x, 29.9, 4.2, 1.7, spread(fed, i) > 0 ? WHITE : DIM);
            d.push().to(x, 23, 0); d.glass("hopper_glass"); d.pop();
        }
        d.fit(v.tr("task.dontmove.ui.skim"), 0, 2.2, 9.65, 1.5, 26, total > 0 ? WHITE : 0xFFBFE0FF);
        if (v.done()) d.icon(CHECK, 0, 13, 7, 7, GREEN);
        d.box(-15, 5.8, -7, 15, 18.8, 7, 0x2A5FC8FF, true);
        d.glass("feeder_glass");
    }
    private static void mirrored(Draw d, int icon, double size, int c) { d.icon(icon, 0, 0, size, 0.02, c, 0, 1); }
    private static void careCard(Draw d, View v) {
        int[] c = v.clue.getIntArray("v");
        if (c.length != 5) return;
        int sp = Math.floorMod(c[0], 3), f = Math.floorMod(c[3], 3), tint = new int[]{0xFF7FE8FF, 0xFFFFC04D, 0xFFFFA3D0}[sp];
        d.icon(FISH + sp, -7.6, 2, 6.4, 0.1, tint); d.fit(v.tr("task.dontmove.fish." + sp), 3.5, 4.7, 0.1, 1.4, 13.6, tint);
        d.fit(c[1] + "\u00b0 - " + c[2] + "\u00b0", 3.5, 1.6, 0.1, 2.3, 13.6, WHITE);
        d.rect(-11.2, -5.9, 11.2, -1, 0.05, 0x28FFFFFF);
        for (int i = 0; i < c[4]; i++) d.icon(FEED + f, -8.6 + i * 3.4, -3.4, 3, 0.1, FEED_COLOR[f]);
        d.fit(c[4] + " x " + v.tr("task.dontmove.feed." + f), 5.6, -3.4, 0.1, 1.5, 10, WHITE);
    }

    // ---- 16

    /** Sequence symbols: 0 up, 1 left, 2 down, 3 right, as clockwise turns of an upward arrow. */
    static final int[] TURN = {0, -90, 180, 90};
    private static void pad(Draw d, View v) {
        d.model("cal_pad");
        boolean on = v.i("occ") != 0; float bad = v.bad(), hit = v.pulse("n", 7); int k = v.i("k") & 3;
        double[][] at = {{0, 1}, {-1, 0}, {0, -1}, {1, 0}};
        d.push().to(0, 3.08, 0).rx(-90);
        for (int i = 0; i < 4; i++) {
            int c = v.done() ? GREEN : bad > 0 ? mix(WHITE, RED, bad * 2) : i == k && hit > 0 && on ? mix(WHITE, CYAN, hit * 1.5) : WHITE;
            double x = at[i][0] * 12.6, y = at[i][1] * 12.6;
            d.icon(SOFT, x, y, 17, 0, alpha(c, on ? 0.45 : 0.22)); d.icon(ARROW, x, y, 10.5 + (i == k && on ? hit : 0), 0.06, alpha(c, on ? 1 : 0.72 + 0.2 * v.wave(0.08)), TURN[i], 1);
        }
        d.arc(0, 0, 0.05, 4.4, 5, 0, 360, alpha(on ? GREEN : CYAN, 0.8)); if (!on) d.icon(FEET, 0, 0, 5.4, 0.06, alpha(CYAN, 0.5 + 0.4 * v.wave(0.12)));
        d.pop();
    }
    private static void monitor(Draw d, View v) {
        d.push().size(1.6); // as wide as the divider panel behind it
        d.model("cal_monitor");
        double hw = 17.6, hh = 8.6;
        d.push().to(0, 21.5, 2.1);
        d.screen(hw, hh);
        d.rect(-hw, -hh, hw, hh, 0, 0xFF06131F);
        d.frame(-hw + 0.8, -hh + 0.8, hw - 0.8, hh - 0.8, 0.02, 0.2, alpha(CYAN, 0.55));
        for (int s = -1; s <= 1; s += 2) d.rect(s * 9 - 3, hh - 1.6, s * 9 + 3, hh - 1.2, 0.03, alpha(CYAN, 0.8));
        if (v.clue == null) {
            if (v.done()) complete(d, 0, 0, 10);
            else { d.icon(FEET, 0, 1.6, 6, 0.1, alpha(CYAN, 0.45 + 0.4 * v.wave(0.1))); d.fit(v.tr("task.dontmove.ui.reader"), 0, -4.4, 0.1, 1.7, 32, alpha(WHITE, 0.75)); }
            d.pop().pop(); return;
        }
        int[] s = v.clue.getIntArray("s"); int now = v.done() ? s.length : v.clue.getInt("i"); boolean spoiled = v.clue.getInt("x") != 0;
        int rows = s.length > 5 ? 2 : 1, per = (s.length + rows - 1) / rows;
        double size = Math.min(5.8, 32.0 / per - 0.5), step = size + (per > 5 ? 0.5 : 2);
        for (int i = 0; i < s.length; i++) {
            int row = i / per, in = Math.min(per, s.length - row * per);
            double x = (i % per - (in - 1) / 2.0) * step, y = rows == 1 ? 0.6 : 4 - row * 6.2;
            int t = TURN[s[i] & 3];
            float fill = v.ease("f" + i, i < now ? 1 : 0, 0.3);
            if (spoiled) { d.icon(OUTLINE, x, y, size, 0.1, RED, t, 1); d.icon(ARROW, x, y, size, 0.08, alpha(RED, 0.4), t, 1); continue; }
            if (fill > 0.02) d.icon(ARROW, x, y, size, 0.08, GREEN, t, Math.min(0.999, fill));
            if (i == now) { double p = v.wave(0.35); d.icon(SOFT, x, y, size * 1.7, 0.06, alpha(CYAN, 0.2 + 0.3 * p)); d.icon(OUTLINE, x, y, size * (1 + 0.08 * p), 0.12, mix(CYAN, WHITE, p * 0.4), t, 1); }
            else d.icon(OUTLINE, x, y, size, 0.1, i < now ? GREEN : alpha(WHITE, 0.4), t, 1);
        }
        if (now >= s.length) d.rect(-hw + 1, -hh + 1, hw - 1, hh - 1, 0.04, alpha(GREEN, 0.22 + 0.1 * v.wave(0.3)));
        if (spoiled) d.icon(CROSS, 0, -6.5, 2, 0.14, RED); else d.text(Math.min(now, s.length) + " / " + s.length, 0, -6.7, 0.1, 1.2, DIM);
        d.pop().pop();
    }
}

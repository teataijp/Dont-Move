package com.dontmove.task;

import com.dontmove.task.client.*;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.nbt.CompoundTag;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.PrintWriter;
import java.nio.file.*;
import java.util.*;

/**
 * Runs the real workstation painters without a game. main writes what they draw for tools/assets/task_preview.py;
 * ScreenFitTest measures the lettering with the vanilla font's widths.
 */
public final class TaskScreens {
    static PrintWriter out;
    static JsonObject lang;

    /** Advance widths of the vanilla font; everything not listed is six. */
    static int pixels(String s) {
        int w = 0;
        for (char c : s.toCharArray()) w += switch (c) { case '!', '\'', ',', '.', ':', ';', 'i', '|' -> 2; case '`', 'l' -> 3; case ' ', '"', '(', ')', '*', 'I', '[', ']', 't', '{', '}' -> 4; case '<', '>', 'f', 'k', '\u00b0' -> 5; case '@', '~' -> 7; default -> 6; };
        return w;
    }

    static final class Capture extends Draw {
        @Override protected int pixels(String s) { return TaskScreens.pixels(s); }
        /** Lettering and pictures as centre, half width, half height in their own plane. */
        record Mark(String what, Matrix4f at, float x, float y, float hw, float hh) {}
        final List<Mark> texts = new ArrayList<>(), icons = new ArrayList<>(), screens = new ArrayList<>();
        @Override protected void screen(double hw, double hh) { super.screen(hw, hh); screens.add(new Mark("screen", new Matrix4f(p.last().pose()), 0, 0, (float) hw, (float) hh)); }
        private String m() { Matrix4f q = p.last().pose(); float[] f = new float[16]; q.get(f); StringBuilder b = new StringBuilder(); for (float x : f) b.append(' ').append(x); return b.toString(); }
        @Override protected void quad(float[] v, int argb, boolean glow) {
            int cell = (int) Math.floor((v[3] + v[13]) * 4) + 8 * (int) Math.floor((v[4] + v[14]) * 4);
            if (cell != 0 && cell != 29 && cell < 62 && argb >>> 24 > 60) {
                float x = (v[0] + v[10]) / 2, y = (v[1] + v[11]) / 2;
                Matrix4f at = new Matrix4f(p.last().pose()).translate(0, 0, v[2]);
                icons.add(new Mark("icon " + cell, at, x, y, Math.max(Math.abs(v[0] - x), Math.abs(v[5] - x)) * .86f, Math.max(Math.abs(v[1] - y), Math.abs(v[6] - y)) * .86f));
            }
            StringBuilder b = new StringBuilder("Q ").append(glow ? 1 : 0).append(' ').append(Integer.toUnsignedString(argb));
            for (int i = 0; i < 4; i++) { Vector3f a = p.last().pose().transformPosition(new Vector3f(v[i * 5], v[i * 5 + 1], v[i * 5 + 2])); b.append(' ').append(a.x).append(' ').append(a.y).append(' ').append(a.z).append(' ').append(v[i * 5 + 3]).append(' ').append(v[i * 5 + 4]); }
            out.println(b);
        }
        @Override public void model(String n) { out.println("M " + n + m()); }
        @Override public void glass(String n) { out.println("G " + n + m()); }
        @Override public void item(String id, int v) { out.println("I task_" + id + "_" + v + m()); }
        @Override protected void line(String s, float size, int argb) { if (argb >>> 24 >= 8) texts.add(new Mark(s, new Matrix4f(p.last().pose()), 0, 0, (TaskScreens.pixels(s) - 1) * size / 14, size / 2)); out.println("T " + size + " " + Integer.toUnsignedString(argb) + m() + " " + s); }
    }

    static CompoundTag tag(Object... kv) {
        CompoundTag t = new CompoundTag();
        for (int i = 0; i < kv.length; i += 2) { String k = (String) kv[i]; Object v = kv[i + 1]; if (v instanceof Integer n) t.putInt(k, n); else if (v instanceof int[] a) t.putIntArray(k, a); else t.putString(k, (String) v); }
        return t;
    }
    static int[] a(int... v) { return v; }

    static java.util.function.BiConsumer<String, Capture> watch = (n, d) -> {};

    static void shot(String name, Kind k, int index, int color, CompoundTag s, CompoundTag clue) {
        View v = new View() {
            @Override public String tr(String key) { return lang.has(key) ? lang.get(key).getAsString() : key; }
            @Override public Vector3f hand(int e) { return new Vector3f(8, 18, 26); }
        };
        v.kind = k; v.index = index; v.color = color; v.s = s; v.clue = clue;
        Draw d = new Capture();
        PrintWriter keep = out; out = new PrintWriter(java.io.Writer.nullWriter());
        // Let the smoothing settle first.
        for (int i = 0; i < 40; i++) { v.begin(100 + i); Painter.paint(d, v); }
        out = keep;
        v.begin(141);
        Capture last = new Capture();
        d = last;
        out.println("S " + name + " " + k.w + " " + k.h + " " + k.d + " " + color);
        for (var b : k.parts) out.println("P " + b.minX * 16 + " " + b.minY * 16 + " " + b.minZ * 16 + " " + b.maxX * 16 + " " + b.maxY * 16 + " " + b.maxZ * 16);
        Painter.paint(d, v);
        if (!d.p.clear()) throw new IllegalStateException(name + " leaves the pose stack unbalanced");
        watch.accept(name, last);
    }

    public static void main(String[] args) throws Exception {
        out = new PrintWriter(Files.newBufferedWriter(Path.of(args[0])));
        all();
        out.close();
    }

    static void all() throws Exception {
        lang = JsonParser.parseString(Files.readString(Path.of("src/main/lang/task.json"))).getAsJsonObject();
        int LAB = 0xA855F7, REACT = 0xFF294C, ENG = 0xFF791F, CAF = 0xFFAA62, CARGO = 0xFFD21C, MED = 0x63FFD1, HYD = 0x35E878, COM = 0x176BFF, WASTE = 0xAEFF32, CMD = 0xFFD36B, LIFE = 0x00C9BC, LOU = 0x6754FF;
        shot("01 dispenser", Kind.DISPENSER, 0, LAB, tag("v", a(3, 2, 4, 1)), null);
        shot("01 analyzer ok", Kind.ANALYZER, 0, LAB, tag("in", 1, "res", 1), null);
        shot("01 delivery", Kind.DELIVERY, 0, LAB, tag("in", 1, "done", 1), null);
        shot("01 terminal", Kind.CHEM_TERMINAL, 0, LAB, tag(), tag("v", a(3, 0, 4, 1)));
        shot("01 terminal idle", Kind.CHEM_TERMINAL, 0, LAB, tag(), null);
        shot("02 valve", Kind.VALVE, 1, REACT, tag("g", 620, "band", 580, "tol", 50, "a", 1, "occ", 5, "hold", 2), null);
        shot("02 rack", Kind.CARTRIDGE_RACK, 0, REACT, tag(), null);
        shot("02 core", Kind.CORE, 0, REACT, tag("m", a(2, 0, 1), "f", a(1, 0, 1), "hold", 3), null);
        shot("03 panel", Kind.POWER_PANEL, 0, ENG, tag("mark", a(3, 0, 4, 1, 2), "at", a(1, 3, -1, -2, 2), "who", a(0, 0, 0, 9, 0), "reach", a(1, 2, 3, 3, 2)), null);
        shot("03 terminal", Kind.POWER_TERMINAL, 0, ENG, tag("at", a(1, 3, 4, 0, 2)), tag("t", a(1, 3, 4, 0, 2), "r", a(1, 2, 3, 3, 2)));
        shot("04 stove", Kind.STOVE, 0, CAF, tag("p0", 0, "c0", 24, "p1", 1, "c1", 5, "w", 120), null);
        shot("04 prep", Kind.PREP, 0, CAF, tag("s", a(0, 1, 4, 3, 2, 0)), null);
        shot("04 serve", Kind.SERVE, 0, CAF, tag("done", 1), null);
        shot("04 order", Kind.ORDER, 0, CAF, tag(), tag("v", a(0, 1, 4, 3, 0)));
        shot("05 manifest", Kind.MANIFEST, 0, CARGO, tag(), tag("s0", "K-4?7", "v0", 1, "s1", "?-?18", "v1", 6, "s2", "B-90?", "v2", 15));
        shot("05 pad", Kind.CARGO_PAD, 1, CARGO, tag("p", -1), null);
        shot("05 pad filled", Kind.CARGO_PAD, 2, CARGO, tag("p", 6), null);
        shot("05 parcels", Kind.PARCELS, 0, CARGO, tag("s0", "K-417", "v0", 1, "s1", "R-818", "v1", 6, "s2", "B-902", "v2", 15, "s3", "A-113", "v3", 8, "s4", "T-555", "v4", 0, "s5", "Y-240", "v5", 11, "out", 16), null);
        shot("06 centrifuge", Kind.CENTRIFUGE, 0, MED, tag("s", a(3, 5, 3, 0)), null);
        shot("06 microscope", Kind.MICROSCOPE, 0, MED, tag("sep", 1, "view", 1), tag("s", a(4, 13, 8, 0), "ref", 13));
        shot("06 samples", Kind.SAMPLES, 0, MED, tag("w", a(3, 1, 5, 3, 6, 5), "out", 4), null);
        shot("07 tray ripe", Kind.TRAY, 0, HYD, tag("sp", 0, "l", a(2, 3, 1), "g", 18, "ok", 1), null);
        shot("07 tray wilting", Kind.TRAY, 1, HYD, tag("sp", 4, "l", a(0, 1, 3), "g", 8, "ok", 0), null);
        shot("07 cards", Kind.CARDS, 0, HYD, tag(), tag("sp", a(0, 4, 3), "n0", a(2, 3, 1), "n1", a(1, 0, 3), "n2", a(3, 1, 0)));
        shot("07 harvest", Kind.HARVEST, 0, HYD, tag("sp", a(0, 4, 3), "in", a(1, 0, 1)), null);
        shot("08 dials", Kind.DIALS, 0, COM, tag("d", a(3, 6, 2), "lock", 1, "c", a(0, 5)), null);
        shot("08 receiver", Kind.RECEIVER, 0, COM, tag("lock", 1), tag("c", a(0, 5, 3, 1)));
        shot("08 receiver idle", Kind.RECEIVER, 0, COM, tag(), null);
        shot("08 screen", Kind.WAVE_SCREEN, 0, COM, tag("d", a(3, 6, 2)), tag("t", a(5, 1, 4)));
        shot("09 bin organic", Kind.BIN, 0, WASTE, tag(), null);
        shot("09 bin hazard jam", Kind.BIN, 2, WASTE, tag("jam", 2), null);
        shot("09 lever", Kind.LEVER, 0, WASTE, tag("left", 3), null);
        shot("09 intake", Kind.INTAKE, 0, WASTE, tag("k", 6), null);
        shot("10 rings", Kind.RINGS, 0, CMD, tag("a", a(30, 200, 90), "t", a(30, 120, 270)), null);
        shot("11 charger", Kind.CHARGER, 0, LIFE, tag("m", 1, "q", 13), null);
        shot("11 cell rack", Kind.CELL_RACK, 0, LIFE, tag(), null);
        shot("11 socket", Kind.CELL_SOCKET, 0, LIFE, tag("m", 2), null);
        shot("11 socket on", Kind.CELL_SOCKET, 0, LIFE, tag("m", 0, "on", 1), null);
        shot("12 reader", Kind.PRESS_READER, 0, LIFE, tag("occ", 3, "hold", 2), tag("t", a(64, 28), "g", a(64, 72), "occ", 3, "ok", 1));
        shot("12 reader idle", Kind.PRESS_READER, 0, LIFE, tag(), null);
        shot("12 gauge", Kind.PRESS_GAUGE, 0, LIFE, tag("g", 640, "s", 64, "occ", 2, "hold", 3), null);
        shot("13 bench", Kind.BENCH, 0, ENG, tag("s", a(0, 5, 2)), null);
        shot("13 blueprint", Kind.BLUEPRINT, 0, ENG, tag(), tag("v", a(4, 2, 5, 3)));
        shot("14 stand", Kind.TOOL_STAND, 0, CAF, tag(), null);
        shot("14 oil", Kind.PATCH, 0, CAF, tag("k", 0, "d", 6), null);
        shot("14 food", Kind.PATCH, 0, CAF, tag("k", 1, "d", 4), null);
        shot("14 dust", Kind.PATCH, 0, CAF, tag("k", 2, "d", 6), null);
        shot("15 filter", Kind.FILTER, 0, LOU, tag("st", 0), null);
        shot("15 temperature", Kind.TEMPERATURE, 0, LOU, tag("t", 231, "s", 26), null);
        shot("15 feeder", Kind.FEEDER, 0, LOU, tag("sp", 2, "fed", a(1, 0, 2)), null);
        shot("15 card", Kind.AQUA_CARD, 0, LOU, tag(), tag("v", a(2, 21, 25, 2, 3)));
        shot("16 pad", Kind.CAL_PAD, 0, COM, tag(), null);
        shot("16 monitor", Kind.CAL_MONITOR, 0, COM, tag("live", 1), tag("s", a(1, 0, 2, 3, 3, 0, 1, 2), "i", 3));
        shot("16 monitor idle", Kind.CAL_MONITOR, 0, COM, tag(), null);
        shot("16 reader", Kind.CAL_READER, 0, COM, tag(), null);
        // Longest contents each display can get.
        shot("long analyzer", Kind.ANALYZER, 0, LAB, tag(), null);
        shot("long analyzer wrong", Kind.ANALYZER, 0, LAB, tag("in", 1, "res", 2), null);
        shot("long analyzer scan", Kind.ANALYZER, 0, LAB, tag("in", 1), null);
        shot("long dispenser", Kind.DISPENSER, 0, LAB, tag("v", a(5, 5, 5, 5)), null);
        shot("long formula", Kind.CHEM_TERMINAL, 0, LAB, tag(), tag("v", a(5, 5, 4, 4)));
        shot("long order", Kind.ORDER, 0, CAF, tag(), tag("v", a(0, 1, 2, 5, 3, 1, 0)));
        shot("long order idle", Kind.ORDER, 0, CAF, tag(), null);
        shot("long manifest", Kind.MANIFEST, 0, CARGO, tag(), tag("s0", "?-888", "v0", 1, "s1", "N-8?8", "v1", 6, "s2", "V-?88", "v2", 15));
        for (int k = 0; k < 3; k++) shot("long centrifuge " + k, Kind.CENTRIFUGE, 0, MED, k == 0 ? tag("s", a(6, 6, 6, 6), "spin", 2) : k == 1 ? tag("s", a(6, 6, 6, 6), "sep", 1) : tag("s", a(0, 0, 0, 0)), null);
        shot("long microscope locked", Kind.MICROSCOPE, 0, MED, tag(), null);
        shot("long microscope idle", Kind.MICROSCOPE, 0, MED, tag("sep", 1), null);
        shot("long dials", Kind.DIALS, 0, COM, tag("d", a(7, 7, 4), "c", new int[0]), null);
        shot("long waves locked", Kind.WAVE_SCREEN, 0, COM, tag("d", a(3, 6, 2), "lock", 1), null);
        shot("long bin metal", Kind.BIN, 1, WASTE, tag("jam", 1), null);
        for (int k = 0; k < 3; k++) shot("long lever " + k, Kind.LEVER, 0, WASTE, k == 0 ? tag("jam", 1) : k == 1 ? tag("full", 1) : tag("done", 1), null);
        shot("long charger", Kind.CHARGER, 0, LIFE, tag("m", 1, "q", 20, "hot", 1), null);
        shot("long reader", Kind.PRESS_READER, 0, LIFE, tag("occ", 3), tag("t", a(80, 80), "g", a(100, 100), "occ", 0, "ok", 0));
        shot("long gauge", Kind.PRESS_GAUGE, 1, LIFE, tag("g", 1000, "s", 100, "hold", 6), null);
        for (int k = 0; k < 2; k++) shot("long blueprint " + k, Kind.BLUEPRINT, 0, ENG, tag(), tag("v", k == 0 ? a(0, 1, 2, 3) : a(4, 5, 6, 7)));
        shot("long filter", Kind.FILTER, 0, LOU, tag("st", 1), null);
        shot("long temperature", Kind.TEMPERATURE, 0, LOU, tag("t", 360, "s", 36), null);
        for (int k = 0; k < 3; k++) shot("long card " + k, Kind.AQUA_CARD, 0, LOU, tag(), tag("v", a(k, 26, 30, k, 3)));
        shot("long monitor", Kind.CAL_MONITOR, 0, COM, tag("live", 1), tag("s", a(1, 0, 2, 3, 3, 0, 1, 2, 1, 0, 2, 3, 3, 0, 1, 2), "i", 12));
        shot("long monitor wrong", Kind.CAL_MONITOR, 0, COM, tag("live", 1), tag("s", a(1, 0, 2, 3), "i", 2, "x", 1));
    }
}

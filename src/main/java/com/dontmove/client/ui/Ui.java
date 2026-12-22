package com.dontmove.client.ui;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/** Shared look for every HUD element and screen. Signatures are stable; the UI module owns the drawing. */
public final class Ui {
    public static final int INK = 0xF0F6FAFF, DIM = 0xB09FB4C8, CYAN = 0xFF5FE8F0, RED = 0xFFFF4B62, GREEN = 0xFF52F08A,
            AMBER = 0xFFFFC95C, PANEL = 0xB40A1220, LINE = 0x605FE8F0;
    /** Text sizes: display for one big number or word, title for headings, body, caption for secondary lines. */
    public static final float DISPLAY = 2.5f, TITLE = 1.5f, BODY = 1, CAPTION = .75f;

    private Ui() {}

    public static Font font() { return Minecraft.getInstance().font; }

    // ---- surfaces

    /** Dark glass with cut corners, a hairline frame and two bright corner brackets. */
    public static void panel(GuiGraphics g, int x, int y, int w, int h) { panel(g, x, y, w, h, CYAN); }

    public static void panel(GuiGraphics g, int x, int y, int w, int h, int accent) {
        if (w < 4 || h < 4) { g.fill(x, y, x + w, y + h, PANEL); return; }
        g.fill(x + 1, y, x + w - 1, y + 1, 0xC0141F36);
        g.fillGradient(x, y + 1, x + w, y + h - 1, 0xC0141F36, 0xC0080D1B);
        g.fill(x + 1, y + h - 1, x + w - 1, y + h, 0xC0080D1B);
        int line = alpha(accent, .34f);
        g.fill(x + 1, y, x + w - 1, y + 1, line); g.fill(x + 1, y + h - 1, x + w - 1, y + h, line);
        g.fill(x, y + 1, x + 1, y + h - 1, line); g.fill(x + w - 1, y + 1, x + w, y + h - 1, line);
        if (w >= 24 && h >= 12) {
            int a = Math.min(12, w / 5), b = Math.min(7, h / 3), hot = alpha(accent, .9f);
            g.fill(x + 1, y, x + 1 + a, y + 1, hot); g.fill(x, y + 1, x + 1, y + 1 + b, hot);
            g.fill(x + w - 1 - a, y + h - 1, x + w - 1, y + h, hot); g.fill(x + w - 1, y + h - 1 - b, x + w, y + h - 1, hot);
        }
    }

    /** Thin separator that fades out to the right. */
    public static void rule(GuiGraphics g, int x, int y, int w, int color) {
        int n = Math.max(1, Math.min(12, w / 8));
        for (int i = 0; i < n; i++) g.fill(x + w * i / n, y, x + w * (i + 1) / n, y + 1, alpha(color, 1 - (float) i / n));
    }

    public static void bar(GuiGraphics g, int x, int y, int w, int h, float value, int color) {
        float v = clamp(value);
        g.fill(x, y, x + w, y + h, 0xA0101828);
        int f = Math.round(w * v);
        if (f > 0) {
            if (h >= 3) g.fillGradient(x, y, x + f, y + h, mix(color, 0xFFFFFFFF, .22f), mix(color, 0xFF000000, .18f)); else g.fill(x, y, x + f, y + h, color);
            if (f < w) g.fill(x + f - 1, y, x + f, y + h, mix(color, 0xFFFFFFFF, .7f)); // bright head shows the level without relying on hue
        }
        if (h >= 4 && w >= 40) for (int i = 1; i < 4; i++) g.fill(x + w * i / 4, y, x + w * i / 4 + 1, y + h, 0x70060A14);
    }

    /** Full-screen or partial dimming behind a panel. */
    public static void veil(GuiGraphics g, int x, int y, int w, int h, float amount) { int c = alpha(0xFF050812, amount); g.fill(x, y, x + w, y + h, c); }

    /** Horizontal counterpart of fillGradient: smooth from the left colour to the right one, without visible steps. */
    public static void sideGradient(GuiGraphics g, int x0, int y0, int x1, int y1, int left, int right) {
        g.pose().pushPose(); g.pose().translate(x0, y1, 0); g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(-90));
        g.fillGradient(0, 0, y1 - y0, x1 - x0, left, right);
        g.pose().popPose();
    }

    // ---- text

    public static void text(GuiGraphics g, String s, int x, int y, int color) { g.drawString(font(), s, x, y, color, false); }
    public static void centered(GuiGraphics g, String s, int cx, int y, int color) { g.drawString(font(), s, cx - font().width(s) / 2, y, color, false); }

    /** align 0 left, 0.5 centre, 1 right of x. */
    public static void scaled(GuiGraphics g, String s, float x, float y, float scale, float align, int color, boolean shadow) {
        PoseStack p = g.pose();
        p.pushPose();
        p.translate(x - font().width(s) * scale * align, y, 0);
        p.scale(scale, scale, 1);
        g.drawString(font(), s, 0, 0, color, shadow);
        p.popPose();
    }

    public static float width(String s, float scale) { return font().width(s) * scale; }

    /** Shortens with an ellipsis so the result fits. */
    public static String fit(String s, int width) {
        if (font().width(s) <= width) return s;
        return font().plainSubstrByWidth(s, Math.max(0, width - font().width("…"))).stripTrailing() + "…";
    }

    /** Wrapped text. Returns the height used in GUI units. */
    public static int paragraph(GuiGraphics g, Component text, int x, int y, int width, float scale, int color) {
        List<FormattedCharSequence> lines = font().split(text, Math.max(8, (int) (width / scale)));
        PoseStack p = g.pose();
        p.pushPose(); p.translate(x, y, 0); p.scale(scale, scale, 1);
        for (int i = 0; i < lines.size(); i++) g.drawString(font(), lines.get(i), 0, i * 10, color, false);
        p.popPose();
        return (int) Math.ceil(lines.size() * 10 * scale);
    }
    public static int paragraphHeight(Component text, int width, float scale) { return (int) Math.ceil(font().split(text, Math.max(8, (int) (width / scale))).size() * 10 * scale); }

    /** m:ss from ticks, rounded up so 0:00 only appears when time is over. */
    public static String clock(int ticks) { int s = Math.max(0, ticks + 19) / 20; return s / 60 + (s % 60 < 10 ? ":0" : ":") + s % 60; }

    // ---- keys and icons

    public static int keyWidth(String key) { return Math.max(14, font().width(key) + 8); }

    /** Raised key cap, 14 high. Returns its width. */
    public static int key(GuiGraphics g, String key, int x, int y) {
        int w = keyWidth(key);
        g.fill(x + 1, y, x + w - 1, y + 14, 0xE0060A14); g.fill(x, y + 1, x + w, y + 13, 0xE0060A14);
        g.fillGradient(x + 1, y + 1, x + w - 1, y + 11, 0xF0364560, 0xF01F2A40);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, 0x90A8C8E8);
        g.fill(x + 1, y + 11, x + w - 1, y + 13, 0xF0131B2C);
        text(g, key, x + (w - font().width(key) + 1) / 2, y + 2, CYAN);
        return w;
    }

    /** Line for prompts that must not cover a workstation: under the hands' reach, above the held-item label. */
    public static int lowPrompt(int height) { return Math.max(height - 102, height / 2 + 14); }

    /** A key cap followed by a verb, e.g. [E] Enter vent. */
    public static void prompt(GuiGraphics g, String key, Component verb, int cx, int y) {
        String v = verb.getString();
        int kw = keyWidth(key), w = kw + 5 + font().width(v), x = cx - w / 2;
        g.fill(x - 3, y - 1, x + w + 4, y + 15, 0x780A1020); g.fill(x - 4, y, x + w + 5, y + 14, 0x480A1020);
        key(g, key, x, y);
        g.drawString(font(), v, x + kw + 5, y + 3, INK, true);
    }

    /** 9x9 pictograms so no state depends on colour alone. */
    public enum Icon {
        CHECK("........./.......#./......##./.....##../#...##.../##.##..../.###...../..#....../........."),
        CROSS("........./.#.....#./.##...##./..##.##../...###.../..##.##../.##...##./.#.....#./........."),
        DOT("........./...###.../..#####../.#######./.#######./.#######./..#####../...###.../........."),
        RING("........./...###.../..#...#../.#.....#./.#.....#./.#.....#./..#...#../...###.../........."),
        CLOCK("...###.../.##...##./.#..#..#./#...#...#/#...###.#/#.......#/.#.....#./.##...##./...###..."),
        ALERT("....#..../...###.../...#.#.../..##.##../..##.##../.###.###./.#######./####.####/#########"),
        LOCK("...###.../..#...#../..#...#../.#######./.#######./.###.###./.###.###./.#######./........."),
        ARROW("....#..../...###.../...###.../..#####../..#####../.#######./.###.###./##.....##/........."),
        DIAMOND("....#..../...###.../..#####../.#######./#########/.#######./..#####../...###.../....#....");
        private final int[] rows = new int[9];
        Icon(String art) { String[] r = art.split("/"); for (int y = 0; y < 9; y++) for (int x = 0; x < 9; x++) if (r[y].charAt(x) == '#') rows[y] |= 1 << x; }
        public boolean at(int x, int y) { return x >= 0 && y >= 0 && x < 9 && y < 9 && (rows[y] >> x & 1) != 0; }
    }

    public static void icon(GuiGraphics g, Icon i, int x, int y, int color) {
        for (int r = 0; r < 9; r++) for (int c = 0; c < 9; ) {
            if (!i.at(c, r)) { c++; continue; }
            int e = c; while (i.at(e, r)) e++;
            g.fill(x + c, y + r, x + e, y + r + 1, color);
            c = e;
        }
    }
    public static void icon(GuiGraphics g, Icon i, float x, float y, float scale, int color) {
        g.pose().pushPose(); g.pose().translate(x, y, 0); g.pose().scale(scale, scale, 1); icon(g, i, 0, 0, color); g.pose().popPose();
    }

    // ---- colour and motion

    public static float clamp(float v) { return v > 0 ? Math.min(v, 1) : 0; }
    /** Multiplies the alpha channel. */
    public static int alpha(int color, float a) { return Math.round((color >>> 24) * clamp(a)) << 24 | color & 0xFFFFFF; }
    public static int opaque(int rgb) { return 0xFF000000 | rgb; }
    public static int mix(int a, int b, float t) {
        float k = clamp(t); int out = 0;
        for (int s = 0; s < 32; s += 8) out |= Math.round((a >>> s & 255) + ((b >>> s & 255) - (a >>> s & 255)) * k) << s;
        return out;
    }
    /** Lifts dark hues (deep blue, indigo) until they read as text on a dark panel. */
    public static int legible(int rgb) {
        int c = opaque(rgb);
        for (int i = 0; i < 10 && luminance(c) < .42f; i++) c = mix(c, 0xFFFFFFFF, .14f);
        return c;
    }
    public static float luminance(int c) { return ((c >> 16 & 255) * .2126f + (c >> 8 & 255) * .7152f + (c & 255) * .0722f) / 255; }

    public static float easeOut(float t) { float u = 1 - clamp(t); return 1 - u * u * u; }
    public static float easeInOut(float t) { float k = clamp(t); return k * k * (3 - 2 * k); }
    /** Slight overshoot for things that pop in. */
    public static float easeBack(float t) { float u = clamp(t) - 1; return 1 + 2.2f * u * u * u + 1.2f * u * u; }
    /** Frame rate independent approach; rate is roughly 1/seconds. */
    public static float approach(float from, float to, float rate, float dt) { return to + (from - to) * (float) Math.exp(-rate * dt); }
}

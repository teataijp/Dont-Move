package com.dontmove.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Shared look for every HUD element and screen. Signatures are stable; the UI module owns the drawing. */
public final class Ui {
    public static final int INK = 0xF0F6FAFF, DIM = 0xB09FB4C8, CYAN = 0xFF5FE8F0, RED = 0xFFFF4B62, GREEN = 0xFF52F08A,
            AMBER = 0xFFFFC95C, PANEL = 0xB40A1220, LINE = 0x605FE8F0;

    private Ui() {}

    public static Font font() { return Minecraft.getInstance().font; }

    public static void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, PANEL);
        g.fill(x, y, x + w, y + 1, LINE);
        g.fill(x, y + h - 1, x + w, y + h, LINE);
    }

    public static void bar(GuiGraphics g, int x, int y, int w, int h, float value, int color) {
        g.fill(x, y, x + w, y + h, 0x80101820);
        g.fill(x, y, x + Math.round(w * Math.max(0, Math.min(1, value))), y + h, color);
    }

    public static void text(GuiGraphics g, String s, int x, int y, int color) { g.drawString(font(), s, x, y, color, false); }
    public static void centered(GuiGraphics g, String s, int cx, int y, int color) { g.drawString(font(), s, cx - font().width(s) / 2, y, color, false); }

    /** A key cap followed by a verb, e.g. [E] Enter vent. */
    public static void prompt(GuiGraphics g, String key, Component verb, int cx, int y) {
        String v = verb.getString();
        int kw = font().width(key) + 8, w = kw + 6 + font().width(v), x = cx - w / 2;
        panel(g, x, y, kw, 14);
        text(g, key, x + 4, y + 3, CYAN);
        text(g, v, x + kw + 6, y + 3, INK);
    }
}

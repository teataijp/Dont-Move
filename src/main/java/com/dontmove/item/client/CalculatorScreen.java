package com.dontmove.item.client;

import com.dontmove.api.Sfx;
import com.dontmove.client.ui.Ui;
import com.dontmove.item.Calc;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** The desk calculator in the player's hand. The world keeps running behind it. */
final class CalculatorScreen extends Screen {
    private static final Calc CALC = new Calc();
    private static final String KEYS = "789/456*123-0.=+C";
    private static final int W = 104, H = 136;
    private int pressed = -1, pressedAt;

    CalculatorScreen() { super(Component.translatable("dontmove.item.calculator")); }
    private int left() { return width / 2 + 30; }
    private int top() { return height / 2 - 40; }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) {}

    @Override public void tick() { if (minecraft == null || minecraft.player == null || !HoldInput.INSTANCE.active()) onClose(); }

    @Override public void render(GuiGraphics g, int mx, int my, float pt) {
        int x = left(), y = top();
        g.fill(x - 4, y - 4, x + W + 4, y + H + 4, 0xFF2F3642); g.fill(x - 4, y - 4, x + W + 4, y - 2, 0xFF4A5566);
        g.fill(x, y, x + W, y + 24, 0xFFB9D6A8); String s = CALC.text(); Ui.text(g, s, x + W - 5 - Ui.font().width(s), y + 8, 0xFF26331F);
        for (int i = 0; i < KEYS.length(); i++) {
            int[] r = rect(i); char c = KEYS.charAt(i); boolean down = i == pressed && HandAnim.clock() - pressedAt < 3, over = mx >= r[0] && mx < r[2] && my >= r[1] && my < r[3];
            int col = c == 'C' ? 0xFFE2342F : "/*-+=".indexOf(c) >= 0 ? 0xFFFF7A1F : 0xFFF0EDE5;
            g.fill(r[0], r[1] + (down ? 1 : 0), r[2], r[3], over ? 0xFFFFFFFF : col); g.fill(r[0], r[3] - 2, r[2], r[3], 0x50000000);
            String t = c == '*' ? "x" : String.valueOf(c); Ui.text(g, t, (r[0] + r[2] - Ui.font().width(t)) / 2 + 1, r[1] + 5, 0xFF23272F);
        }
    }

    private int[] rect(int i) {
        int x = left(), y = top() + 30;
        if (i == 16) return new int[]{x, y + 88, x + W, y + 104};
        int cx = x + i % 4 * 27, cy = y + i / 4 * 22; return new int[]{cx, cy, cx + 23, cy + 18};
    }

    private void key(char c) {
        int i = KEYS.indexOf(c); if (i < 0) return;
        pressed = i; pressedAt = HandAnim.clock(); CALC.key(c);
        var p = Minecraft.getInstance().player; if (p != null) Sfx.play(p.level(), p.getEyePosition(), "prop.calc_key", .5f, 1);
    }

    @Override public boolean mouseClicked(double mx, double my, int b) {
        for (int i = 0; i < KEYS.length(); i++) { int[] r = rect(i); if (mx >= r[0] && mx < r[2] && my >= r[1] && my < r[3]) { key(KEYS.charAt(i)); return true; } }
        onClose(); return true;
    }
    @Override public boolean charTyped(char c, int m) { c = c == 'x' ? '*' : c == ',' ? '.' : c; if (KEYS.indexOf(Character.toUpperCase(c)) < 0) return false; key(Character.toUpperCase(c)); return true; }
    @Override public boolean keyPressed(int k, int sc, int m) {
        if (k == GLFW.GLFW_KEY_ENTER || k == GLFW.GLFW_KEY_KP_ENTER) { key('='); return true; }
        if (k == GLFW.GLFW_KEY_BACKSPACE || k == GLFW.GLFW_KEY_DELETE) { key('C'); return true; }
        return super.keyPressed(k, sc, m);
    }
}

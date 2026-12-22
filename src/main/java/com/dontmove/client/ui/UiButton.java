package com.dontmove.client.ui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;

/** Mod-styled widgets. Keyboard focus, narration and sounds come from the vanilla classes. */
public class UiButton extends Button {
    /** Marks the chosen option in a group; null when the button is a plain action. */
    private final BooleanSupplier selected;

    public UiButton(int x, int y, int w, int h, Component text, BooleanSupplier selected, Runnable action) {
        super(x, y, w, h, text, b -> action.run(), DEFAULT_NARRATION);
        this.selected = selected;
    }

    @Override protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
        boolean on = selected != null && selected.getAsBoolean(), hot = isHoveredOrFocused() && active;
        frame(g, getX(), getY(), width, height, on, hot, active);
        String s = Ui.fit(getMessage().getString(), width - (on ? 22 : 8));
        int tx = getX() + (width - Ui.font().width(s)) / 2 + (on ? 6 : 0), ty = getY() + (height - 8) / 2;
        if (on) Ui.icon(g, Ui.Icon.CHECK, tx - 12, ty - 1, Ui.CYAN);
        Ui.text(g, s, tx, ty, !active ? 0xFF6E7F92 : on || hot ? 0xFFFFFFFF : 0xFFD5E1EE);
    }

    static void frame(GuiGraphics g, int x, int y, int w, int h, boolean on, boolean hot, boolean active) {
        g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, on ? 0xE01C5468 : hot ? 0xE02B3C5C : 0xD01A2540, on ? 0xE0123848 : hot ? 0xE01C2944 : 0xD0111A2E);
        int c = !active ? 0x50708090 : hot ? 0xFFFFFFFF : on ? Ui.CYAN : 0x805F88A8;
        g.fill(x + 1, y, x + w - 1, y + 1, c); g.fill(x + 1, y + h - 1, x + w - 1, y + h, c); g.fill(x, y + 1, x + 1, y + h - 1, c); g.fill(x + w - 1, y + 1, x + w, y + h - 1, c);
    }

    public static final class Slider extends AbstractSliderButton {
        private final DoubleFunction<Component> label;
        private final DoubleConsumer apply;
        private final double min, max;

        public Slider(int x, int y, int w, int h, double min, double max, double now, DoubleFunction<Component> label, DoubleConsumer apply) {
            super(x, y, w, h, Component.empty(), (now - min) / (max - min));
            this.min = min; this.max = max; this.label = label; this.apply = apply;
            updateMessage();
        }
        private double real() { return min + (max - min) * value; }
        @Override protected void updateMessage() { setMessage(label.apply(real())); }
        @Override protected void applyValue() { apply.accept(real()); }
        @Override public void renderWidget(GuiGraphics g, int mx, int my, float partial) {
            frame(g, getX(), getY(), width, height, false, isHoveredOrFocused(), active);
            int k = (int) Math.round(value * (width - 8));
            g.fill(getX() + 1, getY() + height - 4, getX() + 1 + k, getY() + height - 1, 0xC03F9CB0);
            g.fill(getX() + 1 + k, getY() + 1, getX() + 7 + k, getY() + height - 1, isHoveredOrFocused() ? 0xFFFFFFFF : 0xFF9FDCE6);
            Ui.scaled(g, Ui.fit(getMessage().getString(), width - 6), getX() + width / 2f, getY() + (height - 8) / 2f, 1, .5f, 0xFFF4F9FF, true);
        }
    }
}

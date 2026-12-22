package com.dontmove.client.ui;

import com.dontmove.client.InputContext.Action;
import com.dontmove.client.Inputs;
import com.dontmove.client.render.VisualConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.List;

/** Controls card and a compact how to play. Opens once by itself on the first visit to the shuttle, later from the pause menu. */
public final class GuideScreen extends Screen {
    private record Row(String id, Action... keys) {}
    private static final List<Row> EVERYONE = List.of(new Row("move", Action.FORWARD, Action.LEFT, Action.BACK, Action.RIGHT), new Row("sprint", Action.SPRINT), new Row("crouch", Action.CROUCH), new Row("jump", Action.JUMP),
            new Row("attack", Action.ATTACK), new Row("use", Action.USE), new Row("swap", Action.SWAP), new Row("throw", Action.THROW), new Row("ragdoll", Action.RAGDOLL), new Row("surrender", Action.SURRENDER), new Row("map", Action.MAP), new Row("host", Action.HOST));
    private static final List<Row> ALIEN = List.of(new Row("morph", Action.MORPH), new Row("vent", Action.VENT), new Row("listen", Action.LISTEN), new Row("tail", Action.TAIL), new Row("claw", Action.ATTACK), new Row("grab", Action.USE), new Row("cling", Action.JUMP));
    private static final int SECTIONS = 6;

    private final Screen parent;
    private boolean controls;
    private int px, py, pw, ph, contentTop, contentH, total;
    private float scroll;

    public GuideScreen(Screen parent, boolean controls) { super(Component.translatable("dontmove.guide.title")); this.parent = parent; this.controls = controls; }

    @Override protected void init() {
        pw = Math.min(440, width - 12); ph = Math.min(276, height - 8); px = (width - pw) / 2; py = (height - ph) / 2;
        contentTop = py + 46; contentH = ph - 46 - 28;
        int tab = Math.min(110, (pw - 24) / 2);
        addRenderableWidget(new UiButton(px + 10, py + 24, tab, 16, Component.translatable("dontmove.guide.controls"), () -> controls, () -> { controls = true; scroll = 0; }));
        addRenderableWidget(new UiButton(px + 14 + tab, py + 24, tab, 16, Component.translatable("dontmove.guide.play"), () -> !controls, () -> { controls = false; scroll = 0; }));
        UiButton ok = new UiButton(px + pw / 2 - 60, py + ph - 22, 120, 16, Component.translatable("dontmove.guide.close"), null, this::onClose);
        addRenderableWidget(ok); setInitialFocus(ok);
    }

    @Override public void renderBackground(GuiGraphics g, int mx, int my, float partial) { Ui.veil(g, 0, 0, width, height, .28f); Ui.panel(g, px, py, pw, ph); }

    @Override public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        Ui.scaled(g, title.getString(), px + 10, py + 7, 1.25f, 0, 0xFFF4F9FF, false);
        scroll = Mth.clamp(scroll, 0, Math.max(0, total - contentH));
        g.enableScissor(px + 2, contentTop, px + pw - 2, contentTop + contentH);
        int y = contentTop - Math.round(scroll);
        total = (controls ? keys(g, y) : rules(g, y)) - y;
        g.disableScissor();
        if (total > contentH) { // position marker plus an arrow, since wheel scrolling is easy to miss
            int bar = Math.max(10, contentH * contentH / total), at = contentTop + Math.round((contentH - bar) * scroll / (total - contentH));
            g.fill(px + pw - 5, contentTop, px + pw - 3, contentTop + contentH, 0x40FFFFFF); g.fill(px + pw - 5, at, px + pw - 3, at + bar, Ui.CYAN);
        }
    }

    private int keys(GuiGraphics g, int y) {
        int x = px + 10, w = pw - 22;
        if (w < 330) { y = section(g, "everyone", EVERYONE, x, y, w); return section(g, "alien", ALIEN, x, y + 4, w); }
        int col = (w - 12) / 2;
        return Math.max(section(g, "everyone", EVERYONE, x, y, col), section(g, "alien", ALIEN, x + col + 12, y, col));
    }

    private int section(GuiGraphics g, String title, List<Row> rows, int x, int y, int w) {
        int accent = title.equals("alien") ? Ui.RED : Ui.CYAN;
        Ui.text(g, I18n.get("dontmove.guide." + title), x, y, Ui.mix(accent, 0xFFFFFFFF, .35f)); Ui.rule(g, x, y + 10, w, accent); y += 14;
        for (Row r : rows) {
            int kx = x;
            StringBuilder sb = new StringBuilder();
            for (Action a : r.keys) sb.append(sb.isEmpty() ? "" : " ").append(a == Action.SWAP ? I18n.get("dontmove.guide.wheel") : Inputs.keyName.apply(a));
            String key = Ui.fit(sb.toString(), w / 2 - 12);
            kx += Ui.key(g, key, kx, y) + 5;
            kx = Math.max(kx, x + Math.min(76, w * 2 / 5));
            Component text = Component.translatable("dontmove.guide.key." + r.id);
            int h = Ui.paragraphHeight(text, x + w - kx, Ui.CAPTION);
            Ui.paragraph(g, text, kx, y + Math.max(0, (14 - h) / 2) + 1, x + w - kx, Ui.CAPTION, 0xFFDCE7F2);
            y += Math.max(16, h + 3);
        }
        return y;
    }

    private int rules(GuiGraphics g, int y) {
        int x = px + 10, w = pw - 22;
        for (int i = 1; i <= SECTIONS; i++) {
            Ui.icon(g, i == 1 ? Ui.Icon.CHECK : i == 2 ? Ui.Icon.ALERT : i == 3 ? Ui.Icon.CLOCK : i == 4 ? Ui.Icon.DIAMOND : i == 5 ? Ui.Icon.RING : Ui.Icon.CROSS, x, y, i == 2 || i == 6 ? Ui.RED : Ui.CYAN);
            Ui.text(g, I18n.get("dontmove.guide.rule" + i), x + 14, y + 1, 0xFFF4F9FF);
            y += 12;
            y += Ui.paragraph(g, Component.translatable("dontmove.guide.rule" + i + ".text"), x + 14, y, w - 14, Math.min(1, Ui.CAPTION + .1f), 0xFFC4D2E0) + 5;
        }
        return y;
    }

    @Override public boolean mouseScrolled(double mx, double my, double dx, double dy) { scroll -= (float) dy * 18; return true; }
    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (key == 264 || key == 265) { scroll += key == 264 ? 14 : -14; return true; } // arrow keys scroll
        return super.keyPressed(key, scan, mods);
    }
    @Override public void onClose() {
        VisualConfig c = VisualConfig.get();
        if (!c.guideSeen) { c.guideSeen = true; c.save(); }
        minecraft.setScreen(parent);
    }
    @Override public boolean isPauseScreen() { return parent != null && parent.isPauseScreen(); }
}

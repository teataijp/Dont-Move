package com.dontmove.client.ui;

import com.dontmove.client.render.Compat;
import com.dontmove.client.render.PostFx;
import com.dontmove.client.render.VisualConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Visual preset and comfort options. The world stays visible beside the panel, so changes can be judged immediately. */
public final class VisualScreen extends Screen {
    private final Screen parent;
    private final VisualConfig cfg = VisualConfig.get();
    private int px, py, pw, ph, noteY;

    public VisualScreen(Screen parent) { super(Component.translatable("dontmove.visuals.title")); this.parent = parent; }

    @Override protected void init() {
        pw = Math.min(300, width - 12); ph = Math.min(206, height - 8);
        px = width >= 560 ? Math.max(12, width / 24) : (width - pw) / 2; py = (height - ph) / 2;
        int gap = 4, x = px + 10, w = pw - 20, half = (w - gap) / 2, bh = 16, step = 20, y = py + 26;
        VisualConfig.Preset[] all = VisualConfig.Preset.values(); int q = (w - gap * 3) / 4;
        for (int i = 0; i < all.length; i++) {
            VisualConfig.Preset p = all[i];
            boolean narrow = q < 84;
            addRenderableWidget(new UiButton(x + (narrow ? i % 2 * (half + gap) : i * (q + gap)), y + (narrow ? i / 2 * step : 0), narrow ? half : q, bh,
                    Component.translatable("dontmove.visuals.preset." + p.name().toLowerCase(java.util.Locale.ROOT)), () -> cfg.preset == p, () -> { cfg.preset = p; cfg.presetChosen = true; PostFx.reload(); cfg.save(); }));
        }
        y += q < 84 ? step * 2 : step;
        noteY = y; y += 22;
        slider(x, y, half, bh, "shake", 0, 1, cfg.shake, v -> cfg.shake = v); slider(x + half + gap, y, half, bh, "brightness", .8, 1.3, cfg.brightness, v -> cfg.brightness = v); y += step;
        slider(x, y, half, bh, "bloom", 0, 1.5, cfg.bloom, v -> cfg.bloom = v); slider(x + half + gap, y, half, bh, "grain", 0, 1.5, cfg.grain, v -> cfg.grain = v); y += step;
        toggle(x, y, half, bh, "effects", () -> cfg.effects, () -> { cfg.effects = !cfg.effects; PostFx.reload(); }); toggle(x + half + gap, y, half, bh, "dof", () -> cfg.depthOfField, () -> cfg.depthOfField = !cfg.depthOfField); y += step;
        toggle(x, y, half, bh, "aberration", () -> cfg.aberration, () -> cfg.aberration = !cfg.aberration); toggle(x + half + gap, y, half, bh, "flare", () -> cfg.flare, () -> cfg.flare = !cfg.flare);
        addRenderableWidget(new UiButton(x + w - 80, py + ph - 22, 80, bh, Component.translatable("gui.done"), null, this::onClose));
        addRenderableWidget(new UiButton(x, py + ph - 22, 80, bh, Component.translatable("dontmove.visuals.reset"), null, () -> {
            VisualConfig d = new VisualConfig(); cfg.preset = d.preset; cfg.effects = cfg.aberration = cfg.flare = cfg.depthOfField = true; cfg.shake = cfg.grain = cfg.bloom = cfg.brightness = 1;
            PostFx.reload(); cfg.save(); rebuildWidgets();
        }));
    }

    private void slider(int x, int y, int w, int h, String id, double min, double max, double now, Consumer<Float> set) {
        addRenderableWidget(new UiButton.Slider(x, y, w, h, min, max, now, v -> Component.translatable("dontmove.visuals." + id, Math.round(v * 100)), v -> { set.accept((float) v); com.dontmove.client.CameraFx.intensity = cfg.shake; }));
    }
    private void toggle(int x, int y, int w, int h, String id, BooleanSupplier on, Runnable flip) {
        addRenderableWidget(new UiButton(x, y, w, h, Component.translatable("dontmove.visuals." + id), on, () -> { flip.run(); cfg.save(); }));
    }

    @Override public void renderBackground(GuiGraphics g, int mx, int my, float partial) { Ui.panel(g, px, py, pw, ph); }

    @Override public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        Ui.text(g, title.getString(), px + 10, py + 8, 0xFFF4F9FF);
        Ui.rule(g, px + 10, py + 19, pw - 20, Ui.CYAN);
        boolean pack = Compat.shaderPack(), off = PostFx.unavailable();
        String key = pack ? "dontmove.visuals.pack" : off ? "dontmove.visuals.unavailable" : "dontmove.visuals.about." + cfg.preset.name().toLowerCase(java.util.Locale.ROOT);
        if (pack || off) Ui.icon(g, Ui.Icon.ALERT, px + 10, noteY + 2, Ui.AMBER);
        Ui.paragraph(g, Component.translatable(key), px + (pack || off ? 23 : 10), noteY + 1, pw - (pack || off ? 33 : 20), Ui.CAPTION, 0xFFB9C8DA);
    }

    @Override public void onClose() { cfg.save(); minecraft.setScreen(parent); }
    @Override public boolean isPauseScreen() { return parent != null && parent.isPauseScreen(); }
}

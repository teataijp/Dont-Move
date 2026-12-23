package com.dontmove.round.client;

import com.dontmove.client.ClientState;
import com.dontmove.client.InputContext;
import com.dontmove.client.Inputs;
import com.dontmove.client.ui.Ui;
import com.dontmove.core.Layout;
import com.dontmove.core.Setting;
import com.dontmove.round.RoundNet;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import javax.annotation.Nullable;
import java.util.*;

/**
 * Lobby settings. A thin translucent frame over the live shuttle. Laid out from the scaled window size, so it works from
 * the 320x240 minimum (GUI scale 6 on a small window) upward. Guests see the same panel without controls.
 */
final class HostScreen extends Screen {
    private static final String PRESETS = "";
    private static final Map<String, List<Setting>> CATEGORIES = new LinkedHashMap<>();
    static { for (Setting s : Setting.values()) CATEGORIES.computeIfAbsent(s.category, k -> new ArrayList<>()).add(s); }
    /** Survives reopening. */
    private static String tab = CATEGORIES.keySet().iterator().next();

    private record Button(int x, int y, int w, int h, Runnable action) { boolean hit(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; } }

    private final List<Button> buttons = new ArrayList<>();
    /** Values changed here that the server has not confirmed yet. */
    private final EnumMap<Setting, Double> pending = new EnumMap<>(Setting.class);
    private @Nullable Setting dragging;
    private int sliderX, sliderW, presetScroll;
    private @Nullable UUID promote;
    private String notice = "";
    private int noticeTicks;
    private EditBox name;

    HostScreen() { super(Component.translatable("panel.dontmove.title")); }

    void refreshed(RoundNet.Panel p) {
        if (dragging == null) pending.clear(); else pending.keySet().removeIf(s -> s != dragging);
        if (!p.notice().isEmpty()) { notice = p.notice(); noticeTicks = 60; }
        name.setEditable(host());
    }

    private static boolean host() { return ClientState.host; }

    // ---- layout
    private int w() { return Math.min(width - 10, 580); }
    private int h() { return Math.min(height - 10, 340); }
    private int x0() { return (width - w()) / 2; }
    private int y0() { return (height - h()) / 2; }
    private int crewW() { return Mth.clamp(w() * 28 / 100, 90, 160); }
    private int rightX() { return x0() + crewW() + 8; }
    private int rightW() { return w() - crewW() - 14; }
    private int footY() { return y0() + h() - 27; }

    @Override protected void init() {
        String old = name == null ? "" : name.getValue();
        name = new EditBox(font, 0, 0, 80, 14, Component.translatable("panel.dontmove.preset_name"));
        name.setMaxLength(24);
        name.setHint(Component.translatable("panel.dontmove.preset_name"));
        name.setValue(old);
        name.setEditable(host());
        name.visible = false;
        addWidget(name);
    }

    @Override public void tick() { if (noticeTicks > 0) noticeTicks--; }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) {}
    @Override public boolean isPauseScreen() { return false; }
    @Override public void removed() { RoundClientNet.send(RoundNet.Op.CLOSE); }

    @Override public void render(GuiGraphics g, int mx, int my, float pt) {
        RoundNet.Panel p = RoundClientNet.panel;
        buttons.clear();
        if (p == null) return;
        int x = x0(), y = y0();
        Ui.panel(g, x, y, w(), h());
        g.fill(x, y, x + 3, y + 18, Ui.CYAN);
        Ui.text(g, getTitle().getString(), x + 9, y + 6, Ui.CYAN);
        String hostName = p.roster().stream().filter(s -> s.id().equals(p.host())).map(RoundNet.Seat::name).findFirst().orElse("-");
        String right = host() ? RoundHud.tr("panel.dontmove.host", hostName) : RoundHud.tr("panel.dontmove.readonly");
        right = font.plainSubstrByWidth(right, w() - 30 - font.width(getTitle()));
        Ui.text(g, right, x + w() - 8 - font.width(right), y + 6, Ui.DIM | 0xFF000000);
        g.fill(x, y + 18, x + w(), y + 19, Ui.LINE);
        crew(g, p, mx, my);
        g.fill(rightX() - 5, y + 19, rightX() - 4, y + h(), 0x305FE8F0);
        int body = tabs(g, mx, my) + 4;
        name.visible = tab.equals(PRESETS) && host();
        if (tab.equals(PRESETS)) presets(g, p, body, mx, my, pt); else if (tab.equals(Setting.MAP.category)) maps(g, p, body, mx, my); else settings(g, p, body, mx, my);
        warnings(g, p);
        footer(g, p, mx, my);
    }

    private void crew(GuiGraphics g, RoundNet.Panel p, int mx, int my) {
        int x = x0() + 6, y = y0() + 24, cw = crewW() - 6;
        Ui.text(g, RoundHud.tr("panel.dontmove.crew", p.roster().size()), x, y, Ui.INK | 0xFF000000);
        int rowH = Mth.clamp((h() - 24 - 12) / 12, 12, 16);
        y += 12;
        for (RoundNet.Seat s : p.roster()) {
            boolean isHost = s.id().equals(p.host()), can = host() && !isHost, hot = mx >= x && mx < x + cw && my >= y && my < y + rowH;
            if (hot && can) g.fill(x, y, x + cw, y + rowH, 0x305FE8F0);
            int cy = y + rowH / 2;
            // Voice state is told apart by shape as well as colour.
            switch (s.voice()) {
                case CONNECTED -> g.fill(x + 2, cy - 2, x + 6, cy + 2, Ui.GREEN);
                case DISCONNECTED -> { for (int i = 0; i < 5; i++) { g.fill(x + 2 + i, cy - 2 + i, x + 3 + i, cy - 1 + i, Ui.RED); g.fill(x + 6 - i, cy - 2 + i, x + 7 - i, cy - 1 + i, Ui.RED); } }
                case UNKNOWN -> { g.fill(x + 2, cy - 2, x + 6, cy - 1, Ui.AMBER); g.fill(x + 2, cy + 1, x + 6, cy + 2, Ui.AMBER); g.fill(x + 2, cy - 2, x + 3, cy + 2, Ui.AMBER); g.fill(x + 5, cy - 2, x + 6, cy + 2, Ui.AMBER); }
            }
            boolean asking = can && s.id().equals(promote);
            String text = asking ? RoundHud.tr("panel.dontmove.make_host") : s.name();
            Ui.text(g, font.plainSubstrByWidth(text, cw - (isHost ? 22 : 12)), x + 11, cy - 4, asking ? Ui.AMBER : isHost ? Ui.CYAN : Ui.INK | 0xFF000000);
            if (isHost) { int c = x + cw - 9; g.fill(c, cy + 1, c + 7, cy + 3, Ui.AMBER); g.fill(c, cy - 3, c + 1, cy + 1, Ui.AMBER); g.fill(c + 3, cy - 3, c + 4, cy + 1, Ui.AMBER); g.fill(c + 6, cy - 3, c + 7, cy + 1, Ui.AMBER); }
            if (can) buttons.add(new Button(x, y, cw, rowH, () -> {
                if (s.id().equals(promote)) { promote = null; RoundClientNet.send(RoundNet.Op.TRANSFER, s.id().toString(), 0); } else promote = s.id();
            }));
            y += rowH;
        }
    }

    /** Returns the y below the last tab row. */
    private int tabs(GuiGraphics g, int mx, int my) {
        int x = rightX(), y = y0() + 23, end = rightX() + rightW();
        List<String> all = new ArrayList<>(CATEGORIES.keySet());
        all.add(PRESETS);
        for (String t : all) {
            String text = t.equals(PRESETS) ? RoundHud.tr("panel.dontmove.presets") : t;
            int tw = font.width(text) + 8;
            if (x + tw > end) { x = rightX(); y += 14; }
            boolean on = t.equals(tab), hot = mx >= x && mx < x + tw && my >= y && my < y + 13;
            g.fill(x, y, x + tw, y + 13, on ? 0x605FE8F0 : hot ? 0x405FE8F0 : 0x30101C30);
            if (on) g.fill(x, y + 12, x + tw, y + 13, Ui.CYAN);
            Ui.text(g, text, x + 4, y + 3, on ? Ui.INK | 0xFF000000 : Ui.DIM | 0xFF000000);
            buttons.add(new Button(x, y, tw, 13, () -> { tab = t; setFocused(null); }));
            x += tw + 2;
        }
        return y + 13;
    }

    private double shown(RoundNet.Panel p, Setting s) { return pending.getOrDefault(s, p.settings().get(s)); }

    private static String format(Setting s, double v) {
        if (s == Setting.ALIENS && v == 0) return RoundHud.tr("panel.dontmove.auto");
        String n = RoundHud.number(v).equals(String.valueOf(Math.round(v))) ? String.valueOf(Math.round(v)) : String.format(Locale.ROOT, s.step < 0.1 || s.step == 0.25 ? "%.2f" : "%.1f", v);
        return s.unit.isEmpty() ? n : s.unit.equals("x") ? "x" + n : s.unit.equals("%") ? n + "%" : n + " " + s.unit;
    }

    /** Horizontal runs of a floor plan at one block per unit: x0, x1, z, colour. */
    private static final Map<Layout, List<int[]>> PLANS = new IdentityHashMap<>();
    private static List<int[]> plan(Layout l) {
        return PLANS.computeIfAbsent(l, k -> {
            List<int[]> out = new ArrayList<>();
            int r = k.index > 1 ? (int) k.reach + 4 : 76, x0 = (int) Math.floor(k.midX) - r, x1 = x0 + 2 * r, z0 = (int) Math.floor(k.midZ) - r;
            for (int z = z0; z < z0 + 2 * r; z += 2) for (int x = x0; x < x1; ) {
                var q = k.zone(x + .5, z + 1); if (q == null) { x++; continue; }
                int e = x + 1; while (e < x1 && k.zone(e + .5, z + 1) == q) e++;
                out.add(new int[]{x - (int) Math.floor(k.midX), e - (int) Math.floor(k.midX), z - (int) Math.floor(k.midZ), q.corridor() || q.index == 1 ? 0xFFB9D4E4 : q.room.color | 0xFF000000}); x = e;
            }
            return out;
        });
    }

    /** One card per map with its floor plan drawn to scale. */
    private void maps(GuiGraphics g, RoundNet.Panel p, int top, int mx, int my) {
        int n = Layout.ALL.size(), x = rightX(), rw = rightW(), gap = 6, cw = (rw - gap * (n - 1)) / n, ch = footY() - 38 - top, chosen = (int) Math.round(shown(p, Setting.MAP));
        for (Layout l : Layout.ALL) {
            int cx = x + l.index * (cw + gap); boolean on = l.index == chosen, hot = host() && mx >= cx && mx < cx + cw && my >= top && my < top + ch;
            g.fill(cx, top, cx + cw, top + ch, on ? 0x505C7F9A : hot ? 0x40305070 : 0x50101C30);
            int edge = on ? Ui.CYAN : hot ? 0x805FE8F0 : 0x305FE8F0, t = on ? 2 : 1;
            g.fill(cx, top, cx + cw, top + t, edge); g.fill(cx, top + ch - t, cx + cw, top + ch, edge); g.fill(cx, top, cx + t, top + ch, edge); g.fill(cx + cw - t, top, cx + cw, top + ch, edge);
            var desc = font.split(Component.translatable("panel.dontmove.map." + l.index + ".desc"), (int) ((cw - 10) / .8f));
            int lines = Math.min(desc.size(), ch < 100 ? 2 : ch < 150 ? 4 : 6), text = 22 + Math.round(lines * 8);
            float wide = l.index > 1 ? (float) l.reach * 2 + 8 : 144, deep = l.index > 1 ? wide : 132, k = Math.min((cw - 10) / wide, (ch - text - 8) / deep);
            if (k > .15f) {
                g.pose().pushPose(); g.pose().translate(cx + cw / 2f, top + 5 + deep / 2 * k, 0); g.pose().scale(k, k, 1);
                for (int[] r : plan(l)) g.fill(r[0], r[2], r[1], r[2] + 2, on || hot ? r[3] : (r[3] & 0xFEFEFE) >> 1 | 0xFF000000);
                g.pose().popPose();
            }
            int ty = top + ch - text + 2;
            float fit = Math.min(1, (cw - 8f) / font.width(RoundHud.tr("panel.dontmove.map." + l.index)));
            g.pose().pushPose(); g.pose().translate(cx + 5, ty, 0); g.pose().scale(fit, fit, 1); Ui.text(g, RoundHud.tr("panel.dontmove.map." + l.index), 0, 0, on ? Ui.CYAN : Ui.INK | 0xFF000000); g.pose().popPose();
            String tag = on ? RoundHud.tr("panel.dontmove.map.chosen") : host() ? RoundHud.tr("panel.dontmove.map.choose") : "";
            if (font.width(tag) + font.width(RoundHud.tr("panel.dontmove.map." + l.index)) < cw - 14) Ui.text(g, tag, cx + cw - 5 - font.width(tag), ty, on ? Ui.GREEN : Ui.DIM | 0xFF000000);
            g.pose().pushPose(); g.pose().translate(cx + 5, ty + 11, 0); g.pose().scale(.8f, .8f, 1);
            for (int i = 0; i < lines; i++) g.drawString(font, desc.get(i), 0, i * 10, Ui.DIM | 0xFF000000, false);
            g.pose().popPose();
            if (host()) buttons.add(new Button(cx, top, cw, ch, () -> { if (!on) set(Setting.MAP, l.index); }));
        }
    }

    private void settings(GuiGraphics g, RoundNet.Panel p, int top, int mx, int my) {
        List<Setting> list = CATEGORIES.get(tab);
        int space = footY() - 34 - top, rowH = Mth.clamp(space / Math.max(5, list.size()), 15, 26), bar = Math.min(rowH - 2, 18);
        int x = rightX(), rw = rightW(), step = host() ? 14 : 0;
        for (int i = 0; i < list.size(); i++) {
            Setting s = list.get(i);
            int y = top + i * rowH;
            double v = shown(p, s);
            int bx = x + step, bw = rw - 2 * step;
            float f = (float) ((v - s.min) / (s.max - s.min));
            boolean hot = host() && mx >= bx && mx < bx + bw && my >= y && my < y + bar;
            g.fill(bx, y, bx + bw, y + bar, 0x70101C30);
            g.fill(bx, y, bx + Math.round(bw * f), y + bar, dragging == s ? 0x705FE8F0 : hot ? 0x505FE8F0 : 0x385FE8F0);
            if (host()) { int k = bx + Mth.clamp(Math.round(bw * f), 1, bw - 1); g.fill(k - 1, y, k + 1, y + bar, Ui.CYAN); }
            // A small notch marks the default.
            int d = bx + (int) Math.round((bw - 1) * (s.def - s.min) / (s.max - s.min));
            g.fill(d, y + bar - 2, d + 1, y + bar, Ui.AMBER);
            String value = format(s, v);
            int ty = y + (bar - 8) / 2;
            Ui.text(g, value, bx + bw - 4 - font.width(value), ty, v == s.def ? Ui.INK | 0xFF000000 : Ui.AMBER);
            Ui.text(g, font.plainSubstrByWidth(s.label, bw - 12 - font.width(value)), bx + 4, ty, Ui.INK | 0xFF000000);
            if (!host()) continue;
            stepper(g, x, y, bar, "-", mx, my, () -> set(s, shown(p, s) - s.step));
            stepper(g, x + rw - 12, y, bar, "+", mx, my, () -> set(s, shown(p, s) + s.step));
            buttons.add(new Button(bx, y, bw, bar, () -> { dragging = s; sliderX = bx; sliderW = bw; drag(Minecraft.getInstance().mouseHandler.xpos() * width / Minecraft.getInstance().getWindow().getScreenWidth()); }));
        }
    }

    private void stepper(GuiGraphics g, int x, int y, int h, String sign, int mx, int my, Runnable r) {
        boolean hot = mx >= x && mx < x + 12 && my >= y && my < y + h;
        g.fill(x, y, x + 12, y + h, hot ? 0x605FE8F0 : 0x50101C30);
        Ui.centered(g, sign, x + 6, y + (h - 8) / 2, hot ? Ui.INK | 0xFF000000 : Ui.CYAN);
        buttons.add(new Button(x, y, 12, h, r));
    }

    private void set(Setting s, double v) {
        double c = s.clamp(v);
        pending.put(s, c);
        RoundClientNet.send(RoundNet.Op.SET, s.name(), c);
    }

    private void drag(double mx) { if (dragging != null) pending.put(dragging, dragging.clamp(dragging.min + (dragging.max - dragging.min) * Mth.clamp((mx - sliderX) / sliderW, 0, 1))); }

    private void presets(GuiGraphics g, RoundNet.Panel p, int top, int mx, int my, float pt) {
        int x = rightX(), rw = rightW(), y = top;
        if (host()) {
            int bw = font.width(RoundHud.tr("panel.dontmove.save")) + 12;
            name.setX(x); name.setY(y); name.setWidth(rw - bw - 4);
            name.render(g, mx, my, pt);
            button(g, x + rw - bw, y, bw, 14, "panel.dontmove.save", Ui.CYAN, mx, my, () -> RoundClientNet.send(RoundNet.Op.PRESET_SAVE, name.getValue(), 0));
            y += 18;
        }
        int bottom = footY() - 34, rows = Math.max(1, (bottom - y) / 16);
        if (p.presets().isEmpty()) { Ui.text(g, RoundHud.tr("panel.dontmove.no_presets"), x + 2, y + 4, Ui.DIM | 0xFF000000); return; }
        presetScroll = Mth.clamp(presetScroll, 0, Math.max(0, p.presets().size() - rows));
        for (int i = 0; i < rows && i + presetScroll < p.presets().size(); i++) {
            String n = p.presets().get(i + presetScroll);
            int yy = y + i * 16, end = x + rw - (p.presets().size() > rows ? 4 : 0);
            g.fill(x, yy, end, yy + 14, 0x50101C30);
            if (host()) {
                int dw = font.width(RoundHud.tr("panel.dontmove.delete")) + 8, lw = font.width(RoundHud.tr("panel.dontmove.load")) + 8;
                button(g, end - dw, yy, dw, 14, "panel.dontmove.delete", Ui.RED, mx, my, () -> RoundClientNet.send(RoundNet.Op.PRESET_DELETE, n, 0));
                button(g, end - dw - lw - 2, yy, lw, 14, "panel.dontmove.load", Ui.CYAN, mx, my, () -> { name.setValue(n); RoundClientNet.send(RoundNet.Op.PRESET_LOAD, n, 0); });
                end -= dw + lw + 4;
            }
            Ui.text(g, font.plainSubstrByWidth(n, end - x - 6), x + 4, yy + 3, Ui.INK | 0xFF000000);
        }
        if (p.presets().size() > rows) {
            int track = rows * 16 - 2, th = Math.max(8, track * rows / p.presets().size()), ty = y + (track - th) * presetScroll / (p.presets().size() - rows);
            g.fill(x + rw - 2, ty, x + rw, ty + th, Ui.CYAN);
        }
    }

    private void warnings(GuiGraphics g, RoundNet.Panel p) {
        int x = rightX(), y = footY() - 31;
        if (noticeTicks > 0) { Ui.text(g, font.plainSubstrByWidth(RoundHud.tr(notice), rightW()), x, y + 20, Ui.CYAN); }
        if (p.warnings().isEmpty()) { Ui.text(g, font.plainSubstrByWidth(RoundHud.tr("panel.dontmove.ready"), rightW()), x, y, Ui.GREEN); return; }
        List<net.minecraft.util.FormattedCharSequence> lines = new ArrayList<>();
        for (RoundNet.Warning w : p.warnings()) lines.addAll(font.split(Component.literal("! ").append(Component.translatable(w.key(), w.arg())), rightW()));
        int room = noticeTicks > 0 ? 2 : 3;
        // More than fits: page through them slowly.
        int page = lines.size() <= room ? 0 : (int) (System.currentTimeMillis() / 3000 % ((lines.size() + room - 1) / room));
        for (int i = 0; i < room && page * room + i < lines.size(); i++) g.drawString(font, lines.get(page * room + i), x, y + i * 10, Ui.AMBER, false);
    }

    private void footer(GuiGraphics g, RoundNet.Panel p, int mx, int my) {
        int x = rightX(), y = footY(), rw = rightW();
        if (!host()) { Ui.centered(g, RoundHud.tr("panel.dontmove.waiting"), x + rw / 2, y + 7, Ui.DIM | 0xFF000000); return; }
        int dw = font.width(RoundHud.tr("panel.dontmove.reset")) + 12, sx = x + dw + 4, sw = rw - dw - 4;
        button(g, x, y, dw, 22, "panel.dontmove.reset", Ui.DIM | 0xFF000000, mx, my, () -> { pending.clear(); RoundClientNet.send(RoundNet.Op.RESET); });
        boolean hot = mx >= sx && mx < sx + sw && my >= y && my < y + 22;
        float pulse = 0.5f + 0.5f * Mth.sin(System.currentTimeMillis() % 100000 / 420f);
        g.fillGradient(sx, y, sx + sw, y + 22, hot ? 0xF052F08A : RoundHud.alpha(0xFF2CB868, 0.75f + 0.2f * pulse), hot ? 0xF02CB868 : 0xC0157A45);
        RoundHud.big(g, RoundHud.tr(p.roster().size() == 1 ? "panel.dontmove.start_trial" : "panel.dontmove.start"), sx + sw / 2f, y + 6, 1.3f, sw - 8, 0xFFFFFFFF);
        buttons.add(new Button(sx, y, sw, 22, () -> { RoundClientNet.sound("round.ui_start", 1); RoundClientNet.send(RoundNet.Op.START); }));
    }

    private void button(GuiGraphics g, int x, int y, int w, int h, String key, int color, int mx, int my, Runnable r) {
        boolean hot = mx >= x && mx < x + w && my >= y && my < y + h;
        g.fill(x, y, x + w, y + h, hot ? 0x605FE8F0 : 0x60182840);
        Ui.centered(g, RoundHud.tr(key), x + w / 2, y + (h - 8) / 2, hot ? Ui.INK | 0xFF000000 : color);
        buttons.add(new Button(x, y, w, h, r));
    }

    // ---- input

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (name.visible && name.mouseClicked(mx, my, button)) { setFocused(name); return true; }
        setFocused(null);
        if (button != 0) return false;
        UUID asked = promote;
        for (Button b : List.copyOf(buttons)) if (b.hit(mx, my)) {
            b.action.run();
            if (Objects.equals(asked, promote)) promote = null;
            if (dragging == null) RoundClientNet.sound("round.ui_click", 1);
            return true;
        }
        promote = null;
        return false;
    }

    @Override public boolean mouseDragged(double mx, double my, int button, double dx, double dy) { drag(mx); return dragging != null; }

    @Override public boolean mouseReleased(double mx, double my, int button) {
        if (dragging == null) return super.mouseReleased(mx, my, button);
        Setting s = dragging;
        dragging = null;
        set(s, pending.getOrDefault(s, s.def));
        return true;
    }

    @Override public boolean mouseScrolled(double mx, double my, double dx, double dy) { if (tab.equals(PRESETS)) presetScroll -= (int) Math.signum(dy); return true; }

    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (getFocused() == name) {
            if (key == InputConstants.KEY_RETURN && host()) { RoundClientNet.send(RoundNet.Op.PRESET_SAVE, name.getValue(), 0); return true; }
            return super.keyPressed(key, scan, mods);
        }
        if (InputConstants.getKey(key, scan).getDisplayName().getString().equalsIgnoreCase(Inputs.keyName.apply(InputContext.Action.HOST))) { onClose(); return true; }
        return super.keyPressed(key, scan, mods);
    }
}

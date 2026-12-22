package com.dontmove.round.client;

import com.dontmove.client.ui.Ui;
import com.dontmove.core.Stat;
import com.dontmove.round.RoundNet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Lifetime records: pick a statistic on the left, see the ranking on the right. */
final class LeaderboardScreen extends Screen {
    private static final Stat[] STATS = Stat.values();
    private final RoundNet.Leaderboard data;
    private Stat sort = Stat.WINS_CITIZEN;
    private List<RoundNet.Rank> rows = List.of();
    private int statScroll, rowScroll;

    LeaderboardScreen(RoundNet.Leaderboard data) {
        super(Component.translatable("board.dontmove.title"));
        this.data = data;
        choose(data.ranks().stream().anyMatch(r -> r.stat(Stat.WINS_CITIZEN) > 0) ? Stat.WINS_CITIZEN : Stat.ROUNDS);
    }

    private void choose(Stat s) { sort = s; rowScroll = 0; rows = data.ranks().stream().filter(r -> r.stat(s) > 0).sorted(Comparator.comparingDouble((RoundNet.Rank r) -> r.stat(s)).reversed()).limit(10).toList(); }

    private int w() { return Math.min(width - 12, 460); }
    private int h() { return Math.min(height - 12, 260); }
    private int x0() { return (width - w()) / 2; }
    private int y0() { return (height - h()) / 2; }
    private int listW() { return Mth.clamp(w() * 38 / 100, 104, 170); }
    private int bodyY() { return y0() + 24; }
    private int bodyH() { return h() - 24 - 16; }

    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) { g.fill(0, 0, width, height, 0x60040810); }

    @Override public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int x = x0(), y = y0(), by = bodyY(), bh = bodyH();
        Ui.panel(g, x, y, w(), h());
        Ui.text(g, getTitle().getString(), x + 8, y + 8, Ui.CYAN);
        g.fill(x, by - 3, x + w(), by - 2, Ui.LINE);
        g.enableScissor(x, by, x + listW(), by + bh);
        for (int i = 0; i < STATS.length; i++) {
            int yy = by + i * 13 - statScroll;
            boolean hot = mx >= x + 3 && mx < x + listW() && my >= yy && my < yy + 13 && my >= by && my < by + bh;
            if (STATS[i] == sort) g.fill(x + 3, yy, x + listW(), yy + 13, 0x505FE8F0); else if (hot) g.fill(x + 3, yy, x + listW(), yy + 13, 0x285FE8F0);
            Ui.text(g, font.plainSubstrByWidth(RoundHud.label(STATS[i]), listW() - 12), x + 8, yy + 3, STATS[i] == sort ? Ui.INK | 0xFF000000 : Ui.DIM | 0xFF000000);
        }
        g.disableScissor();
        int rx = x + listW() + 6, rw = w() - listW() - 12;
        if (rows.isEmpty()) RoundHud.big(g, RoundHud.tr("board.dontmove.empty"), rx + rw / 2f, by + bh / 2f - 4, 1, rw, Ui.DIM | 0xFF000000);
        g.enableScissor(rx, by, rx + rw, by + bh);
        double top = rows.isEmpty() ? 1 : rows.get(0).stat(sort);
        for (int i = 0; i < rows.size(); i++) {
            RoundNet.Rank r = rows.get(i);
            int yy = by + i * 20 - rowScroll;
            g.fill(rx, yy, rx + rw, yy + 18, 0x40101C30);
            g.fill(rx, yy, rx + Math.round((float) (rw * r.stat(sort) / top)), yy + 18, i == 0 ? 0x38FFC95C : 0x285FE8F0);
            Ui.text(g, String.valueOf(i + 1), rx + 4, yy + 5, i == 0 ? Ui.AMBER : Ui.DIM | 0xFF000000);
            PlayerFaceRenderer.draw(g, Minecraft.getInstance().getSkinManager().getInsecureSkin(new com.mojang.authlib.GameProfile(r.id(), r.name())), rx + 17, yy + 3, 12);
            String v = RoundHud.value(sort, r.stat(sort));
            Ui.text(g, v, rx + rw - 5 - font.width(v), yy + 5, Ui.INK | 0xFF000000);
            int won = r.awards().values().stream().mapToInt(Integer::intValue).sum(), room = rw - 44 - font.width(v);
            String name = font.plainSubstrByWidth(r.name(), room), extra = won > 0 ? "  " + RoundHud.tr("board.dontmove.awards", won) : "";
            Ui.text(g, name, rx + 34, yy + 5, Ui.INK | 0xFF000000);
            if (font.width(name + extra) <= room) Ui.text(g, extra, rx + 34 + font.width(name), yy + 5, Ui.DIM);
        }
        g.disableScissor();
        if (!data.last().isEmpty()) {
            String last = RoundHud.tr("board.dontmove.last", RoundHud.tr("results.dontmove.cause." + data.last().toLowerCase(Locale.ROOT)));
            Ui.text(g, font.plainSubstrByWidth(last, w() - 16), x + 8, y + h() - 12, Ui.DIM | 0xFF000000);
        }
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (mx >= x0() && mx < x0() + listW() && my >= bodyY() && my < bodyY() + bodyH()) {
            int i = (int) (my - bodyY() + statScroll) / 13;
            if (i >= 0 && i < STATS.length) { choose(STATS[i]); RoundClientNet.sound("round.ui_click", 1); }
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (mx < x0() + listW()) statScroll = Mth.clamp(statScroll - (int) (dy * 13), 0, Math.max(0, STATS.length * 13 - bodyH()));
        else rowScroll = Mth.clamp(rowScroll - (int) (dy * 20), 0, Math.max(0, rows.size() * 20 - bodyH()));
        return true;
    }

    @Override public boolean isPauseScreen() { return false; }
}

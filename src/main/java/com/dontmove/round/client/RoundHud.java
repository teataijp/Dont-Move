package com.dontmove.round.client;

import com.dontmove.client.ClientState;
import com.dontmove.client.InputContext;
import com.dontmove.client.Inputs;
import com.dontmove.client.ui.Ui;
import com.dontmove.core.*;
import com.dontmove.round.Awards;
import com.dontmove.round.RoundNet;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Role reveal, results, loading fades, final-minute timer and observer hints. */
final class RoundHud {
    private static final int CRIMSON = 0xFFFF2E4A;
    private static final int REVEAL_WAIT = 54, REVEAL_FADE = 6, SHOW = 60, STATS = 80;
    private static final Stat[] SHOWN = {Stat.TICKS_SURVIVED, Stat.OBJECTIVES, Stat.ELIMS_CITIZEN, Stat.ELIMS_ALIEN, Stat.DAMAGE_DEALT, Stat.DAMAGE_RECEIVED, Stat.SHOTS, Stat.HITS,
            Stat.THROWS, Stat.GRABS, Stat.RESCUES, Stat.ALIEN_TICKS, Stat.RAGDOLL_TICKS, Stat.SECONDARY_HITS, Stat.DISTANCE, Stat.SPEAKING_TICKS};

    private RoundHud() {}

    static String tr(String key, Object... args) { return Component.translatable(key, args).getString(); }
    static String clock(int ticks) { int s = Math.max(0, (ticks + 19) / 20); return s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60; }
    static String number(double v) { return Math.abs(v - Math.rint(v)) < 0.05 || v >= 100 ? String.valueOf(Math.round(v)) : String.format(Locale.ROOT, "%.1f", v); }
    static String value(Stat s, double v) { return s.name().contains("TICKS") ? clock((int) v) : s == Stat.DISTANCE || s == Stat.THROW_TRAVEL ? number(v) + " m" : number(v); }
    static String label(Stat s) { return tr("stat.dontmove." + s.name().toLowerCase(Locale.ROOT)); }
    static int alpha(int color, float a) { return (color & 0xFFFFFF) | Math.max(0, Math.min(255, Math.round((color >>> 24) * a))) << 24; }

    /** Centred text at a scale, shrunk to fit maxWidth. Vanilla treats an alpha below 4 as opaque, so nearly invisible text is skipped. */
    static void big(GuiGraphics g, String s, float cx, float y, float scale, int maxWidth, int color) {
        if (color >>> 24 < 5) return;
        scale = Math.min(scale, maxWidth / (float) Math.max(1, Ui.font().width(s)));
        g.pose().pushPose();
        g.pose().translate(cx, y, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(Ui.font(), s, -Ui.font().width(s) / 2, 0, color, false);
        g.pose().popPose();
    }

    // ---- small contextual elements

    static void contextual(GuiGraphics g, DeltaTracker dt) {
        if (!ClientState.station || ClientState.phase != RoundPhase.ACTIVE) return;
        int w = g.guiWidth();
        int left = ClientState.remainingTicks;
        // The held map carries its own clock.
        if (left <= 1200 && !com.dontmove.client.ui.MapHud.isOpen()) {
            float in = Mth.clamp((1200 - left) / 10f, 0, 1);
            String t = left <= 200 ? String.format(Locale.ROOT, "%.1f", left / 20f) : clock(left);
            int color = left <= 200 ? CRIMSON : left <= 600 ? Ui.AMBER : Ui.INK;
            int y = Math.round(-26 + 32 * in);
            Ui.panel(g, w / 2 - 34, y, 68, 26);
            big(g, t, w / 2f, y + 4, 1.6f, 60, color);
            Ui.bar(g, w / 2 - 30, y + 20, 60, 2, left / 1200f, color);
        }
        if (Minecraft.getInstance().screen != null) return;
        String key = Inputs.keyName.apply(InputContext.Action.HOST);
        int y = left <= 1200 ? 38 : 8;
        if (!RoundClientNet.participant && !ClientState.ghost || !ClientState.alive && !ClientState.ghost) Ui.prompt(g, key, Component.translatable("hint.dontmove.observe"), w / 2, y);
        else if (ClientState.ghost && ghostAge < 200) {
            Ui.prompt(g, Inputs.keyName.apply(InputContext.Action.JUMP) + " " + tr("hint.dontmove.twice"), Component.translatable("hint.dontmove.fly"), w / 2, y);
            Ui.prompt(g, key, Component.translatable("hint.dontmove.shuttle"), w / 2, y + 18);
        } else if (ClientState.trial && ClientState.activeTicks < 200) Ui.prompt(g, key, Component.translatable("hint.dontmove.exit_trial"), w / 2, y);
    }
    private static int ghostAge;
    static void tick() { ghostAge = ClientState.ghost ? ghostAge + 1 : 0; }

    // ---- fullscreen

    static void fullscreen(GuiGraphics g, DeltaTracker dt) {
        if (!RoundClientNet.fullscreen()) return;
        int w = g.guiWidth(), h = g.guiHeight();
        float pt = dt.getGameTimeDeltaPartialTick(false), age = RoundClientNet.phaseAge + pt;
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        switch (ClientState.phase) {
            case PREPARING -> loading(g, w, h, Math.min(1, age / 6), age, "round.dontmove.boarding");
            case RESETTING -> loading(g, w, h, 1, age, "round.dontmove.returning");
            case REVEAL -> reveal(g, w, h, age, RoundClientNet.phaseLeft - pt);
            case RESULTS -> { if (RoundClientNet.resultsAge() + pt < 0) verdict(g, w, h, RoundClientNet.verdictAge() + pt); else results(g, w, h, RoundClientNet.resultsAge() + pt); }
            default -> {}
        }
        g.pose().popPose();
    }

    private static void loading(GuiGraphics g, int w, int h, float cover, float age, String key) {
        g.fill(0, 0, w, h, alpha(0xFF04070D, cover));
        // Usually over in a few ticks; words only appear when it takes long enough to read them.
        float a = Mth.clamp((age - 8) / 8, 0, 1);
        if (a <= 0) return;
        big(g, tr(key), w / 2f, h / 2f - 5, 1.4f, w - 30, alpha(Ui.DIM | 0xFF000000, a));
        float p = (System.currentTimeMillis() % 1400) / 1400f;
        int bar = Math.min(160, w / 2), x = w / 2 - bar / 2, seg = bar / 4, at = Math.round((bar + seg) * p) - seg;
        g.fill(x, h / 2 + 14, x + bar, h / 2 + 15, alpha(0x30FFFFFF, a));
        g.fill(x + Math.max(0, at), h / 2 + 14, x + Math.min(bar, Math.max(0, at + seg)), h / 2 + 15, alpha(Ui.CYAN, a));
    }

    /** Layout, timing and line count are the same for both roles; only the words and the colour differ. left counts down to the shared end. */
    private static void reveal(GuiGraphics g, int w, int h, float t, float left) {
        Role role = ClientState.role;
        float out = Mth.clamp(left / REVEAL_FADE, 0, 1), in = Mth.clamp((t - 5) / 9, 0, 1), ease = 1 - (1 - in) * (1 - in) * (1 - in);
        g.fill(0, 0, w, h, alpha(0xFF04060B, out));
        if (role == null) return;
        boolean alien = role == Role.ALIEN;
        int color = alien ? CRIMSON : Ui.CYAN;
        String key = "reveal.dontmove." + (alien ? "alien" : "citizen");
        float a = in * out;
        int half = h / 2;
        g.fillGradient(0, half - h / 3, w, half, alpha(color, 0), alpha(color, 0.20f * a));
        g.fillGradient(0, half, w, half + h / 3, alpha(color, 0.20f * a), alpha(color, 0));
        int line = Math.round(w * 0.42f * ease);
        g.fill(w / 2 - line, half - h / 7, w / 2 + line, half - h / 7 + 1, alpha(color, a));
        g.fill(w / 2 - line, half + h / 7, w / 2 + line, half + h / 7 + 1, alpha(color, a));
        float scale = Math.min(w / 62f, h / 34f) * (1.12f - 0.12f * ease);
        big(g, tr(key), w / 2f, half - 4 * scale, scale, Math.round(w * 0.8f), alpha(color, a));
        float small = Math.max(1, Math.min(1.6f, h / 260f)), late = Mth.clamp((t - 16) / 8, 0, 1) * out;
        big(g, tr(key + ".goal"), w / 2f, half + h / 7f + 10, small, w - 24, alpha(Ui.INK | 0xFF000000, late));
        big(g, tr(key + ".lock", clock(ClientState.lockTicks)), w / 2f, half + h / 7f + 12 + 12 * small, small, w - 24, alpha(color, late));
        if (t >= REVEAL_WAIT + 4 && left > REVEAL_FADE) { // somebody's deck is still being drawn
            int done = Docking.percent();
            big(g, tr("reveal.dontmove.docking") + (done < 0 || done >= 100 ? "" : " " + done + "%"), w / 2f, h - 18, 1, w - 24, alpha(0xFF9FB4C8, Mth.clamp((t - REVEAL_WAIT - 4) / 8, 0, 1)));
        }
    }

    private static String title(RoundNet.Results r) {
        return r.trial() ? tr(r.cause() == com.dontmove.round.Victory.Cause.FINAL_OBJECTIVE ? "results.dontmove.trial" : "results.dontmove.trial_over")
                : tr(r.cause().winner == Role.ALIEN ? "results.dontmove.aliens" : "results.dontmove.citizens");
    }

    /** The world fades to black, then the winners stand alone on the screen before the results. */
    private static void verdict(GuiGraphics g, int w, int h, float t) {
        RoundNet.Results r = RoundClientNet.results;
        int close = com.dontmove.round.RoundEngine.CLOSE_TICKS;
        float dark = Mth.clamp(t / (close - 3), 0, 1);
        g.fill(0, 0, w, h, alpha(0xFF000000, dark * dark * (3 - 2 * dark)));
        if (r == null || r.cause().winner == null || t < close) return;
        float end = com.dontmove.round.RoundEngine.verdict(r.cause()), in = Mth.clamp((t - close - 4) / 10, 0, 1), out = Mth.clamp((end - t) / 8, 0, 1), a = in * out, ease = 1 - (1 - in) * (1 - in) * (1 - in);
        int color = r.cause().winner == Role.ALIEN ? CRIMSON : Ui.CYAN, half = h / 2;
        g.fillGradient(0, half - h / 3, w, half, alpha(color, 0), alpha(color, .22f * a));
        g.fillGradient(0, half, w, half + h / 3, alpha(color, .22f * a), alpha(color, 0));
        int line = Math.round(w * .42f * ease), gap = h / 7;
        g.fill(w / 2 - line, half - gap, w / 2 + line, half - gap + 1, alpha(color, a));
        g.fill(w / 2 - line, half + gap, w / 2 + line, half + gap + 1, alpha(color, a));
        float scale = Math.min(w / 80f, h / 34f) * (1.15f - .15f * ease + (t - close) * .0006f);
        big(g, title(r), w / 2f, half - 4 * scale, scale, Math.round(w * .84f), alpha(color, a));
        float late = Mth.clamp((t - close - 20) / 10, 0, 1) * out, small = Math.max(1, Math.min(1.6f, h / 260f));
        big(g, tr("results.dontmove.cause." + r.cause().name().toLowerCase(Locale.ROOT)), w / 2f, half + gap + 10, small, w - 24, alpha(Ui.INK | 0xFF000000, late));
    }

    private static void results(GuiGraphics g, int w, int h, float t) {
        RoundNet.Results r = RoundClientNet.results;
        g.fill(0, 0, w, h, 0xFF000000 | 0x04070D);
        if (r == null) return;
        Role winner = r.cause().winner;
        int color = winner == null ? Ui.INK | 0xFF000000 : winner == Role.ALIEN ? CRIMSON : Ui.CYAN;
        g.fillGradient(0, 0, w, h / 2, alpha(color, 0.16f), alpha(color, 0));
        String title = title(r);
        float in = Mth.clamp(t / 6, 0, 1), scale = Mth.clamp(h / 100f, 2, 4.5f);
        big(g, title, w / 2f, 10, scale, w - 40, alpha(color, in));
        int y = Math.round(14 + 9 * scale);
        String why = tr("results.dontmove.cause." + r.cause().name().toLowerCase(Locale.ROOT));
        big(g, r.trial() ? why + " · " + tr("results.dontmove.unranked") : why + " · " + clock(r.ticks()), w / 2f, y, 1, w - 20, alpha(Ui.INK | 0xFF000000, in));
        y += 16;
        if (t < SHOW) lineup(g, r, w, h, y, t);
        else if (t < SHOW + STATS) stats(g, r, w, h, y, t - SHOW);
        else awards(g, r, w, h, y, t - SHOW - STATS);
        // Progress through the ten seconds, so nobody wonders when it ends.
        g.fill(0, h - 2, Math.round(w * Mth.clamp(t / 200, 0, 1)), h, alpha(color, 0.7f));
    }

    private static void lineup(GuiGraphics g, RoundNet.Results r, int w, int h, int top, float t) {
        int n = r.lines().size(), rows = n > 6 ? 2 : 1, per = (n + rows - 1) / rows;
        if (n == 0) return;
        int rowH = (h - top - 8) / rows;
        float slot = Math.min((w - 12f) / per, 90), size = Math.min((rowH - 24) / 2.05f, slot * 0.8f);
        for (int i = 0; i < n; i++) {
            RoundNet.Line l = r.lines().get(i);
            int row = i / per, count = Math.min(per, n - row * per);
            float x = w / 2f + (i % per - (count - 1) / 2f) * slot;
            int feet = top + row * rowH + rowH - 24;
            float in = Mth.clamp((t - i * 0.8f) / 5, 0, 1);
            if (in <= 0) continue;
            boolean known = t >= Lineup.CHANGE, alien = known && l.role() == Role.ALIEN;
            int tone = alien ? CRIMSON : known ? Ui.CYAN : Ui.INK | 0xFF000000;
            g.fillGradient(Math.round(x - slot * 0.44f), feet - Math.round(size * 1.9f), Math.round(x + slot * 0.44f), feet + 1, alpha(tone, 0), alpha(tone, alien ? 0.38f : 0.13f));
            Lineup.draw(g, i, x, feet + (1 - in) * 8, size, slot, t);
            g.pose().pushPose();
            g.pose().translate(0, 0, 150);
            big(g, l.profile().getName(), x, feet + 4, 1, Math.round(slot - 4), alpha(l.alive() ? Ui.INK | 0xFF000000 : 0xFF8A97A8, in));
            if (known) big(g, tr("reveal.dontmove." + (alien ? "alien" : "citizen")) + (l.alive() ? "" : " · " + tr("results.dontmove.lost")), x, feet + 14, 0.8f, Math.round(slot - 4), tone);
            g.pose().popPose();
        }
    }

    private static void stats(GuiGraphics g, RoundNet.Results r, int w, int h, int top, float t) {
        var me = Minecraft.getInstance().player == null ? null : Minecraft.getInstance().player.getUUID();
        RoundNet.Line own = null;
        for (RoundNet.Line l : r.lines()) if (l.profile().getId().equals(me)) own = l;
        List<Stat> stats = new ArrayList<>();
        for (Stat s : SHOWN) if (total(r, own, s) > 0) stats.add(s);
        int rowH = 14, body = h - top - 34, max = Math.max(1, body / rowH) * 2;
        if (stats.size() > max) stats = stats.subList(0, max);
        int pw = Math.min(w - 16, 400), x0 = w / 2 - pw / 2, rows = (stats.size() + 1) / 2, col = pw / 2;
        big(g, tr(own == null ? "results.dontmove.crew_round" : "results.dontmove.your_round"), w / 2f, top, 1.2f, pw, Ui.INK | 0xFF000000);
        int y = top + 16;
        Ui.panel(g, x0, y, pw, Math.max(1, rows) * rowH + 8);
        for (int i = 0; i < stats.size(); i++) {
            float in = Mth.clamp((t - i * 1.5f) / 14, 0, 1), ease = 1 - (1 - in) * (1 - in);
            int x = x0 + (i % 2) * col + 6, yy = y + 5 + i / 2 * rowH;
            double full = total(r, own, stats.get(i));
            String v = value(stats.get(i), in < 1 ? Math.floor(full * ease) : full), name = label(stats.get(i));
            Ui.text(g, Ui.font().plainSubstrByWidth(name, col - 18 - Ui.font().width(v)), x, yy, Ui.DIM | 0xFF000000);
            Ui.text(g, v, x + col - 12 - Ui.font().width(v), yy, Ui.INK | 0xFF000000);
        }
    }

    private static double total(RoundNet.Results r, RoundNet.Line own, Stat s) {
        if (own != null) return own.stat(s);
        double v = 0;
        for (RoundNet.Line l : r.lines()) v = s == Stat.TICKS_SURVIVED ? Math.max(v, l.stat(s)) : v + l.stat(s);
        return v;
    }

    private static int heard;
    private static void awards(GuiGraphics g, RoundNet.Results r, int w, int h, int top, float t) {
        big(g, tr("results.dontmove.awards"), w / 2f, top, 1.2f, w - 20, Ui.AMBER);
        int n = r.awards().size(), y0 = top + 16;
        if (n == 0) { big(g, tr("results.dontmove.no_awards"), w / 2f, y0 + 14, 1, w - 20, Ui.DIM | 0xFF000000); return; }
        int cardH = Mth.clamp((h - y0 - 8) / n - 4, 20, 32), pw = Math.min(w - 16, 340);
        if (t < 2) heard = 0;
        for (int i = 0; i < n; i++) {
            float in = Mth.clamp((t - i * 7) / 5, 0, 1);
            if (in <= 0) continue;
            if (heard <= i) { heard = i + 1; RoundClientNet.sound("round.award", 1 + i * 0.06f); }
            RoundNet.Given a = r.awards().get(i);
            if (a.award() < 0 || a.award() >= Awards.Kind.values().length || a.player() < 0 || a.player() >= r.lines().size()) continue;
            Awards.Kind kind = Awards.Kind.values()[a.award()];
            RoundNet.Line l = r.lines().get(a.player());
            int x = w / 2 - pw / 2 + Math.round((1 - in) * (1 - in) * 60), y = y0 + i * (cardH + 4), face = cardH - 6;
            Ui.panel(g, x, y, pw, cardH);
            g.fill(x, y, x + 2, y + cardH, Ui.AMBER);
            PlayerFaceRenderer.draw(g, Minecraft.getInstance().getSkinManager().getInsecureSkin(l.profile()), x + 6, y + 3, face);
            int tx = x + face + 12, room = pw - face - 18, ty = y + cardH / 2 - 9;
            String name = l.profile().getName();
            Ui.text(g, Ui.font().plainSubstrByWidth(tr(kind.key()), room - Ui.font().width(name) - 6), tx, ty, Ui.AMBER);
            Ui.text(g, name, x + pw - 6 - Ui.font().width(name), ty, Ui.INK | 0xFF000000);
            String desc = tr(kind.key() + ".desc", number(a.value()));
            Ui.text(g, Ui.font().plainSubstrByWidth(desc, room), tx, ty + 10, Ui.DIM | 0xFF000000);
        }
    }
}

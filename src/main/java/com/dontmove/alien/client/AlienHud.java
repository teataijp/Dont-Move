package com.dontmove.alien.client;

import com.dontmove.alien.Vents;
import com.dontmove.client.ClientState;
import com.dontmove.client.InputContext.Action;
import com.dontmove.client.Inputs;
import com.dontmove.client.ui.Ui;
import com.dontmove.core.Form;
import com.dontmove.core.Role;
import com.dontmove.core.Struggle;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Contextual HUD: ability tiles and hearing glow for the creature, a private morph tile for disguised aliens, the escape meter. */
final class AlienHud {
    private static int readyFor;
    private static long readyTick;
    private AlienHud() {}

    static void draw(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (!AlienViews.station || p == null || mc.options.hideGui || !ClientState.living()) return;
        int w = g.guiWidth(), h = g.guiHeight();
        float partial = delta.getGameTimeDeltaPartialTick(false);
        if (ClientState.captures.containsKey(p.getUUID())) { captive(g, p, w, h, partial); return; }
        if (ClientState.role != Role.ALIEN) return;
        AlienView v = AlienViews.me();
        boolean beast = v != null && v.form != Form.HUMAN;
        if (AlienVision.active()) senses(g, w, h, p.tickCount + partial);
        if (beast) abilities(g, v, w, h); else disguised(g, p, w, h);
        prompts(g, p, v, w, h);
    }

    private static void prompts(GuiGraphics g, LocalPlayer p, AlienView v, int w, int h) {
        int y = h / 2 + 34;
        if (v != null && v.path != null) { if (v.path.kind() == com.dontmove.alien.VentPath.Kind.DROP && AlienViews.timers[1] == 0) prompt(g, Action.USE, "drop_grab", w, y); return; }
        if (v != null && (v.tail >= 0 || v.transition())) return;
        if (v != null && v.holding != null) {
            prompt(g, Action.ATTACK, "throw", w, y);
            Ui.bar(g, w / 2 - 40, y + 19, 80, 3, AlienViews.meter / (float) Struggle.NEEDED, Ui.RED);
            return;
        }
        if (v != null && v.vent) { if (Vents.below(p) != null) prompt(g, Action.VENT, v.creature() ? "vent_drop" : "vent_climb", w, y); return; }
        if (Vents.above(p) != null) prompt(g, Action.VENT, "vent_enter", w, y);
        else if (v != null && v.surface != null && v.actTick > 200) return;
        else if (v != null && v.form == Form.CREATURE && v.surface == null && nearWall(p)) prompt(g, Action.JUMP, "attach", w, y);
    }

    private static int wallTick;
    private static boolean wall;
    private static boolean nearWall(LocalPlayer p) {
        if (Math.abs(p.tickCount - wallTick) >= 5) { wallTick = p.tickCount; wall = p.getXRot() < 25 && com.dontmove.alien.SurfaceMover.attach(p) != null; }
        return wall;
    }

    private static void prompt(GuiGraphics g, Action a, String key, int w, int y) { Ui.prompt(g, Inputs.keyName.apply(a), Component.translatable("dontmove.alien." + key), w / 2, y); }

    private static void abilities(GuiGraphics g, AlienView v, int w, int h) {
        String atk = Inputs.keyName.apply(Action.ATTACK), tail = Inputs.keyName.apply(Action.TAIL);
        Object[][] tiles = {{hold(atk), "lunge", 0}, {Inputs.keyName.apply(Action.USE), "grab", 1}, {tail, "stab", 2}, {hold(tail), "sweep", 3},
                {Inputs.keyName.apply(Action.LISTEN), "listen", 4}, {Inputs.keyName.apply(Action.MORPH), "revert", 5}};
        int total = -4, y = h - 64;
        for (Object[] t : tiles) total += tileWidth((String) t[0]) + 4;
        int x = w / 2 - total / 2;
        boolean busy = v.transition() || v.vent;
        for (Object[] t : tiles) {
            int i = (int) t[2], left = AlienViews.timers[i];
            int tw = tileWidth((String) t[0]);
            tile(g, x, y, tw, (String) t[0], (String) t[1], left, AlienViews.timerSpan[i], i == 4 && ClientState.listenTicks > 0, busy && i < 5);
            x += tw + 4;
        }
        if (ClientState.listenTicks > 0) {
            Ui.bar(g, w / 2 - 60, y - 12, 120, 3, ClientState.listenTicks / 100f, Ui.CYAN);
            Ui.centered(g, Component.translatable("dontmove.alien.listening").getString(), w / 2, y - 24, Ui.CYAN);
        }
    }

    private static String hold(String key) { return Component.translatable("dontmove.alien.hold", key).getString(); }
    private static int tileWidth(String key) { return Math.max(46, Ui.font().width(key) + 10); }

    private static void tile(GuiGraphics g, int x, int y, int w, String key, String name, int left, int span, boolean on, boolean off) {
        Ui.panel(g, x, y, w, 24);
        if (left > 0) g.fill(x, y + 23 - Math.round(22f * left / Math.max(span, left)), x + w, y + 23, 0x50FF4B62);
        int c = on ? Ui.CYAN : left > 0 || off ? Ui.DIM : Ui.INK;
        String n = left > 0 ? time(left) : Component.translatable("dontmove.alien." + name).getString();
        Ui.centered(g, key, x + w / 2, y + 3, left > 0 && AlienViews.denied > 0 && name.equals("revert") ? Ui.RED : Ui.DIM);
        Ui.centered(g, n, x + w / 2, y + 13, c);
    }

    private static String time(int ticks) { return ticks >= 200 ? Integer.toString((ticks + 19) / 20) : String.format(java.util.Locale.ROOT, "%.1f", ticks / 20f); }

    /** Private to the alien: how long until the change is possible, and a brief note when it is. */
    private static void disguised(GuiGraphics g, LocalPlayer p, int w, int h) {
        int left = AlienViews.timers[5];
        if (left > 0) readyFor = 0; else if (readyFor == 0) { readyFor = 1; readyTick = p.tickCount; }
        boolean recent = p.tickCount - readyTick < 80 && p.tickCount >= readyTick;
        if (left > 200 && AlienViews.denied == 0 || left == 0 && !recent) return;
        tile(g, 10, h - 34, tileWidth(Inputs.keyName.apply(Action.MORPH)) + 4, Inputs.keyName.apply(Action.MORPH), "morph", left, AlienViews.timerSpan[5], left == 0, false);
    }

    /** Cool, darker edges that brighten for a moment with every sound. The centre of the picture is never touched. */
    private static void senses(GuiGraphics g, int w, int h, float t) {
        float k = AlienVision.heard;
        int rgb = Mth.lerpInt(k, 0x06, 0x1E) << 16 | Mth.lerpInt(k, 0x10, 0x5C) << 8 | Mth.lerpInt(k, 0x18, 0x66);
        float breath = 0.9f + 0.1f * Mth.sin(t * 0.06f);
        int a = Math.round((ClientState.listenTicks > 0 ? 190 : 150) * breath), depth = Math.round(h * 0.2f), side = Math.round(w * 0.12f), steps = 12;
        g.fillGradient(0, 0, w, depth, a << 24 | rgb, rgb);
        g.fillGradient(0, h - depth, w, h, rgb, a << 24 | rgb);
        for (int i = 0; i < steps; i++) {
            float f = 1 - (i + 0.5f) / steps;
            int c = Math.round(a * f * f) << 24 | rgb, x0 = side * i / steps, x1 = side * (i + 1) / steps;
            g.fill(x0, 0, x1, h, c);
            g.fill(w - x1, 0, w - x0, h, c);
        }
    }

    private static void captive(GuiGraphics g, LocalPlayer p, int w, int h, float partial) {
        int x = w / 2 - 70, y = h / 2 + 40;
        Ui.panel(g, x - 26, y - 6, 192, 34);
        Ui.bar(g, x, y, 140, 6, AlienViews.meter / (float) Struggle.NEEDED, Ui.AMBER);
        boolean left = AlienViews.meterSide != -1;
        key(g, x - 20, y - 2, Inputs.keyName.apply(Action.LEFT), left);
        key(g, x + 146, y - 2, Inputs.keyName.apply(Action.RIGHT), AlienViews.meterSide != 1);
        Ui.centered(g, Component.translatable("dontmove.alien.struggle").getString(), w / 2, y + 13, Ui.INK);
    }

    private static void key(GuiGraphics g, int x, int y, String k, boolean next) {
        g.fill(x, y, x + 14, y + 12, next ? 0xC0FFC95C : 0x60203040);
        Ui.centered(g, k.length() > 2 ? k.substring(0, 1) : k, x + 7, y + 2, next ? 0xFF101820 : Ui.DIM);
    }
}

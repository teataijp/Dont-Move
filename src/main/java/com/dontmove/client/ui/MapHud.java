package com.dontmove.client.ui;

import com.dontmove.client.ClientState;
import com.dontmove.client.InputContext;
import com.dontmove.client.render.Compat;
import com.dontmove.core.Room;
import com.dontmove.core.RoundPhase;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The held Tab map. A HUD layer, not a screen: the world keeps running, movement and look stay live. Shows only the deck,
 * room names, unfinished task positions, the checklist, the clock and the viewer. Never players, items or bodies.
 */
public final class MapHud implements InputContext {
    static final MapHud INSTANCE = new MapHud();
    private MapHud() {}

    private boolean open;
    private int idle;
    private final MapView view = new MapView();
    private com.dontmove.core.Layout laidMap;
    private int laidW, laidH; private double laidScale;
    private long drawn; private float lookYaw, lookPitch;
    private final List<MapView.Label> labels = new ArrayList<>();
    private final Vector3f a = new Vector3f(), b = new Vector3f();

    // Above incapacitated and captured: looking at the map changes nothing about those states.
    @Override public int priority() { return 950; }
    @Override public boolean active() {
        return Compat.onStation() && (ClientState.phase == RoundPhase.ACTIVE || ClientState.phase == RoundPhase.LOBBY) && Minecraft.getInstance().screen == null;
    }
    @Override public boolean press(Action k) { if (k != Action.MAP) return false; if (!open) { open = true; drawn = 0; } idle = 0; return true; }
    @Override public void hold(Action k, int ticks) { if (k == Action.MAP) idle = 0; }
    @Override public void release(Action k, int ticks) { if (k == Action.MAP) open = false; }

    public static boolean isOpen() { return INSTANCE.open; }

    void tick() {
        if (open && (++idle > 5 || !active())) open = false; // lost focus, opened a screen, changed phase
        if (Compat.onStation()) MapRenderer.prepare();
    }

    void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance(); LocalPlayer p = mc.player;
        if (!open || p == null || mc.options.hideGui || !active()) return;
        Window win = mc.getWindow(); double gs = win.getGuiScale(); int gw = g.guiWidth(), gh = g.guiHeight();
        draw(g, gw, gh, gs, delta.getGameTimeDeltaPartialTick(true), p, win.getHeight());
    }

    /** Separated from {@link #render} so the offline preview can drive it. */
    void draw(GuiGraphics g, int gw, int gh, double gs, float partial, LocalPlayer p, int windowH) {
        List<ClientState.TaskView> tasks = ClientState.tasks;
        List<ClientState.TaskView> pinned = new ArrayList<>(tasks); pinned.addAll(ClientState.taskMarks);
        if (com.dontmove.core.Layout.now() != laidMap || gw != laidW || gh != laidH || gs != laidScale) {
            view.layout(gw, gh, gs); laidW = gw; laidH = gh; laidScale = gs; laidMap = com.dontmove.core.Layout.now(); labels.clear();
            for (Room r : Room.values()) labels.add(new MapView.Label(r, Ui.font().width(r.title)));
        }
        long now = System.nanoTime(); float dt = drawn == 0 ? 0 : Math.min(.1f, (now - drawn) / 1e9f);
        if (p != null) {
            float yaw = p.getViewYRot(partial), pitch = p.getViewXRot(partial);
            if (drawn == 0) view.straighten(); else view.look(Mth.wrapDegrees(yaw - lookYaw), pitch - lookPitch, dt);
            lookYaw = yaw; lookPitch = pitch;
        }
        drawn = now;
        {
            List<float[]> pins = new ArrayList<>(); float s = pinScale();
            for (ClientState.TaskView t : pinned) if (!t.done()) { view.project((float) t.x(), (float) t.y(), (float) t.z(), a); pins.add(new float[]{a.x, a.y - 7.5f * s, 11 * s, 17 * s}); }
            view.place(labels, pins); for (MapView.Label l : labels) l.settle(dt);
            labels.sort(Comparator.comparingDouble(l -> -l.depth));
        }
        float time = (System.nanoTime() / 1_000_000 % 600_000) / 1000f;

        g.flush();
        boolean model = MapRenderer.draw((int) (view.x * gs), (int) (view.y * gs), (int) (view.w * gs), (int) (view.h * gs), windowH, view.matrix, view.turn(), time);
        if (!model && MapRenderer.flat()) flat(g);

        double px = 0, pz = 0, py = 64; float yaw = 0; Room here = null;
        if (p != null) { px = Mth.lerp(partial, p.xo, p.getX()); py = Mth.lerp(partial, p.yo, p.getY()); pz = Mth.lerp(partial, p.zo, p.getZ()); yaw = p.getViewYRot(partial); here = Room.at(px, pz); }

        for (MapView.Label l : labels) label(g, l, l.room == here);
        for (int i = 0; i < tasks.size(); i++) if (!tasks.get(i).done()) {
            taskDot(g, tasks.get(i), i + 1, time);
            for (ClientState.TaskView m : ClientState.taskMarks) if (m.id().equals(tasks.get(i).id())) taskDot(g, m, i + 1, time);
        }
        if (here != null) self(g, px, Mth.clamp(py, 60, 84), pz, yaw, time);

        clock(g);
        checklist(g, tasks, here == null);
    }

    private void label(GuiGraphics g, MapView.Label l, boolean here) {
        int c = Ui.legible(l.room.color);
        int x = Math.round(l.cx - l.w / 2), y = Math.round(l.cy - l.h / 2), w = Math.round(l.w), h = Math.round(l.h);
        g.fill(x, y, x + w, y + h, here ? 0xD0101A2C : 0x98080D1A);
        g.fill(x, y + h - 1, x + w, y + h, Ui.alpha(c, here ? 1 : .6f));
        if (here) { g.fill(x, y, x + w, y + 1, c); g.fill(x, y, x + 1, y + h, c); g.fill(x + w - 1, y, x + w, y + h, c); }
        Ui.scaled(g, l.room.title, l.cx, y + 1.5f * l.scale + .5f, l.scale, .5f, here ? 0xFFFFFFFF : c, false);
    }

    private float pinScale() { return Math.max(.75f, view.textScale) * 1.05f; }

    /** Red numbered disc on a stem that touches the exact spot; the number matches the checklist. */
    private void taskDot(GuiGraphics g, ClientState.TaskView t, int number, float time) {
        view.project((float) t.x(), (float) t.y(), (float) t.z(), a);
        float s = pinScale(), lift = 11 * s, r = 4.5f * s;
        float pulse = .5f + .5f * Mth.sin(time * 3.2f + number);
        rect(g, a.x - .5f * s, a.y - lift + r, a.x + .5f * s, a.y, Ui.alpha(Ui.RED, .9f));
        rect(g, a.x - 1.5f * s, a.y - .75f * s, a.x + 1.5f * s, a.y + .75f * s, Ui.RED);
        Ui.icon(g, Ui.Icon.DOT, a.x - r * 1.3f, a.y - lift - r * 1.3f, s * 1.3f, Ui.alpha(Ui.RED, .18f + .22f * pulse));
        Ui.icon(g, Ui.Icon.DOT, a.x - r, a.y - lift - r, s, Ui.RED);
        String n = Integer.toString(number); float ts = s * (n.length() > 1 ? .6f : .75f);
        Ui.scaled(g, n, a.x + ts * .5f, a.y - lift - 3.6f * ts, ts, .5f, 0xFFFFFFFF, false);
    }

    private void self(GuiGraphics g, double px, double py, double pz, float yaw, float time) {
        double rad = Math.toRadians(yaw);
        view.project((float) px, (float) py, (float) pz, a);
        view.project((float) (px - Math.sin(rad) * 4), (float) py, (float) (pz + Math.cos(rad) * 4), b);
        float angle = (float) Math.atan2(b.x - a.x, a.y - b.y), s = Math.max(.8f, view.textScale) * 1.1f;
        g.pose().pushPose(); g.pose().translate(a.x, a.y, 0); g.pose().mulPose(com.mojang.math.Axis.ZP.rotation(angle));
        Ui.icon(g, Ui.Icon.ARROW, -5.6f * s, -5.6f * s, s * 1.25f, 0xE0060A14);
        Ui.icon(g, Ui.Icon.ARROW, -4.5f * s, -4.5f * s, s, Ui.mix(0xFFFFFFFF, Ui.CYAN, .5f + .5f * Mth.sin(time * 4)));
        g.pose().popPose();
        String you = I18n.get("dontmove.map.you"); float ts = s * .75f, w = Ui.width(you, ts);
        rect(g, a.x - w / 2 - 2, a.y + 6 * s, a.x + w / 2 + 2, a.y + 6 * s + 9 * ts, 0xC0060A14);
        Ui.scaled(g, you, a.x, a.y + 6 * s + ts, ts, .5f, 0xFFFFFFFF, false);
    }

    private void clock(GuiGraphics g) {
        boolean live = ClientState.phase == RoundPhase.ACTIVE;
        String t = live ? Ui.clock(ClientState.remainingTicks) : I18n.get("dontmove.map.shuttle");
        boolean late = live && ClientState.remainingTicks <= 1200;
        float s = live ? Ui.DISPLAY * .8f : Ui.TITLE * .8f; int w = Math.round(Ui.width(t, s)) + (live ? 26 : 14), cx = view.x + view.w / 2, y = view.y - 22;
        Ui.panel(g, cx - w / 2, y, w, 20, late ? Ui.RED : Ui.CYAN);
        if (live) Ui.icon(g, late ? Ui.Icon.ALERT : Ui.Icon.CLOCK, cx - w / 2 + 5, y + 6, late ? Ui.RED : Ui.CYAN);
        Ui.scaled(g, t, cx + (live ? 7 : 0), y + 10.5f - 4 * s, s, .5f, late ? 0xFFFFB3BC : 0xFFF4F9FF, false);
    }

    private void checklist(GuiGraphics g, List<ClientState.TaskView> tasks, boolean away) {
        int x = view.listX, w = view.listW, y = view.listY, pad = 6, n = tasks.size(), done = 0;
        for (ClientState.TaskView t : tasks) if (t.done()) done++;
        int row = view.rowHeight(n, view.listH - 38 - (away ? 12 : 0));
        int h = n == 0 ? 60 : 32 + n * row + 4 + (away ? 12 : 0);
        Ui.panel(g, x, y, w, Math.min(h, view.listH));
        Ui.text(g, I18n.get("dontmove.map.title"), x + pad, y + 6, 0xFFF4F9FF);
        String count = done + "/" + n;
        if (n > 0) Ui.text(g, count, x + w - pad - Ui.font().width(count), y + 6, done == n ? Ui.GREEN : Ui.CYAN);
        Ui.rule(g, x + pad, y + 17, w - 2 * pad, Ui.CYAN);
        if (n > 0) Ui.bar(g, x + pad, y + 21, w - 2 * pad, 3, (float) done / n, Ui.GREEN);
        if (n == 0) { Ui.paragraph(g, net.minecraft.network.chat.Component.translatable("dontmove.map.empty"), x + pad, y + 23, w - 2 * pad, Ui.CAPTION, 0xFFB9C8DA); return; }
        int top = y + 29; boolean tall = row >= 16;
        for (int i = 0; i < n; i++, top += row) {
            ClientState.TaskView t = tasks.get(i); float s = tall ? 1 : Math.min(1, row / 10f), ty = top + (tall ? 0 : (row - 9 * s) / 2);
            int ink = t.done() ? 0xFF8FB8A2 : 0xFFF0F6FA;
            if (t.done()) Ui.icon(g, Ui.Icon.CHECK, x + pad, ty, s, Ui.GREEN);
            else { Ui.icon(g, Ui.Icon.DOT, x + pad, ty, s, Ui.RED); String num = Integer.toString(i + 1); float ns = s * (num.length() > 1 ? .6f : .75f); Ui.scaled(g, num, x + pad + 4.5f * s + ns * .5f, ty + 4.5f * s - 3.6f * ns, ns, .5f, 0xFFFFFFFF, false); }
            int tx = x + pad + Math.round(13 * s), room = w - pad - (tx - x); float ts = tall && row >= 18 ? 1 : s * .8f;
            ts = Math.max(ts * .7f, Math.min(ts, room / (float) Math.max(1, Ui.font().width(t.title())))); // shrink a little before cutting
            String title = Ui.fit(t.title(), (int) (room / ts));
            Ui.scaled(g, title, tx, ty + (tall ? 0 : 1), ts, 0, ink, false);
            if (t.done()) rect(g, tx, ty + 4 * ts, tx + Ui.width(title, ts), ty + 4 * ts + .6f, 0xB08FB8A2);
            if (tall) {
                String where = t.room() == null ? "" : t.room().title;
                for (ClientState.TaskView m : ClientState.taskMarks) if (m.id().equals(t.id()) && m.room() != null) where += " + " + m.room().title;
                where = Ui.fit(where, (int) (room / Ui.CAPTION));
                Ui.scaled(g, where, tx, ty + 10, Ui.CAPTION, 0, t.done() || t.room() == null ? 0xFF7F93A8 : Ui.legible(t.room().color), false);
                if (!t.done() && t.progress() > 0) { int bx = tx + Math.round(Ui.width(where, Ui.CAPTION)) + 5, bw = x + w - pad - bx; if (bw > 12) Ui.bar(g, bx, Math.round(ty) + 12, bw, 2, t.progress(), Ui.AMBER); }
            }
        }
        if (away) Ui.scaled(g, I18n.get("dontmove.map.away"), x + pad, top + 1, Ui.CAPTION, 0, 0xFFB9C8DA, false);
    }

    /** Fractional rectangle. */
    private static void rect(GuiGraphics g, float x0, float y0, float x1, float y1, int c) {
        g.pose().pushPose(); g.pose().translate(x0, y0, 0); g.pose().scale((x1 - x0) / 16, (y1 - y0) / 16, 1); g.fill(0, 0, 16, 16, c); g.pose().popPose();
    }

    /** Without the 3D model the room borders are still drawn from the same layout. */
    private void flat(GuiGraphics g) {
        for (com.dontmove.core.Plan.Zone q : com.dontmove.core.Layout.now().zones) {
            int c = Ui.legible(q.room.color); double[] o = q.outline;
            for (int i = 0, j = o.length - 2; i < o.length; j = i, i += 2) { int n = Math.max(1, (int) (Math.hypot(o[i] - o[j], o[i + 1] - o[j + 1]) / 1.5)); for (int k = 0; k < n; k++) dot(g, o[j] + (o[i] - o[j]) * k / n, o[j + 1] + (o[i + 1] - o[j + 1]) * k / n, c); }
        }
    }
    private void dot(GuiGraphics g, double x, double z, int c) { view.project((float) x, 64, (float) z, a); rect(g, a.x - .6f, a.y - .6f, a.x + .6f, a.y + .6f, c); }
}

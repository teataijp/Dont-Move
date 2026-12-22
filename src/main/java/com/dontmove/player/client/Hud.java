package com.dontmove.player.client;

import com.dontmove.client.ClientState;
import com.dontmove.client.InputContext.Action;
import com.dontmove.client.Inputs;
import com.dontmove.client.ui.Ui;
import com.dontmove.core.RoundPhase;
import com.dontmove.player.Payloads;
import com.dontmove.player.PoseMath;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import java.util.Set;

/** The contextual heads-up display. With nothing going on it is a two pixel dot. */
final class Hud {
    /** Hidden outright. HOTBAR is emptied by GuiMixin instead because voice chat draws its icon after that layer. */
    private static final Set<ResourceLocation> HIDDEN = Set.of(VanillaGuiLayers.CAMERA_OVERLAYS, VanillaGuiLayers.CROSSHAIR, VanillaGuiLayers.JUMP_METER,
            VanillaGuiLayers.EXPERIENCE_BAR, VanillaGuiLayers.EXPERIENCE_LEVEL, VanillaGuiLayers.PLAYER_HEALTH, VanillaGuiLayers.ARMOR_LEVEL, VanillaGuiLayers.FOOD_LEVEL,
            VanillaGuiLayers.VEHICLE_HEALTH, VanillaGuiLayers.AIR_LEVEL, VanillaGuiLayers.SELECTED_ITEM_NAME, VanillaGuiLayers.SPECTATOR_TOOLTIP, VanillaGuiLayers.EFFECTS,
            VanillaGuiLayers.BOSS_OVERLAY, VanillaGuiLayers.SLEEP_OVERLAY, VanillaGuiLayers.SCOREBOARD_SIDEBAR, VanillaGuiLayers.OVERLAY_MESSAGE, VanillaGuiLayers.TAB_LIST);

    static boolean creature;
    private static float other = -1, otherMax = -1, shownHealth = 20, ghostHealth = 20;
    private static int healthShow, hurtFlash, staminaShow;
    private static float healthA, staminaA, slotsA, ammoA, ringA, tiredA;
    private static ItemStack slot0 = ItemStack.EMPTY, slot1 = ItemStack.EMPTY;
    private static int lastAmmo = -1;
    private Hud() {}

    static void hideVanilla(RenderGuiLayerEvent.Pre e) {
        if (!PlayerClient.onStation()) return;
        if (HIDDEN.contains(e.getName()) || e.getName().equals(VanillaGuiLayers.CHAT) && ClientState.phase == RoundPhase.ACTIVE && Minecraft.getInstance().screen == null) e.setCanceled(true);
    }

    static void vitals(Payloads.Vitals m, float change) {
        creature = m.creature(); other = m.other(); otherMax = m.otherMax();
        if (change < -0.01f) { healthShow = 90; hurtFlash = 8; }
        else if (change > 0.001f) healthShow = Math.max(healthShow, 40);
        if (change == 0 && Math.abs(shownHealth - m.health()) > 0.5f) shownHealth = ghostHealth = m.health(); // pool switched: no fake heal or hit
    }

    static void reset() {
        creature = false; other = otherMax = -1; shownHealth = ghostHealth = 20; healthShow = hurtFlash = staminaShow = 0;
        slot0 = slot1 = ItemStack.EMPTY; lastAmmo = -1; healthA = staminaA = slotsA = ammoA = ringA = tiredA = 0;
    }

    static void tick(LocalPlayer p) {
        if (healthShow > 0) healthShow--;
        if (hurtFlash > 0) hurtFlash--;
        shownHealth += (ClientState.health - shownHealth) * 0.5f;
        ghostHealth = ghostHealth > shownHealth ? Math.max(shownHealth, ghostHealth - ClientState.maxHealth * 0.018f) : shownHealth;
        staminaShow = Locomotor.STAMINA.value() < 0.999f && !creature ? 24 : Math.max(0, staminaShow - 1);
        ItemStack a = p.getInventory().getItem(0), b = p.getInventory().getItem(1);
        if (!ItemStack.isSameItem(a, slot0) || !ItemStack.isSameItem(b, slot1)) Hands.INSTANCE.slotShow = 60;
        slot0 = a.isEmpty() ? ItemStack.EMPTY : a.copy(); slot1 = b.isEmpty() ? ItemStack.EMPTY : b.copy();
        if (ClientState.ammo >= 0) lastAmmo = ClientState.ammo;
        healthA = fade(healthA, healthShow > 0); staminaA = fade(staminaA, staminaShow > 0);
        slotsA = fade(slotsA, Hands.INSTANCE.slotShow > 0); ammoA = fade(ammoA, ClientState.ammo >= 0);
        tiredA += ((Locomotor.STAMINA.tired() ? 1 - Locomotor.STAMINA.value() : 0) - tiredA) * 0.08f;
    }

    private static float fade(float v, boolean on) { return Mth.clamp(v + (on ? 0.25f : -0.1f), 0, 1); }
    private static int alpha(int argb, float a) { return Math.round((argb >>> 24) * Mth.clamp(a, 0, 1)) << 24 | argb & 0xFFFFFF; }

    static void draw(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.options.hideGui || !PlayerClient.onStation()) return;
        float pt = delta.getGameTimeDeltaPartialTick(true);
        int w = g.guiWidth(), h = g.guiHeight();
        if (tiredA > 0.01f) vignette(g, w, h, tiredA * (0.75f + 0.25f * Mth.sin((p.tickCount + pt) * 0.32f)));
        boolean playing = ClientState.phase == RoundPhase.LOBBY || ClientState.phase == RoundPhase.ACTIVE;
        if (playing && mc.options.getCameraType().isFirstPerson()) crosshair(g, mc, p, pt, w, h);
        if (ClientState.ghost || !playing) return;
        if (healthA > 0.02f) health(g, w / 2, h - 26);
        if (staminaA > 0.02f && !creature) stamina(g, w / 2, h - 14);
        if (slotsA > 0.02f && !creature) slots(g, p, w, h);
        if (ammoA > 0.02f && lastAmmo >= 0) ammo(g, w, h);
    }

    private static void crosshair(GuiGraphics g, Minecraft mc, LocalPlayer p, float pt, int w, int h) {
        Hands.Target t = mc.screen == null && Hands.INSTANCE.active() && !Hands.modal() ? Hands.target(p, pt) : null;
        ringA = Mth.clamp(ringA + (t != null ? 0.18f : -0.12f) * mc.getTimer().getRealtimeDeltaTicks() * 2.5f, 0, 1);
        // Real pixels, so the dot and ring stay round and crisp at every GUI scale.
        float s = (float) mc.getWindow().getGuiScale();
        int cx = Math.round(w * s / 2), cy = Math.round(h * s / 2), unit = Math.max(1, Math.round(mc.getWindow().getHeight() / 540f));
        g.pose().pushPose();
        g.pose().scale(1 / s, 1 / s, 1);
        if (ringA < 1) {
            g.fill(cx - unit - 1, cy - unit - 1, cx + unit + 1, cy + unit + 1, alpha(0x50000000, 1 - ringA));
            g.fill(cx - unit, cy - unit, cx + unit, cy + unit, alpha(0xD8F0F6FA, 1 - ringA));
        }
        if (ringA > 0) {
            float r = (4.5f - 1.5f * (1 - PoseMath.ease(ringA))) * unit;
            ring(g, cx, cy, r + unit * 0.5f, unit * 2f, alpha(0x60000000, ringA));
            ring(g, cx, cy, r, unit, alpha(0xF05FE8F0, ringA));
        }
        g.pose().popPose();
        if (t != null) Ui.prompt(g, Inputs.keyName.apply(Action.USE), t.prompt(), w / 2, h / 2 + 14);
    }

    /** Filled row by row; a ring this small costs a few dozen quads. */
    private static void ring(GuiGraphics g, int cx, int cy, float outer, float thick, int color) {
        float inner = outer - thick;
        int n = Mth.ceil(outer);
        for (int y = -n; y < n; y++) {
            float yy = y + 0.5f, o2 = outer * outer - yy * yy, i2 = inner * inner - yy * yy;
            if (o2 <= 0) continue;
            int o = Math.round(Mth.sqrt(o2)), i = i2 <= 0 ? 0 : Math.round(Mth.sqrt(i2));
            if (o <= i) continue;
            if (i == 0) g.fill(cx - o, cy + y, cx + o, cy + y + 1, color);
            else { g.fill(cx - o, cy + y, cx - i, cy + y + 1, color); g.fill(cx + i, cy + y, cx + o, cy + y + 1, color); }
        }
    }

    private static void health(GuiGraphics g, int cx, int y) {
        int w = 96, x = cx - w / 2;
        float max = Math.max(1, ClientState.maxHealth), v = shownHealth / max;
        int color = hurtFlash > 0 ? 0xFFFFFFFF : creature ? Ui.RED : v > 0.5f ? Ui.INK : v > 0.25f ? Ui.AMBER : Ui.RED;
        g.fill(x - 1, y - 1, x + w + 1, y + 5, alpha(0x90060C16, healthA));
        g.fill(x, y, x + Math.round(w * Mth.clamp(ghostHealth / max, 0, 1)), y + 4, alpha(0x90FF4B62, healthA));
        g.fill(x, y, x + Math.round(w * Mth.clamp(v, 0, 1)), y + 4, alpha(color, healthA));
        // Quarter notches read without colour.
        for (int i = 1; i < 4; i++) g.fill(x + w * i / 4, y, x + w * i / 4 + 1, y + 4, alpha(0x90060C16, healthA));
        if (otherMax > 0) {
            // The body you are not wearing: thin, split into ten cells, crimson for the creature.
            int cells = 10, cw = (w - (cells - 1)) / cells, on = Math.round(cells * Mth.clamp(other / otherMax, 0, 1));
            for (int i = 0; i < cells; i++) {
                int cxl = x + i * (cw + 1) + 1;
                g.fill(cxl, y - 5, cxl + cw, y - 3, alpha(i < on ? creature ? 0xC0F0F6FA : 0xC0FF4B62 : 0x60101820, healthA));
            }
        }
    }

    private static void stamina(GuiGraphics g, int cx, int y) {
        float v = Locomotor.STAMINA.value();
        int half = Math.round(30 * v);
        int c = Locomotor.STAMINA.suppressed() > 0 ? Ui.GREEN : Locomotor.STAMINA.canSprint() ? v < 0.25f ? Ui.AMBER : Ui.CYAN : Ui.RED;
        g.fill(cx - 31, y - 1, cx + 31, y + 2, alpha(0x70060C16, staminaA));
        g.fill(cx - half, y, cx + half, y + 1, alpha(c, staminaA));
    }

    private static void slots(GuiGraphics g, LocalPlayer p, int w, int h) {
        int slide = Math.round((1 - PoseMath.ease(slotsA)) * 34), y = h - 32 + slide;
        for (int i = 0; i < 2; i++) {
            boolean on = p.getInventory().selected == i;
            int x = w - 58 + i * 26, yy = on ? y - 3 : y;
            Ui.panel(g, x, yy, 22, 22);
            if (on) g.fill(x + 3, yy + 23, x + 19, yy + 25, Ui.CYAN);
            ItemStack s = p.getInventory().getItem(i);
            if (!s.isEmpty()) g.renderItem(s, x + 3, yy + 3);
        }
    }

    private static void ammo(GuiGraphics g, int w, int h) {
        int x = w - 12, y = h - 46;
        if (lastAmmo == 0) { String s = net.minecraft.client.resources.language.I18n.get("hud.dontmove.empty"); Ui.text(g, s, x - Ui.font().width(s), y, alpha(Ui.RED, Math.max(0.05f, ammoA))); return; }
        for (int i = 0; i < Math.min(lastAmmo, 12); i++) {
            int rx = x - 4 - i * 6;
            g.fill(rx, y + 2, rx + 3, y + 8, alpha(Ui.AMBER, ammoA));
            g.fill(rx, y, rx + 3, y + 2, alpha(Ui.INK, ammoA));
        }
    }

    private static void vignette(GuiGraphics g, int w, int h, float a) {
        int c = Math.round(Mth.clamp(a, 0, 1) * 84) << 24 | 0x060A12, band = h / 4, side = w / 6, steps = 12;
        g.fillGradient(0, 0, w, band, c, 0x00060A12);
        g.fillGradient(0, h - band, w, h, 0x00060A12, c);
        for (int i = 0; i < steps; i++) {
            float k = 1 - (i + 0.5f) / steps;
            int cc = alpha(c, k * k), x0 = side * i / steps, x1 = side * (i + 1) / steps;
            g.fill(x0, 0, x1, h, cc); g.fill(w - x1, 0, w - x0, h, cc);
        }
    }
}

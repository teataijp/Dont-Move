package com.dontmove.item.client;

import com.dontmove.client.ui.Ui;
import com.dontmove.item.ItemNet;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.util.Mth;

/** Two small contextual readouts: throw power while charging and the private scanner result. Ammunition belongs to the player HUD. */
final class ItemHud {
    private ItemHud() {}
    private static ItemNet.Scan scan; private static int scanAt = -999;
    static void scan(ItemNet.Scan s) { scan = s; scanAt = HandAnim.clock(); }
    static void clear() { scan = null; scanAt = -999; }

    static void draw(GuiGraphics g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance(); LocalPlayer p = mc.player;
        if (p == null || mc.options.hideGui || !ItemClient.station()) return;
        float pt = dt.getGameTimeDeltaPartialTick(false); int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
        float c = HandAnim.of(p.getId()).charge(pt);
        if (c > .02f) { int w = 26; g.fill(cx - w / 2, cy + 14, cx + w / 2, cy + 15, 0x50F0F6FA); int k = Math.round(w * c / 2); g.fill(cx - k, cy + 14, cx + k, cy + 15, c > .98f ? Ui.CYAN : Ui.INK); }
        float age = HandAnim.clock() + pt - scanAt;
        if (scan != null && age < 60) {
            int a = (int) (255 * Mth.clamp(Math.min(age / 4, (60 - age) / 10), 0, 1)); if (a < 8) return;
            int x = cx + 16, y = cy - 22, w = 78; float hp = scan.max() <= 0 ? 0 : scan.hp() / scan.max();
            g.fill(x, y, x + w, y + 24, (a * 170 / 255) << 24 | 0x0A1220);
            String t = I18n.get(scan.self() ? "dontmove.item.scan.self" : "dontmove.item.scan.title"), v = Math.round(scan.hp()) + "/" + Math.round(scan.max());
            Ui.text(g, t, x + 5, y + 4, a << 24 | 0x9FB4C8); Ui.text(g, v, x + w - 5 - Ui.font().width(v), y + 4, a << 24 | 0xF0F6FA);
            g.fill(x + 5, y + 16, x + w - 5, y + 19, (a / 2) << 24 | 0x101820); g.fill(x + 5, y + 16, x + 5 + Math.round((w - 10) * hp), y + 19, a << 24 | (hp > .5 ? 0x52F08A : hp > .25 ? 0xFFC95C : 0xFF4B62));
        }
    }
}

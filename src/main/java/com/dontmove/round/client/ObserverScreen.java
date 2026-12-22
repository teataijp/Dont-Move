package com.dontmove.round.client;

import com.dontmove.client.ClientState;
import com.dontmove.client.ui.Ui;
import com.dontmove.round.RoundNet;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Two large cards: watch as a ghost or wait in the shuttle; in a solo trial, leave or keep going. */
final class ObserverScreen extends Screen {
    private final boolean trial = ClientState.trial && RoundClientNet.participant;
    ObserverScreen() { super(Component.translatable("observer.dontmove.title")); }

    private int cardW() { return Math.min(170, (width - 24) / 2); }
    private int left(int i) { return width / 2 + (i == 0 ? -cardW() - 4 : 4); }
    private int top() { return height / 2 - 40; }
    private boolean over(int i, double mx, double my) { return mx >= left(i) && mx < left(i) + cardW() && my >= top() && my < top() + 84; }

    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) { g.fill(0, 0, width, height, 0x70040810); }

    @Override public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        RoundHud.big(g, getTitle().getString(), width / 2f, top() - 24, 1.6f, width - 20, Ui.CYAN);
        for (int i = 0; i < 2; i++) {
            String key = trial ? (i == 0 ? "observer.dontmove.trial" : "observer.dontmove.stay") : i == 0 ? "observer.dontmove.ghost" : "observer.dontmove.shuttle";
            boolean hot = over(i, mx, my);
            int x = left(i), y = top();
            Ui.panel(g, x, y, cardW(), 84);
            if (hot) g.fill(x, y, x + cardW(), y + 84, 0x305FE8F0);
            RoundHud.big(g, RoundHud.tr(key), x + cardW() / 2f, y + 12, 1.2f, cardW() - 10, hot ? Ui.CYAN : Ui.INK | 0xFF000000);
            if (trial && i == 1) continue;
            int ty = y + 32;
            for (var line : font.split(Component.translatable(key + ".desc"), cardW() - 14)) { g.drawString(font, line, x + 7, ty, Ui.DIM | 0xFF000000, false); ty += 10; }
        }
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        for (int i = 0; i < 2; i++) if (over(i, mx, my)) {
            RoundClientNet.sound("round.ui_click", 1);
            if (trial) { if (i == 0) RoundClientNet.send(RoundNet.Op.EXIT_TRIAL); }
            else if (i == 0 && !ClientState.ghost) RoundClientNet.send(RoundNet.Op.OBSERVE);
            else if (i == 1 && ClientState.ghost) RoundClientNet.send(RoundNet.Op.SHUTTLE);
            onClose();
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override public boolean isPauseScreen() { return false; }
}

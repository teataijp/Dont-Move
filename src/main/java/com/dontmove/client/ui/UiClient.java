package com.dontmove.client.ui;

import com.dontmove.DontMove;
import com.dontmove.client.ClientState;
import com.dontmove.client.Inputs;
import com.dontmove.client.render.Compat;
import com.dontmove.client.render.VisualConfig;
import com.dontmove.core.RoundPhase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Map, guide and visual options. */
public final class UiClient {
    private UiClient() {}
    private static int settled;

    public static void init(IEventBus modBus) {
        Inputs.register(MapHud.INSTANCE);
        modBus.addListener(RegisterGuiLayersEvent.class, e -> e.registerAboveAll(DontMove.id("map"), MapHud.INSTANCE::render));
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, e -> tick());
        NeoForge.EVENT_BUS.addListener(ScreenEvent.Init.Post.class, UiClient::pauseMenu);
    }

    private static void tick() {
        MapHud.INSTANCE.tick();
        Minecraft mc = Minecraft.getInstance();
        boolean ready = mc.player != null && mc.screen == null && mc.getOverlay() == null && ClientState.phase == RoundPhase.LOBBY && Compat.onStation();
        settled = ready ? settled + 1 : 0;
        // Two quiet seconds aboard, once per installation. -Ddontmove.skipGuide=true keeps automated runs clean.
        if (settled == 40 && !VisualConfig.get().guideSeen && !Boolean.getBoolean("dontmove.skipGuide")) mc.setScreen(new GuideScreen(null, true));
    }

    private static void pauseMenu(ScreenEvent.Init.Post e) {
        if (!(e.getScreen() instanceof PauseScreen s) || !s.showsPauseMenu() || !Compat.onStation()) return;
        int w = Math.min(100, (s.width - 12) / 2), y = s.height - 24;
        e.addListener(new UiButton(s.width / 2 - w - 2, y, w, 16, Component.translatable("dontmove.guide.button"), null, () -> open(new GuideScreen(s, false))));
        e.addListener(new UiButton(s.width / 2 + 2, y, w, 16, Component.translatable("dontmove.visuals.button"), null, () -> open(new VisualScreen(s))));
    }
    private static void open(Screen s) { Minecraft.getInstance().setScreen(s); }
}

package com.dontmove.alien.client;

import com.dontmove.DontMove;
import com.dontmove.alien.AlienBody;
import com.dontmove.alien.AlienNet;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;

/** Client side of the alien module. */
public final class AlienClient {
    private AlienClient() {}

    public static void init(IEventBus modBus) {
        AlienNet.client = AlienViews::handle;
        AlienBody.client = AlienViews::mode;
        AlienInput.init();
        AlienPoses.init();
        modBus.addListener((RegisterGuiLayersEvent e) -> e.registerAboveAll(DontMove.id("alien"), AlienHud::draw));
        var bus = NeoForge.EVENT_BUS;
        bus.addListener((ClientTickEvent.Post e) -> AlienViews.tick());
        bus.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> { AlienViews.clear(); AlienViews.station = false; AnimDirector.clear(); TailDrive.clear(); });
        bus.addListener((MovementInputUpdateEvent e) -> AlienInput.movement(e));
        bus.addListener(EventPriority.HIGH, (ViewportEvent.ComputeCameraAngles e) -> AlienInput.camera(e));
        bus.addListener(EventPriority.HIGHEST, (RenderPlayerEvent.Pre e) -> ClapperRender.player(e));
        bus.addListener((RenderLevelStageEvent e) -> ClapperRender.level(e));
        bus.addListener((RenderHandEvent e) -> ClapperRender.hand(e));
    }
}

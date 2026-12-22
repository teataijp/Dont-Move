package com.dontmove.round.client;

import com.dontmove.DontMove;
import com.dontmove.client.ClientState;
import com.dontmove.client.InputContext;
import com.dontmove.client.Inputs;
import com.dontmove.core.RoundPhase;
import com.dontmove.round.RoundModule;
import com.dontmove.round.RoundNet;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;

/** Client side of this module. */
public final class RoundClient {
    private RoundClient() {}

    public static void init(IEventBus modBus) {
        RoundClientNet.init();
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerEntityRenderer(RoundModule.CORPSE.get(), CorpseRenderer::new));
        modBus.addListener((RegisterGuiLayersEvent e) -> {
            e.registerAboveAll(DontMove.id("round/hud"), RoundHud::contextual);
            e.registerAboveAll(DontMove.id("round/fullscreen"), RoundHud::fullscreen);
        });
        var bus = NeoForge.EVENT_BUS;
        bus.addListener((ClientTickEvent.Post e) -> RoundClientNet.tick());
        bus.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> RoundClientNet.disconnected());
        bus.addListener(EventPriority.HIGHEST, GhostRender::player);
        bus.addListener((RenderLevelStageEvent e) -> { if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) AlienMarkers.render(e); });
        bus.addListener((RenderHandEvent e) -> { if (ClientState.ghost) e.setCanceled(true); });
        bus.addListener((RenderNameTagEvent e) -> { if (ClientState.station) e.setCanRender(TriState.FALSE); });
        Inputs.register(new Fullscreen());
        Inputs.register(new Menu());
    }

    /** The reveal, results and loading screens own every control. */
    private static final class Fullscreen implements InputContext {
        @Override public int priority() { return 1000; }
        @Override public boolean active() { return RoundClientNet.fullscreen(); }
        @Override public boolean press(Action a) { return true; }
        @Override public boolean blocksMovement() { return true; }
        @Override public boolean blocksLook() { return true; }
    }

    /** Q: lobby panel, observer choice, or leaving a solo trial. */
    private static final class Menu implements InputContext {
        @Override public int priority() { return 950; }
        @Override public boolean active() {
            return ClientState.station && (ClientState.phase == RoundPhase.LOBBY || ClientState.phase == RoundPhase.ACTIVE && observerMenu());
        }
        @Override public boolean press(Action a) {
            if (a != Action.HOST) return false;
            if (ClientState.phase == RoundPhase.LOBBY) RoundClientNet.send(RoundNet.Op.OPEN);
            else Minecraft.getInstance().setScreen(new ObserverScreen());
            return true;
        }
    }

    static boolean observerMenu() { return ClientState.trial && RoundClientNet.participant || ClientState.ghost || !RoundClientNet.participant || !ClientState.alive; }
}

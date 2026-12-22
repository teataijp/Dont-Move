package com.dontmove.client.render;

import com.dontmove.DontMove;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.level.material.FogType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;

/** Sky, post processing, camera feel and name privacy. Everything is inert outside the station world. */
public final class RenderClient {
    private RenderClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(RegisterDimensionSpecialEffectsEvent.class, e -> e.register(DontMove.id("orbit"), new OrbitEffects()));
        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener(EventPriority.LOWEST, RenderLevelStageEvent.class, e -> { if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) PostFx.captureDepth(e); });
        bus.addListener(EventPriority.LOW, ViewportEvent.ComputeCameraAngles.class, CameraEvents::angles);
        bus.addListener(ViewportEvent.RenderFog.class, RenderClient::fog);
        bus.addListener(EventPriority.LOWEST, RenderNameTagEvent.class, e -> { if (Compat.onStation()) e.setCanRender(TriState.FALSE); });
        bus.addListener(RenderGuiLayerEvent.Pre.class, e -> { if (e.getName().equals(VanillaGuiLayers.TAB_LIST) && Compat.onStation()) e.setCanceled(true); });
        bus.addListener(ClientTickEvent.Post.class, e -> {
            Minecraft mc = Minecraft.getInstance(); LocalPlayer p = mc.player;
            if (p != null && !mc.isPaused() && Compat.onStation()) { CameraEvents.tick(p); AimFocus.tick(mc, p); }
        });
        bus.addListener(RenderFrameEvent.Pre.class, e -> { LocalPlayer p = Minecraft.getInstance().player; if (p != null && Compat.onStation()) AimFocus.frame(p); });
        VisualConfig.get();
    }

    /** There is no air out here: view distance must not fade the station into a wall of colour. */
    private static void fog(ViewportEvent.RenderFog e) {
        if (e.getType() != FogType.NONE || !Compat.onStation()) return;
        e.setNearPlaneDistance(e.getMode() == FogRenderer.FogMode.FOG_SKY ? 0 : 6000);
        e.setFarPlaneDistance(8000);
        e.setCanceled(true);
    }
}

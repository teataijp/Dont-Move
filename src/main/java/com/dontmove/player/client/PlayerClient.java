package com.dontmove.player.client;

import com.dontmove.DontMove;
import com.dontmove.api.Services;
import com.dontmove.client.ClientState;
import com.dontmove.client.Inputs;
import com.dontmove.client.Poses;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingEvent;

/** Client side of this module. */
public final class PlayerClient {
    private static ClientLevel seen;
    private static boolean station;
    private static int roundId;
    private PlayerClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(Keys::register);
        modBus.addListener((RegisterGuiLayersEvent e) -> e.registerBelowAll(DontMove.id("player_hud"), Hud::draw));
        Inputs.register(Hands.INSTANCE);
        Poses.register(new LocomotionLayer());

        IEventBus bus = NeoForge.EVENT_BUS;
        Controls.listen(bus);
        // Voice chat's defaults share V, G and others with ours. Ours win on the station, except V in the lobby, where morphing
        // does nothing and the voice setup screen is exactly what people need.
        bus.addListener((InputEvent.Key e) -> { if (onStation() && Minecraft.getInstance().screen == null) Keys.yieldVoiceKeys(e.getKey(), e.getScanCode()); });
        bus.addListener(Hud::hideVanilla);
        bus.addListener(EventPriority.HIGH, HandView::render);
        bus.addListener((LivingEvent.LivingJumpEvent e) -> { if (e.getEntity() instanceof LocalPlayer p && onStation()) Locomotor.jumped(p); });
        bus.addListener((ToastAddEvent e) -> { if (onStation() && !(e.getToast() instanceof SystemToast)) e.setCanceled(true); });
        bus.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> reset());
        bus.addListener((ClientTickEvent.Pre e) -> { if (Minecraft.getInstance().player != null && onStation()) Controls.tick(Minecraft.getInstance()); });
        bus.addListener((ClientTickEvent.Post e) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.isPaused() || !onStation()) return;
            if (roundId != ClientState.roundId) { roundId = ClientState.roundId; Locomotor.reset(); }
            Locomotor.tick(mc.player);
            Hands.INSTANCE.tick(mc.player);
            BodyMotion.tickAll(mc.level.players(), mc.player.getUUID());
            Hud.tick(mc.player);
        });
    }

    /** True while the loaded level is the Don't Move preset. Cheap enough for per-frame use. */
    public static boolean onStation() {
        ClientLevel l = Minecraft.getInstance().level;
        if (l != seen) { reset(); seen = l; station = l != null && Services.station.isStation(l); }
        return station;
    }

    private static void reset() {
        Controls.ROUTER.clear(); Hands.INSTANCE.reset(); Locomotor.reset(); BodyMotion.clear(); Hud.reset();
        seen = null; station = false; roundId = 0;
    }
}

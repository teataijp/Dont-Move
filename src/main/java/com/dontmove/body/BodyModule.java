package com.dontmove.body;

import com.dontmove.DontMove;
import com.dontmove.api.Services;
import com.dontmove.body.client.BodyClient;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.CommandEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Living ragdolls, impacts and recovery. */
public final class BodyModule {
    private static Bodies bodies = new Bodies();
    private static boolean ragdollified;

    private BodyModule() {}

    public static void init(IEventBus modBus) {
        Services.body = bodies;
        modBus.addListener(BodyModule::payloads);
        ragdollified = ModList.get().isLoaded("ragdollified");
        var bus = NeoForge.EVENT_BUS;
        bus.addListener((ServerTickEvent.Pre e) -> bodies.tick(e.getServer()));
        bus.addListener((PlayerEvent.PlayerLoggedInEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) bodies.onJoin(p); });
        // before other modules drop items or write statistics for the leaver
        bus.addListener(EventPriority.HIGHEST, (PlayerEvent.PlayerLoggedOutEvent e) -> bodies.onLeave(e.getEntity().getUUID()));
        bus.addListener(EventPriority.HIGH, (LivingFallEvent e) -> {
            if (e.getEntity() instanceof Player && Services.station.isStation(e.getEntity().level())) e.setCanceled(true);
        });
        bus.addListener((ServerStartedEvent e) -> { if (ragdollified && Services.station.isStation(e.getServer().overworld())) quiet(true); });
        bus.addListener((ServerStoppedEvent e) -> {
            BodyGate.SERVER.clear();
            Services.body = bodies = new Bodies();
            if (ragdollified) quiet(false);
        });
        bus.addListener((CommandEvent e) -> {
            var nodes = e.getParseResults().getContext().getNodes();
            if (!nodes.isEmpty() && nodes.get(0).getNode().getName().equals("spawnragdoll") && Services.station.isStation(e.getParseResults().getContext().getSource().getLevel())) e.setCanceled(true);
        });
    }

    private static void quiet(boolean on) {
        try { if (on) RagdollifiedServer.pin(); else RagdollifiedServer.restore(); }
        catch (Throwable t) { DontMove.LOG.warn("Ragdollified settings could not be adjusted: {}", t.toString()); }
    }

    private static void payloads(RegisterPayloadHandlersEvent e) {
        PayloadRegistrar r = e.registrar("1");
        r.playToClient(BodyNet.Start.TYPE, BodyNet.Start.CODEC, (p, c) -> BodyClient.onStart(p));
        r.playToClient(BodyNet.Frame.TYPE, BodyNet.Frame.CODEC, (p, c) -> BodyClient.onFrame(p));
        r.playToClient(BodyNet.End.TYPE, BodyNet.End.CODEC, (p, c) -> BodyClient.onEnd(p));
        r.playToClient(BodyNet.Ack.TYPE, BodyNet.Ack.CODEC, (p, c) -> BodyClient.onAck(p));
        r.playToServer(BodyNet.Collapse.TYPE, BodyNet.Collapse.CODEC, (p, c) -> bodies.onCollapse((ServerPlayer) c.player(), p));
        r.playToServer(BodyNet.Recover.TYPE, BodyNet.Recover.CODEC, (p, c) -> bodies.onRecover((ServerPlayer) c.player(), p));
    }
}

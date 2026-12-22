package com.dontmove.player;

import com.dontmove.api.Services;
import com.dontmove.player.client.PlayerPackets;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Health pools, stamina, movement, inventory slots and server-side interaction. */
public final class PlayerModule {
    private PlayerModule() {}

    public static void init(IEventBus modBus) {
        Services.health = new Health();
        PlayerServer.listen(NeoForge.EVENT_BUS);
        modBus.addListener(PlayerModule::payloads);
    }

    private static void payloads(RegisterPayloadHandlersEvent e) {
        PayloadRegistrar r = e.registrar("1");
        r.playToServer(Payloads.Interact.TYPE, Payloads.Interact.CODEC, (m, c) -> { if (c.player() instanceof ServerPlayer p) Interactions.handle(p, m); });
        r.playToServer(Payloads.Intent.TYPE, Payloads.Intent.CODEC, (m, c) -> { if (c.player() instanceof ServerPlayer p) PlayerServer.intent(p, m); });
        // The client class is only linked when one of these bodies runs, which never happens on a dedicated server.
        r.playToClient(Payloads.Act.TYPE, Payloads.Act.CODEC, (m, c) -> PlayerPackets.act(m));
        r.playToClient(Payloads.Vitals.TYPE, Payloads.Vitals.CODEC, (m, c) -> PlayerPackets.vitals(m));
        r.playToClient(Payloads.Shove.TYPE, Payloads.Shove.CODEC, (m, c) -> PlayerPackets.shove(m));
    }
}

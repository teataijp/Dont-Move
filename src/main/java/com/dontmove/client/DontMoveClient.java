package com.dontmove.client;

import com.dontmove.DontMove;
import com.dontmove.alien.client.AlienClient;
import com.dontmove.audio.client.AudioClient;
import com.dontmove.body.client.BodyClient;
import com.dontmove.client.render.RenderClient;
import com.dontmove.client.ui.UiClient;
import com.dontmove.item.client.ItemClient;
import com.dontmove.lobby.client.LobbyClient;
import com.dontmove.player.client.PlayerClient;
import com.dontmove.round.client.RoundClient;
import com.dontmove.station.client.StationClient;
import com.dontmove.task.client.TaskClient;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

/** Client entry point. Never referenced from common code. */
@Mod(value = DontMove.MODID, dist = Dist.CLIENT)
public final class DontMoveClient {
    public DontMoveClient(IEventBus modBus, ModContainer container) {
        PlayerClient.init(modBus);
        RoundClient.init(modBus);
        StationClient.init(modBus);
        ItemClient.init(modBus);
        BodyClient.init(modBus);
        AlienClient.init(modBus);
        TaskClient.init(modBus);
        AudioClient.init(modBus);
        LobbyClient.init(modBus);
        RenderClient.init(modBus);
        UiClient.init(modBus);
    }
}

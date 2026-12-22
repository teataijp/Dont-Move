package com.dontmove;

import com.dontmove.alien.AlienModule;
import com.dontmove.audio.AudioModule;
import com.dontmove.body.BodyModule;
import com.dontmove.item.ItemModule;
import com.dontmove.lobby.LobbyModule;
import com.dontmove.player.PlayerModule;
import com.dontmove.round.RoundModule;
import com.dontmove.station.StationModule;
import com.dontmove.task.TaskModule;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

/** Common entry point. Each module registers its own content, payloads and event listeners. */
@Mod(DontMove.MODID)
public final class DontMove {
    public static final String MODID = "dontmove";
    public static final Logger LOG = LogUtils.getLogger();

    public DontMove(IEventBus modBus, ModContainer container) {
        StationModule.init(modBus);
        ItemModule.init(modBus);
        RoundModule.init(modBus);
        PlayerModule.init(modBus);
        BodyModule.init(modBus);
        AlienModule.init(modBus);
        TaskModule.init(modBus);
        AudioModule.init(modBus);
        LobbyModule.init(modBus);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}

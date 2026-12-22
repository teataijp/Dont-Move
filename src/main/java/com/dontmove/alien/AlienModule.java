package com.dontmove.alien;

import com.dontmove.api.Services;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;

/** The Clapper: morph, perception, abilities, grabs, surfaces, vents, and the adapter around the Stalker mod. */
public final class AlienModule {
    private AlienModule() {}

    public static void init(IEventBus modBus) {
        AlienServer s = AlienServer.INSTANCE;
        Services.alien = s;
        modBus.addListener(AlienNet::register);
        NeoForge.EVENT_BUS.addListener(s::tick);
        NeoForge.EVENT_BUS.addListener(s::onLogin);
        NeoForge.EVENT_BUS.addListener(s::onLogout);
        NeoForge.EVENT_BUS.addListener(s::stopped);
    }
}

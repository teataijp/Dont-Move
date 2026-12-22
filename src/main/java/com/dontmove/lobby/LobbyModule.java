package com.dontmove.lobby;

import com.dontmove.api.Services;
import com.dontmove.api.StationService;
import com.dontmove.station.StationTemplate;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.List;

/** Shuttle, its activities and the leaderboard terminal. */
public final class LobbyModule {
    private LobbyModule() {}

    public static void init(IEventBus modBus) {
        LobbyContent.init(modBus);
        StationTemplate.addPart(300, Shuttle::draw);
        Services.lobby = new Lobby();
        modBus.addListener(LobbyNet::register);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Pre e) -> { ServerLevel l = e.getServer().overworld(); if (Services.station.isStation(l)) Lobby.tick(l); });
        // Shuttle gear carried through a disconnect or a crash never comes back with its owner.
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> Lobby.strip(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) Lobby.forget(p); });
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent e) -> { if (!e.getLevel().isClientSide && e.getEntity() instanceof ItemEntity i && i.getItem().getItem() instanceof LobbyItem) e.setCanceled(true); });
    }

    /** Sixteen clear, separated standing places aboard the shuttle. */
    public static List<StationService.Anchor> lobbyAnchors() { return Shuttle.ANCHORS; }

    /** Fills the previous-round board. A tab in a line separates its left and right columns. At most 12 lines are shown. */
    public static void showResults(ServerLevel level, Component title, List<Component> lines) {
        Amenities.Board b = Shuttle.machine(level, Amenities.Board.class);
        if (b != null) b.show(title.getString(), lines.stream().map(Component::getString).toList());
    }
}

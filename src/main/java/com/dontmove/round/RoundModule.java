package com.dontmove.round;

import com.dontmove.DontMove;
import com.dontmove.api.Services;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Round state machine, roles, death, ghosts, persistence, statistics. */
public final class RoundModule {
    static final RoundEngine ENGINE = new RoundEngine();
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, DontMove.MODID);
    public static final DeferredHolder<EntityType<?>, EntityType<CorpseEntity>> CORPSE = ENTITIES.register("corpse", () ->
            EntityType.Builder.<CorpseEntity>of(CorpseEntity::new, MobCategory.MISC).sized(1.8f, 0.5f).noSave().noSummon().fireImmune()
                    .clientTrackingRange(16).updateInterval(1200).setShouldReceiveVelocityUpdates(false).build("dontmove:corpse"));

    private RoundModule() {}

    public static void init(IEventBus modBus) {
        Services.round = ENGINE;
        ENTITIES.register(modBus);
        modBus.addListener(RoundNet::register);
        var bus = NeoForge.EVENT_BUS;
        bus.addListener((ServerStartedEvent e) -> ENGINE.serverStarted(e.getServer()));
        bus.addListener(EventPriority.HIGHEST, (ServerStoppingEvent e) -> ENGINE.closing());
        bus.addListener((ServerStoppedEvent e) -> ENGINE.serverStopped());
        bus.addListener(EventPriority.LOWEST, (ServerTickEvent.Post e) -> { if (e.getServer() == ENGINE.server()) ENGINE.tick(); });
        bus.addListener(EventPriority.HIGH, (PlayerEvent.PlayerLoggedInEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) ENGINE.login(p); });
        bus.addListener(EventPriority.HIGH, (PlayerEvent.PlayerLoggedOutEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) ENGINE.logout(p); });
        WorldRules.register(bus);
    }

    /** Opens the lifetime leaderboard on this player's screen. */
    public static void openLeaderboard(ServerPlayer p) { if (ENGINE.station()) ENGINE.sendLeaderboard(p); }

    /** The integrated server is about to shut down. Any thread. */
    public static void closing() { ENGINE.closing(); }
}

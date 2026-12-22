package com.dontmove.station;

import com.dontmove.DontMove;
import com.dontmove.api.Services;
import com.dontmove.station.deck.Deck;
import com.dontmove.station.deck.Spec;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Station blocks, template, chunk generator, machinery, hazards and vents. */
public final class StationModule {
    private static final DeferredRegister<MapCodec<? extends ChunkGenerator>> GENERATORS = DeferredRegister.create(Registries.CHUNK_GENERATOR, DontMove.MODID);
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, DontMove.MODID);
    static { GENERATORS.register("station", () -> StationChunkGenerator.CODEC); }
    public static final Supplier<EntityType<CraneLoad>> CRANE = ENTITY_TYPES.register("station_crane",
            () -> EntityType.Builder.<CraneLoad>of(CraneLoad::new, MobCategory.MISC).sized(3, 2).noSave().noSummon().fireImmune().clientTrackingRange(10).updateInterval(20).build("station_crane"));
    private static final StationLayout LAYOUT = new StationLayout();

    private StationModule() {}

    public static void init(IEventBus modBus) {
        GENERATORS.register(modBus); ENTITY_TYPES.register(modBus); StationBlocks.BLOCKS.register(modBus); StationBlocks.ENTITIES.register(modBus);
        modBus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").optional().playToClient(MachineClock.Epoch.TYPE, MachineClock.Epoch.CODEC, (p, c) -> { MachineClock.clientEpoch = p.time(); com.dontmove.core.Layout.use(com.dontmove.core.Layout.get(p.map())); }));
        StationTemplate.addPart(100, StationModule::deck);
        StationTemplate.addPart(299, StationModule::shuttlePad);
        Services.station = LAYOUT;
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent e) -> LAYOUT.started(e.getServer().overworld()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> { LAYOUT.stopped(); Hazards.clear(); });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> { if (e.getEntity() instanceof net.minecraft.server.level.ServerPlayer p && LAYOUT.isStation(p.level())) com.dontmove.api.Net.to(p, MachineClock.Epoch.current()); });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, (ServerTickEvent.Pre e) -> { ServerLevel l = e.getServer().overworld(); if (l != null && LAYOUT.isStation(l)) LAYOUT.tick(l); });
    }

    private static void deck(Canvas c) {
        Deck d = Deck.get(((StationTemplate) c).layout); Map<Spec, BlockState> cache = new IdentityHashMap<>();
        for (int y = Deck.Y0; y < Deck.Y0 + Deck.H; y++) for (int z = Deck.MIN; z < Deck.MIN + Deck.SIZE; z++) for (int x = Deck.MIN; x < Deck.MIN + Deck.SIZE; x++) {
            Spec s = d.get(x, y, z); if (s != null) c.set(x, y, z, cache.computeIfAbsent(s, StationBlocks::state));
        }
    }

    /** Bare floor under the shuttle so the preset stays playable without the lobby module's hull, which draws over it. */
    private static void shuttlePad(Canvas c) {
        BlockState floor = StationBlocks.block("ivory").defaultBlockState(), lamp = StationBlocks.block("lamp_warm").defaultBlockState();
        for (int x = -19; x <= 19; x++) for (int z = StationTemplate.SHUTTLE_Z - 22; z <= StationTemplate.SHUTTLE_Z + 22; z++) c.set(x, StationTemplate.SHUTTLE_FLOOR, z, x % 6 == 0 && z % 6 == 0 ? lamp : floor);
    }
}

package com.dontmove.item;

import com.dontmove.DontMove;
import com.dontmove.api.Services;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Weapons, props and their world entity. */
public final class ItemModule {
    private ItemModule() {}
    private static final DeferredRegister.Items ITEM_REG = DeferredRegister.createItems(DontMove.MODID);
    private static final DeferredRegister<EntityType<?>> ENTITY_REG = DeferredRegister.create(Registries.ENTITY_TYPE, DontMove.MODID);
    private static final DeferredRegister<DataComponentType<?>> COMPONENT_REG = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, DontMove.MODID);
    private static final DeferredRegister<CreativeModeTab> TAB_REG = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, DontMove.MODID);

    public static final Map<String, DeferredItem<PropItem>> ITEMS = new LinkedHashMap<>();
    static { for (PropDef d : Props.ALL.values()) ITEMS.put(d.id, ITEM_REG.register(d.id, () -> new PropItem(d))); }

    public static final Supplier<DataComponentType<Secret>> SECRET = COMPONENT_REG.register("secret",
            () -> DataComponentType.<Secret>builder().persistent(Secret.CODEC).networkSynchronized(Secret.STREAM).build());
    /** Public visible condition: shakes, bites, darts used, lid open. */
    public static final Supplier<DataComponentType<Integer>> STATE = COMPONENT_REG.register("state",
            () -> DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    public static final DeferredHolder<EntityType<?>, EntityType<PropEntity>> PROP = ENTITY_REG.register("prop",
            () -> EntityType.Builder.<PropEntity>of(PropEntity::new, MobCategory.MISC).sized(.3f, .3f).fireImmune().clientTrackingRange(10).updateInterval(40)
                    .setShouldReceiveVelocityUpdates(false).build("dontmove:prop"));

    public static void init(IEventBus modBus) {
        ITEM_REG.register(modBus); ENTITY_REG.register(modBus); COMPONENT_REG.register(modBus); TAB_REG.register(modBus);
        TAB_REG.register("items", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.dontmove.items"))
                .icon(() -> Services.items.stack("rubber_duck")).displayItems((p, out) -> ITEMS.keySet().forEach(id -> out.accept(Services.items.stack(id)))).build());
        modBus.addListener(ItemNet::register);
        Services.items = new Items();

        var bus = NeoForge.EVENT_BUS;
        bus.addListener((ServerTickEvent.Post e) -> { Hands.tick(e.getServer()); PropEntity.flush(e.getServer()); });
        bus.addListener((ServerStoppedEvent e) -> { Hands.reset(); HitShapes.clear(); PropEntity.forget(); });
        bus.addListener((PlayerEvent.PlayerLoggedInEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && station(p)) Items.wipe(p); });
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) { if (station(p)) Services.items.dropAll(p); Hands.forget(p.getUUID()); } });
        bus.addListener((AttackEntityEvent e) -> { if (Services.station.isStation(e.getEntity().level()) && e.getEntity().getMainHandItem().getItem() instanceof PropItem) e.setCanceled(true); });
        bus.addListener((PlayerInteractEvent.LeftClickBlock e) -> { if (Services.station.isStation(e.getLevel()) && e.getItemStack().getItem() instanceof PropItem) e.setCanceled(true); });
        // any vanilla drop path still yields exactly one physical object
        bus.addListener((EntityJoinLevelEvent e) -> {
            if (e.getEntity() instanceof ItemEntity ie && e.getLevel() instanceof ServerLevel l && ie.getItem().getItem() instanceof PropItem && Services.station.isStation(l)) {
                var stack = ie.getItem().copy(); ie.setItem(net.minecraft.world.item.ItemStack.EMPTY); e.setCanceled(true);
                var pos = ie.position(); var vel = ie.getDeltaMovement();
                l.getServer().execute(() -> Services.items.spawn(l, pos, stack, vel, null));
            }
        });
    }

    private static boolean station(ServerPlayer p) { return Services.station.isStation(p.level()); }
}

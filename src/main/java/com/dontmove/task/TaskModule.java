package com.dontmove.task;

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
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Shared task catalogue. */
public final class TaskModule {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, DontMove.MODID);
    public static final DeferredHolder<EntityType<?>, EntityType<TaskFixture>> FIXTURE = ENTITIES.register("task_fixture", () ->
            EntityType.Builder.<TaskFixture>of(TaskFixture::new, MobCategory.MISC).sized(1, 1).noSummon().noSave().fireImmune().clientTrackingRange(8).updateInterval(20)
                    .setShouldReceiveVelocityUpdates(false).build("dontmove:task_fixture"));
    static TaskManager MANAGER;

    private TaskModule() {}

    public static void init(IEventBus modBus) {
        ENTITIES.register(modBus);
        TaskItems.ITEMS.register(modBus);
        modBus.addListener(TaskNet::register);
        Services.tasks = MANAGER = new TaskManager();
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> MANAGER.tick());
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) MANAGER.greet(p); });
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, (PlayerEvent.PlayerLoggedOutEvent e) -> MANAGER.releaseAll(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> MANAGER.forget());
    }
}

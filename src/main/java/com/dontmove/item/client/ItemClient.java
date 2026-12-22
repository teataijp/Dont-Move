package com.dontmove.item.client;

import com.dontmove.DontMove;
import com.dontmove.api.Services;
import com.dontmove.client.ClientState;
import com.dontmove.client.Inputs;
import com.dontmove.client.Poses;
import com.dontmove.item.Gun;
import com.dontmove.item.ItemModule;
import com.dontmove.item.ItemNet;
import com.dontmove.item.PropDef;
import com.dontmove.item.PropEntity;
import com.dontmove.item.Props;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.ArrayList;
import java.util.List;

/** Client side of the item module: models, hands, input, effects and small readouts. */
public final class ItemClient {
    private ItemClient() {}
    private static final List<PropDef> DEFS = new ArrayList<>(Props.ALL.values());
    private static ItemStack[] icons;
    private static int round = -1;

    static boolean station() { var l = Minecraft.getInstance().level; return l != null && (ClientState.station || Services.station.isStation(l)); }
    static PropDef def(int i) { return DEFS.get(Math.floorMod(i, DEFS.size())); }
    static ItemStack icon(int i) {
        if (icons == null) { icons = new ItemStack[DEFS.size()]; for (PropDef d : DEFS) icons[d.index] = new ItemStack(ItemModule.ITEMS.get(d.id).get()); }
        return icons[Math.floorMod(i, icons.length)];
    }

    public static void init(IEventBus modBus) {
        ItemNet.sink = ItemClient::receive;
        Inputs.register(HoldInput.INSTANCE);
        Inputs.register(new CarryInput());
        Poses.register(new HoldPose());
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerEntityRenderer(ItemModule.PROP.get(), PropRenderer::new));
        modBus.addListener((ModelEvent.RegisterAdditional e) -> { for (PropDef d : DEFS) if (!d.parts.isEmpty()) { e.register(PartRenderer.model(d.id, "body")); d.parts.keySet().forEach(p -> e.register(PartRenderer.model(d.id, p))); } });
        modBus.addListener((RegisterClientExtensionsEvent e) -> {
            IClientItemExtensions x = new IClientItemExtensions() { @Override public BlockEntityWithoutLevelRenderer getCustomRenderer() { return PartRenderer.get(); } };
            for (PropDef d : DEFS) if (!d.parts.isEmpty()) e.registerItem(x, ItemModule.ITEMS.get(d.id).get());
        });
        modBus.addListener((RegisterGuiLayersEvent e) -> e.registerBelowAll(DontMove.id("item_hud"), ItemHud::draw));

        var bus = NeoForge.EVENT_BUS;
        bus.addListener(EventPriority.LOW, FirstPerson::render);
        bus.addListener(ItemFx::render);
        bus.addListener((RenderPlayerEvent.Pre e) -> { PartRenderer.holder = HandAnim.of(e.getEntity().getId()); PartRenderer.local = e.getEntity() == Minecraft.getInstance().player; });
        bus.addListener((RenderPlayerEvent.Post e) -> { PartRenderer.holder = HandAnim.IDLE; PartRenderer.local = false; });
        bus.addListener((ClientTickEvent.Post e) -> tick());
        bus.addListener((ComputeFovModifierEvent e) -> { if (e.getPlayer() == Minecraft.getInstance().player && station()) e.setNewFovModifier(e.getNewFovModifier() * (1 - .24f * HandAnim.of(e.getPlayer().getId()).aim(1))); });
        bus.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> reset());
    }

    private static void reset() { HandAnim.clear(); ItemFx.clear(); ItemHud.clear(); HoldInput.INSTANCE.reset(); ClientState.ammo = -1; round = -1; }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused() || !station()) return;
        HandAnim.tick(mc.level); ItemFx.tick(mc.level); HoldInput.INSTANCE.tick(mc.player);
        if (ClientState.roundId != round) { round = ClientState.roundId; ItemFx.clear(); }
    }

    private static void receive(CustomPacketPayload p) {
        Minecraft mc = Minecraft.getInstance(); if (mc.level == null) return;
        if (p instanceof ItemNet.Motion m) {
            for (int i = 0; i < m.ids().length; i++) if (mc.level.getEntity(m.ids()[i]) instanceof PropEntity e) e.frame(m.pos()[i * 3], m.pos()[i * 3 + 1], m.pos()[i * 3 + 2], ItemNet.Motion.unpack(m.rot()[i]));
        } else if (p instanceof ItemNet.Anim a) {
            if (mc.player != null && a.entity() == mc.player.getId() && predicted(a.act())) return;
            HandAnim.play(a.entity(), a.act(), def(a.prop()));
        } else if (p instanceof ItemNet.Shot s) ItemFx.shot(s);
        else if (p instanceof ItemNet.Effect e) ItemFx.effect(e);
        else if (p instanceof ItemNet.Ammo a) ClientState.ammo = a.rounds();
        else if (p instanceof ItemNet.Scan s) ItemHud.scan(s);
    }

    /** The own hand already played these the moment the button moved. */
    private static boolean predicted(ItemNet.Act a) { return switch (a) { case SWING, AIM_ON, AIM_OFF, CHARGE_ON, CHARGE_OFF, THROW, DROP, INSPECT -> true; case FIRE, EMPTY -> HandAnim.gun(Minecraft.getInstance().player.getMainHandItem()) != null; default -> false; }; }
}

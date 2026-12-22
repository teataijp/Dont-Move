package com.dontmove.lobby.client;

import com.dontmove.DontMove;
import com.dontmove.api.Services;
import com.dontmove.client.Inputs;
import com.dontmove.client.InputContext.Action;
import com.dontmove.client.Poses;
import com.dontmove.client.ui.Ui;
import com.dontmove.lobby.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.ArrayList;
import java.util.List;

/** Client side of the shuttle: renderers, controls, prompts and poses. */
public final class LobbyClient {
    private LobbyClient() {}

    /** Everything drawn by code rather than by a block state. */
    private static List<String> models() {
        List<String> l = new ArrayList<>(List.of("hoop_net", "pin", "lane_bar", "cue", "bag", "target", "target_rail", "practice_gun", "snack_fizz", "snack_crisps", "snack_mochi", "basketball", "bowling_ball"));
        for (int i = 0; i < 16; i++) l.add("pool_ball_" + i);
        return l;
    }
    static ModelResourceLocation model(String id) { return ModelResourceLocation.standalone(DontMove.id("lobby/" + id)); }

    public static void init(IEventBus modBus) {
        modBus.addListener((ModelEvent.RegisterAdditional e) -> models().forEach(m -> e.register(model(m))));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerBlockEntityRenderer(LobbyContent.MACHINE.get(), MachineRenderer::new);
            e.registerEntityRenderer(LobbyContent.BASKETBALL.get(), BallRenderer::new);
            e.registerEntityRenderer(LobbyContent.BOWLING_BALL.get(), BallRenderer::new);
        });
        modBus.addListener((RegisterGuiLayersEvent e) -> e.registerAboveAll(DontMove.id("lobby"), (g, d) -> hud(g)));
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent e) -> { if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) MirrorRenderer.render(e); });
        Controls.register();
        Poses.register(new LobbyPoses());
    }

    /** Machine state arriving from the server. */
    public static void state(LobbyNet.State m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !(mc.level.getBlockEntity(m.pos()) instanceof MachineEntity e)) return;
        e.accept(m.data());
        if (mc.player != null && e.machine().uses(mc.player)) Controls.engaged = m.pos();
    }

    private static void hud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.screen != null || !Services.station.isStation(mc.level)) return;
        int cx = g.guiWidth() / 2, y = g.guiHeight() / 2;
        float charge = Controls.charge();
        if (charge > 0) { Ui.bar(g, cx - 30, y + 14, 60, 4, charge, charge > .97f ? Ui.AMBER : Ui.CYAN); }
        int by = g.guiHeight() - 44;
        Machine m = Controls.machine();
        if (m instanceof PoolTable t) {
            if (!t.rolling()) Ui.prompt(g, Inputs.keyName.apply(Action.ATTACK), tr("hint_pool"), cx, by);
            Ui.prompt(g, Inputs.keyName.apply(Action.JUMP), tr("hint_leave"), cx, by + 18);
        } else if (m instanceof Arcade) {
            Ui.prompt(g, Inputs.keyName.apply(Action.FORWARD) + Inputs.keyName.apply(Action.LEFT) + Inputs.keyName.apply(Action.BACK) + Inputs.keyName.apply(Action.RIGHT), tr("hint_arcade"), cx, by);
            Ui.prompt(g, Inputs.keyName.apply(Action.JUMP), tr("hint_leave"), cx, by + 18);
        } else if (Controls.gear() != null) {
            LobbyItem.Kind k = Controls.gear();
            if (k == LobbyItem.Kind.PRACTICE_GUN) {
                int left = LobbyItem.charges(mc.player.getMainHandItem());
                for (int i = 0; i < LobbyItem.SHOTS; i++) g.fill(cx - 36 + i * 6, y + 24, cx - 32 + i * 6, y + 30, i < left ? Ui.CYAN : 0x60304050);
                if (left == 0) Ui.centered(g, tr("hint_empty").getString(), cx, y + 34, Ui.AMBER);
            } else Ui.prompt(g, Inputs.keyName.apply(Action.ATTACK), tr(k.ball() ? "hint_throw" : "hint_eat"), cx, by + 18);
        } else if (Controls.onStage()) {
            PhotoBooth b = Controls.booth();
            if (b != null) Ui.prompt(g, Inputs.keyName.apply(Action.ATTACK), tr("hint_pose", Figure.POSES[b.pose(mc.player.getUUID())]), cx, by + 18);
        } else if (Controls.atBag()) Ui.prompt(g, Inputs.keyName.apply(Action.ATTACK), tr("hint_bag"), cx, by + 18);
    }
    static Component tr(String k, Object... a) { return Component.translatable("lobby.dontmove." + k, a); }
}

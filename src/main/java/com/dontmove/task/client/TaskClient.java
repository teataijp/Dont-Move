package com.dontmove.task.client;

import com.dontmove.DontMove;
import com.dontmove.client.ClientState;
import com.dontmove.client.Inputs;
import com.dontmove.client.InputContext.Action;
import com.dontmove.client.Poses;
import com.dontmove.client.ui.Ui;
import com.dontmove.task.*;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;

/** Client side of this module: renderer, small overlays, held-use input, pad input and work poses. */
public final class TaskClient {
    private static final ResourceLocation ICONS = DontMove.id("textures/entity/task/icons.png");
    private static ItemStack shown = ItemStack.EMPTY;
    private static int shownTicks;

    private TaskClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(FixtureRenderer::models);
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerEntityRenderer(TaskModule.FIXTURE.get(), FixtureRenderer::new));
        modBus.addListener((RegisterGuiLayersEvent e) -> e.registerAboveAll(DontMove.id("task"), TaskClient::hud));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> TaskClientState.reset());
        Inputs.register(new TaskInputs.Pad());
        Inputs.register(new TaskInputs.Hold());
        Poses.register(new WorkPose());
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused()) return;
        TaskClientState.tick();
        if (ClientState.station) WorkPose.scan(mc.level);
        ItemStack held = mc.player.getMainHandItem();
        if (!ItemStack.isSameItemSameComponents(held, shown)) { shown = held.copy(); shownTicks = TaskItems.isTask(held) ? 70 : 0; }
        if (shownTicks > 0) shownTicks--;
    }

    private static void hud(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null || !ClientState.living()) return;
        int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
        if (TaskClientState.noteTicks > 0) {
            String s = Component.translatable("task.dontmove.note." + TaskClientState.note).getString();
            int a = Math.min(255, TaskClientState.noteTicks * 25), w = Ui.font().width(s);
            int y = Ui.lowPrompt(g.guiHeight()) - 18;
            if (y < cy + 10) y += 36;
            if (a > 12) {
                g.fill(cx - w / 2 - 14, y, cx + w / 2 + 5, y + 13, Math.min(a, 150) << 24 | 0x0A1220);
                icon(g, TaskClientState.noteGood ? Painter.CHECK : Painter.CROSS, cx - w / 2 - 12, y + 2, 9, a << 24 | (TaskClientState.noteGood ? Ui.GREEN : Ui.RED) & 0xFFFFFF, 0);
                Ui.text(g, s, cx - w / 2, y + 3, a << 24 | Ui.INK & 0xFFFFFF);
            }
        }
        if (TaskClientState.pad) padHud(g, cx, g.guiHeight() - 74);
        else if (shownTicks > 0 && TaskItems.isTask(shown)) held(g, cx, g.guiHeight() - 58, shown);
    }

    /** Four keys, lit by the operator's own last press, and the way off. */
    private static void padHud(GuiGraphics g, int cx, int y) {
        String[] key = {Inputs.keyName.apply(Action.FORWARD), Inputs.keyName.apply(Action.LEFT), Inputs.keyName.apply(Action.BACK), Inputs.keyName.apply(Action.RIGHT)};
        int[] turn = {0, 270, 180, 90};
        boolean flash = TaskClientState.padFlash > 0;
        for (int i = 0; i < 4; i++) {
            int x = cx - 62 + i * 32;
            Ui.panel(g, x, y, 28, 26);
            int c = !flash ? Ui.INK : TaskClientState.padResult == 2 ? Ui.RED : i == TaskInputs.lastKey ? Ui.GREEN : Ui.INK;
            icon(g, Painter.ARROW, x + 8, y + 3, 12, c | 0xFF000000, turn[i]);
            Ui.centered(g, key[i], x + 14, y + 16, Ui.DIM);
        }
        Ui.centered(g, Component.translatable(TaskClientState.padReader ? "task.dontmove.pad.go" : "task.dontmove.pad.no_reader").getString(), cx, y - 13, TaskClientState.padReader ? Ui.CYAN : Ui.AMBER);
        Ui.prompt(g, Inputs.keyName.apply(Action.JUMP), Component.translatable("task.dontmove.pad.exit"), cx, y + 30);
    }

    private static void held(GuiGraphics g, int cx, int y, ItemStack s) {
        String name = s.getHoverName().getString();
        var d = TaskItems.data(s);
        int[] v = TaskItems.is(s, TaskItems.FLASK) ? d.getIntArray("v") : new int[0];
        boolean cell = TaskItems.is(s, TaskItems.CELL);
        int extra = v.length == 4 ? 4 * 32 : cell ? 60 : 0, w = Math.max(Ui.font().width(name), extra) + 12, h = extra > 0 ? 26 : 14;
        Ui.panel(g, cx - w / 2, y - h, w, h);
        Ui.centered(g, name, cx, y - h + 3, Ui.INK);
        if (v.length == 4) for (int i = 0; i < 4; i++) { int x = cx - 62 + i * 32; icon(g, i + 1, x, y - 12, 9, Draw.MARK[i], 0); Ui.text(g, String.valueOf(v[i] * 5), x + 12, y - 11, Ui.INK); }
        if (cell) { float q = d.getInt("q") / 1000f; Ui.bar(g, cx - 30, y - 9, 60, 4, q, q >= 1 ? Ui.GREEN : Ui.AMBER); }
    }

    private static void icon(GuiGraphics g, int id, int x, int y, int size, int argb, int deg) {
        g.pose().pushPose();
        g.pose().translate(x + size / 2f, y + size / 2f, 0);
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(deg));
        g.pose().translate(-size / 2f, -size / 2f, 0);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        g.setColor((argb >> 16 & 255) / 255f, (argb >> 8 & 255) / 255f, (argb & 255) / 255f, (argb >>> 24) / 255f);
        g.blit(ICONS, 0, 0, size, size, id % 8 * 64, id / 8 * 64, 64, 64, 512, 512);
        g.setColor(1, 1, 1, 1);
        g.pose().popPose();
    }
}

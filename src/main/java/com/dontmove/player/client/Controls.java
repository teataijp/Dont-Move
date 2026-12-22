package com.dontmove.player.client;

import com.dontmove.client.ClientState;
import com.dontmove.client.InputContext.Action;
import com.dontmove.client.Inputs;
import com.dontmove.core.RoundPhase;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.client.gui.screens.social.SocialInteractionsScreen;
import net.minecraft.client.player.Input;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.*;
import org.lwjgl.glfw.GLFW;

import java.util.function.Consumer;

/** Feeds raw key and mouse edges into the router in the order they happened, and keeps vanilla from hearing them. */
public final class Controls {
    static final InputRouter ROUTER = new InputRouter(Inputs.contexts());
    private static final Action[] ACTIONS = Action.values();
    private static int wheelRest;
    private Controls() {}

    static void listen(IEventBus bus) {
        Inputs.keyName = Keys::name;
        bus.addListener(EventPriority.HIGHEST, Controls::key);
        bus.addListener(EventPriority.HIGHEST, Controls::mouse);
        bus.addListener(EventPriority.HIGHEST, Controls::wheel);
        bus.addListener(EventPriority.LOWEST, Controls::movement);
        bus.addListener(EventPriority.HIGHEST, (InputEvent.InteractionKeyMappingTriggered e) -> { if (PlayerClient.onStation()) { e.setSwingHand(false); e.setCanceled(true); } });
        bus.addListener((ScreenEvent.Opening e) -> {
            var s = e.getNewScreen();
            if (PlayerClient.onStation() && (s instanceof EffectRenderingInventoryScreen<?> || s instanceof AdvancementsScreen || s instanceof SocialInteractionsScreen)) e.setCanceled(true);
        });
    }

    private static boolean listening(Minecraft mc) { return mc.player != null && mc.screen == null && mc.getOverlay() == null && PlayerClient.onStation(); }

    private static void key(InputEvent.Key e) {
        if (e.getAction() == GLFW.GLFW_REPEAT || !PlayerClient.onStation()) return;
        Minecraft mc = Minecraft.getInstance();
        boolean press = e.getAction() == GLFW.GLFW_PRESS;
        if (press && (!listening(mc) || InputConstants.isKeyDown(mc.getWindow().getWindow(), GLFW.GLFW_KEY_F3))) return;
        boolean own = false;
        for (Action a : ACTIONS) if (Keys.of(a).matches(e.getKey(), e.getScanCode())) {
            if (press) ROUTER.down(a); else ROUTER.up(a);
            own |= Keys.isOurs(Keys.of(a));
        }
        // Another mod's shortcut on the same key (voice chat's V menu, for one) must not open over the game.
        if (press && own) for (KeyMapping k : mc.options.keyMappings) if (!Keys.isOurs(k) && k.matches(e.getKey(), e.getScanCode())) drain(k);
    }

    private static void mouse(InputEvent.MouseButton.Pre e) {
        if (!PlayerClient.onStation()) return;
        Minecraft mc = Minecraft.getInstance();
        boolean press = e.getAction() == GLFW.GLFW_PRESS;
        if (press && (!listening(mc) || !mc.mouseHandler.isMouseGrabbed())) return;
        for (Action a : ACTIONS) if (Keys.of(a).matchesMouse(e.getButton())) { if (press) ROUTER.down(a); else ROUTER.up(a); }
    }

    private static void wheel(InputEvent.MouseScrollingEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (!listening(mc)) return;
        e.setCanceled(true);
        if (wheelRest > 0 || e.getScrollDeltaY() == 0) return;
        wheelRest = 3; // one notch, one swap, even on free-spinning wheels and touchpads
        ROUTER.tap(Action.SWAP);
    }

    /** Start of every client tick on the station. */
    static void tick(Minecraft mc) {
        if (wheelRest > 0) wheelRest--;
        if (mc.screen != null || mc.getOverlay() != null) ROUTER.releaseAll(); else ROUTER.tick();
    }

    public static boolean lookLocked() { return PlayerClient.onStation() && ROUTER.blocksLook(); }

    private static void movement(MovementInputUpdateEvent e) {
        if (!PlayerClient.onStation()) return;
        Input in = e.getInput();
        if (ROUTER.blocksMovement()) {
            in.up = in.down = in.left = in.right = in.jumping = in.shiftKeyDown = false;
            in.leftImpulse = in.forwardImpulse = 0;
        } else {
            boolean cut = false;
            if (in.up && ROUTER.owned(Action.FORWARD)) { in.up = false; cut = true; }
            if (in.down && ROUTER.owned(Action.BACK)) { in.down = false; cut = true; }
            if (in.left && ROUTER.owned(Action.LEFT)) { in.left = false; cut = true; }
            if (in.right && ROUTER.owned(Action.RIGHT)) { in.right = false; cut = true; }
            if (cut) {
                float scale = Math.max(Math.abs(in.leftImpulse), Math.abs(in.forwardImpulse));
                in.forwardImpulse = ((in.up ? 1 : 0) - (in.down ? 1 : 0)) * scale;
                in.leftImpulse = ((in.left ? 1 : 0) - (in.right ? 1 : 0)) * scale;
            }
            if (ROUTER.owned(Action.JUMP)) in.jumping = false;
            if (ROUTER.owned(Action.CROUCH)) in.shiftKeyDown = false;
        }
        Locomotor.input(Minecraft.getInstance().player, in);
    }

    private static void drain(KeyMapping k) { while (k.consumeClick()) {} }

    private static boolean mayChat(Minecraft mc) {
        return ClientState.phase != RoundPhase.ACTIVE && ClientState.phase != RoundPhase.REVEAL || mc.player.hasPermissions(2);
    }

    /** Stands in for Minecraft.handleKeybinds: perspective, plus chat outside active play. Everything else is swallowed. */
    public static boolean replaceVanillaKeys(Minecraft mc, Consumer<String> openChat) {
        if (mc.player == null || !PlayerClient.onStation()) return false;
        Options o = mc.options;
        while (o.keyTogglePerspective.consumeClick()) {
            CameraType was = o.getCameraType();
            o.setCameraType(was.cycle());
            if (was.isFirstPerson() != o.getCameraType().isFirstPerson()) mc.gameRenderer.checkEntityPostEffect(o.getCameraType().isFirstPerson() ? mc.getCameraEntity() : null);
            mc.levelRenderer.needsUpdate();
        }
        boolean chat = false, command = false;
        while (o.keyChat.consumeClick()) chat = true;
        while (o.keyCommand.consumeClick()) command = true;
        if ((chat || command) && mc.screen == null && mc.getOverlay() == null && mayChat(mc)) openChat.accept(command && !chat ? "/" : "");
        for (KeyMapping k : o.keyHotbarSlots) drain(k);
        drain(o.keySmoothCamera); drain(o.keySocialInteractions); drain(o.keyInventory); drain(o.keyAdvancements); drain(o.keySwapOffhand);
        drain(o.keyDrop); drain(o.keyAttack); drain(o.keyUse); drain(o.keyPickItem);
        return true;
    }
}

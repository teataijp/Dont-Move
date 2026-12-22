package com.dontmove.round.client;

import com.dontmove.DontMove;
import com.dontmove.alien.client.AlienViews;
import com.dontmove.core.Role;
import com.dontmove.round.RoundNet;
import com.mojang.authlib.GameProfile;
import com.stalker.network.ClientState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.PlayerModelPart;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Stand-ins for the results line-up. They exist only in this list, never in the level, and carry a random id so that
 * playing the creature transformation on one cannot touch the state of the real player.
 */
final class Lineup {
    /** Ticks into the results at which the aliens start to change. */
    static final int CHANGE = 18;
    /** Size of the creature relative to a person, so that it hides neither the title nor its neighbours. */
    private static final float CREATURE = .5f;
    /** Pixels per block and slot pixel at which its spread arms, about four blocks, only just reach past the card. */
    private static final float CREATURE_WIDTH = .305f;

    private static final class Actor extends RemotePlayer {
        final GameProfile original;
        final boolean alien;
        boolean broken;
        Actor(ClientLevel level, RoundNet.Line line) {
            super(level, new GameProfile(UUID.randomUUID(), "lineup"));
            original = line.profile(); alien = line.role() == Role.ALIEN;
        }
        @Override public PlayerSkin getSkin() { return Minecraft.getInstance().getSkinManager().getInsecureSkin(original); }
        @Override public boolean isModelPartShown(PlayerModelPart part) { return part != PlayerModelPart.CAPE; }
        @Override public boolean shouldShowName() { return false; }
    }

    private static final List<Actor> ACTORS = new ArrayList<>();
    private static boolean changed;
    private Lineup() {}

    static void build(RoundNet.Results r) {
        clear();
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        for (RoundNet.Line l : r.lines()) {
            Actor a = new Actor(mc.level, l);
            a.setPos(mc.player.position());
            if (a.alien) AlienViews.standIn(a.getUUID(), true);
            ACTORS.add(a);
        }
    }

    static void clear() {
        for (Actor a : ACTORS) if (a.alien) { ClientState.setStalker(a.getUUID(), false, false); AlienViews.standIn(a.getUUID(), false); }
        ACTORS.clear();
        changed = false;
    }

    static void tick() {
        if (ACTORS.isEmpty()) return;
        for (Actor a : ACTORS) a.tickCount++;
        if (!changed && com.dontmove.client.ClientState.phase == com.dontmove.core.RoundPhase.RESULTS && RoundClientNet.resultsAge() >= CHANGE) {
            changed = true;
            for (Actor a : ACTORS) if (a.alien) ClientState.setStalker(a.getUUID(), true, true);
        }
    }

    /** Feet at (x, y); size is GUI pixels per block, slot the width of one card. */
    static void draw(GuiGraphics g, int index, float x, float y, float size, float slot, float time) {
        if (index >= ACTORS.size()) return;
        Actor a = ACTORS.get(index);
        if (a.broken) return;
        if (a.alien && ClientState.isStalker(a.getUUID())) { // the creature is far larger than its card: shrink while changing
            float k = ClientState.morphProgress(a.getUUID());
            size = Mth.lerp(k < 0 ? 1 : Math.min(1, k * 2.5f), size, Math.min(size * CREATURE, slot * CREATURE_WIDTH));
        }
        float sway = Mth.sin(time * 0.07f + index * 1.7f) * 9;
        a.yBodyRot = a.yBodyRotO = 180 + sway;
        a.setYRot(180 + sway * 1.6f); a.yRotO = a.getYRot();
        a.yHeadRot = a.yHeadRotO = a.getYRot();
        a.setXRot(Mth.sin(time * 0.05f + index) * 5); a.xRotO = a.getXRot();
        try { InventoryScreen.renderEntityInInventory(g, x, y, size, new Vector3f(), new Quaternionf().rotateZ(Mth.PI), null, a); }
        catch (RuntimeException e) { a.broken = true; DontMove.LOG.warn("Results stand-in could not be drawn", e); }
    }
}

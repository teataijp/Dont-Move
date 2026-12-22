package com.dontmove.api;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import javax.annotation.Nullable;

/**
 * Implemented by blocks and entities that respond to right click. The player module owns targeting, the on-screen
 * prompt and the reach, line-of-sight and phase checks, then calls interact on the server thread.
 */
public interface Interactive {
    /** Short verb phrase such as "Open valve", or null when nothing can be done now. Called on the client every frame. */
    @Nullable Component prompt(Player player, ItemStack held, HitResult hit);
    /** Workstations with their own lettering ask for the prompt in the lower part of the screen, clear of what they show. */
    default boolean promptBelow() { return false; }
    /** Returns true when the click did something. */
    boolean interact(ServerPlayer player, ItemStack held, HitResult hit);
}

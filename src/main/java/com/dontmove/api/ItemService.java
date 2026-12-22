package com.dontmove.api;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import javax.annotation.Nullable;

/** Implemented by the item module. Items exist either in a player's slot 0/1 or as one PropEntity, never both. */
public interface ItemService {
    /** Moves the stack into the world. Caller must already have removed it from its owner. */
    default @Nullable Entity spawn(ServerLevel level, Vec3 pos, ItemStack stack, Vec3 velocity, @Nullable ServerPlayer thrower) { return null; }
    /** Drops both slots exactly once (death, forward morph, disconnect). */
    default void dropAll(ServerPlayer p) {}
    /** Heavy involuntary impact: throws the selected item only. */
    default void ejectVisible(ServerPlayer p, Vec3 velocity) {}
    /** Places this round's firearms, knife, crowbar and props. Deterministic for a seed. */
    default void spawnRound(ServerLevel level, long seed) {}
    /** Deletes every loose item, and clears all player slots. */
    default void clearAll(ServerLevel level) {}
    /** Stack for a registered prop id such as "wrench"; empty when unknown. */
    default ItemStack stack(String propId) { return ItemStack.EMPTY; }
}

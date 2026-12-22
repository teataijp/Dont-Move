package com.dontmove.item;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Every weapon and prop. All behaviour comes from its PropDef; vanilla attack and use paths are switched off. */
public final class PropItem extends Item {
    public final PropDef def;
    public final Gun gun;

    public PropItem(PropDef def) { super(new Properties().stacksTo(1)); this.def = def; gun = Gun.of(def.id); }

    public static PropDef def(ItemStack s) { return s.getItem() instanceof PropItem p ? p.def : null; }
    public static int state(ItemStack s) { return s.getOrDefault(ItemModule.STATE.get(), 0); }
    public static void state(ItemStack s, int v) { if (v == 0) s.remove(ItemModule.STATE.get()); else s.set(ItemModule.STATE.get(), v); }
    public static Secret secret(ItemStack s) { return s.getOrDefault(ItemModule.SECRET.get(), Secret.HIDDEN); }
    public static int serial(ItemStack s) { return secret(s).serial(); }

    @Override public boolean canAttackBlock(BlockState s, Level l, BlockPos p, Player pl) { return false; }
    @Override public boolean onEntitySwing(ItemStack s, LivingEntity e, InteractionHand h) { return true; }
    @Override public boolean onLeftClickEntity(ItemStack s, Player p, Entity e) { return true; }
    @Override public boolean canFitInsideContainerItems() { return false; }
    @Override public boolean shouldCauseReequipAnimation(ItemStack a, ItemStack b, boolean slot) { return slot || a.getItem() != b.getItem(); }
}

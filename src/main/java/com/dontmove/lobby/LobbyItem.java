package com.dontmove.lobby;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Practice gear and snacks. Exists only aboard the shuttle while the lobby is open; anywhere else it removes itself. */
public final class LobbyItem extends Item {
    public enum Kind {
        BASKETBALL, BOWLING_BALL, PRACTICE_GUN, FIZZ, CRISPS, MOCHI;
        public String id() { return name().toLowerCase(java.util.Locale.ROOT); }
        public boolean ball() { return this == BASKETBALL || this == BOWLING_BALL; }
        public boolean snack() { return ordinal() >= FIZZ.ordinal(); }
    }
    public static final int SHOTS = 12;
    public final Kind kind;

    LobbyItem(Kind k) { super(new Properties().stacksTo(1)); kind = k; }

    public static Kind kind(ItemStack s) { return s.getItem() instanceof LobbyItem i ? i.kind : null; }
    public static ItemStack stack(Kind k) {
        ItemStack s = new ItemStack(LobbyContent.GEAR.get(k).get());
        if (k == Kind.PRACTICE_GUN) s.set(LobbyContent.CHARGES.get(), SHOTS);
        return s;
    }
    public static int charges(ItemStack s) { return s.getOrDefault(LobbyContent.CHARGES.get(), 0); }

    @Override public void inventoryTick(ItemStack s, Level l, Entity e, int slot, boolean selected) { if (e instanceof ServerPlayer p && !Lobby.gearAllowed(p)) s.setCount(0); }
    @Override public boolean canAttackBlock(net.minecraft.world.level.block.state.BlockState s, Level l, net.minecraft.core.BlockPos p, net.minecraft.world.entity.player.Player pl) { return false; }
    @Override public boolean shouldCauseReequipAnimation(ItemStack a, ItemStack b, boolean slotChanged) { return slotChanged || !a.is(b.getItem()); }
}

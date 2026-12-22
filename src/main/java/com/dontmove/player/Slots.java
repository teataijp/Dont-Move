package com.dontmove.player;

import com.dontmove.api.Services;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Two hands, two slots. Everything else in the vanilla inventory stays empty. */
public final class Slots {
    private Slots() {}

    /** Where a picked up item goes: the empty selected slot, else the other empty slot, else -1. Backs vanilla Inventory.add on the station. */
    public static int free(Inventory inv) {
        int s = inv.selected == 1 ? 1 : 0;
        return inv.getItem(s).isEmpty() ? s : inv.getItem(1 - s).isEmpty() ? 1 - s : -1;
    }

    static void enforce(ServerPlayer p) {
        Inventory inv = p.getInventory();
        if (inv.selected < 0 || inv.selected > 1) {
            inv.selected = 0;
            p.connection.send(new ClientboundSetCarriedItemPacket(0));
        }
        for (int i = 2, n = inv.getContainerSize(); i < n; i++) {
            if (inv.getItem(i).isEmpty()) continue;
            relocate(p, inv.removeItemNoUpdate(i));
        }
        if (!p.containerMenu.getCarried().isEmpty()) {
            ItemStack s = p.containerMenu.getCarried();
            p.containerMenu.setCarried(ItemStack.EMPTY);
            relocate(p, s);
        }
    }

    /** The same instance moves to a hand, or into the world when both are full. */
    private static void relocate(ServerPlayer p, ItemStack s) {
        int slot = free(p.getInventory());
        if (slot >= 0) p.getInventory().setItem(slot, s);
        else if (Services.items.spawn(p.serverLevel(), p.getEyePosition().subtract(0, 0.4, 0), s, Vec3.ZERO, null) == null) p.drop(s, false);
    }
}

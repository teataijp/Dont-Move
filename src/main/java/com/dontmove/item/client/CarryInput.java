package com.dontmove.item.client;

import com.dontmove.api.Sfx;
import com.dontmove.client.ClientState;
import com.dontmove.client.InputContext;
import com.dontmove.core.Form;
import com.dontmove.item.ItemNet;
import com.dontmove.item.ItemNet.Act;
import com.dontmove.item.ItemNet.Req;
import com.dontmove.item.PropDef;
import com.dontmove.item.PropItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** Swinging, dropping and throwing job components. Everything else about them is an ordinary use of the hands. */
final class CarryInput implements InputContext {
    private static final int THROW_TICKS = 5;
    private float ready;
    private ItemStack held = ItemStack.EMPTY;

    private static LocalPlayer me() { return Minecraft.getInstance().player; }

    @Override public int priority() { return 305; }
    @Override public boolean active() {
        LocalPlayer p = me();
        return p != null && ItemClient.station() && p.getInventory().selected <= 1 && p.getMainHandItem().getItem() instanceof PropItem.Carried && ClientState.living()
                && ClientState.form(p.getUUID()) == Form.HUMAN && !ClientState.bodies.containsKey(p.getUUID()) && !ClientState.captures.containsKey(p.getUUID());
    }
    @Override public boolean press(Action a) {
        if (a == Action.ATTACK) {
            LocalPlayer p = me();
            float t = HandAnim.now(0);
            if (t < ready) return true;
            PropDef d = PropItem.body(p.getMainHandItem());
            ready = t + d.cooldown;
            send(Req.DOWN);
            p.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            Sfx.play(p.level(), p.getEyePosition(), d.mass > 1.1 ? "item.swing_heavy" : "item.swing_light", .6f, 1);
            return true;
        }
        if (a != Action.THROW) return false;
        held = me().getMainHandItem();
        send(Req.CHARGE_ON);
        return true;
    }
    @Override public void release(Action a, int ticks) {
        LocalPlayer p = me();
        if (p == null || a != Action.THROW) return;
        // swapped or taken away meanwhile: whatever is in the hand now was never meant to go
        if (!active() || !ItemStack.isSameItem(held, p.getMainHandItem())) { send(Req.CHARGE_OFF); return; }
        PropDef d = PropItem.body(p.getMainHandItem());
        boolean far = ticks >= THROW_TICKS;
        send(far ? Req.THROW : Req.DROP);
        HandAnim.play(p.getId(), far ? Act.THROW : Act.DROP, d);
    }
    private static void send(Req r) {
        LocalPlayer p = me();
        PacketDistributor.sendToServer(new ItemNet.Action(ClientState.roundId, r, p.getInventory().selected, p.getYRot(), p.getXRot()));
    }
}

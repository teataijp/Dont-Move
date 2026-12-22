package com.dontmove.body.client;

import com.dontmove.body.BodyNet;
import com.dontmove.client.ClientState;
import com.dontmove.client.InputContext;
import com.dontmove.core.Form;
import com.dontmove.core.RoundPhase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** Z to go limp, Space to get up. */
final class BodyInput {
    private BodyInput() {}

    /** Owns every key while limp, so nothing leaks into hands, weapons or tasks. The map and host panel stay usable. */
    static final class Down implements InputContext {
        @Override public int priority() { return 900; }
        @Override public boolean active() { return BodyClient.local() != null; }
        @Override public boolean blocksMovement() { return true; }
        @Override public boolean press(Action a) {
            if (a == Action.MAP || a == Action.HOST) return false;
            Limp l = BodyClient.local();
            if (a == Action.JUMP && l != null) {
                l.queued = true;
                PacketDistributor.sendToServer(new BodyNet.Recover(ClientState.roundId, l.serial));
            }
            return true;
        }
    }

    static final class Collapse implements InputContext {
        @Override public int priority() { return 150; }
        @Override public boolean active() {
            LocalPlayer me = Minecraft.getInstance().player;
            return me != null && ClientState.station && !ClientState.ghost && !me.isSpectator() && !me.getAbilities().flying
                    && (ClientState.phase == RoundPhase.LOBBY || ClientState.living())
                    && ClientState.form(me.getUUID()) == Form.HUMAN && !ClientState.captures.containsKey(me.getUUID());
        }
        @Override public boolean press(Action a) {
            LocalPlayer me = Minecraft.getInstance().player;
            if (a != Action.RAGDOLL || me == null) return false;
            PacketDistributor.sendToServer(new BodyNet.Collapse(ClientState.roundId, me.position().subtract(me.xo, me.yo, me.zo).lengthSqr() > 9
                    ? me.getDeltaMovement() : me.position().subtract(me.xo, me.yo, me.zo)));
            return true;
        }
    }
}

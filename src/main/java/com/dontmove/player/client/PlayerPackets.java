package com.dontmove.player.client;

import com.dontmove.client.CameraFx;
import com.dontmove.client.ClientState;
import com.dontmove.player.Payloads;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

/** Client handlers. Main thread. */
public final class PlayerPackets {
    private PlayerPackets() {}

    public static void act(Payloads.Act m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.level.getEntity(m.entityId()) instanceof Player p) BodyMotion.of(p).flags(m.flags());
    }

    public static void vitals(Payloads.Vitals m) {
        boolean samePool = m.creature() == Hud.creature && m.max() == ClientState.maxHealth;
        float before = ClientState.health;
        ClientState.health = m.health(); ClientState.maxHealth = m.max();
        Hud.vitals(m, samePool ? m.health() - before : 0);
        if (samePool && m.health() < before - 0.01f) CameraFx.shake(Math.min(1.2f, 0.25f + (before - m.health()) * 0.06f));
        Locomotor.STAMINA.reconcile(m.stamina(), m.suppressed());
    }

    public static void shove(Payloads.Shove m) {
        var p = Minecraft.getInstance().player;
        if (p != null && Locomotor.normal(p) && m.velocity().lengthSqr() < 4) p.setDeltaMovement(p.getDeltaMovement().add(m.velocity()));
    }
}

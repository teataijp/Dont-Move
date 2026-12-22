package com.dontmove.api;

import com.dontmove.DontMove;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import javax.annotation.Nullable;

/**
 * Audible effects by name, e.g. play(level, pos, "weapon.shotgun_fire", 1, 1). The name is a key in sounds.json.
 * Gameplay detection is separate: call Services.noise as well.
 */
public final class Sfx {
    private Sfx() {}

    public static SoundEvent event(String name) { return SoundEvent.createVariableRangeEvent(DontMove.id(name)); }

    /** Server: heard by everyone in range. Client: heard locally. */
    public static void play(Level level, Vec3 pos, String name, float volume, float pitch) {
        if (level.isClientSide) level.playLocalSound(pos.x, pos.y, pos.z, event(name), SoundSource.PLAYERS, volume, pitch, false);
        else level.playSound(null, pos.x, pos.y, pos.z, event(name), SoundSource.PLAYERS, volume, pitch);
    }

    /** Server: everyone except one player (who predicted it). */
    public static void playExcept(@Nullable Player except, Entity at, String name, float volume, float pitch) {
        at.level().playSound(except, at.getX(), at.getY(), at.getZ(), event(name), SoundSource.PLAYERS, volume, pitch);
    }
}

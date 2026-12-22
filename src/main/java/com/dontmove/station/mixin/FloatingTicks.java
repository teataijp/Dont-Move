package com.dontmove.station.mixin;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Riding the crane is standing on an entity, which vanilla would otherwise kick as floating. */
@Mixin(ServerGamePacketListenerImpl.class)
public interface FloatingTicks {
    @Accessor("aboveGroundTickCount") void dontmove$setAboveGroundTicks(int ticks);
}

package com.dontmove.audio.mixin;

import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Level and pitch as asked for. The getters need a chosen take and fail before the engine has picked one. */
@Mixin(AbstractSoundInstance.class)
public interface SoundInstanceAccessor {
    @Accessor("volume") float dontmove$volume();
    @Accessor("pitch") float dontmove$pitch();
}

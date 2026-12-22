package com.dontmove.audio;

import com.dontmove.api.Services;
import com.dontmove.audio.voice.VoiceRouter;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Noise pulses, acoustics, voice routing and the station address system. */
public final class AudioModule {
    public static final NoiseEngine NOISE = new NoiseEngine();
    public static final VoiceRouter VOICE = new VoiceRouter(NOISE::voice);
    private static final Announcer ANNOUNCER = new Announcer();
    private static StationAcoustics acoustics;

    private AudioModule() {}

    public static void init(IEventBus modBus) {
        Services.noise = NOISE;
        Services.voice = VOICE;
        modBus.addListener(AudioPayloads::register);
        // lowest: noises made by other modules in the same tick phase are judged in that tick
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (ServerTickEvent.Post e) -> tick(e.getServer()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> { NOISE.flush(e.getEntity().getUUID()); if (e.getEntity() instanceof ServerPlayer) VOICE.forget(e.getEntity().getUUID()); });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> { NOISE.clearAll(); VOICE.clear(); acoustics = null; });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, AudioModule::range);
    }

    private static void tick(MinecraftServer server) {
        if (!Services.station.isStation(server.overworld())) return;
        if (acoustics == null || acoustics.level() != server.overworld()) acoustics = new StationAcoustics(server.overworld());
        acoustics.tick(Services.round.roundId());
        NOISE.tick(server, acoustics);
        VOICE.tick(server, acoustics);
        ANNOUNCER.tick(server);
    }

    /** Broadcasts our sounds as far as their attenuation reaches; the vanilla packet range would stop at 16 blocks. */
    private static void range(PlayLevelSoundEvent.AtPosition e) {
        if (e.getLevel().isClientSide || e.getSound() == null) return;
        SoundEvent s = e.getSound().value();
        SoundEvent wide = SoundRanges.widen(s);
        if (wide != s) e.setSound(Holder.direct(wide));
    }
}

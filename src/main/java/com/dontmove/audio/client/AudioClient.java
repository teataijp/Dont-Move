package com.dontmove.audio.client;

import com.dontmove.DontMove;
import com.dontmove.alien.client.AlienVision;
import com.dontmove.api.Services;
import com.dontmove.audio.AudioPayloads;
import com.dontmove.audio.StationAcoustics;
import com.dontmove.client.ClientState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundSourceEvent;
import net.neoforged.neoforge.client.event.sound.PlayStreamingSourceEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Client side of this module. */
public final class AudioClient {
    private static ClientLevel level;
    private static volatile boolean station;

    private AudioClient() {}

    /** Safe from any thread. */
    static boolean station() { return station; }

    /** For diagnostics: ambience really playing and whether room acoustics run on this sound device. */
    public static String status() { return "beds [" + Ambience.playing() + "] acoustics " + Efx.state(); }

    public static void init(IEventBus modBus) {
        AudioPayloads.client = AudioClient::receive;
        modBus.addListener((RegisterGuiLayersEvent e) -> e.registerAboveAll(DontMove.id("announcements"), AddressSystem::render));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, SoundShaper::onPlay);
        NeoForge.EVENT_BUS.addListener((PlaySoundSourceEvent e) -> SoundShaper.onSource(e));
        NeoForge.EVENT_BUS.addListener((PlayStreamingSourceEvent e) -> SoundShaper.onSource(e));
        NeoForge.EVENT_BUS.addListener((SelectMusicEvent e) -> { if (station) e.overrideMusic(null); });
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != level) {
            level = mc.level;
            station = level != null && Services.station.isStation(level);
            SoundShaper.reset(); Ambience.reset(); AddressSystem.reset(); ClientVoice.reset();
            if (station) SoundShaper.acoustics = new StationAcoustics(level);
        }
        if (!station || mc.player == null || mc.isPaused()) return;
        SoundShaper.acoustics.tick(ClientState.roundId);
        SoundShaper.tick();
        Ambience.tick(mc.gameRenderer.getMainCamera().getPosition());
        AddressSystem.tick();
    }

    private static void receive(CustomPacketPayload p) {
        if (p instanceof AudioPayloads.Pulse x) AlienVision.pulse(x.entity(), x.ticks());
        else if (p instanceof AudioPayloads.Disturbance x) AlienVision.disturbance(new Vec3(x.x(), x.y(), x.z()), x.ticks());
        else if (p instanceof AudioPayloads.VoiceCut x) ClientVoice.cut(x.speaker(), x.epoch());
        else if (p instanceof AudioPayloads.Announce x && station) AddressSystem.announce(x.line(), Minecraft.getInstance().gameRenderer.getMainCamera().getPosition());
    }
}

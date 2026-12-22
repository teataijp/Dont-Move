package com.dontmove.audio.voice;

import com.dontmove.DontMove;
import com.dontmove.api.VoiceService.Status;
import com.dontmove.audio.AudioModule;
import com.dontmove.audio.acoustic.Loudness;
import de.maxhenkel.voicechat.api.*;
import de.maxhenkel.voicechat.api.events.*;
import de.maxhenkel.voicechat.api.opus.OpusDecoder;
import net.neoforged.fml.loading.FMLEnvironment;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Hooks into Simple Voice Chat 2.6. On the station every microphone packet is measured, cancelled and re-sent by us as one
 * positioned packet per entitled listener. Cancelling the microphone event is what removes group, whisper, spectator and
 * default proximity delivery: the voice mod does all of those after this event.
 */
@ForgeVoicechatPlugin
public final class VoicePlugin implements VoicechatPlugin {
    private static final class Meter { OpusDecoder decoder; final Loudness loudness = new Loudness(); boolean broken; }

    private static volatile VoicechatServerApi server;
    private final Map<UUID, Meter> meters = new ConcurrentHashMap<>();

    /** Null until the voice server runs. */
    public static VoicechatServerApi api() { return server; }

    @Override public String getPluginId() { return DontMove.MODID; }

    @Override public void registerEvents(EventRegistration r) {
        r.registerEvent(VoicechatServerStartedEvent.class, e -> { server = e.getVoicechat(); VoiceRouter.statusSource = VoicePlugin::status; });
        r.registerEvent(VoicechatServerStoppedEvent.class, e -> { server = null; meters.values().forEach(VoicePlugin::close); meters.clear(); });
        r.registerEvent(PlayerDisconnectedEvent.class, e -> { Meter m = meters.remove(e.getPlayerUuid()); if (m != null) close(m); });
        // run after other plugins have seen the packet
        r.registerEvent(MicrophonePacketEvent.class, this::microphone, -100);
        r.registerEvent(CreateGroupEvent.class, e -> { if (ours(e.getConnection())) e.cancel(); });
        r.registerEvent(JoinGroupEvent.class, e -> { if (ours(e.getConnection())) e.cancel(); });
        if (FMLEnvironment.dist.isClient()) com.dontmove.audio.client.ClientVoice.register(r);
    }

    private static boolean ours(VoicechatConnection c) { return c != null && c.getPlayer() != null && AudioModule.VOICE.speaker(c.getPlayer().getUuid()) != null; }

    private static Status status(UUID id) {
        VoicechatServerApi api = server;
        if (api == null) return Status.UNKNOWN;
        VoicechatConnection c = api.getConnectionOf(id);
        if (c == null) return Status.UNKNOWN;
        return c.isInstalled() && c.isConnected() && !c.isDisabled() ? Status.CONNECTED : Status.DISCONNECTED;
    }

    /** Voice thread. Reads one immutable table entry; never touches game state. */
    private void microphone(MicrophonePacketEvent e) {
        VoicechatConnection from = e.getSenderConnection();
        if (from == null || from.getPlayer() == null) return;
        UUID id = from.getPlayer().getUuid();
        VoiceRouter.Speaker speaker = AudioModule.VOICE.speaker(id);
        if (speaker == null) return;
        e.cancel();
        byte[] opus = e.getPacket().getOpusEncodedData();
        measure(id, opus, e.getVoicechat());
        VoicechatServerApi api = e.getVoicechat();
        for (VoiceRouter.Leg l : speaker.legs()) {
            VoicechatConnection to = api.getConnectionOf(l.listener());
            if (to == null) continue;   // the voice mod itself drops packets for disabled or disconnected listeners
            api.sendLocationalSoundPacketTo(to, e.getPacket().locationalSoundPacketBuilder()
                    .position(api.createPosition(l.x(), l.y(), l.z())).distance(l.mix()).build());
        }
    }

    /** Decodes one frame only to measure it. The samples are dropped at once; only a loudness class leaves this method. */
    private void measure(UUID id, byte[] opus, VoicechatServerApi api) {
        Meter m = meters.computeIfAbsent(id, k -> new Meter());
        if (m.broken) return;
        try {
            if (opus == null || opus.length == 0) { m.loudness.end(); if (m.decoder != null) m.decoder.resetState(); return; }
            if (m.decoder == null || m.decoder.isClosed()) m.decoder = api.createDecoder();
            int c = m.loudness.frame(m.decoder.decode(opus));
            if (c >= 0) AudioModule.VOICE.report(id, c);
        } catch (RuntimeException | LinkageError ex) {
            m.broken = true;
            DontMove.LOG.warn("Cannot measure microphone loudness for {}; their voice will not attract the creature", id, ex);
        }
    }

    private static void close(Meter m) { m.broken = true; if (m.decoder != null && !m.decoder.isClosed()) m.decoder.close(); }
}

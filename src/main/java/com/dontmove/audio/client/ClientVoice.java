package com.dontmove.audio.client;

import com.dontmove.DontMove;
import com.dontmove.audio.acoustic.Mix;
import com.dontmove.audio.acoustic.VoiceDsp;
import de.maxhenkel.voicechat.api.events.*;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.*;

/** Playback half of the station voice. Each speaker has one audio thread in the voice mod, so each VoiceDsp has one user. */
public final class ClientVoice {
    private static final Map<UUID, VoiceDsp> DSP = new ConcurrentHashMap<>();
    /** Newest epoch seen per speaker. Older packets are silenced. */
    private static final Map<UUID, Integer> EPOCH = new ConcurrentHashMap<>();
    /** 0..1 after nearby gunfire. */
    static volatile float deafness;
    /** Loudest speech handed to the sound card since the last look, after distance and walls. */
    private static volatile float speech;
    private static final ExecutorService CLOSER = Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "dontmove-voice-cut"); t.setDaemon(true); return t; });

    private ClientVoice() {}

    /** Called from the voice chat plugin while it registers its events, on clients only. */
    public static void register(EventRegistration r) {
        r.registerEvent(ClientReceiveSoundEvent.LocationalSound.class, ClientVoice::receive);
        r.registerEvent(NameTagIconRenderEvent.class, e -> { if (AudioClient.station()) e.cancel(); });
        r.registerEvent(ClientVoicechatConnectionEvent.class, e -> { if (!e.isConnected()) reset(); });
    }

    /** Audio thread. The voice mod has decoded the packet and is about to queue it for playback. */
    private static void receive(ClientReceiveSoundEvent.LocationalSound e) {
        Mix m = Mix.decode(e.getDistance());
        short[] pcm = e.getRawAudio();
        if (m == null || pcm == null || pcm.length == 0) return;
        int newest = EPOCH.merge(e.getId(), m.epoch(), (old, n) -> Mix.fresh(n, old) ? n : old);
        if (newest != m.epoch()) { e.setRawAudio(new short[pcm.length]); return; }
        float deaf = deafness;
        DSP.computeIfAbsent(e.getId(), k -> new VoiceDsp()).process(pcm, m.gain() * (1 - 0.3f * deaf), Math.min(m.cutoff(), 18000 * (float) Math.pow(0.12, deaf)), m.wet(), m.decay());
        e.setRawAudio(pcm);
        long sum = 0; int n = 0;
        for (int i = 0; i < pcm.length; i += 6, n++) sum += pcm[i] * pcm[i];
        speech = Math.max(speech, (float) Math.sqrt(sum / (double) n) / 32768);
    }

    /** Level since the last call. A lost update between the threads costs one packet of 20 ms. */
    static float takeSpeech() { float v = speech; speech = 0; return v; }

    /** Silences everything already buffered from this speaker and refuses late packets of the old epoch. */
    static void cut(UUID speaker, int epoch) {
        EPOCH.put(speaker, epoch & 15);
        DSP.remove(speaker);
        CLOSER.execute(() -> close(speaker));
    }

    /**
     * The public API cannot stop a playing channel, so this uses the voice mod's own channel map. If a future version moves
     * it, the epoch check above still mutes every packet not yet handed to the sound card.
     */
    private static void close(UUID speaker) {
        try {
            var client = de.maxhenkel.voicechat.voice.client.ClientManager.getClient();
            if (client == null) return;
            var channel = client.getAudioChannels().get(speaker);
            if (channel == null) return;
            client.closeAudioChannel(speaker);
            channel.closeAndKill();
        } catch (RuntimeException | LinkageError ex) { DontMove.LOG.debug("Voice channel could not be closed early", ex); }
    }

    static void reset() { DSP.clear(); EPOCH.clear(); speech = 0; }
}

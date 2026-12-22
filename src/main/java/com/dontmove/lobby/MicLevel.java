package com.dontmove.lobby;

import de.maxhenkel.voicechat.api.ForgeVoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.events.ClientSoundEvent;
import de.maxhenkel.voicechat.api.events.EventRegistration;

/**
 * Loudness of the local microphone while it transmits, for the booth's meter. Only a single number is kept, no sound. The
 * class touches no game client types, so the plugin scan may load it on a dedicated server too.
 */
@ForgeVoicechatPlugin
public final class MicLevel implements VoicechatPlugin {
    private static volatile float level;
    private static volatile long at;

    @Override public String getPluginId() { return "dontmove_mic_level"; }
    @Override public void registerEvents(EventRegistration r) { r.registerEvent(ClientSoundEvent.class, e -> measure(e.getRawAudio())); }

    static void measure(short[] pcm) {
        if (pcm == null || pcm.length == 0) return;
        double sum = 0;
        for (short s : pcm) sum += (double) s * s;
        double db = 20 * Math.log10(Math.max(1, Math.sqrt(sum / pcm.length)) / 32768);
        level = (float) Math.max(0, Math.min(1, (db + 55) / 50)); // -55 dB silent, -5 dB full
        at = System.nanoTime();
    }
    /** 0..1, zero when nothing was sent for a quarter of a second. */
    public static float now() { return System.nanoTime() - at < 250_000_000L ? level : 0; }
}

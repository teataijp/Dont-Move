package com.dontmove.audio;

import com.dontmove.DontMove;
import com.google.gson.JsonParser;
import net.minecraft.sounds.SoundEvent;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** Reach of every sound in blocks, read from our own sounds.json so sending and attenuation always agree. */
public final class SoundRanges {
    private static final Map<String, SoundEvent> EVENTS = new HashMap<>();

    static {
        try (var in = SoundRanges.class.getResourceAsStream("/assets/dontmove/sounds.json")) {
            if (in != null) for (var e : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().entrySet()) {
                var o = e.getValue().getAsJsonObject().getAsJsonArray("sounds").get(0).getAsJsonObject();
                float range = o.has("attenuation_distance") ? o.get("attenuation_distance").getAsFloat() : 16;
                EVENTS.put(e.getKey(), SoundEvent.createFixedRangeEvent(DontMove.id(e.getKey()), range));
            }
        } catch (Exception ex) { DontMove.LOG.error("Cannot read sound ranges", ex); }
    }

    private SoundRanges() {}

    public static SoundEvent widen(SoundEvent s) {
        return s.getLocation().getNamespace().equals(DontMove.MODID) ? EVENTS.getOrDefault(s.getLocation().getPath(), s) : s;
    }

    public static int count() { return EVENTS.size(); }
    public static float range(String name) { SoundEvent e = EVENTS.get(name); return e == null ? 0 : e.getRange(1); }
}

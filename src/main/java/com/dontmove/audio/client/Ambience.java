package com.dontmove.audio.client;

import com.dontmove.audio.dynamic.Levels;
import com.dontmove.audio.dynamic.Stems;
import com.dontmove.core.Room;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;

/**
 * Steady room beds. Which ones play depends only on where the listener stands, how loud also on the listener's own tension,
 * so they never give anything away. The most important ones get the streams the score leaves over.
 */
final class Ambience {
    private static final int ROOMS = Room.values().length, DECK = ROOMS, SHUTTLE = ROOMS + 1, RETRY = 100;
    private static final Loop[] BEDS = new Loop[ROOMS + 2];
    private static final float[] WANT = new float[ROOMS + 2], RANK = new float[ROOMS + 2];
    private static final int[] REST = new int[ROOMS + 2];

    private Ambience() {}

    static void tick(Vec3 ear, float tension, double seconds, float duck) {
        boolean aboard = ear.z < -98, off = Cues.muted(SoundSource.AMBIENT);
        Room here = aboard ? null : Room.at(ear.x, ear.z);
        for (Room r : Room.values()) {
            double d = Math.hypot(ear.x - r.cx(), ear.z - r.cz()), reach = r == Room.ATRIUM ? 34 : 24;
            float v = here == null ? 0 : (float) Math.max(0, 1 - d / reach) * (r == here ? 1 : 0.3f);
            if (r == here) v = Math.max(v, 0.3f);
            set(r.ordinal(), off || v < 0.02f ? 0 : v * Levels.BED_ROOM, r == here ? 3 : v);
        }
        set(DECK, off || aboard ? 0 : Levels.BED_DECK, 2);
        set(SHUTTLE, off || !aboard ? 0 : Levels.BED_SHUTTLE, 4);
        int budget = Cues.budget(), left = Stems.beds(budget, Score.reserved());
        float hush = Stems.hush(tension);
        for (; ; left--) {
            int best = -1;
            for (int i = 0; i < BEDS.length; i++) if (WANT[i] > 0 && RANK[i] >= 0 && (best < 0 || RANK[i] > RANK[best])) best = i;
            if (best < 0 || left <= 0) break;
            RANK[best] = -1;   // chosen
        }
        for (int i = 0; i < BEDS.length; i++) {
            if (BEDS[i] != null && !BEDS[i].live()) BEDS[i] = null;
            if (REST[i] > 0) REST[i]--;
            if (WANT[i] <= 0 || RANK[i] >= 0) { if (BEDS[i] != null) BEDS[i].retire(); continue; }
            if (BEDS[i] == null) {
                if (REST[i] > 0 || Loop.count() >= budget) continue;
                Loop b = new Loop(name(i), SoundSource.AMBIENT, at(i), 0.05f, 0.05f);
                if (!Cues.exists(name(i)) || !b.start()) { REST[i] = RETRY; continue; }
                BEDS[i] = b;
            }
            BEDS[i].want(WANT[i] * (1 + Levels.BED_DRIFT * Stems.drift(i, seconds)) * (1 - Levels.BED_HOLD * hush));
            BEDS[i].tone = (1 - Levels.BED_TONE_DRIFT * (0.5f + 0.5f * Stems.drift(i + 20, seconds))) * (1 - 0.6f * hush);
            BEDS[i].trim = duck;
        }
    }

    private static void set(int i, float want, float rank) { WANT[i] = want; RANK[i] = Math.max(0, rank); }
    private static String name(int i) { return "ambient." + (i == DECK ? "deck" : i == SHUTTLE ? "shuttle" : Room.values()[i].name().toLowerCase(Locale.ROOT)); }
    private static Vec3 at(int i) { if (i >= ROOMS) return null; Room r = Room.values()[i]; return new Vec3(r.cx(), r == Room.ATRIUM ? 70 : 67, r.cz()); }

    /** Beds the sound engine is really playing, with their current level. */
    static String playing() {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < BEDS.length; i++) if (BEDS[i] != null && BEDS[i].live()) s.append(s.isEmpty() ? "" : " ").append(name(i)).append('=').append(Math.round(BEDS[i].level() * 100));
        return s.toString();
    }

    static void reset() { for (int i = 0; i < BEDS.length; i++) { if (BEDS[i] != null) BEDS[i].retire(); BEDS[i] = null; REST[i] = 0; } }
}

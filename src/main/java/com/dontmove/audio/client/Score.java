package com.dontmove.audio.client;

import com.dontmove.audio.dynamic.Levels;
import com.dontmove.audio.dynamic.Stems;
import com.dontmove.audio.mixin.ChannelAccessor;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.client.event.sound.PlayStreamingSourceEvent;

import java.util.concurrent.CompletableFuture;

/**
 * The score as synchronous layers. During a round the four fear layers always run, silent or not, so that a fade never has to
 * wait for a stream and they cannot drift apart; that leaves three streams for room beds. Clock and prowl join only when needed
 * and take a bed's place.
 */
final class Score {
    enum Mode { OFF, HOLLOW, ROUND }

    private static final String[] NAMES = {"score.hollow", "score.unease", "score.dread", "score.hunt", "score.clock", "score.prowl"};
    private static final int FEAR = 4, CLOCK = 4, PROWL = 5, HELD_FOR = 60, RETRY = 200, EARLY = 100;
    private static final Stem[] STEMS = new Stem[NAMES.length];
    private static final float[] LEVELS = new float[FEAR];
    private static final boolean[] WANT = new boolean[NAMES.length];
    private static final int[] REST = new int[NAMES.length];
    private static Mode mode = Mode.OFF;
    private static Grid grid;
    private static int since, reserved;

    private Score() {}

    private static final class Stem extends Loop {
        final Grid grid;
        final double[] from = {0};
        Stem(String name, Grid grid) { super(name, SoundSource.MUSIC, null, Levels.SCORE_UP, Levels.SCORE_DOWN); this.grid = grid; }
        @Override public CompletableFuture<AudioStream> getStream(SoundBufferLibrary files, Sound sound, boolean looping) { return grid.join(super.getStream(files, sound, looping), from); }
    }

    /** Sound thread. */
    static void onSource(PlayStreamingSourceEvent e) {
        if (e.getSound() instanceof Stem s) s.grid.arrived(((ChannelAccessor) e.getChannel()).dontmove$source(), s.from[0]);
    }

    /** hollow is the level of the only layer in HOLLOW mode; remaining is the time left in the round, 0 for none. */
    static void tick(Mode wanted, float hollow, float tension, boolean prowling, int remaining, double seconds, float duck) {
        if (Cues.muted(SoundSource.MUSIC)) wanted = Mode.OFF;
        if (wanted != mode) {
            // ghosts keep the hollow layer they have; a new round starts from a clean, common beginning
            for (int i = wanted == Mode.HOLLOW ? 1 : 0; i < STEMS.length; i++) drop(i);
            mode = wanted;
        }
        int budget = Cues.budget();
        boolean clock = remaining > 0 && remaining <= Levels.CLOCK_TICKS;
        reserved = 0;
        for (int i = 0; i < NAMES.length; i++) {
            WANT[i] = switch (i) {
                case 0 -> mode != Mode.OFF;
                case CLOCK -> mode == Mode.ROUND && remaining > 0 && remaining <= Levels.CLOCK_TICKS + EARLY && budget > FEAR + 1;
                case PROWL -> mode == Mode.ROUND && prowling;
                default -> mode == Mode.ROUND && (budget > 5 || i == 2);   // a poor device gets hollow and dread
            } && Cues.exists(NAMES[i]);
            if (WANT[i]) reserved++; else drop(i);
        }
        if (mode == Mode.OFF) return;
        run(budget);
        Stems.levels(tension, seconds, LEVELS);
        for (int i = 0; i < STEMS.length; i++) if (STEMS[i] != null) {
            float v = i == CLOCK ? clock ? Levels.CLOCK : 0 : i == PROWL ? Levels.PROWL : mode == Mode.HOLLOW ? hollow : prowling ? 0 : LEVELS[i];
            STEMS[i].want(i != CLOCK && clock ? v * Levels.UNDER_CLOCK : v);
            STEMS[i].trim = duck;
        }
    }

    /** Starts what is missing: together when nothing runs, otherwise each at the present position. Also recovers from a changed device. */
    private static void run(int budget) {
        int live = 0, missing = 0, fear = 0;
        for (int i = 0; i < STEMS.length; i++) {
            if (STEMS[i] != null && !STEMS[i].live()) STEMS[i] = null;
            if (REST[i] > 0) REST[i]--;
            if (STEMS[i] != null) live++; else if (WANT[i] && REST[i] == 0) { missing++; if (i < FEAR) fear++; }
        }
        Stem first = null;
        if (live > 0 && grid != null && !grid.running()) {   // still gathering; give up on stragglers after a while
            if (++since == HELD_FOR) { Grid g = grid; for (Stem s : STEMS) if (s != null) { SoundShaper.onSoundThread(s, c -> g.go()); break; } }
            return;
        }
        if (missing == 0) return;
        int free = budget - Loop.count();
        if (live == 0) {
            if (free < Math.max(1, fear)) return;
            grid = new Grid(); since = 0;
        }
        int started = 0;
        for (int i = 0; i < STEMS.length && free > 0; i++) {
            if (!WANT[i] || STEMS[i] != null || REST[i] > 0) continue;
            Stem s = new Stem(NAMES[i], grid);
            if (!s.start()) { REST[i] = RETRY; continue; }
            STEMS[i] = s; free--; started++;
            if (first == null) first = s;
        }
        if (live == 0 && first != null) { Grid g = grid; int n = started; SoundShaper.onSoundThread(first, c -> g.expect(n)); }
    }

    private static void drop(int i) { if (STEMS[i] != null) STEMS[i].retire(); STEMS[i] = null; }

    /** Streams the score uses or is about to use; room beds share the rest. */
    static int reserved() { return reserved; }

    static void reset() { for (int i = 0; i < STEMS.length; i++) { drop(i); REST[i] = 0; } mode = Mode.OFF; grid = null; reserved = 0; }

    static String playing() {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < STEMS.length; i++) if (STEMS[i] != null && STEMS[i].live()) s.append(s.isEmpty() ? "" : " ").append(NAMES[i].substring(6)).append('=').append(Math.round(STEMS[i].level() * 100));
        return s.append(grid != null && !grid.running() && !s.isEmpty() ? " (held)" : "").toString();
    }
}

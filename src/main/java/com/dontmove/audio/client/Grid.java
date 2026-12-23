package com.dontmove.audio.client;

import net.minecraft.Util;
import net.minecraft.client.sounds.AudioStream;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;

import javax.sound.sampled.AudioFormat;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.concurrent.CompletableFuture;

/**
 * The common clock of the score loops. The first ones are held back until all have arrived and then started by a single OpenAL
 * call, so they are sample-locked. A loop that joins later skips its stream to the present position. Everything runs on the
 * sound thread unless it says otherwise.
 */
final class Grid {
    static final double LENGTH = 32;
    /** Vanilla queues four seconds of a stream; the correction on arrival has to stay inside. */
    private static final double QUEUED = 3.5, MARGIN = 0.25;
    private static volatile long paused;
    private static long pauseFrom;

    private int[] held = new int[0];
    private int expected = Integer.MAX_VALUE;
    private volatile boolean running;
    private volatile long zero;

    /** Main thread, every tick: a paused game stops the sources, so it stops the clock too. */
    static void pause(boolean on) {
        if (on == (pauseFrom != 0)) return;
        if (on) pauseFrom = System.nanoTime(); else { paused += System.nanoTime() - pauseFrom; pauseFrom = 0; }
    }

    private static long now() { return System.nanoTime() - paused; }
    boolean running() { return running; }
    private double position() { return (now() - zero) / 1e9 % LENGTH; }

    /** Any thread. Fast-forwards a late loop; from[0] becomes the position its first sample belongs to. */
    CompletableFuture<AudioStream> join(CompletableFuture<AudioStream> opening, double[] from) {
        return !running ? opening : opening.thenApplyAsync(s -> {
            AudioFormat f = s.getFormat();
            int frame = f.getChannels() * f.getSampleSizeInBits() / 8;
            long need = (long) (Math.max(0, position() - MARGIN) * f.getSampleRate()) * frame, got = 0;
            try { while (got < need) { ByteBuffer b = s.read((int) Math.min(1 << 16, need - got)); if (!b.hasRemaining()) break; got += b.remaining(); } }
            catch (IOException e) { return s; }
            from[0] = got / (double) frame / f.getSampleRate();
            return s;
        }, Util.nonCriticalIoPool());
    }

    /** A source has just begun to play. */
    void arrived(int source, double from) {
        AL10.alGetError();
        if (running) {
            double late = position() - from; if (late < -LENGTH / 2) late += LENGTH;
            if (late > 0 && late < QUEUED) AL10.alSourcef(source, AL11.AL_SEC_OFFSET, (float) late);
        } else {
            AL10.alSourceRewind(source);   // initial, not stopped: the engine keeps the channel
            held = java.util.Arrays.copyOf(held, held.length + 1); held[held.length - 1] = source;
            if (held.length >= expected) go();
        }
        AL10.alGetError();
    }

    void expect(int n) { expected = n; if (!running && held.length >= n) go(); }

    /** Starts whatever has arrived. */
    void go() {
        if (running || held.length == 0) return;
        AL10.alGetError(); AL10.alSourcePlayv(held); AL10.alGetError();
        zero = now(); running = true;
    }
}

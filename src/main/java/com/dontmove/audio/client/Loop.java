package com.dontmove.audio.client;

import com.dontmove.api.Sfx;
import com.dontmove.client.render.VisualConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/** A streamed loop with a level that glides. Counts itself, because the sound engine has very few streaming channels. */
class Loop extends AbstractTickableSoundInstance {
    /** Never exactly zero, so nothing along the way treats the source as unused. */
    private static final float SILENT = 0.0004f;
    /** Everything started and not yet ended, fading ones included. */
    private static final Set<Loop> ALL = new HashSet<>();

    float target;
    /** Ducking, at once; brightness 0..1 for {@link SoundShaper}. */
    float trim = 1, tone = 1;
    private final float up, down;
    private float level;
    private boolean retired;

    /** at null means in the listener's head. */
    Loop(String name, SoundSource source, Vec3 at, float up, float down) {
        super(Sfx.event(name), source, RandomSource.create());
        this.up = up; this.down = down;
        looping = true; delay = 0; volume = SILENT; attenuation = Attenuation.NONE;
        if (at == null) relative = true; else { x = at.x; y = at.y; z = at.z; }
    }

    @Override public boolean canStartSilent() { return true; }
    @Override public void tick() {
        if (!AudioClient.station()) retire();
        level += (target - level) * (target > level ? up : down);
        volume = Math.max(SILENT, level * trim * VisualConfig.get().atmosphere);
        if (retired && level < 0.004f) stop();
    }

    float level() { return level; }
    void want(float v) { target = v; retired = false; }
    /** Fades out and gives its channel back. */
    void retire() { target = 0; retired = true; }
    boolean live() { return !isStopped() && Minecraft.getInstance().getSoundManager().isActive(this); }

    /** False when the engine refused it. */
    boolean start() {
        Minecraft.getInstance().getSoundManager().play(this);
        if (!live()) return false;
        ALL.add(this);
        return true;
    }

    static int count() { ALL.removeIf(l -> !l.live()); return ALL.size(); }
}

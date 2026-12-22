package com.dontmove.audio;

import com.dontmove.audio.acoustic.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The acoustic model of one live level. Arches are measured from the blocks once they are loaded and again every round. */
public final class StationAcoustics {
    private final Level level;
    private final LevelMedium medium;
    private Acoustics model;
    private int round = Integer.MIN_VALUE, retry;
    private boolean measured;

    public StationAcoustics(Level level) { this.level = level; this.medium = new LevelMedium(level); }

    public Level level() { return level; }

    /** Once per tick, before queries. */
    public void tick(int roundId) {
        medium.refresh();
        if (model != null && round == roundId && (measured || --retry > 0)) return;
        round = roundId; retry = 100;
        measured = medium.loaded(43, 0) && medium.loaded(-43, 0) && medium.loaded(0, 43) && medium.loaded(0, -43)
                && medium.loaded(31, 31) && medium.loaded(-31, 31) && medium.loaded(31, -31) && medium.loaded(-31, -31);
        model = new Acoustics(medium);
    }

    public Route route(Vec3 s, Vec3 l, boolean sDuct, boolean lDuct) { return model == null ? null : model.route(point(s), point(l), sDuct, lDuct); }

    public static Point point(Vec3 v) { return new Point(v.x, v.y, v.z); }

    /** For fixtures: the measured arches, prefixed by whether the blocks were loaded when they were measured. */
    public String describe() { return (measured ? "measured " : "defaults ") + model.describe(); }
}

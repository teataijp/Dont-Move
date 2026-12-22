package com.dontmove.audio;

import com.dontmove.audio.acoustic.*;
import com.dontmove.core.Layout;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The acoustic model of one live level: the blocks as they are, and the doorways of the map in play. */
public final class StationAcoustics {
    private final Level level;
    private final LevelMedium medium;
    private Acoustics model;
    private Layout layout;

    public StationAcoustics(Level level) { this.level = level; this.medium = new LevelMedium(level); }

    public Level level() { return level; }

    /** Once per tick, before queries. */
    public void tick(int roundId) {
        medium.refresh();
        if (model == null || layout != Layout.now()) model = new Acoustics(medium, layout = Layout.now());
    }

    public Route route(Vec3 s, Vec3 l, boolean sDuct, boolean lDuct) { return model == null ? null : model.route(point(s), point(l), sDuct, lDuct); }

    public static Point point(Vec3 v) { return new Point(v.x, v.y, v.z); }

    /** For fixtures: every opening. */
    public String describe() { return model.describe().toString(); }
}

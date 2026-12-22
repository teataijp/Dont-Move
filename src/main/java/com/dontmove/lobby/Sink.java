package com.dontmove.lobby;

import org.joml.Matrix4f;

import java.util.function.Consumer;

/**
 * Receives what a machine looks like this frame. The client renders it; the dev dump records it for offline previews, so both
 * always show the same thing. Matrices map model or panel space to blocks relative to the machine's block corner.
 */
public interface Sink {
    /** A JSON model from models/lobby/, in model units of 1/16 already scaled to blocks. */
    void model(String id, Matrix4f m, boolean bright);
    /** Panel space: x right, y down in pixels as seen by the viewer. */
    void panel(Matrix4f m, Consumer<Panel> draw);
    /** Additive light sheet: consecutive xyz quads. */
    void glow(Matrix4f m, float[] quads, int argb);
    /** Text that always faces the viewer. */
    void label(String text, float x, float y, float z, float scale, int argb);
    /** A posed player, drawn from entity data with their own skin. */
    void figure(Figure f, Matrix4f m);
}

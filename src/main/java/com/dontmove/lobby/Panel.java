package com.dontmove.lobby;

/** A flat screen in the world, in pixels from its top left corner. Drawing order is painter's order. Implemented on the client. */
public interface Panel {
    int INK = 0xFFF6EFE0, DIM = 0xFF9C9482, CYAN = 0xFF5FE8F0, BRASS = 0xFFE9B95C, RED = 0xFFFF5B6B, GREEN = 0xFF62F09A, NIGHT = 0xFF0B1420, SLATE = 0xFF16283A;

    void rect(float x, float y, float w, float h, int argb);
    void text(String s, float x, float y, float scale, int argb);
    float width(String s);

    default void centered(String s, float cx, float y, float scale, int argb) { text(s, cx - width(s) * scale / 2, y, scale, argb); }
    default void right(String s, float rx, float y, float scale, int argb) { text(s, rx - width(s) * scale, y, scale, argb); }
    /** Text squeezed to fit a maximum width. */
    default void fit(String s, float x, float y, float scale, float max, int argb) { text(s, x, y, Math.min(scale, max / Math.max(1, width(s))), argb); }
    default void frame(float w, float h, String title, int accent) {
        rect(0, 0, w, h, NIGHT); rect(0, 0, w, 13, SLATE); rect(0, 13, w, 1, accent); text(title, 4, 3, 1, accent);
    }
    /** Pixel arrow; dir 0 up, 1 right, 2 down, 3 left. */
    default void arrow(float cx, float cy, float s, int dir, int argb) {
        float u = s / 8;
        for (int i = 0; i < 4; i++) block(cx, cy, dir, -(i + 1) * u, (-4 + i) * u, 2 * (i + 1) * u, u, argb);
        block(cx, cy, dir, -1.5f * u, 0, 3 * u, 4 * u, argb);
    }
    private void block(float cx, float cy, int dir, float x, float y, float w, float h, int argb) {
        switch (dir & 3) {
            case 0 -> rect(cx + x, cy + y, w, h, argb);
            case 1 -> rect(cx - y - h, cy + x, h, w, argb);
            case 2 -> rect(cx - x - w, cy - y - h, w, h, argb);
            default -> rect(cx + y, cy - x - w, h, w, argb);
        }
    }
}

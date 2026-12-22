package com.dontmove.lobby.sim;

import com.dontmove.lobby.Panel;

/**
 * An arcade cabinet program. Runs on the server; the client holds a copy fed by write/read, ticks it to stay smooth and draws it.
 * State is ints only, so it can be sent, checked and previewed trivially. Screen is 96 x 72 pixels.
 */
public abstract class Game {
    public static final int W = 96, H = 72;
    public int score, t;
    public boolean over;
    protected final java.util.Random random;
    /** Sound to play since last asked, or null. */
    private String cue;

    protected Game(long seed) { random = new java.util.Random(seed); }

    public abstract String title();
    public abstract void tick();
    /** Direction pressed: 0 up, 1 right, 2 down, 3 left. lag is how many ticks ago the player saw what they answered. */
    public abstract void key(int dir, int lag);
    public abstract int[] save();
    public abstract void load(int[] s);
    /** Client side guess between updates. */
    public abstract void glide();
    public abstract void draw(Panel g, float pt);

    protected void cue(String s) { cue = s; }
    public String takeCue() { String c = cue; cue = null; return c; }

    public static Game create(int kind, long seed) { return switch (kind) { case 0 -> new Rhythm(seed); case 1 -> new Memory(seed); default -> new Debris(seed); }; }
    public static final String[] TITLES = {"PULSE STEP", "SIGNAL ECHO", "DEBRIS RUN"};
    static final int[] LANE = {0xFF5FE8F0, 0xFFFF6FA8, 0xFFE9B95C, 0xFF62F09A};

    /** Arrows climb to the line; press the direction as they cross it. */
    static final class Rhythm extends Game {
        static final int NOTES = 56, LEAD = 34;
        final int[] at = new int[NOTES], dir = new int[NOTES], state = new int[NOTES];
        int combo, health = 20, flash, grade;

        Rhythm(long seed) {
            super(seed);
            double when = 50;
            for (int i = 0; i < NOTES; i++) { at[i] = (int) Math.round(when); dir[i] = random.nextInt(4); when += Math.max(6.5, 15 - i * .16) * (i % 8 == 7 ? 1.5 : 1); }
        }
        @Override public String title() { return TITLES[0]; }
        @Override public void tick() {
            t++;
            if (flash > 0) flash--;
            for (int i = 0; i < NOTES; i++) if (state[i] == 0 && t - at[i] > 6 + 6) miss(i); // 6 tick window plus the largest accepted lag
            if (health <= 0 || t > at[NOTES - 1] + 30) over = true;
        }
        private void miss(int i) { if (i >= 0) state[i] = 2; combo = 0; health -= 2; grade = 0; flash = 10; cue("lobby.arcade_miss"); }
        @Override public void key(int d, int lag) {
            if (over) return;
            int now = t - Math.max(0, Math.min(6, lag)), best = -1;
            for (int i = 0; i < NOTES; i++) if (state[i] == 0 && dir[i] == d && Math.abs(at[i] - now) <= 6 && (best < 0 || Math.abs(at[i] - now) < Math.abs(at[best] - now))) best = i;
            if (best < 0) { miss(-1); return; }
            int off = Math.abs(at[best] - now);
            state[best] = 1; combo++; grade = off <= 2 ? 3 : off <= 4 ? 2 : 1; flash = 10;
            score += grade * 50 + Math.min(combo, 20) * 5; health = Math.min(20, health + 1);
            cue("lobby.arcade_hit");
        }
        @Override public int[] save() {
            // Only the notes that can be on screen are sent.
            java.util.ArrayList<Integer> l = new java.util.ArrayList<>(java.util.List.of(t, score, combo, health, flash, grade, over ? 1 : 0));
            for (int i = 0; i < NOTES; i++) if (state[i] == 0 && at[i] - t < LEAD + 12) { l.add(at[i]); l.add(dir[i]); }
            return l.stream().mapToInt(Integer::intValue).toArray();
        }
        private int[] seen = {};
        @Override public void load(int[] s) {
            if (s.length < 7) return;
            if (Math.abs(s[0] - t) > 2) t = s[0];
            score = s[1]; combo = s[2]; health = s[3]; flash = s[4]; grade = s[5]; over = s[6] != 0;
            seen = java.util.Arrays.copyOfRange(s, 7, s.length);
        }
        @Override public void glide() { t++; if (flash > 0) flash--; }
        @Override public void draw(Panel g, float pt) {
            for (int d = 0; d < 4; d++) { g.rect(14 + d * 17, 0, 16, H, 0xFF101E30); g.arrow(22 + d * 17, 15, 11, d, 0xFF3A5068); }
            for (int i = 0; i + 1 < seen.length; i += 2) {
                float y = 15 + (seen[i] - t - pt) * (H - 15) / (float) LEAD;
                if (y > -4 && y < H - 2) g.arrow(22 + seen[i + 1] * 17, y, 12, seen[i + 1], LANE[seen[i + 1] & 3]);
            }
            g.rect(4, 4, 4, H - 8, 0xFF22384E); float h = (H - 8) * Math.max(0, health) / 20f; g.rect(4, H - 4 - h, 4, h, health > 6 ? Panel.GREEN : Panel.RED);
            if (flash > 0) g.centered(new String[]{"MISS", "OK", "GOOD", "PERFECT"}[grade & 3], 48, 34, 1, new int[]{Panel.RED, Panel.DIM, Panel.GREEN, Panel.CYAN}[grade & 3]);
            if (combo > 2) g.right("x" + combo, 95, 60, .7f, Panel.BRASS);
        }
    }

    /** Watch the lamps, then repeat them. One step longer each time. */
    static final class Memory extends Game {
        final java.util.ArrayList<Integer> seq = new java.util.ArrayList<>();
        int phase, step, lit = -1, clock; // phase 0 show, 1 answer, 2 pause
        Memory(long seed) { super(seed); phase = 2; clock = 30; }
        @Override public String title() { return TITLES[1]; }
        private int pace() { return Math.max(7, 14 - seq.size() / 2); }
        @Override public void tick() {
            t++; clock--;
            switch (phase) {
                case 0 -> {
                    if (clock > 0) { if (clock == 3) lit = -1; return; }
                    if (step >= seq.size()) { phase = 1; step = 0; lit = -1; clock = 100; return; }
                    lit = seq.get(step++); clock = pace(); cue("lobby.arcade_tone" + lit);
                }
                case 1 -> { if (clock < 94) lit = -1; if (clock <= 0) end(); }
                default -> { lit = -1; if (clock <= 0) { seq.add(random.nextInt(4)); phase = 0; step = 0; } }
            }
        }
        private void end() { over = true; lit = -1; cue("lobby.arcade_miss"); }
        @Override public void key(int d, int lag) {
            if (over || phase != 1) return;
            if (seq.get(step) != d) { end(); return; }
            lit = d; clock = 100; step++; score += 10; cue("lobby.arcade_tone" + d);
            if (step == seq.size()) { score += 10 * seq.size(); phase = 2; clock = 22; }
        }
        @Override public int[] save() { return new int[]{t, score, over ? 1 : 0, phase, lit, step, seq.size(), clock}; }
        int size;
        @Override public void load(int[] s) { if (s.length < 8) return; t = s[0]; score = s[1]; over = s[2] != 0; phase = s[3]; lit = s[4]; step = s[5]; size = s[6]; clock = s[7]; }
        @Override public void glide() { t++; clock--; }
        @Override public void draw(Panel g, float pt) {
            int[][] at = {{48, 20}, {68, 36}, {48, 52}, {28, 36}};
            for (int d = 0; d < 4; d++) {
                boolean on = lit == d;
                g.rect(at[d][0] - 9, at[d][1] - 8, 18, 16, on ? LANE[d] : 0xFF16283A);
                g.arrow(at[d][0], at[d][1], 11, d, on ? Panel.NIGHT : (LANE[d] & 0xFFFFFF) | 0x90000000);
            }
            g.text(phase == 1 ? "REPEAT" : "WATCH", 3, 3, .75f, phase == 1 ? Panel.GREEN : Panel.BRASS);
            g.right("LVL " + size, 93, 3, .75f, Panel.DIM);
            if (phase == 1) { g.rect(3, 66, 90, 2, 0xFF22384E); g.rect(3, 66, 90 * Math.max(0, clock) / 100f, 2, Panel.CYAN); }
        }
    }

    /** Steer a shuttle through falling wreckage. */
    static final class Debris extends Game {
        static final int COLS = 7, ROWS = 24, MAX = 14;
        int col = 3;
        final int[] rc = new int[MAX], ry = new int[MAX]; // ry in 1/8 rows, negative = unused
        double spawn;
        Debris(long seed) { super(seed); java.util.Arrays.fill(ry, -1); }
        @Override public String title() { return TITLES[2]; }
        private int speed() { return Math.min(9, 3 + t / 220); }
        @Override public void tick() {
            t++;
            if (t < 20) return;
            for (int i = 0; i < MAX; i++) {
                if (ry[i] < 0) continue;
                ry[i] += speed();
                if (rc[i] == col && ry[i] / 8 >= ROWS - 4 && ry[i] / 8 <= ROWS - 2) { over = true; cue("lobby.arcade_miss"); return; }
                if (ry[i] / 8 >= ROWS) { ry[i] = -1; score += 10; }
            }
            spawn += Math.min(.24, .075 + t / 9000.0);
            if (spawn >= 1) for (int i = 0; i < MAX; i++) if (ry[i] < 0) { spawn--; rc[i] = random.nextInt(3) == 0 ? col : random.nextInt(COLS); ry[i] = 0; break; }
        }
        @Override public void key(int d, int lag) {
            if (over) return;
            if (d == 1 && col < COLS - 1) { col++; cue("lobby.arcade_move"); }
            if (d == 3 && col > 0) { col--; cue("lobby.arcade_move"); }
        }
        @Override public int[] save() {
            int[] s = new int[4 + MAX * 2]; s[0] = t; s[1] = score; s[2] = over ? 1 : 0; s[3] = col;
            for (int i = 0; i < MAX; i++) { s[4 + i * 2] = rc[i]; s[5 + i * 2] = ry[i]; }
            return s;
        }
        @Override public void load(int[] s) {
            if (s.length < 4 + MAX * 2) return;
            t = s[0]; score = s[1]; over = s[2] != 0; col = s[3];
            for (int i = 0; i < MAX; i++) { rc[i] = s[4 + i * 2]; ry[i] = s[5 + i * 2]; }
        }
        @Override public void glide() { t++; if (!over && t >= 20) for (int i = 0; i < MAX; i++) if (ry[i] >= 0) ry[i] += speed(); }
        @Override public void draw(Panel g, float pt) {
            for (int i = 0; i < 22; i++) g.rect((i * 37 + 11) % W, ((i * 53 + 7) % H + t * (1 + i % 3) * .5f) % H, 1, 1, i % 4 == 0 ? 0xFF7FA6C0 : 0xFF33485C);
            for (int i = 0; i < MAX; i++) if (ry[i] >= 0) {
                float x = 6 + rc[i] * 12, y = (ry[i] + (over ? 0 : pt * speed())) / 8f * 3;
                g.rect(x + 1, y - 4, 8, 7, 0xFF8E7F72); g.rect(x, y - 2, 10, 4, 0xFF8E7F72); g.rect(x + 2, y - 3, 3, 3, 0xFFB7A794);
            }
            float x = 6 + col * 12;
            g.rect(x + 4, 60, 2, 3, Panel.INK); g.rect(x + 2, 63, 6, 4, Panel.INK); g.rect(x, 66, 10, 2, Panel.CYAN); g.rect(x + 4, 63, 2, 2, Panel.CYAN);
            if (!over) g.rect(x + 3, 68, 4, 2 + t % 2, Panel.BRASS);
        }
    }
}

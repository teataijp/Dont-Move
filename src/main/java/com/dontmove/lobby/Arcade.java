package com.dontmove.lobby;

import com.dontmove.lobby.sim.Game;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;

/** One cabinet. The game runs on the server; everyone nearby watches the same screen. */
public final class Arcade extends Machine {
    private Game game;
    private final Scores scores = new Scores();
    private int over, clock;
    private boolean record, playing;

    Arcade(MachineEntity be) { super(be); game = Game.create(variant, 0); }
    @Override protected double reach() { return 3; }

    @Override public Component prompt(Player p, ItemStack held, HitResult hit) { return user == null ? text("arcade_play", Game.TITLES[variant]) : null; }
    @Override public boolean interact(ServerPlayer p, ItemStack held, HitResult hit) {
        if (user != null || p.distanceToSqr(centre()) > 9 || !seat(p)) return false;
        start();
        return true;
    }
    private void start() { game = Game.create(variant, be.getLevel().getRandom().nextLong()); playing = true; record = false; over = 0; sound("lobby.arcade_start", .6f, 1); changed(); }

    @Override public void act(ServerPlayer p, int code, int arg) {
        if (!uses(p) || code < KEY || code > KEY + 3) return;
        if (!playing) { if (over > 20 && code == KEY) start(); return; }
        // What the player answered was on screen one trip ago; the allowance is measured here and capped.
        game.key(code - KEY, Math.min(6, p.connection.latency() / 50));
        cue(); changed();
    }
    private void cue() { String c = game.takeCue(); if (c != null) sound(c, .5f, 1); }

    @Override public void tick(ServerLevel l) {
        if (!playing) { over++; return; }
        game.tick(); cue();
        if (++clock % 2 == 0) changed();
        if (game.over) {
            playing = false; over = 0;
            if (user != null && l.getPlayerByUUID(user) instanceof Player p) record = scores.best(p.getScoreboardName(), game.score, "");
            sound(record ? "lobby.strike" : "lobby.arcade_over", .6f, 1);
            keep();
        }
    }
    @Override public void release() { super.release(); if (playing) { playing = false; over = 0; changed(); } }
    public Game game() { return game; }
    public boolean playing() { return playing; }
    public int best() { return scores.highest(); }

    @Override protected void save(CompoundTag t) { scores.save(t); }
    @Override protected void load(CompoundTag t) { scores.load(t); }
    @Override protected void write(FriendlyByteBuf b) { b.writeBoolean(playing); b.writeBoolean(record); b.writeVarInt(game.score); b.writeVarIntArray(playing ? game.save() : new int[0]); scores.write(b); }
    @Override protected void read(FriendlyByteBuf b) {
        boolean was = playing;
        playing = b.readBoolean(); record = b.readBoolean();
        if (playing && !was) game = Game.create(variant, 0);
        int score = b.readVarInt(); int[] s = b.readVarIntArray(256);
        if (playing) game.load(s);
        game.score = score; scores.read(b);
    }
    @Override public void clientTick() { clock++; if (playing) game.glide(); }

    @Override public void draw(Sink s, View v) {
        // the screen leans back a little inside its bezel
        org.joml.Matrix4f m = local().translate(0, 1.0f, -.2f).rotateX(.21f);
        s.panel(face(m, 0, .62f, -.012f, .73f, Game.W), g -> {
            g.rect(0, 0, Game.W, Game.H, 0xFF07101A);
            if (playing) { game.draw(g, v.pt()); if (variant != 1) g.right("" + game.score, 95, variant == 0 ? 50 : 2, .8f, Panel.INK); return; }
            boolean blink = clock / 10 % 2 == 0;
            g.centered(Game.TITLES[variant], 48, 5, 1.1f, ACCENT[variant]);
            if (user != null) { g.centered(record ? "NEW RECORD" : "GAME OVER", 48, 18, 1, record && blink ? Panel.BRASS : Panel.RED); g.centered("" + game.score, 48, 28, 1.6f, Panel.INK); if (blink) g.centered("UP TO RETRY", 48, 62, .75f, Panel.CYAN); }
            else { scores.draw(g, 8, 18, 80, 8, .8f, true); if (blink) g.centered("STEP UP AND PLAY", 48, 62, .75f, Panel.CYAN); }
            if (user != null && !scores.top.isEmpty()) g.centered("BEST " + scores.top.get(0).name() + " " + scores.highest(), 48, 48, .65f, Panel.DIM);
        });
        s.panel(face(local(), 0, 1.93f, -.405f, .86f, 96), g -> { g.rect(0, 0, 96, 22, 0xFF120E1E); g.centered(Game.TITLES[variant], 48, 6, Math.min(1.35f, 80 / g.width(Game.TITLES[variant])), ACCENT[variant]); });
    }
    private static final int[] ACCENT = {0xFFFF6FA8, 0xFF62F09A, 0xFFFFB25C};
}

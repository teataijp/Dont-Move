package com.dontmove.lobby;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;

/** Basketball scoreboard and net. The ball itself runs the rim physics and reports legal passes. */
public final class Hoop extends Machine {
    private final Map<String, Integer> tally = new HashMap<>();
    private final Scores scores = new Scores();
    int total, streak, swish, distance;
    private String last = "";
    private int quiet;

    Hoop(MachineEntity be) { super(be); }

    void score(LobbyBall b) {
        String name = b.thrower() != null && b.level().getPlayerByUUID(b.thrower()) instanceof Player p ? p.getScoreboardName() : "Someone";
        total++; streak = name.equals(last) ? streak + 1 : 1; last = name; swish = 24; quiet = 0;
        distance = b.thrower() == null ? 0 : (int) Math.round(Math.hypot(b.thrownFrom().x - Shuttle.RIM.x, b.thrownFrom().z - Shuttle.RIM.z));
        scores.put(name, tally.merge(name, 1, Integer::sum), "");
        sound("lobby.net", 1, 1); sound("lobby.score", .7f, 1 + Math.min(5, streak - 1) * .08f);
        changed();
    }

    public int total() { return total; }
    @Override public void tick(ServerLevel l) { if (++quiet == 1200 && streak > 0) { streak = 0; changed(); } }
    @Override public void clientTick() { if (swish > 0) swish--; }
    @Override public void close() { super.close(); tally.clear(); scores.top.clear(); total = streak = 0; last = ""; changed(); }
    @Override protected void write(FriendlyByteBuf b) { b.writeVarInt(total); b.writeVarInt(streak); b.writeVarInt(distance); b.writeByte(swish); swish = 0; b.writeUtf(last, 32); scores.write(b); }
    @Override protected void read(FriendlyByteBuf b) { total = b.readVarInt(); streak = b.readVarInt(); distance = b.readVarInt(); swish = Math.max(swish, b.readByte()); last = b.readUtf(32); scores.read(b); }

    @Override public void draw(Sink s, View v) {
        float t = swish > 0 ? (float) Math.sin((swish - v.pt()) * .8) * swish / 24f : 0;
        s.model("hoop_net", local().translate(-.5f, 0, -.5f).translate(.5f, .15f, .2f).scale(1 + t * .12f, 1 + Math.abs(t) * .25f, 1 + t * .12f).translate(-.5f, 0, -.2f), false);
        s.panel(face(wall(5, 94.6, -141, Direction.SOUTH), 0, 0, -.03f, 4, 128), g -> {
            g.frame(128, 74, "HOOPS", Panel.BRASS); g.right(streak > 1 ? "STREAK x" + streak : "", 124, 3, 1, Panel.GREEN);
            g.text(String.format("%02d", total), 8, 22, 4, Panel.CYAN);
            g.fit(total == 0 ? "SHOOT!" : swish > 0 && swish % 6 < 3 ? "SCORE!" : distance > 0 ? "FROM " + distance + " BLOCKS" : "", 6, 60, 1, 52, Panel.DIM);
            scores.draw(g, 64, 20, 58, 10, 1, true);
        });
    }
}

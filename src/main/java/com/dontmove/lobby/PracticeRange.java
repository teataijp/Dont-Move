package com.dontmove.lobby;

import com.dontmove.api.Sfx;
import com.dontmove.lobby.sim.RangeSim;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Pop-up targets on rails and the accuracy board. A session is one full practice gun. */
public final class PracticeRange extends Machine {
    private final RangeSim sim = new RangeSim(41);
    private final Map<UUID, RangeSim.Score> running = new HashMap<>();
    private final Scores scores = new Scores();
    private String last = "", lastLine = "";
    private int people;
    private final int[] flip = new int[RangeSim.N];

    PracticeRange(MachineEntity be) { super(be); java.util.Arrays.fill(flip, 100); }

    /** A practice shot by someone holding a gun with charges. Harmless to people; stops at the first wall. */
    void fire(ServerPlayer p, ItemStack gun) {
        ServerLevel l = (ServerLevel) p.level();
        int left = LobbyItem.charges(gun);
        if (left <= 0) { Sfx.play(l, p.position(), "lobby.gun_empty", .6f, 1); return; }
        gun.set(LobbyContent.CHARGES.get(), left - 1);
        if (left == LobbyItem.SHOTS) running.put(p.getUUID(), new RangeSim.Score());
        Vec3 eye = p.getEyePosition(), dir = p.getLookAngle(), end = eye.add(dir.scale(48));
        Vec3 stop = l.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation();
        RangeSim.Score s = running.computeIfAbsent(p.getUUID(), k -> new RangeSim.Score());
        s.shots++;
        Vec3 o = Shuttle.RANGE_ORIGIN;
        int r = sim.fire(eye.x - o.x, eye.y - o.y, o.z - eye.z, dir.x, dir.y, -dir.z, stop.distanceTo(eye), p.connection.latency() / 50);
        Sfx.play(l, eye, "lobby.gun_fire", .8f, 1);
        Vec3 hand = eye.add(dir.scale(.7)).add(0, -.18, 0);
        l.sendParticles(ParticleTypes.ELECTRIC_SPARK, hand.x, hand.y, hand.z, 3, .02, .02, .02, .02);
        if (r >= 0) { s.hits++; s.reaction += r; sound("lobby.target_hit", 1, 1); }
        else l.sendParticles(ParticleTypes.ELECTRIC_SPARK, stop.x, stop.y, stop.z, 4, .03, .03, .03, .05);
        last = p.getScoreboardName(); lastLine = s.hits + "/" + s.shots + "  " + s.accuracy() + "%  " + (s.hits == 0 ? "-" : s.millis() + "ms");
        if (left == 1) {
            running.remove(p.getUUID());
            if (scores.best(last, s.rating(), s.hits + "/" + s.shots + " " + s.millis() + "ms")) sound("lobby.strike", .7f, 1);
            be.setChanged();
        }
        changed();
    }

    public RangeSim sim() { return sim; }
    public RangeSim.Score session(UUID id) { return running.get(id); }
    public boolean onBoard(String name) { return scores.top.stream().anyMatch(e -> e.name().equals(name)); }

    @Override public void tick(ServerLevel l) {
        if (sim.tick % 20 == 0) { people = 0; for (Lobby.Body b : Lobby.bodies()) if (b.inside && b.pos.x > 11 && b.pos.y < 95) people++; }
        if (sim.step() && people > 0 || sim.tick % 40 == 0) changed();
    }
    @Override public void close() { super.close(); running.clear(); last = lastLine = ""; changed(); }
    @Override protected void save(CompoundTag t) { scores.save(t); }
    @Override protected void load(CompoundTag t) { scores.load(t); }
    @Override protected void write(FriendlyByteBuf b) { b.writeVarInt(sim.tick); for (boolean u : sim.up) b.writeBoolean(u); b.writeUtf(last, 32); b.writeUtf(lastLine, 32); scores.write(b); }
    @Override protected void read(FriendlyByteBuf b) {
        int t = b.readVarInt(); if (Math.abs(t - sim.tick) > 3) sim.tick = t;
        for (int i = 0; i < RangeSim.N; i++) { boolean u = b.readBoolean(); if (u != sim.up[i]) flip[i] = 0; sim.up[i] = u; }
        last = b.readUtf(32); lastLine = b.readUtf(32); scores.read(b);
    }
    @Override public void clientTick() { sim.tick++; for (int i = 0; i < flip.length; i++) flip[i]++; }

    @Override public void draw(Sink s, View v) {
        Vec3 o = Shuttle.RANGE_ORIGIN;
        for (int i = 0; i < RangeSim.N; i++) {
            float k = Math.min(1, (flip[i] + v.pt()) / 4f), down = (sim.up[i] ? 1 - k : k) * 1.5f;
            double x = RangeSim.x(i, sim.tick + v.pt());
            s.model("target", world(o.x + x, o.y + RangeSim.HEIGHT[i] - .5, o.z - RangeSim.DIST[i]).rotateX(-down).translate(-.5f, 0, -.5f), sim.up[i]);
            for (int j = 0; j < 5; j++) s.model("target_rail", world(o.x - 2.5 + j, o.y + RangeSim.HEIGHT[i] - .6, o.z - RangeSim.DIST[i] - .5), false);
        }
        s.panel(face(local(), 0, .98f, -.53f, 4.8f, 154), g -> {
            g.frame(154, 31, "STEADY HAND", Panel.BRASS);
            g.fit(last.isEmpty() ? "TAKE A GUN FROM THE RACK" : last + "  " + lastLine, 70, 3, 1, 80, Panel.CYAN);
            for (int i = 0; i < Math.min(4, scores.top.size()); i++) { float x = 4 + i % 2 * 76, y = 17 + i / 2 * 7; g.fit((i + 1) + " " + scores.top.get(i).name(), x, y, .7f, 30, Panel.INK); g.right(scores.top.get(i).note(), x + 70, y, .7f, Panel.BRASS); }
        });
    }
}

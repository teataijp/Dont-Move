package com.dontmove.lobby;

import com.dontmove.api.Sfx;
import com.dontmove.lobby.sim.RangeSim;
import net.minecraft.core.Direction;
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
        Vec3 side = dir.cross(new Vec3(0, 1, 0)).normalize(), muzzle = eye.add(dir.scale(.95)).add(side.scale(.34)).add(0, -.24, 0);
        double reach = r >= 0 ? hitDistance(eye, dir, stop) : stop.distanceTo(eye) - .03;
        shots.add(new Shot(++serial, muzzle.toVector3f(), eye.add(dir.scale(reach)).toVector3f(), r >= 0, 0));
        if (shots.size() > 4) shots.remove(0);
        if (r >= 0) { s.hits++; s.reaction += r; sound("lobby.target_hit", 1, 1); }
        last = p.getScoreboardName(); lastLine = s.hits + "/" + s.shots + "  " + s.accuracy() + "%  " + (s.hits == 0 ? "-" : s.millis() + "ms");
        if (left == 1) {
            running.remove(p.getUUID());
            if (scores.best(last, s.rating(), s.hits + "/" + s.shots + " " + s.millis() + "ms")) sound("lobby.strike", .7f, 1);
            be.setChanged();
        }
        changed();
    }

    /** The hit target has just dropped; its rail is the one nearest the ray at target height. */
    private static double hitDistance(Vec3 eye, Vec3 dir, Vec3 stop) {
        double best = stop.distanceTo(eye), miss = 9;
        for (int i = 0; i < RangeSim.N; i++) {
            double t = (eye.z - (Shuttle.RANGE_ORIGIN.z - RangeSim.DIST[i])) / -dir.z, off = Math.abs(eye.y + dir.y * t - Shuttle.RANGE_ORIGIN.y - RangeSim.HEIGHT[i]);
            if (t > 0 && off < miss) { miss = off; best = t; }
        }
        return best - .05;
    }

    /** One visible shot: a thin beam and a burst where it ends. age counts client ticks. */
    private record Shot(int serial, org.joml.Vector3f from, org.joml.Vector3f to, boolean hit, int age) {}
    private final java.util.List<Shot> shots = new java.util.ArrayList<>();
    private int serial = -1;

    private void drawShot(Sink s, Shot q, float pt) {
        float t = q.age + pt, fade = 1 - t / 4;
        org.joml.Vector3f d = new org.joml.Vector3f(q.to).sub(q.from), side = new org.joml.Vector3f(d).cross(0, 1, 0).normalize(.014f), up = new org.joml.Vector3f(side).cross(d).normalize(.014f);
        org.joml.Matrix4f m = world(q.from.x, q.from.y, q.from.z);
        int rgb = q.hit ? 0xE9B95C : 0x5FE8F0;
        if (fade > 0) for (org.joml.Vector3f w : new org.joml.Vector3f[]{side, up}) s.glow(m, new float[]{-w.x, -w.y, -w.z, d.x - w.x, d.y - w.y, d.z - w.z, d.x + w.x, d.y + w.y, d.z + w.z, w.x, w.y, w.z}, (int) (200 * fade) << 24 | rgb);
        // rays flying apart from the point of impact, twice as large for a target
        float life = t / (q.hit ? 9 : 6);
        if (life >= 1) return;
        org.joml.Matrix4f e = world(q.to.x, q.to.y, q.to.z);
        int rays = q.hit ? 10 : 6, a = (int) (230 * (1 - life)) << 24 | rgb;
        float in = (q.hit ? .5f : .18f) * life, out = in + (q.hit ? .22f : .1f) * (1 - life), w = q.hit ? .018f : .01f;
        for (int i = 0; i < rays; i++) { float c = (float) Math.cos(i * Math.PI * 2 / rays), n = (float) Math.sin(i * Math.PI * 2 / rays); s.glow(e, new float[]{c * in - n * w, n * in + c * w, 0, c * out - n * w, n * out + c * w, 0, c * out + n * w, n * out - c * w, 0, c * in + n * w, n * in - c * w, 0}, a); }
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
    @Override protected void write(FriendlyByteBuf b) { b.writeVarInt(sim.tick); for (boolean u : sim.up) b.writeBoolean(u); b.writeUtf(last, 32); b.writeUtf(lastLine, 32); scores.write(b); b.writeByte(shots.size()); for (Shot q : shots) { b.writeVarInt(q.serial); b.writeVector3f(q.from); b.writeVector3f(q.to); b.writeBoolean(q.hit); } }
    @Override protected void read(FriendlyByteBuf b) {
        int t = b.readVarInt(); if (Math.abs(t - sim.tick) > 3) sim.tick = t;
        for (int i = 0; i < RangeSim.N; i++) { boolean u = b.readBoolean(); if (u != sim.up[i]) flip[i] = 0; sim.up[i] = u; }
        last = b.readUtf(32); lastLine = b.readUtf(32); scores.read(b);
        int seen = serial;
        for (int n = b.readByte(); n > 0; n--) { Shot q = new Shot(b.readVarInt(), b.readVector3f(), b.readVector3f(), b.readBoolean(), 0); if (q.serial > seen) { serial = q.serial; if (known) shots.add(q); } }
        known = true;
    }
    /** Client: the first snapshot carries old shots that must not flash again. */
    private boolean known;
    @Override public void clientTick() { shots.replaceAll(q -> new Shot(q.serial, q.from, q.to, q.hit, q.age + 1)); shots.removeIf(q -> q.age > 10); sim.tick++; for (int i = 0; i < flip.length; i++) flip[i]++; }

    @Override public void draw(Sink s, View v) {
        Vec3 o = Shuttle.RANGE_ORIGIN;
        for (int i = 0; i < RangeSim.N; i++) {
            float k = Math.min(1, (flip[i] + v.pt()) / 4f), down = (sim.up[i] ? 1 - k : k) * 1.5f;
            double x = RangeSim.x(i, sim.tick + v.pt());
            s.model("target", world(o.x + x, o.y + RangeSim.HEIGHT[i] - .5, o.z - RangeSim.DIST[i]).rotateX(-down).translate(-.5f, 0, -.5f), sim.up[i]);
            for (int j = 0; j < 5; j++) s.model("target_rail", world(o.x - 2.5 + j, o.y + RangeSim.HEIGHT[i] - .6, o.z - RangeSim.DIST[i] - .5), false);
        }
        for (Shot q : shots) drawShot(s, q, v.pt());
        s.panel(face(local(), 0, .98f, -.53f, 4.8f, 154), g -> {
            g.frame(154, 31, "STEADY HAND", Panel.BRASS);
            g.fit(last.isEmpty() ? "TAKE A GUN FROM THE RACK" : last + "  " + lastLine, 70, 3, 1, 80, Panel.CYAN);
            if (scores.top.isEmpty()) g.centered("EMPTY A FULL GUN TO GET ON THE BOARD", 77, 19, .7f, Panel.DIM);
            for (int i = 0; i < Math.min(4, scores.top.size()); i++) { float x = 4 + i % 2 * 76, y = 17 + i / 2 * 7; g.fit((i + 1) + " " + scores.top.get(i).name(), x, y, .7f, 30, Panel.INK); g.right(scores.top.get(i).note(), x + 70, y, .7f, Panel.BRASS); }
        });
    }
}

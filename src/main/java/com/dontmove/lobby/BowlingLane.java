package com.dontmove.lobby;

import com.dontmove.lobby.sim.PinSim;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Ten pins, two balls a frame, automatic sweep and rack. Balls and tumbling players both count; strolling in is a foul. */
public final class BowlingLane extends Machine {
    private static final int READY = 0, ROLLING = 1, SHOWING = 2;
    final PinSim sim = new PinSim();
    private final Map<String, int[]> tally = new HashMap<>(); // pins, strikes
    private final Scores scores = new Scores();
    private final Set<Integer> spent = new HashSet<>();
    private int phase, clock, still, ball, before, result, first;
    private boolean foul, lifted;
    private String roller = "", call = "";
    // client: previous and current pin poses, five floats each
    private final float[] prev = new float[50], cur = new float[50];

    BowlingLane(MachineEntity be) { super(be); }
    @Override public net.minecraft.world.phys.Vec3 centre() { return Shuttle.HEAD_PIN; }

    /** One step of a ball through the pins. Returns the velocity change. */
    double[] strike(LobbyBall b, Vec3 from, Vec3 move, Vec3 vel) {
        if (phase == SHOWING || b.centre().y > 90 + PinSim.H) return new double[2];
        return sim.strike(from.x - Shuttle.HEAD_PIN.x, from.z - Shuttle.HEAD_PIN.z, move.x, move.z, vel.x, vel.z, b.radius, b.mass());
    }

    private void begin(String who) { if (phase == READY) { phase = ROLLING; clock = still = 0; roller = who; foul = false; call = ""; changed(); } }

    @Override public void tick(ServerLevel l) {
        clock++;
        boolean busy = false;
        for (LobbyBall b : l.getEntitiesOfClass(LobbyBall.class, Shuttle.LANE_AREA)) {
            if (b.resting()) continue;
            if (b.thrower() != null && l.getPlayerByUUID(b.thrower()) instanceof Player p && b.velocity().z < -.05) begin(p.getScoreboardName());
            boolean slow = b.velocity().lengthSqr() < 4e-4, pit = b.getZ() < Shuttle.HEAD_PIN.z + PinSim.PIT - .2;
            if (pit || slow || b.tickCount > 400) { if (spent.add(b.getId())) b.lane = 0; if (++b.lane > (pit ? 12 : 30)) { spent.remove(b.getId()); b.sendHome(); sound("lobby.bowl_return", .6f, 1); continue; } }
            busy |= !pit;
        }
        for (Lobby.Body b : Lobby.bodies()) {
            if (!b.inside || phase == SHOWING || !Shuttle.PINS.contains(b.pos.x, 90.5, b.pos.z) || b.pos.y > 91.2 || b.vel.horizontalDistanceSqr() < 1e-5) continue;
            Vec3 d = b.vel;
            double[] dv = sim.strike(b.last.x - Shuttle.HEAD_PIN.x, b.last.z - Shuttle.HEAD_PIN.z, d.x, d.z, b.ragdolled ? .45 : .3, 40);
            if (dv[0] == 0 && dv[1] == 0) continue;
            begin(b.player.getScoreboardName());
            foul |= !b.ragdolled;
        }
        if (sim.moving()) {
            sim.step();
            if (sim.clatter > .08) sound("lobby.pins", (float) Math.min(1, .3 + sim.clatter), 1);
            if (phase == READY) begin("Someone");
            changed();
        }
        still = busy || sim.moving() ? 0 : still + 1;
        if (phase == ROLLING && (still > 14 || clock > 260)) judge();
        else if (phase == SHOWING && clock > 46) next();
    }

    private void judge() {
        int now = sim.count(), got = foul ? 0 : now - before;
        phase = SHOWING; clock = 0; result = got; ball++;
        boolean all = now == 10;
        if (ball == 1) first = got;
        call = foul ? "FOUL" : all && ball == 1 ? "STRIKE!" : all ? "SPARE!" : got == 0 ? "GUTTER" : got + (got == 1 ? " PIN" : " PINS");
        int[] t = tally.computeIfAbsent(roller, k -> new int[2]);
        t[0] += got; if (all && ball == 1 && !foul) t[1]++;
        scores.put(roller, t[0], t[1] > 0 ? "X" + t[1] : "");
        sound(all && !foul ? "lobby.strike" : "lobby.lane_beep", .8f, 1);
        sim.sweep(); before = foul ? 0 : now;
        changed();
    }

    private void next() {
        if (ball >= 2 || before == 10 || foul) { sim.reset(); ball = 0; before = 0; first = 0; sound("lobby.pinset", .7f, 1); }
        phase = READY; clock = 0; call = ""; spent.clear(); changed();
    }

    public int lastResult() { return result; }
    public String call() { return call; }
    public boolean ready() { return phase == READY && ball == 0 && sim.count() == 0; }
    @Override public void close() { super.close(); sim.reset(); phase = ball = before = first = 0; tally.clear(); scores.top.clear(); call = roller = ""; spent.clear(); changed(); }

    @Override protected void write(FriendlyByteBuf b) {
        b.writeByte(phase); b.writeByte(ball); b.writeByte(first); b.writeByte(sim.count()); b.writeUtf(roller, 32); b.writeUtf(call, 16);
        for (int i = 0; i < 10; i++) {
            b.writeBoolean(sim.gone[i]);
            if (sim.gone[i]) continue;
            b.writeShort((int) (sim.x[i] * 4096)); b.writeShort((int) (sim.y[i] * 4096)); b.writeShort((int) (sim.z[i] * 4096)); b.writeShort((int) (sim.tilt[i] * 8192)); b.writeShort((int) (Math.IEEEremainder(sim.dir[i], Math.PI * 2) * 8192));
        }
        scores.write(b);
    }
    private final float[] target = new float[50];
    @Override protected void read(FriendlyByteBuf b) {
        phase = b.readByte(); ball = b.readByte(); first = b.readByte(); before = b.readByte(); roller = b.readUtf(32); call = b.readUtf(16);
        for (int i = 0; i < 10; i++) {
            boolean was = sim.gone[i];
            sim.gone[i] = b.readBoolean();
            if (sim.gone[i]) continue;
            for (int k = 0; k < 5; k++) target[i * 5 + k] = b.readShort() / (k < 3 ? 4096f : 8192f);
            if (was) System.arraycopy(target, i * 5, cur, i * 5, 5);
        }
        scores.read(b);
        lifted = phase == SHOWING;
    }
    private float bar, barO;
    @Override public void clientTick() {
        System.arraycopy(cur, 0, prev, 0, 50); System.arraycopy(target, 0, cur, 0, 50);
        barO = bar; bar += ((lifted ? 1 : 0) - bar) * .2f;
    }

    @Override public void draw(Sink s, View v) {
        for (int i = 0; i < 10; i++) {
            if (sim.gone[i]) continue;
            float[] p = new float[5];
            boolean snap = Math.abs(cur[i * 5] - prev[i * 5]) > 1.5f;
            for (int k = 0; k < 5; k++) p[k] = snap ? cur[i * 5 + k] : prev[i * 5 + k] + (k == 4 ? (float) Math.IEEEremainder(cur[i * 5 + k] - prev[i * 5 + k], Math.PI * 2) : cur[i * 5 + k] - prev[i * 5 + k]) * v.pt();
            Matrix4f m = world(Shuttle.HEAD_PIN.x + p[0], Shuttle.HEAD_PIN.y + p[1] + Math.sin(p[3]) * PinSim.R, Shuttle.HEAD_PIN.z + p[2]);
            m.rotateY(p[4]).rotateX(p[3]).translate(-.5f, 0, -.5f);
            s.model("pin", m, false);
        }
        float drop = barO + (bar - barO) * v.pt();
        for (int i = 0; i < 5; i++) s.model("lane_bar", world(-17 + i, 91.6 - drop * 1.3, -137.6 - Math.sin(drop * Math.PI) * .5), false);
        s.panel(face(local(), 0, 1.9f, -.54f, 4.8f, 154), g -> {
            g.frame(154, 58, "STARLANE", Panel.CYAN); g.right(phase == ROLLING ? roller : ball == 1 ? "SECOND BALL" : "READY", 150, 3, 1, Panel.INK);
            for (int row = 0, i = 0; row < 4; row++) for (int c = 0; c <= row; c++, i++) { boolean down = phase == ROLLING ? sim.gone[i] || cur[i * 5 + 3] > .7f : sim.gone[i]; g.rect(28 + (c - row / 2f) * 12 - 4, 48 - row * 9, 8, 7, down ? 0xFF24384C : Panel.INK); if (!down) g.rect(28 + (c - row / 2f) * 12 - 4, 50 - row * 9, 8, 1, Panel.RED); }
            if (!call.isEmpty()) g.text(call, 58, 20, 1.6f, call.endsWith("!") ? Panel.BRASS : call.equals("FOUL") ? Panel.RED : Panel.CYAN);
            else g.text("ROLL!", 58, 20, 1.6f, Panel.DIM);
            for (int i = 0; i < Math.min(3, scores.top.size()); i++) { Scores.Entry e = scores.top.get(i); g.fit(e.name(), 58, 37 + i * 7, .7f, 44, Panel.INK); g.right(e.value() + (e.note().isEmpty() ? "" : " " + e.note()), 150, 37 + i * 7, .7f, Panel.BRASS); }
        });
    }
}

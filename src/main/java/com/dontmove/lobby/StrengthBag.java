package com.dontmove.lobby;

import com.dontmove.lobby.sim.BagSim;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Hold to wind up, release on the beat. Balls and flying players register too. One reading per swing. */
public final class StrengthBag extends Machine {
    private static final Vec3 HANG = new Vec3(-15.5, 98.45, -128.5);
    private final BagSim sim = new BagSim();
    private final Scores scores = new Scores();
    private final Map<UUID, Long> windups = new HashMap<>();
    private String last = "";
    private boolean ready = true;
    // client
    private float ax, az, axO, azO, tx, tz, shown;
    private int since = 1000;

    StrengthBag(MachineEntity be) { super(be); }
    AABB box() { return new AABB(-15.95, 96.6, -128.95, -15.05, 98.5, -128.05); }
    @Override public Vec3 centre() { return HANG.add(0, -1.2, 0); }
    @Override protected double reach() { return 3.2; }

    @Override public Component prompt(Player p, ItemStack held, HitResult hit) { return null; } // the hint line explains the held punch
    @Override public boolean interact(ServerPlayer p, ItemStack held, HitResult hit) { return punch(p, 8); }

    @Override public void act(ServerPlayer p, int code, int arg) {
        long now = be.getLevel().getGameTime();
        if (code == WINDUP) { if (windups.size() < 64) { windups.put(p.getUUID(), now); changed(); } }
        // The server times the wind-up itself; the client's own count is never trusted.
        else if (code == PUNCH) { Long at = windups.remove(p.getUUID()); if (at != null) changed(); if (at != null) punch(p, (int) Math.min(100, now - at)); }
    }

    private boolean punch(ServerPlayer p, int ticks) {
        Vec3 to = centre().subtract(p.position().add(0, 1.2, 0)), flat = new Vec3(to.x, 0, to.z);
        if (flat.length() > 2.8 || Math.abs(to.y) > 2 || p.getLookAngle().dot(centre().subtract(p.getEyePosition()).normalize()) < .5) return false;
        Lobby.Body b = Lobby.body(p.getUUID());
        double closing = b == null || flat.lengthSqr() < 1e-6 ? 0 : b.vel.dot(flat.normalize());
        p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        return record(p.getScoreboardName(), BagSim.punch(ticks, closing), flat);
    }

    void struck(String who, double mass, Vec3 vel) { if (vel.length() > .15) record(who, BagSim.impact(mass, vel.length()), vel); }

    private boolean record(String who, int reading, Vec3 dir) {
        if (!sim.hit(reading, dir.x, dir.z)) return false;
        last = who;
        boolean best = scores.best(who, reading, "");
        sound("lobby.bag_hit", .5f + reading / 1998f, 1.1f - reading / 3000f);
        if (best) sound("lobby.strike", .7f, 1);
        ready = false; keep();
        return true;
    }

    /** Client: nothing is swinging and this player may punch / is drawing back. */
    public boolean armed() { return ready; }
    public boolean winding(UUID id) { return windups.containsKey(id); }
    public int peak() { return sim.peak; }
    public boolean ready() { return sim.ready(); }

    @Override public void tick(ServerLevel l) {
        if (!windups.isEmpty() && windups.values().removeIf(at -> l.getGameTime() - at > 100)) changed();
        for (Lobby.Body b : Lobby.bodies()) if (b.ragdolled && b.inside && b.box().intersects(box())) struck(b.player.getScoreboardName(), 1.4, b.vel);
        if (sim.since < 200) { sim.step(); if (sim.ready() && !ready) { ready = true; sound("lobby.bag_ready", .5f, 1); } if (sim.since < 60 || sim.since % 4 == 0) changed(); }
    }
    @Override public void close() { super.close(); windups.clear(); }
    @Override protected void save(CompoundTag t) { scores.save(t); }
    @Override protected void load(CompoundTag t) { scores.load(t); }
    @Override protected void write(FriendlyByteBuf b) { b.writeFloat((float) sim.angleX); b.writeFloat((float) sim.angleZ); b.writeVarInt(sim.since); b.writeVarInt(sim.peak); b.writeBoolean(ready); b.writeUtf(last, 32); scores.write(b); b.writeByte(windups.size()); windups.keySet().forEach(b::writeUUID); }
    @Override protected void read(FriendlyByteBuf b) { tx = b.readFloat(); tz = b.readFloat(); since = b.readVarInt(); sim.peak = b.readVarInt(); ready = b.readBoolean(); last = b.readUtf(32); scores.read(b); windups.clear(); for (int n = b.readByte(); n > 0; n--) windups.put(b.readUUID(), 0L); }
    @Override public void clientTick() { axO = ax; azO = az; ax = tx; az = tz; since++; }

    @Override public void draw(Sink s, View v) {
        float x = axO + (ax - axO) * v.pt(), z = azO + (az - azO) * v.pt();
        s.model("bag", world(HANG.x, HANG.y, HANG.z).rotateZ(x).rotateX(-z).translate(-.5f, -2, -.5f), false);
        shown = since > 900 ? sim.peak : Math.min(sim.peak, sim.peak * Math.min(1, (since + v.pt()) / 14f));
        s.panel(face(wall(-18, 100.95, -128.5, Direction.EAST), 0, 0, -.03f, 3.4f, 109), g -> {
            g.frame(109, 74, "IMPACT", Panel.RED); g.right(ready ? "READY" : "HOLD ON", 105, 3, 1, ready ? Panel.GREEN : Panel.DIM);
            g.text(String.format("%03d", (int) shown), 6, 19, 3.2f, shown > 850 ? Panel.BRASS : Panel.INK);
            for (int i = 0; i < 10; i++) g.rect(6 + i * 10, 47, 8, 4, shown >= (i + 1) * 95 ? i < 5 ? Panel.GREEN : i < 8 ? Panel.BRASS : Panel.RED : 0xFF22384E);
            g.fit(last, 70, 22, .8f, 34, Panel.CYAN);
            for (int i = 0; i < Math.min(2, scores.top.size()); i++) { g.fit((i + 1) + " " + scores.top.get(i).name(), 6, 56 + i * 9, .9f, 66, Panel.DIM); g.right("" + scores.top.get(i).value(), 103, 56 + i * 9, .9f, Panel.BRASS); }
        });
    }
}

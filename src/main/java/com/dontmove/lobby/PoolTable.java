package com.dontmove.lobby;

import com.dontmove.lobby.sim.PoolSim;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.HashMap;
import java.util.Map;

/** Step up, look where the cue should go, hold for strength, release. The table follows the shooter's view direction. */
public final class PoolTable extends Machine {
    private static final float BED = .875f, HALF = .5f;
    final PoolSim sim = new PoolSim();
    private final Map<String, Integer> tally = new HashMap<>();
    private final Scores scores = new Scores();
    private String shooter = "", call = "";
    private int fresh, strike, idle;
    private float aim;
    private boolean moved = true;
    // client
    private final float[] px = new float[16], pz = new float[16], cx = new float[16], cz = new float[16], tx = new float[16], tz = new float[16];
    private final Quaternionf[] rot = new Quaternionf[16];

    PoolTable(MachineEntity be) { super(be); for (int i = 0; i < 16; i++) rot[i] = new Quaternionf().rotateXYZ(i * .7f, i * 1.3f, i * .4f); }

    @Override public Component prompt(Player p, ItemStack held, HitResult hit) { return user == null ? text(p.isShiftKeyDown() ? "pool_rack" : "pool_play") : null; }
    @Override public boolean interact(ServerPlayer p, ItemStack held, HitResult hit) {
        if (user != null) return false;
        if (p.isShiftKeyDown()) { if (sim.moving()) return false; rack(); return true; }
        if (!seat(p)) return false;
        sound("lobby.cue_up", .6f, 1);
        return true;
    }
    private void rack() { sim.rack(); call = ""; moved = true; sound("lobby.pool_rack", .7f, 1); changed(); }

    @Override public void act(ServerPlayer p, int code, int arg) {
        if (code != SHOOT || !uses(p) || arg < 1) return;
        double yaw = Math.toRadians(p.getYRot());
        if (!sim.shoot(-Math.sin(yaw), Math.cos(yaw), Math.min(100, arg) / 100.0)) return;
        shooter = p.getScoreboardName(); call = ""; strike++; idle = 0;
        sound("lobby.cue_hit", .4f + Math.min(100, arg) / 170f, 1);
        changed();
    }

    @Override public void tick(ServerLevel l) {
        if (user != null && l.getPlayerByUUID(user) instanceof Player p && Math.abs(p.getYRot() - aim) > .2f && l.getGameTime() % 2 == 0) { aim = p.getYRot(); changed(); }
        if (!sim.moving()) { if (++idle == 2400 && user == null && sim.remaining() < 15) rack(); return; }
        int before = sim.potted.size(); boolean scratch = sim.scratched;
        sim.step(); moved = true; changed();
        if (sim.knock > .01) sound("lobby.pool_click", (float) Math.min(1, sim.knock * 3), 1);
        if (sim.rail > .02) sound("lobby.pool_rail", (float) Math.min(.8, sim.rail * 2), 1);
        if (sim.potted.size() > before || sim.scratched != scratch) sound("lobby.pool_pocket", .8f, 1);
        if (sim.moving()) return;
        int n = sim.potted.size();
        if (n > 0 && !sim.scratched) scores.put(shooter, tally.merge(shooter, n, Integer::sum), "");
        call = sim.scratched ? "SCRATCH" : n == 0 ? "" : n == 1 ? "POCKET!" : n + " POCKETS!";
        if (sim.remaining() == 0) { rack(); call = "TABLE CLEARED!"; sound("lobby.strike", .8f, 1); }
    }

    public PoolSim sim() { return sim; }
    public String call() { return call; }
    @Override public void close() { super.close(); tally.clear(); scores.top.clear(); shooter = ""; sim.rack(); call = ""; changed(); }

    @Override protected void write(FriendlyByteBuf b) {
        b.writeFloat(aim); b.writeVarInt(strike); b.writeBoolean(sim.moving()); b.writeUtf(shooter, 32); b.writeUtf(call, 24);
        for (int i = 0; i < 16; i++) { b.writeBoolean(sim.down[i]); if (!sim.down[i]) { b.writeShort((int) (sim.x[i] * 8192)); b.writeShort((int) (sim.z[i] * 8192)); } }
        scores.write(b);
    }
    private boolean rolling, first = true;
    private int struck;
    @Override protected void read(FriendlyByteBuf b) {
        aim = b.readFloat(); int s = b.readVarInt(); if (s != strike && !first) struck = 8; strike = s; rolling = b.readBoolean(); shooter = b.readUtf(32); call = b.readUtf(24);
        for (int i = 0; i < 16; i++) {
            boolean was = sim.down[i];
            sim.down[i] = b.readBoolean();
            if (sim.down[i]) continue;
            tx[i] = b.readShort() / 8192f; tz[i] = b.readShort() / 8192f;
            if (was || first) { cx[i] = px[i] = tx[i]; cz[i] = pz[i] = tz[i]; }
        }
        scores.read(b); first = false;
    }
    public boolean rolling() { return rolling; }
    @Override public void clientTick() {
        if (struck > 0) struck--;
        for (int i = 0; i < 16; i++) { px[i] = cx[i]; pz[i] = cz[i]; cx[i] = tx[i]; cz[i] = tz[i]; LobbyBall.roll(rot[i], cx[i] - px[i], cz[i] - pz[i], PoolSim.R); }
    }

    @Override public void draw(Sink s, View v) {
        for (int i = 0; i < 16; i++) {
            if (sim.down[i]) continue;
            float x = px[i] + (cx[i] - px[i]) * v.pt(), z = pz[i] + (cz[i] - pz[i]) * v.pt();
            s.model("pool_ball_" + i, new Matrix4f().translate(HALF + x, BED + (float) PoolSim.R, HALF + z).rotate(rot[i]).scale((float) PoolSim.R * 2).translate(-.5f, -.5f, -.5f), false);
        }
        if (user != null && (!rolling || struck > 0) && !sim.down[0]) {
            boolean me = user.equals(v.self());
            double yaw = Math.toRadians(me ? v.yaw() : aim); float dx = (float) -Math.sin(yaw), dz = (float) Math.cos(yaw);
            float back = struck > 0 ? -.05f : .06f + (me ? v.charge() * .55f : 0);
            float ox = HALF + (struck > 0 ? px[0] : cx[0]), oz = HALF + (struck > 0 ? pz[0] : cz[0]);
            s.model("cue", new Matrix4f().translate(ox, BED + .13f, oz).rotateY((float) Math.atan2(dx, dz)).rotateX(.09f).translate(-.5f, -.5f, -(float) PoolSim.R - back - 2f), false);
            if (struck == 0) {
                int hit = 0; double reach = 9;
                for (int i = 1; i < 16; i++) if (!sim.down[i]) { // distance at which the cue ball would touch ball i
                    double rx = cx[i] - cx[0], rz = cz[i] - cz[0], t = rx * dx + rz * dz, off = rx * rx + rz * rz - t * t, r2 = 4 * PoolSim.R * PoolSim.R;
                    if (t > 0 && off < r2 && t - Math.sqrt(r2 - off) < reach) { reach = t - Math.sqrt(r2 - off); hit = i; }
                }
                double wx = Math.abs(dx) < 1e-6 ? 9 : (Math.copySign(PoolSim.W / 2 - PoolSim.R, dx) - cx[0]) / dx, wz = Math.abs(dz) < 1e-6 ? 9 : (Math.copySign(PoolSim.L / 2 - PoolSim.R, dz) - cz[0]) / dz;
                if (Math.min(wx, wz) < reach) { reach = Math.max(0, Math.min(wx, wz)); hit = 0; }
                float y = BED + .012f, gx = (float) (cx[0] + dx * reach), gz = (float) (cz[0] + dz * reach), r = (float) PoolSim.R;
                Matrix4f bed = new Matrix4f().translate(HALF, y, HALF);
                if (reach > r * 2) line(s, bed, cx[0] + dx * r, cz[0] + dz * r, gx - dx * r, gz - dz * r, me ? .012f : .008f, me ? 0xE05FE8F0 : 0x605FE8F0);
                for (int i = 0; i < 16; i++) { double a = i * Math.PI / 8, e = a + Math.PI / 8; line(s, bed, gx + (float) Math.cos(a) * r, gz + (float) Math.sin(a) * r, gx + (float) Math.cos(e) * r, gz + (float) Math.sin(e) * r, .006f, me ? 0xE0FFFFFF : 0x60FFFFFF); }
                if (hit > 0 && me) { // where the struck ball will head
                    float nx = (cx[hit] - gx) / (2 * r), nz = (cz[hit] - gz) / (2 * r);
                    line(s, bed, cx[hit] + nx * r, cz[hit] + nz * r, cx[hit] + nx * (r + .45f), cz[hit] + nz * (r + .45f), .01f, 0xD0E9B95C);
                }
            }
        }
        s.panel(face(wall(-18, 100.4, -138.5, Direction.EAST), 0, 0, -.03f, 4, 128), g -> {
            g.frame(128, 62, "CORNER POCKET", Panel.GREEN);
            for (int i = 1; i < 16; i++) { int c = sim.down[i] ? 0xFF1C3044 : COLORS[i]; float x = 5 + ((i - 1) % 5) * 11, y = 19 + (i - 1) / 5 * 11; g.rect(x + 1, y, 7, 9, c); g.rect(x, y + 1, 9, 7, c); if (i > 8 && !sim.down[i]) { g.rect(x + 1, y, 7, 2, Panel.INK); g.rect(x + 1, y + 7, 7, 2, Panel.INK); } }
            if (!call.isEmpty()) g.text(call, 5, 53, .8f, call.equals("SCRATCH") ? Panel.RED : Panel.BRASS);
            scores.draw(g, 66, 19, 56, 8, .8f, true);
        });
    }
    /** A flat strip of light on the cloth. */
    private static void line(Sink s, Matrix4f m, float x0, float z0, float x1, float z1, float half, int argb) {
        float dx = x1 - x0, dz = z1 - z0, l = (float) Math.hypot(dx, dz);
        if (l < 1e-4f) return;
        float nx = -dz / l * half, nz = dx / l * half;
        s.glow(m, new float[]{x0 - nx, 0, z0 - nz, x1 - nx, 0, z1 - nz, x1 + nx, 0, z1 + nz, x0 + nx, 0, z0 + nz}, argb);
    }
    /** Client: the cue ball in the world. */
    public net.minecraft.world.phys.Vec3 cueBall(float pt) { return new net.minecraft.world.phys.Vec3(pos.getX() + HALF + px[0] + (cx[0] - px[0]) * pt, pos.getY() + BED, pos.getZ() + HALF + pz[0] + (cz[0] - pz[0]) * pt); }
    static final int[] COLORS = {0xFFF4EFE2, 0xFFE8B93A, 0xFF2F62C9, 0xFFD23B3B, 0xFF7048B8, 0xFFE57A2C, 0xFF2C9C63, 0xFF8E2F3A, 0xFF1B1D24, 0xFFE8B93A, 0xFF2F62C9, 0xFFD23B3B, 0xFF7048B8, 0xFFE57A2C, 0xFF2C9C63, 0xFF8E2F3A};
}

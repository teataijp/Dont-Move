package com.dontmove.lobby;

import com.dontmove.api.Services;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Counts down, then records who stood where in which pose. The wall redraws that group from entity data on every client with
 * the players' real skins, so no picture ever leaves anyone's machine and nothing untrusted is displayed.
 */
public final class PhotoBooth extends Machine {
    public static final int COUNT = 80, KEEP = 4;
    private static final Vec3 STAGE = new Vec3(16.4, 96, -129.5);
    private int countdown, flash;
    private final Map<UUID, Integer> poses = new HashMap<>();
    private final List<List<Figure>> photos = new ArrayList<>();

    PhotoBooth(MachineEntity be) { super(be); }
    @Override protected double reach() { return 8; }

    @Override public Component prompt(Player p, ItemStack held, HitResult hit) { return countdown > 0 ? null : text("photo"); }
    @Override public boolean interact(ServerPlayer p, ItemStack held, HitResult hit) {
        if (countdown > 0 || flash > 0) return false;
        countdown = COUNT; sound("lobby.photo_beep", .7f, 1); changed();
        return true;
    }
    /** Steps through the photo poses; only for people on the stage. */
    @Override public void act(ServerPlayer p, int code, int arg) {
        if (code != POSE || !Shuttle.STAGE.contains(p.position())) return;
        poses.merge(p.getUUID(), 1, (a, b) -> (a + b) % Figure.POSES.length); changed();
    }

    @Override public void tick(ServerLevel l) {
        if (!poses.isEmpty() && poses.keySet().removeIf(id -> Lobby.body(id) == null || !Shuttle.STAGE.contains(Lobby.body(id).pos))) changed();
        if (flash > 0 && --flash == 0) changed();
        if (countdown == 0) return;
        countdown--;
        if (countdown % 20 == 0) { if (countdown > 0) sound("lobby.photo_beep", .7f, countdown == 20 ? 1.3f : 1); changed(); }
        if (countdown == 0) { shoot(); flash = 24; sound("lobby.photo_shutter", 1, 1); }
    }

    private void shoot() {
        List<Figure> f = new ArrayList<>();
        for (Lobby.Body b : Lobby.bodies()) {
            ServerPlayer p = b.player;
            if (f.size() >= 12 || !Shuttle.STAGE.contains(b.pos) || p.isInvisible() || p.isSpectator() || Services.round.isGhost(p.getUUID())) continue;
            f.add(new Figure(p.getUUID(), p.getScoreboardName(), (float) (b.pos.z - STAGE.z), (float) (b.pos.y - STAGE.y), (float) (STAGE.x - b.pos.x), p.yBodyRot - 90, p.getYHeadRot() - 90, p.getXRot(),
                    poses.getOrDefault(p.getUUID(), 0), p.isCrouching(), b.ragdolled));
        }
        if (f.isEmpty()) return; // an empty stage keeps the last picture
        photos.add(0, f);
        if (photos.size() > KEEP) photos.remove(KEEP);
        keep();
    }

    public List<List<Figure>> photos() { return photos; }
    public int countdown() { return countdown; }
    public int pose(UUID id) { return poses.getOrDefault(id, 0); }
    @Override public void close() { super.close(); countdown = flash = 0; poses.clear(); changed(); }

    @Override protected void save(CompoundTag t) { FriendlyByteBuf b = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer()); writePhotos(b); byte[] d = new byte[b.readableBytes()]; b.readBytes(d); b.release(); t.putByteArray("photos", d); }
    @Override protected void load(CompoundTag t) {
        if (!t.contains("photos")) return;
        try { readPhotos(new FriendlyByteBuf(io.netty.buffer.Unpooled.wrappedBuffer(t.getByteArray("photos")))); } catch (RuntimeException e) { photos.clear(); } // damaged save: start with empty frames
    }
    private void writePhotos(FriendlyByteBuf b) { b.writeByte(photos.size()); for (List<Figure> p : photos) { b.writeByte(p.size()); for (Figure f : p) f.write(b); } }
    private void readPhotos(FriendlyByteBuf b) {
        photos.clear();
        for (int i = Math.min(KEEP, b.readByte()); i > 0; i--) { List<Figure> l = new ArrayList<>(); for (int n = Math.min(12, b.readByte()); n > 0; n--) l.add(Figure.read(b)); photos.add(l); }
    }
    @Override protected void write(FriendlyByteBuf b) { b.writeVarInt(countdown); b.writeVarInt(flash); b.writeByte(poses.size()); poses.forEach((k, v) -> { b.writeUUID(k); b.writeByte(v); }); writePhotos(b); }
    @Override protected void read(FriendlyByteBuf b) { countdown = b.readVarInt(); flash = b.readVarInt(); poses.clear(); for (int n = b.readByte(); n > 0; n--) poses.put(b.readUUID(), (int) b.readByte()); readPhotos(b); }
    @Override public void clientTick() { if (countdown > 0) countdown--; if (flash > 0) flash--; }

    @Override public void draw(Sink s, View v) {
        s.panel(face(local(), 0, 1.42f, -.34f, .42f, 42), g -> {
            g.rect(0, 0, 42, 30, Panel.NIGHT);
            if (countdown > 0) g.centered("" + (countdown + 19) / 20, 21, 5, 2.6f, countdown <= 20 ? Panel.RED : Panel.BRASS);
            else g.centered(flash > 0 ? "NICE!" : "READY", 21, 11, 1, flash > 0 ? Panel.GREEN : Panel.CYAN);
        });
        // painted backdrop behind the stage
        s.panel(face(wall(19, 100.95, -129.5, Direction.WEST), 0, 0, -.02f, 6, 192), g -> { backdrop(g, 192, 128); if (countdown > 0) g.centered("" + (countdown + 19) / 20, 96, 8, 3, 0x90FFFFFF); });
        if (flash > 0) { float a = Math.max(0, flash - v.pt()) / 24f; s.glow(world(13, 96, -129.5), new float[]{0, 0, -3, 0, 4, -3, 0, 4, 3, 0, 0, 3}, (int) (a * a * 200) << 24 | 0xFFF6E8); }
        for (int i = 0; i < KEEP; i++) {
            float w = i == 0 ? 4.4f : 1.36f, h = w * .6f, cx = i == 0 ? 0 : (2 - i) * 1.52f, top = i == 0 ? 100.75f : 97.75f;
            List<Figure> photo = i < photos.size() ? photos.get(i) : List.of();
            Matrix4f frame = wall(19, top, -122.5, Direction.WEST);
            boolean empty = photo.isEmpty();
            s.panel(face(frame, cx, .06f, -.02f, w + .12f, 100), g -> g.rect(0, 0, 100, (h + .12f) / (w + .12f) * 100, 0xFFB98A3E));
            s.panel(face(frame, cx, 0, -.035f, w, 160), g -> { if (empty) { g.rect(0, 0, 160, 96, Panel.NIGHT); g.centered("SMILE", 80, 42, 1.6f, 0xFF31485E); } else backdrop(g, 160, 96); });
            if (empty) continue;
            float span = 3.2f; for (Figure f : photo) span = Math.max(span, Math.abs(f.x()) * 2 + 1.4f);
            float k = Math.min(h / 2.5f, w / span);
            for (Figure f : photo) s.figure(f, new Matrix4f(frame).translate(cx, -h + .03f, -.05f).scale(-k, k, -k * .03f).translate(f.x(), f.y(), f.z()));
        }
    }

    /** Night sky with a ringed planet, in flat shapes. */
    static void backdrop(Panel g, float w, float h) {
        int[] sky = {0xFF141A3A, 0xFF1C2450, 0xFF2B2F6B, 0xFF44397F, 0xFF6A4A8C, 0xFF97608F, 0xFFC27F8E, 0xFFE3A68C};
        for (int i = 0; i < 8; i++) g.rect(0, h * i / 8, w, h / 8 + .5f, sky[i]);
        for (int i = 0; i < 40; i++) { float s = i % 7 == 0 ? 1.6f : .9f; g.rect((i * 71 + 13) % (int) w, (i * 37 + 5) % (int) (h * .62f), s, s, i % 3 == 0 ? 0xFFBFEFFF : 0xFFFFF3DC); }
        float cx = w * .74f, cy = h * .36f, r = h * .2f;
        for (float y = -r; y < r; y += r / 9) { float half = (float) Math.sqrt(r * r - y * y); g.rect(cx - half, cy + y, half * 2, r / 9 + .3f, Math.sin(y / r * 7) > .2 ? 0xFFF0C58E : 0xFFDFA070); }
        for (int i = -26; i <= 26; i++) { float x = i * r * .075f, arc = (float) Math.sqrt(Math.max(0, 1 - i * i / 676f)) * r * .3f, y = -x * .26f; if (Math.abs(x) > r * .9f) g.rect(cx + x, cy + y - arc, r * .085f, r * .07f, 0xFFD9C4A2); g.rect(cx + x, cy + y + arc, r * .085f, r * .1f, 0xFFF7E3C0); }
    }
}

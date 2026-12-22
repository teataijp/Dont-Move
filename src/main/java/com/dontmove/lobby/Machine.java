package com.dontmove.lobby;

import com.dontmove.api.Services;
import com.dontmove.api.Sfx;
import net.minecraft.core.BlockPos;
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

import javax.annotation.Nullable;
import java.util.UUID;
import java.util.function.Function;

/**
 * One interactive fixture. The server instance decides everything and marks itself dirty; the client instance is a view fed by
 * read. Both live inside a MachineEntity at a fixed place in the shuttle.
 */
public abstract class Machine {
    public enum Kind {
        HOLO(9, Amenities.Holo::new), HOOP(0, Hoop::new), LANE(7, BowlingLane::new), POOL(0, PoolTable::new), BAG(0, StrengthBag::new), ARCADE(8, Arcade::new), BOOTH(4, PhotoBooth::new),
        RANGE(8, PracticeRange::new), RACK(7, Amenities.Rack::new), VENDING(10, Amenities.Vending::new), MIRROR(0, Amenities.Mirror::new), MIC(7, Amenities.Mic::new),
        BOARD(9, Amenities.Board::new), TERMINAL(9, Amenities.Terminal::new);
        final int light;
        private final Function<MachineEntity, Machine> make;
        Kind(int light, Function<MachineEntity, Machine> make) { this.light = light; this.make = make; }
        public String id() { return name().toLowerCase(java.util.Locale.ROOT); }
        Machine create(MachineEntity be) { return make.apply(be); }
    }

    /** Input codes shared by every machine that takes over the controls. */
    public static final int LEAVE = 0, SHOOT = 1, WINDUP = 2, PUNCH = 3, POSE = 4, KEY = 10;

    protected final MachineEntity be;
    protected final BlockPos pos;
    protected final Direction facing;
    protected final int variant;
    /** Player whose controls belong to this machine. */
    protected @Nullable UUID user;
    boolean dirty = true;

    protected Machine(MachineEntity be) {
        this.be = be; pos = be.getBlockPos(); facing = be.getBlockState().getValue(LobbyContent.Shaped.FACING);
        Shuttle.Spot s = Shuttle.spot(pos);
        variant = s == null ? 0 : s.variant();
    }

    public final BlockPos pos() { return pos; }
    public final @Nullable UUID user() { return user; }
    public Vec3 centre() { return Vec3.atCenterOf(pos); }
    /** How far a user may drift before losing the machine. */
    protected double reach() { return 5; }

    /** Client: verb for the crosshair, or null. */
    public @Nullable Component prompt(Player p, ItemStack held, HitResult hit) { return null; }
    public boolean interact(ServerPlayer p, ItemStack held, HitResult hit) { return false; }
    /** A validated message from a player in the shuttle and within reach. */
    public void act(ServerPlayer p, int code, int arg) {}
    public void tick(ServerLevel level) {}
    public void clientTick() {}
    /** Everything the client may know. */
    protected void write(FriendlyByteBuf b) {}
    protected void read(FriendlyByteBuf b) {}
    protected void save(CompoundTag t) {}
    protected void load(CompoundTag t) {}
    /** Lobby closing: forget users and running attempts. Boards stay. */
    public void close() { release(); }
    public abstract void draw(Sink s, View v);

    protected final void changed() { dirty = true; }
    /** Changes that must survive a restart. */
    protected final void keep() { dirty = true; be.setChanged(); }
    protected final @Nullable ServerLevel level() { return be.getLevel() instanceof ServerLevel l ? l : null; }
    protected final void sound(String name, float volume, float pitch) { if (be.getLevel() != null) Sfx.play(be.getLevel(), centre(), name, volume, pitch); }

    protected final boolean seat(ServerPlayer p) {
        if (user != null && !user.equals(p.getUUID())) return false;
        Lobby.release(p.getUUID());
        user = p.getUUID(); changed();
        return true;
    }
    public final boolean uses(Player p) { return p.getUUID().equals(user); }
    public void release() { if (user != null) { user = null; changed(); } }

    /** Drops a user who left, fell, was ragdolled or joined a round. */
    final void checkUser(ServerLevel level) {
        if (user == null) return;
        if (!(level.getPlayerByUUID(user) instanceof ServerPlayer p) || !Lobby.canPlay(p) || p.position().distanceTo(centre()) > reach() + 1.5) release();
    }

    // placement helpers for draw()
    /** Machine frame: origin at the bottom centre of the block, front toward -z, viewer's right toward -x. */
    protected final Matrix4f local() { return new Matrix4f().translate(.5f, 0, .5f).rotateY((float) Math.toRadians(180 - facing.toYRot())); }
    /** World coordinates relative to the block corner. */
    protected final Matrix4f world(double x, double y, double z) { return new Matrix4f().translate((float) (x - pos.getX()), (float) (y - pos.getY()), (float) (z - pos.getZ())); }
    /** Panel on the front, centred at cx, with its top edge at y and its plane at z; width in blocks and pixels. */
    protected static Matrix4f face(Matrix4f frame, float cx, float top, float z, float width, float px) { float s = width / px; return new Matrix4f(frame).translate(cx + width / 2, top, z).scale(-s, -s, -s); }
    /** Frame for a panel elsewhere: origin at a world point on a wall, front toward the given side. */
    protected final Matrix4f wall(double x, double y, double z, Direction front) { return world(x, y, z).rotateY((float) Math.toRadians(180 - front.toYRot())); }

    protected static Component text(String key, Object... args) { return Component.translatable("lobby.dontmove." + key, args); }
    protected static boolean voiceConnected(UUID id) { return Services.voice.status(id) == com.dontmove.api.VoiceService.Status.CONNECTED; }
}

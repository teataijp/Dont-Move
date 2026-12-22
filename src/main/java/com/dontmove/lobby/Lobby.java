package com.dontmove.lobby;

import com.dontmove.api.LobbyService;
import com.dontmove.api.Services;
import com.dontmove.api.Sfx;
import com.dontmove.api.StationService;
import com.dontmove.core.RagdollCause;
import com.dontmove.core.RoundPhase;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Server side of the shuttle as a whole: who may play, stock, lost things and people, opening and closing. */
public final class Lobby implements LobbyService {
    /** One player aboard and how their body moved during the last tick (the pelvis while ragdolled). */
    public static final class Body {
        public final ServerPlayer player;
        public Vec3 last, pos, vel = Vec3.ZERO;
        public boolean ragdolled, inside;
        int cooldown;
        Body(ServerPlayer p) { player = p; pos = last = p.position(); }
        public AABB box() { return ragdolled ? AABB.ofSize(pos, .8, .6, .8) : player.getBoundingBox(); }
    }

    private static final Map<UUID, Body> BODIES = new HashMap<>();
    private static boolean open = true;
    private static int clock;

    Lobby() {}

    public static boolean isOpen() { return open; }
    public static Iterable<Body> bodies() { return BODIES.values(); }
    static @Nullable Body body(UUID id) { return BODIES.get(id); }

    /** Aboard, alive and not part of a running round. */
    public static boolean canPlay(ServerPlayer p) {
        return p.isAlive() && !p.isSpectator() && Shuttle.INTERIOR.contains(p.position()) && Services.station.isStation(p.level())
                && !Services.round.isLiving(p) && !Services.round.isGhost(p.getUUID()) && !Services.body.isRagdolled(p.getUUID());
    }
    static boolean gearAllowed(ServerPlayer p) {
        return open && Services.round.phase() == RoundPhase.LOBBY && Shuttle.INTERIOR.contains(p.position()) && Services.station.isStation(p.level()) && !Services.round.isGhost(p.getUUID());
    }

    // ------------------------------------------------------------------ opening and closing

    @Override public void close(ServerLevel level) {
        open = false;
        List<Entity> doomed = new ArrayList<>();
        for (Entity e : level.getAllEntities()) if (e instanceof LobbyBall) doomed.add(e);
        doomed.forEach(Entity::discard);
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) strip(p);
        for (Machine m : Shuttle.machines(level)) m.close();
    }

    @Override public void open(ServerLevel level) {
        open = true;
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) strip(p);
        for (Machine m : Shuttle.machines(level)) m.close();
        restock(level);
    }

    /** Removes shuttle gear from every slot, the cursor and the crafting grid included. */
    static void strip(Player p) {
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).getItem() instanceof LobbyItem) inv.setItem(i, ItemStack.EMPTY);
        if (p.containerMenu.getCarried().getItem() instanceof LobbyItem) p.containerMenu.setCarried(ItemStack.EMPTY);
        for (var slot : p.inventoryMenu.slots) if (slot.getItem().getItem() instanceof LobbyItem) slot.set(ItemStack.EMPTY);
    }

    /** Puts a stack in the selected slot, or the other of the two if that is taken. */
    static boolean give(ServerPlayer p, ItemStack s) {
        var inv = p.getInventory();
        int a = inv.selected & 1;
        int slot = inv.getItem(a).isEmpty() ? a : inv.getItem(1 - a).isEmpty() ? 1 - a : -1;
        if (slot < 0) return false;
        inv.setItem(slot, s);
        return true;
    }

    /** Keeps exactly as many balls as there are cradles, counting those being carried. */
    static void restock(ServerLevel level) {
        for (LobbyItem.Kind k : new LobbyItem.Kind[]{LobbyItem.Kind.BASKETBALL, LobbyItem.Kind.BOWLING_BALL}) {
            List<Vec3> homes = Shuttle.homes(k);
            List<LobbyBall> balls = balls(level, k);
            balls.sort(java.util.Comparator.comparing(LobbyBall::resting)); // surplus is taken from the rack, never from play
            int have = balls.size();
            for (ServerPlayer p : level.players()) for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (LobbyItem.kind(p.getInventory().getItem(i)) == k) have++;
            for (int i = balls.size() - 1; i >= 0 && have > homes.size(); i--, have--) balls.get(i).discard();
            for (Vec3 h : homes) {
                if (have >= homes.size()) break;
                if (!cradleFree(level, h) || !level.isPositionEntityTicking(net.minecraft.core.BlockPos.containing(h))) continue;
                LobbyBall b = new LobbyBall(LobbyContent.type(k), level, k);
                b.rest(h);
                level.addFreshEntity(b);
                have++;
            }
        }
    }
    public static List<LobbyBall> balls(ServerLevel level, LobbyItem.Kind k) { return level.getEntitiesOfClass(LobbyBall.class, Shuttle.BOUNDS.inflate(60), b -> !b.isRemoved() && (k == null || b.kind == k)); }
    static boolean cradleFree(ServerLevel level, Vec3 h) { return level.getEntitiesOfClass(LobbyBall.class, AABB.ofSize(h, .5, .8, .5)).isEmpty(); }

    // ------------------------------------------------------------------ every tick

    public static void tick(ServerLevel level) {
        BODIES.keySet().removeIf(id -> level.getPlayerByUUID(id) == null);
        boolean aboard = false;
        for (ServerPlayer p : List.copyOf(level.players())) {
            Body b = BODIES.get(p.getUUID());
            if (b == null || b.player != p) BODIES.put(p.getUUID(), b = new Body(p));
            Vec3 pelvis = Services.body.pelvis(p.getUUID());
            boolean rag = pelvis != null && Services.body.isRagdolled(p.getUUID());
            Vec3 now = rag ? pelvis : p.position();
            boolean was = b.inside, sameMode = rag == b.ragdolled;
            b.last = b.pos; b.pos = now; b.ragdolled = rag;
            Vec3 d = now.subtract(b.last);
            b.vel = sameMode && d.lengthSqr() < 16 ? d : Vec3.ZERO; // teleports carry no momentum
            b.inside = Shuttle.INTERIOR.contains(now);
            if (b.cooldown > 0) b.cooldown--;
            aboard |= b.inside;
            if (belongsHere(p) && !b.inside && (was && d.lengthSqr() < 64 || now.y < 48 && Shuttle.overboard(now))) bringBack(p, b);
        }
        if (aboard && open && Services.round.phase() == RoundPhase.LOBBY && clock++ % 20 == 0) restock(level);
    }

    /** Ghosts and round participants are the round's business, everyone else lives in the shuttle. */
    private static boolean belongsHere(ServerPlayer p) {
        if (p.isSpectator() || !p.isAlive() || Services.round.isGhost(p.getUUID())) return false;
        return Services.round.phase() == RoundPhase.LOBBY || Services.round.phase() == RoundPhase.ACTIVE && Services.round.participant(p.getUUID()) == null;
    }

    private static void bringBack(ServerPlayer p, Body b) {
        Services.body.clear(p.getUUID());
        StationService.Anchor a = freeAnchor((ServerLevel) p.level(), p);
        p.stopRiding();
        p.teleportTo((ServerLevel) p.level(), a.pos().x, a.pos().y, a.pos().z, a.yaw(), 0);
        p.setDeltaMovement(Vec3.ZERO); p.hurtMarked = true; p.resetFallDistance();
        b.pos = b.last = a.pos(); b.vel = Vec3.ZERO; b.ragdolled = false; b.inside = true;
        Sfx.play(p.level(), a.pos(), "lobby.return", .7f, 1);
    }

    static StationService.Anchor freeAnchor(ServerLevel level, ServerPlayer who) {
        List<StationService.Anchor> l = Shuttle.ANCHORS;
        for (StationService.Anchor a : l) if (level.getEntitiesOfClass(ServerPlayer.class, AABB.ofSize(a.pos().add(0, 1, 0), 1, 2, 1), q -> q != who).isEmpty()) return a;
        return l.get(who.getId() % l.size());
    }

    static void forget(ServerPlayer p) { release(p.getUUID()); strip(p); BODIES.remove(p.getUUID()); }
    static void release(UUID id) { Body b = BODIES.get(id); if (b != null && b.player.level() instanceof ServerLevel l) for (Machine m : Shuttle.machines(l)) if (id.equals(m.user())) m.release(); }

    /** Knocks someone over for fun; the body module applies no damage in the lobby. */
    static void tumble(Body b, Vec3 velocity, @Nullable UUID by) {
        if (b.cooldown > 0 || b.ragdolled) return;
        b.cooldown = 40;
        Services.body.ragdoll(b.player, RagdollCause.IMPACT, velocity, 0, by);
    }

    // ------------------------------------------------------------------ messages from clients

    static void act(ServerPlayer p, LobbyNet.Act m) {
        if (!canPlay(p) || !p.level().isLoaded(m.pos())) return;
        if (!(p.level().getBlockEntity(m.pos()) instanceof MachineEntity e)) return;
        Machine machine = e.machine();
        if (p.position().distanceTo(machine.centre()) > machine.reach() + 1.5) return;
        if (m.code() == Machine.LEAVE) { if (machine.uses(p)) machine.release(); return; }
        machine.act(p, m.code(), m.arg());
    }

    @Override public boolean stow(ServerPlayer p) {
        int slot = p.getInventory().selected; Body b = BODIES.get(p.getUUID());
        LobbyItem.Kind k = slot > 1 ? null : LobbyItem.kind(p.getInventory().getItem(slot));
        if (k == null) return false;
        p.getInventory().setItem(slot, ItemStack.EMPTY);
        if (k.ball() && b != null) LobbyBall.launch((ServerLevel) p.level(), p, b, k, 0); else Sfx.play((ServerLevel) p.level(), p.position(), "lobby.stow", .6f, 1);
        return true;
    }

    static void gear(ServerPlayer p, LobbyNet.Gear m) {
        if (!canPlay(p) || !gearAllowed(p)) return;
        Body b = BODIES.get(p.getUUID());
        int slot = p.getInventory().selected;
        if (b == null || b.cooldown > 0 || slot > 1) return;
        ItemStack s = p.getInventory().getItem(slot);
        LobbyItem.Kind k = LobbyItem.kind(s);
        if (k == null) return;
        ServerLevel level = (ServerLevel) p.level();
        float charge = Math.max(0, Math.min(20, m.ticks())) / 20f;
        b.cooldown = 4;
        if (k.ball()) {
            p.getInventory().setItem(slot, ItemStack.EMPTY);
            LobbyBall.launch(level, p, b, k, m.drop() && m.ticks() < 5 ? 0 : charge);
        } else if (m.drop()) {
            p.getInventory().setItem(slot, ItemStack.EMPTY); // back in the locker
            Sfx.play(level, p.position(), "lobby.stow", .6f, 1);
        } else if (k == LobbyItem.Kind.PRACTICE_GUN) {
            PracticeRange r = Shuttle.machine(level, PracticeRange.class);
            if (r != null) r.fire(p, s);
        } else {
            b.cooldown = 10;
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, s.copy()), p.getX() + p.getLookAngle().x * .35, p.getEyeY() - .25, p.getZ() + p.getLookAngle().z * .35, 10, .08, .06, .08, .04);
            Sfx.play(level, p.getEyePosition(), k == LobbyItem.Kind.FIZZ ? "lobby.sip" : "lobby.munch", .8f, 1);
            p.getInventory().setItem(slot, ItemStack.EMPTY);
        }
        if (k != LobbyItem.Kind.PRACTICE_GUN) p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
    }
}

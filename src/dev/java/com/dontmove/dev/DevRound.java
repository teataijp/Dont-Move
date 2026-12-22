package com.dontmove.dev;

import com.dontmove.DontMove;
import com.dontmove.api.Hit;
import com.dontmove.api.Participant;
import com.dontmove.api.Services;
import com.dontmove.api.TaskService;
import com.dontmove.core.DamageKind;
import com.dontmove.core.Role;
import com.dontmove.core.RoundPhase;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Full-power round control for fixtures and /dmdev. Uses only Services, plus reflection on Participant.role. */
public final class DevRound {
    private static Set<UUID> forced;

    private DevRound() {}

    /** True when a module has not replaced its inert default yet. */
    public static boolean inert(Object service) { return service.getClass().getName().startsWith("com.dontmove.api."); }
    public static void need(Object service, String module) { if (inert(service)) throw new DevMod.Skip(module + " module is still the inert default"); }

    /** Starts a round whose aliens are exactly these players. Roles are swapped in the same tick they are drawn, before the reveal. */
    public static String start(MinecraftServer server, UUID host, Set<UUID> aliens) {
        forced = aliens == null ? null : Set.copyOf(aliens);
        String err = Services.round.start(server, host);
        if (err != null) forced = null; else tick();
        return err;
    }

    static void tick() {
        if (forced == null) return;
        Collection<Participant> all = Services.round.participants();
        if (all.isEmpty()) return;
        try {
            var f = Participant.class.getField("role");
            f.setAccessible(true);
            for (Participant p : all) f.set(p, forced.contains(p.uuid) ? Role.ALIEN : Role.CITIZEN);
        } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
        DontMove.LOG.info("[DMTEST]   forced roles in phase {}", Services.round.phase());
        forced = null;
    }

    public static boolean kill(ServerPlayer victim, UUID attacker) { return Services.health.hurt(victim, Hit.of(9999, DamageKind.DEV, attacker)); }

    public static void killRole(MinecraftServer server, Role role, UUID attacker) {
        for (Participant p : List.copyOf(Services.round.participants())) {
            ServerPlayer sp = server.getPlayerList().getPlayer(p.uuid);
            if (p.role == role && p.alive && sp != null && Services.round.phase() == RoundPhase.ACTIVE) kill(sp, attacker);
        }
    }

    /**
     * Commits every objective without playing the puzzles: the task service is wrapped so its counters read complete while
     * the round module runs its ordinary victory check. Puzzle correctness itself is covered by TaskTests.
     */
    public static void completeObjectives(Collection<UUID> contributors) {
        TaskService real = Services.tasks;
        int total = Math.max(1, real.total());
        int[] done = {real.completed()};
        Services.tasks = new TaskService() {
            @Override public void beginRound(ServerLevel l, long seed, int count) { real.beginRound(l, seed, count); }
            @Override public void clear(ServerLevel l) { real.clear(l); }
            @Override public void releaseAll(UUID p) { real.releaseAll(p); }
            @Override public int completed() { return done[0]; }
            @Override public int total() { return total; }
        };
        try {
            while (done[0] < total && Services.round.phase() == RoundPhase.ACTIVE) {
                done[0]++;
                Services.round.onObjectiveCommitted(DontMove.id("dev_objective_" + done[0]), contributors);
            }
        } finally { Services.tasks = real; }
    }

    public static void give(ServerPlayer p, int slot, ItemStack stack) {
        p.getInventory().setItem(slot, stack);
        select(p, slot);
        p.inventoryMenu.broadcastChanges();
    }

    public static void select(ServerPlayer p, int slot) {
        p.getInventory().selected = slot;
        p.connection.send(new ClientboundSetCarriedItemPacket(slot));
    }

    public static void tp(ServerPlayer p, double x, double y, double z, float yaw, float pitch) {
        if (p.connection != null) p.connection.teleport(x, y, z, yaw, pitch);
        p.setYHeadRot(yaw);
        for (Bot b : DevMod.BOTS) if (b.player == p) { p.absMoveTo(x, y, z, yaw, pitch); p.setYHeadRot(yaw); }
        p.setDeltaMovement(0, 0, 0);
        p.fallDistance = 0;
    }
}

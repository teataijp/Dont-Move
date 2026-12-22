package com.dontmove.player.client;

import com.dontmove.api.Interactive;
import com.dontmove.api.Sfx;
import com.dontmove.client.ClientState;
import com.dontmove.client.InputContext;
import com.dontmove.client.Inputs;
import com.dontmove.core.RoundPhase;
import com.dontmove.player.Interactions;
import com.dontmove.player.Payloads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.network.PacketDistributor;
import javax.annotation.Nullable;

/**
 * The base control mode. Right click uses the target, else points (empty) or inspects (occupied). Item contexts that defer a
 * tap can reach the same behaviour by calling press(USE) then release(USE, 0) on the context with priority 100.
 */
public final class Hands implements InputContext {
    static final Hands INSTANCE = new Hands();
    record Target(Interactive what, HitResult hit, Component prompt) {}
    private static final int INSPECT_TAP = 46;

    private boolean pointing, inspectHeld, surrender;
    /** Ticks the hands have been up. */
    private int raised;
    private int inspect, sentFlags = Payloads.Act.MOVING;
    private ItemStack inspected = ItemStack.EMPTY;
    int reach, slotShow;

    @Override public int priority() { return 100; }

    @Override public boolean active() {
        LocalPlayer p = Minecraft.getInstance().player;
        return p != null && PlayerClient.onStation() && !ClientState.ghost && Locomotor.normal(p) && (ClientState.phase == RoundPhase.LOBBY || ClientState.living() || ClientState.role == null && com.dontmove.api.Services.station.shuttleBounds().contains(p.position()));
    }

    /** Another mode that owns the body, such as the pad or a panel, is in front. Modes that merely listen for a key (map, menu, morph) do not count. */
    static boolean modal() {
        var all = Inputs.contexts();
        for (int i = 0; i < all.size() && all.get(i).priority() > 300; i++) if (all.get(i).active() && all.get(i).blocksMovement()) return true;
        return false;
    }

    @Override public boolean press(Action a) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (surrender && (a == Action.ATTACK || a == Action.USE || a == Action.SWAP || a == Action.THROW)) surrender = false; // hands are needed again
        switch (a) {
            case SURRENDER -> {
                surrender = !surrender; raised = 0; pointing = false; stopInspect();
                Sfx.play(p.level(), p.position().add(0, 1, 0), "player.swap", 0.3f, surrender ? 0.8f : 0.9f);
                return true;
            }
            case ATTACK -> { return true; }
            case SWAP -> {
                p.getInventory().selected = p.getInventory().selected == 0 ? 1 : 0;
                slotShow = 50; stopInspect();
                Sfx.play(p.level(), p.position().add(0, 1, 0), "player.swap", 0.35f, 0.97f + p.getRandom().nextFloat() * 0.06f);
                return true;
            }
            case USE -> {
                Target t = target(p, 1);
                if (t != null) { use(t); return true; }
                if (p.getMainHandItem().isEmpty()) pointing = true;
                else if (inspect == 0) { inspect = INSPECT_TAP; inspectHeld = true; inspected = p.getMainHandItem(); Sfx.play(p.level(), p.position().add(0, 1, 0), "player.inspect", 0.3f, 1); }
                else inspectHeld = true;
                return true;
            }
            default -> { return false; }
        }
    }

    @Override public void release(Action a, int ticks) { if (a == Action.USE) { pointing = false; inspectHeld = false; } }

    private void use(Target t) {
        boolean entity = t.hit instanceof EntityHitResult;
        PacketDistributor.sendToServer(new Payloads.Interact(ClientState.roundId, entity ? ((EntityHitResult) t.hit).getEntity().getId() : -1,
                entity ? BlockPos.ZERO : ((BlockHitResult) t.hit).getBlockPos(), entity ? Direction.UP : ((BlockHitResult) t.hit).getDirection(), t.hit.getLocation()));
        reach = 9;
        stopInspect();
    }

    private void stopInspect() { inspect = Math.min(inspect, 6); inspectHeld = false; }
    boolean pointing() { return pointing; }
    boolean surrendering() { return surrender; }
    boolean inspecting() { return inspect > 6; }

    void reset() { pointing = inspectHeld = surrender = false; inspect = reach = slotShow = 0; sentFlags = Payloads.Act.MOVING; inspected = ItemStack.EMPTY; }

    void tick(LocalPlayer p) {
        if (!active() || !p.getMainHandItem().isEmpty()) pointing = false;
        // The server needs a moment to take the item out of the hand; one that turns up later means the hands came down for it.
        if (surrender && (!active() || ++raised > 20 && !p.getMainHandItem().isEmpty())) surrender = false;
        if (reach > 0) reach--;
        if (slotShow > 0) slotShow--;
        if (inspect > 0) {
            if (!active() || !ItemStack.isSameItem(p.getMainHandItem(), inspected)) stopInspect();
            if (!inspectHeld || inspect > 10) inspect--;
        }
        int f = (Locomotor.moving() ? Payloads.Act.MOVING : 0) | (pointing ? Payloads.Act.POINT : 0) | (inspecting() ? Payloads.Act.INSPECT : 0) | (surrender ? Payloads.Act.SURRENDER : 0);
        if (f != sentFlags) { sentFlags = f; PacketDistributor.sendToServer(new Payloads.Intent((byte) f)); }
    }

    /** The usable thing under the crosshair, nearest first; walls in between hide it. */
    static @Nullable Target target(LocalPlayer p, float partial) {
        Vec3 eye = p.getEyePosition(partial), look = p.getViewVector(partial), end = eye.add(look.scale(Interactions.REACH));
        BlockHitResult block = p.level().clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, p));
        double limit = block.getType() == HitResult.Type.MISS ? Interactions.REACH * Interactions.REACH : eye.distanceToSqr(block.getLocation());
        ItemStack held = p.getMainHandItem();

        Entity best = null; Vec3 at = null; double bestD = limit + 1e-3;
        for (Entity e : p.level().getEntities(p, new AABB(eye, end).inflate(0.6), e -> e instanceof Interactive && !e.isRemoved())) {
            AABB box = e.getBoundingBox();
            // Small loose items get a little help, big machines none.
            box = box.inflate(Math.max(0.02, 0.16 - box.getSize() * 0.2));
            Vec3 h = box.contains(eye) ? eye : box.clip(eye, end).orElse(null);
            if (h == null) continue;
            double d = eye.distanceToSqr(h);
            if (d < bestD) { best = e; at = h; bestD = d; }
        }
        if (best != null) {
            EntityHitResult hit = new EntityHitResult(best, at);
            Component c = ((Interactive) best).prompt(p, held, hit);
            if (c != null) return new Target((Interactive) best, hit, c);
        }
        if (block.getType() == HitResult.Type.MISS) return null;
        Interactive i = Interactions.at(p.level(), block.getBlockPos());
        Component c = i == null ? null : i.prompt(p, held, block);
        return c == null ? null : new Target(i, block, c);
    }
}

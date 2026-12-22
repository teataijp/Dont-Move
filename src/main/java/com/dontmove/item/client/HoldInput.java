package com.dontmove.item.client;

import com.dontmove.api.Interactive;
import com.dontmove.api.Sfx;
import com.dontmove.client.CameraFx;
import com.dontmove.client.ClientState;
import com.dontmove.client.InputContext;
import com.dontmove.client.Inputs;
import com.dontmove.core.Form;
import com.dontmove.core.RoundPhase;
import com.dontmove.item.Gun;
import com.dontmove.item.ItemNet;
import com.dontmove.item.ItemNet.Act;
import com.dontmove.item.ItemNet.Req;
import com.dontmove.item.PropDef;
import com.dontmove.item.PropEntity;
import com.dontmove.item.PropItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Hands with something in them. The server decides everything; this only predicts what the own player should feel at once.
 * Firearm right click is a tap (use the target or inspect) or a hold (aim); releasing after aiming never uses anything.
 */
final class HoldInput implements InputContext {
    static final HoldInput INSTANCE = new HoldInput();
    /** 180 ms and 250 ms in client ticks. */
    private static final int AIM_TICKS = 4, THROW_TICKS = 5;
    private boolean aiming, charging, throwing;
    private float ready;
    private int lastSlot = -1;

    @Override public int priority() { return 300; }

    @Override public boolean active() {
        LocalPlayer p = Minecraft.getInstance().player;
        return p != null && ItemClient.station() && PropItem.def(p.getMainHandItem()) != null && p.getInventory().selected <= 1 && !p.isSpectator() && !ClientState.ghost
                && (ClientState.phase == RoundPhase.LOBBY || ClientState.living()) && ClientState.form(p.getUUID()) == Form.HUMAN
                && !ClientState.bodies.containsKey(p.getUUID()) && !ClientState.captures.containsKey(p.getUUID());
    }

    @Override public boolean press(Action a) {
        LocalPlayer p = Minecraft.getInstance().player; ItemStack s = p.getMainHandItem(); PropDef d = PropItem.def(s);
        if (d == null) return false;
        switch (a) {
            case ATTACK -> {
                if (throwing) { stopCharge(true); return true; }
                attack(p, s, d); return true;
            }
            case USE -> {
                if (d.gun()) return true; // tap or aim is decided by how long it is held
                if (targeting(p, s)) return false;
                inspect(p, d); return true;
            }
            case THROW -> { throwing = true; send(p, Req.CHARGE_ON); return true; }
            default -> { return false; }
        }
    }

    @Override public void hold(Action a, int ticks) {
        LocalPlayer p = Minecraft.getInstance().player; PropDef d = PropItem.def(p.getMainHandItem());
        if (d == null) return;
        if (a == Action.USE && d.gun() && ticks >= AIM_TICKS && !aiming) { aiming = true; send(p, Req.AIM_ON); HandAnim.play(p.getId(), Act.AIM_ON, d); Sfx.play(p.level(), p.getEyePosition(), "weapon.aim", .35f, 1); }
        if (a == Action.THROW && throwing && ticks >= THROW_TICKS && !charging) { charging = true; HandAnim.play(p.getId(), Act.CHARGE_ON, d); }
    }

    @Override public void release(Action a, int ticks) {
        LocalPlayer p = Minecraft.getInstance().player; if (p == null) return;
        PropDef d = PropItem.def(p.getMainHandItem());
        switch (a) {
            case ATTACK -> { if (d != null) send(p, Req.UP); }
            case USE -> {
                if (aiming) { lower(p, d); return; }
                if (d == null || !d.gun() || ticks >= AIM_TICKS || !active()) return;
                if (targeting(p, p.getMainHandItem())) delegate(); else inspect(p, d);
            }
            case THROW -> {
                if (!throwing) return;
                throwing = charging = false;
                if (d == null) return;
                boolean far = ticks >= THROW_TICKS;
                send(p, far ? Req.THROW : Req.DROP); HandAnim.play(p.getId(), far ? Act.THROW : Act.DROP, d);
            }
            default -> {}
        }
    }

    private void lower(LocalPlayer p, PropDef d) { aiming = false; send(p, Req.AIM_OFF); HandAnim.of(p.getId()).aiming = false; }
    private void stopCharge(boolean tell) { LocalPlayer p = Minecraft.getInstance().player; if (p == null) return; if (tell) send(p, Req.CHARGE_OFF); throwing = charging = false; HandAnim.of(p.getId()).charging = false; }

    /** Losing the item, the slot or the body ends every held action. */
    void tick(LocalPlayer p) {
        int slot = p.getInventory().selected; boolean on = active();
        if (slot != lastSlot || !on) { if (aiming) lower(p, null); if (throwing) stopCharge(on); lastSlot = slot; }
        if (!on && HandAnim.of(p.getId()).spraying) HandAnim.of(p.getId()).spraying = false;
    }
    void reset() { aiming = charging = throwing = false; ready = 0; lastSlot = -1; }
    boolean aiming() { return aiming; }

    private static void send(LocalPlayer p, Req r) { PacketDistributor.sendToServer(new ItemNet.Action(ClientState.roundId, r, p.getInventory().selected, p.getYRot(), p.getXRot())); }

    private static void inspect(LocalPlayer p, PropDef d) {
        HandAnim.State s = HandAnim.of(p.getId()); float t = HandAnim.now(0);
        if (t - s.inspect < 50 || t - s.eat < 26 && s.eat > 0) return;
        send(p, Req.INSPECT); HandAnim.play(p.getId(), Act.INSPECT, d);
    }

    /** Hands the tap to whichever lower context owns ordinary interaction. */
    private void delegate() {
        for (InputContext c : Inputs.contexts()) if (c.priority() < priority() && c.active() && c.press(Action.USE)) { c.release(Action.USE, 0); return; }
    }

    private void attack(LocalPlayer p, ItemStack s, PropDef d) {
        if (d.use.equals("calculator")) { send(p, Req.DOWN); Minecraft.getInstance().setScreen(new CalculatorScreen()); return; }
        send(p, Req.DOWN);
        HandAnim.State h = HandAnim.of(p.getId()); float t = HandAnim.now(HandAnim.partial());
        if (t < ready || t - h.equip < 4) return;
        Gun g = HandAnim.gun(s); Vec3 at = p.getEyePosition();
        if (g != null) {
            if (ClientState.ammo > 0) {
                ClientState.ammo--; ready = t + g.cadence;
                HandAnim.play(p.getId(), Act.FIRE, d); ItemFx.muzzle(p, g);
                Sfx.play(p.level(), at, g == Gun.SHOTGUN ? "weapon.shotgun_fire" : g == Gun.TASER ? "weapon.taser_fire" : "weapon.pistol_fire", g == Gun.TASER ? .9f : 1.6f, 1);
                float side = (p.getRandom().nextFloat() - .5f) * 2;
                if (g == Gun.SHOTGUN) { CameraFx.kick(6.5f, side * 1.4f); CameraFx.shake(.75f); } else if (g == Gun.DESERT_EAGLE) { CameraFx.kick(5f, side * 1.1f); CameraFx.shake(.5f); } else { CameraFx.kick(.9f, side * .3f); CameraFx.shake(.12f); }
            } else if (ClientState.ammo == 0) { ready = t + 6; HandAnim.play(p.getId(), Act.EMPTY, d); Sfx.play(p.level(), at, "weapon.empty_click", .7f, 1); }
        } else if (melee(d)) {
            ready = t + d.cooldown; HandAnim.play(p.getId(), Act.SWING, d);
            Sfx.play(p.level(), at, d.id.equals("knife") ? "weapon.knife_swing" : d.mass > 1.1 ? "item.swing_heavy" : "item.swing_light", .6f, 1);
        }
    }

    /** Uses that swing the object rather than operate it, as in the server's default branch. */
    static boolean melee(PropDef d) { return switch (d.use) { case "", "knife", "crowbar", "battery", "slap", "chicken", "mop" -> true; default -> false; }; }

    /** Is something usable under the crosshair? Mirrors the hands context closely enough to choose tap behaviour. */
    private static boolean targeting(LocalPlayer p, ItemStack held) {
        Vec3 eye = p.getEyePosition(), end = eye.add(p.getViewVector(1).scale(p.blockInteractionRange()));
        BlockHitResult b = p.level().clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, p));
        double limit = b.getType() == HitResult.Type.MISS ? 1e9 : eye.distanceToSqr(b.getLocation()) + 1e-3;
        for (Entity e : p.level().getEntities(p, new AABB(eye, end).inflate(.6), e -> e instanceof Interactive && !e.isRemoved())) {
            Vec3 h = e.getBoundingBox().inflate(e instanceof PropEntity ? .1 : .04).clip(eye, end).orElse(null);
            if (h != null && eye.distanceToSqr(h) < limit && ((Interactive) e).prompt(p, held, new EntityHitResult(e, h)) != null) return true;
        }
        if (b.getType() == HitResult.Type.MISS) return false;
        var st = p.level().getBlockState(b.getBlockPos());
        Interactive i = st.getBlock() instanceof Interactive x ? x : p.level().getBlockEntity(b.getBlockPos()) instanceof Interactive y ? y : null;
        return i != null && i.prompt(p, held, b) != null;
    }
}

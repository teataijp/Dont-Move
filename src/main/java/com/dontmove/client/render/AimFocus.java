package com.dontmove.client.render;

import com.dontmove.client.ClientState;
import com.dontmove.core.Form;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;

/** Depth of field while the use button is held with an item: firearms focus the target, everything else focuses the item in hand. */
final class AimFocus {
    private AimFocus() {}
    private static int held;
    private static float distance = 12;

    static void tick(Minecraft mc, LocalPlayer p) {
        boolean down = mc.screen == null && (mc.options.keyUse.isDown() || mc.mouseHandler.isRightPressed()) && !p.getMainHandItem().isEmpty()
                && mc.options.getCameraType().isFirstPerson() && ClientState.form(p.getUUID()) == Form.HUMAN && !ClientState.bodies.containsKey(p.getUUID()) && !ClientState.captures.containsKey(p.getUUID());
        held = down ? held + 1 : 0;
        if (held > 3 && firearm(p.getMainHandItem())) distance = (float) Math.max(2, target(p));
    }

    /** Distance to whatever is under the sights: the person first, then the wall behind. */
    private static double target(LocalPlayer p) {
        var eye = p.getEyePosition(); var look = p.getViewVector(1);
        double wall = p.pick(60, 1, false).getLocation().distanceTo(eye);
        var end = eye.add(look.scale(wall));
        var hit = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(p, eye, end, new net.minecraft.world.phys.AABB(eye, end).inflate(.5),
                e -> !e.isSpectator() && e.isPickable() && !ClientState.ghosts.contains(e.getUUID()), wall * wall);
        return hit == null ? wall : hit.getLocation().distanceTo(eye);
    }

    static void frame(LocalPlayer p) {
        if (held <= 3 || PostFx.focusRequested()) return;
        if (firearm(p.getMainHandItem())) PostFx.focus(distance, .45f, .55f); else PostFx.focus(1.1f, .25f, .85f);
    }

    private static boolean firearm(ItemStack s) {
        String n = BuiltInRegistries.ITEM.getKey(s.getItem()).getPath().toLowerCase(Locale.ROOT);
        return n.contains("shotgun") || n.contains("eagle") || n.contains("taser") || n.contains("pistol");
    }
}

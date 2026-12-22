package com.dontmove.station.client;

import com.dontmove.api.Services;
import com.dontmove.client.ClientState;
import com.dontmove.client.render.Dynamics;
import com.dontmove.core.RoundPhase;
import com.dontmove.station.CraneLoad;
import com.dontmove.station.Hazards;
import com.dontmove.station.MachineClock;
import com.dontmove.station.StationBlocks;
import com.dontmove.station.StationModule;
import com.dontmove.station.deck.Deck;
import com.dontmove.station.deck.Hazard;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.concurrent.CompletableFuture;

/** Client side of this module: machinery renderers, jets and the local player's push from fans and jets. */
public final class StationClient {
    private static volatile Deck deck;
    private StationClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerBlockEntityRenderer(StationBlocks.FIXTURE.get(), c -> new FixtureRenderer());
            e.registerEntityRenderer(StationModule.CRANE.get(), CraneRenderer::new);
        });
        // the layout is built off-thread once, long before anything needs it
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingIn e) -> { if (deck == null) CompletableFuture.runAsync(() -> deck = Deck.get()); });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick(Minecraft.getInstance()));
    }

    /** Null until the background build finishes. */
    static Deck deck() { return deck; }

    private static void tick(Minecraft mc) {
        LocalPlayer me = mc.player; Deck d = deck; if (me == null || mc.level == null || d == null || mc.isPaused() || !Services.station.isStation(mc.level)) return;
        long clock = MachineClock.now(mc.level); RandomSource r = mc.level.random; var cam = mc.gameRenderer.getMainCamera().getPosition();
        boolean live = ClientState.phase == RoundPhase.ACTIVE && ClientState.living() && !ClientState.bodies.containsKey(me.getUUID());
        for (Hazard h : d.hazards) {
            if (!h.near(cam.x, cam.y, cam.z, 40)) continue; boolean on = h.active(clock), warn = h.warning(clock);
            if (on || warn) jets(mc, h, on, r);
            if (on && h.near(cam.x, cam.y, cam.z, 18)) { // arcs flicker blue, flames amber
                if (h.kind == Hazard.Kind.ARC && r.nextInt(3) > 0) Dynamics.light(new Vec3(h.cx(), h.cy(), h.cz()), 0x8FC8FF, 6, .35f + r.nextFloat() * .5f, .1f);
                else if (h.kind == Hazard.Kind.INCINERATOR && clock % 2 == 0) Dynamics.light(new Vec3(h.cx(), h.cy(), h.cz()), 0xFF8A3A, 6, .45f + r.nextFloat() * .2f, .22f);
            }
            if (on && live && !me.isSpectator() && Hazards.push(h.kind) && Hazards.hits(h, me.getBoundingBox(), clock)) me.push(h.dx * .55, me.onGround() ? Math.min(.05, h.dy * .3) : 0, h.dz * .55);
        }
    }

    private static void jets(Minecraft mc, Hazard h, boolean on, RandomSource r) {
        ParticleOptions p; int n; double s = 1;
        switch (h.kind) {
            case STEAM -> { p = ParticleTypes.CLOUD; n = on ? 5 : r.nextInt(3) / 2; }
            case WATER -> { p = on ? ParticleTypes.SPLASH : ParticleTypes.DRIPPING_WATER; n = on ? 14 : 1; }
            case FAN -> { p = ParticleTypes.CLOUD; n = on ? r.nextInt(3) / 2 : 0; }
            case ARC -> { p = ParticleTypes.ELECTRIC_SPARK; n = on ? 6 : r.nextInt(3) / 2; }
            case HEAT -> { p = on ? ParticleTypes.SMALL_FLAME : ParticleTypes.SMOKE; n = r.nextInt(on ? 3 : 6) == 0 ? 1 : 0; }
            case INCINERATOR -> { p = on ? ParticleTypes.FLAME : ParticleTypes.SMOKE; n = on ? 3 : 1; }
            default -> { return; }
        }
        for (int i = 0; i < n; i++) {
            // jets start at the upwind face and travel through the volume
            double x = h.x0 + r.nextDouble() * (h.x1 - h.x0), y = h.y0 + r.nextDouble() * (h.y1 - h.y0), z = h.z0 + r.nextDouble() * (h.z1 - h.z0), vx = 0, vy = 0, vz = 0;
            if (Hazards.push(h.kind)) {
                if (Math.abs(h.dx) > Math.abs(h.dz)) { if (h.kind != Hazard.Kind.WATER) x = h.dx > 0 ? h.x0 : h.x1; } else if (h.kind != Hazard.Kind.WATER) z = h.dz > 0 ? h.z0 : h.z1;
                y = h.y0 + .5 + r.nextDouble(); vx = h.dx * 1.4 * s; vy = .02; vz = h.dz * 1.4 * s;
            } else if (h.kind == Hazard.Kind.ARC) { vx = (r.nextDouble() - .5) * .3; vy = (r.nextDouble() - .5) * .3; vz = (r.nextDouble() - .5) * .3; }
            mc.level.addParticle(p, x, y, z, vx, vy, vz);
        }
    }
}

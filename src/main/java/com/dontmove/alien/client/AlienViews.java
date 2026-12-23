package com.dontmove.alien.client;

import com.dontmove.alien.AlienBody;
import com.dontmove.alien.AlienNet;
import com.dontmove.alien.AlienNet.*;
import com.dontmove.alien.Grip;
import com.dontmove.alien.VentPath;
import com.dontmove.api.Services;
import com.dontmove.api.Sfx;
import com.dontmove.client.CameraFx;
import com.dontmove.client.ClientState;
import com.dontmove.core.Form;
import com.dontmove.core.SurfaceBasis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import javax.annotation.Nullable;

import java.util.*;

/** Client mirror of every body the alien module touches. Main thread only, except the hitbox lookup. */
public final class AlienViews {
    private static final Map<UUID, AlienView> VIEWS = new java.util.concurrent.ConcurrentHashMap<>();
    /** Victims being carried and where they were last drawn. */
    private static final Map<UUID, Vec3> CARRIED = new HashMap<>();
    static boolean station;
    /** Private to this alien: lunge, grab, stab, sweep, listen, form. */
    static final int[] timers = new int[6], timerSpan = new int[6];
    static int denied, meter, meterSide;

    private AlienViews() {}

    public static @Nullable AlienView get(UUID id) { return VIEWS.get(id); }
    /** Swimming tilt of a human figure: 0 on its way through a grate, 1 in a duct, -1 everywhere else. */
    public static float lying(UUID id) { AlienView v = VIEWS.get(id); return v == null || v.creature() ? -1 : v.passage() != null ? 0 : v.vent ? 1 : -1; }
    static AlienView of(UUID id) { return VIEWS.computeIfAbsent(id, AlienView::new); }
    static @Nullable AlienView me() { LocalPlayer p = Minecraft.getInstance().player; return p == null ? null : VIEWS.get(p.getUUID()); }
    static boolean local(UUID id) { LocalPlayer p = Minecraft.getInstance().player; return p != null && p.getUUID().equals(id); }
    /** True when this body is drawn (at least partly) as the Clapper. */
    public static boolean clapper(UUID id) { AlienView v = VIEWS.get(id); return v != null && v.form != Form.HUMAN; }
    /** 0 human to 1 creature while changing in either direction, -1 otherwise. */
    public static float progress(UUID id) {
        AlienView v = VIEWS.get(id);
        if (v == null || !v.transition()) return -1;
        float k = Math.min(1, v.formTime(Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false)) / com.dontmove.core.MorphRules.TRANSITION);
        return v.form == Form.MORPHING ? k : 1 - k;
    }
    public static boolean onStation() { return station; }
    /** Players that exist only in a menu (results line-up). Stalker keeps their form and draws them itself. */
    private static final Set<UUID> STAND_INS = new HashSet<>();
    public static void standIn(UUID id, boolean on) { if (on) STAND_INS.add(id); else STAND_INS.remove(id); }
    /** True when the station, not Stalker, decides the form of this player. */
    public static boolean rules(UUID id) { return station && !STAND_INS.contains(id); }

    static AlienBody.Mode mode(UUID id) {
        AlienView v = VIEWS.get(id);
        if (v == null || !v.creature()) return AlienBody.Mode.NONE;
        return v.surface != null ? AlienBody.Mode.SURFACE : (v.path == null ? v.vent : v.path.low(v.pathTick)) ? AlienBody.Mode.VENT : AlienBody.Mode.STAND;
    }

    static void clear() {
        LocalPlayer p = Minecraft.getInstance().player;
        AlienView me = me();
        if (p != null && me != null && me.forcedPose != null) p.setForcedPose(null);
        for (AlienView v : VIEWS.values()) if (p != null && p.level().getPlayerByUUID(v.id) instanceof Player q) q.noCulling = false;
        VIEWS.clear(); CARRIED.clear();
        Arrays.fill(timers, 0);
        denied = meter = 0;
        AlienVision.clear();
        AlienInput.drop();
    }

    static void handle(CustomPacketPayload m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        switch (m) {
            case FormMsg f -> {
                Form form = Form.values()[f.form()];
                if (form == Form.HUMAN) ClientState.forms.remove(f.id()); else ClientState.forms.put(f.id(), form);
                AlienView v = of(f.id());
                adopt(v, form);
                v.formTick = f.age();
            }
            case MotionMsg x -> {
                AlienView v = of(x.id());
                boolean mine = local(x.id());
                if (x.mode() == 1) {
                    SurfaceBasis b = new SurfaceBasis(new Vector3d(Math.round(x.ux()), Math.round(x.uy()), Math.round(x.uz())), new Vector3d(x.hx(), x.hy(), x.hz()));
                    if (mine) { if (x.snap()) AlienInput.attach(x.pos(), b); }
                    else { v.surface = b; v.startTurn(); }
                } else {
                    if (mine) {
                        AlienInput.leave();
                        Player p = player(x.id());
                        if (x.snap() && p != null && p.position().distanceToSqr(x.pos()) > 1) p.setPos(x.pos());
                    } else if (v.surface != null) { v.startTurn(); v.surface = null; }
                    v.vent = x.mode() == 2;
                    v.tail = -1;
                }
                resize(v);
            }
            case ActMsg a -> act(of(a.id()), Act.values()[a.act()]);
            case CaptureMsg c -> {
                UUID old = c.alien().equals(AlienNet.NOBODY) ? ClientState.captures.remove(c.victim()) : ClientState.captures.put(c.victim(), c.alien());
                if (old != null && VIEWS.get(old) instanceof AlienView v) v.holding = null;
                CARRIED.remove(c.victim());
                if (!c.alien().equals(AlienNet.NOBODY)) {
                    AlienView v = of(c.alien());
                    v.holding = c.victim();
                    if (v.act == Act.GRAB) v.act = null;
                    if (local(c.victim())) { meter = 0; CameraFx.shake(0.8f); }
                }
            }
            case PathMsg p -> {
                AlienView v = of(p.id());
                if (p.path().kind() == VentPath.Kind.TAIL) { v.leaving = p.path(); return; }
                if (local(p.id())) AlienInput.leave();
                v.surface = null;
                v.path = p.path();
                v.pathTick = 0;
                v.tail = -1;
                v.placed = null;
                resize(v);
            }
            case MeterMsg x -> { meter = x.progress(); meterSide = x.last(); }
            case TimersMsg x -> {
                for (int i = 0; i < 6 && i < x.left().length; i++) {
                    if (x.left()[i] > timers[i] + 5 || timers[i] == 0) timerSpan[i] = Math.max(1, x.left()[i]);
                    timers[i] = x.left()[i];
                }
                if (x.denied()) { denied = 12; if (mc.player != null) Sfx.play(mc.level, mc.player.getEyePosition(), "alien.denied", 0.35f, 1); }
            }
            default -> {}
        }
    }

    private static void act(AlienView v, Act a) {
        boolean mine = local(v.id);
        switch (a) {
            case LISTEN -> { v.listening = true; if (mine) ClientState.listenTicks = 100; }
            case LISTEN_END -> { v.listening = false; if (mine) ClientState.listenTicks = 0; return; }
            case CANCEL -> { v.act = null; v.tail = -1; return; }
            case TAIL_OUT -> { v.tail = 0; Player p = player(v.id); v.tailVent = p == null || com.dontmove.alien.Vents.below(p) == null ? -1 : com.dontmove.alien.Vents.below(p).index(); return; }
            case STAGGER -> { if (mine) CameraFx.shake(1); }
            case HURT -> { if (mine) CameraFx.shake(0.4f); }
            case LAND -> { if (mine) CameraFx.landing = Math.max(CameraFx.landing, 0.8f); }
            default -> {}
        }
        v.perform(a);
    }

    static @Nullable Player player(UUID id) { var l = Minecraft.getInstance().level; return l == null ? null : l.getPlayerByUUID(id); }

    private static void adopt(AlienView v, Form f) {
        if (v.form == f) return;
        v.form = f;
        v.formTick = 0;
        if (f == Form.HUMAN) { v.act = null; v.listening = false; v.holding = null; v.surface = null; if (local(v.id)) { AlienInput.drop(); ClientState.listenTicks = 0; } }
        Player p = player(v.id);
        if (p != null) p.noCulling = f != Form.HUMAN;
        resize(v);
    }

    static void resize(AlienView v) { Player p = player(v.id); if (p != null) p.refreshDimensions(); }

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        boolean on = mc.level != null && mc.player != null && Services.station.isStation(mc.level);
        if (!on) { if (station) { station = false; clear(); } return; }
        station = true;
        if (mc.isPaused()) return;
        // other modules (results line-up) may stage forms by writing ClientState.forms alone
        for (var e : ClientState.forms.entrySet()) if (!VIEWS.containsKey(e.getKey())) of(e.getKey());
        for (AlienView v : VIEWS.values()) adopt(v, ClientState.form(v.id));
        for (int i = 0; i < 6; i++) if (timers[i] > 0) timers[i]--;
        if (denied > 0) denied--;
        if (ClientState.listenTicks > 0) ClientState.listenTicks--;
        for (AlienView v : VIEWS.values()) tick(mc, v);
        carry(mc);
        AlienVision.tick(mc);
        VIEWS.values().removeIf(v -> v.form == Form.HUMAN && v.path == null && !v.vent && v.forcedPose == null && v.holding == null && v.actTick > 40);
    }

    private static void tick(Minecraft mc, AlienView v) {
        v.formTick++; v.actTick++; v.lowChanged++;
        if (v.tail >= 0) v.tail++;
        Player p = mc.level.getPlayerByUUID(v.id);
        if (p == null) return;
        if (v.path != null) {
            Vec3 at = v.path.at(++v.pathTick);
            impose(p, v.placed == null ? p.position() : v.placed, at);
            v.placed = at;
            if (v.pathTick >= v.path.ticks()) { v.vent = v.path.kind() == VentPath.Kind.ENTER; v.path = null; v.placed = null; v.startTurn(); }
            resize(v);
        }
        if (p == mc.player) {
            Pose want = v.creature() ? null : v.path != null ? Pose.STANDING : v.vent ? Pose.SWIMMING : null;
            if (want != v.forcedPose) { v.forcedPose = want; p.setForcedPose(want); if (want != null) p.setPose(want); }
        }
        boolean low = v.surface != null || v.vent && v.path == null || p.getPose() == Pose.CROUCHING || p.getPose() == Pose.SWIMMING;
        if (low != v.low) { v.low = low; v.lowChanged = 0; }
        Vec3 now = p.position();
        v.speed = v.last == null ? 0 : v.last.distanceTo(now);
        if (v.speed > 2) v.speed = 0;
        v.last = now;
        if (v.creature() && (p.onGround() || v.surface != null) && (v.stride += v.speed) > (v.low ? 0.8 : 1.35)) {
            v.stride = 0;
            boolean duct = v.vent && v.path == null;   // same reach as crawling anywhere else, but it sounds like sheet metal
            Sfx.play(mc.level, now, duct ? "alien.vent_move" : v.low ? "alien.crawl_step" : "alien.step", duct ? 0.35f : v.low ? 0.5f : 0.8f, 0.92f + p.getRandom().nextFloat() * 0.16f);
        }
    }

    /** Victims hang from the carrier's hands on every client, so nobody sees network jitter between the two. */
    private static void carry(Minecraft mc) {
        for (AlienView v : VIEWS.values()) if (v.holding != null && !v.id.equals(ClientState.captures.get(v.holding))) { CARRIED.remove(v.holding); v.holding = null; }
        for (var e : ClientState.captures.entrySet()) {
            Player victim = mc.level.getPlayerByUUID(e.getKey()), alien = mc.level.getPlayerByUUID(e.getValue());
            if (victim == null || alien == null) continue;
            AlienView v = of(e.getValue());
            v.holding = e.getKey();
            Vec3 at = Grip.feet(alien, alien.position(), alien.getYHeadRot(), v.throwTick());
            impose(victim, CARRIED.getOrDefault(e.getKey(), victim.position()), at);
            CARRIED.put(e.getKey(), at);
        }
    }

    private static void impose(Player p, Vec3 from, Vec3 to) {
        p.setPos(to);
        p.xo = p.xOld = from.x; p.yo = p.yOld = from.y; p.zo = p.zOld = from.z;
        p.setDeltaMovement(Vec3.ZERO);
        p.resetFallDistance();
    }
}

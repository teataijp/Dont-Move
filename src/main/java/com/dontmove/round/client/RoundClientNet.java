package com.dontmove.round.client;

import com.dontmove.api.Sfx;
import com.dontmove.client.ClientState;
import com.dontmove.core.RoundPhase;
import com.dontmove.round.Ghosts;
import com.dontmove.round.RoundEngine;
import com.dontmove.round.RoundNet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.List;

/** Payload handlers, the local clock and requests. Main thread only. */
public final class RoundClientNet {
    /** Counts down between corrections in REVEAL and RESULTS. */
    static int phaseLeft;
    /** Ticks since this client entered the phase. */
    static int phaseAge;
    static boolean participant;
    private static boolean announced;
    /** Ticks since the round was decided; also right for somebody who joined in between. */
    static int verdictAge() { return results == null ? 0 : Math.max(0, RoundEngine.verdict(results.cause()) + RoundEngine.RESULT_TICKS - phaseLeft); }
    /** Ticks since the results page itself came up, negative while the winners are announced. */
    static int resultsAge() { return results == null ? 0 : RoundEngine.RESULT_TICKS - phaseLeft; }
    static @Nullable RoundNet.Results results;
    static @Nullable RoundNet.Panel panel;
    private static @Nullable Boolean hudWasHidden;

    private RoundClientNet() {}

    public static void state(RoundNet.State s) {
        RoundPhase old = ClientState.phase;
        boolean entered = old != s.phase() || !ClientState.station;
        if (ClientState.roundId != s.roundId() || s.phase() == RoundPhase.LOBBY) {
            ClientState.role = null;
            ClientState.fellowAliens.clear();
            if (s.phase() != RoundPhase.RESULTS) endResults();
        }
        ClientState.station = true;
        ClientState.phase = s.phase();
        ClientState.roundId = s.roundId();
        ClientState.activeTicks = s.activeTicks();
        ClientState.remainingTicks = s.remaining();
        ClientState.lockTicks = s.lockTicks();
        ClientState.alive = s.alive();
        ClientState.ghost = s.ghost();
        ClientState.trial = s.trial();
        ClientState.host = s.host();
        participant = s.participant();
        phaseLeft = s.phaseLeft();
        if (!s.ghost()) ClientState.ghosts.clear();
        if (!s.alive() || s.phase() == RoundPhase.RESULTS) ClientState.fellowAliens.clear();
        if (entered) {
            phaseAge = 0;
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof HostScreen && s.phase() != RoundPhase.LOBBY || mc.screen instanceof ObserverScreen || fullscreen() && mc.screen != null) mc.setScreen(null);
            if (s.phase() == RoundPhase.REVEAL && participant) sound("round.reveal", 1);
        }
    }

    public static void role(RoundNet.OwnRole r) { if (r.roundId() == ClientState.roundId) ClientState.role = r.role(); }

    public static void fellows(RoundNet.Fellows f) {
        if (f.roundId() != ClientState.roundId) return;
        ClientState.fellowAliens.clear();
        ClientState.fellowAliens.addAll(f.aliens());
    }

    public static void ghosts(RoundNet.Ghosts g) { ClientState.ghosts.clear(); ClientState.ghosts.addAll(g.ghosts()); }
    public static void results(RoundNet.Results r) { endResults(); results = r; Lineup.build(r); }
    private static void endResults() { results = null; Lineup.clear(); }

    public static void panel(RoundNet.Panel p) {
        panel = p;
        Minecraft mc = Minecraft.getInstance();
        if (p.open() && ClientState.phase == RoundPhase.LOBBY && mc.screen == null) mc.setScreen(new HostScreen());
        if (mc.screen instanceof HostScreen h) h.refreshed(p);
    }

    public static void leaderboard(RoundNet.Leaderboard l) { if (!fullscreen()) Minecraft.getInstance().setScreen(new LeaderboardScreen(l)); }

    /** Phases whose presentation covers the whole view and takes the controls away. */
    static boolean fullscreen() {
        return ClientState.station && switch (ClientState.phase) {
            case PREPARING, REVEAL -> participant || ClientState.phase == RoundPhase.PREPARING;
            case RESULTS, RESETTING -> true;
            default -> false;
        };
    }

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !ClientState.station || mc.isPaused()) return;
        phaseAge++;
        if (ClientState.phase == RoundPhase.RESULTS && !announced && verdictAge() >= RoundEngine.CLOSE_TICKS) { announced = true; sound("round.results", 1); }
        if (ClientState.phase != RoundPhase.RESULTS) announced = false;
        Docking.tick(mc);
        if (phaseLeft > 0) phaseLeft--;
        if (ClientState.phase == RoundPhase.ACTIVE) {
            ClientState.activeTicks++;
            if (ClientState.remainingTicks > 0) ClientState.remainingTicks--;
            if (ClientState.remainingTicks <= 200 && ClientState.remainingTicks > 0 && ClientState.remainingTicks % 20 == 0) sound("round.last_seconds", 1);
        }
        // A hidden HUD must not swallow the role or the results; F1 comes back afterwards.
        if (fullscreen()) { if (hudWasHidden == null) hudWasHidden = mc.options.hideGui; mc.options.hideGui = false; }
        else if (hudWasHidden != null) { mc.options.hideGui = hudWasHidden; hudWasHidden = null; }
        Lineup.tick();
        RoundHud.tick();
    }

    static void disconnected() {
        if (hudWasHidden != null) { Minecraft.getInstance().options.hideGui = hudWasHidden; hudWasHidden = null; }
        endResults();
        Docking.reset();
        panel = null; participant = false; phaseLeft = phaseAge = 0;
        ClientState.reset();
    }

    static void init() { Ghosts.client = ClientState.ghosts; }

    static void send(RoundNet.Op op) { send(op, "", 0); }
    static void send(RoundNet.Op op, String arg, double value) {
        if (Minecraft.getInstance().getConnection() != null) PacketDistributor.sendToServer(new RoundNet.Action(ClientState.roundId, op, arg, value));
    }

    static void sound(String name, float pitch) { Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(Sfx.event(name), pitch)); }
}

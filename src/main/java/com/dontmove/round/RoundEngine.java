package com.dontmove.round;

import com.dontmove.DontMove;
import com.dontmove.api.*;
import com.dontmove.core.*;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/** The server-side round state machine. Everything runs on the server thread. */
public final class RoundEngine implements RoundService {
    public static final int REVEAL_TICKS = 60, REVEAL_CAP = 240, REVEAL_FADE = 6, RESULT_TICKS = 200, CLOSE_TICKS = 24, VERDICT_TICKS = 100, MAX_PLAYERS = 12;
    private static final int CLOCK_CORRECTION = 100;
    /** How long the screen is black before the results: the fade, then the winners. A trial somebody left has none. */
    public static int verdict(Victory.Cause c) { return c.winner == null ? CLOSE_TICKS : VERDICT_TICKS; }

    private final SecureRandom random = new SecureRandom();
    private MinecraftServer server;
    private ServerLevel level;
    private RecordStore store = new RecordStore(null);
    private ExecutorService writer;
    private boolean station, saveSoon;
    /** Set when the server is going away: departures are then not deaths and nothing more is recorded. */
    private volatile boolean stopping;

    private RoundPhase phase = RoundPhase.LOBBY;
    private int phaseLeft, activeTicks, step, tick;
    private RoundSettings frozen = RoundSettings.DEFAULT;
    private boolean trial, checkPending;
    private final LinkedHashMap<UUID, Participant> participants = new LinkedHashMap<>();
    private List<UUID> roster = List.of();
    private final Map<UUID, Vec3> seats = new HashMap<>();
    /** Participants whose client has drawn its surroundings this round. */
    private final Set<UUID> ready = new HashSet<>();
    private final List<CorpseEntity> corpses = new ArrayList<>();
    private @Nullable RoundNet.Results results;

    /** Connection order: the first entry has been connected longest. */
    private final LinkedHashSet<UUID> connected = new LinkedHashSet<>();
    private @Nullable UUID host;
    private final Set<UUID> panels = new HashSet<>();

    // ---- RoundService

    @Override public RoundPhase phase() { return phase; }
    @Override public int roundId() { return store.roundId; }
    @Override public RoundSettings settings() { return phase == RoundPhase.LOBBY ? store.settings : frozen; }
    @Override public int activeTicks() { return activeTicks; }
    @Override public int remainingTicks() { return phase == RoundPhase.ACTIVE || phase == RoundPhase.RESULTS ? Math.max(0, frozen.durationTicks() - activeTicks) : phase == RoundPhase.LOBBY ? 0 : frozen.durationTicks(); }
    @Override public @Nullable Participant participant(UUID id) { return participants.get(id); }
    @Override public Collection<Participant> participants() { return Collections.unmodifiableCollection(participants.values()); }
    @Override public boolean isLiving(ServerPlayer p) {
        if (phase != RoundPhase.ACTIVE) return false;
        Participant q = participants.get(p.getUUID());
        return q != null && q.alive && q.connected;
    }
    @Override public boolean isGhost(UUID id) { return Ghosts.SERVER.contains(id); }
    @Override public boolean isTrial() { return trial; }
    @Override public @Nullable UUID host() { return host; }
    @Override public void stat(@Nullable UUID id, Stat s, double amount) {
        if (phase != RoundPhase.ACTIVE || id == null || !Double.isFinite(amount)) return;
        Participant p = participants.get(id);
        if (p != null) p.add(s, amount);
    }

    RecordStore store() { return store; }
    boolean station() { return station; }
    MinecraftServer server() { return server; }
    boolean inPlay() { return phase == RoundPhase.PREPARING || phase == RoundPhase.REVEAL || phase == RoundPhase.ACTIVE; }

    // ---- server lifecycle

    void serverStarted(MinecraftServer s) {
        clearSession();
        server = s; level = s.overworld(); station = Services.station.isStation(level); stopping = false;
        if (!station) return;
        store = RecordStore.load(s.getWorldPath(LevelResource.ROOT).resolve("data").resolve("dontmove").resolve("records.json"));
        if (store.problem != null) DontMove.LOG.warn("Don't Move records {}", store.problem);
        writer = Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "dontmove-records"); t.setDaemon(true); return t; });
        WorldRules.prepareWorld(s, level);
        if (store.dirty) {
            DontMove.LOG.info("Restoring the station after an interrupted round");
            safe("item cleanup", () -> Services.items.clearAll(level));
            safe("task cleanup", () -> Services.tasks.clear(level));
            safe("station restore", () -> Services.station.use(level, Layout.get(store.settings.getInt(Setting.MAP))));
            store.dirty = false;
            save();
        } else safe("station check", () -> Services.station.use(level, Layout.get(store.settings.getInt(Setting.MAP)))); // also brings a world made by an older version up to date
        safe("lobby opening", () -> Services.lobby.open(level));
    }

    /** Puts the station the settings ask for outside the window. */
    private void map() {
        Layout want = Layout.get(store.settings.getInt(Setting.MAP));
        if (want != Layout.now()) safe("station change", () -> Services.station.use(level, want));
    }

    void closing() { stopping = true; }

    void serverStopped() {
        stopping = true;
        if (writer != null) {
            save();
            writer.shutdown();
            try { if (!writer.awaitTermination(10, TimeUnit.SECONDS)) DontMove.LOG.error("Don't Move records were not written in time"); }
            catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            writer = null;
        }
        clearSession();
        server = null; level = null; station = false;
    }

    private void clearSession() {
        phase = RoundPhase.LOBBY; participants.clear(); roster = List.of(); seats.clear(); ready.clear(); corpses.clear(); Ghosts.SERVER.clear();
        connected.clear(); panels.clear(); profiles.clear(); host = null; results = null; activeTicks = phaseLeft = step = 0; closing = trial = checkPending = saveSoon = false;
        frozen = RoundSettings.DEFAULT; store = new RecordStore(null);
    }

    private void save() {
        saveSoon = false;
        if (writer == null) return;
        String json = store.toJson();
        RecordStore target = store;
        writer.execute(() -> { try { target.write(json); } catch (Exception e) { DontMove.LOG.error("Could not write Don't Move records", e); } });
    }

    private static boolean safe(String what, Runnable r) {
        try { r.run(); return true; }
        catch (RuntimeException | LinkageError e) { DontMove.LOG.error("Don't Move: {} failed", what, e); return false; }
    }

    // ---- presence

    void login(ServerPlayer p) {
        if (!station) return;
        UUID id = p.getUUID();
        if (!connected.contains(id) && connected.size() >= MAX_PLAYERS) { p.connection.disconnect(WorldRules.FULL); return; }
        connected.remove(id);
        connected.add(id);
        if (host == null) host = id;
        Participant q = participants.get(id);
        if (q != null) q.connected = true;
        p.getInventory().clearContent();
        neutral(p);
        toShuttle(p);
        sendState(p);
        if (phase == RoundPhase.RESULTS && results != null) Net.to(p, results);
        audiences();
        refreshPanels();
    }

    void logout(ServerPlayer p) {
        if (!station) return;
        UUID id = p.getUUID();
        if (!connected.remove(id)) return;
        panels.remove(id);
        if (stopping) return;
        Participant q = participants.get(id);
        if (q != null) {
            if (q.alive && (phase == RoundPhase.REVEAL || phase == RoundPhase.ACTIVE)) die(p, q, Hit.of(0, DamageKind.DISCONNECT, null));
            else if (phase == RoundPhase.PREPARING) q.alive = false;
            q.connected = false;
        }
        if (Ghosts.SERVER.remove(id)) sendGhosts();
        if (id.equals(host)) {
            host = connected.isEmpty() ? null : connected.iterator().next();
            sendStates();
        }
        audiences();
        refreshPanels();
    }

    // ---- state machine

    @Override public @Nullable String start(MinecraftServer s, @Nullable UUID requester) {
        if (!station || s != server) return "This world is not the Don't Move station.";
        if (stopping) return "The server is closing.";
        if (phase != RoundPhase.LOBBY) return "A round is already running.";
        if (requester != null && !requester.equals(host)) return "Only the host can start.";
        roster = connected.stream().filter(id -> server.getPlayerList().getPlayer(id) != null).toList();
        if (roster.isEmpty()) return "Nobody is aboard.";
        frozen = store.settings;
        store.roundId++;
        store.dirty = true;
        save();
        activeTicks = 0; step = 0; results = null; checkPending = false;
        participants.clear();
        panels.clear();
        trial = roster.size() == 1;
        setPhase(RoundPhase.PREPARING, 0);
        return null;
    }

    private void setPhase(RoundPhase p, int left) {
        phase = p; phaseLeft = left;
        sendStates();
        audiences();
    }

    /** After every module has ticked: deaths of this tick first, then the clock. */
    void tick() {
        if (!station || stopping) return;
        tick++;
        for (ServerPlayer p : level.players()) if (p.getY() < 30) rescue(p);
        if (tick % 20 == 0) {
            for (ServerPlayer p : level.players()) WorldRules.upkeep(p, isGhost(p.getUUID()));
            if (phase == RoundPhase.LOBBY) refreshPanels();
        }
        if (saveSoon && tick % 100 == 0) save();
        switch (phase) {
            case LOBBY -> {}
            case PREPARING -> prepareStep();
            case REVEAL -> {
                for (var e : seats.entrySet()) {
                    ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
                    if (p != null && p.position().distanceToSqr(e.getValue()) > 0.36) p.connection.teleport(e.getValue().x, e.getValue().y, e.getValue().z, p.getYRot(), p.getXRot());
                }
                // Everyone is released together: once all clients can see the deck, or at the cap for those that never say so.
                if (phaseLeft > REVEAL_FADE && REVEAL_CAP - phaseLeft >= REVEAL_TICKS - REVEAL_FADE && allReady()) { phaseLeft = REVEAL_FADE; sendStates(); }
                if (--phaseLeft <= 0) { activeTicks = 0; seats.clear(); checkPending = true; setPhase(RoundPhase.ACTIVE, 0); }
            }
            case ACTIVE -> {
                if (checkPending) check(false, false);
                if (phase != RoundPhase.ACTIVE) return;
                activeTicks++;
                if (activeTicks >= frozen.durationTicks()) check(false, true);
                else if (activeTicks % CLOCK_CORRECTION == 0) sendStates();
            }
            case RESULTS -> { phaseLeft--; if (closing && results != null && phaseLeft <= RESULT_TICKS + verdict(results.cause()) - CLOSE_TICKS) reunite(); if (phaseLeft <= 0) { step = 0; setPhase(RoundPhase.RESETTING, 0); resetStep(); } }
            case RESETTING -> resetStep();
        }
    }

    private boolean allReady() {
        for (Participant q : participants.values()) if (q.alive && q.connected && !ready.contains(q.uuid)) return false;
        return true;
    }

    /** One piece of work per tick. Any failure returns everyone to a clean lobby and records nothing. */
    private void prepareStep() {
        try {
            switch (step++) {
                case 0 -> {
                    Services.body.clearAll(); Services.alien.clearAll(); Services.noise.clearAll(); Services.tasks.clear(level);
                    Services.items.clearAll(level); removeCorpses(); Services.lobby.close(level);
                }
                case 1 -> Services.station.reset(level);
                case 2 -> {
                    if (Services.station.rebuilding()) { step--; return; } // everyone boards a finished station
                    assignRoles();
                    Services.tasks.beginRound(level, random.nextLong(), frozen.getInt(Setting.OBJECTIVES));
                }
                case 3 -> Services.items.spawnRound(level, random.nextLong());
                default -> reveal();
            }
        } catch (RuntimeException | LinkageError e) {
            DontMove.LOG.error("Round preparation failed, returning to the lobby", e);
            abort();
        }
    }

    private void assignRoles() {
        List<UUID> present = roster.stream().filter(connected::contains).toList();
        if (present.isEmpty()) throw new IllegalStateException("everyone left during preparation");
        trial = present.size() == 1;
        Set<UUID> aliens = RoleDraw.draw(present, id -> { var pr = store.profiles.get(id); return pr == null ? 0 : pr.streak; },
                RoleDraw.alienCount(present.size(), frozen.getInt(Setting.ALIENS)), random::nextDouble);
        for (UUID id : present) {
            var pools = new HealthPools(frozen.get(Setting.HUMAN_HEALTH), frozen.get(Setting.CREATURE_HEALTH), frozen.ticks(Setting.REGEN_DELAY));
            Participant q = new Participant(id, server.getPlayerList().getPlayer(id).getGameProfile().getName(), aliens.contains(id) ? Role.ALIEN : Role.CITIZEN, pools);
            q.nextMorph = frozen.ticks(Setting.INITIAL_LOCK);
            participants.put(id, q);
        }
    }

    private void reveal() {
        List<StationService.Anchor> anchors = shuffled(Services.station.spawnAnchors());
        if (anchors.isEmpty()) throw new IllegalStateException("no atrium anchors");
        seats.clear();
        int i = 0;
        for (Participant q : participants.values()) {
            ServerPlayer p = server.getPlayerList().getPlayer(q.uuid);
            if (p == null || !q.alive) continue;
            var a = anchors.get(i++ % anchors.size());
            neutral(p);
            place(p, a);
            seats.put(q.uuid, a.pos());
            Net.to(p, new RoundNet.OwnRole(roundId(), q.role));
        }
        sendFellows();
        ready.clear();
        setPhase(RoundPhase.REVEAL, REVEAL_CAP);
        Ghosts.refresh(level);
    }

    private void abort() {
        cleanWorld();
        safe("station restore", () -> Services.station.reset(level));
        Component why = Component.translatable("round.dontmove.prepare_failed").withStyle(ChatFormatting.RED);
        for (ServerPlayer p : List.copyOf(level.players())) p.sendSystemMessage(why);
        enterLobby();
    }

    private void cleanWorld() {
        safe("ragdoll cleanup", Services.body::clearAll);
        safe("alien cleanup", Services.alien::clearAll);
        safe("noise cleanup", Services.noise::clearAll);
        safe("task cleanup", () -> Services.tasks.clear(level));
        safe("item cleanup", () -> Services.items.clearAll(level));
        removeCorpses();
        Ghosts.SERVER.clear();
        participants.clear();
        seats.clear();
        for (ServerPlayer p : List.copyOf(level.players())) { neutral(p); toShuttle(p); }
        Ghosts.refresh(level);
    }

    /** A reset step that fails is logged and skipped: a round may never stall here. */
    private void resetStep() {
        switch (step++) {
            case 0 -> cleanWorld();
            case 1 -> safe("station restore", () -> Services.station.reset(level));
            default -> enterLobby();
        }
    }

    private void enterLobby() {
        store.dirty = false;
        save();
        trial = false; results = null; activeTicks = 0; roster = List.of(); checkPending = false;
        safe("lobby opening", () -> Services.lobby.open(level));
        setPhase(RoundPhase.LOBBY, 0);
    }

    private void removeCorpses() {
        corpses.forEach(Entity::discard);
        corpses.clear();
        level.getEntities(RoundModule.CORPSE.get(), e -> true).forEach(Entity::discard);
    }

    // ---- victory

    private void check(boolean objectives, boolean timeUp) {
        checkPending = false;
        if (phase != RoundPhase.ACTIVE) return;
        int citizens = 0;
        for (Participant p : participants.values()) if (p.alive && !p.isAlien()) citizens++;
        Victory.Cause cause = Victory.resolve(objectives, citizens, timeUp);
        if (cause != null) finish(cause);
    }

    @Override public void onObjectiveCommitted(ResourceLocation task, Collection<UUID> contributors) {
        if (phase != RoundPhase.ACTIVE) return;
        // The task module has already credited the contributors. Deaths that were received before this commit are judged first.
        if (checkPending) check(false, false);
        if (phase != RoundPhase.ACTIVE) return;
        if (Services.tasks.allComplete()) check(true, false);
    }

    /** The single place a result is committed. */
    private void finish(Victory.Cause cause) {
        if (phase != RoundPhase.ACTIVE) return;
        phase = RoundPhase.RESULTS;
        List<Participant> all = List.copyOf(participants.values());
        for (Participant p : all) if (p.alive) p.stats.put(Stat.TICKS_SURVIVED, (double) activeTicks);
        List<Awards.Award> awards = cause == Victory.Cause.TRIAL_EXIT ? List.of()
                : Awards.pick(all.stream().map(p -> new Awards.Entry(p.role, p.alive, p.stats)).toList(), activeTicks, 5);
        List<RoundNet.Line> lines = new ArrayList<>();
        for (Participant p : all) lines.add(new RoundNet.Line(profiles.getOrDefault(p.uuid, new com.mojang.authlib.GameProfile(p.uuid, p.name)), p.role, p.alive, RoundNet.pack(p.stats)));
        results = new RoundNet.Results(roundId(), cause, trial, activeTicks, lines, awards.stream().map(a -> new RoundNet.Given(a.kind().ordinal(), a.player(), (float) a.value())).toList());
        if (!trial) {
            store.commit(new RecordStore.Round(roundId(), System.currentTimeMillis(), activeTicks, cause,
                    all.stream().map(p -> new RecordStore.Line(p.uuid, p.name, p.role, p.alive, new EnumMap<>(p.stats.isEmpty() ? Map.of(Stat.ROUNDS, 0.0) : p.stats))).toList(),
                    awards.stream().map(a -> new RecordStore.Given(a.kind().name(), all.get(a.player()).uuid)).toList()));
            save();
        }
        safe("noise cleanup", Services.noise::clearAll);
        // The world stands as it is until every screen is black, see reunite().
        closing = true;
        for (ServerPlayer p : List.copyOf(level.players())) Net.to(p, results);
        setPhase(RoundPhase.RESULTS, verdict(cause) + RESULT_TICKS);
        safe("shuttle board", () -> board(cause, all));
    }

    private boolean closing;
    @Override public boolean fading() { return closing && phase == RoundPhase.RESULTS; }

    /** Behind the black: everybody meets in the Atrium as ordinary people, on one voice channel while the results show. */
    private void reunite() {
        closing = false;
        safe("ragdoll cleanup", Services.body::clearAll);
        safe("alien cleanup", Services.alien::clearAll);
        Ghosts.SERVER.clear();
        List<StationService.Anchor> anchors = shuffled(Services.station.spawnAnchors());
        int i = 0;
        for (ServerPlayer p : List.copyOf(level.players())) {
            neutral(p);
            if (!anchors.isEmpty()) place(p, anchors.get(i++ % anchors.size()));
        }
        sendStates();
        audiences();
        Ghosts.refresh(level);
    }

    /** The physical previous-round board aboard the shuttle. */
    private void board(Victory.Cause cause, List<Participant> all) {
        String how = switch (cause) { case FINAL_OBJECTIVE -> "Every job finished"; case ALIENS_ELIMINATED -> "Every alien eliminated"; case CITIZENS_ELIMINATED -> "Every citizen eliminated"; case TIMEOUT -> "The clock ran out"; default -> "Systems trial"; };
        List<net.minecraft.network.chat.Component> out = new ArrayList<>();
        for (Participant p : all) out.add(net.minecraft.network.chat.Component.literal(p.name + (p.isAlien() ? " (alien)" : "") + "\t" + (p.alive ? "survived" : "lost")));
        com.dontmove.lobby.LobbyModule.showResults(level, net.minecraft.network.chat.Component.literal(how), out);
    }

    // ---- death

    /** Skins of everyone who took part, kept for the results even after they disconnect. */
    private final Map<UUID, com.mojang.authlib.GameProfile> profiles = new HashMap<>();

    void rememberSkin(ServerPlayer p) { profiles.put(p.getUUID(), p.getGameProfile()); }

    @Override public void onDeath(ServerPlayer p, Hit hit) {
        Participant q = participants.get(p.getUUID());
        if (phase == RoundPhase.ACTIVE && q != null && q.alive) die(p, q, hit);
    }

    private void die(ServerPlayer p, Participant q, Hit hit) {
        q.alive = false;
        UUID id = q.uuid;
        q.stats.put(Stat.TICKS_SURVIVED, (double) activeTicks);
        Participant killer = hit.attacker() == null || hit.attacker().equals(id) ? null : participants.get(hit.attacker());
        if (killer != null) killer.add(killer.isAlien() ? Stat.ELIMS_ALIEN : Stat.ELIMS_CITIZEN, 1);
        if (killer != null && q.victim != null && !q.victim.equals(killer.uuid)) killer.add(Stat.RESCUES, 1);
        Vec3 pelvis = Services.body.isRagdolled(id) ? Services.body.pelvis(id) : null;

        // First, so that somebody who dies inside a duct does not leave their items up there.
        safe("capture release", () -> Services.alien.release(id));
        safe("item drop", () -> Services.items.dropAll(p));
        if (q.form != Form.HUMAN) safe("form release", () -> Services.alien.forceRevert(p));
        // Read after the release: it brings someone who died in a duct or on a ceiling down to the floor.
        Vec3 at = pelvis != null ? pelvis : p.position();
        safe("ragdoll removal", () -> Services.body.clear(id));
        safe("task release", () -> Services.tasks.releaseAll(id));
        safe("noise flush", () -> Services.noise.flush(id));
        q.form = Form.HUMAN; q.locomotion = Locomotion.NORMAL; q.capturedBy = q.victim = null; q.bodySerial = -1;

        CorpseEntity c = CorpseEntity.place(level, at, p.getYRot(), p.getGameProfile(), level.random);
        if (level.addFreshEntity(c)) corpses.add(c);

        boolean leaving = hit.kind() == DamageKind.DISCONNECT;
        if (!leaving) becomeGhost(p);
        if (q.isAlien()) sendFellows();
        audiences();
        checkPending = true;
    }

    private void becomeGhost(ServerPlayer p) {
        neutral(p);
        Ghosts.SERVER.add(p.getUUID());
        WorldRules.ghostAbilities(p);
        Ghosts.refresh(level);
        if (participants.containsKey(p.getUUID())) Net.to(p, new RoundNet.Fellows(roundId(), List.of()));
        sendGhosts();
        sendState(p);
    }

    private void sendGhosts() {
        var payload = new RoundNet.Ghosts(List.copyOf(Ghosts.SERVER));
        for (ServerPlayer p : level.players()) if (Ghosts.SERVER.contains(p.getUUID())) Net.to(p, payload);
    }

    /** Each living alien learns the other living aliens. Nobody else is sent anything. */
    private void sendFellows() {
        for (Participant q : participants.values()) {
            if (!q.isAlien() || !q.alive || !q.connected) continue;
            ServerPlayer p = server.getPlayerList().getPlayer(q.uuid);
            if (p != null) Net.to(p, new RoundNet.Fellows(roundId(), participants.values().stream().filter(o -> o != q && o.isAlien() && o.alive).map(o -> o.uuid).toList()));
        }
    }

    // ---- placing players

    /** Strips every trace of the previous state from the vanilla player. */
    private void neutral(ServerPlayer p) {
        rememberSkin(p);
        p.stopRiding();
        p.stopUsingItem();
        p.closeContainer();
        p.removeAllEffects();
        p.clearFire();
        p.setTicksFrozen(0);
        p.resetFallDistance();
        p.setDeltaMovement(Vec3.ZERO);
        p.deathTime = 0;
        WorldRules.upkeep(p, false);
        WorldRules.plainAbilities(p);
    }

    private void place(ServerPlayer p, StationService.Anchor a) {
        p.teleportTo(level, a.pos().x, a.pos().y, a.pos().z, a.yaw(), 0);
        p.setYHeadRot(a.yaw());
        p.setDeltaMovement(Vec3.ZERO);
    }

    private void toShuttle(ServerPlayer p) {
        List<StationService.Anchor> anchors = Services.station.lobbyAnchors();
        if (anchors.isEmpty()) return;
        // Prefer the anchor furthest from other people so arrivals never stack.
        StationService.Anchor best = null; double bestD = -1;
        for (var a : anchors) {
            double d = Double.MAX_VALUE;
            for (ServerPlayer o : level.players()) if (o != p) d = Math.min(d, o.position().distanceToSqr(a.pos()));
            if (d > bestD) { bestD = d; best = a; }
        }
        place(p, best);
    }

    private void rescue(ServerPlayer p) {
        boolean aboard = isGhost(p.getUUID()) || participants.containsKey(p.getUUID()) && participants.get(p.getUUID()).alive && phase != RoundPhase.LOBBY;
        p.resetFallDistance();
        if (aboard && !Services.station.spawnAnchors().isEmpty()) place(p, shuffled(Services.station.spawnAnchors()).get(0));
        else toShuttle(p);
    }

    private List<StationService.Anchor> shuffled(List<StationService.Anchor> l) { var c = new ArrayList<>(l); Collections.shuffle(c, random); return c; }

    // ---- client sync

    private void audiences() { safe("voice refresh", Services.voice::refreshAudiences); }

    void sendState(ServerPlayer p) {
        Participant q = phase == RoundPhase.LOBBY ? null : participants.get(p.getUUID());
        Net.to(p, new RoundNet.State(phase, roundId(), activeTicks, remainingTicks(), settings().ticks(Setting.INITIAL_LOCK), phaseLeft,
                q == null || q.alive, isGhost(p.getUUID()), trial, p.getUUID().equals(host), q != null));
    }

    private void sendStates() { for (ServerPlayer p : level.players()) sendState(p); }

    // ---- requests

    void action(ServerPlayer p, RoundNet.Action a) {
        UUID id = p.getUUID();
        if (!station || stopping || !connected.contains(id)) return;
        if (a.op() == RoundNet.Op.CLOSE) { panels.remove(id); return; }
        if (a.roundId() != roundId()) { sendState(p); return; }
        switch (a.op()) {
            case OBSERVE -> {
                Participant q = participants.get(id);
                if (phase != RoundPhase.ACTIVE || isGhost(id) || q != null && q.alive) return;
                becomeGhost(p);
                place(p, shuffled(Services.station.spawnAnchors()).get(0));
                audiences();
                return;
            }
            case SHUTTLE -> {
                if (phase != RoundPhase.ACTIVE || !Ghosts.SERVER.remove(id)) return;
                neutral(p);
                toShuttle(p);
                Ghosts.refresh(level);
                Net.to(p, new RoundNet.Ghosts(List.of()));
                sendGhosts();
                sendState(p);
                audiences();
                return;
            }
            case READY -> { if (phase == RoundPhase.REVEAL && participants.containsKey(id)) ready.add(id); return; }
            case EXIT_TRIAL -> { if (phase == RoundPhase.ACTIVE && trial && participants.containsKey(id)) finish(Victory.Cause.TRIAL_EXIT); return; }
            default -> {}
        }
        if (phase != RoundPhase.LOBBY) return;
        if (a.op() == RoundNet.Op.OPEN) { panels.add(id); sendPanel(p, true, ""); return; }
        if (!a.op().host || !id.equals(host)) { if (panels.contains(id)) sendPanel(p, false, "notice.dontmove.not_host"); return; }
        String notice = switch (a.op()) {
            case SET -> {
                try { store.settings = store.settings.with(Setting.valueOf(a.arg()), a.value()); saveSoon = true; map(); }
                catch (IllegalArgumentException e) { yield "notice.dontmove.unknown_setting"; }
                yield "";
            }
            case RESET -> { store.settings = RoundSettings.DEFAULT.with(Setting.MAP, store.settings.get(Setting.MAP)); saveSoon = true; yield "notice.dontmove.defaults"; }
            case PRESET_SAVE -> {
                String n = RecordStore.presetName(a.arg());
                if (n == null) yield "notice.dontmove.preset_name";
                if (!store.savePreset(n, store.settings)) yield "notice.dontmove.preset_full";
                save();
                yield "notice.dontmove.preset_saved";
            }
            case PRESET_LOAD -> {
                RoundSettings s = store.presets.get(a.arg());
                if (s == null) yield "notice.dontmove.preset_missing";
                store.settings = s; saveSoon = true; map();
                yield "notice.dontmove.preset_loaded";
            }
            case PRESET_DELETE -> {
                if (store.presets.remove(a.arg()) == null) yield "notice.dontmove.preset_missing";
                save();
                yield "notice.dontmove.preset_deleted";
            }
            case TRANSFER -> {
                UUID to;
                try { to = UUID.fromString(a.arg()); } catch (IllegalArgumentException e) { yield "notice.dontmove.player_gone"; }
                if (!connected.contains(to)) yield "notice.dontmove.player_gone";
                host = to;
                sendStates();
                yield "notice.dontmove.host_moved";
            }
            case START -> { start(server, id); yield ""; }
            default -> "";
        };
        if (phase == RoundPhase.LOBBY) { refreshPanels(); if (!notice.isEmpty()) sendPanel(p, false, notice); }
    }

    private void refreshPanels() {
        if (phase != RoundPhase.LOBBY || panels.isEmpty()) return;
        for (UUID id : panels) { ServerPlayer p = server.getPlayerList().getPlayer(id); if (p != null) sendPanel(p, false, ""); }
    }

    private void sendPanel(ServerPlayer p, boolean open, String notice) {
        List<RoundNet.Seat> seats = new ArrayList<>();
        List<String> missing = new ArrayList<>(), unknown = new ArrayList<>();
        for (UUID id : connected) {
            ServerPlayer o = server.getPlayerList().getPlayer(id);
            if (o == null) continue;
            VoiceService.Status v = Services.voice.status(id);
            String name = o.getGameProfile().getName();
            seats.add(new RoundNet.Seat(id, name, v));
            if (v == VoiceService.Status.DISCONNECTED) missing.add(name); else if (v == VoiceService.Status.UNKNOWN) unknown.add(name);
        }
        int n = seats.size(), aliens = RoleDraw.alienCount(n, store.settings.getInt(Setting.ALIENS));
        List<RoundNet.Warning> warnings = new ArrayList<>();
        if (n == 1) warnings.add(new RoundNet.Warning("warning.dontmove.solo", ""));
        else if (n < 3) warnings.add(new RoundNet.Warning("warning.dontmove.three", String.valueOf(n)));
        else if (n < 6) warnings.add(new RoundNet.Warning("warning.dontmove.low", String.valueOf(n)));
        if (n > 1 && aliens * 2 >= n) warnings.add(new RoundNet.Warning("warning.dontmove.lopsided", String.valueOf(aliens)));
        if (!missing.isEmpty()) warnings.add(new RoundNet.Warning("warning.dontmove.voice", String.join(", ", missing)));
        if (!unknown.isEmpty()) warnings.add(new RoundNet.Warning("warning.dontmove.voice_unknown", String.join(", ", unknown)));
        Net.to(p, new RoundNet.Panel(open, host, seats, warnings, store.settings, List.copyOf(store.presets.keySet()), notice));
    }

    void sendLeaderboard(ServerPlayer p) {
        // The union of the best ten in every category is all a client can ever sort to the top.
        LinkedHashSet<RecordStore.Profile> best = new LinkedHashSet<>();
        for (Stat s : Stat.values()) best.addAll(RoundRecords.top(s, 10));
        RecordStore.Round last = store.ledger.peekLast();
        String line = last == null ? "" : last.cause().name();
        Net.to(p, new RoundNet.Leaderboard(best.stream().map(r -> new RoundNet.Rank(r.id, r.name, RoundNet.pack(r.stats), Map.copyOf(r.awards))).toList(), line));
    }
}

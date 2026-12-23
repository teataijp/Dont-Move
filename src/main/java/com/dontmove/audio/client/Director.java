package com.dontmove.audio.client;

import com.dontmove.audio.dynamic.*;
import com.dontmove.client.ClientState;
import com.dontmove.core.Form;
import com.dontmove.core.Layout;
import com.dontmove.core.Role;
import com.dontmove.core.RoundPhase;
import com.dontmove.round.CorpseEntity;
import com.dontmove.station.deck.Deck;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/**
 * Turns what this player perceives into tension, and tension into score, body, beds and quiet. Fairness: a creature, body or
 * companion counts only after {@link #seen} (on screen, nothing in between) or as a sound that reached the ear. Being on this
 * client's entity list means nothing, and no role but the player's own is ever looked at.
 */
final class Director {
    /** Ticks in which every candidate is looked at once. */
    private static final int ROUND_TRIP = 5;
    private static final Tension TENSION = new Tension();
    private static final Stings STINGS = new Stings();
    static final Ducks DUCKS = new Ducks();
    private static final Set<Integer> BODIES = new HashSet<>();

    private static List<CorpseEntity> near = List.of();
    private static int ticks, round = -1, company;
    private static float sight, looking, health = 1, maxHealth = 20, rawHealth = 20;
    private static boolean corpse, corpseNow, found, playing;
    private static Form form = Form.HUMAN;
    private static StationLife life; private static Layout lifeMap; private static int lifeRound;
    private static String lastSting = "none", lastShip = "none";
    /** Half view angles of this tick. */
    private static double tanX, tanY;

    private Director() {}

    static float tension() { return TENSION.value(); }

    static void tick(Minecraft mc) {
        LocalPlayer me = mc.player; Camera cam = mc.gameRenderer.getMainCamera(); Vec3 ear = cam.getPosition();
        ticks++;
        playing = ClientState.living() && ClientState.role != null;
        if (round != ClientState.roundId || !playing) {
            if (round != ClientState.roundId || TENSION.value() > 0) forget();
            round = ClientState.roundId;
        }
        Form now = ClientState.form(me.getUUID());
        boolean grabbed = ClientState.captures.containsKey(me.getUUID()), creature = now == Form.CREATURE || now == Form.MORPHING;
        wounds(now);
        float voice = ClientVoice.takeSpeech();
        if (voice > Levels.SPEECH_FROM) company = ticks;
        if (playing) {
            look(mc, me, cam, ear);
            float alone = (ticks - company - 400) / 800f, hurry = ClientState.remainingTicks > 0 ? 1 - ClientState.remainingTicks / 3600f : 0;
            TENSION.tick(now != Form.HUMAN ? Tension.Senses.CALM : new Tension.Senses(sight, grabbed, corpse, alone, hurry, health));
            if (now == Form.HUMAN) sting(STINGS.tick(sight > 0, found, grabbed, health, TENSION.value()));
            found = false;
            ship(ear);
        }
        float hurt = playing ? health : 1;
        DUCKS.tick(AddressSystem.speaking(), voice, hurt);
        double seconds = mc.level.getGameTime() / 20.0;
        Score.Mode mode = playing ? Score.Mode.ROUND : ClientState.phase == RoundPhase.REVEAL || ClientState.phase == RoundPhase.PREPARING ? Score.Mode.OFF : Score.Mode.HOLLOW;
        float hollow = ClientState.phase == RoundPhase.LOBBY ? Levels.HOLLOW_LOBBY : ClientState.phase == RoundPhase.ACTIVE && ClientState.ghost ? Levels.HOLLOW_GHOST : ClientState.phase == RoundPhase.ACTIVE ? Levels.HOLLOW_LOBBY : Levels.HOLLOW_RESULTS;
        Score.tick(mode, hollow, TENSION.value(), creature, ClientState.remainingTicks, seconds, DUCKS.score());
        Body.tick(playing && now == Form.HUMAN, TENSION.value(), health, ClientState.stamina);
        Ambience.tick(ear, TENSION.value(), seconds, DUCKS.beds());
    }

    // ------------------------------------------------------------------ eyes

    private static void look(Minecraft mc, LocalPlayer me, Camera cam, Vec3 ear) {
        tanY = Math.tan(Math.toRadians(mc.options.fov().get()) / 2);
        tanX = tanY * mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight());
        int slot = ticks % ROUND_TRIP, i = 0;
        for (Player p : mc.level.players()) {
            if (i++ % ROUND_TRIP != slot || p == me || p.isSpectator() || p.isInvisible() || ClientState.ghosts.contains(p.getUUID()) || p.distanceToSqr(ear) > 48 * 48) continue;
            boolean monster = ClientState.form(p.getUUID()) != Form.HUMAN && !ClientState.fellowAliens.contains(p.getUUID());
            if (!monster && ticks - company < 100) continue;   // company was confirmed a moment ago
            float v = seen(mc, me, cam, ear, p);
            if (v <= 0) continue;
            if (monster) looking = Math.max(looking, v); else company = ticks;
        }
        if (ClientState.role == Role.CITIZEN) {
            if (ticks % 20 == 0) near = mc.level.getEntitiesOfClass(CorpseEntity.class, AABB.ofSize(ear, 48, 24, 48));
            for (int k = 0; k < near.size(); k++) if (k % ROUND_TRIP == slot && !near.get(k).isRemoved() && seen(mc, me, cam, ear, near.get(k)) > 0) {
                corpseNow = true;
                if (BODIES.add(near.get(k).getId())) { found = true; TENSION.feel(0.5f, 0.7f); }
            }
        }
        if (slot == ROUND_TRIP - 1) { sight = looking; corpse = corpseNow; looking = 0; corpseNow = false; }
    }

    /** 0 unless the middle or the top of it is on screen with a clear line to it. */
    private static float seen(Minecraft mc, LocalPlayer me, Camera cam, Vec3 eye, Entity e) {
        AABB b = e.getBoundingBox(); Vec3 mid = b.getCenter();
        float v = glimpse(mc, me, cam, eye, mid);
        return v > 0 || b.getYsize() < 1 ? v : glimpse(mc, me, cam, eye, new Vec3(mid.x, b.maxY - 0.15, mid.z));
    }

    private static float glimpse(Minecraft mc, LocalPlayer me, Camera cam, Vec3 eye, Vec3 at) {
        double x = at.x - eye.x, y = at.y - eye.y, z = at.z - eye.z;
        var f = cam.getLookVector(); var l = cam.getLeftVector(); var u = cam.getUpVector();
        double forward = x * f.x() + y * f.y() + z * f.z(), side = x * l.x() + y * l.y() + z * l.z(), up = x * u.x() + y * u.y() + z * u.z();
        if (!Tension.inView(forward, side, up, tanX, tanY)) return 0;   // before the ray, which is the expensive part
        boolean clear = mc.level.clip(new ClipContext(eye, at, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, me)).getType() == HitResult.Type.MISS;
        return Tension.sight(forward, side, up, tanX, tanY, clear);
    }

    // ------------------------------------------------------------------ ears and skin

    /** A sound this client received, with its level at the ear after distance and walls. Main thread. */
    static void heard(String name, float loudness, double distance) {
        boolean gun = name.equals("weapon.shotgun_fire") || name.equals("weapon.pistol_fire"), own = distance < 1.2;
        if (gun && distance < 24) DUCKS.blast((float) (1.2 - distance / 24) * loudness * 2);
        else if (loudness > 0.5f && (name.equals("alien.lunge_hit") || name.equals("alien.throw") || name.equals("alien.revert_forced"))) DUCKS.blast(0.6f);
        if (!playing) return;
        if (gun && !own && distance < 7) Body.ring((float) (1 - distance / 14));
        if (form != Form.HUMAN || own && name.startsWith("alien.") && ClientState.role == Role.ALIEN) return;   // its own noises do not scare it
        TENSION.feel(Tension.heard(name, loudness) * (own ? 0.4f : 1), 0.78f);
    }

    private static void wounds(Form now) {
        boolean samePool = now == form && ClientState.maxHealth == maxHealth;
        float lost = samePool && playing ? (rawHealth - ClientState.health) / Math.max(1, maxHealth) : 0;
        form = now; rawHealth = ClientState.health; maxHealth = ClientState.maxHealth; health = rawHealth / Math.max(1, maxHealth);
        if (lost < 0.005f || now != Form.HUMAN) return;
        TENSION.feel(0.2f + lost, 0.88f);
        if (lost > 0.3f) { Body.ring(Math.min(1, 0.4f + lost)); DUCKS.blast(0.8f); }
    }

    // ------------------------------------------------------------------ moments

    private static void sting(Stings.Sting s) {
        if (s == null) return;
        lastSting = s.name().toLowerCase(Locale.ROOT);
        switch (s) {
            case SIGHT -> Cues.inner("score.sting_sight", SoundSource.MUSIC, Levels.STING_SIGHT, 1);
            case SIGHT_AGAIN -> Cues.inner("score.sting_sight", SoundSource.MUSIC, Levels.STING_AGAIN, 1);
            case BODY -> Cues.inner("score.sting_body", SoundSource.MUSIC, Levels.STING_BODY, 1);
            case GRAB -> Cues.inner("score.sting_grab", SoundSource.MUSIC, Levels.STING_GRAB, 1);
            case HURT -> Cues.inner("score.sting_hurt", SoundSource.MUSIC, Levels.STING_HURT, 1);
            case RELEASE -> Cues.inner("score.sting_release", SoundSource.MUSIC, Levels.STING_RELEASE, 1);
        }
    }

    private static void ship(Vec3 ear) {
        if (life == null || lifeRound != ClientState.roundId || lifeMap != Layout.now()) {
            Deck deck = Deck.built(Layout.now());
            if (deck == null) return;   // still being worked out in the background; without its vents the timetable would differ
            lifeRound = ClientState.roundId; lifeMap = Layout.now();
            life = new StationLife(lifeRound, lifeMap, deck.vents.stream().map(v -> new double[]{v.x() + .5, v.z() + .5}).toArray(double[][]::new));
        }
        StationLife.Event e = life.poll(ClientState.activeTicks);
        if (e == null) return;
        Vec3 at = new Vec3(e.x(), e.y(), e.z());
        float v = Levels.SHIP * StationLife.level(at.distanceTo(ear), e.district()) * DUCKS.beds();
        boolean fits = !DUCKS.announcing() && StationLife.fits(e, TENSION.value());
        lastShip = e.name() + "@" + e.tick() / 20 + "s" + (fits && v > 0.01f ? "=" + Math.round(v * 100) : " skipped");
        if (fits && v > 0.01f) Cues.placed(e.name(), at, v, e.pitch());
    }

    private static void forget() {
        TENSION.reset(); STINGS.reset(); BODIES.clear(); near = List.of();
        sight = looking = 0; corpse = corpseNow = found = false; company = ticks;
    }

    static void reset() {
        forget(); DUCKS.reset(); Body.reset(); Score.reset(); Ambience.reset();
        round = -1; life = null; playing = false; form = Form.HUMAN; lastSting = lastShip = "none";
    }

    static String status() {
        return String.format(Locale.ROOT, "tension %.2f sight %.2f heart %d stems [%s] streams %d/%d sting %s ship %s beds [%s]", TENSION.value(), sight, Body.bpm(), Score.playing(), Loop.count(), Cues.budget(), lastSting, lastShip, Ambience.playing());
    }
}

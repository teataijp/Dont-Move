package com.dontmove.task;

import com.dontmove.api.Participant;
import com.dontmove.api.Services;
import com.dontmove.api.Sfx;
import com.dontmove.core.NoiseKind;
import com.dontmove.core.Room;
import com.dontmove.core.Setting;
import com.dontmove.core.Stat;
import com.dontmove.task.logic.Roll;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** One rolled job. Subclasses hold the secret solution; everything they put on a Fix is public. */
public abstract class Job {
    /** Third-person work poses. */
    public static final int PRESS = 0, TURN = 1, SCRUB = 2, PAD = 3, PEER = 4, PLACE = 5;

    public final int number;
    protected final TaskManager m;
    protected final ServerLevel level;
    protected final Random r;
    protected final double diff;
    public final List<Fix> fixes = new ArrayList<>();
    protected final List<Seat> seats = new ArrayList<>();
    final LinkedHashSet<UUID> contributors = new LinkedHashSet<>();
    public Room room;
    private boolean done;

    protected Job(TaskManager m, int number, Random r) {
        this.m = m; this.number = number; this.r = r; this.level = m.level();
        this.diff = Services.round.settings().get(Setting.TASK_DIFFICULTY);
        this.room = Roll.room(number);
    }

    public final boolean done() { return done; }

    protected Fix add(Kind k, String anchor) { return add(k, anchor, 0); }
    protected Fix add(Kind k, String anchor, int index) {
        var a = m.anchor(number, anchor, room);
        Fix f = new Fix(this, k, index, a.pos(), a.yaw());
        fixes.add(f);
        return f;
    }

    /** A living, able human within reach used a part. Returns true when something happened. */
    public abstract boolean use(ServerPlayer p, Fix f, int part, ItemStack held);
    public void tick() {}
    /** 0..1, shown in quarters. */
    public abstract float progress();
    /** Private display contents, or null. Only sent to people for whom reads() holds. */
    public CompoundTag clue(Fix f) { return null; }
    /** Extra rule on top of distance, facing and line of sight. */
    public boolean reads(ServerPlayer p, Fix f) { return true; }
    /** Where a private display must be visible from; the default is the middle of its screen. */
    public Vec3 screen(Fix f) { return f.at(0, 22, 4); }
    public void release(UUID id) { for (Seat s : seats) if (id.equals(s.who)) s.leave(); }
    /** The round is being cleared; undo anything done to players. */
    public void discard() {}
    /** Main position on the station map. */
    public Vec3 marker() { return fixes.get(0).pos; }

    // ---- shared helpers

    protected void credit(ServerPlayer p) { contributors.add(p.getUUID()); }

    protected void sound(Fix f, String name, float vol, float pitch) { Sfx.play(level, f.pos.add(0, 1, 0), "task." + name, vol, pitch); }
    /** Accepted step. */
    protected boolean good(ServerPlayer p, Fix f, String sound, int style) {
        f.state.putInt("good", (int) level.getGameTime());
        f.put("n", f.get("n") + 1);
        sound(f, sound, 0.7f, 0.95f + r0() * 0.1f);
        credit(p);
        m.work(p, style);
        return true;
    }
    /** Neutral move: neither right nor wrong. */
    protected boolean move(ServerPlayer p, Fix f, String sound, float pitch, int style) {
        sound(f, sound, 0.55f, pitch);
        m.work(p, style);
        return true;
    }
    /** Rejected: red flash, buzzer that anything nearby can hear, and a private reason. */
    protected boolean bad(ServerPlayer p, Fix f, String note) {
        flash(f);
        if (note != null) m.note(p, note, false);
        m.work(p, PRESS);
        return true;
    }
    protected void flash(Fix f) {
        f.state.putInt("bad", (int) level.getGameTime());
        f.put("n", f.get("n") + 1);
        sound(f, "buzzer", 0.9f, 1);
        Services.noise.world(level, f.pos.add(0, 1, 0), NoiseKind.BUZZER, 1);
    }
    /** Refused without consequences. */
    protected boolean refuse(ServerPlayer p, String note) { m.note(p, note, false); return false; }

    private float r0() { return level.random.nextFloat(); }

    protected void take(ServerPlayer p, ItemStack held) { held.shrink(1); }

    /** Hands out a component: a free pocket, otherwise on the floor in front, otherwise refuse. */
    protected boolean give(ServerPlayer p, Fix f, ItemStack s) {
        if (TaskItems.stow(p, s)) return true;
        if (Services.items.spawn(level, f.pos.add(f.front().scale(f.kind.d / 32 + 0.45)).add(0, 1.0, 0), s, f.front().scale(0.05), null) != null) return true;
        m.note(p, "hands_full", false);
        return false;
    }
    protected ServerPlayer player(UUID id) {
        ServerPlayer p = id == null ? null : level.getServer().getPlayerList().getPlayer(id);
        return p != null && p.level() == level ? p : null;
    }

    /** Permanent. Counts once, credits everyone who helped, then tells the round. */
    protected final void complete() {
        if (done) return;
        done = true;
        for (Seat s : seats) s.leave();
        for (Fix f : fixes) { f.put("done", 1); f.sync(); }
        Vec3 at = marker();
        Sfx.play(level, at.add(0, 1, 0), "task.complete", 1, 1);
        List<UUID> who = List.copyOf(contributors);
        for (UUID id : who) {
            Services.round.stat(id, Stat.OBJECTIVES, 1);
            Participant q = Services.round.participant(id);
            if (q != null && q.isAlien()) Services.round.stat(id, Stat.ALIEN_WORK, 1);
        }
        m.committed(this, who);
    }

    /** A control someone must stay beside. One person holds one seat per job, one seat holds one person. */
    protected final class Seat {
        final Fix f; final double radius; UUID who;
        Seat(Fix f, double radius) { this.f = f; this.radius = radius; seats.add(this); }

        boolean claim(ServerPlayer p) {
            if (p.getUUID().equals(who)) return true;
            if (occupied()) return refuse(p, "occupied");
            for (Seat s : seats) if (p.getUUID().equals(s.who)) s.leave();
            who = p.getUUID();
            f.put("occ", p.getId());
            return true;
        }
        boolean occupied() { return who != null && valid(player(who)); }
        private boolean valid(ServerPlayer p) {
            if (p == null || !TaskManager.able(p)) return false;
            double dx = p.getX() - f.pos.x, dz = p.getZ() - f.pos.z;
            return dx * dx + dz * dz <= radius * radius && Math.abs(p.getY() - f.pos.y) < 2.5;
        }
        void check() { if (who != null && !occupied()) leave(); }
        void leave() { who = null; f.put("occ", 0); }
    }

    /** True while every seat is held. Seats already guarantee distinct people. */
    protected boolean allSeated() {
        Set<UUID> ids = new HashSet<>();
        for (Seat s : seats) { s.check(); if (s.who == null || !ids.add(s.who)) return false; }
        return true;
    }
}

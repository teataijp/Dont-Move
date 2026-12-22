package com.dontmove.task;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Server-side handle for one workstation. Holds the public state, so a lost entity can be put back exactly as it was. */
public final class Fix {
    public final Job job; public final Kind kind; public final int index; public final Vec3 pos; public final float yaw;
    public final CompoundTag state = new CompoundTag();
    TaskFixture entity;
    private boolean dirty;

    Fix(Job job, Kind kind, int index, Vec3 pos, float yaw) { this.job = job; this.kind = kind; this.index = index; this.pos = pos; this.yaw = yaw; }

    public int get(String k) { return state.getInt(k); }
    public Fix put(String k, int v) { if (!state.contains(k) || state.getInt(k) != v) { state.putInt(k, v); dirty = true; } return this; }
    public Fix put(String k, int[] v) { if (!java.util.Arrays.equals(state.getIntArray(k), v)) { state.putIntArray(k, v.clone()); dirty = true; } return this; }
    public Fix put(String k, String v) { if (!state.getString(k).equals(v)) { state.putString(k, v); dirty = true; } return this; }

    void sync() { if (dirty && entity != null) { dirty = false; entity.state(state.copy()); } }

    public Vec3 front() { return Kind.front(yaw); }
    /** World position of a point given in sixteenths in the fixture frame. */
    public Vec3 at(double x, double y, double z) { return pos.add(Kind.toWorld(new Vec3(x / 16, y / 16, z / 16), yaw)); }
    public Vec3 centre(int part) {
        if (part < 0 || part >= kind.parts.length) return pos.add(0, kind.h / 32, 0);
        AABB b = kind.parts[part];
        return pos.add(Kind.toWorld(b.getCenter(), yaw));
    }
}

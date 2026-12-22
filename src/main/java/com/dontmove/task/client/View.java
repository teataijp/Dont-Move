package com.dontmove.task.client;

import com.dontmove.task.Kind;
import net.minecraft.nbt.CompoundTag;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/** Everything a painter may know about one workstation this frame, plus the smoothing memory that lives with it. */
public class View {
    public Kind kind;
    public int index, color;
    public CompoundTag s = new CompoundTag();
    /** Private display contents, or null when this person may not read it. */
    public CompoundTag clue;
    /** Ticks including the partial tick. */
    public float time;
    private float last = -1, step;
    private final Map<String, float[]> memory = new HashMap<>();
    private final Map<String, float[]> changes = new HashMap<>();

    public void begin(float now) { step = last < 0 || now < last ? 0 : Math.min(5, now - last); last = now; time = now; }
    public int i(String k) { return s.getInt(k); }
    public int[] a(String k) { return s.getIntArray(k); }
    public boolean done() { return s.getInt("done") != 0; }

    /** Follows a target smoothly; rate is the share closed per tick. */
    public float ease(String k, double target, double rate) {
        float[] v = memory.computeIfAbsent(k, x -> new float[]{(float) target});
        v[0] += (target - v[0]) * (1 - Math.pow(1 - rate, step));
        return v[0];
    }
    /** The same for angles, always turning the short way. */
    public float turn(String k, double target, double rate) {
        float[] v = memory.computeIfAbsent(k, x -> new float[]{(float) target});
        double d = ((target - v[0]) % 360 + 540) % 360 - 180;
        v[0] += d * (1 - Math.pow(1 - rate, step));
        return v[0];
    }
    /** 1 right after a counter changed, fading to 0 over the given ticks. The first sight of a value does not count. */
    public float pulse(String k, float ticks) {
        int now = s.getInt(k);
        float[] c = changes.computeIfAbsent(k, x -> new float[]{now, -1000});
        if (c[0] != now) { c[0] = now; c[1] = time; }
        return Math.max(0, 1 - (time - c[1]) / ticks);
    }
    /** The same for a list that just grew or shrank. */
    public float pulseLen(String k, float ticks) {
        int now = s.getIntArray(k).length;
        float[] c = changes.computeIfAbsent("#" + k, x -> new float[]{now, -1000});
        if (c[0] != now) { c[1] = now > c[0] ? time : -1000; c[0] = now; }
        return Math.max(0, 1 - (time - c[1]) / ticks);
    }
    /** Adds speed per tick to a remembered angle. */
    public float accumulate(String k, double perTick) {
        float[] v = memory.computeIfAbsent(k, x -> new float[]{0});
        v[0] = (float) ((v[0] + perTick * step) % 360);
        return v[0];
    }
    private float stamp(String k, float ticks) {
        // Compare with the shared counter so a flash starts when it arrives, whatever the clock offset.
        String key = "@" + k;
        int now = s.getInt(k);
        float[] c = changes.computeIfAbsent(key, x -> new float[]{now, -1000});
        if (c[0] != now) { c[0] = now; c[1] = time; }
        return Math.max(0, 1 - (time - c[1]) / ticks);
    }
    public float bad() { return stamp("bad", 14); }
    public float good() { return stamp("good", 14); }
    public float wave(double speed) { return (float) (0.5 + 0.5 * Math.sin(time * speed)); }
    /** Where the player with this entity id holds things, in fixture units, or null. */
    public Vector3f hand(int entity) { return null; }
    public String tr(String key) { return key; }
}

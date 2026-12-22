package com.dontmove.core;

import java.util.EnumMap;
import java.util.Map;

/** Immutable, validated settings snapshot. */
public final class RoundSettings {
    public static final RoundSettings DEFAULT = new RoundSettings(Map.of());
    private final EnumMap<Setting, Double> values = new EnumMap<>(Setting.class);

    public RoundSettings(Map<Setting, Double> v) {
        for (Setting s : Setting.values()) values.put(s, s.clamp(v.getOrDefault(s, s.def)));
    }

    public double get(Setting s) { return values.get(s); }
    public int getInt(Setting s) { return (int) Math.round(values.get(s)); }
    /** A value whose unit is seconds, in ticks. */
    public int ticks(Setting s) { return (int) Math.round(values.get(s) * 20); }
    public int durationTicks() { return (int) Math.round(get(Setting.DURATION) * 1200); }
    public Map<Setting, Double> asMap() { return new EnumMap<>(values); }
    public RoundSettings with(Setting s, double v) { var m = new EnumMap<>(values); m.put(s, v); return new RoundSettings(m); }
    @Override public boolean equals(Object o) { return o instanceof RoundSettings r && r.values.equals(values); }
    @Override public int hashCode() { return values.hashCode(); }
}

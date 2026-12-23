package com.dontmove.station.deck;

import java.util.Map;
import java.util.TreeMap;

/** One block state by name and properties, e.g. ivory_stairs[facing=east,half=top]. Independent of the game registry. */
public final class Spec {
    public final Defs.Def def;
    /** minecraft:light level, or -1 for a station block. */
    public final int light;
    public final Map<String, String> props;
    private final String text;

    Spec(Defs.Def def, int light, Map<String, String> props) {
        this.def = def; this.light = light; this.props = props;
        String s = def == null ? "light" : def.id;
        text = props.isEmpty() ? s : s + props.toString().replace('{', '[').replace('}', ']').replace(" ", "");
    }

    public static Spec of(String t) { return parse(t); }
    static Spec parse(String t) {
        int b = t.indexOf('['); String id = b < 0 ? t : t.substring(0, b);
        Map<String, String> p = new TreeMap<>();
        if (id.equals("light")) { p.put("level", t.substring(b + 7, t.length() - 1)); return new Spec(null, Integer.parseInt(p.get("level")), p); }
        Defs.Def d = Defs.ALL.get(id);
        if (d == null) throw new IllegalArgumentException("unknown station block " + id);
        switch (d.kind) {
            case "axis" -> p.put("axis", "y");
            case "facing" -> p.put("facing", "north");
            case "clock" -> { p.put("rot", "0"); p.put("fit", "7"); }
            case "sign" -> { p.put("rot", "0"); p.put("room", "0"); p.put("fit", "7"); }
            case "neon" -> { p.put("facing", "north"); p.put("half", "bottom"); }
            case "stairs" -> { p.put("facing", "north"); p.put("half", "bottom"); p.put("shape", "straight"); }
            case "machine" -> { p.put("facing", "south"); p.put("kind", "0"); }
            case "slab" -> p.put("type", "bottom");
            case "pane" -> { for (String s : Defs.DIRS) p.put(s, "false"); }
            case "pipe" -> { for (String s : Defs.DIRS) p.put(s, "false"); p.put("up", "false"); p.put("down", "false"); }
            case "vent" -> p.put("open", "false");
            case "vent_frame" -> { p.put("open", "false"); p.put("part", "0"); }
            default -> {}
        }
        if (b >= 0) for (String kv : t.substring(b + 1, t.length() - 1).split(",")) {
            int e = kv.indexOf('='); if (p.put(kv.substring(0, e), kv.substring(e + 1)) == null) throw new IllegalArgumentException(t);
        }
        return new Spec(d, -1, p);
    }

    public String get(String k) { return props.get(k); }
    public Spec with(String k, String v) {
        if (v.equals(props.get(k))) return this;
        Map<String, String> p = new TreeMap<>(props); p.put(k, v); return new Spec(def, light, p);
    }

    /** Mirrors east/west, then turns clockwise by quarter turns. */
    Spec turn(boolean mirror, int q) {
        Spec s = this; String f = props.get("facing"), a = props.get("axis");
        if (f != null) { int d = Defs.dir(f); if (mirror && (d & 1) == 1) d ^= 2; s = s.with("facing", Defs.DIRS[(d + q) & 3]); }
        if (a != null && (q & 1) == 1 && !a.equals("y")) s = s.with("axis", a.equals("x") ? "z" : "x");
        return s;
    }

    public boolean opaque() { return def != null && def.opaque(); }
    public int emission() { return def == null ? light : def.light; }
    @Override public String toString() { return text; }
    @Override public boolean equals(Object o) { return o instanceof Spec s && s.text.equals(text); }
    @Override public int hashCode() { return text.hashCode(); }
}

package com.dontmove.station.deck;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The generated block table (tools/assets/station.py). Block registration, collision and the offline layout checks all read
 * it, so art and physics cannot drift apart. No Minecraft types.
 */
public final class Defs {
    public static final class Def {
        public final String id, kind, sound; public final int light, radius; public final float friction;
        /** Collision boxes in sixteenths for a north-facing block; null means a full cube. */
        public final double[][] shape;
        public final boolean solid, glass, leaves, plant, conveyor, decal;
        Def(String id, JsonObject o) {
            this.id = id; kind = o.get("kind").getAsString(); sound = o.get("sound").getAsString(); light = o.get("light").getAsInt();
            radius = o.has("radius") ? o.get("radius").getAsInt() : 4; friction = o.has("friction") ? o.get("friction").getAsFloat() : .6f;
            solid = flag(o, "solid"); glass = flag(o, "glass"); leaves = flag(o, "leaves"); plant = flag(o, "plant"); conveyor = flag(o, "conveyor"); decal = flag(o, "decal");
            double[][] s = null;
            if (o.has("shape")) {
                JsonArray a = o.getAsJsonArray("shape"); s = new double[a.size()][6];
                for (int i = 0; i < s.length; i++) for (int j = 0; j < 6; j++) s[i][j] = Math.max(0, Math.min(16, a.get(i).getAsJsonArray().get(j).getAsDouble()));
            }
            shape = s;
        }
        private static boolean flag(JsonObject o, String k) { return o.has(k) && o.get(k).getAsBoolean(); }
        /** Blocks light completely. */
        public boolean opaque() { return solid || kind.equals("vent") || kind.equals("vent_frame"); }
    }

    public static final Map<String, Def> ALL = load();
    private Defs() {}

    private static Map<String, Def> load() {
        try (Reader r = new InputStreamReader(Defs.class.getResourceAsStream("/dontmove_station/blocks.json"), StandardCharsets.UTF_8)) {
            Map<String, Def> m = new LinkedHashMap<>();
            for (Map.Entry<String, JsonElement> e : new Gson().fromJson(r, JsonObject.class).entrySet()) m.put(e.getKey(), new Def(e.getKey(), e.getValue().getAsJsonObject()));
            return m;
        } catch (Exception e) { throw new IllegalStateException("station block table", e); }
    }

    public static final String[] DIRS = {"north", "east", "south", "west"};
    public static int dir(String s) { for (int i = 0; i < 4; i++) if (DIRS[i].equals(s)) return i; throw new IllegalArgumentException(s); }

    /** Rotates boxes clockwise (seen from above) by quarter turns. */
    public static double[][] rotate(double[][] s, int q) {
        double[][] o = new double[s.length][];
        for (int i = 0; i < s.length; i++) {
            double[] b = s[i].clone();
            for (int k = 0; k < (q & 3); k++) b = new double[]{16 - b[5], b[1], b[0], 16 - b[2], b[4], b[3]};
            o[i] = b;
        }
        return o;
    }

    private static final double[][] FULL = {{0, 0, 0, 16, 16, 16}}, NONE = {};

    /** Collision boxes in sixteenths for a state spec, for offline checks. */
    public static double[][] boxes(Spec s) {
        if (s == null || s.def == null) return NONE;
        Def d = s.def;
        switch (d.kind) {
            case "cube", "axis", "vent", "vent_frame": return FULL;
            case "slab": { String t = s.get("type"); return t.equals("double") ? FULL : new double[][]{t.equals("top") ? new double[]{0, 8, 0, 16, 16, 16} : new double[]{0, 0, 0, 16, 8, 16}}; }
            case "stairs": {
                boolean top = s.get("half").equals("top"); List<double[]> l = new ArrayList<>();
                l.add(top ? new double[]{0, 8, 0, 16, 16, 16} : new double[]{0, 0, 0, 16, 8, 16});
                double y0 = top ? 0 : 8, y1 = top ? 8 : 16; String sh = s.get("shape");
                double[] back = {0, y0, 0, 16, y1, 8}, left = {0, y0, 0, 8, y1, 8}, right = {8, y0, 0, 16, y1, 8};
                double[][] r = switch (sh) {
                    case "outer_left" -> new double[][]{left}; case "outer_right" -> new double[][]{right};
                    case "inner_left" -> new double[][]{back, {0, y0, 8, 8, y1, 16}}; case "inner_right" -> new double[][]{back, {8, y0, 8, 16, y1, 16}};
                    default -> new double[][]{back};
                };
                for (double[] b : rotate(r, dir(s.get("facing")))) l.add(b);
                return l.toArray(new double[0][]);
            }
            case "pane": {
                List<double[]> l = new ArrayList<>(); l.add(new double[]{7, 0, 7, 9, 16, 9});
                double[][] arm = {{7, 0, 0, 9, 16, 7}};
                for (int i = 0; i < 4; i++) if (s.get(DIRS[i]).equals("true")) l.add(rotate(arm, i)[0]);
                return l.toArray(new double[0][]);
            }
            case "pipe": {
                double a = 8 - d.radius, b = 8 + d.radius; List<double[]> l = new ArrayList<>(); l.add(new double[]{a, a, a, b, b, b});
                for (int i = 0; i < 4; i++) if (s.get(DIRS[i]).equals("true")) l.add(rotate(new double[][]{{a, a, 0, b, b, a}}, i)[0]);
                if (s.get("up").equals("true")) l.add(new double[]{a, b, a, b, 16, b});
                if (s.get("down").equals("true")) l.add(new double[]{a, 0, a, b, a, b});
                return l.toArray(new double[0][]);
            }
            default: return d.shape == null ? FULL : d.kind.equals("facing") ? rotate(d.shape, dir(s.get("facing"))) : d.shape;
        }
    }
}

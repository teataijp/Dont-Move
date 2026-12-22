package com.dontmove.station.deck;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Reachability for a standing 0.6 x 1.8 player who can walk, jump one and a quarter blocks and drop. Used by the layout checks. */
public final class Walk {
    /** Collision boxes of a cell in sixteenths. */
    public interface Solid { double[][] boxes(int x, int y, int z); }
    public interface Area { boolean allows(int x, int z); }
    public record Node(int x, int z, int h16) { public double y() { return h16 / 16.0; } }

    private final Solid solid;
    public Walk(Solid s) { solid = s; }
    public static Walk of(Deck d) { return new Walk((x, y, z) -> Defs.boxes(d.get(x, y, z))); }

    /** True when a body of the given half width and height at these feet touches nothing. */
    public boolean free(double cx, double y, double cz, double half, double height) {
        double e = 1e-4, x0 = cx - half + e, x1 = cx + half - e, y0 = y + e, y1 = y + height - e, z0 = cz - half + e, z1 = cz + half - e;
        for (int x = (int) Math.floor(x0); x <= Math.floor(x1); x++) for (int k = (int) Math.floor(y0); k <= Math.floor(y1); k++) for (int z = (int) Math.floor(z0); z <= Math.floor(z1); z++)
            for (double[] b : solid.boxes(x, k, z)) if (x0 < x + b[3] / 16 && x1 > x + b[0] / 16 && y0 < k + b[4] / 16 && y1 > k + b[1] / 16 && z0 < z + b[5] / 16 && z1 > z + b[2] / 16) return false;
        return true;
    }
    private boolean stand(int x, double y, int z) { return free(x + .5, y, z + .5, .3, 1.8); }
    /** Surface heights under the column centre at or below max, highest first. */
    private List<Integer> tops(int x, int z, double max, int min) {
        List<Integer> l = new ArrayList<>();
        for (int k = (int) Math.floor(max); k >= min; k--) { int best = -1; for (double[] b : solid.boxes(x, k, z)) if (b[0] < 12.8 && b[3] > 3.2 && b[2] < 12.8 && b[5] > 3.2 && k + b[4] / 16 <= max + 1e-6) best = Math.max(best, (int) Math.round(b[4])); if (best >= 0) l.add(k * 16 + best); }
        return l;
    }
    /** Highest standing node at or below a height, or null. */
    public Node drop(int x, double y, int z) { for (int h : tops(x, z, y, 50)) if (stand(x, h / 16.0, z)) return new Node(x, z, h); return null; }

    private void steps(Node n, Area area, List<Node> out) {
        for (int i = 0; i < 4; i++) {
            int x = n.x + (i == 0 ? 1 : i == 1 ? -1 : 0), z = n.z + (i == 2 ? 1 : i == 3 ? -1 : 0); if (!area.allows(x, z)) continue; double h = n.y();
            for (int t : tops(x, z, h + 1.2, 50)) {
                double y = t / 16.0, up = Math.max(h, y); if (!stand(x, y, z)) continue;
                if (stand(n.x, up, n.z) && free((n.x + x) / 2.0 + .5, up, (n.z + z) / 2.0 + .5, .3, 1.8) && stand(x, up, z)) out.add(new Node(x, z, t));
                if (y <= h) break;
            }
        }
    }
    public Set<Node> flood(Iterable<Node> from, Area area) {
        Set<Node> seen = new HashSet<>(); ArrayDeque<Node> q = new ArrayDeque<>(); for (Node n : from) if (n != null && seen.add(n)) q.add(n); List<Node> l = new ArrayList<>(); Node n;
        while ((n = q.poll()) != null) { l.clear(); steps(n, area, l); for (Node m : l) if (seen.add(m)) q.add(m); }
        return seen;
    }
    /** Members of a flooded set that cannot find their way back to a start. */
    public Set<Node> trapped(Set<Node> all, Iterable<Node> from) {
        Map<Node, List<Node>> back = new HashMap<>(); List<Node> l = new ArrayList<>();
        for (Node n : all) { l.clear(); steps(n, (x, z) -> true, l); for (Node m : l) back.computeIfAbsent(m, k -> new ArrayList<>()).add(n); }
        Set<Node> ok = new HashSet<>(); ArrayDeque<Node> q = new ArrayDeque<>(); for (Node n : from) if (ok.add(n)) q.add(n); Node n;
        while ((n = q.poll()) != null) for (Node m : back.getOrDefault(n, List.of())) if (ok.add(m)) q.add(m);
        Set<Node> bad = new HashSet<>(all); bad.removeAll(ok); return bad;
    }
}

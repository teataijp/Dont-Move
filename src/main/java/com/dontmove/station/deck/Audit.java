package com.dontmove.station.deck;

import com.dontmove.core.Layout;
import com.dontmove.core.Room;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Roadmap T19 as data checks: circulation, vents, ducts, anchors, sight lines and hazard placement. Runs against the authored
 * deck offline and against the live world in the game fixtures; returns every violation.
 */
public final class Audit {
    public interface Light { int at(int x, int y, int z); }
    private final Deck d; private final Walk w; private final Walk.Solid solid; private final Light light;
    public final List<String> bad = new ArrayList<>(); public final List<String> info = new ArrayList<>();
    public Audit(Deck d, Walk.Solid solid, Light light) { this.d = d; this.solid = solid; w = new Walk(solid); this.light = light; }

    private static int fl(double v) { return (int) Math.floor(v); }
    private void need(boolean ok, String s) { if (!ok) bad.add(s); }

    public Audit run() {
        bad.addAll(d.problems);
        List<Walk.Node> starts = new ArrayList<>(); need(d.spawns.size() >= 12, "spawns " + d.spawns.size());
        for (Deck.Mark m : d.spawns) { Walk.Node n = w.drop(fl(m.x()), m.y(), fl(m.z())); need(n != null && n.y() == m.y(), "spawn not standing " + m); starts.add(n); } for (Deck.Mark a : d.spawns) for (Deck.Mark b : d.spawns) need(a == b || Math.hypot(a.x() - b.x(), a.z() - b.z()) > 1.4, "spawns too close " + a + " " + b);
        if (starts.isEmpty()) starts.add(w.drop(6, Deck.F, 20)); // an unfinished deck still gets its other checks
        Set<Walk.Node> all = w.flood(starts.subList(0, 1), (x, z) -> true); for (Walk.Node n : starts) need(all.contains(n), "spawn cut off " + n);
        Set<Walk.Node> trapped = w.trapped(all, starts); trapped.stream().limit(12).forEach(n -> bad.add("no way back from " + n + " " + d.layout.room(n.x() + .5, n.z() + .5)));
        Set<Room> rooms = new HashSet<>(); Map<Room, Integer> area = new HashMap<>(); int dark = 0, high = 0; boolean balcony = false; Set<Room> low = new HashSet<>();
        boolean nova = d.layout == Layout.NOVA; int off = 0;
        for (Walk.Node n : all) {
            if (nova && (n.y() > 66.01 || n.y() < 62.9) && off++ < 12) bad.add("another level reached at " + n);
            Room r = d.layout.room(n.x() + .5, n.z() + .5); if (r == null) { bad.add("walked outside at " + n); break; } rooms.add(r); area.merge(r, 1, Integer::sum);
            if (Math.abs(n.y() - (d.layout == Layout.WHEEL ? 71 : View.UP)) < .1 && r == Room.ATRIUM) balcony = true; if (n.y() < 60) low.add(r);
            need(!(n.y() >= 72.5 && n.y() < 74.9 && duct(n.x(), n.z())), "citizen inside a duct at " + n); if (n.y() > 75) high++;
            int l = light.at(n.x(), fl(n.y() + .01) + (n.h16() % 16 > 0 ? 1 : 0), n.z()); if (l < 4 && dark++ < 6) bad.add("light " + l + " at " + n);
        }
        need(rooms.size() == 13, "rooms reached " + rooms); need(balcony || nova, "balcony unreachable"); need(d.layout == Layout.WHEEL || nova || low.size() >= 5, "underdeck reached only below " + low); need(high == 0, "walkable above the ducts: " + high);
        if (nova) { oneLevel(); for (com.dontmove.core.Plan.Zone q : d.layout.zones) need(d.vents.stream().anyMatch(v -> d.layout.zone(v.x() + .5, v.z() + .5) == q), "no vent in " + q.name); }
        info.add("walkable nodes " + all.size() + " per room " + area);
        doors(); ducts(); anchors(all); pad(); hazards(); if (d.layout != Layout.WHEEL) airtight();
        return this;
    }

    /** Every doorway on the plan really connects its two rooms without a detour through a third. */
    private void doors() {
        if (d.layout == Layout.WHEEL) { wheelDoors(); return; }
        for (com.dontmove.core.Plan.Door o : d.layout.doors) {
            Walk.Node[] n = new Walk.Node[2]; int y = o.upper() ? View.UP : Deck.F;
            for (int s = 0; s < 2; s++) { double k = s == 0 ? -1.5 : 1.5; double x = o.alongX() ? o.cx() : (s == 0 ? o.x0() : o.x1()) + k, z = o.alongX() ? (s == 0 ? o.z0() : o.z1()) + k : o.cz(); n[s] = w.drop(fl(x), y + .15, fl(z)); }
            need(n[0] != null && n[1] != null && Math.abs(n[0].y() - y) < .15 && Math.abs(n[1].y() - y) < .15, "nothing to stand on at " + o); if (n[0] == null || n[1] == null) continue;
            int x0 = o.x0() - 3, x1 = o.x1() + 2, z0 = o.z0() - 3, z1 = o.z1() + 2; Walk.Area a = (x, z) -> x >= x0 && x <= x1 && z >= z0 && z <= z1;
            need(w.flood(List.of(n[0]), a).contains(n[1]) && w.flood(List.of(n[1]), a).contains(n[0]), "blocked " + o);
        }
    }
    /** Fourth map: upper storeys are pictures. No open ledge up there is large enough to stand on, not even for something that climbs; duct roofs excepted. */
    private void oneLevel() {
        Deck.Mark s = d.spawns.isEmpty() ? null : d.spawns.get(0); if (s == null) return; Set<Long> air = new HashSet<>(); java.util.ArrayDeque<int[]> q = new java.util.ArrayDeque<>(); q.add(new int[]{fl(s.x()), Deck.F + 1, fl(s.z())}); air.add(Deck.key(fl(s.x()), Deck.F + 1, fl(s.z())));
        while (!q.isEmpty()) { int[] c = q.poll(); for (int i = 0; i < 6; i++) { int x = c[0] + (i == 0 ? 1 : i == 1 ? -1 : 0), y = c[1] + (i == 2 ? 1 : i == 3 ? -1 : 0), z = c[2] + (i == 4 ? 1 : i == 5 ? -1 : 0); if (d.layout.away(x + .5, z + .5) > 3 || y < Deck.F - 1 || y > Deck.F + 40 || solid.boxes(x, y, z).length > 0 || !air.add(Deck.key(x, y, z))) continue; q.add(new int[]{x, y, z}); } }
        int n = 0;
        for (int y = Deck.F + 3; y < Deck.F + 40; y++) for (int x = d.layout.minX; x < d.layout.minX + d.layout.w; x++) for (int z = d.layout.minZ; z < d.layout.minZ + d.layout.d; z++) {
            boolean flat = true; for (int i = 0; i < 9 && flat; i++) { int a = x + i % 3, b = z + i / 3; flat = air.contains(Deck.key(a, y, b)) && air.contains(Deck.key(a, y + 1, b)) && solid.boxes(a, y - 1, b).length > 0 && !(y == Deck.DUCT + 3 && d.ducts.contains(Deck.key(a, 0, b))); }
            if (flat && n++ < 12) bad.add("open upper floor at " + x + "," + y + "," + z + " " + d.layout.room(x + 1.5, z + 1.5));
        }
        if (n > 12) bad.add("open upper floor cells in all: " + n);
    }
    /** Air inside the hull never touches space, whether or not anyone could squeeze through. */
    private void airtight() {
        Deck.Mark s = d.spawns.get(0); java.util.Map<Long, Long> from = new HashMap<>(); java.util.ArrayDeque<int[]> q = new java.util.ArrayDeque<>();
        int[] a = {fl(s.x()), Deck.F + 1, fl(s.z())}; from.put(Deck.key(a[0], a[1], a[2]), 0L); q.add(a);
        while (!q.isEmpty()) {
            int[] c = q.poll();
            if (d.layout.away(c[0] + .5, c[2] + .5) > 6 || c[1] <= Deck.Y0 || c[1] >= Deck.Y0 + Deck.H - 1) {
                StringBuilder path = new StringBuilder(); long k = Deck.key(c[0], c[1], c[2]);
                for (int i = 0; i < 60 && k != 0; i++, k = from.get(k)) path.append(' ').append((int) (k << 4 >> 44)).append(',').append(k & 0xFFF).append(',').append((int) (k << 32 >> 44));
                bad.add("hull open to space:" + path); return;
            }
            for (int i = 0; i < 6; i++) {
                int x = c[0] + (i == 0 ? 1 : i == 1 ? -1 : 0), y = c[1] + (i == 2 ? 1 : i == 3 ? -1 : 0), z = c[2] + (i == 4 ? 1 : i == 5 ? -1 : 0); long k = Deck.key(x, y, z);
                if (from.containsKey(k) || solid.boxes(x, y, z).length > 0) continue; from.put(k, Deck.key(c[0], c[1], c[2])); q.add(new int[]{x, y, z});
            }
        }
        info.add("airtight, " + from.size() + " cells of air");
    }

    /** First map: every department reaches both neighbours without the atrium, and the promenade without its neighbours. */
    private void wheelDoors() {
        for (int i = 0; i < 12; i++) {
            Room a = WheelShell.room(i), b = WheelShell.room((i + 1) % 12); Walk.Node s = task(a), t = task(b), hub = w.drop(fl(d.spawns.get(0).x()), 64, fl(d.spawns.get(0).z()));
            need(w.flood(List.of(s), (x, z) -> in(x, z, a, b)).contains(t), a + " does not reach " + b); need(w.flood(List.of(t), (x, z) -> in(x, z, a, b)).contains(s), b + " does not reach " + a);
            need(w.flood(List.of(s), (x, z) -> in(x, z, a, Room.ATRIUM)).contains(hub), a + " does not reach the promenade"); need(w.flood(List.of(hub), (x, z) -> in(x, z, a, Room.ATRIUM)).contains(s), "promenade does not reach " + a);
        }
    }
    private boolean in(int x, int z, Room a, Room b) { Room r = d.layout.room(x + .5, z + .5); return r == a || r == b; }
    private Walk.Node task(Room r) {
        String name = "task/14/" + r.name().toLowerCase(java.util.Locale.ROOT);
        for (Deck.Mark m : d.tasks) if (m.name().equals(name)) { Walk.Node n = w.drop(fl(m.x()), m.y(), fl(m.z())); if (n != null) return n; } throw new IllegalStateException(name);
    }
    private boolean duct(int x, int z) { Spec top = d.get(x, Deck.DUCT + 2, z); return top != null && top.def != null && top.def.id.equals("duct") && !d.opaque(x, Deck.DUCT, z); }
    private boolean full(int x, int y, int z) { double[][] b = solid.boxes(x, y, z); return b.length == 1 && b[0][1] <= 0 && b[0][4] >= 16 && b[0][0] <= 0 && b[0][3] >= 16 && b[0][2] <= 0 && b[0][5] >= 16; }
    private void ducts() {
        need(d.vents.size() >= 13, "vents " + d.vents.size()); Set<Room> r = new HashSet<>(); Set<Long> seen = new HashSet<>(); List<int[]> q = new ArrayList<>();
        Deck.VentAt first = d.vents.get(0); q.add(new int[]{first.x(), first.z()}); seen.add(Deck.key(first.x(), 0, first.z()));
        for (int i = 0; i < q.size(); i++) {
            int[] c = q.get(i);
            for (int y = Deck.DUCT; y < Deck.DUCT + 2; y++) need(solid.boxes(c[0], y, c[1]).length == 0, "duct blocked at " + c[0] + "," + y + "," + c[1]);
            need(full(c[0], Deck.GRATE, c[1]), "duct floor open at " + c[0] + "," + c[1]); need(full(c[0], Deck.DUCT + 2, c[1]), "duct roof open at " + c[0] + "," + c[1]);
            for (int k = 0; k < 4; k++) {
                int x = c[0] + (k == 0 ? 1 : k == 1 ? -1 : 0), z = c[1] + (k == 2 ? 1 : k == 3 ? -1 : 0);
                if (duct(x, z)) { if (seen.add(Deck.key(x, 0, z))) q.add(new int[]{x, z}); } else need(full(x, Deck.DUCT, z) && full(x, Deck.DUCT + 1, z), "duct side open at " + x + "," + z);
            }
        }
        // a 1.8 wide body fits the whole ring and reaches above every grate
        Set<Long> wide = new HashSet<>(); List<int[]> v = new ArrayList<>(); v.add(new int[]{first.x(), first.z()}); wide.add(Deck.key(first.x(), 0, first.z()));
        for (int i = 0; i < v.size(); i++) for (int k = 0; k < 8; k++) { int[] c = v.get(i); int x = c[0] + (k == 0 || k > 3 && k < 6 ? 1 : k == 1 || k > 5 ? -1 : 0), z = c[1] + (k == 2 || k == 4 || k == 6 ? 1 : k == 3 || k == 5 || k == 7 ? -1 : 0); if (!wide.contains(Deck.key(x, 0, z)) && w.free(x, Deck.DUCT, z, .95, 1.9)) { wide.add(Deck.key(x, 0, z)); v.add(new int[]{x, z}); } }
        for (Deck.VentAt a : d.vents) {
            r.add(a.room()); need(seen.contains(Deck.key(a.x(), 0, a.z())), a.room() + " vent not on the duct graph"); need(wide.contains(Deck.key(a.x(), 0, a.z())), a.room() + " vent too tight for the creature");
            need(d.layout.room(a.x() + .5, a.z() + .5) == a.room(), a.room() + " vent lies in another room"); need(w.free(a.x() + .5, Deck.F, a.z() + .5, 1.45, Deck.GRATE - Deck.F - .1), a.room() + " drop shaft blocked");
        }
        need(r.size() == 13, "vent rooms " + r); info.add("duct cells " + seen.size() + " creature-wide " + wide.size());
    }

    private void anchors(Set<Walk.Node> all) {
        need(d.weapons.size() >= 40, "weapon anchors " + d.weapons.size()); need(d.props.size() >= 150, "prop anchors " + d.props.size()); Map<Room, Integer> guns = new HashMap<>(); Map<String, Integer> areas = new HashMap<>();
        List<Deck.Mark> items = new ArrayList<>(d.weapons); items.addAll(d.props);
        for (Deck.Mark m : items) {
            boolean held = false, clash = false; int x = fl(m.x()), z = fl(m.z());
            for (int y = fl(m.y() - .3); y <= fl(m.y()); y++) for (double[] b : solid.boxes(x, y, z)) {
                double lx = (m.x() - x) * 16, lz = (m.z() - z) * 16, top = y + b[4] / 16, low = y + b[1] / 16; if (lx < b[0] || lx > b[3] || lz < b[2] || lz > b[5]) continue;
                if (top <= m.y() + .02 && top > m.y() - .25) held = true; if (low < m.y() + .2 && top > m.y() + .02) clash = true;
            }
            need(held, "item anchor floats " + m); need(!clash, "item anchor inside a block " + m);
            boolean reach = false; for (Walk.Node n : all) if (Math.abs(n.x() - x) < 4 && Math.abs(n.z() - z) < 4 && Math.sqrt(sq(n.x() + .5 - m.x()) + sq(n.y() + 1.62 - m.y() - .1) + sq(n.z() + .5 - m.z())) < 3 && clear(n.x() + .5, n.y() + 1.62, n.z() + .5, m.x(), m.y() + .1, m.z())) { reach = true; break; }
            need(reach, "item anchor out of reach " + m);
        }
        for (Deck.Mark m : d.weapons) guns.merge(m.room(), 1, Integer::sum); for (Deck.Mark m : d.props) areas.merge(m.name(), 1, Integer::sum); need(guns.size() == 13, "weapon rooms " + guns); for (String s : new String[]{"cafeteria", "engineering", "medical", "lab", "command", "office", "recreation", "dressing"}) need(areas.getOrDefault(s, 0) >= 5, "prop area " + s + " " + areas.get(s));
        info.add("weapons " + guns + " props " + areas);
        String[] names = {"01/dispenser", "01/analyzer", "01/delivery", "01/terminal", "02/valve1", "02/valve2", "02/valve3", "02/rack", "02/core", "03/panel", "03/terminal", "04/stove", "04/prep", "04/serve", "04/order", "05/manifest", "05/pad1", "05/pad2", "05/pad3", "05/parcels",
                "06/centrifuge", "06/microscope", "06/samples", "07/tray1", "07/tray2", "07/tray3", "07/cards", "07/harvest", "08/dials", "08/receiver", "08/screen", "09/bin1", "09/bin2", "09/bin3", "09/lever", "09/intake", "10/rings", "11/charger1", "11/charger2", "11/rack", "11/socket1", "11/socket2", "11/socket3",
                "12/reader", "12/gauge1", "12/gauge2", "13/bench", "13/blueprint", "15/filter", "15/temperature", "15/feeder", "15/card", "16/pad", "16/monitor", "16/reader"};
        for (String n : names) need(d.tasks.stream().filter(m -> m.name().equals("task/" + n)).count() == 1, "missing task/" + n);
        for (Deck.Mark m : d.tasks) {
            if (m.name().equals("task/16/pad")) { need(all.contains(new Walk.Node(fl(m.x()), fl(m.z()), 65 * 16)), "pad unreachable"); continue; }
            boolean spot = m.name().startsWith("task/14/"); double half = spot ? 1.45 : .95; need(w.free(m.x(), m.y(), m.z(), half, 2.9), "no room for " + m);
            double a = Math.toRadians(m.yaw()), sx = m.x() - Math.sin(a) * 2, sz = m.z() + Math.cos(a) * 2; if (spot) { sx = m.x(); sz = m.z(); }
            need(w.free(sx, m.y(), sz, spot ? 1.4 : .95, 1.9), "no standing room at " + m); need(all.contains(new Walk.Node(fl(sx), fl(sz), Deck.F * 16)), "cannot stand at " + m);
        }
    }
    private static double sq(double v) { return v * v; }
    /** True when no solid box crosses the segment. */
    private boolean clear(double x0, double y0, double z0, double x1, double y1, double z1) {
        double l = Math.sqrt(sq(x1 - x0) + sq(y1 - y0) + sq(z1 - z0)); int n = (int) (l * 12) + 1;
        for (int i = 1; i < n; i++) { double t = (double) i / n, x = x0 + (x1 - x0) * t, y = y0 + (y1 - y0) * t, z = z0 + (z1 - z0) * t; int X = fl(x), Y = fl(y), Z = fl(z); for (double[] b : solid.boxes(X, Y, Z)) { double a = (x - X) * 16, c = (y - Y) * 16, e = (z - Z) * 16; if (a > b[0] && a < b[3] && c > b[1] && c < b[4] && e > b[2] && e < b[5]) return false; } }
        return true;
    }

    /** No eye, leaning camera or third-person camera on the pad sees any point the monitor could occupy. */
    private void pad() {
        Deck.Mark pad = null, mon = null; for (Deck.Mark m : d.tasks) { if (m.name().endsWith("16/pad")) pad = m; if (m.name().endsWith("16/monitor")) mon = m; } if (pad == null || mon == null) return; int rays = 0;
        for (double ex = -1.8; ex <= 1.81; ex += .45) for (double ez = -1.8; ez <= 1.81; ez += .45) for (double ey : new double[]{.4, 1.27, 1.62, 2.9, 4.5}) {
            double x = pad.x() + ex, y = pad.y() + ey, z = pad.z() + ez;
            for (double mx = -2.4; mx <= 2.41; mx += .4) for (double mz = -1; mz <= 1.01; mz += .5) for (double my = .1; my <= 6; my += .5) { rays++; if (clear(x, y, z, mon.x() + mx, mon.y() + my, mon.z() + mz)) { bad.add("pad eye " + ex + "," + ey + "," + ez + " sees monitor point " + mx + "," + my + "," + mz); return; } }
        }
        // third-person cameras: four blocks from any eye on the pad in every direction, stopped by walls like the real one
        for (double ex = -1.4; ex <= 1.41; ex += 1.4) for (double ez = -1.4; ez <= 1.41; ez += 1.4) for (int yaw = 0; yaw < 360; yaw += 12) for (int pitch = -40; pitch <= 60; pitch += 20) {
            double a = Math.toRadians(yaw), b = Math.toRadians(pitch), x = pad.x() + ex, y = pad.y() + 1.62, z = pad.z() + ez, cx = x + Math.cos(a) * Math.cos(b) * 4, cy = y + Math.sin(b) * 4, cz = z + Math.sin(a) * Math.cos(b) * 4;
            if (!clear(x, y, z, cx, cy, cz)) continue;
            for (double mx = -2.4; mx <= 2.41; mx += .6) for (double mz = -1; mz <= 1.9; mz += .7) for (double my = .1; my <= 6; my += .9) { rays++; if (clear(cx, cy, cz, mon.x() + mx, mon.y() + my, mon.z() + mz)) { bad.add("third-person camera at " + cx + "," + cy + "," + cz + " sees monitor side point " + mx + "," + my + "," + mz); return; } }
        }
        info.add("pad rays blocked " + rays);
    }

    private void hazards() {
        for (Hazard h : d.hazards) {
            for (Deck.VentAt v : d.vents) need(gap(h, v.x() + .5, v.z() + .5) >= 3.4, h.name + " too close to the " + v.room() + " vent " + gap(h, v.x() + .5, v.z() + .5));
            for (Deck.Mark m : d.spawns) need(gap(h, m.x(), m.z()) > 8, h.name + " near a spawn");
            for (Deck.Mark m : d.tasks) { double a = Math.toRadians(m.yaw()); need(gap(h, m.x() - Math.sin(a) * 2, m.z() + Math.cos(a) * 2) > .9, h.name + " covers the user of " + m.name()); }
        }
        // with every hazard volume treated as a wall all rooms still connect
        List<Walk.Node> s = List.of(d.spawns.isEmpty() ? w.drop(6, Deck.F, 20) : w.drop(fl(d.spawns.get(0).x()), 64, fl(d.spawns.get(0).z())));
        Set<Walk.Node> safe = w.flood(s, (x, z) -> { for (Hazard h : d.hazards) if (gap(h, x + .5, z + .5) < .31) return false; return true; });
        for (Deck.Mark m : d.tasks) { double a = Math.toRadians(m.yaw()); boolean spot = m.name().startsWith("task/14/"); if (m.name().endsWith("/pad")) continue; need(safe.contains(new Walk.Node(fl(m.x() - (spot ? 0 : Math.sin(a) * 2)), fl(m.z() + (spot ? 0 : Math.cos(a) * 2)), Deck.F * 16)), m.name() + " needs a hazard crossing"); }
    }
    private static double gap(Hazard h, double x, double z) { return Math.hypot(Math.max(0, Math.max(h.x0 - x, x - h.x1)), Math.max(0, Math.max(h.z0 - z, z - h.z1))); }
}

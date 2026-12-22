package com.dontmove.dev;

import com.dontmove.station.deck.Crane;
import com.dontmove.station.deck.Deck;
import com.dontmove.station.deck.Meshes;
import com.dontmove.station.deck.Spec;

import java.io.DataOutputStream;
import java.io.BufferedOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** Writes the authored deck for tools/preview without starting the game: main(outDir). */
public final class DeckDump {
    private static Meshes.Sink sink(StringBuilder q, double ox, double oy, double oz) {
        return (px, py, pz, ux, uy, uz, vx, vy, vz, c, tex, mode) -> q.append((float) (px + ox)).append(' ').append((float) (py + oy)).append(' ').append((float) (pz + oz)).append(' ').append((float) ux).append(' ').append((float) uy).append(' ').append((float) uz)
                .append(' ').append((float) vx).append(' ').append((float) vy).append(' ').append((float) vz).append(' ').append(c).append(' ').append(tex).append(' ').append(mode).append('\n');
    }
    public static void main(String[] a) throws Exception {
        long t0 = System.nanoTime(); Deck d = Deck.get();
        System.out.println("deck built in " + (System.nanoTime() - t0) / 1_000_000 + " ms");
        Map<String, Integer> pal = new LinkedHashMap<>(); pal.put("air", 0);
        Path out = Path.of(a[0]); Files.createDirectories(out);
        try (DataOutputStream o = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(out.resolve("deck.bin"))))) {
            for (int y = Deck.Y0; y < Deck.Y0 + Deck.H; y++) for (int z = Deck.MIN; z < Deck.MIN + Deck.SIZE; z++) for (int x = Deck.MIN; x < Deck.MIN + Deck.SIZE; x++) {
                Spec s = d.get(x, y, z); o.writeShort(Short.reverseBytes((short) (int) pal.computeIfAbsent(s == null ? "air" : s.toString(), k -> pal.size())));
            }
        }
        double t = a.length > 1 ? Double.parseDouble(a[1]) : 157; StringBuilder q = new StringBuilder();
        for (int y = Deck.Y0; y < Deck.Y0 + Deck.H; y++) for (int z = Deck.MIN; z < Deck.MIN + Deck.SIZE; z++) for (int x = Deck.MIN; x < Deck.MIN + Deck.SIZE; x++) {
            Spec s = d.get(x, y, z); if (s == null || s.def == null) continue; Meshes.Sink k = sink(q, x + .5, y + .5, z + .5);
            switch (s.def.kind) {
                case "sign" -> Meshes.sign(Integer.parseInt(s.get("room")), Integer.parseInt(s.get("rot")), k);
                case "clock" -> Meshes.clock(547, Integer.parseInt(s.get("rot")), k);
                case "machine" -> { String kind = Meshes.kind(Integer.parseInt(s.get("kind"))), h = Meshes.hazard(kind); Meshes.build(kind, com.dontmove.station.deck.Defs.dir(s.get("facing")), t, kind.equals("fire") ? 1 : kind.equals("crusher") ? .4 : 0, k); }
                default -> {}
            }
        }
        double ct = 170; Meshes.crane(ct, Crane.alongX(), sink(q, Crane.x(ct), Crane.BOTTOM, Crane.z(ct)));
        Files.writeString(out.resolve("extra.txt"), q);
        Files.write(out.resolve("palette.txt"), pal.keySet());
        com.dontmove.station.deck.Report.print(d);
    }
}

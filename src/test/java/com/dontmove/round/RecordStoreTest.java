package com.dontmove.round;

import com.dontmove.core.*;

import java.nio.file.*;
import java.util.*;

public final class RecordStoreTest {
    static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    public static void main(String[] a) throws Exception {
        Path dir = Files.createTempDirectory("dmrec"), f = dir.resolve("sub").resolve("records.json");
        RecordStore s = RecordStore.load(f);
        check(s.roundId == 0 && s.problem == null, "fresh");
        UUID ann = new UUID(1, 1), bob = new UUID(2, 2);
        check(s.savePreset("Fast", RoundSettings.DEFAULT.with(Setting.DURATION, 5)) && s.savePreset("Chaos é", RoundSettings.DEFAULT.with(Setting.HAZARDS, 2)), "presets");
        s.roundId = 7;
        var r = new RecordStore.Round(7, 1, 900, Victory.Cause.TIMEOUT, List.of(
                new RecordStore.Line(ann, "Ann", Role.ALIEN, true, Map.of(Stat.GRABS, 2.0)), new RecordStore.Line(bob, "Bob", Role.CITIZEN, false, Map.of(Stat.SHOTS, 3.0))),
                List.of(new RecordStore.Given("PERSONAL_SPACE_INVADER", ann)));
        check(s.commit(r) && !s.commit(r), "one commit per round");
        check(s.commit(new RecordStore.Round(8, 2, 900, Victory.Cause.ALIENS_ELIMINATED, r.players(), List.of())), "next round");
        s.write(s.toJson());
        RecordStore t = RecordStore.load(f);
        check(t.toJson().equals(s.toJson()), "round trip");
        check(t.presets.get("fast").get(Setting.DURATION) == 5 && t.presets.get("Chaos é").get(Setting.HAZARDS) == 2, "both presets");
        var pa = t.profiles.get(ann); var pb = t.profiles.get(bob);
        check(pa.stat(Stat.WINS_ALIEN) == 1 && pa.stat(Stat.ROUNDS) == 2 && pa.stat(Stat.GRABS) == 4 && pa.streak == 0 && pa.awards.get("PERSONAL_SPACE_INVADER") == 1, "alien profile");
        check(pb.stat(Stat.WINS_CITIZEN) == 1 && pb.stat(Stat.WINS_ALIEN) == 0 && pb.streak == 2, "citizen profile");
        // A torn file falls back to the previous version and is kept for inspection.
        t.roundId = 9; t.write(t.toJson());
        Files.writeString(f, "{\"version\":1,");
        RecordStore u = RecordStore.load(f);
        check(u.roundId == 7 && u.problem != null && u.profiles.size() == 2 && Files.exists(f.resolveSibling("records.json.unreadable")), "backup");
        // Files from before 1.5.0 numbered four maps: they open on the default, while a later choice of the first map is kept.
        check(RoundSettings.DEFAULT.getInt(Setting.MAP) == com.dontmove.core.Layout.NOVA.index, "Asterion Nova is the default");
        u.settings = u.settings.with(Setting.MAP, 0); u.savePreset("Wheel", u.settings); u.write(u.toJson());
        RecordStore w = RecordStore.load(f); check(w.settings.getInt(Setting.MAP) == 0 && w.presets.get("Wheel").getInt(Setting.MAP) == 0, "a chosen map is remembered");
        for (String n : new String[]{"0", "2", "3"}) { u.write(u.toJson().replace("\"maps\": 2,", "").replaceAll("\"MAP\": 0(\\.0)?", "\"MAP\": " + n)); check(!Files.readString(f).contains("\"maps\""), "old file"); w = RecordStore.load(f); check(w.settings.getInt(Setting.MAP) == 1 && w.presets.get("Wheel").getInt(Setting.MAP) == 1, "old map " + n); }
        // Unknown names from other versions are ignored.
        u.write(u.toJson().replace("\"GRABS\"", "\"REMOVED_STAT\""));
        check(RecordStore.load(f).profiles.get(ann).stat(Stat.GRABS) == 0, "unknown statistic skipped");
        check(RecordStore.presetName("  \u00a7cHi\n ").equals("cHi") && RecordStore.presetName(" \t") == null && RecordStore.presetName("x".repeat(99)).length() == 24, "names");
        for (int i = 0; i < 40; i++) u.savePreset("p" + i, RoundSettings.DEFAULT);
        check(u.presets.size() == RecordStore.MAX_PRESETS && u.savePreset("P1", RoundSettings.DEFAULT) && u.presets.size() == RecordStore.MAX_PRESETS, "preset limit allows overwriting");
    }
}

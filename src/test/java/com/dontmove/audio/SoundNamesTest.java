package com.dontmove.audio;

import com.google.gson.*;

import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

/** Every sound name the code or a request file mentions exists in sounds.json, and every file it lists is there. */
public final class SoundNamesTest {
    private static final Pattern FULL = Pattern.compile("\"([a-z]+\\.[a-z0-9_.]*[a-z0-9])\"(?!\\s*\\+)"), WORD = Pattern.compile("\"([a-z][a-z0-9_]*)\"");
    private static int checked;
    private static final Set<String> missing = new TreeSet<>();
    private static JsonObject json;

    private static void need(String n, Object where) { checked++; if (!json.has(n)) missing.add(n + " in " + where); }

    public static void main(String[] a) throws Exception {
        Path assets = Path.of("src/main/resources/assets/dontmove");
        json = JsonParser.parseString(Files.readString(assets.resolve("sounds.json"))).getAsJsonObject();
        Set<String> groups = new HashSet<>(); for (String k : json.keySet()) groups.add(k.substring(0, k.indexOf('.')));
        try (var s = Files.walk(Path.of("src/main/java"))) {
            for (Path p : (Iterable<Path>) s.filter(x -> x.toString().endsWith(".java"))::iterator) {
                String t = Files.readString(p), f = p.getFileName().toString(), dir = p.toString();
                // names passed straight to Sfx, whatever their group
                Matcher m = Pattern.compile("Sfx\\.(?:play|playExcept|event)\\(([^;]*);").matcher(t);
                while (m.find()) { Matcher q = FULL.matcher(m.group(1)); while (q.find()) need(q.group(1), f); prefix(m.group(1), f); }
                // names handed to helpers first; keys of the language files share the group words but contain "dontmove"
                m = FULL.matcher(t);
                while (m.find()) if (groups.contains(m.group(1).split("\\.")[0]) && !m.group(1).contains("dontmove")) need(m.group(1), f);
                if (f.equals("AlienServer.java")) words(t, "\\bsfx\\([^,]+,([^;]*);", "alien.", f);
                if (dir.contains("/task/") && f.startsWith("Job")) words(t, "\\bsound\\([^,]+,\\s*(\"[a-z_]+\")", "task.", f);
                if (f.equals("Hazards.java")) words(t, "String n = switch(.*)", "station.", f);
            }
        }
        for (com.dontmove.core.Room r : com.dontmove.core.Room.values()) need("ambient." + r.name().toLowerCase(Locale.ROOT), "Ambience");
        for (String k : new String[]{"ambient.deck", "ambient.shuttle", "pa.chime"}) need(k, "client");
        for (int i = 0; i < Announcer.LINES; i++) need("pa.line_" + i, "Announcer");
        try (var s = Files.list(Path.of("tools/assets/sounds"))) {
            for (Path p : (Iterable<Path>) s::iterator) for (String l : Files.readAllLines(p)) if (l.matches("[a-z0-9_.]+ \\|.*")) need(l.substring(0, l.indexOf(' ')), p.getFileName());
        }
        for (var e : json.entrySet()) for (JsonElement s : e.getValue().getAsJsonObject().getAsJsonArray("sounds")) {
            checked++; String n = s.getAsJsonObject().get("name").getAsString().substring("dontmove:".length());
            if (!Files.isRegularFile(assets.resolve("sounds/" + n + ".ogg"))) missing.add("file " + n);
        }
        System.out.println("  " + checked + " sound references checked");
        if (!missing.isEmpty()) throw new AssertionError("missing " + missing);
        if (checked < 1200) throw new AssertionError("scanner matched only " + checked);
    }

    /** "step." + surface: at least one sound must carry the prefix. */
    private static void prefix(String call, String f) {
        Matcher q = Pattern.compile("\"([a-z]+\\.[a-z0-9_]*)\"\\s*\\+").matcher(call);
        while (q.find()) { checked++; String k = q.group(1); if (json.keySet().stream().noneMatch(n -> n.startsWith(k))) missing.add(k + "* in " + f); }
    }

    private static void words(String t, String call, String group, String f) {
        int n = 0; Matcher m = Pattern.compile(call).matcher(t);
        while (m.find()) { Matcher q = WORD.matcher(m.group(1)); while (q.find()) { n++; need(group + q.group(1), f); } }
        if (n == 0 && !f.startsWith("Job")) missing.add("nothing recognised in " + f);
    }
}

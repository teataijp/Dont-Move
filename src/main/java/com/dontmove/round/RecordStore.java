package com.dontmove.round;

import com.dontmove.core.*;
import com.google.gson.*;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * Everything that outlives a round, in one versioned JSON file: round id, lobby settings, presets, profiles with role
 * streaks, and the ledger. One file means a completed round and its statistics are committed together or not at all.
 * No Minecraft types. Mutate on the server thread only; write() may run elsewhere with a prepared snapshot.
 */
public final class RecordStore {
    public static final int VERSION = 1, MAX_PRESETS = 32, MAX_NAME = 24, LEDGER = 100;

    public static final class Profile {
        public final UUID id;
        public String name;
        /** Consecutive ranked rounds as a citizen. */
        public int streak;
        public final EnumMap<Stat, Double> stats = new EnumMap<>(Stat.class);
        public final TreeMap<String, Integer> awards = new TreeMap<>();
        Profile(UUID id, String name) { this.id = id; this.name = name; }
        public double stat(Stat s) { return stats.getOrDefault(s, 0.0); }
    }
    public record Line(UUID id, String name, Role role, boolean alive, Map<Stat, Double> stats) {}
    public record Given(String award, UUID id) {}
    public record Round(int id, long time, int ticks, Victory.Cause cause, List<Line> players, List<Given> awards) {}

    private final Path file;
    public int roundId;
    /** Set while a round runs, so the next start knows the station was left dirty. */
    public boolean dirty;
    public RoundSettings settings = RoundSettings.DEFAULT;
    public final TreeMap<String, RoundSettings> presets = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    public final LinkedHashMap<UUID, Profile> profiles = new LinkedHashMap<>();
    public final ArrayDeque<Round> ledger = new ArrayDeque<>();
    /** Non-null when load had to fall back; for the log. */
    public String problem;

    public RecordStore(Path file) { this.file = file; }

    public Profile profile(UUID id, String name) {
        Profile p = profiles.computeIfAbsent(id, k -> new Profile(k, name));
        p.name = name;
        return p;
    }

    /** Records one completed ranked round. A repeated or older id is refused, so totals can never be added twice. */
    public boolean commit(Round r) {
        if (!ledger.isEmpty() && ledger.peekLast().id >= r.id) return false;
        for (Line l : r.players) {
            Profile p = profile(l.id, l.name);
            l.stats.forEach((s, v) -> p.stats.merge(s, v, Double::sum));
            p.stats.merge(Stat.ROUNDS, 1.0, Double::sum);
            if (l.role == r.cause.winner) p.stats.merge(l.role == Role.ALIEN ? Stat.WINS_ALIEN : Stat.WINS_CITIZEN, 1.0, Double::sum);
            p.streak = l.role == Role.ALIEN ? 0 : p.streak + 1;
        }
        for (Given g : r.awards) { Profile p = profiles.get(g.id); if (p != null) p.awards.merge(g.award, 1, Integer::sum); }
        ledger.addLast(r);
        while (ledger.size() > LEDGER) ledger.removeFirst();
        return true;
    }

    /** Trimmed printable name, or null when unusable. */
    public static String presetName(String raw) {
        StringBuilder b = new StringBuilder();
        raw.strip().codePoints().filter(c -> c >= 32 && c != 127 && c != 0xA7).limit(MAX_NAME).forEach(b::appendCodePoint);
        String s = b.toString().strip();
        return s.isEmpty() ? null : s;
    }

    public boolean savePreset(String name, RoundSettings s) {
        if (presets.size() >= MAX_PRESETS && !presets.containsKey(name)) return false;
        presets.remove(name);
        presets.put(name, s);
        return true;
    }

    // ---- serialisation

    public String toJson() {
        JsonObject o = new JsonObject();
        o.addProperty("version", VERSION);
        o.addProperty("maps", MAPS);
        o.addProperty("roundId", roundId);
        o.addProperty("dirty", dirty);
        o.add("settings", enumMap(settings.asMap()));
        JsonObject pr = new JsonObject();
        presets.forEach((n, s) -> pr.add(n, enumMap(s.asMap())));
        o.add("presets", pr);
        JsonObject pf = new JsonObject();
        for (Profile p : profiles.values()) {
            JsonObject j = new JsonObject();
            j.addProperty("name", p.name);
            j.addProperty("streak", p.streak);
            j.add("stats", enumMap(p.stats));
            JsonObject a = new JsonObject();
            p.awards.forEach(a::addProperty);
            j.add("awards", a);
            pf.add(p.id.toString(), j);
        }
        o.add("profiles", pf);
        JsonArray led = new JsonArray();
        for (Round r : ledger) {
            JsonObject j = new JsonObject();
            j.addProperty("id", r.id); j.addProperty("time", r.time); j.addProperty("ticks", r.ticks); j.addProperty("cause", r.cause.name());
            JsonArray ls = new JsonArray();
            for (Line l : r.players) {
                JsonObject k = new JsonObject();
                k.addProperty("id", l.id.toString()); k.addProperty("name", l.name); k.addProperty("role", l.role.name()); k.addProperty("alive", l.alive);
                k.add("stats", enumMap(l.stats));
                ls.add(k);
            }
            j.add("players", ls);
            JsonArray as = new JsonArray();
            for (Given g : r.awards) { JsonObject k = new JsonObject(); k.addProperty("award", g.award); k.addProperty("id", g.id.toString()); as.add(k); }
            j.add("awards", as);
            led.add(j);
        }
        o.add("ledger", led);
        return new GsonBuilder().setPrettyPrinting().create().toJson(o);
    }

    /** Writes atomically and keeps the previous version beside it. */
    public void write(String json) throws IOException {
        Files.createDirectories(file.getParent());
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp"), bak = backup();
        try (FileChannel c = FileChannel.open(tmp, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
            var buf = java.nio.ByteBuffer.wrap(json.getBytes(StandardCharsets.UTF_8));
            while (buf.hasRemaining()) c.write(buf);
            c.force(true);
        }
        if (Files.exists(file)) Files.copy(file, bak, StandardCopyOption.REPLACE_EXISTING);
        try { Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
        catch (AtomicMoveNotSupportedException e) { Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING); }
    }

    private Path backup() { return file.resolveSibling(file.getFileName() + ".bak"); }

    public static RecordStore load(Path file) {
        RecordStore s = new RecordStore(file);
        if (!Files.exists(file) && !Files.exists(s.backup())) return s;
        try { s.read(Files.readString(file)); return s; }
        catch (IOException | RuntimeException e) {
            // Keep the unreadable file for a human and continue from the backup.
            try { if (Files.exists(file)) Files.move(file, file.resolveSibling(file.getFileName() + ".unreadable"), StandardCopyOption.REPLACE_EXISTING); } catch (IOException ignored) {}
            RecordStore b = new RecordStore(file);
            try { b.read(Files.readString(b.backup())); b.problem = "restored from backup: " + e; }
            catch (IOException | RuntimeException e2) { b = new RecordStore(file); b.problem = "started empty: " + e; }
            return b;
        }
    }

    /** Edition of the map list. Files from before 1.5.0 numbered four maps, so they open on today's default. */
    private static final int MAPS = 2;
    private static RoundSettings maps(RoundSettings s, boolean old) { return old ? s.with(Setting.MAP, Setting.MAP.def) : s; }

    private void read(String text) {
        JsonObject o = JsonParser.parseString(text).getAsJsonObject();
        if (o.get("version").getAsInt() > VERSION) throw new IllegalStateException("written by a newer version of the mod");
        roundId = o.get("roundId").getAsInt();
        dirty = o.has("dirty") && o.get("dirty").getAsBoolean();
        boolean old = !o.has("maps") || o.get("maps").getAsInt() < MAPS;
        settings = maps(new RoundSettings(map(Setting.class, o.getAsJsonObject("settings"))), old);
        for (var e : o.getAsJsonObject("presets").entrySet()) presets.put(e.getKey(), maps(new RoundSettings(map(Setting.class, e.getValue().getAsJsonObject())), old));
        for (var e : o.getAsJsonObject("profiles").entrySet()) {
            JsonObject j = e.getValue().getAsJsonObject();
            Profile p = profile(UUID.fromString(e.getKey()), j.get("name").getAsString());
            p.streak = j.get("streak").getAsInt();
            p.stats.putAll(map(Stat.class, j.getAsJsonObject("stats")));
            for (var a : j.getAsJsonObject("awards").entrySet()) p.awards.put(a.getKey(), a.getValue().getAsInt());
        }
        for (JsonElement e : o.getAsJsonArray("ledger")) {
            JsonObject j = e.getAsJsonObject();
            List<Line> lines = new ArrayList<>();
            for (JsonElement x : j.getAsJsonArray("players")) {
                JsonObject k = x.getAsJsonObject();
                lines.add(new Line(UUID.fromString(k.get("id").getAsString()), k.get("name").getAsString(), Role.valueOf(k.get("role").getAsString()),
                        k.get("alive").getAsBoolean(), map(Stat.class, k.getAsJsonObject("stats"))));
            }
            List<Given> given = new ArrayList<>();
            for (JsonElement x : j.getAsJsonArray("awards")) given.add(new Given(x.getAsJsonObject().get("award").getAsString(), UUID.fromString(x.getAsJsonObject().get("id").getAsString())));
            ledger.add(new Round(j.get("id").getAsInt(), j.get("time").getAsLong(), j.get("ticks").getAsInt(), Victory.Cause.valueOf(j.get("cause").getAsString()), lines, given));
        }
    }

    private static <K extends Enum<K>> JsonObject enumMap(Map<K, Double> m) {
        JsonObject o = new JsonObject();
        m.forEach((k, v) -> { if (Double.isFinite(v)) o.addProperty(k.name(), v); });
        return o;
    }

    /** Names that no longer exist are skipped, so removing a setting or statistic never breaks an old file. */
    private static <K extends Enum<K>> EnumMap<K, Double> map(Class<K> type, JsonObject o) {
        EnumMap<K, Double> m = new EnumMap<>(type);
        for (K k : type.getEnumConstants()) if (o.has(k.name())) m.put(k, o.get(k.name()).getAsDouble());
        return m;
    }
}

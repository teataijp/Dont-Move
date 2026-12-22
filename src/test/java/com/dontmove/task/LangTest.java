package com.dontmove.task;

import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

/** Every private note and prompt the code can show has a translation, and every sound it plays is on the audio engineer's list. */
public final class LangTest {
    public static void main(String[] a) throws Exception {
        Path src = Path.of("src/main/java/com/dontmove/task");
        StringBuilder all = new StringBuilder(), jobs = new StringBuilder();
        try (var s = Files.walk(src)) { for (Path p : (Iterable<Path>) s.filter(x -> x.toString().endsWith(".java"))::iterator) { String t = Files.readString(p); all.append(t); if (p.getFileName().toString().startsWith("Job")) jobs.append(t); } }
        String lang = Files.readString(Path.of("src/main/lang/task.json")), sounds = Files.readString(Path.of("tools/assets/sounds/task.txt"));
        Set<String> missing = new TreeSet<>();
        Matcher m = Pattern.compile("(?:refuse\\(p, |bad\\(p, f, |note\\(\\w+, )(?:[^;\"]*\\? )?\"([a-z_]+)\"(?: : \"([a-z_]+)\")?").matcher(jobs);
        int n = 0;
        while (m.find()) for (int i = 1; i <= 2; i++) if (m.group(i) != null) { n++; if (!lang.contains("\"task.dontmove.note." + m.group(i) + "\"")) missing.add("note." + m.group(i)); }
        String prompts = Files.readString(src.resolve("Prompts.java"));
        m = Pattern.compile("\\bt\\(([^;]*)").matcher(prompts.replaceAll("get(Int|IntArray|String)\\(\"\\w+\"", ""));
        while (m.find()) { Matcher q = Pattern.compile("\"([a-z_]+)\"").matcher(m.group(1)); while (q.find()) { n++; if (!lang.contains("\"task.dontmove.do." + q.group(1) + "\"")) missing.add("do." + q.group(1)); } }
        m = Pattern.compile("(?:good|move)\\(p, \\w+, \"([a-z_]+)\"|sound\\([^,]*, \"([a-z_]+)\"").matcher(jobs);
        while (m.find()) { n++; String k = m.group(1) != null ? m.group(1) : m.group(2); if (!Pattern.compile("^task\\." + k + " \\|", Pattern.MULTILINE).matcher(sounds).find()) missing.add("sound " + k); }
        m = Pattern.compile("\"(task\\.dontmove\\.[a-z_.]+[a-z_])\"").matcher(all);
        while (m.find()) { n++; if (!lang.contains("\"" + m.group(1) + "\"")) missing.add(m.group(1)); }
        if (!missing.isEmpty()) throw new AssertionError(n + " keys checked, missing " + missing);
        if (n < 150) throw new AssertionError("scanner matched only " + n);
    }
}

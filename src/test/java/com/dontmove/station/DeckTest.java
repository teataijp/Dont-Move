package com.dontmove.station;

import com.dontmove.station.deck.*;

import java.io.File;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.List;

/** T19 on the authored layout: circulation, vents, ducts, anchors, sight lines, hazards, light. */
public final class DeckTest {
    public static void main(String[] a) throws Exception {
        if (Defs.class.getResource("/dontmove_station/blocks.json") == null) {
            // the unit runner only has classes on its path; add the resources and start over in a fresh loader
            List<URL> u = new ArrayList<>(); u.add(new File("src/main/resources/").toURI().toURL()); for (String p : System.getProperty("java.class.path").split(File.pathSeparator)) u.add(new File(p).toURI().toURL());
            try (URLClassLoader l = new URLClassLoader(u.toArray(new URL[0]), ClassLoader.getPlatformClassLoader())) { l.loadClass(DeckTest.class.getName()).getMethod("main", String[].class).invoke(null, (Object) a); }
            return;
        }
        for (var map : com.dontmove.core.Layout.ALL) {
        System.out.println(map.title); Deck d = Deck.get(map); Lights l = new Lights(d); Audit t = new Audit(d, (x, y, z) -> Defs.boxes(d.get(x, y, z)), l::at).run();
        t.info.forEach(System.out::println); t.bad.forEach(s -> System.out.println("FAIL " + s));
        if (!t.bad.isEmpty()) throw new AssertionError(t.bad.size() + " layout violations in " + map.title);
        }
    }
}

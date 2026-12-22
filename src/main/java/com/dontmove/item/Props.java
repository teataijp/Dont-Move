package com.dontmove.item;

import com.google.gson.Gson;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** The data-driven prop table. */
public final class Props {
    public static final Map<String, PropDef> ALL;
    static {
        Map<String, PropDef> m = new LinkedHashMap<>();
        try (var in = new InputStreamReader(open(), StandardCharsets.UTF_8)) {
            for (PropDef d : new Gson().fromJson(in, PropDef[].class)) { d.index = m.size(); m.put(d.id, d); }
        } catch (IOException e) { throw new UncheckedIOException(e); }
        ALL = Collections.unmodifiableMap(m);
    }
    private Props() {}

    /** Pure tests run without the resource jar and name the file instead. */
    private static InputStream open() throws IOException {
        String file = System.getProperty("dontmove.props");
        return file != null ? Files.newInputStream(Path.of(file)) : Objects.requireNonNull(Props.class.getResourceAsStream("/dontmove/props.json"), "props.json");
    }

    public static PropDef get(String id) { return ALL.get(id); }
}

package com.dontmove.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

/** Registration point for control modes. The router itself lives in the player module. */
public final class Inputs {
    private static final List<InputContext> CONTEXTS = new ArrayList<>();
    /** Localised name of the key currently bound to an action. Set by the player module. */
    public static Function<InputContext.Action, String> keyName = Enum::name;

    private Inputs() {}

    public static void register(InputContext c) {
        CONTEXTS.add(c);
        CONTEXTS.sort(Comparator.comparingInt(InputContext::priority).reversed());
    }

    public static List<InputContext> contexts() { return CONTEXTS; }
}

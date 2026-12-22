package com.dontmove.player.client;

import com.dontmove.client.InputContext;
import com.dontmove.client.InputContext.Action;

import java.util.EnumMap;
import java.util.List;

/** Press ownership: whichever context takes a press also gets its holds and its release, whatever state follows. */
public final class InputRouter {
    private final List<InputContext> contexts;
    private final EnumMap<Action, InputContext> owner = new EnumMap<>(Action.class);
    private final EnumMap<Action, Integer> held = new EnumMap<>(Action.class);
    private final Action[] actions = Action.values();

    /** contexts must stay sorted by descending priority, as Inputs keeps them. */
    public InputRouter(List<InputContext> contexts) { this.contexts = contexts; }

    /** Returns true when some context consumed the press. Key repeats are ignored. */
    public boolean down(Action a) {
        if (held.containsKey(a)) return owner.get(a) != null;
        held.put(a, 0);
        for (int i = 0; i < contexts.size(); i++) {
            InputContext c = contexts.get(i);
            if (c.active() && c.press(a)) { owner.put(a, c); return true; }
        }
        // A jump asked for while something held the body must not fire the moment it lets go.
        if (a == Action.JUMP && blocksMovement()) owner.put(a, SINK);
        return false;
    }

    public void up(Action a) {
        Integer t = held.remove(a);
        InputContext c = owner.remove(a);
        if (t != null && c != null) c.release(a, t);
    }

    public void tap(Action a) { if (!held.containsKey(a)) { down(a); up(a); } }

    public void tick() {
        for (Action a : actions) {
            Integer t = held.get(a);
            if (t == null) continue;
            held.put(a, t + 1);
            InputContext c = owner.get(a);
            if (c != null && c.active()) c.hold(a, t + 1);
        }
    }

    /** A screen opened or focus was lost. */
    public void releaseAll() { for (Action a : actions) up(a); }

    /** World left: forget everything without telling anyone. */
    public void clear() { held.clear(); owner.clear(); }

    public boolean isHeld(Action a) { return held.containsKey(a); }
    /** True while the action belongs to a context, so plain movement must not see it. */
    public boolean owned(Action a) { return owner.get(a) != null; }
    public boolean blocksMovement() { for (int i = 0; i < contexts.size(); i++) { InputContext c = contexts.get(i); if (c.active() && c.blocksMovement()) return true; } return false; }
    public boolean blocksLook() { for (int i = 0; i < contexts.size(); i++) { InputContext c = contexts.get(i); if (c.active() && c.blocksLook()) return true; } return false; }

    private static final InputContext SINK = new InputContext() {
        @Override public int priority() { return 0; }
        @Override public boolean active() { return false; }
    };
}

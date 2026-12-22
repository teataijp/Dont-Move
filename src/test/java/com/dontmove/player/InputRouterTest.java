package com.dontmove.player;

import com.dontmove.client.InputContext;
import com.dontmove.client.InputContext.Action;
import com.dontmove.player.client.InputRouter;

import java.util.*;

public final class InputRouterTest {
    static final class Ctx implements InputContext {
        final int priority; final Set<Action> takes; boolean active = true, blocks; final List<String> log = new ArrayList<>();
        Ctx(int p, Action... t) { priority = p; takes = new HashSet<>(List.of(t)); }
        public int priority() { return priority; }
        public boolean active() { return active; }
        public boolean press(Action a) { if (!takes.contains(a)) return false; log.add("press " + a); return true; }
        public void hold(Action a, int t) { log.add("hold " + a + t); }
        public void release(Action a, int t) { log.add("release " + a + t); }
        public boolean blocksMovement() { return blocks; }
    }
    static void eq(Object a, Object b, String what) { if (!a.equals(b)) throw new AssertionError(what + ": " + a + " != " + b); }

    public static void main(String[] args) {
        Ctx pad = new Ctx(700, Action.FORWARD, Action.JUMP), gun = new Ctx(300, Action.USE, Action.ATTACK), hands = new Ctx(100, Action.USE, Action.ATTACK, Action.SWAP), body = new Ctx(900, Action.JUMP);
        body.active = pad.active = false; body.blocks = pad.blocks = true;
        InputRouter r = new InputRouter(List.of(body, pad, gun, hands));

        r.down(Action.USE); r.tick(); r.tick(); r.up(Action.USE);
        eq(gun.log, List.of("press USE", "hold USE1", "hold USE2", "release USE2"), "highest takes the whole press"); eq(hands.log, List.of(), "nobody else hears it");

        // Press owned by the gun, then the state changes: the release still belongs to the gun and hands never see it.
        gun.log.clear(); r.down(Action.USE); gun.active = false; r.tick(); r.down(Action.USE); r.up(Action.USE);
        eq(gun.log, List.of("press USE", "release USE1"), "ownership survives, no holds while inactive"); eq(hands.log, List.of(), "no leak, repeats ignored");
        r.down(Action.USE); r.up(Action.USE); eq(hands.log, List.of("press USE", "release USE0"), "next press goes to hands");

        // Space recovers from a ragdoll and must not become a jump while still held.
        body.active = true; r.down(Action.JUMP); body.active = false; r.tick();
        eq(r.owned(Action.JUMP), true, "held recovery press stays consumed"); r.up(Action.JUMP); eq(r.owned(Action.JUMP), false, "free again");
        body.takes.clear(); body.active = true; r.down(Action.JUMP); body.active = false; eq(r.owned(Action.JUMP), true, "a jump mashed while helpless is swallowed"); r.up(Action.JUMP);
        // Walking keys nobody took keep working the moment the block ends.
        body.active = true; r.down(Action.FORWARD); eq(r.blocksMovement(), true, "blocked"); body.active = false; eq(r.owned(Action.FORWARD), false, "walk resumes"); r.up(Action.FORWARD);
        pad.active = true; r.down(Action.FORWARD); pad.active = false; eq(r.owned(Action.FORWARD), true, "pad arrow does not turn into a step"); r.up(Action.FORWARD);

        hands.log.clear(); r.tap(Action.SWAP); eq(hands.log, List.of("press SWAP", "release SWAP0"), "wheel is a tap");
        hands.log.clear(); r.down(Action.ATTACK); r.releaseAll(); r.up(Action.ATTACK); eq(hands.log, List.of("press ATTACK", "release ATTACK0"), "screen opening releases exactly once");
        hands.log.clear(); r.down(Action.USE); r.clear(); r.up(Action.USE); eq(hands.log, List.of("press USE"), "leaving the world is silent");
    }
}

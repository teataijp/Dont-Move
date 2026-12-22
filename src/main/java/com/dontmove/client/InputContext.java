package com.dontmove.client;

/**
 * A client control mode. The player module's router asks active contexts in descending priority; the first to return true
 * consumes the press AND its later release, so an input never leaks into another state. Suggested priorities:
 * results 1000, incapacitated 900, captured 800, pad 700, vent 600, creature 500, item 300, hands 100.
 */
public interface InputContext {
    enum Action { ATTACK, USE, THROW, RAGDOLL, MORPH, VENT, MAP, HOST, LISTEN, TAIL, JUMP, CROUCH, SPRINT, FORWARD, BACK, LEFT, RIGHT, SWAP, SURRENDER }

    int priority();
    boolean active();
    /** Key went down. Return true to consume. */
    default boolean press(Action a) { return false; }
    /** Called each client tick while a press this context consumed is still held. */
    default void hold(Action a, int ticks) {}
    /** Only delivered for presses this context consumed. ticks is the hold length. */
    default void release(Action a, int ticks) {}
    /** While active, vanilla walking input is zeroed. */
    default boolean blocksMovement() { return false; }
    default boolean blocksLook() { return false; }
}

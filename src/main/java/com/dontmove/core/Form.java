package com.dontmove.core;
/** Body form, orthogonal to the secret role. Citizens are always HUMAN. */
public enum Form { HUMAN, MORPHING, CREATURE, REVERTING;
    /** Hitbox and active pool switch on completion, so MORPHING still uses the human pool and REVERTING the creature pool. */
    public boolean creaturePool() { return this == CREATURE || this == REVERTING; }
}

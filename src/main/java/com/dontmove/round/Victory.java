package com.dontmove.round;

import com.dontmove.core.Role;

/** The four ways a round ends, plus leaving a solo trial. Pure. */
public final class Victory {
    public enum Cause {
        FINAL_OBJECTIVE(Role.CITIZEN), ALIENS_ELIMINATED(Role.CITIZEN), CITIZENS_ELIMINATED(Role.ALIEN), TIMEOUT(Role.ALIEN), TRIAL_EXIT(null);
        /** Null when nobody wins. */
        public final Role winner;
        Cause(Role winner) { this.winner = winner; }
    }

    private Victory() {}

    /**
     * Section 01 tie rules, evaluated after one atomic event or batch: a completed final job beats everything that happened with
     * it, a complete wipe goes to the Aliens, and every valid action is processed before the clock. Null while play continues.
     */
    public static Cause resolve(boolean objectivesComplete, int livingCitizens, int livingAliens, boolean timeUp, boolean trial) {
        if (objectivesComplete) return Cause.FINAL_OBJECTIVE;
        if (livingCitizens <= 0) return Cause.CITIZENS_ELIMINATED;
        if (livingAliens <= 0 && !trial) return Cause.ALIENS_ELIMINATED;
        return timeUp ? Cause.TIMEOUT : null;
    }
}

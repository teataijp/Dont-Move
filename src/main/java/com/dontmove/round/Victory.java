package com.dontmove.round;

import com.dontmove.core.Role;

/** The ways a round ends, plus leaving a solo trial. Pure. */
public final class Victory {
    public enum Cause {
        /** ALIENS_ELIMINATED ended rounds before 1.2.0 and is only kept to read old records. */
        FINAL_OBJECTIVE(Role.CITIZEN), ALIENS_ELIMINATED(Role.CITIZEN), CITIZENS_ELIMINATED(Role.ALIEN), TIMEOUT(Role.ALIEN), TRIAL_EXIT(null);
        /** Null when nobody wins. */
        public final Role winner;
        Cause(Role winner) { this.winner = winner; }
    }

    private Victory() {}

    /**
     * Evaluated after one atomic event or batch: a completed final job beats everything that happened with it, then the last
     * Citizen's death, and every valid action is processed before the clock. Killing every Alien ends nothing: the crew still
     * has to finish its jobs in time. Null while play continues.
     */
    public static Cause resolve(boolean objectivesComplete, int livingCitizens, boolean timeUp) {
        if (objectivesComplete) return Cause.FINAL_OBJECTIVE;
        if (livingCitizens <= 0) return Cause.CITIZENS_ELIMINATED;
        return timeUp ? Cause.TIMEOUT : null;
    }
}

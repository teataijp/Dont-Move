package com.dontmove.round;

import com.dontmove.core.Stat;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** Read-only lifetime records. Server thread only. */
public final class RoundRecords {
    private RoundRecords() {}

    /** Best n profiles by a lifetime statistic; players with none are left out. Ties keep first-seen order. */
    public static List<RecordStore.Profile> top(Stat s, int n) {
        return RoundModule.ENGINE.store().profiles.values().stream().filter(p -> p.stat(s) > 0)
                .sorted(Comparator.comparingDouble((RecordStore.Profile p) -> p.stat(s)).reversed()).limit(n).toList();
    }

    public static @Nullable RecordStore.Profile profile(UUID id) { return RoundModule.ENGINE.store().profiles.get(id); }

    /** The most recent recorded round, or null. */
    public static @Nullable RecordStore.Round last() { return RoundModule.ENGINE.store().ledger.peekLast(); }
}

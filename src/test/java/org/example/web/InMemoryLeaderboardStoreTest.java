package org.example.web;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The heap-backed store against the shared contract, plus its own retention bound. */
class InMemoryLeaderboardStoreTest extends LeaderboardStoreContractTest {

    private final InMemoryLeaderboardStore store = new InMemoryLeaderboardStore();

    @Override
    protected LeaderboardStore store() {
        return store;
    }

    @Test
    void dropsTheOldestRunsOnceHistoryIsFull() {
        // Unlike the database, the heap store can't keep history forever. Fill it past the
        // bound with throwaway names, then confirm the board still works and the earliest
        // submission is gone.
        store.submit("Ancient", 10, base);
        for (int i = 0; i < InMemoryLeaderboardStore.MAX_RUNS_RETAINED; i++) {
            store.submit("Filler " + i, 20, base.plusSeconds(i + 1));
        }

        assertTrue(store.top().stream().noneMatch(e -> e.name().equals("Ancient")),
                "the eldest run should have been evicted");
        assertEquals(LeaderboardStore.MAX_ENTRIES, store.top().size());
    }
}

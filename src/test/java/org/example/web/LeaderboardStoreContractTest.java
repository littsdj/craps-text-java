package org.example.web;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Behaviour every {@link LeaderboardStore} must have, run against each implementation.
 *
 * <p>The in-memory and Postgres stores are reached by different code paths (a HashMap fold vs.
 * a {@code DISTINCT ON} query), and the sliced web tests only ever exercise the in-memory one.
 * Without a shared contract, production could rank differently from everything the test suite
 * checks. Subclasses supply the store; the assertions live here.
 */
abstract class LeaderboardStoreContractTest {

    protected final Instant base = Instant.parse("2026-07-25T12:00:00Z");

    protected abstract LeaderboardStore store();

    @BeforeEach
    void reset() {
        store().clear();
    }

    // --- ranking ---

    @Test
    void ordersByScoreDescendingAndAssignsRanks() {
        store().submit("Low", 100, base);
        store().submit("High", 900, base.plusSeconds(1));
        store().submit("Middle", 500, base.plusSeconds(2));

        List<LeaderboardEntry> board = store().top();
        assertEquals(List.of("High", "Middle", "Low"), board.stream().map(LeaderboardEntry::name).toList());
        assertEquals(List.of(1, 2, 3), board.stream().map(LeaderboardEntry::rank).toList());
    }

    @Test
    void tiesGoToWhoeverGotThereFirst() {
        store().submit("First", 300, base);
        store().submit("Second", 300, base.plusSeconds(30));

        assertEquals(List.of("First", "Second"), store().top().stream().map(LeaderboardEntry::name).toList());
    }

    @Test
    void keepsOnlyTheTopThirtyNames() {
        for (int i = 1; i <= LeaderboardStore.MAX_ENTRIES; i++) {
            store().submit("Player " + i, i * 100, base.plusSeconds(i));
        }
        assertEquals(LeaderboardStore.MAX_ENTRIES, store().top().size());

        SubmissionOutcome outcome = store().submit("Champ", 10_000, base.plusSeconds(999));
        assertEquals(1, outcome.rank());
        assertEquals(LeaderboardStore.MAX_ENTRIES, store().top().size());
        // The old bottom entry (worth 100) was pushed off the board.
        assertFalse(store().top().stream().anyMatch(e -> e.score() == 100));
    }

    @Test
    void scoreThatMissesTheBoardGetsNoRank() {
        for (int i = 1; i <= LeaderboardStore.MAX_ENTRIES; i++) {
            store().submit("Player " + i, 1000, base.plusSeconds(i));
        }

        SubmissionOutcome outcome = store().submit("TooLate", 5, base.plusSeconds(500));
        assertNull(outcome.rank());
        // Still a personal best - it's their first run - just not good enough for the board.
        assertTrue(outcome.personalBest());
        assertEquals(LeaderboardStore.MAX_ENTRIES, store().top().size());
        assertFalse(store().top().stream().anyMatch(e -> e.name().equals("TooLate")));
    }

    @Test
    void aBustedRunCanStillMakeAnEmptyBoard() {
        assertEquals(1, store().submit("Broke", 0, base).rank());
        assertEquals(0, store().top().get(0).score());
    }

    // --- one row per player ---

    @Test
    void boardShowsOnlyEachNamesBestRun() {
        store().submit("Danny", 300, base);
        store().submit("Danny", 900, base.plusSeconds(10));
        store().submit("Danny", 100, base.plusSeconds(20));

        List<LeaderboardEntry> board = store().top();
        assertEquals(1, board.size(), "one player should occupy exactly one row");
        assertEquals(900, board.get(0).score());
    }

    @Test
    void oneStrongPlayerCannotOccupyTheWholeBoard() {
        for (int i = 0; i < LeaderboardStore.MAX_ENTRIES + 5; i++) {
            store().submit("Hogger", 5000 + i, base.plusSeconds(i));
        }
        store().submit("Somebody Else", 10, base.plusSeconds(500));

        List<LeaderboardEntry> board = store().top();
        assertEquals(2, board.size());
        assertEquals("Hogger", board.get(0).name());
        assertEquals("Somebody Else", board.get(1).name());
    }

    // --- personal best ---

    @Test
    void firstRunForANameIsAPersonalBest() {
        assertTrue(store().submit("Danny", 250, base).personalBest());
    }

    @Test
    void beatingYourOwnScoreIsAPersonalBest() {
        store().submit("Danny", 250, base);
        assertTrue(store().submit("Danny", 251, base.plusSeconds(10)).personalBest());
    }

    @Test
    void worseOrEqualRunIsNotAPersonalBestButStillRanks() {
        store().submit("Danny", 250, base);

        SubmissionOutcome worse = store().submit("Danny", 100, base.plusSeconds(10));
        assertFalse(worse.personalBest());
        assertEquals(1, worse.rank(), "the player keeps their rank from the better run");

        SubmissionOutcome equal = store().submit("Danny", 250, base.plusSeconds(20));
        assertFalse(equal.personalBest(), "matching your own best doesn't displace it");

        assertEquals(250, store().top().get(0).score());
    }

    // --- validation ---

    @Test
    void rejectsBlankAndOversizedNames() {
        assertThrows(IllegalArgumentException.class, () -> store().submit(null, 10, base));
        assertThrows(IllegalArgumentException.class, () -> store().submit("   ", 10, base));
        assertThrows(IllegalArgumentException.class, () -> store().submit("\n\t", 10, base));
        assertThrows(IllegalArgumentException.class,
                () -> store().submit("x".repeat(LeaderboardStore.MAX_NAME_LENGTH + 1), 10, base));
    }

    @Test
    void rejectsNegativeScores() {
        assertThrows(IllegalArgumentException.class, () -> store().submit("Danny", -1, base));
    }

    @Test
    void storesTheNormalizedName() {
        store().submit("  Danny\nBoy  ", 100, base);
        assertEquals("DannyBoy", store().top().get(0).name());
    }

    @Test
    void normalizeNameTrimsAndStripsControlCharacters() {
        assertEquals("Danny", LeaderboardStore.normalizeName("  Danny  "));
        assertEquals("DannyBoy", LeaderboardStore.normalizeName("Danny\nBoy"));
        assertThrows(IllegalArgumentException.class, () -> LeaderboardStore.normalizeName(null));
    }
}

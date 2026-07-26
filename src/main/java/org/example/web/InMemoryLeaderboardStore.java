package org.example.web;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Heap-backed leaderboard, used when no database is configured - local dev, and the sliced
 * web tests that must stay fast and offline. The board empties on restart.
 *
 * <p>Mirrors {@link JpaLeaderboardStore} exactly: it keeps every submitted run and collapses
 * to the best per name at read time. Both are held to {@code LeaderboardStoreContractTest}.
 * The one difference is the {@link #MAX_RUNS_RETAINED} bound - the database can afford to
 * keep history forever, the heap can't.
 */
@Component
@Profile("!postgres")
public class InMemoryLeaderboardStore implements LeaderboardStore {

    /**
     * Cap on retained history. The board itself is bounded at {@link #MAX_ENTRIES} distinct
     * names, but the underlying run list isn't, so without this a long-lived dev server would
     * leak. Oldest submissions are dropped first.
     */
    static final int MAX_RUNS_RETAINED = 5_000;

    /**
     * Best score first; ties broken by who got there first, so an existing entry is never
     * displaced by a later run that merely matched it.
     */
    private static final Comparator<Run> RANKING =
            Comparator.comparingInt(Run::score).reversed().thenComparing(Run::achievedAt);

    private record Run(String name, int score, Instant achievedAt) {
    }

    // Insertion-ordered so the eldest run is cheapest to evict; guarded by `this`.
    private final Deque<Run> runs = new ArrayDeque<>();

    @Override
    public synchronized SubmissionOutcome submit(String name, int score, Instant achievedAt) {
        LeaderboardStore.validate(name, score);
        String cleanName = LeaderboardStore.normalizeName(name);

        boolean personalBest = runs.stream()
                .filter(r -> r.name().equals(cleanName))
                .noneMatch(r -> r.score() >= score);

        runs.addLast(new Run(cleanName, score, achievedAt));
        while (runs.size() > MAX_RUNS_RETAINED) {
            runs.removeFirst();
        }

        List<LeaderboardEntry> board = top();
        Integer rank = board.stream()
                .filter(e -> e.name().equals(cleanName))
                .map(LeaderboardEntry::rank)
                .findFirst()
                .orElse(null);
        return new SubmissionOutcome(rank, personalBest);
    }

    @Override
    public synchronized List<LeaderboardEntry> top() {
        // Best run per name...
        Map<String, Run> bestByName = new HashMap<>();
        for (Run run : runs) {
            bestByName.merge(run.name(), run, (a, b) -> RANKING.compare(a, b) <= 0 ? a : b);
        }
        // ...then rank those against each other.
        List<Run> best = new ArrayList<>(bestByName.values());
        best.sort(RANKING);

        List<LeaderboardEntry> ranked = new ArrayList<>();
        for (int i = 0; i < Math.min(best.size(), MAX_ENTRIES); i++) {
            Run run = best.get(i);
            ranked.add(new LeaderboardEntry(i + 1, run.name(), run.score(), run.achievedAt()));
        }
        return ranked;
    }

    @Override
    public synchronized void clear() {
        runs.clear();
    }
}

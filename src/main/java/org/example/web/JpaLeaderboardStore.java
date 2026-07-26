package org.example.web;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Postgres-backed leaderboard (Neon in production), active under the {@code postgres} profile.
 * Unlike {@link InMemoryLeaderboardStore} this keeps every run forever - a run row is on the
 * order of 100 bytes, so history is effectively free at this scale.
 */
@Component
@Profile("postgres")
public class JpaLeaderboardStore implements LeaderboardStore {

    private final ChallengeRunRepository runs;

    public JpaLeaderboardStore(ChallengeRunRepository runs) {
        this.runs = runs;
    }

    /**
     * Transactional so the insert and the rank read see one consistent state. Concurrent
     * submissions can still interleave between transactions, which only means a returned rank
     * is a snapshot at commit time - acceptable for a leaderboard, and not worth locking the
     * table over.
     */
    @Override
    @Transactional
    public SubmissionOutcome submit(String name, int score, Instant achievedAt) {
        LeaderboardStore.validate(name, score);
        String cleanName = LeaderboardStore.normalizeName(name);

        Integer previousBest = runs.findBestScoreFor(cleanName);
        boolean personalBest = previousBest == null || score > previousBest;

        runs.save(new ChallengeRun(cleanName, score, achievedAt));

        Integer rank = top().stream()
                .filter(e -> e.name().equals(cleanName))
                .map(LeaderboardEntry::rank)
                .findFirst()
                .orElse(null);
        return new SubmissionOutcome(rank, personalBest);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LeaderboardEntry> top() {
        List<ChallengeRun> board = runs.findBoard(MAX_ENTRIES);
        List<LeaderboardEntry> ranked = new ArrayList<>(board.size());
        for (int i = 0; i < board.size(); i++) {
            ChallengeRun run = board.get(i);
            ranked.add(new LeaderboardEntry(i + 1, run.getName(), run.getScore(), run.getAchievedAt()));
        }
        return ranked;
    }

    @Override
    @Transactional
    public void clear() {
        runs.deleteAllInBatch();
    }
}

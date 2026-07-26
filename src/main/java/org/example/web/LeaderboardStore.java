package org.example.web;

import java.time.Instant;
import java.util.List;

/**
 * The 20-Roll Challenge leaderboard.
 *
 * <p><b>Every submitted run is stored</b>, but the board shows only each name's best. That
 * collapse is deliberate: without it, one strong player posting thirty runs occupies the
 * whole board, which got much worse once scores stopped being wiped on every restart. Keeping
 * the full history is what makes the collapse possible, and leaves the door open for
 * score-distribution stats later.
 *
 * <p>Scores are never accepted from the client - callers pass a score read off a finished
 * {@code ChallengeSession}, so the only way onto the board is to actually play a run.
 *
 * <p>Two implementations, kept honest by a shared contract test:
 * {@link InMemoryLeaderboardStore} (no database; local dev and the sliced web tests) and
 * {@link JpaLeaderboardStore} (Postgres, active under the {@code postgres} profile).
 */
public interface LeaderboardStore {
    /** How many rows the board shows. Distinct players, since the board is collapsed by name. */
    int MAX_ENTRIES = 30;

    /** Long enough for a real name or a handle, short enough not to wreck the table layout. */
    int MAX_NAME_LENGTH = 20;

    /**
     * Records a finished run.
     *
     * @throws IllegalArgumentException if the name is blank or too long, or the score is negative
     */
    SubmissionOutcome submit(String name, int score, Instant achievedAt);

    /** The current board, best first, one row per player. Never longer than {@link #MAX_ENTRIES}. */
    List<LeaderboardEntry> top();

    /** Test hook - the store is a singleton bean, so tests need a way back to a clean slate. */
    void clear();

    /**
     * Trims the name and strips control characters (which would otherwise let a submission
     * smuggle newlines or terminal escapes into the board). Static so the controller can
     * validate a name <em>before</em> claiming a run's single submission.
     */
    static String normalizeName(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("Name is required");
        }
        String cleaned = raw.codePoints()
                .filter(cp -> !Character.isISOControl(cp))
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
                .toString()
                .trim();
        if (cleaned.isEmpty()) {
            throw new IllegalArgumentException("Name is required");
        }
        if (cleaned.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("Name cannot be longer than " + MAX_NAME_LENGTH + " characters");
        }
        return cleaned;
    }

    /** Shared guard so both implementations reject the same inputs. */
    static void validate(String name, int score) {
        normalizeName(name);
        if (score < 0) {
            throw new IllegalArgumentException("Score cannot be negative");
        }
    }
}

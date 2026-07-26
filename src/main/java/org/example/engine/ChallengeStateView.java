package org.example.engine;

/**
 * Serializable snapshot of a challenge run: the underlying table state plus the
 * challenge-specific progress fields.
 *
 * @param finalScore null while the run is IN_PROGRESS; set once it ends
 * @param scoreSubmitted whether this run's score has already been sent to the leaderboard
 *                       (a run can only be submitted once)
 */
public record ChallengeStateView(GameStateView state,
                                 int rollsUsed,
                                 int rollsRemaining,
                                 int rollLimit,
                                 ChallengeStatus status,
                                 Integer finalScore,
                                 boolean scoreSubmitted) {
}

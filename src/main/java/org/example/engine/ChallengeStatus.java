package org.example.engine;

/** Lifecycle of a {@link ChallengeSession}. Anything other than IN_PROGRESS is terminal. */
public enum ChallengeStatus {
    /** Rolls remain and the player still has money or action on the table. */
    IN_PROGRESS,
    /** Ran out of money before the roll limit: no cash and nothing live. Score is 0. */
    BUSTED,
    /** Used all the rolls. Live bets were returned and the bankroll became the score. */
    COMPLETE
}

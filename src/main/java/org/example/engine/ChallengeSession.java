package org.example.engine;

/**
 * The 20-Roll Challenge: a scored, fixed-length game mode wrapped around a {@link GameSession}.
 *
 * <p>Every run starts from the same {@link #STARTING_BANKROLL} so that scores are directly
 * comparable on the leaderboard — the bankroll is not player-configurable here, unlike the
 * free-play {@code /api/games} sessions. The player gets {@link #ROLL_LIMIT} rolls to build the
 * bankroll as high as they can; whatever they finish with is their score.
 *
 * <p>A run ends one of two ways:
 * <ul>
 *   <li><b>BUSTED</b> — after a roll they have no cash <em>and</em> nothing live on the table.
 *       Holding an all-in place bet is not a bust: the bet still gets to resolve first.</li>
 *   <li><b>COMPLETE</b> — the roll limit is reached. Any still-live bets are returned at face
 *       value (see {@link GameSession#returnAllBets()}) and folded into the score, so a player
 *       is never punished for having action working on the last roll.</li>
 * </ul>
 *
 * <p>Composes {@code GameSession} rather than extending it so the challenge rules can't be
 * bypassed: betting and rolling are only reachable through the guards here.
 */
public class ChallengeSession {
    /** Same stake for every run — a leaderboard only means something if the field is level. */
    public static final int STARTING_BANKROLL = 200;

    /** How many rolls a run gets. The mode is named after this number; changing it renames the mode. */
    public static final int ROLL_LIMIT = 20;

    private final GameSession session = new GameSession(STARTING_BANKROLL);

    private int rollsUsed = 0;
    private ChallengeStatus status = ChallengeStatus.IN_PROGRESS;
    private Integer finalScore = null;
    private boolean scoreSubmitted = false;

    public String getId() {
        return session.getId();
    }

    public synchronized void placeBet(BetType type, Integer number, int amount) {
        requireInProgress();
        session.placeBet(type, number, amount);
    }

    public synchronized void pullBet(String betId) {
        requireInProgress();
        session.pullBet(betId);
    }

    public synchronized ChallengeRollResult roll() {
        requireInProgress();
        return finish(session.roll());
    }

    /** Counts the roll, ends the run if that was the last one, and re-snapshots after settling. */
    private ChallengeRollResult finish(RollResult result) {
        rollsUsed++;
        settleIfOver();
        return new ChallengeRollResult(result.die1(), result.die2(), result.total(),
                result.pointBefore(), result.pointAfter(), result.outcomes(), snapshot());
    }

    /**
     * Ends the run if this roll was the last one or left the player with nothing. Bust is
     * checked first so that going broke exactly on the final roll reads as BUSTED rather than
     * as a completed run worth $0.
     */
    private void settleIfOver() {
        if (session.getBankroll() == 0 && session.getBets().isEmpty()) {
            status = ChallengeStatus.BUSTED;
            finalScore = 0;
        } else if (rollsUsed >= ROLL_LIMIT) {
            session.returnAllBets();
            status = ChallengeStatus.COMPLETE;
            finalScore = session.getBankroll();
        }
    }

    private void requireInProgress() {
        if (status != ChallengeStatus.IN_PROGRESS) {
            throw new IllegalStateException("This challenge run is already over");
        }
    }

    /** @return the score, once the run is over. */
    public synchronized int getFinalScore() {
        if (finalScore == null) {
            throw new IllegalStateException("This challenge run is still in progress");
        }
        return finalScore;
    }

    public synchronized ChallengeStatus getStatus() {
        return status;
    }

    public synchronized boolean isScoreSubmitted() {
        return scoreSubmitted;
    }

    /**
     * Claims this run's score for a single leaderboard submission. Returns the score and flips
     * the submitted flag in one atomic step so a double-clicked (or replayed) submit can't put
     * the same run on the board twice.
     */
    public synchronized int claimScoreForSubmission() {
        if (finalScore == null) {
            throw new IllegalStateException("Finish the challenge before submitting a score");
        }
        if (scoreSubmitted) {
            throw new IllegalStateException("This run's score has already been submitted");
        }
        scoreSubmitted = true;
        return finalScore;
    }

    public synchronized ChallengeStateView snapshot() {
        return new ChallengeStateView(session.snapshot(), rollsUsed, ROLL_LIMIT - rollsUsed,
                ROLL_LIMIT, status, finalScore, scoreSubmitted);
    }

    /** Package-visible deterministic roll for tests. */
    synchronized ChallengeRollResult roll(int die1, int die2) {
        requireInProgress();
        return finish(session.roll(die1, die2));
    }
}

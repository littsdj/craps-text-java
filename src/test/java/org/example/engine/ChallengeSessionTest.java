package org.example.engine;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Covers the rules the challenge layers on top of GameSession: the roll limit, the two ways a
 * run ends, the end-of-run settlement, and the one-submission-per-run guarantee. Betting and
 * payout maths are GameSessionTest's job.
 */
class ChallengeSessionTest {

    @Test
    void startsWithFixedBankrollAndFullRollCount() {
        ChallengeSession run = new ChallengeSession();
        ChallengeStateView view = run.snapshot();

        assertEquals(ChallengeSession.STARTING_BANKROLL, view.state().bankroll());
        assertEquals(0, view.rollsUsed());
        assertEquals(ChallengeSession.ROLL_LIMIT, view.rollsRemaining());
        assertEquals(ChallengeStatus.IN_PROGRESS, view.status());
        assertNull(view.finalScore());
        assertFalse(view.scoreSubmitted());
    }

    @Test
    void runCompletesAfterExactlyTwentyRolls() {
        ChallengeSession run = new ChallengeSession();
        for (int i = 1; i < ChallengeSession.ROLL_LIMIT; i++) {
            ChallengeRollResult result = run.roll(1, 3); // 4: establishes/keeps a point, never a 7
            assertEquals(ChallengeStatus.IN_PROGRESS, result.challenge().status());
            assertEquals(ChallengeSession.ROLL_LIMIT - i, result.challenge().rollsRemaining());
        }

        ChallengeRollResult last = run.roll(1, 3);
        assertEquals(ChallengeStatus.COMPLETE, last.challenge().status());
        assertEquals(0, last.challenge().rollsRemaining());
        assertEquals(ChallengeSession.ROLL_LIMIT, last.challenge().rollsUsed());
    }

    @Test
    void liveBetsAreReturnedAndCountedInTheFinalScore() {
        ChallengeSession run = new ChallengeSession();
        run.placeBet(BetType.PASS_LINE, null, 10);
        run.roll(1, 3); // point = 4; the $10 line bet is now working and unpullable
        run.placeBet(BetType.PLACE, 8, 12);

        // Burn the remaining rolls on 5s: not the point, not a 7, not the place number, so
        // nothing resolves and both bets are still live when the limit hits.
        for (int i = 2; i <= ChallengeSession.ROLL_LIMIT; i++) {
            run.roll(2, 3);
        }

        ChallengeStateView view = run.snapshot();
        assertEquals(ChallengeStatus.COMPLETE, view.status());
        // $200 - 10 - 12 = 178 in cash, plus the $22 returned = the original $200.
        assertEquals(ChallengeSession.STARTING_BANKROLL, view.state().bankroll());
        assertEquals(ChallengeSession.STARTING_BANKROLL, run.getFinalScore());
        assertTrue(view.state().bets().isEmpty(), "settled bets should be off the table");
    }

    @Test
    void bustsWhenOutOfCashAndOffTheTable() {
        ChallengeSession run = new ChallengeSession();
        run.placeBet(BetType.PASS_LINE, null, ChallengeSession.STARTING_BANKROLL); // all in

        ChallengeRollResult craps = run.roll(1, 1); // craps 2 on the come-out: line bet dies
        assertEquals(ChallengeStatus.BUSTED, craps.challenge().status());
        assertEquals(0, run.getFinalScore());
        assertEquals(1, craps.challenge().rollsUsed());
    }

    @Test
    void allInBetStillGetsToResolveBeforeBustIsCalled() {
        ChallengeSession run = new ChallengeSession();
        run.placeBet(BetType.PASS_LINE, null, ChallengeSession.STARTING_BANKROLL);

        // Point established: no cash left, but the line bet is live, so this is not a bust.
        ChallengeRollResult established = run.roll(1, 3);
        assertEquals(0, established.challenge().state().bankroll());
        assertEquals(ChallengeStatus.IN_PROGRESS, established.challenge().status());

        run.roll(1, 3); // point made: paid 2:1 on the stake
        assertEquals(ChallengeStatus.IN_PROGRESS, run.getStatus());
        assertEquals(ChallengeSession.STARTING_BANKROLL * 2, run.snapshot().state().bankroll());
    }

    @Test
    void bustOnTheFinalRollReportsBustedRatherThanComplete() {
        ChallengeSession run = new ChallengeSession();
        for (int i = 1; i < ChallengeSession.ROLL_LIMIT; i++) {
            run.roll(1, 3);
        }
        // One roll left; shove everything onto a place bet that a 7 will kill.
        run.placeBet(BetType.PLACE, 8, ChallengeSession.STARTING_BANKROLL);

        ChallengeRollResult last = run.roll(3, 4); // seven-out
        assertEquals(ChallengeStatus.BUSTED, last.challenge().status());
        assertEquals(0, run.getFinalScore());
    }

    @Test
    void bettingAndRollingAreRejectedOnceTheRunIsOver() {
        ChallengeSession run = new ChallengeSession();
        for (int i = 0; i < ChallengeSession.ROLL_LIMIT; i++) {
            run.roll(1, 3);
        }

        assertThrows(IllegalStateException.class, run::roll);
        assertThrows(IllegalStateException.class, () -> run.placeBet(BetType.PASS_LINE, null, 10));
        assertThrows(IllegalStateException.class, () -> run.pullBet("whatever"));
    }

    @Test
    void scoreIsUnavailableUntilTheRunEnds() {
        ChallengeSession run = new ChallengeSession();
        assertThrows(IllegalStateException.class, run::getFinalScore);
        assertThrows(IllegalStateException.class, run::claimScoreForSubmission);
    }

    @Test
    void scoreCanOnlyBeClaimedOnce() {
        ChallengeSession run = new ChallengeSession();
        for (int i = 0; i < ChallengeSession.ROLL_LIMIT; i++) {
            run.roll(1, 3);
        }

        assertFalse(run.isScoreSubmitted());
        assertEquals(ChallengeSession.STARTING_BANKROLL, run.claimScoreForSubmission());
        assertTrue(run.isScoreSubmitted());
        assertTrue(run.snapshot().scoreSubmitted());
        assertThrows(IllegalStateException.class, run::claimScoreForSubmission);
    }
}

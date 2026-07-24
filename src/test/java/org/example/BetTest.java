package org.example;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BetTest {

    @Test
    void sameKeepsBetAmountAndReturnsFullPayout() {
        Bet bet = new PlaceBet(6, 100);

        int delta = bet.applyPressDecision(PressChoice.SAME, 70, 0);

        assertEquals(70, delta);
        assertEquals(100, bet.getBetAmount());
        assertFalse(bet.getIsDead());
    }

    @Test
    void pullMarksBetDeadAndReturnsPayoutPlusOriginalWager() {
        Bet bet = new PlaceBet(6, 100);

        int delta = bet.applyPressDecision(PressChoice.PULL, 70, 0);

        assertEquals(170, delta);
        assertTrue(bet.getIsDead());
    }

    @Test
    void increaseAddsToBetAmountAndReturnsRemainingPayout() {
        Bet bet = new PlaceBet(6, 100);

        int delta = bet.applyPressDecision(PressChoice.INCREASE, 70, 30);

        assertEquals(40, delta);
        assertEquals(130, bet.getBetAmount());
    }

    @Test
    void doubleCostsExactlyOneAdditionalUnitOfOriginalWager() {
        Bet bet = new PlaceBet(6, 100);

        int delta = bet.applyPressDecision(PressChoice.DOUBLE, 70, 0);

        assertEquals(200, bet.getBetAmount());
        assertEquals(70 - 100, delta); // payout minus the ORIGINAL wager, not the new doubled amount
    }
}

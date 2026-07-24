package org.example;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ComeBetTest {

    @Test
    void sevenAndElevenWinBeforeTraveling() {
        for (int roll : new int[]{7, 11}) {
            ComeBet bet = new ComeBet(50);

            BetResolution resolution = bet.resolve(roll, 6);

            assertEquals(BetOutcome.WON, resolution.getOutcome());
            assertEquals(50, resolution.getPayout());
            assertFalse(bet.getIsDead());
        }
    }

    @Test
    void twoThreeTwelveLoseBeforeTraveling() {
        for (int roll : new int[]{2, 3, 12}) {
            ComeBet bet = new ComeBet(50);

            BetResolution resolution = bet.resolve(roll, 6);

            assertEquals(BetOutcome.LOST, resolution.getOutcome());
            assertTrue(bet.getIsDead());
        }
    }

    @Test
    void pointNumberTravelsAndTakesNoAction() {
        ComeBet bet = new ComeBet(50);

        BetResolution resolution = bet.resolve(5, 6);

        assertEquals(BetOutcome.NO_ACTION, resolution.getOutcome());
        assertEquals(5, bet.getDecisionValue());
        assertEquals("Come Bet on 5", bet.getBetName());
        assertFalse(bet.getIsDead());
    }

    @Test
    void repeatingTraveledNumberWins() {
        ComeBet bet = new ComeBet(50);
        bet.resolve(5, 6);

        BetResolution resolution = bet.resolve(5, 6);

        assertEquals(BetOutcome.WON, resolution.getOutcome());
        assertEquals(50, resolution.getPayout());
        assertFalse(bet.getIsDead());
    }

    @Test
    void sevenOutAfterTravelingLoses() {
        ComeBet bet = new ComeBet(50);
        bet.resolve(5, 6);

        BetResolution resolution = bet.resolve(7, 0);

        assertEquals(BetOutcome.LOST, resolution.getOutcome());
        assertTrue(bet.getIsDead());
    }

    @Test
    void pullableOnlyBeforeTraveling() {
        ComeBet bet = new ComeBet(50);

        assertTrue(bet.isPullable());

        bet.resolve(5, 6);

        assertFalse(bet.isPullable());
    }
}

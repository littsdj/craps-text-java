package org.example;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DontComeBetTest {

    @Test
    void sevenAndElevenLoseBeforeTraveling() {
        for (int roll : new int[]{7, 11}) {
            DontComeBet bet = new DontComeBet(50);

            BetResolution resolution = bet.resolve(roll, 6);

            assertEquals(BetOutcome.LOST, resolution.getOutcome());
            assertTrue(bet.getIsDead());
        }
    }

    @Test
    void twoAndThreeWinBeforeTraveling() {
        for (int roll : new int[]{2, 3}) {
            DontComeBet bet = new DontComeBet(50);

            BetResolution resolution = bet.resolve(roll, 6);

            assertEquals(BetOutcome.WON, resolution.getOutcome());
            assertEquals(50, resolution.getPayout());
            assertFalse(bet.getIsDead());
        }
    }

    @Test
    void twelvePushesNoAction() {
        DontComeBet bet = new DontComeBet(50);

        BetResolution resolution = bet.resolve(12, 6);

        assertEquals(BetOutcome.NO_ACTION, resolution.getOutcome());
        assertFalse(bet.getIsDead());
    }

    @Test
    void pointNumberTravelsAndTakesNoAction() {
        DontComeBet bet = new DontComeBet(50);

        BetResolution resolution = bet.resolve(5, 6);

        assertEquals(BetOutcome.NO_ACTION, resolution.getOutcome());
        assertEquals(5, bet.getDecisionValue());
        assertEquals("Don't Come Bet on 5", bet.getBetName());
        assertFalse(bet.getIsDead());
    }

    @Test
    void sevenAfterTravelingWins() {
        DontComeBet bet = new DontComeBet(50);
        bet.resolve(5, 6);

        BetResolution resolution = bet.resolve(7, 0);

        assertEquals(BetOutcome.WON, resolution.getOutcome());
        assertEquals(50, resolution.getPayout());
        assertFalse(bet.getIsDead());
    }

    @Test
    void hittingTraveledNumberLoses() {
        DontComeBet bet = new DontComeBet(50);
        bet.resolve(5, 6);

        BetResolution resolution = bet.resolve(5, 6);

        assertEquals(BetOutcome.LOST, resolution.getOutcome());
        assertTrue(bet.getIsDead());
    }
}

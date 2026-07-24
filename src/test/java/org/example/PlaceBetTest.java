package org.example;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlaceBetTest {

    @Test
    void fourAndTenPayNineToFive() {
        PlaceBet bet = new PlaceBet(4, 25);

        BetResolution resolution = bet.resolve(4, 4);

        assertEquals(BetOutcome.WON, resolution.getOutcome());
        assertEquals((25 * 9) / 5, resolution.getPayout());
    }

    @Test
    void fiveAndNinePaySevenToFive() {
        PlaceBet bet = new PlaceBet(5, 25);

        BetResolution resolution = bet.resolve(5, 5);

        assertEquals((25 * 7) / 5, resolution.getPayout());
    }

    @Test
    void sixAndEightPaySevenToSix() {
        PlaceBet bet = new PlaceBet(6, 30);

        BetResolution resolution = bet.resolve(6, 6);

        assertEquals((30 * 7) / 6, resolution.getPayout());
    }

    @Test
    void integerDivisionRoundsDownOnUnevenAmounts() {
        PlaceBet bet = new PlaceBet(6, 10); // 10*7/6 = 11.67 -> rounds down to 11

        BetResolution resolution = bet.resolve(6, 6);

        assertEquals(11, resolution.getPayout());
    }

    @Test
    void sevenLosesWhenPointIsOn() {
        PlaceBet bet = new PlaceBet(6, 30);

        BetResolution resolution = bet.resolve(7, 6);

        assertEquals(BetOutcome.LOST, resolution.getOutcome());
        assertTrue(bet.getIsDead());
    }

    @Test
    void irrelevantRollTakesNoAction() {
        PlaceBet bet = new PlaceBet(6, 30);

        BetResolution resolution = bet.resolve(9, 6);

        assertEquals(BetOutcome.NO_ACTION, resolution.getOutcome());
        assertFalse(bet.getIsDead());
    }

    @Test
    void inactiveWhenPointIsOff() {
        PlaceBet bet = new PlaceBet(6, 30);

        BetResolution resolution = bet.resolve(6, 0);

        assertEquals(BetOutcome.NO_ACTION, resolution.getOutcome());
    }
}

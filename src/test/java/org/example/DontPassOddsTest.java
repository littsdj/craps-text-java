package org.example;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DontPassOddsTest {

    @Test
    void pointFourOrTenPaysHalfOnSevenOut() {
        DontPassOdds bet = new DontPassOdds(4, 50);

        BetResolution resolution = bet.resolve(7, 4);

        assertEquals(BetOutcome.WON, resolution.getOutcome());
        assertEquals(25, resolution.getPayout());
        assertFalse(bet.getIsDead());
    }

    @Test
    void pointFiveOrNinePaysTwoThirdsOnSevenOut() {
        DontPassOdds bet = new DontPassOdds(9, 60);

        BetResolution resolution = bet.resolve(7, 9);

        assertEquals(BetOutcome.WON, resolution.getOutcome());
        assertEquals(40, resolution.getPayout());
    }

    @Test
    void pointSixOrEightPaysFiveSixthsOnSevenOut() {
        DontPassOdds bet = new DontPassOdds(6, 60);

        BetResolution resolution = bet.resolve(7, 6);

        assertEquals(BetOutcome.WON, resolution.getOutcome());
        assertEquals(50, resolution.getPayout());
    }

    @Test
    void hittingThePointLoses() {
        DontPassOdds bet = new DontPassOdds(6, 50);

        BetResolution resolution = bet.resolve(6, 6);

        assertEquals(BetOutcome.LOST, resolution.getOutcome());
        assertTrue(bet.getIsDead());
    }

    @Test
    void otherRollsTakeNoAction() {
        DontPassOdds bet = new DontPassOdds(6, 50);

        BetResolution resolution = bet.resolve(5, 6);

        assertEquals(BetOutcome.NO_ACTION, resolution.getOutcome());
        assertFalse(bet.getIsDead());
    }
}

package org.example;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PassLineOddsTest {

    @Test
    void pointFourOrTenPaysDoubleOnHit() {
        PassLineOdds bet = new PassLineOdds(4, 50);

        BetResolution resolution = bet.resolve(4, 4);

        assertEquals(BetOutcome.WON, resolution.getOutcome());
        assertEquals(100, resolution.getPayout());
        assertFalse(bet.getIsDead());
    }

    @Test
    void pointFiveOrNinePaysThreeToTwoOnHit() {
        PassLineOdds bet = new PassLineOdds(9, 50);

        BetResolution resolution = bet.resolve(9, 9);

        assertEquals(BetOutcome.WON, resolution.getOutcome());
        assertEquals(75, resolution.getPayout());
    }

    @Test
    void pointSixOrEightPaysSixToFiveOnHit() {
        PassLineOdds bet = new PassLineOdds(6, 50);

        BetResolution resolution = bet.resolve(6, 6);

        assertEquals(BetOutcome.WON, resolution.getOutcome());
        assertEquals(60, resolution.getPayout());
    }

    @Test
    void sevenOutLoses() {
        PassLineOdds bet = new PassLineOdds(6, 50);

        BetResolution resolution = bet.resolve(7, 6);

        assertEquals(BetOutcome.LOST, resolution.getOutcome());
        assertTrue(bet.getIsDead());
    }

    @Test
    void otherRollsTakeNoAction() {
        PassLineOdds bet = new PassLineOdds(6, 50);

        BetResolution resolution = bet.resolve(5, 6);

        assertEquals(BetOutcome.NO_ACTION, resolution.getOutcome());
        assertFalse(bet.getIsDead());
    }
}

package org.example;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PassLineTest {

    @Test
    void comeoutSevenWins() {
        PassLine bet = new PassLine(50);

        BetResolution resolution = bet.resolve(7, 0);

        assertEquals(BetOutcome.WON, resolution.getOutcome());
        assertEquals(50, resolution.getPayout());
        assertFalse(bet.getIsDead());
    }

    @Test
    void comeoutElevenWins() {
        PassLine bet = new PassLine(50);

        BetResolution resolution = bet.resolve(11, 0);

        assertEquals(BetOutcome.WON, resolution.getOutcome());
        assertEquals(50, resolution.getPayout());
    }

    @Test
    void comeoutCrapsLoses() {
        for (int roll : new int[]{2, 3, 12}) {
            PassLine bet = new PassLine(50);

            BetResolution resolution = bet.resolve(roll, 0);

            assertEquals(BetOutcome.LOST, resolution.getOutcome());
            assertTrue(bet.getIsDead());
        }
    }

    @Test
    void comeoutPointNumberEstablishesPointAndTakesNoAction() {
        PassLine bet = new PassLine(50);

        BetResolution resolution = bet.resolve(6, 0);

        assertEquals(BetOutcome.NO_ACTION, resolution.getOutcome());
        assertEquals(6, bet.getDecisionValue());
        assertFalse(bet.getIsDead());
    }

    @Test
    void pointPhaseHittingPointWins() {
        PassLine bet = new PassLine(50);
        bet.resolve(6, 0);

        BetResolution resolution = bet.resolve(6, 6);

        assertEquals(BetOutcome.WON, resolution.getOutcome());
        assertEquals(50, resolution.getPayout());
    }

    @Test
    void pointPhaseSevenOutLoses() {
        PassLine bet = new PassLine(50);
        bet.resolve(6, 0);

        BetResolution resolution = bet.resolve(7, 6);

        assertEquals(BetOutcome.LOST, resolution.getOutcome());
        assertTrue(bet.getIsDead());
    }

    @Test
    void pullableBeforePointEstablished() {
        PassLine bet = new PassLine(50);

        assertTrue(bet.isPullable());
    }

    @Test
    void notPullableAfterPointEstablished() {
        PassLine bet = new PassLine(50);
        bet.resolve(6, 0);

        assertFalse(bet.isPullable());
    }
}

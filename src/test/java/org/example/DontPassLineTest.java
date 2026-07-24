package org.example;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DontPassLineTest {

    @Test
    void comeoutSevenLoses() {
        DontPassLine bet = new DontPassLine(50);

        BetResolution resolution = bet.resolve(7, 0);

        assertEquals(BetOutcome.LOST, resolution.getOutcome());
        assertTrue(bet.getIsDead());
    }

    @Test
    void comeoutElevenLoses() {
        DontPassLine bet = new DontPassLine(50);

        BetResolution resolution = bet.resolve(11, 0);

        assertEquals(BetOutcome.LOST, resolution.getOutcome());
        assertTrue(bet.getIsDead());
    }

    @Test
    void comeoutTwoAndThreeWin() {
        for (int roll : new int[]{2, 3}) {
            DontPassLine bet = new DontPassLine(50);

            BetResolution resolution = bet.resolve(roll, 0);

            assertEquals(BetOutcome.WON, resolution.getOutcome());
            assertEquals(50, resolution.getPayout());
            assertFalse(bet.getIsDead());
        }
    }

    @Test
    void comeoutTwelvePushesNoAction() {
        DontPassLine bet = new DontPassLine(50);

        BetResolution resolution = bet.resolve(12, 0);

        assertEquals(BetOutcome.NO_ACTION, resolution.getOutcome());
        assertFalse(bet.getIsDead());
    }

    @Test
    void comeoutPointNumberEstablishesPointAndTakesNoAction() {
        DontPassLine bet = new DontPassLine(50);

        BetResolution resolution = bet.resolve(6, 0);

        assertEquals(BetOutcome.NO_ACTION, resolution.getOutcome());
        assertEquals(6, bet.getDecisionValue());
        assertFalse(bet.getIsDead());
    }

    @Test
    void pointPhaseSevenOutWins() {
        DontPassLine bet = new DontPassLine(50);
        bet.resolve(6, 0);

        BetResolution resolution = bet.resolve(7, 6);

        assertEquals(BetOutcome.WON, resolution.getOutcome());
        assertEquals(50, resolution.getPayout());
        assertFalse(bet.getIsDead());
    }

    @Test
    void pointPhaseHittingPointLoses() {
        DontPassLine bet = new DontPassLine(50);
        bet.resolve(6, 0);

        BetResolution resolution = bet.resolve(6, 6);

        assertEquals(BetOutcome.LOST, resolution.getOutcome());
        assertTrue(bet.getIsDead());
    }

    @Test
    void pullableBeforeAndAfterPointEstablished() {
        DontPassLine bet = new DontPassLine(50);

        assertTrue(bet.isPullable());

        bet.resolve(6, 0);

        assertTrue(bet.isPullable());
    }
}

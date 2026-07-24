package org.example;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FieldBetTest {

    @Test
    void twoAndTwelvePayDouble() {
        for (int roll : new int[]{2, 12}) {
            FieldBet bet = new FieldBet(50);

            BetResolution resolution = bet.resolve(roll, 0);

            assertEquals(BetOutcome.WON, resolution.getOutcome());
            assertEquals(100, resolution.getPayout());
            assertFalse(bet.getIsDead());
        }
    }

    @Test
    void threeFourNineTenElevenPayEvenMoney() {
        for (int roll : new int[]{3, 4, 9, 10, 11}) {
            FieldBet bet = new FieldBet(50);

            BetResolution resolution = bet.resolve(roll, 0);

            assertEquals(BetOutcome.WON, resolution.getOutcome());
            assertEquals(50, resolution.getPayout());
        }
    }

    @Test
    void fiveSixSevenEightLose() {
        for (int roll : new int[]{5, 6, 7, 8}) {
            FieldBet bet = new FieldBet(50);

            BetResolution resolution = bet.resolve(roll, 0);

            assertEquals(BetOutcome.LOST, resolution.getOutcome());
            assertTrue(bet.getIsDead());
        }
    }

    @Test
    void resolvesTheSameRegardlessOfPoint() {
        FieldBet bet = new FieldBet(50);

        BetResolution resolution = bet.resolve(4, 8);

        assertEquals(BetOutcome.WON, resolution.getOutcome());
        assertEquals(50, resolution.getPayout());
    }
}

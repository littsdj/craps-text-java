package org.example.simulator;

import java.util.Map;

/**
 * Describes a repeatable betting pattern to run through the simulator: a flat pass-line
 * wager placed on every come-out, plus a fixed set of place bets placed once a point is
 * established. placeBets keys must be one of 4, 5, 6, 8, 9, 10.
 */
public record Strategy(
        int startingBankroll,
        int passLineAmount,
        Map<Integer, Integer> placeBets,
        int numShooters,
        int maxRollsPerShooter
) {
}

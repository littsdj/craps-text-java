package org.example.simulator;

import org.example.engine.GameSession;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SimulatorServiceTest {

    private final SimulatorService service = new SimulatorService();

    @Test
    void runsAndReturnsWellFormedResults() {
        Strategy strategy = new Strategy(500, 10, Map.of(6, 12, 8, 12), 200, 50);
        SimulationResult result = service.simulate(strategy);

        assertEquals(200, result.numShooters());
        assertEquals(200, result.finalBankrolls().size());
        assertEquals(result.numShooters(), result.bustCount() + countNonBust(result));
        assertTrue(result.bustRatePercent() >= 0 && result.bustRatePercent() <= 100);
        assertTrue(result.minFinalBankroll() <= result.medianFinalBankroll());
        assertTrue(result.medianFinalBankroll() <= result.maxFinalBankroll());
        assertTrue(result.averageFinalBankroll() >= result.minFinalBankroll());
        assertTrue(result.averageFinalBankroll() <= result.maxFinalBankroll());
        assertTrue(result.sampleTrajectory().size() <= 50);
    }

    @Test
    void reportsWagerNetAndHouseEdge() {
        Strategy strategy = new Strategy(500, 10, Map.of(6, 12, 8, 12), 400, 80);
        SimulationResult result = service.simulate(strategy);

        assertTrue(result.totalWagered() > 0, "some money should have been wagered");

        // netResult must equal (sum of final bankrolls) - (starting bankroll * shooters).
        long expectedNet = result.finalBankrolls().stream().mapToLong(Integer::longValue).sum()
                - 500L * result.numShooters();
        assertEquals(expectedNet, result.netResult());

        // houseEdge = -net / wagered * 100, and must be consistent with those two fields.
        double expectedEdge = (-result.netResult() * 100.0) / result.totalWagered();
        assertEquals(expectedEdge, result.houseEdgePercent(), 1e-9);
        // These are negative-EV bets, so over 400 shooters the empirical edge should land in a
        // sane band around the true ~1.4-1.5% (wide bounds to stay non-flaky).
        assertTrue(result.houseEdgePercent() > -10 && result.houseEdgePercent() < 15,
                "house edge out of sane range: " + result.houseEdgePercent());
    }

    @Test
    void clampsShooterAndRollCounts() {
        // maxRolls=1 keeps this cheap even though shooters is clamped up to the ceiling.
        Strategy strategy = new Strategy(500, 10, Map.of(), 99_999, 1);
        SimulationResult result = service.simulate(strategy);
        assertEquals(3000, result.numShooters());
        assertEquals(1, result.maxRollsPerShooter());
    }

    @Test
    void nonPositiveOrOversizedInputsDefaultOrClamp() {
        // Zero/negative sizing falls back to defaults rather than erroring.
        Strategy strategy = new Strategy(500, 10, Map.of(), 0, 0);
        SimulationResult result = service.simulate(strategy);
        assertEquals(500, result.numShooters());
        assertEquals(150, result.maxRollsPerShooter());
    }

    @Test
    void rejectsBadStrategies() {
        assertThrows(IllegalArgumentException.class,
                () -> service.simulate(new Strategy(0, 10, Map.of(), 10, 10)));
        assertThrows(IllegalArgumentException.class,
                () -> service.simulate(new Strategy(GameSession.MAX_BANKROLL + 1, 10, Map.of(), 10, 10)));
        assertThrows(IllegalArgumentException.class,
                () -> service.simulate(new Strategy(500, 0, Map.of(), 10, 10))); // no bets at all
        assertThrows(IllegalArgumentException.class,
                () -> service.simulate(new Strategy(500, 0, Map.of(7, 10), 10, 10))); // bad place number
        assertThrows(IllegalArgumentException.class,
                () -> service.simulate(new Strategy(500, 0, Map.of(6, 0), 10, 10))); // non-positive place amount
        assertThrows(IllegalArgumentException.class,
                () -> service.simulate(new Strategy(500, GameSession.MAX_BANKROLL + 1, Map.of(), 10, 10)));
    }

    private int countNonBust(SimulationResult result) {
        return (int) result.finalBankrolls().stream().filter(b -> b > 0).count();
    }
}

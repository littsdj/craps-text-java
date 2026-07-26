package org.example.simulator;

import java.util.List;

public record SimulationResult(
        int numShooters,
        int maxRollsPerShooter,
        int bustCount,
        double bustRatePercent,
        double averageFinalBankroll,
        int medianFinalBankroll,
        int minFinalBankroll,
        int maxFinalBankroll,
        long totalWagered,
        long netResult,
        double houseEdgePercent,
        List<Integer> sampleTrajectory,
        List<Integer> finalBankrolls
) {
}

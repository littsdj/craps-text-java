package org.example.simulator;

import org.example.engine.BetType;
import org.example.engine.EngineBet;
import org.example.engine.GameSession;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class SimulatorService {
    private static final Set<Integer> VALID_PLACE_NUMBERS = Set.of(4, 5, 6, 8, 9, 10);
    private static final int MAX_SHOOTERS = 3000;
    private static final int DEFAULT_SHOOTERS = 500;
    private static final int MAX_ROLLS_PER_SHOOTER = 300;
    private static final int DEFAULT_ROLLS_PER_SHOOTER = 150;

    public SimulationResult simulate(Strategy strategy) {
        if (strategy.startingBankroll() <= 0) {
            throw new IllegalArgumentException("Starting bankroll must be positive");
        }
        if (strategy.startingBankroll() > GameSession.MAX_BANKROLL) {
            throw new IllegalArgumentException("Starting bankroll cannot exceed " + GameSession.MAX_BANKROLL);
        }
        int passLineAmount = Math.max(strategy.passLineAmount(), 0);
        if (passLineAmount > GameSession.MAX_BANKROLL) {
            throw new IllegalArgumentException("Pass Line amount cannot exceed " + GameSession.MAX_BANKROLL);
        }
        Map<Integer, Integer> placeBets = strategy.placeBets() == null ? Map.of() : strategy.placeBets();
        for (Map.Entry<Integer, Integer> entry : placeBets.entrySet()) {
            if (!VALID_PLACE_NUMBERS.contains(entry.getKey())) {
                throw new IllegalArgumentException("Place bets must be on 4, 5, 6, 8, 9, or 10");
            }
            if (entry.getValue() <= 0) {
                throw new IllegalArgumentException("Place bet amounts must be positive");
            }
            if (entry.getValue() > GameSession.MAX_BANKROLL) {
                throw new IllegalArgumentException("Place bet amounts cannot exceed " + GameSession.MAX_BANKROLL);
            }
        }
        if (passLineAmount == 0 && placeBets.isEmpty()) {
            throw new IllegalArgumentException("Strategy has no bets configured");
        }

        int numShooters = clamp(strategy.numShooters(), DEFAULT_SHOOTERS, 1, MAX_SHOOTERS);
        int maxRolls = clamp(strategy.maxRollsPerShooter(), DEFAULT_ROLLS_PER_SHOOTER, 1, MAX_ROLLS_PER_SHOOTER);

        List<Integer> finalBankrolls = new ArrayList<>(numShooters);
        List<Integer> sampleTrajectory = new ArrayList<>();
        long totalWagered = 0;

        for (int shooter = 0; shooter < numShooters; shooter++) {
            GameSession session = new GameSession(strategy.startingBankroll());
            boolean captureTrajectory = shooter == 0;
            int rolls = 0;
            while (rolls < maxRolls && session.getBankroll() > 0) {
                applyStrategy(session, passLineAmount, placeBets);
                if (session.getBets().isEmpty()) {
                    // Can't afford any configured bet anymore - nothing left to simulate.
                    break;
                }
                session.roll();
                rolls++;
                if (captureTrajectory) {
                    sampleTrajectory.add(session.getBankroll());
                }
            }
            // When the run ends with bets still working (roll cap reached, or can't afford the next
            // bet), those stakes were never decided - the player would take them down on leaving. Add
            // them back so the final bankroll and the house-edge math only reflect resolved wagers.
            int openStakes = session.getBets().stream().mapToInt(EngineBet::getAmount).sum();
            finalBankrolls.add(session.getBankroll() + openStakes);
            totalWagered += session.getTotalWagered();
        }

        return summarize(numShooters, maxRolls, strategy.startingBankroll(), totalWagered,
                finalBankrolls, sampleTrajectory);
    }

    private void applyStrategy(GameSession session, int passLineAmount, Map<Integer, Integer> placeBets) {
        if (session.getPoint() == 0) {
            boolean hasPassLine = session.getBets().stream().anyMatch(b -> b.getType() == BetType.PASS_LINE);
            if (!hasPassLine && passLineAmount > 0 && session.getBankroll() >= passLineAmount) {
                session.placeBet(BetType.PASS_LINE, null, passLineAmount);
            }
        } else {
            for (Map.Entry<Integer, Integer> entry : placeBets.entrySet()) {
                int number = entry.getKey();
                int amount = entry.getValue();
                boolean has = session.getBets().stream()
                        .anyMatch(b -> b.getType() == BetType.PLACE && b.getNumber() == number);
                if (!has && session.getBankroll() >= amount) {
                    session.placeBet(BetType.PLACE, number, amount);
                }
            }
        }
    }

    private SimulationResult summarize(int numShooters, int maxRolls, int startingBankroll, long totalWagered,
                                       List<Integer> finalBankrolls, List<Integer> sampleTrajectory) {
        List<Integer> sorted = new ArrayList<>(finalBankrolls);
        sorted.sort(Integer::compareTo);

        int bustCount = (int) finalBankrolls.stream().filter(b -> b <= 0).count();
        double average = finalBankrolls.stream().mapToInt(Integer::intValue).average().orElse(0);
        int median = medianOf(sorted);
        int min = sorted.get(0);
        int max = sorted.get(sorted.size() - 1);
        double bustRate = (bustCount * 100.0) / numShooters;

        // Net player result across every shooter (final minus starting bankroll), and the empirical
        // house edge: the share of everything wagered that the player lost. Positive edge = the
        // house won on average, which is the expected outcome for these bets.
        long netResult = finalBankrolls.stream().mapToLong(Integer::longValue).sum()
                - (long) startingBankroll * numShooters;
        double houseEdge = totalWagered > 0 ? (-netResult * 100.0) / totalWagered : 0.0;

        return new SimulationResult(numShooters, maxRolls, bustCount, bustRate, average, median, min, max,
                totalWagered, netResult, houseEdge, sampleTrajectory, finalBankrolls);
    }

    /** True median: for an even-sized sample, the mean of the two middle values (rounded). */
    private int medianOf(List<Integer> sorted) {
        int n = sorted.size();
        int mid = n / 2;
        if (n % 2 == 1) {
            return sorted.get(mid);
        }
        return (int) Math.round((sorted.get(mid - 1) + sorted.get(mid)) / 2.0);
    }

    private int clamp(int value, int defaultValue, int min, int max) {
        int v = value <= 0 ? defaultValue : value;
        return Math.max(min, Math.min(max, v));
    }
}

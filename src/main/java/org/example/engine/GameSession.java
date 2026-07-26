package org.example.engine;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Random;
import java.util.UUID;

/**
 * Non-interactive counterpart to the original console CrapsTable. Holds all state for a
 * single player's session and exposes plain method calls instead of println/Scanner
 * prompts, so it can be driven by a REST controller or looped over by the simulator.
 *
 * <p>All state-mutating and state-reading methods are {@code synchronized} on the instance
 * so that concurrent requests against the same session (e.g. a double-clicked "Roll", or a
 * roll overlapping a bet) can't corrupt the bet/history lists or serialize a mid-mutation
 * snapshot. Per-session contention is low, so a coarse lock is sufficient.
 */
public class GameSession {
    /**
     * Hard ceiling on any money value (starting bankroll, and therefore every bet, since a
     * bet can't exceed the bankroll). Keeps payout math (e.g. {@code amount * 9} for a place-4)
     * comfortably inside {@code int} range and is enforced here so both the API and the
     * simulator inherit the bound.
     */
    public static final int MAX_BANKROLL = 1_000_000;

    private static final List<Integer> PLACE_NUMBERS = List.of(4, 5, 6, 8, 9, 10);

    private final String id = UUID.randomUUID().toString();
    private final List<EngineBet> bets = new ArrayList<>();
    private final List<String> history = new ArrayList<>();
    private final Random roller = new Random();

    private int bankroll;
    private int point = 0;
    private long totalWagered = 0;

    public GameSession(int startingBankroll) {
        if (startingBankroll <= 0) {
            throw new IllegalArgumentException("Starting bankroll must be positive");
        }
        if (startingBankroll > MAX_BANKROLL) {
            throw new IllegalArgumentException("Starting bankroll cannot exceed " + MAX_BANKROLL);
        }
        this.bankroll = startingBankroll;
    }

    public synchronized void placeBet(BetType type, Integer number, int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Bet amount must be positive");
        }
        if (amount > bankroll) {
            throw new IllegalArgumentException("Bet amount exceeds available bankroll");
        }
        if (type == BetType.PASS_LINE) {
            if (point != 0) {
                throw new IllegalStateException("Pass Line bets can only be made on the come-out roll");
            }
            EngineBet existing = findBet(BetType.PASS_LINE, 0);
            if (existing != null) {
                existing.increaseAmount(amount);
            } else {
                bets.add(new PassLineEngineBet(amount));
            }
        } else {
            if (point == 0) {
                throw new IllegalStateException("Place bets can only be made once a point is established");
            }
            if (number == null || !PLACE_NUMBERS.contains(number)) {
                throw new IllegalArgumentException("Place bets must be on 4, 5, 6, 8, 9, or 10");
            }
            EngineBet existing = findBet(BetType.PLACE, number);
            if (existing != null) {
                existing.increaseAmount(amount);
            } else {
                bets.add(new PlaceEngineBet(number, amount));
            }
        }
        bankroll -= amount;
        history.add("Placed/increased " + type + (type == BetType.PLACE ? " " + number : "") + " for " + amount);
    }

    public synchronized void pullBet(String betId) {
        EngineBet bet = bets.stream().filter(b -> b.getId().equals(betId)).findFirst()
                .orElseThrow(() -> new NoSuchElementException("No bet found with id " + betId));
        if (!bet.isPullable(point)) {
            throw new IllegalStateException("This bet is locked in and cannot be pulled");
        }
        bets.remove(bet);
        bankroll += bet.getAmount();
        history.add("Pulled " + bet.displayName());
    }

    public synchronized RollResult roll() {
        int die1 = roller.nextInt(6) + 1;
        int die2 = roller.nextInt(6) + 1;
        return roll(die1, die2);
    }

    /** Package-visible so the simulator/tests can drive deterministic rolls if needed. */
    synchronized RollResult roll(int die1, int die2) {
        int total = die1 + die2;
        int pointBefore = point;

        List<BetOutcome> outcomes = new ArrayList<>();
        List<EngineBet> stillAlive = new ArrayList<>();
        for (EngineBet bet : bets) {
            BetResolution resolution = bet.resolve(total, pointBefore);
            bankroll += resolution.bankrollDelta();
            if (resolution.message() != null) {
                history.add(resolution.message());
            }
            if (resolution.bankrollDelta() != 0 || resolution.dead()) {
                // A win or loss this roll is a "decision": the bet's stake was in action, so it
                // counts toward total wagered (used for the simulator's empirical house edge).
                totalWagered += bet.getAmount();
                outcomes.add(new BetOutcome(bet.getId(), bet.displayName(), resolution.bankrollDelta(), !resolution.dead()));
            }
            if (!bet.isDead()) {
                stillAlive.add(bet);
            }
        }
        bets.clear();
        bets.addAll(stillAlive);

        if (pointBefore == 0) {
            if (total == 4 || total == 5 || total == 6 || total == 8 || total == 9 || total == 10) {
                point = total;
            }
        } else if (total == 7 || total == pointBefore) {
            point = 0;
        }

        history.add("Rolled " + die1 + " + " + die2 + " = " + total);

        return new RollResult(die1, die2, total, pointBefore, point, outcomes, snapshot());
    }

    /**
     * Takes every live bet down at face value and credits it back to the bankroll, ignoring
     * {@link EngineBet#isPullable} — this is a settlement, not a player action, so a working
     * pass-line bet comes back too. Used by {@link ChallengeSession} to cash the player out
     * when the roll limit is reached.
     *
     * @return the total returned to the bankroll
     */
    synchronized int returnAllBets() {
        int returned = bets.stream().mapToInt(EngineBet::getAmount).sum();
        if (returned > 0) {
            bankroll += returned;
            history.add("Returned " + returned + " in live bets to the bankroll");
        }
        bets.clear();
        return returned;
    }

    private EngineBet findBet(BetType type, int number) {
        return bets.stream()
                .filter(b -> b.getType() == type && b.getNumber() == number)
                .findFirst()
                .orElse(null);
    }

    public synchronized GameStateView snapshot() {
        // Defensive copies: the view is handed straight to Jackson, so it must not alias the
        // live lists (which a later roll/bet would mutate, risking a ConcurrentModificationException
        // mid-serialization). betViews is already a fresh immutable list from toList().
        List<BetView> betViews = bets.stream().map(BetView::of).toList();
        return new GameStateView(id, bankroll, point, betViews, List.copyOf(history));
    }

    public String getId() {
        return id;
    }

    public synchronized int getBankroll() {
        return bankroll;
    }

    public synchronized int getPoint() {
        return point;
    }

    /** Total stake that has reached a win/loss decision over this session's rolls. */
    public synchronized long getTotalWagered() {
        return totalWagered;
    }

    public synchronized List<EngineBet> getBets() {
        return List.copyOf(bets);
    }
}

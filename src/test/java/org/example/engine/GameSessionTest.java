package org.example.engine;

import org.junit.jupiter.api.Test;

import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Exercises the core betting/payout logic through GameSession using deterministic rolls
 * (the package-visible roll(die1, die2)). This is the safety net the original code lacked -
 * e.g. the dice-range bug (nextInt(5)+1) would have shown up as 11/12 never appearing.
 */
class GameSessionTest {

    @Test
    void passLineWinsOnComeOutNatural() {
        GameSession s = new GameSession(500);
        s.placeBet(BetType.PASS_LINE, null, 10);
        assertEquals(490, s.getBankroll());

        RollResult r = s.roll(3, 4); // 7 on the come-out
        assertEquals(7, r.total());
        assertEquals(0, r.pointAfter());
        assertEquals(510, s.getBankroll()); // stake back + even money
        assertTrue(s.getBets().isEmpty());
    }

    @Test
    void passLineLosesOnComeOutCraps() {
        GameSession s = new GameSession(500);
        s.placeBet(BetType.PASS_LINE, null, 10);

        s.roll(1, 1); // craps 2
        assertEquals(490, s.getBankroll());
        assertTrue(s.getBets().isEmpty());
    }

    @Test
    void passLineWinsWhenPointIsMade() {
        GameSession s = new GameSession(500);
        s.placeBet(BetType.PASS_LINE, null, 10);

        RollResult established = s.roll(2, 2); // point = 4
        assertEquals(4, established.pointAfter());
        assertEquals(1, s.getBets().size()); // line bet still working

        RollResult made = s.roll(2, 2); // point made
        assertEquals(0, made.pointAfter());
        assertEquals(510, s.getBankroll());
        assertTrue(s.getBets().isEmpty());
    }

    @Test
    void sevenOutLosesLineAndPlaceBets() {
        GameSession s = new GameSession(500);
        s.placeBet(BetType.PASS_LINE, null, 10);
        s.roll(2, 3); // point = 5, bankroll 490
        s.placeBet(BetType.PLACE, 6, 12); // bankroll 478

        s.roll(3, 4); // seven-out
        assertEquals(478, s.getBankroll());
        assertEquals(0, s.getPoint());
        assertTrue(s.getBets().isEmpty());
    }

    @Test
    void placeBetPaysAndKeepsWorking() {
        GameSession s = new GameSession(500);
        s.placeBet(BetType.PASS_LINE, null, 10);
        s.roll(2, 3); // point = 5, bankroll 490
        s.placeBet(BetType.PLACE, 6, 12); // bankroll 478

        s.roll(3, 3); // place-6 hits: 12 * 7 / 6 = 14
        assertEquals(492, s.getBankroll());
        assertEquals(5, s.getPoint());
        // Both bets remain working: the place bet stays up after paying, and the pass-line
        // point (5) wasn't touched by rolling a 6.
        assertEquals(2, s.getBets().size());
        assertTrue(s.getBets().stream().anyMatch(b -> b.getType() == BetType.PLACE));
    }

    @Test
    void placeBetPayoutsMatchTrueOdds() {
        assertEquals(18, payoutOnHit(4, 10));  // 9:5 -> 10 * 9 / 5
        assertEquals(18, payoutOnHit(10, 10)); // 9:5
        assertEquals(14, payoutOnHit(5, 10));  // 7:5
        assertEquals(14, payoutOnHit(9, 10));  // 7:5
        assertEquals(14, payoutOnHit(6, 12));  // 7:6
        assertEquals(14, payoutOnHit(8, 12));  // 7:6
    }

    /** Returns just the place-bet winnings for placing `amount` on `number` and then hitting it. */
    private int payoutOnHit(int number, int amount) {
        GameSession s = new GameSession(1000);
        // Establish a point that is NOT the number under test, so hitting the number resolves
        // only the place bet (no pass-line point-made, no come-out reset).
        int[] point = diceFor(number == 4 ? 5 : 4);
        s.roll(point[0], point[1]);
        int before = s.getBankroll();
        s.placeBet(BetType.PLACE, number, amount);
        int[] hit = diceFor(number);
        s.roll(hit[0], hit[1]); // roll the place number
        return s.getBankroll() - (before - amount);
    }

    /** A valid pair of dice (each 1-6) summing to the given craps total. */
    private int[] diceFor(int total) {
        return switch (total) {
            case 4 -> new int[]{1, 3};
            case 5 -> new int[]{2, 3};
            case 6 -> new int[]{3, 3};
            case 8 -> new int[]{4, 4};
            case 9 -> new int[]{4, 5};
            case 10 -> new int[]{5, 5};
            default -> throw new IllegalArgumentException("no dice for " + total);
        };
    }

    @Test
    void passLineCannotBePulledOncePointIsOn() {
        GameSession s = new GameSession(500);
        s.placeBet(BetType.PASS_LINE, null, 10);
        String lineId = s.getBets().get(0).getId();
        s.roll(2, 2); // point = 4

        assertThrows(IllegalStateException.class, () -> s.pullBet(lineId));
    }

    @Test
    void placeBetCanBePulled() {
        GameSession s = new GameSession(500);
        s.placeBet(BetType.PASS_LINE, null, 10);
        s.roll(2, 3); // point = 5, bankroll 490
        s.placeBet(BetType.PLACE, 6, 12); // bankroll 478
        String placeId = s.getBets().stream()
                .filter(b -> b.getType() == BetType.PLACE).findFirst().orElseThrow().getId();

        s.pullBet(placeId);
        assertEquals(490, s.getBankroll()); // stake returned
        assertEquals(1, s.getBets().size()); // only the line bet remains
    }

    @Test
    void rejectsInvalidBets() {
        GameSession s = new GameSession(500);
        // Place bet before a point is established.
        assertThrows(IllegalStateException.class, () -> s.placeBet(BetType.PLACE, 6, 10));
        // Amount over bankroll.
        assertThrows(IllegalArgumentException.class, () -> s.placeBet(BetType.PASS_LINE, null, 999));
        // Non-positive amount.
        assertThrows(IllegalArgumentException.class, () -> s.placeBet(BetType.PASS_LINE, null, 0));

        s.placeBet(BetType.PASS_LINE, null, 10);
        s.roll(2, 2); // point = 4
        // Pass line while point is on.
        assertThrows(IllegalStateException.class, () -> s.placeBet(BetType.PASS_LINE, null, 10));
        // Invalid place number.
        assertThrows(IllegalArgumentException.class, () -> s.placeBet(BetType.PLACE, 7, 10));
    }

    @Test
    void pullUnknownBetThrows() {
        GameSession s = new GameSession(500);
        assertThrows(NoSuchElementException.class, () -> s.pullBet("does-not-exist"));
    }

    @Test
    void bankrollBounds() {
        assertThrows(IllegalArgumentException.class, () -> new GameSession(0));
        assertThrows(IllegalArgumentException.class, () -> new GameSession(GameSession.MAX_BANKROLL + 1));
    }
}

package org.example.engine;

public record BetOutcome(String betId, String betName, int amountWon, boolean stillActive) {
}

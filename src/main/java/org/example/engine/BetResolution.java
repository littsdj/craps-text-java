package org.example.engine;

/**
 * Outcome of resolving a single bet against a roll.
 * bankrollDelta is the amount to credit back to the player's bankroll (0 on a loss or no-decision).
 */
public record BetResolution(int bankrollDelta, boolean dead, String message) {
}

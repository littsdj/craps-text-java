package org.example.engine;

import java.util.List;

public record RollResult(int die1, int die2, int total, int pointBefore, int pointAfter,
                          List<BetOutcome> outcomes, GameStateView state) {
}

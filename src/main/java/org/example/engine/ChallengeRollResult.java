package org.example.engine;

import java.util.List;

/**
 * The result of one challenge roll. Deliberately flattens the dice/outcome fields of
 * {@link RollResult} rather than embedding it, because the snapshot inside a RollResult is
 * taken mid-roll — before the challenge settles up on the final roll — and would contradict
 * the {@code challenge} view carried here.
 */
public record ChallengeRollResult(int die1, int die2, int total, int pointBefore, int pointAfter,
                                  List<BetOutcome> outcomes, ChallengeStateView challenge) {
}

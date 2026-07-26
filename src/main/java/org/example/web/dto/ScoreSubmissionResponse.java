package org.example.web.dto;

import org.example.web.LeaderboardEntry;

import java.util.List;

/**
 * Result of submitting a finished run.
 *
 * <p>The board shows one row per player (each name's best), so {@code rank} is where that
 * <em>name</em> now sits. A player who posts a worse score than their own previous best still
 * gets a rank - their earlier, better run is what's on the board - with
 * {@code personalBest} false to say so.
 *
 * @param rank the 1-based place the name holds, or null if it missed the top 30
 * @param madeLeaderboard whether the name appears on the board at all
 * @param personalBest whether this run beat everything that name had posted before
 * @param leaderboard the board as it stands after the submission
 */
public record ScoreSubmissionResponse(Integer rank,
                                      boolean madeLeaderboard,
                                      boolean personalBest,
                                      List<LeaderboardEntry> leaderboard) {
}

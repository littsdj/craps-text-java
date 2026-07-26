package org.example.web;

import java.time.Instant;

/**
 * One row of the leaderboard. {@code rank} is 1-based and assigned at read time by
 * {@link LeaderboardStore} rather than stored, since every submission can shift it.
 */
public record LeaderboardEntry(int rank, String name, int score, Instant achievedAt) {
}

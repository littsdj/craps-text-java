package org.example.web.dto;

/**
 * Leaderboard submission. Carries only a name — the score is read off the finished run on the
 * server, so a client can't post an arbitrary number to the board.
 */
public record SubmitScoreRequest(String name) {
}

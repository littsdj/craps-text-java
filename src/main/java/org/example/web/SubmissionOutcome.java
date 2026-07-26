package org.example.web;

/**
 * What happened when a finished run was submitted.
 *
 * @param rank the player's 1-based position on the board after this submission, or null if
 *             their name doesn't appear in the top {@link LeaderboardStore#MAX_ENTRIES}
 * @param personalBest whether this run beat everything that name had posted before. False
 *                     when an earlier run by the same name scored the same or better - the
 *                     board still shows that earlier, better run
 */
public record SubmissionOutcome(Integer rank, boolean personalBest) {
}

package org.example.web;

import jakarta.servlet.http.HttpServletRequest;
import org.example.engine.ChallengeRollResult;
import org.example.engine.ChallengeSession;
import org.example.engine.ChallengeStateView;
import org.example.web.dto.PlaceBetRequest;
import org.example.web.dto.ScoreSubmissionResponse;
import org.example.web.dto.SubmitScoreRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

/**
 * Drives 20-Roll Challenge runs. Mirrors {@link GameController}, minus the configurable
 * bankroll (fixed per run) and plus the roll limit and score submission.
 */
@RestController
@RequestMapping("/api/challenge")
public class ChallengeController {
    private final ChallengeSessionStore store;
    private final LeaderboardStore leaderboard;
    private final RateLimiter rateLimiter;

    public ChallengeController(ChallengeSessionStore store, LeaderboardStore leaderboard,
                               RateLimiter rateLimiter) {
        this.store = store;
        this.leaderboard = leaderboard;
        this.rateLimiter = rateLimiter;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ChallengeStateView start(HttpServletRequest request) {
        // The session store is a bounded LRU: flooding it evicts other players' live runs.
        rateLimiter.checkSessionCreation(request.getRemoteAddr());
        return store.create().snapshot();
    }

    @GetMapping("/{id}")
    public ChallengeStateView getRun(@PathVariable String id) {
        return store.get(id).snapshot();
    }

    @PostMapping("/{id}/bets")
    public ChallengeStateView placeBet(@PathVariable String id, @RequestBody PlaceBetRequest request) {
        ChallengeSession run = store.get(id);
        run.placeBet(request.type(), request.number(), request.amount());
        return run.snapshot();
    }

    @DeleteMapping("/{id}/bets/{betId}")
    public ChallengeStateView pullBet(@PathVariable String id, @PathVariable String betId) {
        ChallengeSession run = store.get(id);
        run.pullBet(betId);
        return run.snapshot();
    }

    @PostMapping("/{id}/roll")
    public ChallengeRollResult roll(@PathVariable String id) {
        return store.get(id).roll();
    }

    /**
     * Puts a finished run on the leaderboard. The score comes from the stored session, so the
     * request body only needs a name; {@link ChallengeSession#claimScoreForSubmission()} makes
     * the one-submission-per-run rule atomic.
     */
    @PostMapping("/{id}/score")
    public ScoreSubmissionResponse submitScore(@PathVariable String id, @RequestBody SubmitScoreRequest request) {
        ChallengeSession run = store.get(id);
        // Validate the name before claiming the score, so a rejected name doesn't burn the
        // run's one submission and leave the player unable to retry.
        String name = LeaderboardStore.normalizeName(request.name());
        int score = run.claimScoreForSubmission();
        SubmissionOutcome outcome = leaderboard.submit(name, score, Instant.now());
        return new ScoreSubmissionResponse(
                outcome.rank(), outcome.rank() != null, outcome.personalBest(), leaderboard.top());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void abandon(@PathVariable String id) {
        store.delete(id);
    }
}

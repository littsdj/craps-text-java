package org.example.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Read-only view of the challenge leaderboard. Writes go through
 * {@code POST /api/challenge/{id}/score}, because only a finished run can produce a score.
 */
@RestController
@RequestMapping("/api/leaderboard")
public class LeaderboardController {
    private final LeaderboardStore leaderboard;

    public LeaderboardController(LeaderboardStore leaderboard) {
        this.leaderboard = leaderboard;
    }

    @GetMapping
    public List<LeaderboardEntry> top() {
        return leaderboard.top();
    }
}

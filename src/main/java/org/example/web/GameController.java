package org.example.web;

import jakarta.servlet.http.HttpServletRequest;
import org.example.engine.GameSession;
import org.example.engine.GameStateView;
import org.example.engine.RollResult;
import org.example.web.dto.CreateGameRequest;
import org.example.web.dto.PlaceBetRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/games")
public class GameController {
    private final GameSessionStore store;
    private final RateLimiter rateLimiter;

    public GameController(GameSessionStore store, RateLimiter rateLimiter) {
        this.store = store;
        this.rateLimiter = rateLimiter;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GameStateView createGame(@RequestBody CreateGameRequest request,
                                    HttpServletRequest httpRequest) {
        // The session store is a bounded LRU: flooding it evicts other players' live sessions.
        rateLimiter.checkSessionCreation(httpRequest.getRemoteAddr());
        // Bounds (positive, <= MAX_BANKROLL) are enforced in the GameSession constructor,
        // so both this endpoint and the simulator inherit the same limits.
        GameSession session = store.create(request.startingBankroll());
        return session.snapshot();
    }

    @GetMapping("/{id}")
    public GameStateView getGame(@PathVariable String id) {
        return store.get(id).snapshot();
    }

    @PostMapping("/{id}/bets")
    public GameStateView placeBet(@PathVariable String id, @RequestBody PlaceBetRequest request) {
        GameSession session = store.get(id);
        session.placeBet(request.type(), request.number(), request.amount());
        return session.snapshot();
    }

    @DeleteMapping("/{id}/bets/{betId}")
    public GameStateView pullBet(@PathVariable String id, @PathVariable String betId) {
        GameSession session = store.get(id);
        session.pullBet(betId);
        return session.snapshot();
    }

    @PostMapping("/{id}/roll")
    public RollResult roll(@PathVariable String id) {
        return store.get(id).roll();
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteGame(@PathVariable String id) {
        store.delete(id);
    }
}

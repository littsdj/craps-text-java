package org.example.web;

import org.example.engine.GameSession;
import org.springframework.stereotype.Component;

/** Store for free-play {@code /api/games} sessions. Bounds come from {@link SessionStore}. */
@Component
public class GameSessionStore extends SessionStore<GameSession> {

    public GameSession create(int startingBankroll) {
        // Bounds (positive, <= MAX_BANKROLL) are enforced in the GameSession constructor.
        return add(new GameSession(startingBankroll));
    }

    @Override
    protected String idOf(GameSession session) {
        return session.getId();
    }

    @Override
    protected String describe() {
        return "game session";
    }
}

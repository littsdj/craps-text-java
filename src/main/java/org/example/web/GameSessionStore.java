package org.example.web;

import org.example.engine.GameSession;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.NoSuchElementException;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory session store. Sessions are lost on restart - fine for a single-instance
 * demo, but a real deployment would back this with Redis or a database.
 */
@Component
public class GameSessionStore {
    private final Map<String, GameSession> sessions = new ConcurrentHashMap<>();

    public GameSession create(int startingBankroll) {
        GameSession session = new GameSession(startingBankroll);
        sessions.put(session.getId(), session);
        return session;
    }

    public GameSession get(String id) {
        GameSession session = sessions.get(id);
        if (session == null) {
            throw new NoSuchElementException("No game session found with id " + id);
        }
        return session;
    }
}

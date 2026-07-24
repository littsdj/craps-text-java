package org.example.web;

import jakarta.annotation.PreDestroy;
import org.example.engine.GameSession;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * In-memory session store. Sessions are lost on restart - fine for a single-instance
 * demo, but a real deployment would back this with Redis or a database.
 *
 * <p>The store is bounded two ways so it can't grow without limit (each created session
 * would otherwise live forever, an unauthenticated path to OOM): a hard {@link #MAX_SESSIONS}
 * cap with LRU eviction, plus idle expiry after {@link #IDLE_TTL} enforced lazily on access
 * and by a periodic background sweep.
 */
@Component
public class GameSessionStore {
    static final int MAX_SESSIONS = 10_000;
    static final Duration IDLE_TTL = Duration.ofMinutes(30);
    private static final Duration SWEEP_INTERVAL = Duration.ofMinutes(5);

    private static final class Entry {
        final GameSession session;
        Instant lastAccess;

        Entry(GameSession session, Instant now) {
            this.session = session;
            this.lastAccess = now;
        }
    }

    // Access-ordered so the eldest entry is the least-recently-used; guarded by `this`.
    private final LinkedHashMap<String, Entry> sessions = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Entry> eldest) {
            return size() > MAX_SESSIONS;
        }
    };

    private final ScheduledExecutorService sweeper =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "session-store-sweeper");
                t.setDaemon(true);
                return t;
            });

    public GameSessionStore() {
        sweeper.scheduleAtFixedRate(this::evictExpired,
                SWEEP_INTERVAL.toMillis(), SWEEP_INTERVAL.toMillis(), TimeUnit.MILLISECONDS);
    }

    public synchronized GameSession create(int startingBankroll) {
        GameSession session = new GameSession(startingBankroll);
        sessions.put(session.getId(), new Entry(session, Instant.now()));
        return session;
    }

    public synchronized GameSession get(String id) {
        Entry entry = sessions.get(id);
        if (entry == null || isExpired(entry, Instant.now())) {
            sessions.remove(id);
            throw new NoSuchElementException("No game session found with id " + id);
        }
        entry.lastAccess = Instant.now();
        return entry.session;
    }

    public synchronized void delete(String id) {
        if (sessions.remove(id) == null) {
            throw new NoSuchElementException("No game session found with id " + id);
        }
    }

    private synchronized void evictExpired() {
        Instant now = Instant.now();
        Iterator<Entry> it = sessions.values().iterator();
        while (it.hasNext()) {
            if (isExpired(it.next(), now)) {
                it.remove();
            }
        }
    }

    private boolean isExpired(Entry entry, Instant now) {
        return Duration.between(entry.lastAccess, now).compareTo(IDLE_TTL) > 0;
    }

    @PreDestroy
    void shutdown() {
        sweeper.shutdownNow();
    }
}

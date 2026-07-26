package org.example.web;

import jakarta.annotation.PreDestroy;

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
 * In-memory store of player sessions keyed by id. Sessions are lost on restart - fine for a
 * single-instance demo, but a real deployment would back this with Redis or a database.
 *
 * <p>The store is bounded two ways so it can't grow without limit (each created session would
 * otherwise live forever, an unauthenticated path to OOM): a hard {@link #MAX_SESSIONS} cap
 * with LRU eviction, plus idle expiry after {@link #IDLE_TTL} enforced lazily on access and by
 * a periodic background sweep.
 *
 * <p>Generic over the session type so free-play games and challenge runs get identical bounds
 * from one implementation; subclasses supply the id and the human-readable name used in
 * "not found" errors.
 *
 * @param <T> the session type being stored
 */
public abstract class SessionStore<T> {
    static final int MAX_SESSIONS = 10_000;
    static final Duration IDLE_TTL = Duration.ofMinutes(30);
    private static final Duration SWEEP_INTERVAL = Duration.ofMinutes(5);

    private final class SessionEntry {
        final T session;
        Instant lastAccess;

        SessionEntry(T session, Instant now) {
            this.session = session;
            this.lastAccess = now;
        }
    }

    // Access-ordered so the eldest entry is the least-recently-used; guarded by `this`.
    private final LinkedHashMap<String, SessionEntry> sessions = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, SessionEntry> eldest) {
            return size() > MAX_SESSIONS;
        }
    };

    private final ScheduledExecutorService sweeper =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, getClass().getSimpleName() + "-sweeper");
                t.setDaemon(true);
                return t;
            });

    protected SessionStore() {
        sweeper.scheduleAtFixedRate(this::evictExpired,
                SWEEP_INTERVAL.toMillis(), SWEEP_INTERVAL.toMillis(), TimeUnit.MILLISECONDS);
    }

    /** The session's own id, used as the store key. */
    protected abstract String idOf(T session);

    /** What to call a session in "no ... found with id" errors, e.g. "game session". */
    protected abstract String describe();

    /** Registers a freshly created session and hands it straight back for the caller to use. */
    protected synchronized T add(T session) {
        sessions.put(idOf(session), new SessionEntry(session, Instant.now()));
        return session;
    }

    public synchronized T get(String id) {
        SessionEntry entry = sessions.get(id);
        if (entry == null || isExpired(entry, Instant.now())) {
            sessions.remove(id);
            throw new NoSuchElementException("No " + describe() + " found with id " + id);
        }
        entry.lastAccess = Instant.now();
        return entry.session;
    }

    public synchronized void delete(String id) {
        if (sessions.remove(id) == null) {
            throw new NoSuchElementException("No " + describe() + " found with id " + id);
        }
    }

    private synchronized void evictExpired() {
        Instant now = Instant.now();
        Iterator<SessionEntry> it = sessions.values().iterator();
        while (it.hasNext()) {
            if (isExpired(it.next(), now)) {
                it.remove();
            }
        }
    }

    private boolean isExpired(SessionEntry entry, Instant now) {
        return Duration.between(entry.lastAccess, now).compareTo(IDLE_TTL) > 0;
    }

    @PreDestroy
    void shutdown() {
        sweeper.shutdownNow();
    }
}

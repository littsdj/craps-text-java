package org.example.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * A small fixed-window rate limiter keyed by client (e.g. IP). The strategy simulator is the one
 * expensive endpoint (up to 3000 shooters x 300 rolls per call), so this keeps a single client from
 * hammering it. Fixed window: counts reset every minute. The per-key map is cleared at each window
 * rollover, so it can't grow without bound.
 */
@Component
public class RateLimiter {
    private static final long WINDOW_MILLIS = 60_000;

    private final int maxPerWindow;
    private final Map<String, AtomicInteger> counts = new ConcurrentHashMap<>();
    private volatile long windowStart = System.currentTimeMillis();

    public RateLimiter(@Value("${app.ratelimit.simulate-per-minute:30}") int maxPerMinute) {
        this.maxPerWindow = maxPerMinute;
    }

    /** Records a request for {@code key}; throws {@link RateLimitExceededException} if over the limit. */
    public void check(String key) {
        rolloverIfNeeded();
        int count = counts.computeIfAbsent(key, k -> new AtomicInteger()).incrementAndGet();
        if (count > maxPerWindow) {
            throw new RateLimitExceededException(
                    "Rate limit exceeded: at most " + maxPerWindow + " simulations per minute. Try again shortly.");
        }
    }

    private synchronized void rolloverIfNeeded() {
        long now = System.currentTimeMillis();
        if (now - windowStart >= WINDOW_MILLIS) {
            counts.clear();
            windowStart = now;
        }
    }
}

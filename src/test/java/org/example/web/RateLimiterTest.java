package org.example.web;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RateLimiterTest {

    @Test
    void allowsUpToTheLimitThenBlocks() {
        RateLimiter limiter = new RateLimiter(3);
        for (int i = 0; i < 3; i++) {
            assertDoesNotThrow(() -> limiter.check("1.2.3.4"));
        }
        assertThrows(RateLimitExceededException.class, () -> limiter.check("1.2.3.4"));
    }

    @Test
    void limitsArePerKey() {
        RateLimiter limiter = new RateLimiter(2);
        limiter.check("a");
        limiter.check("a");
        assertThrows(RateLimitExceededException.class, () -> limiter.check("a"));
        // A different client still has its own budget.
        assertDoesNotThrow(() -> limiter.check("b"));
    }
}

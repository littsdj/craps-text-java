package org.example.web;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RateLimiterTest {

    @Test
    void sessionCreationHasItsOwnBudgetSeparateFromTheSimulator() {
        // 1 simulation, 2 new games per window.
        RateLimiter limiter = new RateLimiter(1, 2);

        limiter.check("1.2.3.4");
        assertThrows(RateLimitExceededException.class, () -> limiter.check("1.2.3.4"));

        // Exhausting the simulator budget must not block starting a game: separate namespaces.
        assertDoesNotThrow(() -> limiter.checkSessionCreation("1.2.3.4"));
        assertDoesNotThrow(() -> limiter.checkSessionCreation("1.2.3.4"));
        assertThrows(RateLimitExceededException.class, () -> limiter.checkSessionCreation("1.2.3.4"));
    }

    @Test
    void allowsUpToTheLimitThenBlocks() {
        RateLimiter limiter = new RateLimiter(3, 100);
        for (int i = 0; i < 3; i++) {
            assertDoesNotThrow(() -> limiter.check("1.2.3.4"));
        }
        assertThrows(RateLimitExceededException.class, () -> limiter.check("1.2.3.4"));
    }

    @Test
    void limitsArePerKey() {
        RateLimiter limiter = new RateLimiter(2, 100);
        limiter.check("a");
        limiter.check("a");
        assertThrows(RateLimitExceededException.class, () -> limiter.check("a"));
        // A different client still has its own budget.
        assertDoesNotThrow(() -> limiter.check("b"));
    }
}

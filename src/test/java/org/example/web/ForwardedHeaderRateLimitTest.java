package org.example.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Guards {@code server.forward-headers-strategy=framework}.
 *
 * <p>App Runner terminates TLS and proxies to the container, so {@code getRemoteAddr()} returns
 * the load balancer for every request unless {@code X-Forwarded-For} is honoured. Without the
 * property, every client shares one rate-limit bucket - worse than no limiter, since real users
 * would 429 each other while an attacker stays unconstrained.
 *
 * <p>This runs against a real servlet container on purpose: the fix is a
 * {@code ForwardedHeaderFilter} in the servlet chain, so a MockMvc slice would not exercise it
 * and would pass whether or not the property is set.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                // One request per client makes the second one from the same IP the failure case.
                "app.ratelimit.simulate-per-minute=1"
        })
class ForwardedHeaderRateLimitTest {

    // Small enough to keep the test fast; the simulator's own clamping is tested elsewhere.
    private static final String TINY_STRATEGY = """
            {"startingBankroll":200,"passLineAmount":10,"placeBets":{},
             "numShooters":1,"maxRollsPerShooter":5}
            """;

    @Autowired
    private TestRestTemplate rest;

    @Test
    void clientsAreRateLimitedIndividuallyViaXForwardedFor() {
        assertEquals(HttpStatus.OK, simulateAs("203.0.113.10").getStatusCode(),
                "first request from a client should be allowed");

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, simulateAs("203.0.113.10").getStatusCode(),
                "second request from the SAME client should be rate limited");

        // The point of the fix: a different client behind the same proxy has its own budget.
        // With forward-headers disabled both would key on the proxy address and this would 429.
        assertEquals(HttpStatus.OK, simulateAs("203.0.113.99").getStatusCode(),
                "a different client should not inherit the first client's exhausted budget");
    }

    private ResponseEntity<String> simulateAs(String clientIp) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.add("X-Forwarded-For", clientIp);
        headers.add("X-Forwarded-Proto", "https");
        return rest.postForEntity("/api/simulate", new HttpEntity<>(TINY_STRATEGY, headers), String.class);
    }
}

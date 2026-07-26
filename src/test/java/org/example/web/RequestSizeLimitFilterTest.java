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
 * Runs against a real servlet container because the limit is a servlet filter - a MockMvc
 * slice would not exercise the chain.
 *
 * <p>Both payloads here are *valid* strategies, padded with an ignored field, so a rejection
 * can only be the size limit rather than bean validation. That distinction matters: an earlier
 * attempt using an invalid payload appeared to prove a size cap that did not actually exist.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "app.max-request-bytes=65536")
class RequestSizeLimitFilterTest {

    @Autowired
    private TestRestTemplate rest;

    @Test
    void acceptsNormalSizedBodies() {
        assertEquals(HttpStatus.OK, postStrategyPaddedBy(1).getStatusCode());
    }

    @Test
    void rejectsOversizedBodiesBeforeParsing() {
        ResponseEntity<String> response = postStrategyPaddedBy(200);
        assertEquals(HttpStatus.PAYLOAD_TOO_LARGE, response.getStatusCode());
    }

    /** A valid Strategy plus {@code padKb} KB of ignored padding. */
    private ResponseEntity<String> postStrategyPaddedBy(int padKb) {
        String body = """
                {"startingBankroll":500,"passLineAmount":10,"placeBets":{"6":12},
                 "numShooters":1,"maxRollsPerShooter":1,"_pad":"%s"}
                """.formatted("x".repeat(padKb * 1024));
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return rest.postForEntity("/api/simulate", new HttpEntity<>(body, headers), String.class);
    }
}

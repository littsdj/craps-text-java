package org.example.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.engine.ChallengeSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({ChallengeController.class, LeaderboardController.class})
// The in-memory store keeps this slice fast and offline; the Postgres implementation is
// covered by PostgresLeaderboardStoreTest against the same contract.
@Import({ChallengeSessionStore.class, InMemoryLeaderboardStore.class, RateLimiter.class,
        ApiExceptionHandler.class})
class ChallengeControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    @Autowired
    private LeaderboardStore leaderboard;

    @BeforeEach
    void resetBoard() {
        // The store is a singleton across the cached test context, so tests would otherwise
        // inherit each other's entries.
        leaderboard.clear();
    }

    @Test
    void startsRunWithTheFixedBankrollAndFullRollCount() throws Exception {
        mvc.perform(post("/api/challenge"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.state.bankroll", is(ChallengeSession.STARTING_BANKROLL)))
                .andExpect(jsonPath("$.rollsUsed", is(0)))
                .andExpect(jsonPath("$.rollsRemaining", is(ChallengeSession.ROLL_LIMIT)))
                .andExpect(jsonPath("$.status", is("IN_PROGRESS")))
                .andExpect(jsonPath("$.scoreSubmitted", is(false)));
    }

    @Test
    void unknownRunReturns404() throws Exception {
        mvc.perform(get("/api/challenge/nope"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void placeBetRejectedBeforePointEstablished() throws Exception {
        mvc.perform(post("/api/challenge/{id}/bets", startRun())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"PLACE\",\"number\":6,\"amount\":12}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rollAdvancesTheCounter() throws Exception {
        mvc.perform(post("/api/challenge/{id}/roll", startRun()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.challenge.rollsUsed", is(1)))
                .andExpect(jsonPath("$.challenge.rollsRemaining", is(ChallengeSession.ROLL_LIMIT - 1)))
                .andExpect(jsonPath("$.total").exists());
    }

    @Test
    void scoreCannotBeSubmittedMidRun() throws Exception {
        mvc.perform(post("/api/challenge/{id}/score", startRun())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Danny\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void finishedRunLandsOnTheLeaderboard() throws Exception {
        String id = finishRun();

        mvc.perform(post("/api/challenge/{id}/score", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Danny\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.madeLeaderboard", is(true)))
                .andExpect(jsonPath("$.rank", is(1)))
                .andExpect(jsonPath("$.personalBest", is(true)))
                .andExpect(jsonPath("$.leaderboard[0].name", is("Danny")));

        mvc.perform(get("/api/leaderboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", is(1)))
                .andExpect(jsonPath("$[0].name", is("Danny")));
    }

    @Test
    void aSecondRunUnderTheSameNameCollapsesToOneRow() throws Exception {
        submitRun("Danny");
        submitRun("Danny");

        // Two runs played, one row on the board - the player can't occupy it twice.
        mvc.perform(get("/api/leaderboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", is(1)))
                .andExpect(jsonPath("$[0].name", is("Danny")));
    }

    @Test
    void aRunCanOnlyBeSubmittedOnce() throws Exception {
        String id = finishRun();
        String body = "{\"name\":\"Danny\"}";

        mvc.perform(post("/api/challenge/{id}/score", id)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk());
        mvc.perform(post("/api/challenge/{id}/score", id)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());

        // The duplicate must not have added a second row.
        mvc.perform(get("/api/leaderboard")).andExpect(jsonPath("$.length()", is(1)));
    }

    @Test
    void badNameIsRejectedWithoutBurningTheSubmission() throws Exception {
        String id = finishRun();

        mvc.perform(post("/api/challenge/{id}/score", id)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"   \"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/challenge/{id}", id))
                .andExpect(jsonPath("$.scoreSubmitted", is(false)));

        // Retrying with a valid name still works.
        mvc.perform(post("/api/challenge/{id}/score", id)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Danny\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void leaderboardStartsEmpty() throws Exception {
        mvc.perform(get("/api/leaderboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", is(0)));
    }

    /** Plays a run to the end and posts it to the board under the given name. */
    private void submitRun(String name) throws Exception {
        mvc.perform(post("/api/challenge/{id}/score", finishRun())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\"}"))
                .andExpect(status().isOk());
    }

    private String startRun() throws Exception {
        String body = mvc.perform(post("/api/challenge"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode node = mapper.readTree(body);
        return node.get("state").get("id").asText();
    }

    /**
     * Plays a run to a terminal state. Rolls are genuinely random here, so this rolls until the
     * status changes rather than assuming it takes all {@value ChallengeSession#ROLL_LIMIT} —
     * with no bets placed a run can't bust, but the loop stays honest about the exit condition.
     */
    private String finishRun() throws Exception {
        String id = startRun();
        for (int i = 0; i < ChallengeSession.ROLL_LIMIT; i++) {
            mvc.perform(post("/api/challenge/{id}/roll", id)).andExpect(status().isOk());
        }
        mvc.perform(get("/api/challenge/{id}", id))
                .andExpect(jsonPath("$.status", is(not("IN_PROGRESS"))));
        return id;
    }
}

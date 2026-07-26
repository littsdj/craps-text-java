package org.example.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.engine.GameSession;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(GameController.class)
@Import({GameSessionStore.class, RateLimiter.class, ApiExceptionHandler.class})
class GameControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    @Test
    void createsGameWithStartingBankroll() throws Exception {
        mvc.perform(post("/api/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"startingBankroll\":500}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bankroll", is(500)))
                .andExpect(jsonPath("$.point", is(0)));
    }

    @Test
    void rejectsNonPositiveBankroll() throws Exception {
        mvc.perform(post("/api/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"startingBankroll\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void rejectsOversizedBankroll() throws Exception {
        mvc.perform(post("/api/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"startingBankroll\":" + (GameSession.MAX_BANKROLL + 1) + "}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownSessionReturns404() throws Exception {
        mvc.perform(get("/api/games/nope"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void placeBetRejectedBeforePointEstablished() throws Exception {
        String id = createGame();
        mvc.perform(post("/api/games/{id}/bets", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"PLACE\",\"number\":6,\"amount\":12}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void passLineBetAcceptedOnComeOut() throws Exception {
        String id = createGame();
        mvc.perform(post("/api/games/{id}/bets", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"PASS_LINE\",\"amount\":10}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bankroll", is(490)))
                .andExpect(jsonPath("$.bets.length()", is(1)));
    }

    @Test
    void deleteRemovesSession() throws Exception {
        String id = createGame();
        mvc.perform(delete("/api/games/{id}", id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/games/{id}", id)).andExpect(status().isNotFound());
    }

    private String createGame() throws Exception {
        String body = mvc.perform(post("/api/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"startingBankroll\":500}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode node = mapper.readTree(body);
        return node.get("id").asText();
    }
}

package org.example.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/**
 * The same contract against real Postgres, so the {@code DISTINCT ON} query and the Flyway
 * migration are actually verified rather than assumed. Hibernate runs with
 * {@code ddl-auto=validate}, so a mismatch between the entity and the migration fails the
 * context load here.
 *
 * <p>{@code disabledWithoutDocker} makes the whole class skip when Docker isn't running, so
 * {@code mvn test} stays green on a machine without it - at the cost of the SQL going
 * unverified, which is why it's worth starting Docker before trusting a green build.
 */
@SpringBootTest
@ActiveProfiles("postgres")
@Testcontainers(disabledWithoutDocker = true)
class PostgresLeaderboardStoreTest extends LeaderboardStoreContractTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private LeaderboardStore store;

    @Autowired
    private ChallengeRunRepository runs;

    @Override
    protected LeaderboardStore store() {
        return store;
    }

    @Test
    void thePostgresImplementationIsTheOneWired() {
        assertInstanceOf(JpaLeaderboardStore.class, store,
                "the postgres profile must select the JPA store, not the in-memory fallback");
    }

    @Test
    void everyRunIsRetainedEvenThoughTheBoardCollapsesThem() {
        store.submit("Danny", 100, base);
        store.submit("Danny", 900, base.plusSeconds(10));
        store.submit("Danny", 50, base.plusSeconds(20));

        // The board shows one row, but all three runs are still on disk - that history is the
        // whole reason for storing every run rather than only the top 30.
        assertEquals(1, store.top().size());
        assertEquals(3, runs.count());
    }
}

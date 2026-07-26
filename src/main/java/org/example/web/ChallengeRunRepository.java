package org.example.web;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ChallengeRunRepository extends JpaRepository<ChallengeRun, Long> {

    /**
     * The board: each name's best run, ranked against the other names.
     *
     * <p>Postgres {@code DISTINCT ON (name)} picks one row per name - the first per the inner
     * {@code ORDER BY}, hence {@code name, score DESC, achieved_at ASC} (highest score, earliest
     * on a tie). The outer query then ranks those winners against each other. This is the
     * query that would have been genuinely awkward on a key-value store.
     *
     * <p>{@code SELECT *} in the subquery so the rows map straight back to the entity.
     */
    @Query(value = """
            SELECT * FROM (
                SELECT DISTINCT ON (name) *
                FROM challenge_run
                ORDER BY name, score DESC, achieved_at ASC
            ) best
            ORDER BY best.score DESC, best.achieved_at ASC
            LIMIT :limit
            """, nativeQuery = true)
    List<ChallengeRun> findBoard(@Param("limit") int limit);

    /** Highest score this name has ever posted, or null if it's their first run. */
    @Query("SELECT MAX(r.score) FROM ChallengeRun r WHERE r.name = :name")
    Integer findBestScoreFor(@Param("name") String name);
}

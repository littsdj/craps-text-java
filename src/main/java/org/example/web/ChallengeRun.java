package org.example.web;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * One submitted run. Every submission is kept - the board collapses to each name's best at
 * read time rather than at write time, so the history stays available for stats later.
 *
 * <p>Schema is owned by Flyway ({@code V1__create_challenge_run.sql}); Hibernate is set to
 * {@code ddl-auto=validate} and must never alter it.
 */
@Entity
@Table(name = "challenge_run")
public class ChallengeRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = LeaderboardStore.MAX_NAME_LENGTH)
    private String name;

    @Column(nullable = false)
    private int score;

    @Column(name = "achieved_at", nullable = false)
    private Instant achievedAt;

    /** Required by JPA. */
    protected ChallengeRun() {
    }

    public ChallengeRun(String name, int score, Instant achievedAt) {
        this.name = name;
        this.score = score;
        this.achievedAt = achievedAt;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getScore() {
        return score;
    }

    public Instant getAchievedAt() {
        return achievedAt;
    }
}

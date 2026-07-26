-- Every submitted 20-Roll Challenge run. The leaderboard collapses this to each name's best
-- at read time (see ChallengeRunRepository.findBoard), so nothing is deleted on submission.
CREATE TABLE challenge_run (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(20) NOT NULL,
    score       INTEGER     NOT NULL,
    achieved_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT challenge_run_name_not_blank CHECK (length(trim(name)) > 0),
    CONSTRAINT challenge_run_score_non_negative CHECK (score >= 0)
);

-- Serves the DISTINCT ON (name) ... ORDER BY name, score DESC, achieved_at pass: the index
-- order matches the sort exactly, so Postgres can walk it instead of sorting the table.
CREATE INDEX idx_challenge_run_name_best
    ON challenge_run (name, score DESC, achieved_at ASC);

-- Serves the outer ranking pass and any future "top scores overall" query.
CREATE INDEX idx_challenge_run_score
    ON challenge_run (score DESC, achieved_at ASC);

/* ============================================================
   Match feedback. One submission per (event, player), editable.
   Per-teammate 1-10 ratings + no-show flags live in a child table.
   Player rating shown on profiles is the anonymized average of
   all event_feedback_ratings.rating for that rated player.
   ============================================================ */

CREATE TABLE event_feedback (
    id                 BIGSERIAL    PRIMARY KEY,
    event_id           BIGINT       NOT NULL REFERENCES events(id)  ON DELETE CASCADE,
    player_id          BIGINT       NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    match_vibe         VARCHAR(20)  NOT NULL,
    team_balance       VARCHAR(20)  NOT NULL,
    match_rating       SMALLINT     NOT NULL,          -- 1..5
    would_play_again   BOOLEAN      NOT NULL DEFAULT FALSE,
    mvp_player_id      BIGINT       REFERENCES players(id),
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_feedback_event_player UNIQUE (event_id, player_id),
    CONSTRAINT chk_match_rating CHECK (match_rating BETWEEN 1 AND 5)
);

CREATE TABLE event_feedback_ratings (
    id               BIGSERIAL  PRIMARY KEY,
    feedback_id      BIGINT     NOT NULL REFERENCES event_feedback(id) ON DELETE CASCADE,
    rated_player_id  BIGINT     NOT NULL REFERENCES players(id)        ON DELETE CASCADE,
    rating           SMALLINT,                       -- 1..10, null allowed (e.g. no-show)
    no_show          BOOLEAN    NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_feedback_rated UNIQUE (feedback_id, rated_player_id),
    CONSTRAINT chk_rating_range CHECK (rating IS NULL OR rating BETWEEN 1 AND 10)
);

CREATE INDEX idx_feedback_event       ON event_feedback(event_id);
CREATE INDEX idx_feedback_ratings_rated ON event_feedback_ratings(rated_player_id);

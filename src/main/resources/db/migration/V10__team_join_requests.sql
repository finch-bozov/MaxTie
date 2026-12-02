/* ============================================================
   Team join requests + "open for applications" flag.
   A player asks to join a team; the team owner/admin accepts or declines
   from the notification bell.
   ============================================================ */

ALTER TABLE teams ADD COLUMN open_for_applications BOOLEAN NOT NULL DEFAULT FALSE;

CREATE TABLE team_join_requests (
    id           BIGSERIAL    PRIMARY KEY,
    team_id      BIGINT       NOT NULL REFERENCES teams(id)   ON DELETE CASCADE,
    player_id    BIGINT       NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    status       VARCHAR(20)  NOT NULL DEFAULT 'Pending',
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    responded_at TIMESTAMPTZ,
    CONSTRAINT uq_join_request_team_player UNIQUE (team_id, player_id)
);

ALTER TABLE notifications
    ADD COLUMN join_request_id BIGINT REFERENCES team_join_requests(id) ON DELETE CASCADE;

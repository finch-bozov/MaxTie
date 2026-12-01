/* ============================================================
   Persistent team membership: players belong to teams
   (many-to-many). Distinct from event_team_players, which is
   per-event team assignment.

   Also adds team ownership (created_by) so the owner (or an
   admin) controls the roster.
   ============================================================ */

ALTER TABLE teams
    ADD COLUMN created_by_player_id BIGINT REFERENCES players(id);

CREATE TABLE team_players (
    team_id   BIGINT NOT NULL REFERENCES teams(id)   ON DELETE CASCADE,
    player_id BIGINT NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    PRIMARY KEY (team_id, player_id)
);

CREATE INDEX idx_team_players_player ON team_players(player_id);

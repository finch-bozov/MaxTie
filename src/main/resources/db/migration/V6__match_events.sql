/* ============================================================
   In-match event log: goals, substitutions, yellow/red cards.

   Each participant slot references EITHER a registered player OR a
   guest by name snapshot (guests are not tracked as rows). The
   timeline is ordered by insertion (id ascending); minute is optional.

   Slot meaning per kind:
     Goal         primary = scorer,     secondary = assist (optional)
     Substitution primary = player IN,  secondary = player OUT
     Yellow/Red   primary = carded player
   ============================================================ */

CREATE TABLE match_events (
    id                   BIGSERIAL    PRIMARY KEY,
    event_id             BIGINT       NOT NULL REFERENCES events(id)      ON DELETE CASCADE,
    event_team_id        BIGINT       NOT NULL REFERENCES event_teams(id) ON DELETE CASCADE,
    kind                 VARCHAR(20)  NOT NULL,
    minute               INTEGER,
    primary_player_id    BIGINT       REFERENCES players(id) ON DELETE SET NULL,
    secondary_player_id  BIGINT       REFERENCES players(id) ON DELETE SET NULL,
    primary_guest_name   VARCHAR(100),
    secondary_guest_name VARCHAR(100),
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_match_event_minute CHECK (minute IS NULL OR minute >= 1)
);

CREATE INDEX idx_match_events_event ON match_events(event_id, id);
CREATE INDEX idx_match_events_team  ON match_events(event_team_id);

/* ============================================================
   First-unlock timestamp per player per achievement. Written the
   first time a player meets an achievement's condition; the row
   then persists (achievements stay unlocked). Existing earners are
   stamped at first evaluation, since no historical date exists.
   ============================================================ */

CREATE TABLE player_achievement_unlocks (
    player_id    BIGINT       NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    achievement  VARCHAR(40)  NOT NULL,
    unlocked_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    PRIMARY KEY (player_id, achievement)
);

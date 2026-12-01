/* ============================================================
   Football-boots photo archive.

   The player's CURRENT boots photo lives on players.football_boots_photo
   (already defined in V1). This table keeps the HISTORY: one row per time
   a player sets a new boots photo, with the timestamp it was set.

   A "one boots photo per user per day" rule is enforced in the service
   layer (rejects a second set within the same calendar day).
   ============================================================ */

CREATE TABLE boots_photo_archive (
    id         BIGSERIAL    PRIMARY KEY,
    player_id  BIGINT       NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    url        TEXT         NOT NULL,
    set_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_boots_archive_player ON boots_photo_archive(player_id, set_at DESC);

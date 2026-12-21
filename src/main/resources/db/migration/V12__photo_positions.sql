/* ============================================================
   Stored CSS object-position ("<x>% <y>%") for the profile and
   current boots photos, so a user can reposition an image that
   overflows its display frame. Defaults to centered.
   ============================================================ */

ALTER TABLE players ADD COLUMN photo_position                VARCHAR(20);
ALTER TABLE players ADD COLUMN football_boots_photo_position VARCHAR(20);

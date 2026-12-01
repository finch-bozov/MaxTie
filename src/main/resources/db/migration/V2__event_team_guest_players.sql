/* ============================================================
   Add guest (non-app) players to event teams.
   A team's roster = registered app players (event_team_players)
   plus a list of free-text guest names stored here.
   ============================================================ */

ALTER TABLE event_teams
    ADD COLUMN guest_players TEXT[] NOT NULL DEFAULT '{}';

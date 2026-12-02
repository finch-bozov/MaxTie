/* ============================================================
   Team invitations. A team owner/admin invites a player; the player
   accepts or declines from the notification bell. Reuses the generic
   notifications feed via a nullable team_invitation_id link.
   ============================================================ */

CREATE TABLE team_invitations (
    id                   BIGSERIAL    PRIMARY KEY,
    team_id              BIGINT       NOT NULL REFERENCES teams(id)   ON DELETE CASCADE,
    invited_player_id    BIGINT       NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    invited_by_player_id BIGINT       REFERENCES players(id)          ON DELETE SET NULL,
    status               VARCHAR(20)  NOT NULL DEFAULT 'Pending',
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    responded_at         TIMESTAMPTZ,
    CONSTRAINT uq_team_invitation_team_player UNIQUE (team_id, invited_player_id)
);

ALTER TABLE notifications
    ADD COLUMN team_invitation_id BIGINT REFERENCES team_invitations(id) ON DELETE CASCADE;

CREATE INDEX idx_team_invitations_invited_player ON team_invitations(invited_player_id);

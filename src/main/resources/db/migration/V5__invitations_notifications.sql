/* ============================================================
   Event invitations + generic user notification feed.

   An invitation is the source of truth for the accept/decline flow
   (accepting registers the player if a slot is free, otherwise waitlists
   them). Each invitation spawns a notification row for the invited player,
   surfaced in the bell feed and fetched on demand (no background polling).
   ============================================================ */

CREATE TABLE event_invitations (
    id                   BIGSERIAL    PRIMARY KEY,
    event_id             BIGINT       NOT NULL REFERENCES events(id)  ON DELETE CASCADE,
    invited_player_id    BIGINT       NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    invited_by_player_id BIGINT       REFERENCES players(id)          ON DELETE SET NULL,
    status               VARCHAR(20)  NOT NULL DEFAULT 'Pending',
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    responded_at         TIMESTAMPTZ,
    CONSTRAINT uq_invitation_event_player UNIQUE (event_id, invited_player_id)
);

CREATE TABLE notifications (
    id                  BIGSERIAL    PRIMARY KEY,
    recipient_player_id BIGINT       NOT NULL REFERENCES players(id)            ON DELETE CASCADE,
    type                VARCHAR(40)  NOT NULL,
    message             VARCHAR(255) NOT NULL,
    invitation_id       BIGINT       REFERENCES event_invitations(id)           ON DELETE CASCADE,
    read_flag           BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_invitations_invited_player ON event_invitations(invited_player_id);
CREATE INDEX idx_invitations_event          ON event_invitations(event_id);
CREATE INDEX idx_notifications_recipient    ON notifications(recipient_player_id);
CREATE INDEX idx_notifications_unread       ON notifications(recipient_player_id, read_flag);

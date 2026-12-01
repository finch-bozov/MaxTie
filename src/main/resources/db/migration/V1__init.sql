/* ============================================================
   Enums
   ============================================================ */

CREATE TYPE event_status AS ENUM (
    'Will Be Played',
    'Cancelled',
    'Finished',
    'Ongoing'
);

CREATE TYPE recurrence_type AS ENUM (
    'None',
    'Daily',
    'Weekly',
    'BiWeekly',
    'Monthly'
);

CREATE TYPE match_type AS ENUM (
    '6v6',
    '9v9',
    '10v10',
    '11v11'
);

CREATE TYPE feedback_type AS ENUM (
    'Positive',
    'Negative'
);


/* ============================================================
   Players (merged with accounts)
   ============================================================ */

CREATE TABLE players (
    id                   BIGSERIAL    PRIMARY KEY,
    username             VARCHAR(50)  NOT NULL UNIQUE,
    password_hash        TEXT         NOT NULL,
    email                VARCHAR(100) UNIQUE,
    first_name           VARCHAR(50),
    last_name            VARCHAR(50),
    age                  SMALLINT,
    name                 VARCHAR(100) NOT NULL,
    preferred_positions  TEXT[],
    region               VARCHAR(50),
    photo                TEXT,
    football_boots_photo TEXT,
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE player_roles (
    player_id BIGINT      NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    role      VARCHAR(20) NOT NULL,
    PRIMARY KEY (player_id, role)
);


/* ============================================================
   Teams
   ============================================================ */

CREATE TABLE teams (
    id         BIGSERIAL    PRIMARY KEY,
    name       VARCHAR(100) NOT NULL,
    logo       TEXT,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);


/* ============================================================
   Events
   ============================================================ */

CREATE TABLE events (
    id                   BIGSERIAL       PRIMARY KEY,
    created_by_player_id BIGINT          REFERENCES players(id),
    parent_event_id      BIGINT          REFERENCES events(id),
    region               VARCHAR(50),
    location             TEXT            NOT NULL,
    datetime             TIMESTAMPTZ     NOT NULL,
    status               VARCHAR(30)     NOT NULL DEFAULT 'Will Be Played',
    pitch_price          NUMERIC(5,2),
    language             VARCHAR(30),
    recurrence_type      VARCHAR(20)     NOT NULL DEFAULT 'None',
    recurrence_until     TIMESTAMPTZ,
    match_type           VARCHAR(10)      NOT NULL,
    max_players          SMALLINT        NOT NULL,
    is_open              BOOLEAN         NOT NULL DEFAULT FALSE,
    waitlist_enabled     BOOLEAN         NOT NULL DEFAULT FALSE,
    result               VARCHAR(10),
    feedback             VARCHAR(20),
    archived_at          TIMESTAMPTZ,
    created_at           TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ     NOT NULL DEFAULT NOW()
);


/* ============================================================
   Event Players
   ============================================================ */

CREATE TABLE event_players (
    event_id  BIGINT NOT NULL REFERENCES events(id)  ON DELETE CASCADE,
    player_id BIGINT NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    PRIMARY KEY (event_id, player_id)
);


/* ============================================================
   Event Teams
   ============================================================ */

CREATE TABLE event_teams (
    id       BIGSERIAL   PRIMARY KEY,
    event_id BIGINT      NOT NULL REFERENCES events(id) ON DELETE CASCADE,
    team_id  BIGINT      REFERENCES teams(id),
    name     VARCHAR(100),
    side     VARCHAR(20) NOT NULL,
    CONSTRAINT chk_event_team_identity CHECK (team_id IS NOT NULL OR name IS NOT NULL)
);


/* ============================================================
   Event Team Players
   ============================================================ */

CREATE TABLE event_team_players (
    event_team_id BIGINT NOT NULL REFERENCES event_teams(id) ON DELETE CASCADE,
    player_id     BIGINT NOT NULL REFERENCES players(id)     ON DELETE CASCADE,
    PRIMARY KEY (event_team_id, player_id)
);


/* ============================================================
   Event Waitlist
   ============================================================ */

CREATE TABLE event_waitlist (
    id        BIGSERIAL   PRIMARY KEY,
    event_id  BIGINT      NOT NULL REFERENCES events(id)  ON DELETE CASCADE,
    player_id BIGINT      NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    joined_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (event_id, player_id)
);


/* ============================================================
   Indexes
   ============================================================ */

CREATE INDEX idx_players_username          ON players(username);
CREATE INDEX idx_events_datetime           ON events(datetime);
CREATE INDEX idx_events_status             ON events(status);
CREATE INDEX idx_events_parent             ON events(parent_event_id);
CREATE INDEX idx_event_players_player      ON event_players(player_id);
CREATE INDEX idx_event_teams_event         ON event_teams(event_id);
CREATE INDEX idx_event_team_players_player ON event_team_players(player_id);
CREATE INDEX idx_event_waitlist_event      ON event_waitlist(event_id);

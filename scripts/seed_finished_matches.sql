-- =====================================================================
-- Seed ~50 finished matches with teams, match events, and player feedback
-- (including detailed per-attribute ratings).
--
-- Idempotent: every row it creates is tied to events whose location starts
-- with 'SEED '. Re-running first removes previously seeded data (ON DELETE
-- CASCADE from events), then recreates it.
--
-- Scores: high (bias toward 3..9 per side, some blowouts, capped < 10), with a
-- block of matches ending in a shutout (one side on 0) and a few 0-0, so clean
-- sheets accumulate. events.result matches logged Goal events so the derived
-- score and clean-sheet logic agree.
--
-- Skill: each player gets a persistent tier (elite / mid / weak), so a few stars
-- rate ~17-20 (and earn attribute achievements) and some rate ~3-8. Goalkeepers
-- get high Goalkeeping; outfielders get low Goalkeeping.
--
-- Run:
--   PGPASSWORD=maxtie psql -h localhost -U maxtie -d maxtie -f scripts/seed_finished_matches.sql
-- =====================================================================

BEGIN;

DELETE FROM events WHERE location LIKE 'SEED %';

DO $$
DECLARE
    N_MATCHES   INT := 50;

    pids        BIGINT[];
    gk_pids     BIGINT[];
    n_players   INT;

    -- Persistent skill tier per player id: 'elite' | 'mid' | 'weak'.
    -- (Filled below from the actual roster; a few elites, a few weak.)
    elite_ids   BIGINT[];
    weak_ids    BIGINT[];

    attrs       TEXT[] := ARRAY[
        'CROSSING','DRIBBLING','FINISHING','FIRST_TOUCH','HEADING','LONG_SHOTS','PASSING','TACKLING',
        'AGGRESSION','ANTICIPATION','COMPOSURE','DECISIONS','FLAIR','OFF_THE_BALL','TEAMWORK','VISION','WORK_RATE',
        'PACE','STAMINA','STRENGTH','GOALKEEPING','DEFENDING'];

    locations   TEXT[] := ARRAY[
        'Arena Sofia','Vitosha Pitch','Lokomotiv Ground','Levski Field','Marica Park',
        'Seaside Court','Highland Turf','Riverside Pitch','Central Dome','Old Town Field'];
    regions     TEXT[] := ARRAY['Sofia','Plovdiv','Varna','Burgas'];
    match_types TEXT[] := ARRAY['6v6','9v9','10v10','11v11'];
    vibes       TEXT[] := ARRAY['Chill','Intense','Unplayable'];
    balances    TEXT[] := ARRAY['Unbalanced','Somewhat Balanced','Well Balanced'];

    m           INT;
    ev_id       BIGINT;
    home_tid    BIGINT;
    away_tid    BIGINT;
    team_size   INT;
    roster      BIGINT[];
    home        BIGINT[];
    away        BIGINT[];
    home_goals  INT;
    away_goals  INT;
    ev_dt       TIMESTAMPTZ;
    mt          TEXT;
    creator     BIGINT;
    shutout     INT;        -- 0 none, 1 home clean sheet, 2 away clean sheet, 3 goalless

    g           INT;
    scorer      BIGINT;
    assister    BIGINT;
    minute      INT;

    submitter   BIGINT;
    rated       BIGINT;
    fb_id       BIGINT;
    rating_id   BIGINT;
    mvp         BIGINT;
    a           TEXT;
    val         INT;
    is_gk       BOOLEAN;
    tier        TEXT;
    center      INT;        -- skill center for the rated player (per tier)
BEGIN
    SELECT array_agg(id ORDER BY id) INTO pids FROM players;
    SELECT array_agg(id ORDER BY id) INTO gk_pids
        FROM players WHERE 'GK' = ANY(preferred_positions);
    n_players := array_length(pids, 1);
    IF gk_pids IS NULL THEN gk_pids := ARRAY[]::BIGINT[]; END IF;

    -- Pick ~4 elites and ~4 weak players deterministically (first/last of a stable shuffle).
    PERFORM setseed(0.4242);
    SELECT array_agg(pid) INTO elite_ids FROM (
        SELECT pid FROM unnest(pids) pid ORDER BY md5(pid::text) LIMIT 4) s;
    SELECT array_agg(pid) INTO weak_ids FROM (
        SELECT pid FROM unnest(pids) pid ORDER BY md5(pid::text) DESC LIMIT 4) s;

    FOR m IN 1..N_MATCHES LOOP
        PERFORM setseed(((m * 0.0191) - floor(m * 0.0191)));

        mt := match_types[1 + (m % array_length(match_types,1))];
        team_size := CASE mt
            WHEN '6v6' THEN 6 WHEN '9v9' THEN 9 WHEN '10v10' THEN 10 ELSE 11 END;
        IF team_size * 2 > n_players THEN team_size := n_players / 2; END IF;

        SELECT array_agg(pid ORDER BY random()) INTO roster FROM unnest(pids) AS pid;
        roster := roster[1 : team_size*2];
        home := roster[1 : team_size];
        away := roster[team_size+1 : team_size*2];
        creator := home[1];

        ev_dt := (NOW() - ((N_MATCHES + 5 - m) || ' days')::interval)
                 - (m % 5 || ' hours')::interval;

        -- Decide a shutout pattern for ~40% of matches so clean sheets accumulate.
        shutout := CASE
            WHEN m % 5 = 0 THEN 1        -- home clean sheet
            WHEN m % 5 = 2 THEN 2        -- away clean sheet
            WHEN m % 13 = 0 THEN 3       -- goalless draw
            ELSE 0 END;

        -- High scores: 3..9 typical, with occasional 1..2. Cap 9.
        home_goals := LEAST(9, 2 + floor(random()*8)::int);
        away_goals := LEAST(9, 2 + floor(random()*8)::int);
        IF shutout = 1 THEN away_goals := 0; home_goals := GREATEST(1, home_goals);
        ELSIF shutout = 2 THEN home_goals := 0; away_goals := GREATEST(1, away_goals);
        ELSIF shutout = 3 THEN home_goals := 0; away_goals := 0;
        END IF;

        INSERT INTO events (created_by_player_id, region, location, datetime, status,
                            pitch_price, language, recurrence_type, match_type, max_players,
                            is_open, waitlist_enabled, result)
        VALUES (creator,
                regions[1 + (m % array_length(regions,1))],
                'SEED ' || locations[1 + (m % array_length(locations,1))] || ' #' || m,
                ev_dt, 'Finished',
                round((40 + random()*60)::numeric, 2),
                'English', 'None', mt, (team_size*2)::smallint,
                false, false,
                home_goals || '-' || away_goals)
        RETURNING id INTO ev_id;

        INSERT INTO event_players (event_id, player_id)
        SELECT ev_id, pid FROM unnest(roster) AS pid;

        INSERT INTO event_teams (event_id, name, side)
        VALUES (ev_id, 'Home XI', 'home') RETURNING id INTO home_tid;
        INSERT INTO event_teams (event_id, name, side)
        VALUES (ev_id, 'Away XI', 'away') RETURNING id INTO away_tid;

        INSERT INTO event_team_players (event_team_id, player_id)
        SELECT home_tid, pid FROM unnest(home) AS pid;
        INSERT INTO event_team_players (event_team_id, player_id)
        SELECT away_tid, pid FROM unnest(away) AS pid;

        FOR g IN 1..home_goals LOOP
            scorer := home[1 + floor(random()*team_size)::int];
            assister := home[1 + floor(random()*team_size)::int];
            IF assister = scorer THEN assister := NULL; END IF;
            minute := 1 + floor(random()*90)::int;
            INSERT INTO match_events (event_id, event_team_id, kind, minute, primary_player_id, secondary_player_id)
            VALUES (ev_id, home_tid, 'Goal', minute, scorer, assister);
        END LOOP;

        FOR g IN 1..away_goals LOOP
            scorer := away[1 + floor(random()*team_size)::int];
            assister := away[1 + floor(random()*team_size)::int];
            IF assister = scorer THEN assister := NULL; END IF;
            minute := 1 + floor(random()*90)::int;
            INSERT INTO match_events (event_id, event_team_id, kind, minute, primary_player_id, secondary_player_id)
            VALUES (ev_id, away_tid, 'Goal', minute, scorer, assister);
        END LOOP;

        INSERT INTO match_events (event_id, event_team_id, kind, minute, primary_player_id)
        VALUES (ev_id, home_tid, 'Yellow Card', 1 + floor(random()*90)::int, home[1 + floor(random()*team_size)::int]);
        INSERT INTO match_events (event_id, event_team_id, kind, minute, primary_player_id)
        VALUES (ev_id, away_tid, 'Yellow Card', 1 + floor(random()*90)::int, away[1 + floor(random()*team_size)::int]);
        IF random() < 0.3 THEN
            INSERT INTO match_events (event_id, event_team_id, kind, minute, primary_player_id)
            VALUES (ev_id, away_tid, 'Red Card', 1 + floor(random()*90)::int, away[1 + floor(random()*team_size)::int]);
        END IF;
        IF team_size >= 3 THEN
            INSERT INTO match_events (event_id, event_team_id, kind, minute, primary_player_id, secondary_player_id)
            VALUES (ev_id, home_tid, 'Substitution', 1 + floor(random()*90)::int, home[1], home[2]);
        END IF;

        -- Feedback from most participants (skip ~1 in 6).
        FOREACH submitter IN ARRAY roster LOOP
            CONTINUE WHEN random() < 0.17;

            mvp := roster[1 + floor(random()*array_length(roster,1))::int];
            IF mvp = submitter THEN mvp := NULL; END IF;

            INSERT INTO event_feedback (event_id, player_id, match_vibe, team_balance,
                                        match_rating, would_play_again, mvp_player_id)
            VALUES (ev_id, submitter,
                    vibes[1 + floor(random()*3)::int],
                    balances[1 + floor(random()*3)::int],
                    (1 + floor(random()*5))::smallint,
                    random() < 0.8, mvp)
            RETURNING id INTO fb_id;

            FOREACH rated IN ARRAY roster LOOP
                CONTINUE WHEN rated = submitter;
                CONTINUE WHEN random() < 0.1;

                IF random() < 0.06 THEN
                    INSERT INTO event_feedback_ratings (feedback_id, rated_player_id, rating, no_show)
                    VALUES (fb_id, rated, NULL, true);
                    CONTINUE;
                END IF;

                is_gk := rated = ANY(gk_pids);
                tier := CASE
                    WHEN rated = ANY(elite_ids) THEN 'elite'
                    WHEN rated = ANY(weak_ids)  THEN 'weak'
                    ELSE 'mid' END;
                -- Overall match rating (1..10) tracks the tier loosely.
                INSERT INTO event_feedback_ratings (feedback_id, rated_player_id, rating, no_show)
                VALUES (fb_id, rated,
                        (CASE tier WHEN 'elite' THEN 8 + floor(random()*3)::int   -- 8..10
                                   WHEN 'weak'  THEN 2 + floor(random()*3)::int   -- 2..4
                                   ELSE 5 + floor(random()*4)::int END)::smallint, -- 5..8
                        false)
                RETURNING id INTO rating_id;

                -- Per-attribute ratings centered on the tier (elite high, weak low),
                -- with small per-rating jitter. GK stat depends on whether they keep.
                center := CASE tier WHEN 'elite' THEN 17 WHEN 'weak' THEN 5 ELSE 11 END;

                FOREACH a IN ARRAY attrs LOOP
                    CONTINUE WHEN random() < 0.12;
                    IF a = 'GOALKEEPING' THEN
                        val := CASE WHEN is_gk THEN 15 + floor(random()*6)::int    -- 15..20
                                    ELSE 1 + floor(random()*5)::int END;           -- 1..5
                    ELSIF is_gk AND a IN ('PACE','DRIBBLING','FINISHING','LONG_SHOTS','CROSSING') THEN
                        val := 4 + floor(random()*6)::int;                         -- GK weak outfield
                    ELSE
                        val := center + (floor(random()*5)::int - 2);             -- center +/- 2
                    END IF;
                    IF val > 20 THEN val := 20; END IF;
                    IF val < 1  THEN val := 1;  END IF;
                    INSERT INTO event_feedback_rating_attributes (rating_id, attribute, value)
                    VALUES (rating_id, a, val::smallint);
                END LOOP;
            END LOOP;
        END LOOP;
    END LOOP;
END $$;

COMMIT;

SELECT 'events' AS kind, count(*) FROM events WHERE location LIKE 'SEED %'
UNION ALL SELECT 'match_events', count(*) FROM match_events me
    JOIN events e ON e.id=me.event_id WHERE e.location LIKE 'SEED %'
UNION ALL SELECT 'feedback', count(*) FROM event_feedback f
    JOIN events e ON e.id=f.event_id WHERE e.location LIKE 'SEED %'
UNION ALL SELECT 'ratings', count(*) FROM event_feedback_ratings r
    JOIN event_feedback f ON f.id=r.feedback_id JOIN events e ON e.id=f.event_id WHERE e.location LIKE 'SEED %'
UNION ALL SELECT 'attribute_ratings', count(*) FROM event_feedback_rating_attributes ra
    JOIN event_feedback_ratings r ON r.id=ra.rating_id JOIN event_feedback f ON f.id=r.feedback_id
    JOIN events e ON e.id=f.event_id WHERE e.location LIKE 'SEED %';

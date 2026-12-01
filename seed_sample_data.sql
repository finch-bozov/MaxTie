-- ============================================================
--  MaxTie sample / test data
--
--  Idempotent-ish: guards new players by username so re-running does
--  not duplicate accounts. Events/match-events/feedback are always appended.
--
--  Finished matches carry full rosters (10-12 players), rich goal/assist
--  timelines whose home/away split matches the stored `result`, plus player
--  feedback (match vibe, team balance, rating, MVP) and per-teammate ratings.
--
--  All seeded players use password: test
--  (BCrypt hash reused from the 'test' account, which is created if missing.
--  That account is an ADMIN with password 'test' — demo data only, never use
--  this script against a real deployment.)
--
--  Run (Docker):
--    docker compose exec -T postgres psql -U maxtie -d maxtie < seed_sample_data.sql
--  Run (local psql):
--    PGPASSWORD=maxtie psql -h localhost -U maxtie -d maxtie -f seed_sample_data.sql
-- ============================================================

-- Provides crypt()/gen_salt() used to create the 'test' account's BCrypt hash.
CREATE EXTENSION IF NOT EXISTS pgcrypto;

DO $$
DECLARE
    pw           TEXT;
    admin_id     BIGINT;

    -- player ids
    p1 BIGINT; p2 BIGINT; p3 BIGINT; p4 BIGINT; p5 BIGINT; p6 BIGINT;
    p7 BIGINT; p8 BIGINT; p9 BIGINT; p10 BIGINT; p11 BIGINT; p12 BIGINT;

    -- event / team ids
    ev BIGINT; home BIGINT; away BIGINT;
    rootA BIGINT; rootB BIGINT;
BEGIN
    -- Make sure a 'test' account exists (password: test) so this script also works
    -- on a brand-new database. If one already exists it is left untouched.
    -- The hash is BCrypt ($2a$), which Spring's BCryptPasswordEncoder accepts.
    INSERT INTO players (username, password_hash, email, name)
    VALUES ('test', crypt('test', gen_salt('bf', 10)), 'test@test.io', 'Test User')
    ON CONFLICT (username) DO NOTHING;
    INSERT INTO player_roles (player_id, role)
    SELECT id, r FROM players, unnest(ARRAY['PLAYER','ADMIN']) AS r
    WHERE username = 'test'
      AND NOT EXISTS (SELECT 1 FROM player_roles pr WHERE pr.player_id = players.id);

    -- Reuse the 'test' account's bcrypt hash so the seeded accounts share a known password.
    SELECT password_hash INTO pw FROM players WHERE username = 'test';
    IF pw IS NULL THEN
        -- Fallback: any existing account's hash (all demo accounts use 'test').
        SELECT password_hash INTO pw FROM players ORDER BY id LIMIT 1;
    END IF;

    SELECT id INTO admin_id FROM players WHERE username = 'test';
    IF admin_id IS NULL THEN
        SELECT id INTO admin_id FROM players ORDER BY id LIMIT 1;
    END IF;

    -- --------------------------------------------------------
    -- Players (all role PLAYER, password = test)
    -- --------------------------------------------------------
    -- Helper pattern: insert if the username is free, then resolve the id.
    INSERT INTO players (username, password_hash, email, first_name, last_name, age, name, preferred_positions, region)
    VALUES
        ('alex',    pw, 'alex@test.io',    'Alex',    'Stone',   24, 'Alex Stone',    ARRAY['FWD'],        'Sofia'),
        ('ben',     pw, 'ben@test.io',     'Ben',     'Carter',  27, 'Ben Carter',    ARRAY['MID','FWD'],  'Sofia'),
        ('chris',   pw, 'chris@test.io',   'Chris',   'Novak',   22, 'Chris Novak',   ARRAY['DEF'],        'Plovdiv'),
        ('diego',   pw, 'diego@test.io',   'Diego',   'Ramos',   30, 'Diego Ramos',   ARRAY['GK'],         'Sofia'),
        ('evan',    pw, 'evan@test.io',    'Evan',    'Lee',      25, 'Evan Lee',      ARRAY['MID'],        'Varna'),
        ('felix',   pw, 'felix@test.io',   'Felix',   'Brandt',  28, 'Felix Brandt',  ARRAY['DEF','MID'],  'Sofia'),
        ('george',  pw, 'george@test.io',  'George',  'Petrov',  26, 'George Petrov', ARRAY['FWD'],        'Burgas'),
        ('hugo',    pw, 'hugo@test.io',    'Hugo',    'Silva',   23, 'Hugo Silva',    ARRAY['MID'],        'Plovdiv'),
        ('ivan',    pw, 'ivan@test.io',    'Ivan',    'Kolev',   31, 'Ivan Kolev',    ARRAY['DEF'],        'Sofia'),
        ('jack',    pw, 'jack@test.io',    'Jack',    'Moore',   20, 'Jack Moore',    ARRAY['FWD','MID'],  'Varna'),
        ('kevin',   pw, 'kevin@test.io',   'Kevin',   'Hart',    29, 'Kevin Hart',    ARRAY['GK'],         'Sofia'),
        ('liam',    pw, 'liam@test.io',    'Liam',    'Ford',    24, 'Liam Ford',     ARRAY['MID','FWD'],  'Burgas')
    ON CONFLICT (username) DO NOTHING;

    SELECT id INTO p1  FROM players WHERE username = 'alex';
    SELECT id INTO p2  FROM players WHERE username = 'ben';
    SELECT id INTO p3  FROM players WHERE username = 'chris';
    SELECT id INTO p4  FROM players WHERE username = 'diego';
    SELECT id INTO p5  FROM players WHERE username = 'evan';
    SELECT id INTO p6  FROM players WHERE username = 'felix';
    SELECT id INTO p7  FROM players WHERE username = 'george';
    SELECT id INTO p8  FROM players WHERE username = 'hugo';
    SELECT id INTO p9  FROM players WHERE username = 'ivan';
    SELECT id INTO p10 FROM players WHERE username = 'jack';
    SELECT id INTO p11 FROM players WHERE username = 'kevin';
    SELECT id INTO p12 FROM players WHERE username = 'liam';

    -- Ensure the PLAYER role for every seeded account.
    INSERT INTO player_roles (player_id, role)
    SELECT id, 'PLAYER' FROM players
    WHERE username IN ('alex','ben','chris','diego','evan','felix','george','hugo','ivan','jack','kevin','liam')
    ON CONFLICT DO NOTHING;

    -- --------------------------------------------------------
    -- Additional players with Bulgarian names (bring total to 50).
    -- All role PLAYER, password = test. Idempotent by username.
    -- --------------------------------------------------------
    INSERT INTO players (username, password_hash, email, first_name, last_name, age, name, preferred_positions, region)
    VALUES
        ('georgi',    pw, 'georgi@test.io',    'Georgi',    'Dimitrov',   26, 'Georgi Dimitrov',   ARRAY['FWD'],        'Sofia'),
        ('dimitar',   pw, 'dimitar@test.io',   'Dimitar',   'Ivanov',     29, 'Dimitar Ivanov',    ARRAY['MID'],        'Plovdiv'),
        ('nikolay',   pw, 'nikolay@test.io',   'Nikolay',   'Petrov',     24, 'Nikolay Petrov',    ARRAY['DEF'],        'Varna'),
        ('stoyan',    pw, 'stoyan@test.io',    'Stoyan',    'Georgiev',   31, 'Stoyan Georgiev',   ARRAY['GK'],         'Burgas'),
        ('petar',     pw, 'petar@test.io',     'Petar',     'Stoyanov',   23, 'Petar Stoyanov',    ARRAY['MID','FWD'],  'Sofia'),
        ('iliya',     pw, 'iliya@test.io',     'Iliya',     'Hristov',    28, 'Iliya Hristov',     ARRAY['DEF','MID'],  'Ruse'),
        ('todor',     pw, 'todor@test.io',     'Todor',     'Kolev',      27, 'Todor Kolev',       ARRAY['FWD'],        'Plovdiv'),
        ('martin',    pw, 'martin@test.io',    'Martin',    'Angelov',    22, 'Martin Angelov',    ARRAY['MID'],        'Sofia'),
        ('viktor',    pw, 'viktor@test.io',    'Viktor',    'Marinov',    25, 'Viktor Marinov',    ARRAY['DEF'],        'Varna'),
        ('kaloyan',   pw, 'kaloyan@test.io',   'Kaloyan',   'Todorov',    30, 'Kaloyan Todorov',   ARRAY['GK'],         'Stara Zagora'),
        ('aleksandar',pw, 'aleksandar@test.io','Aleksandar','Nikolov',    24, 'Aleksandar Nikolov',ARRAY['FWD','MID'],  'Sofia'),
        ('boris',     pw, 'boris@test.io',     'Boris',     'Vasilev',    33, 'Boris Vasilev',     ARRAY['DEF'],        'Burgas'),
        ('emil',      pw, 'emil@test.io',      'Emil',      'Mihaylov',   26, 'Emil Mihaylov',     ARRAY['MID'],        'Pleven'),
        ('radoslav',  pw, 'radoslav@test.io',  'Radoslav',  'Yankov',     21, 'Radoslav Yankov',   ARRAY['FWD'],        'Plovdiv'),
        ('svetoslav', pw, 'svetoslav@test.io', 'Svetoslav', 'Dimov',      28, 'Svetoslav Dimov',   ARRAY['MID','DEF'],  'Sofia'),
        ('zhivko',    pw, 'zhivko@test.io',    'Zhivko',    'Iliev',      29, 'Zhivko Iliev',      ARRAY['GK'],         'Varna'),
        ('plamen',    pw, 'plamen@test.io',    'Plamen',    'Hadzhiev',   32, 'Plamen Hadzhiev',   ARRAY['DEF'],        'Ruse'),
        ('tsvetan',   pw, 'tsvetan@test.io',   'Tsvetan',   'Borisov',    25, 'Tsvetan Borisov',   ARRAY['FWD','MID'],  'Sofia'),
        ('krasimir',  pw, 'krasimir@test.io',  'Krasimir',  'Zlatev',     27, 'Krasimir Zlatev',   ARRAY['MID'],        'Blagoevgrad'),
        ('ventsislav',pw, 'ventsislav@test.io','Ventsislav','Panayotov',  23, 'Ventsislav Panayotov',ARRAY['DEF'],      'Plovdiv'),
        ('yordan',    pw, 'yordan@test.io',    'Yordan',    'Atanasov',   30, 'Yordan Atanasov',   ARRAY['FWD'],        'Sofia'),
        ('simeon',    pw, 'simeon@test.io',    'Simeon',    'Gospodinov', 24, 'Simeon Gospodinov', ARRAY['MID','FWD'],  'Burgas'),
        ('vasil',     pw, 'vasil@test.io',     'Vasil',     'Kirilov',    28, 'Vasil Kirilov',     ARRAY['DEF','MID'],  'Varna'),
        ('lyubomir',  pw, 'lyubomir@test.io',  'Lyubomir',  'Spasov',     26, 'Lyubomir Spasov',   ARRAY['GK'],         'Sofia'),
        ('hristo',    pw, 'hristo@test.io',    'Hristo',    'Draganov',   31, 'Hristo Draganov',   ARRAY['FWD'],        'Plovdiv'),
        ('angel',     pw, 'angel@test.io',     'Angel',     'Kostov',     22, 'Angel Kostov',      ARRAY['MID'],        'Pleven'),
        ('rumen',     pw, 'rumen@test.io',     'Rumen',     'Velinov',    29, 'Rumen Velinov',     ARRAY['DEF'],        'Sofia'),
        ('valentin',  pw, 'valentin@test.io',  'Valentin',  'Grozev',     27, 'Valentin Grozev',   ARRAY['MID','FWD'],  'Stara Zagora'),
        ('stefan',    pw, 'stefan@test.io',    'Stefan',    'Rusev',      25, 'Stefan Rusev',      ARRAY['FWD'],        'Varna'),
        ('miroslav',  pw, 'miroslav@test.io',  'Miroslav',  'Lazarov',    24, 'Miroslav Lazarov',  ARRAY['DEF'],        'Sofia'),
        ('bozhidar',  pw, 'bozhidar@test.io',  'Bozhidar',  'Tanev',      30, 'Bozhidar Tanev',    ARRAY['GK'],         'Burgas'),
        ('daniel',    pw, 'daniel@test.io',    'Daniel',    'Yanev',      23, 'Daniel Yanev',      ARRAY['MID'],        'Plovdiv'),
        ('kristiyan', pw, 'kristiyan@test.io', 'Kristiyan', 'Delchev',    21, 'Kristiyan Delchev', ARRAY['FWD','MID'],  'Sofia'),
        ('teodor',    pw, 'teodor@test.io',    'Teodor',    'Slavov',     28, 'Teodor Slavov',     ARRAY['DEF','MID'],  'Ruse')
    ON CONFLICT (username) DO NOTHING;

    -- Grant the PLAYER role to every Bulgarian-named account.
    INSERT INTO player_roles (player_id, role)
    SELECT id, 'PLAYER' FROM players
    WHERE username IN (
        'georgi','dimitar','nikolay','stoyan','petar','iliya','todor','martin','viktor','kaloyan',
        'aleksandar','boris','emil','radoslav','svetoslav','zhivko','plamen','tsvetan','krasimir','ventsislav',
        'yordan','simeon','vasil','lyubomir','hristo','angel','rumen','valentin','stefan','miroslav',
        'bozhidar','daniel','kristiyan','teodor'
    )
    ON CONFLICT DO NOTHING;

    -- ========================================================
    -- Standalone events (one of every status)
    -- ========================================================

    -- ---- WILL BE PLAYED (future, open) --------------------
    INSERT INTO events (created_by_player_id, region, location, datetime, status, pitch_price, language,
                        recurrence_type, match_type, max_players, is_open, waitlist_enabled)
    VALUES (admin_id, 'Sofia', 'Sunday Kickabout', now() + interval '5 days', 'Will Be Played', 80.00, 'EN',
            'None', '6v6', 12, TRUE, TRUE)
    RETURNING id INTO ev;
    INSERT INTO event_teams (event_id, name, side) VALUES (ev, 'Team A', 'home') RETURNING id INTO home;
    INSERT INTO event_teams (event_id, name, side) VALUES (ev, 'Team B', 'away') RETURNING id INTO away;
    INSERT INTO event_players (event_id, player_id) VALUES (ev,p1),(ev,p2),(ev,p3),(ev,p4);
    INSERT INTO event_team_players (event_team_id, player_id) VALUES (home,p1),(home,p2),(away,p3),(away,p4);

    -- ---- ONGOING (started ~20 min ago) --------------------
    INSERT INTO events (created_by_player_id, region, location, datetime, status, pitch_price, language,
                        recurrence_type, match_type, max_players, is_open, waitlist_enabled)
    VALUES (admin_id, 'Sofia', 'Midweek Live Match', now() - interval '20 minutes', 'Ongoing', 100.00, 'EN',
            'None', '6v6', 12, FALSE, FALSE)
    RETURNING id INTO ev;
    INSERT INTO event_teams (event_id, name, side) VALUES (ev, 'Team A', 'home') RETURNING id INTO home;
    INSERT INTO event_teams (event_id, name, side) VALUES (ev, 'Team B', 'away') RETURNING id INTO away;
    INSERT INTO event_players (event_id, player_id) VALUES (ev,p5),(ev,p6),(ev,p7),(ev,p8);
    INSERT INTO event_team_players (event_team_id, player_id) VALUES (home,p5),(home,p6),(away,p7),(away,p8);
    -- a goal already scored live
    INSERT INTO match_events (event_id, event_team_id, kind, minute, primary_player_id, secondary_player_id)
    VALUES (ev, home, 'Goal', 12, p5, p6);

    -- ---- CANCELLED ---------------------------------------
    INSERT INTO events (created_by_player_id, region, location, datetime, status, pitch_price, language,
                        recurrence_type, match_type, max_players, is_open, waitlist_enabled)
    VALUES (admin_id, 'Plovdiv', 'Rained-Out Friendly', now() + interval '2 days', 'Cancelled', 60.00, 'BG',
            'None', '6v6', 12, FALSE, FALSE)
    RETURNING id INTO ev;
    INSERT INTO event_teams (event_id, name, side) VALUES (ev, 'Team A', 'home') RETURNING id INTO home;
    INSERT INTO event_teams (event_id, name, side) VALUES (ev, 'Team B', 'away') RETURNING id INTO away;

    -- ---- FINISHED (fully populated: full 6v6 roster + goals/assists/cards/subs + score + feedback) ----
    INSERT INTO events (created_by_player_id, region, location, datetime, status, pitch_price, language,
                        recurrence_type, match_type, max_players, is_open, waitlist_enabled, result)
    VALUES (admin_id, 'Sofia', 'Championship Final', now() - interval '3 days', 'Finished', 120.00, 'EN',
            'None', '6v6', 12, FALSE, FALSE, '6-5')
    RETURNING id INTO ev;
    INSERT INTO event_teams (event_id, name, side) VALUES (ev, 'Team A', 'home') RETURNING id INTO home;
    INSERT INTO event_teams (event_id, name, side) VALUES (ev, 'Team B', 'away') RETURNING id INTO away;
    -- Full 12-player roster (6 per side)
    INSERT INTO event_players (event_id, player_id)
    VALUES (ev,p1),(ev,p2),(ev,p3),(ev,p4),(ev,p5),(ev,p6),
           (ev,p7),(ev,p8),(ev,p9),(ev,p10),(ev,p11),(ev,p12);
    INSERT INTO event_team_players (event_team_id, player_id)
    VALUES (home,p1),(home,p2),(home,p5),(home,p6),(home,p9),(home,p11),   -- home: alex, ben, evan, felix, ivan, kevin(GK)
           (away,p3),(away,p4),(away,p7),(away,p8),(away,p10),(away,p12);   -- away: chris, diego(GK), george, hugo, jack, liam
    -- Goals: home 6 (alex x2, ben, evan, felix, ivan), away 5 (jack x2, liam, george, hugo) — matches result 6-5
    INSERT INTO match_events (event_id, event_team_id, kind, minute, primary_player_id, secondary_player_id) VALUES
        (ev, home, 'Goal',  8, p1, p2),   -- alex scores, ben assist
        (ev, away, 'Goal', 15, p10, p7),  -- jack scores, george assist
        (ev, home, 'Goal', 22, p5, p1),   -- evan scores, alex assist
        (ev, away, 'Goal', 29, p7, p8),   -- george scores, hugo assist
        (ev, home, 'Goal', 38, p1, p9),   -- alex scores again, ivan assist
        (ev, away, 'Goal', 44, p12, p10), -- liam scores, jack assist
        (ev, home, 'Goal', 52, p2, p1),   -- ben scores, alex assist
        (ev, away, 'Goal', 61, p10, NULL),-- jack scores again
        (ev, home, 'Goal', 68, p6, p5),   -- felix scores, evan assist
        (ev, away, 'Goal', 75, p8, p7),   -- hugo scores, george assist
        (ev, home, 'Goal', 84, p9, p6);   -- ivan scores, felix assist
    -- Cards
    INSERT INTO match_events (event_id, event_team_id, kind, minute, primary_player_id) VALUES
        (ev, away, 'Yellow Card', 34, p3),
        (ev, home, 'Yellow Card', 63, p9),
        (ev, away, 'Red Card',    80, p4);
    -- Substitutions (primary = IN, secondary = OUT)
    INSERT INTO match_events (event_id, event_team_id, kind, minute, primary_player_id, secondary_player_id) VALUES
        (ev, home, 'Substitution', 65, p11, p1),  -- kevin in, alex out
        (ev, away, 'Substitution', 70, p12, p10); -- liam in, jack out

    -- ---- Feedback for the Championship Final ----
    -- Submissions from registered players (vibe/balance/rating/play-again/mvp).
    INSERT INTO event_feedback (event_id, player_id, match_vibe, team_balance, match_rating, would_play_again, mvp_player_id) VALUES
        (ev, p1,  'Intense', 'Well Balanced',      5, TRUE,  p1),
        (ev, p2,  'Intense', 'Somewhat Balanced',  4, TRUE,  p1),
        (ev, p3,  'Intense', 'Somewhat Balanced',  4, TRUE,  p10),
        (ev, p5,  'Chill',   'Well Balanced',       5, TRUE,  p5),
        (ev, p7,  'Intense', 'Unbalanced',          3, FALSE, p10),
        (ev, p10, 'Intense', 'Well Balanced',       5, TRUE,  p10);
    -- Per-teammate ratings (1..10) feeding the anonymized profile averages.
    -- alex rates home teammates
    INSERT INTO event_feedback_ratings (feedback_id, rated_player_id, rating, no_show)
    SELECT f.id, r.pid, r.rt, FALSE
    FROM event_feedback f
    JOIN (VALUES (p2,8),(p5,9),(p6,7),(p9,8),(p11,7)) AS r(pid,rt) ON TRUE
    WHERE f.event_id = ev AND f.player_id = p1;
    -- ben rates
    INSERT INTO event_feedback_ratings (feedback_id, rated_player_id, rating, no_show)
    SELECT f.id, r.pid, r.rt, FALSE
    FROM event_feedback f
    JOIN (VALUES (p1,9),(p5,8),(p6,7),(p9,7),(p11,8)) AS r(pid,rt) ON TRUE
    WHERE f.event_id = ev AND f.player_id = p2;
    -- jack rates away teammates
    INSERT INTO event_feedback_ratings (feedback_id, rated_player_id, rating, no_show)
    SELECT f.id, r.pid, r.rt, FALSE
    FROM event_feedback f
    JOIN (VALUES (p3,6),(p4,5),(p7,8),(p8,7),(p12,8)) AS r(pid,rt) ON TRUE
    WHERE f.event_id = ev AND f.player_id = p10;
    -- george rates away teammates (hugo flagged no-show example)
    INSERT INTO event_feedback_ratings (feedback_id, rated_player_id, rating, no_show)
    SELECT f.id, r.pid, r.rt, r.ns
    FROM event_feedback f
    JOIN (VALUES (p10,9,FALSE),(p8,NULL,TRUE),(p12,7,FALSE),(p3,6,FALSE)) AS r(pid,rt,ns) ON TRUE
    WHERE f.event_id = ev AND f.player_id = p7;

    -- ========================================================
    -- Recurring SERIES A (Weekly) — gives parent ids + finished history
    --   root (finished) + child1 (finished) + child2 (future)
    -- ========================================================
    INSERT INTO events (created_by_player_id, region, location, datetime, status, pitch_price, language,
                        recurrence_type, recurrence_until, match_type, max_players, is_open, waitlist_enabled, result)
    VALUES (admin_id, 'Sofia', 'Weekly League', now() - interval '14 days', 'Finished', 90.00, 'EN',
            'Weekly', now() + interval '21 days', '6v6', 12, TRUE, FALSE, '4-3')
    RETURNING id INTO rootA;
    INSERT INTO event_teams (event_id, name, side) VALUES (rootA, 'Team A', 'home') RETURNING id INTO home;
    INSERT INTO event_teams (event_id, name, side) VALUES (rootA, 'Team B', 'away') RETURNING id INTO away;
    INSERT INTO event_players (event_id, player_id)
    VALUES (rootA,p1),(rootA,p2),(rootA,p5),(rootA,p6),(rootA,p9),
           (rootA,p3),(rootA,p7),(rootA,p8),(rootA,p10),(rootA,p12);
    INSERT INTO event_team_players (event_team_id, player_id)
    VALUES (home,p1),(home,p2),(home,p5),(home,p6),(home,p9),
           (away,p3),(away,p7),(away,p8),(away,p10),(away,p12);
    -- Goals: home 4 (alex, ben, evan, felix), away 3 (george x2, hugo) — matches result 4-3
    INSERT INTO match_events (event_id, event_team_id, kind, minute, primary_player_id, secondary_player_id) VALUES
        (rootA, home, 'Goal', 15, p1, p5),
        (rootA, away, 'Goal', 28, p7, p8),
        (rootA, home, 'Goal', 41, p5, p1),
        (rootA, away, 'Goal', 54, p8, p7),
        (rootA, home, 'Goal', 66, p6, p2),
        (rootA, away, 'Goal', 73, p7, p12),
        (rootA, home, 'Goal', 85, p2, p6);
    INSERT INTO match_events (event_id, event_team_id, kind, minute, primary_player_id) VALUES
        (rootA, away, 'Yellow Card', 50, p3);
    -- Feedback for the Weekly League opener
    INSERT INTO event_feedback (event_id, player_id, match_vibe, team_balance, match_rating, would_play_again, mvp_player_id) VALUES
        (rootA, p1, 'Intense', 'Well Balanced',     5, TRUE,  p1),
        (rootA, p5, 'Chill',   'Somewhat Balanced', 4, TRUE,  p1),
        (rootA, p7, 'Intense', 'Well Balanced',     4, TRUE,  p7),
        (rootA, p3, 'Chill',   'Somewhat Balanced', 3, FALSE, p7);
    INSERT INTO event_feedback_ratings (feedback_id, rated_player_id, rating, no_show)
    SELECT f.id, r.pid, r.rt, FALSE
    FROM event_feedback f
    JOIN (VALUES (p2,8),(p5,9),(p6,7),(p9,8)) AS r(pid,rt) ON TRUE
    WHERE f.event_id = rootA AND f.player_id = p1;
    INSERT INTO event_feedback_ratings (feedback_id, rated_player_id, rating, no_show)
    SELECT f.id, r.pid, r.rt, FALSE
    FROM event_feedback f
    JOIN (VALUES (p3,6),(p8,8),(p10,7),(p12,7)) AS r(pid,rt) ON TRUE
    WHERE f.event_id = rootA AND f.player_id = p7;

    -- Weekly child 1 (finished, 1 week later)
    INSERT INTO events (created_by_player_id, parent_event_id, region, location, datetime, status, pitch_price, language,
                        recurrence_type, recurrence_until, match_type, max_players, is_open, waitlist_enabled, result)
    VALUES (admin_id, rootA, 'Sofia', 'Weekly League', now() - interval '7 days', 'Finished', 90.00, 'EN',
            'Weekly', now() + interval '21 days', '6v6', 12, TRUE, FALSE, '3-6')
    RETURNING id INTO ev;
    INSERT INTO event_teams (event_id, name, side) VALUES (ev, 'Team A', 'home') RETURNING id INTO home;
    INSERT INTO event_teams (event_id, name, side) VALUES (ev, 'Team B', 'away') RETURNING id INTO away;
    INSERT INTO event_players (event_id, player_id)
    VALUES (ev,p1),(ev,p5),(ev,p6),(ev,p9),(ev,p11),
           (ev,p3),(ev,p7),(ev,p8),(ev,p10),(ev,p12);
    INSERT INTO event_team_players (event_team_id, player_id)
    VALUES (home,p1),(home,p5),(home,p6),(home,p9),(home,p11),
           (away,p3),(away,p7),(away,p8),(away,p10),(away,p12);
    -- Goals: home 3 (ivan, alex, felix), away 6 (george x2, jack, liam, chris, hugo) — matches result 3-6
    INSERT INTO match_events (event_id, event_team_id, kind, minute, primary_player_id, secondary_player_id) VALUES
        (ev, home, 'Goal', 12, p9, p1),
        (ev, away, 'Goal', 20, p7, p3),
        (ev, away, 'Goal', 31, p10, p7),
        (ev, home, 'Goal', 39, p1, p6),
        (ev, away, 'Goal', 48, p7, NULL),
        (ev, away, 'Goal', 57, p12, p10),
        (ev, home, 'Goal', 64, p6, p5),
        (ev, away, 'Goal', 72, p3, p8),
        (ev, away, 'Goal', 86, p8, p12);
    INSERT INTO match_events (event_id, event_team_id, kind, minute, primary_player_id) VALUES
        (ev, home, 'Red Card', 70, p1);
    -- Feedback for Weekly child 1
    INSERT INTO event_feedback (event_id, player_id, match_vibe, team_balance, match_rating, would_play_again, mvp_player_id) VALUES
        (ev, p9, 'Intense', 'Unbalanced',         3, TRUE,  p7),
        (ev, p7, 'Intense', 'Somewhat Balanced',  5, TRUE,  p7),
        (ev, p3, 'Chill',   'Well Balanced',       4, TRUE,  p7);
    INSERT INTO event_feedback_ratings (feedback_id, rated_player_id, rating, no_show)
    SELECT f.id, r.pid, r.rt, FALSE
    FROM event_feedback f
    JOIN (VALUES (p1,7),(p5,8),(p6,8),(p11,6)) AS r(pid,rt) ON TRUE
    WHERE f.event_id = ev AND f.player_id = p9;
    INSERT INTO event_feedback_ratings (feedback_id, rated_player_id, rating, no_show)
    SELECT f.id, r.pid, r.rt, FALSE
    FROM event_feedback f
    JOIN (VALUES (p3,8),(p8,9),(p10,8),(p12,7)) AS r(pid,rt) ON TRUE
    WHERE f.event_id = ev AND f.player_id = p7;

    -- Weekly child 2 (future, upcoming)
    INSERT INTO events (created_by_player_id, parent_event_id, region, location, datetime, status, pitch_price, language,
                        recurrence_type, recurrence_until, match_type, max_players, is_open, waitlist_enabled)
    VALUES (admin_id, rootA, 'Sofia', 'Weekly League', now() + interval '2 days', 'Will Be Played', 90.00, 'EN',
            'Weekly', now() + interval '21 days', '6v6', 12, TRUE, FALSE)
    RETURNING id INTO ev;
    INSERT INTO event_teams (event_id, name, side) VALUES (ev, 'Team A', 'home') RETURNING id INTO home;
    INSERT INTO event_teams (event_id, name, side) VALUES (ev, 'Team B', 'away') RETURNING id INTO away;
    INSERT INTO event_players (event_id, player_id) VALUES (ev,p1),(ev,p3),(ev,p5);
    INSERT INTO event_team_players (event_team_id, player_id) VALUES (home,p1),(home,p5),(away,p3);

    -- ========================================================
    -- Recurring SERIES B (Daily) — more parent ids + more history
    --   root (finished) + child1 (finished) + child2 (finished) + child3 (future)
    -- ========================================================
    INSERT INTO events (created_by_player_id, region, location, datetime, status, pitch_price, language,
                        recurrence_type, recurrence_until, match_type, max_players, is_open, waitlist_enabled, result)
    VALUES (admin_id, 'Varna', 'Daily Pickup', now() - interval '4 days', 'Finished', 50.00, 'BG',
            'Daily', now() + interval '3 days', '6v6', 12, TRUE, TRUE, '0-0')
    RETURNING id INTO rootB;
    INSERT INTO event_teams (event_id, name, side) VALUES (rootB, 'Team A', 'home') RETURNING id INTO home;
    INSERT INTO event_teams (event_id, name, side) VALUES (rootB, 'Team B', 'away') RETURNING id INTO away;
    INSERT INTO event_players (event_id, player_id)
    VALUES (rootB,p4),(rootB,p6),(rootB,p9),(rootB,p11),(rootB,p1),
           (rootB,p8),(rootB,p10),(rootB,p2),(rootB,p5),(rootB,p7);
    INSERT INTO event_team_players (event_team_id, player_id)
    VALUES (home,p4),(home,p6),(home,p9),(home,p11),(home,p1),
           (away,p8),(away,p10),(away,p2),(away,p5),(away,p7);
    -- 0-0 (goalless) kept intentionally to exercise a scoreless timeline — just a card
    INSERT INTO match_events (event_id, event_team_id, kind, minute, primary_player_id) VALUES
        (rootB, home, 'Yellow Card', 33, p6);
    -- Feedback for the goalless Daily root
    INSERT INTO event_feedback (event_id, player_id, match_vibe, team_balance, match_rating, would_play_again, mvp_player_id) VALUES
        (rootB, p4, 'Chill',      'Well Balanced',     3, TRUE,  p6),
        (rootB, p6, 'Unplayable', 'Somewhat Balanced', 2, FALSE, p4),
        (rootB, p8, 'Chill',      'Well Balanced',     3, TRUE,  p8);
    INSERT INTO event_feedback_ratings (feedback_id, rated_player_id, rating, no_show)
    SELECT f.id, r.pid, r.rt, FALSE
    FROM event_feedback f
    JOIN (VALUES (p6,7),(p9,6),(p11,6),(p1,7)) AS r(pid,rt) ON TRUE
    WHERE f.event_id = rootB AND f.player_id = p4;
    INSERT INTO event_feedback_ratings (feedback_id, rated_player_id, rating, no_show)
    SELECT f.id, r.pid, r.rt, FALSE
    FROM event_feedback f
    JOIN (VALUES (p10,6),(p2,7),(p5,7),(p7,8)) AS r(pid,rt) ON TRUE
    WHERE f.event_id = rootB AND f.player_id = p8;

    -- Daily child 1 (finished)
    INSERT INTO events (created_by_player_id, parent_event_id, region, location, datetime, status, pitch_price, language,
                        recurrence_type, recurrence_until, match_type, max_players, is_open, waitlist_enabled, result)
    VALUES (admin_id, rootB, 'Varna', 'Daily Pickup', now() - interval '3 days', 'Finished', 50.00, 'BG',
            'Daily', now() + interval '3 days', '6v6', 12, TRUE, TRUE, '4-4')
    RETURNING id INTO ev;
    INSERT INTO event_teams (event_id, name, side) VALUES (ev, 'Team A', 'home') RETURNING id INTO home;
    INSERT INTO event_teams (event_id, name, side) VALUES (ev, 'Team B', 'away') RETURNING id INTO away;
    INSERT INTO event_players (event_id, player_id)
    VALUES (ev,p4),(ev,p6),(ev,p11),(ev,p1),(ev,p5),
           (ev,p8),(ev,p10),(ev,p12),(ev,p7),(ev,p9);
    INSERT INTO event_team_players (event_team_id, player_id)
    VALUES (home,p4),(home,p6),(home,p11),(home,p1),(home,p5),
           (away,p8),(away,p10),(away,p12),(away,p7),(away,p9);
    -- Goals: home 4 (felix x2, alex, evan), away 4 (liam x2, jack, george) — matches result 4-4
    INSERT INTO match_events (event_id, event_team_id, kind, minute, primary_player_id, secondary_player_id) VALUES
        (ev, home, 'Goal', 11, p6, p4),
        (ev, away, 'Goal', 19, p12, p8),
        (ev, home, 'Goal', 27, p1, p6),
        (ev, away, 'Goal', 35, p10, p7),
        (ev, home, 'Goal', 51, p6, p11),
        (ev, away, 'Goal', 63, p12, p10),
        (ev, home, 'Goal', 74, p5, p1),
        (ev, away, 'Goal', 88, p7, NULL);
    INSERT INTO match_events (event_id, event_team_id, kind, minute, primary_player_id, secondary_player_id) VALUES
        (ev, home, 'Substitution', 60, p11, p4);
    -- Feedback for Daily child 1
    INSERT INTO event_feedback (event_id, player_id, match_vibe, team_balance, match_rating, would_play_again, mvp_player_id) VALUES
        (ev, p6,  'Intense', 'Well Balanced',     5, TRUE, p6),
        (ev, p1,  'Intense', 'Well Balanced',     4, TRUE, p6),
        (ev, p12, 'Intense', 'Well Balanced',     4, TRUE, p12);
    INSERT INTO event_feedback_ratings (feedback_id, rated_player_id, rating, no_show)
    SELECT f.id, r.pid, r.rt, FALSE
    FROM event_feedback f
    JOIN (VALUES (p4,8),(p11,7),(p1,8),(p5,7)) AS r(pid,rt) ON TRUE
    WHERE f.event_id = ev AND f.player_id = p6;
    INSERT INTO event_feedback_ratings (feedback_id, rated_player_id, rating, no_show)
    SELECT f.id, r.pid, r.rt, FALSE
    FROM event_feedback f
    JOIN (VALUES (p8,8),(p10,9),(p7,8),(p9,7)) AS r(pid,rt) ON TRUE
    WHERE f.event_id = ev AND f.player_id = p12;

    -- Daily child 2 (finished)
    INSERT INTO events (created_by_player_id, parent_event_id, region, location, datetime, status, pitch_price, language,
                        recurrence_type, recurrence_until, match_type, max_players, is_open, waitlist_enabled, result)
    VALUES (admin_id, rootB, 'Varna', 'Daily Pickup', now() - interval '2 days', 'Finished', 50.00, 'BG',
            'Daily', now() + interval '3 days', '6v6', 12, TRUE, TRUE, '3-1')
    RETURNING id INTO ev;
    INSERT INTO event_teams (event_id, name, side) VALUES (ev, 'Team A', 'home') RETURNING id INTO home;
    INSERT INTO event_teams (event_id, name, side) VALUES (ev, 'Team B', 'away') RETURNING id INTO away;
    INSERT INTO event_players (event_id, player_id)
    VALUES (ev,p4),(ev,p9),(ev,p1),(ev,p2),(ev,p11),
           (ev,p6),(ev,p8),(ev,p10),(ev,p7),(ev,p12);
    INSERT INTO event_team_players (event_team_id, player_id)
    VALUES (home,p4),(home,p9),(home,p1),(home,p2),(home,p11),
           (away,p6),(away,p8),(away,p10),(away,p7),(away,p12);
    -- Goals: home 3 (ivan, alex, ben), away 1 (hugo) — matches result 3-1
    INSERT INTO match_events (event_id, event_team_id, kind, minute, primary_player_id, secondary_player_id) VALUES
        (ev, home, 'Goal', 24, p9, p4),
        (ev, away, 'Goal', 42, p8, p6),
        (ev, home, 'Goal', 58, p1, p2),
        (ev, home, 'Goal', 79, p2, p1);
    INSERT INTO match_events (event_id, event_team_id, kind, minute, primary_player_id) VALUES
        (ev, away, 'Yellow Card', 50, p7);
    -- Feedback for Daily child 2
    INSERT INTO event_feedback (event_id, player_id, match_vibe, team_balance, match_rating, would_play_again, mvp_player_id) VALUES
        (ev, p9, 'Chill',   'Well Balanced',     4, TRUE,  p1),
        (ev, p1, 'Intense', 'Well Balanced',     5, TRUE,  p1),
        (ev, p6, 'Chill',   'Somewhat Balanced', 3, TRUE,  p8);
    INSERT INTO event_feedback_ratings (feedback_id, rated_player_id, rating, no_show)
    SELECT f.id, r.pid, r.rt, FALSE
    FROM event_feedback f
    JOIN (VALUES (p4,7),(p2,8),(p11,7),(p9,8)) AS r(pid,rt) ON TRUE
    WHERE f.event_id = ev AND f.player_id = p1;
    INSERT INTO event_feedback_ratings (feedback_id, rated_player_id, rating, no_show)
    SELECT f.id, r.pid, r.rt, FALSE
    FROM event_feedback f
    JOIN (VALUES (p8,8),(p10,7),(p7,6),(p12,7)) AS r(pid,rt) ON TRUE
    WHERE f.event_id = ev AND f.player_id = p6;

    -- Daily child 3 (future)
    INSERT INTO events (created_by_player_id, parent_event_id, region, location, datetime, status, pitch_price, language,
                        recurrence_type, recurrence_until, match_type, max_players, is_open, waitlist_enabled)
    VALUES (admin_id, rootB, 'Varna', 'Daily Pickup', now() + interval '1 day', 'Will Be Played', 50.00, 'BG',
            'Daily', now() + interval '3 days', '6v6', 12, TRUE, TRUE)
    RETURNING id INTO ev;
    INSERT INTO event_teams (event_id, name, side) VALUES (ev, 'Team A', 'home') RETURNING id INTO home;
    INSERT INTO event_teams (event_id, name, side) VALUES (ev, 'Team B', 'away') RETURNING id INTO away;
    INSERT INTO event_players (event_id, player_id) VALUES (ev,p4),(ev,p6);
    INSERT INTO event_team_players (event_team_id, player_id) VALUES (home,p4),(away,p6);

    RAISE NOTICE 'Seed complete. Players: % .. %  SeriesA root=%  SeriesB root=%', p1, p12, rootA, rootB;
END $$;

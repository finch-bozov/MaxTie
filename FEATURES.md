# MaxTie — Features & Mechanics

A football match organization app. Spring Boot 4 + PostgreSQL backend, Angular 22 frontend.

This document lists the features and mechanics currently implemented.

## Authentication & Authorization
- Registration (username, password, name + optional profile fields) → returns a JWT
- Login → JWT; token stored client-side and attached via an HTTP interceptor
- Stateless JWT security; protected routes behind an auth guard
- Roles: `PLAYER` / `ADMIN`
  - Admin-only actions: grant/revoke admin on other players, delete teams
  - Auto-logout and redirect to login on 401 / expired-token 403

## Players
- **Player list**
  - Searchable by name
  - Paginated (12 / 24 / 48 per page)
  - Cards show avatar and average rating
- **My Profile** (own profile)
  - View: name, username, age, region, preferred positions, roles
  - Shows average rating (anonymized) and rating count (how many times player was rated by others)
  - Edit mode: name, email, first/last name, age, region
    - Preferred positions via multi-select (GK / DEF / MID / FWD)
    - Photo via file upload (PNG/JPG, ≤ 2MB, drag-and-drop + preview)
  - **Football boots photo** — upload a current boots photo (one new photo per day)
  - **Boots photo archive** — history of boots pictures with the date/time each was set
  - **Appearance** — light / dark theme toggle (persisted)
  - **Statistics** — matches played, goals, assists, yellow/red cards, subbed in/out
    (aggregated over Finished matches)
- **Player profile (others)** — read-only (`/players/:id`)
  - Reachable by clicking a player name/card anywhere in the app
  - Shows average rating, preferred positions, boots photo + archive, and statistics
- **Admin**: grant / revoke admin role on a player

## Teams
- Team list (paginated), create, edit, delete (delete is admin-only)
- Team ownership (creator is recorded)
- Team logo via file upload (PNG/JPG, ≤ 2MB)
- **Team details**
  - Persistent membership (many-to-many players ↔ teams)
  - Owner/admin can add players (search autocomplete) and remove players
  - Multi-team conflict warning when adding a player already on other team(s):
    - Ignore & join both / Cancel / Join & leave others
  - Member cards link to player profiles and show ratings

## Events
- **Event list**
  - Filters: status, match type, date range, "Registered for" (composable)
  - Filters apply on the Filter button (not on every keystroke)
  - Paginated; vertical list layout; green tick on events you are registered for
  - Default view hides terminal events (shows upcoming/ongoing)
  - Player count includes guest (name-only) players
- **Create / edit event**
  - Fields: location, datetime, match type, max players, region, pitch price,
    language, recurrence, maps link, open-for-registration / waitlist flags
- **Event details**
  - Layout: Details | Registered Players, separator, flags, then a toggle
    between **Lineups** and **Match Events** screens
  - Icon tooltips; pitch price shown as `€` after the value
  - Maps link opens the pitch location in a new tab
  - **Registration**
    - Register / self-unregister
    - Conflict warning if already registered for another upcoming match:
      - Ignore & sign up / Cancel / Leave other & register here
    - Blocked once the match is Ongoing or Finished (not just the open flag)
    - Waitlist when the event is full (auto-promotion when a spot opens);
      capacity counts registered players **and** guests together
  - **Invitations** (creator/admin)
    - Invite individual players (search dialog) or invite a whole team at once
    - Invitee gets a notification; accept → registered or waitlisted, or decline
  - **Lineups screen** (Team assignment — creator/admin)
    - Edit teams: move registered players between Team A / Team B / unassigned
    - Add guest (non-app) players by name
    - Capacity enforced (players + guests ≤ max players)
    - Stable Team A / Team B ordering
  - **Match Events screen**
    - Score (manually set, or derived from logged goals; manual overrides derived)
    - Log goals (scorer + optional assist + minute), substitutions (in/out + minute),
      yellow cards, red cards — fewest-clicks dialogs
    - Timeline of logged events; individual events can be deleted
  - **Lifecycle / status**
    - Time-based transitions: Will Be Played → Ongoing (at start) →
      Finished (start + 1 hour), via a scheduler and lazy correction on read
    - Cancel (single occurrence or whole series)
    - Reinstate a cancelled event (only if still upcoming)
  - Registered-player and team-roster cards link to profiles and show ratings
- **Recurring events** — a scheduler auto-generates upcoming occurrences
- **Past occurrences** (recurring events) — a dialog lists past occurrences in the
  series as clickable cards, navigating to that occurrence's page

## Match Feedback
- Available to registered players, on Finished events only, and is editable
- Per submission:
  - Match Vibe (Chill / Intense / Unplayable)
  - Team Balance (Unbalanced / Somewhat Balanced / Well Balanced)
  - Overall match rating (1–5)
  - Would play again (yes/no)
  - MVP pick
- Per teammate: 1–10 rating + no-show flag (cannot rate yourself)
- Teammate ratings are aggregated into an **anonymized average rating** shown on
  player profiles
- **Feedback summary** (creator/admin only) — aggregate view: response count,
  average match rating, would-play-again %, match-vibe and team-balance
  distributions, MVP leaderboard, and per-player rating rollups
  (individual submissions are never exposed)

## Notifications
- In-app notification bell with an unread-count badge
- Feed (newest first); mark one or all as read
- Currently used for event invitations (type kept generic to grow later)

## File Uploads
- Image upload endpoint (multipart) → stored on disk, served statically (public read)
- PNG/JPG only, ≤ 2MB, validated on both client and server
- Reusable upload control (click or drag-and-drop, preview, remove), used for
  player photo, boots photo, and team logo

## Platform / Infrastructure
- Spring Boot 4 + PostgreSQL; Flyway migrations (V1–V8)
- Angular 22 standalone components; Angular Material UI
- Light / dark theme driven by design tokens (`<html data-theme>`), persisted in
  localStorage, defaulting to the OS preference
- Dev-server proxy for `/api` and `/uploads`
- **Docker one-command setup** — `docker compose up --build` runs Postgres, the backend,
  and the frontend (nginx, which proxies `/api` and `/uploads`); DB and uploads persist
  in named volumes; Postgres has a healthcheck the backend waits on
- Reusable components: player card, image upload, notification bell
- Proper exception → HTTP status mapping (400 / 403 / 404 / 409)

---

# Planned / Upcoming Features

> Not yet implemented. Grouped by area. Rough ordering within each group is
> not a commitment.

## Events — match day
- **Pitch view / lineup board** under the teams:
  - Suggested lineup auto-generated from players' preferred positions on team assignment
  - Freely editable by admin / event creator (drag players around the pitch)
  - Global toggle switching every player's picture between profile photo and
    football-boots photo at once

## Match statistics
- Per-event match timeline surfaced alongside the score (richer than the current
  flat list)
- Appearances/history breakdown on player profiles beyond the current totals

## Player profiles
- **MVP awards** — based on feedback MVP selections (most-selected player earns an
  award); open question: award per team as well as overall?
- **More granular player ratings** — replace/extend the single 1–10 with a 1-X:
  Dribbling, Passing, Shooting, Defending, Communication

## Teams
- **Team invites** — owner invites a player → pending → accept / decline → member
  (team ownership field already exists to support this)
- **Leave team** — a player can leave a team via a button

## Tournaments (new area)
- Team invitation/registration into a tournament
- Formats: Group Stage + Knockout / Knockout only / League
- Tournament statistics
- Archive of past tournaments
- Matches played tracking

## Global / UX
- UI overhaul
- Mobile support / responsive layout
- **My Events / dashboard** — landing page: upcoming matches, pending feedback,
  your teams at a glance
- **More notification types** — match full/confirmed, promoted off waitlist,
  feedback open, cancellations (feed infrastructure already exists)
- **Display name only** everywhere (currently username leaks); show username only for
  guest players

## Quality-of-life confirmation dialogs
- Remove player from team → Yes/No confirm
- Unregister from event → Yes/No confirm
- Cancel event: for non-recurring events show a simple Yes/No (not the
  occurrence/whole-series choice)
- Reinstate event → Yes/No confirm

## Backend hardening
- **Old photo cleanup** — delete the previous file from disk when a photo/logo/boots
  photo is replaced

---

## Known Gaps / Edges
- **Pitch/lineup board not built** — team assignment is list-based; there is no
  drag-around-the-pitch view or position auto-suggestion yet.
- **Team membership and event-team assignment are separate concepts** — a team's
  persistent roster is distinct from who is on Team A/B for a specific match.
- **Uploaded files are not cleaned up** — replacing a photo/logo/boots photo leaves
  the old file on disk.
- **Notifications cover invitations only** — other lifecycle events (waitlist
  promotion, cancellation, feedback open) do not yet push notifications.

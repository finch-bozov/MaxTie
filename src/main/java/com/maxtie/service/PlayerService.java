package com.maxtie.service;

import com.maxtie.dto.request.UpdateProfileRequest;
import com.maxtie.dto.response.BootsPhotoResponse;
import com.maxtie.dto.response.AchievementsResponse;
import com.maxtie.dto.response.PlayerAttributesResponse;
import com.maxtie.dto.response.PlayerResponse;
import com.maxtie.dto.response.PlayerStatsResponse;
import com.maxtie.entity.BootsPhoto;
import com.maxtie.entity.EventTeam;
import com.maxtie.entity.Player;
import com.maxtie.entity.PlayerAchievementUnlock;
import com.maxtie.enums.EventStatus;
import com.maxtie.enums.MatchEventKind;
import com.maxtie.enums.Achievement;
import com.maxtie.enums.PlayerAttribute;
import com.maxtie.enums.PlayerRole;
import com.maxtie.repository.BootsPhotoRepository;
import com.maxtie.repository.EventFeedbackRepository;
import com.maxtie.repository.EventRepository;
import com.maxtie.repository.EventTeamRepository;
import com.maxtie.repository.MatchEventRepository;
import com.maxtie.repository.PlayerAchievementUnlockRepository;
import com.maxtie.repository.PlayerRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PlayerService {

    private final PlayerRepository playerRepository;
    private final EventFeedbackRepository feedbackRepository;
    private final MatchEventRepository matchEventRepository;
    private final EventRepository eventRepository;
    private final EventTeamRepository eventTeamRepository;
    private final BootsPhotoRepository bootsPhotoRepository;
    private final PlayerAchievementUnlockRepository achievementUnlockRepository;

    public Page<PlayerResponse> list(Pageable pageable) {
        return mapBulk(playerRepository.findAll(pageable));
    }

    /**
     * Paginated player list with an optional case-insensitive search over display
     * name and username. A blank/absent query returns everyone.
     */
    public Page<PlayerResponse> search(String query, Pageable pageable) {
        if (query == null || query.isBlank()) {
            return list(pageable);
        }
        String q = query.trim();
        return mapBulk(playerRepository
            .findByNameContainingIgnoreCaseOrUsernameContainingIgnoreCase(q, q, pageable));
    }

    /**
     * Map a page of players to responses using a fixed, small number of grouped
     * queries for the aggregates (ratings, matches, goals, assists) instead of ~6
     * per player. This keeps the player list fast regardless of match volume.
     *
     * <p>Clean sheets and card/sub counts are left at 0 here: the list view does not
     * show them, and computing clean sheets per player is expensive. The full
     * {@link #toResponse} (used by the single-player profile) still returns them.
     */
    private Page<PlayerResponse> mapBulk(Page<Player> page) {
        Map<Long, double[]> rating = new java.util.HashMap<>();   // id -> [avg, count]
        for (Object[] r : feedbackRepository.ratingSummaryByPlayer())
            rating.put(((Number) r[0]).longValue(),
                new double[] { ((Number) r[1]).doubleValue(), ((Number) r[2]).longValue() });

        Map<Long, Long> matches = countMap(eventRepository.matchesPlayedByPlayer(EventStatus.FINISHED));
        Map<Long, Long> goals   = countMap(matchEventRepository.primaryCountsByPlayer(MatchEventKind.GOAL, EventStatus.FINISHED));
        Map<Long, Long> assists = countMap(matchEventRepository.secondaryCountsByPlayer(MatchEventKind.GOAL, EventStatus.FINISHED));

        return page.map(p -> {
            long id = p.getId();
            double[] rt = rating.get(id);
            Double avg = rt != null ? Math.round(rt[0] * 10.0) / 10.0 : null;
            long rtCount = rt != null ? (long) rt[1] : 0L;
            PlayerStatsResponse stats = new PlayerStatsResponse(
                matches.getOrDefault(id, 0L),
                goals.getOrDefault(id, 0L),
                assists.getOrDefault(id, 0L),
                0L, 0L, 0L, 0L, 0L);  // cleanSheets/cards/subs not shown in the list
            return new PlayerResponse(
                p.getId(), p.getUsername(), p.getName(), p.getEmail(),
                p.getFirstName(), p.getLastName(), p.getAge(),
                p.getPreferredPositions(), p.getRegion(),
                p.getPhoto(), p.getPhotoPosition(),
                p.getFootballBootsPhoto(), p.getFootballBootsPhotoPosition(), p.getRoles(),
                avg, rtCount, stats);
        });
    }

    private static Map<Long, Long> countMap(java.util.List<Object[]> rows) {
        Map<Long, Long> m = new java.util.HashMap<>();
        for (Object[] r : rows) m.put(((Number) r[0]).longValue(), ((Number) r[1]).longValue());
        return m;
    }

    public PlayerResponse get(Long id) {
        return toResponse(findOrThrow(id));
    }

    public PlayerResponse updateProfile(Player player, UpdateProfileRequest req) {
        if (req.name() != null)               player.setName(req.name());
        if (req.email() != null)              player.setEmail(req.email());
        if (req.firstName() != null)          player.setFirstName(req.firstName());
        if (req.lastName() != null)           player.setLastName(req.lastName());
        if (req.age() != null)                player.setAge(req.age());
        if (req.region() != null)             player.setRegion(req.region());
        if (req.preferredPositions() != null) player.setPreferredPositions(req.preferredPositions());
        if (req.photo() != null)              player.setPhoto(req.photo());
        if (req.photoPosition() != null)      player.setPhotoPosition(blankToNull(req.photoPosition()));
        return toResponse(playerRepository.save(player));
    }

    /**
     * Set the player's current football-boots photo and append it to the archive.
     * Enforces one boots photo per player per calendar day (UTC): a second set on
     * the same day is rejected with a 409 (via IllegalStateException).
     *
     * @param url a previously-uploaded image URL (JPG/PNG + size already validated
     *            by the upload endpoint)
     */
    public PlayerResponse setBootsPhoto(Player player, String url, String position) {
        if (url == null || url.isBlank())
            throw new IllegalArgumentException("Boots photo URL is required");

        OffsetDateTime startOfToday = LocalDate.now(ZoneOffset.UTC).atStartOfDay().atOffset(ZoneOffset.UTC);
        if (bootsPhotoRepository.existsByPlayer_IdAndSetAtGreaterThanEqual(player.getId(), startOfToday))
            throw new IllegalStateException("You can only set one boots photo per day. Try again tomorrow.");

        player.setFootballBootsPhoto(url);
        player.setFootballBootsPhotoPosition(blankToNull(position));
        playerRepository.save(player);

        BootsPhoto entry = new BootsPhoto();
        entry.setPlayer(player);
        entry.setUrl(url);
        bootsPhotoRepository.save(entry);

        return toResponse(player);
    }

    /** Reposition the current boots photo without counting against the one-per-day limit. */
    public PlayerResponse setBootsPhotoPosition(Player player, String position) {
        if (player.getFootballBootsPhoto() == null)
            throw new IllegalStateException("No boots photo to reposition");
        player.setFootballBootsPhotoPosition(blankToNull(position));
        playerRepository.save(player);
        return toResponse(player);
    }

    /** Normalize empty/blank to null so a cleared position resets to centered. */
    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }

    /** A player's boots-photo history, newest first. */
    public List<BootsPhotoResponse> listBootsArchive(Long playerId) {
        return bootsPhotoRepository.findByPlayer_IdOrderBySetAtDesc(playerId).stream()
            .map(b -> new BootsPhotoResponse(b.getId(), b.getUrl(), b.getSetAt()))
            .toList();
    }

    public void grantAdmin(Long targetId, Player requester) {
        if (!requester.getRoles().contains(PlayerRole.ADMIN))
            throw new AccessDeniedException("Only admins can grant roles");
        Player target = findOrThrow(targetId);
        target.getRoles().add(PlayerRole.ADMIN);
        playerRepository.save(target);
    }

    public void revokeAdmin(Long targetId, Player requester) {
        if (!requester.getRoles().contains(PlayerRole.ADMIN))
            throw new AccessDeniedException("Only admins can revoke roles");
        Player target = findOrThrow(targetId);
        target.getRoles().remove(PlayerRole.ADMIN);
        playerRepository.save(target);
    }

    public Player findOrThrow(Long id) {
        return playerRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Player not found: " + id));
    }

    public Player findByUsername(String username) {
        return playerRepository.findByUsername(username)
            .orElseThrow(() -> new EntityNotFoundException("Player not found: " + username));
    }

    /**
     * Detailed attributes: each is the average of all 1..20 ratings received. OVR (0..100)
     * is (sum of attribute values / number of attributes) * 5, i.e. (440/22)*5 at the
     * maximum with all 22 attributes. Attributes nobody has rated are left out of the average.
     */
    /**
     * Detailed attributes (each 1..20 average; unrated = 0 for OVR) and the position-aware OVR (0..100).
     *
     * <p>Unrated stats count as 0. Which stats feed the OVR depends on preferred positions:
     * <ul>
     *   <li>GK (has "GK"): Goalkeeping at full weight, every other stat (incl. Defending)
     *       weighted 0.5 — {@code (GK + 0.5*sumOthers) / (1 + 0.5*21) * 5}.</li>
     *   <li>Outfield defender (has "DEF", not GK): mean over all stats except Goalkeeping.</li>
     *   <li>Other outfield: mean over all stats except Goalkeeping and Defending.</li>
     * </ul>
     */
    @Transactional(readOnly = true)
    public PlayerAttributesResponse getAttributes(Long playerId) {
        Player player = findOrThrow(playerId);
        Map<PlayerAttribute, double[]> stats = new EnumMap<>(PlayerAttribute.class); // [avg, votes]
        for (Object[] row : feedbackRepository.attributeAveragesForPlayer(playerId)) {
            stats.put(PlayerAttribute.valueOf((String) row[0]),
                new double[] { ((Number) row[1]).doubleValue(), ((Number) row[2]).longValue() });
        }

        int overall = computeOverall(player, stats);
        Integer gkRating = hasPosition(player, "GK") ? computeGkRating(stats) : null;

        List<PlayerAttributesResponse.Group> groups = new ArrayList<>();
        for (PlayerAttribute.Category cat : PlayerAttribute.Category.values()) {
            List<PlayerAttributesResponse.Attribute> attrs = new ArrayList<>();
            for (PlayerAttribute a : PlayerAttribute.values()) {
                if (a.getCategory() != cat) continue;
                double[] v = stats.get(a);
                attrs.add(new PlayerAttributesResponse.Attribute(
                    a.name(), a.getLabel(),
                    v != null ? Math.round(v[0] * 10.0) / 10.0 : null,
                    v != null ? (long) v[1] : 0L));
            }
            groups.add(new PlayerAttributesResponse.Group(cat.getLabel(), attrs));
        }
        return new PlayerAttributesResponse(overall, gkRating, groups);
    }

    private static boolean hasPosition(Player p, String pos) {
        return p.getPreferredPositions() != null
            && java.util.Arrays.asList(p.getPreferredPositions()).contains(pos);
    }

    /** Position-aware outfield OVR (0..100). Unrated stats count as 0. Goalkeeping is
     *  always excluded here; Defending is included for defenders and goalkeepers. */
    private static int computeOverall(Player player, Map<PlayerAttribute, double[]> stats) {
        java.util.function.Function<PlayerAttribute, Double> val =
            a -> { double[] v = stats.get(a); return v != null ? v[0] : 0.0; };

        // Include Defending for defenders and keepers (keepers count as defenders).
        boolean includeDefending = hasPosition(player, "DEF") || hasPosition(player, "GK");
        double sum = 0;
        int count = 0;
        for (PlayerAttribute a : PlayerAttribute.values()) {
            if (a == PlayerAttribute.GOALKEEPING) continue;
            if (a == PlayerAttribute.DEFENDING && !includeDefending) continue;
            sum += val.apply(a);
            count++;
        }
        return count == 0 ? 0 : (int) Math.round(sum / count * 5);
    }

    /** Goalkeeping rating (0..100) = Goalkeeping average * 5; only meaningful for GKs. */
    private static int computeGkRating(Map<PlayerAttribute, double[]> stats) {
        double[] v = stats.get(PlayerAttribute.GOALKEEPING);
        return (int) Math.round((v != null ? v[0] : 0.0) * 5);
    }

    /** Raw attribute averages (1..20) keyed by attribute; absent = unrated. */
    @Transactional(readOnly = true)
    public Map<PlayerAttribute, Double> attributeValues(Long playerId) {
        Map<PlayerAttribute, Double> values = new EnumMap<>(PlayerAttribute.class);
        for (Object[] row : feedbackRepository.attributeAveragesForPlayer(playerId)) {
            values.put(PlayerAttribute.valueOf((String) row[0]), ((Number) row[1]).doubleValue());
        }
        return values;
    }

    /**
     * Achievements for a player. Attribute achievements come from attribute averages;
     * count achievements from career totals (goals, assists, clean sheets). Locked ones
     * are included so the UI can grey them out. Goalkeeping achievements are omitted
     * unless the player lists GK as a preferred position.
     *
     * <p>Side effect: the first time an achievement is earned, its unlock timestamp is
     * persisted. Unlocks are permanent (kept even if a value later dips).
     */
    @Transactional
    public AchievementsResponse getAchievements(Long playerId) {
        Player player = findOrThrow(playerId);
        Map<PlayerAttribute, Double> values = attributeValues(playerId);

        boolean isGk = hasPosition(player, "GK");

        // Career totals for count achievements.
        long goals   = matchEventRepository.countPrimaryByPlayerAndKind(playerId, MatchEventKind.GOAL, EventStatus.FINISHED);
        long assists = matchEventRepository.countSecondaryByPlayerAndKind(playerId, MatchEventKind.GOAL, EventStatus.FINISHED);
        long cleanSheets = cleanSheets(playerId);

        // Existing unlock timestamps.
        Map<Achievement, OffsetDateTime> unlocked = new EnumMap<>(Achievement.class);
        for (PlayerAchievementUnlock u : achievementUnlockRepository.findByPlayerId(playerId)) {
            unlocked.put(u.getAchievement(), u.getUnlockedAt());
        }

        List<AchievementsResponse.Achievement> out = new ArrayList<>();
        for (Achievement a : Achievement.values()) {
            if (a.isGoalkeeping() && !isGk) continue;

            boolean earned = a.isCount()
                ? a.earned(goals, assists, cleanSheets)
                : a.earned(values);

            OffsetDateTime at = unlocked.get(a);
            if (earned && at == null) {
                // First time earned: stamp and persist.
                PlayerAchievementUnlock u = new PlayerAchievementUnlock();
                u.setPlayerId(playerId);
                u.setAchievement(a);
                u.setUnlockedAt(OffsetDateTime.now());
                achievementUnlockRepository.save(u);
                at = u.getUnlockedAt();
            }

            out.add(new AchievementsResponse.Achievement(
                a.name(), a.getLabel(), a.getDescription(), earned, a.isGoalkeeping(),
                earned ? at : null));
        }
        return new AchievementsResponse(out);
    }

    public PlayerResponse toResponse(Player p) {
        Double avg = feedbackRepository.averageRatingForPlayer(p.getId());
        long count = feedbackRepository.ratingCountForPlayer(p.getId());
        Double rounded = avg != null ? Math.round(avg * 10.0) / 10.0 : null;
        return new PlayerResponse(
            p.getId(), p.getUsername(), p.getName(), p.getEmail(),
            p.getFirstName(), p.getLastName(), p.getAge(),
            p.getPreferredPositions(), p.getRegion(),
            p.getPhoto(), p.getPhotoPosition(),
            p.getFootballBootsPhoto(), p.getFootballBootsPhotoPosition(), p.getRoles(),
            rounded, count, buildStats(p.getId())
        );
    }

    /**
     * Lightweight player mapping for embedding in lists (event lineups, waitlists):
     * basic profile fields only, no career stats or rating aggregates. This avoids
     * the ~6 aggregate queries per player that {@link #toResponse} runs, which turn
     * a paged event list into thousands of queries. Callers that need stats/rating
     * (the player profile) use {@link #toResponse}.
     */
    public PlayerResponse toBasicResponse(Player p) {
        return new PlayerResponse(
            p.getId(), p.getUsername(), p.getName(), p.getEmail(),
            p.getFirstName(), p.getLastName(), p.getAge(),
            p.getPreferredPositions(), p.getRegion(),
            p.getPhoto(), p.getPhotoPosition(),
            p.getFootballBootsPhoto(), p.getFootballBootsPhotoPosition(), p.getRoles(),
            null, 0L, null
        );
    }

    /** Aggregate career stats over FINISHED matches only. */
    private PlayerStatsResponse buildStats(Long playerId) {
        long matchesPlayed = eventRepository.countByPlayers_IdAndStatus(playerId, EventStatus.FINISHED);
        long goals     = matchEventRepository.countPrimaryByPlayerAndKind(playerId, MatchEventKind.GOAL, EventStatus.FINISHED);
        long assists   = matchEventRepository.countSecondaryByPlayerAndKind(playerId, MatchEventKind.GOAL, EventStatus.FINISHED);
        long yellow    = matchEventRepository.countPrimaryByPlayerAndKind(playerId, MatchEventKind.YELLOW_CARD, EventStatus.FINISHED);
        long red       = matchEventRepository.countPrimaryByPlayerAndKind(playerId, MatchEventKind.RED_CARD, EventStatus.FINISHED);
        long subbedIn  = matchEventRepository.countPrimaryByPlayerAndKind(playerId, MatchEventKind.SUBSTITUTION, EventStatus.FINISHED);
        long subbedOut = matchEventRepository.countSecondaryByPlayerAndKind(playerId, MatchEventKind.SUBSTITUTION, EventStatus.FINISHED);
        return new PlayerStatsResponse(matchesPlayed, goals, assists, cleanSheets(playerId), yellow, red, subbedIn, subbedOut);
    }

    /**
     * Career clean sheets: finished events where a team the player was on conceded 0,
     * provided a score exists. Score = manual {@code result} if it parses as "X-Y",
     * otherwise goals derived from logged GOAL events. No result and no goals = not
     * counted. A 0:0 counts for both teams.
     */
    long cleanSheets(Long playerId) {
        long count = 0;
        for (Object[] row : eventTeamRepository.playerTeamsInEvents(playerId, EventStatus.FINISHED)) {
            Long eventId = ((Number) row[0]).longValue();
            Long teamId = ((Number) row[1]).longValue();
            String result = (String) row[2];

            // Goals-against for the player's team in this event.
            Long against = goalsAgainst(eventId, teamId, result);
            if (against != null && against == 0L) count++;
        }
        return count;
    }

    /**
     * Goals conceded by {@code teamId} in {@code eventId}, or null when no score input
     * exists (no manual result and no logged goals). Manual result takes precedence.
     */
    private Long goalsAgainst(Long eventId, Long teamId, String result) {
        // Per-team goals from the match-event log.
        Map<Long, Long> goalsByTeam = new java.util.HashMap<>();
        long loggedTotal = 0;
        for (Object[] g : matchEventRepository.goalsByTeamForEvent(eventId)) {
            long tid = ((Number) g[0]).longValue();
            long n = ((Number) g[1]).longValue();
            goalsByTeam.put(tid, n);
            loggedTotal += n;
        }

        // Manual result "X-Y" (home-away) takes precedence if it parses to two ints.
        int[] manual = parseResult(result);
        if (manual != null) {
            // Map the player's team to home/away by side ordering, mirroring derivedScore.
            List<EventTeam> ordered = orderedTeams(eventId);
            if (ordered.size() >= 2) {
                int idx = -1;
                for (int i = 0; i < ordered.size(); i++)
                    if (ordered.get(i).getId().equals(teamId)) { idx = i; break; }
                if (idx == 0 || idx == 1) {
                    // Goals-against = the other side's manual goals.
                    return (long) manual[idx == 0 ? 1 : 0];
                }
            }
            // Can't align the team to a side: fall through to logged goals.
        }

        if (loggedTotal == 0) return null; // no score input at all
        long own = goalsByTeam.getOrDefault(teamId, 0L);
        return loggedTotal - own; // goals by every other team
    }

    /** Teams of an event ordered home, away, then others (same rule as derivedScore). */
    private List<EventTeam> orderedTeams(Long eventId) {
        return eventTeamRepository.findByEventId(eventId).stream()
            .sorted(java.util.Comparator.comparingInt((EventTeam t) -> {
                String s = t.getSide();
                if (s == null) return 2;
                return switch (s.toLowerCase()) { case "home" -> 0; case "away" -> 1; default -> 2; };
            }).thenComparing(EventTeam::getId))
            .toList();
    }

    /** Parse a manual result like "2-1" / "2:1" into [home, away], or null if it doesn't. */
    private static int[] parseResult(String result) {
        if (result == null || result.isBlank()) return null;
        java.util.regex.Matcher m = java.util.regex.Pattern
            .compile("^\\s*(\\d+)\\s*[-:xX]\\s*(\\d+)\\s*$").matcher(result);
        if (!m.matches()) return null;
        return new int[] { Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)) };
    }
}

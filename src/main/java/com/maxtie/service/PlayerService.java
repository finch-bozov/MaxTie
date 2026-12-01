package com.maxtie.service;

import com.maxtie.dto.request.UpdateProfileRequest;
import com.maxtie.dto.response.BootsPhotoResponse;
import com.maxtie.dto.response.PlayerResponse;
import com.maxtie.dto.response.PlayerStatsResponse;
import com.maxtie.entity.BootsPhoto;
import com.maxtie.entity.Player;
import com.maxtie.enums.EventStatus;
import com.maxtie.enums.MatchEventKind;
import com.maxtie.enums.PlayerRole;
import com.maxtie.repository.BootsPhotoRepository;
import com.maxtie.repository.EventFeedbackRepository;
import com.maxtie.repository.EventRepository;
import com.maxtie.repository.MatchEventRepository;
import com.maxtie.repository.PlayerRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PlayerService {

    private final PlayerRepository playerRepository;
    private final EventFeedbackRepository feedbackRepository;
    private final MatchEventRepository matchEventRepository;
    private final EventRepository eventRepository;
    private final BootsPhotoRepository bootsPhotoRepository;

    public Page<PlayerResponse> list(Pageable pageable) {
        return playerRepository.findAll(pageable).map(this::toResponse);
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
        return playerRepository
            .findByNameContainingIgnoreCaseOrUsernameContainingIgnoreCase(q, q, pageable)
            .map(this::toResponse);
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
    public PlayerResponse setBootsPhoto(Player player, String url) {
        if (url == null || url.isBlank())
            throw new IllegalArgumentException("Boots photo URL is required");

        OffsetDateTime startOfToday = LocalDate.now(ZoneOffset.UTC).atStartOfDay().atOffset(ZoneOffset.UTC);
        if (bootsPhotoRepository.existsByPlayer_IdAndSetAtGreaterThanEqual(player.getId(), startOfToday))
            throw new IllegalStateException("You can only set one boots photo per day. Try again tomorrow.");

        player.setFootballBootsPhoto(url);
        playerRepository.save(player);

        BootsPhoto entry = new BootsPhoto();
        entry.setPlayer(player);
        entry.setUrl(url);
        bootsPhotoRepository.save(entry);

        return toResponse(player);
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

    public PlayerResponse toResponse(Player p) {
        Double avg = feedbackRepository.averageRatingForPlayer(p.getId());
        long count = feedbackRepository.ratingCountForPlayer(p.getId());
        Double rounded = avg != null ? Math.round(avg * 10.0) / 10.0 : null;
        return new PlayerResponse(
            p.getId(), p.getUsername(), p.getName(), p.getEmail(),
            p.getFirstName(), p.getLastName(), p.getAge(),
            p.getPreferredPositions(), p.getRegion(), p.getPhoto(), p.getFootballBootsPhoto(), p.getRoles(),
            rounded, count, buildStats(p.getId())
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
        return new PlayerStatsResponse(matchesPlayed, goals, assists, yellow, red, subbedIn, subbedOut);
    }
}

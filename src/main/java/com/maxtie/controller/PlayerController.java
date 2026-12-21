package com.maxtie.controller;

import com.maxtie.dto.request.PhotoPositionRequest;
import com.maxtie.dto.request.SetBootsPhotoRequest;
import com.maxtie.dto.request.UpdateProfileRequest;
import com.maxtie.dto.response.BootsPhotoResponse;
import com.maxtie.dto.response.AchievementsResponse;
import com.maxtie.dto.response.PlayerAttributesResponse;
import com.maxtie.dto.response.PlayerResponse;
import com.maxtie.entity.Player;
import com.maxtie.service.PlayerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/players")
@RequiredArgsConstructor
public class PlayerController {

    private final PlayerService playerService;

    @GetMapping
    public ResponseEntity<Page<PlayerResponse>> list(
        @RequestParam(required = false) String search,
        Pageable pageable
    ) {
        return ResponseEntity.ok(playerService.search(search, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PlayerResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(playerService.get(id));
    }

    @GetMapping("/{id}/attributes")
    public ResponseEntity<PlayerAttributesResponse> attributes(@PathVariable Long id) {
        return ResponseEntity.ok(playerService.getAttributes(id));
    }

    @GetMapping("/{id}/achievements")
    public ResponseEntity<AchievementsResponse> achievements(@PathVariable Long id) {
        return ResponseEntity.ok(playerService.getAchievements(id));
    }

    @GetMapping("/me")
    public ResponseEntity<PlayerResponse> me(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(playerService.toResponse(playerService.findByUsername(userDetails.getUsername())));
    }

    @PatchMapping("/me")
    public ResponseEntity<PlayerResponse> updateMe(
        @RequestBody UpdateProfileRequest req,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Player player = playerService.findByUsername(userDetails.getUsername());
        return ResponseEntity.ok(playerService.updateProfile(player, req));
    }

    /** Set the current football-boots photo (one per day); archives the entry. */
    @PostMapping("/me/boots")
    public ResponseEntity<PlayerResponse> setBootsPhoto(
        @Valid @RequestBody SetBootsPhotoRequest req,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Player player = playerService.findByUsername(userDetails.getUsername());
        return ResponseEntity.ok(playerService.setBootsPhoto(player, req.url(), req.position()));
    }

    /** Reposition the current boots photo (does not count as a new daily photo). */
    @PatchMapping("/me/boots/position")
    public ResponseEntity<PlayerResponse> setBootsPhotoPosition(
        @RequestBody PhotoPositionRequest req,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Player player = playerService.findByUsername(userDetails.getUsername());
        return ResponseEntity.ok(playerService.setBootsPhotoPosition(player, req.position()));
    }

    /** The current user's boots-photo archive (history), newest first. */
    @GetMapping("/me/boots")
    public ResponseEntity<List<BootsPhotoResponse>> myBootsArchive(@AuthenticationPrincipal UserDetails userDetails) {
        Player player = playerService.findByUsername(userDetails.getUsername());
        return ResponseEntity.ok(playerService.listBootsArchive(player.getId()));
    }

    /** Any player's boots-photo archive (history), newest first. Read-only. */
    @GetMapping("/{id}/boots")
    public ResponseEntity<List<BootsPhotoResponse>> bootsArchive(@PathVariable Long id) {
        return ResponseEntity.ok(playerService.listBootsArchive(id));
    }

    @PostMapping("/{id}/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> grantAdmin(@PathVariable Long id, @AuthenticationPrincipal UserDetails userDetails) {
        playerService.grantAdmin(id, playerService.findByUsername(userDetails.getUsername()));
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> revokeAdmin(@PathVariable Long id, @AuthenticationPrincipal UserDetails userDetails) {
        playerService.revokeAdmin(id, playerService.findByUsername(userDetails.getUsername()));
        return ResponseEntity.noContent().build();
    }
}

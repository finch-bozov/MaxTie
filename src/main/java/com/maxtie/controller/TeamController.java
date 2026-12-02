package com.maxtie.controller;

import com.maxtie.dto.response.TeamResponse;
import com.maxtie.service.PlayerService;
import com.maxtie.service.TeamService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/teams")
@RequiredArgsConstructor
public class TeamController {

    private final TeamService teamService;
    private final PlayerService playerService;

    @GetMapping
    public ResponseEntity<Page<TeamResponse>> list(Pageable pageable) {
        return ResponseEntity.ok(teamService.list(pageable));
    }

    /** Teams the authenticated user belongs to. */
    @GetMapping("/mine")
    public ResponseEntity<List<TeamResponse>> mine(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(teamService.teamsOfPlayer(
            playerService.findByUsername(userDetails.getUsername()).getId()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TeamResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(teamService.get(id));
    }

    /** Teams that a given player is a member of (for conflict detection). */
    @GetMapping("/by-player/{playerId}")
    public ResponseEntity<List<TeamResponse>> byPlayer(@PathVariable Long playerId) {
        return ResponseEntity.ok(teamService.teamsOfPlayer(playerId));
    }

    @PostMapping
    public ResponseEntity<TeamResponse> create(
        @RequestBody Map<String, String> body,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(teamService.create(
            body.get("name"), body.get("logo"), Boolean.parseBoolean(body.get("openForApplications")),
            playerService.findByUsername(userDetails.getUsername())
        ));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<TeamResponse> update(
        @PathVariable Long id,
        @RequestBody Map<String, String> body,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(teamService.update(
            id, body.get("name"), body.get("logo"),
            body.containsKey("openForApplications") ? Boolean.valueOf(body.get("openForApplications")) : null,
            playerService.findByUsername(userDetails.getUsername())
        ));
    }

    @PostMapping("/{id}/players/{playerId}")
    public ResponseEntity<TeamResponse> addPlayer(
        @PathVariable Long id,
        @PathVariable Long playerId,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(teamService.addPlayer(
            id, playerId, playerService.findByUsername(userDetails.getUsername())
        ));
    }

    @DeleteMapping("/{id}/players/{playerId}")
    public ResponseEntity<TeamResponse> removePlayer(
        @PathVariable Long id,
        @PathVariable Long playerId,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(teamService.removePlayer(
            id, playerId, playerService.findByUsername(userDetails.getUsername())
        ));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        teamService.delete(id);
        return ResponseEntity.noContent().build();
    }
}

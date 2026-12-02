package com.maxtie.controller;

import com.maxtie.service.PlayerService;
import com.maxtie.service.TeamJoinRequestService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class TeamJoinRequestController {

    private final TeamJoinRequestService requestService;
    private final PlayerService playerService;

    /** The current player asks to join a team that is open for applications. */
    @PostMapping("/teams/{teamId}/join-requests")
    public ResponseEntity<Void> request(@PathVariable Long teamId, @AuthenticationPrincipal UserDetails u) {
        requestService.request(teamId, playerService.findByUsername(u.getUsername()));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/team-join-requests/{id}/accept")
    public ResponseEntity<Void> accept(@PathVariable Long id, @AuthenticationPrincipal UserDetails u) {
        requestService.accept(id, playerService.findByUsername(u.getUsername()));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/team-join-requests/{id}/decline")
    public ResponseEntity<Void> decline(@PathVariable Long id, @AuthenticationPrincipal UserDetails u) {
        requestService.decline(id, playerService.findByUsername(u.getUsername()));
        return ResponseEntity.noContent().build();
    }
}

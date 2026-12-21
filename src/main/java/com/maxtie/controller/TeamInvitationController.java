package com.maxtie.controller;

import com.maxtie.dto.request.AcceptTeamInvitationRequest;
import com.maxtie.dto.request.InvitePlayersRequest;
import com.maxtie.service.PlayerService;
import com.maxtie.service.TeamInvitationService;
import com.maxtie.service.TeamInvitationService.AcceptResult;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class TeamInvitationController {

    private final TeamInvitationService invitationService;
    private final PlayerService playerService;

    /** Invite players to a team (team owner/admin). */
    @PostMapping("/teams/{teamId}/invitations")
    public ResponseEntity<Map<String, Integer>> invite(
        @PathVariable Long teamId,
        @Valid @RequestBody InvitePlayersRequest req,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        int invited = invitationService.invitePlayers(
            teamId, req.playerIds(), playerService.findByUsername(userDetails.getUsername()));
        return ResponseEntity.ok(Map.of("invited", invited));
    }

    /** Accept. Body is optional; {@code leaveOtherTeams} is the invitee's choice when they are on other teams. */
    @PostMapping("/team-invitations/{id}/accept")
    public ResponseEntity<AcceptResult> accept(
        @PathVariable Long id,
        @RequestBody(required = false) AcceptTeamInvitationRequest body,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(invitationService.accept(
            id, body != null ? body.leaveOtherTeams() : null,
            playerService.findByUsername(userDetails.getUsername())));
    }

    @PostMapping("/team-invitations/{id}/decline")
    public ResponseEntity<Void> decline(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        invitationService.decline(id, playerService.findByUsername(userDetails.getUsername()));
        return ResponseEntity.noContent().build();
    }
}

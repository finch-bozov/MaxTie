package com.maxtie.controller;

import com.maxtie.service.EventService.EnrollResult;
import com.maxtie.service.InvitationService;
import com.maxtie.service.PlayerService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/invitations")
@RequiredArgsConstructor
public class InvitationController {

    private final InvitationService invitationService;
    private final PlayerService playerService;

    /**
     * Accept an invitation. Responds with the enrollment outcome so the UI can
     * tell the user whether they were registered or placed on the waitlist.
     */
    @PostMapping("/{id}/accept")
    public ResponseEntity<Map<String, String>> accept(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        EnrollResult result = invitationService.accept(
            id, playerService.findByUsername(userDetails.getUsername()));
        return ResponseEntity.ok(Map.of("result", result.name()));
    }

    @PostMapping("/{id}/decline")
    public ResponseEntity<Void> decline(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        invitationService.decline(id, playerService.findByUsername(userDetails.getUsername()));
        return ResponseEntity.noContent().build();
    }
}

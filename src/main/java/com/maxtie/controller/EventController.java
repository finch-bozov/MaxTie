package com.maxtie.controller;

import com.maxtie.dto.request.EventRequest;
import com.maxtie.dto.request.FeedbackRequest;
import com.maxtie.dto.request.SetTeamsRequest;
import com.maxtie.dto.response.EventResponse;
import com.maxtie.dto.response.FeedbackResponse;
import com.maxtie.entity.Player;
import com.maxtie.enums.EventStatus;
import com.maxtie.enums.MatchType;
import com.maxtie.service.EventService;
import com.maxtie.service.FeedbackService;
import com.maxtie.service.InvitationService;
import com.maxtie.service.PlayerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;
    private final PlayerService playerService;
    private final FeedbackService feedbackService;
    private final InvitationService invitationService;
    private final com.maxtie.service.MatchEventService matchEventService;

    @GetMapping
    public ResponseEntity<Page<EventResponse>> list(
        @RequestParam(required = false) EventStatus status,
        @RequestParam(required = false) MatchType matchType,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime dateFrom,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime dateTo,
        @RequestParam(defaultValue = "false") boolean registeredFor,
        @RequestParam(defaultValue = "false") boolean anyStatus,
        @AuthenticationPrincipal UserDetails userDetails,
        Pageable pageable
    ) {
        Player player = registeredFor
            ? playerService.findByUsername(userDetails.getUsername())
            : null;
        return ResponseEntity.ok(
            eventService.listFiltered(status, anyStatus, matchType, dateFrom, dateTo, registeredFor, player, pageable)
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<EventResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(eventService.get(id));
    }

    /** Past occurrences of this event's recurrence series, newest first. Any player. */
    @GetMapping("/{id}/history")
    public ResponseEntity<Page<EventResponse>> history(
        @PathVariable Long id,
        Pageable pageable
    ) {
        return ResponseEntity.ok(eventService.listSeriesHistory(id, pageable));
    }

    @GetMapping("/mine")
    public ResponseEntity<java.util.List<EventResponse>> mine(
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(
            eventService.listForPlayer(playerService.findByUsername(userDetails.getUsername()))
        );
    }

    /** Finished events the user attended but has not submitted feedback for. */
    @GetMapping("/pending-feedback")
    public ResponseEntity<java.util.List<EventResponse>> pendingFeedback(
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(
            feedbackService.pendingForPlayer(playerService.findByUsername(userDetails.getUsername()))
        );
    }

    @PostMapping
    public ResponseEntity<EventResponse> create(
        @Valid @RequestBody EventRequest req,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(eventService.create(req, playerService.findByUsername(userDetails.getUsername())));
    }

    @PutMapping("/{id}")
    public ResponseEntity<EventResponse> update(
        @PathVariable Long id,
        @Valid @RequestBody EventRequest req,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(eventService.update(id, req, playerService.findByUsername(userDetails.getUsername())));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<Void> cancel(
        @PathVariable Long id,
        @RequestParam(defaultValue = "false") boolean wholeSeries,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        eventService.cancel(id, wholeSeries, playerService.findByUsername(userDetails.getUsername()));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/reinstate")
    public ResponseEntity<EventResponse> reinstate(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(
            eventService.reinstate(id, playerService.findByUsername(userDetails.getUsername()))
        );
    }

    @PutMapping("/{id}/teams")
    public ResponseEntity<EventResponse> setTeams(
        @PathVariable Long id,
        @RequestBody SetTeamsRequest req,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(
            eventService.setTeams(id, req, playerService.findByUsername(userDetails.getUsername()))
        );
    }

    @PostMapping("/{id}/feedback")
    public ResponseEntity<FeedbackResponse> submitFeedback(
        @PathVariable Long id,
        @Valid @RequestBody FeedbackRequest req,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(
            feedbackService.submit(id, req, playerService.findByUsername(userDetails.getUsername()))
        );
    }

    @GetMapping("/{id}/feedback/me")
    public ResponseEntity<FeedbackResponse> myFeedback(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        FeedbackResponse fb = feedbackService.myFeedback(id, playerService.findByUsername(userDetails.getUsername()));
        return fb != null ? ResponseEntity.ok(fb) : ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/feedback/aggregate")
    public ResponseEntity<com.maxtie.dto.response.FeedbackAggregateResponse> feedbackAggregate(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(
            feedbackService.aggregate(id, playerService.findByUsername(userDetails.getUsername()))
        );
    }

    @PostMapping("/{id}/register")
    public ResponseEntity<Void> register(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        eventService.register(id, playerService.findByUsername(userDetails.getUsername()));
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}/register")
    public ResponseEntity<Void> unregister(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        eventService.unregister(id, playerService.findByUsername(userDetails.getUsername()));
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}/players/{playerId}")
    public ResponseEntity<Void> removePlayer(
        @PathVariable Long id,
        @PathVariable Long playerId,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        eventService.removePlayer(id, playerId, playerService.findByUsername(userDetails.getUsername()));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/waitlist/{playerId}/promote")
    public ResponseEntity<EventResponse> promoteWaitlist(
        @PathVariable Long id,
        @PathVariable Long playerId,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(
            eventService.promoteWaitlistPlayer(id, playerId, playerService.findByUsername(userDetails.getUsername()))
        );
    }

    @PostMapping("/{id}/invitations")
    public ResponseEntity<java.util.Map<String, Integer>> invitePlayers(
        @PathVariable Long id,
        @Valid @RequestBody com.maxtie.dto.request.InvitePlayersRequest req,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        int invited = invitationService.invitePlayers(
            id, req.playerIds(), playerService.findByUsername(userDetails.getUsername()));
        return ResponseEntity.ok(java.util.Map.of("invited", invited));
    }

    @PostMapping("/{id}/invitations/team/{teamId}")
    public ResponseEntity<java.util.Map<String, Integer>> inviteTeam(
        @PathVariable Long id,
        @PathVariable Long teamId,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        int invited = invitationService.inviteTeam(
            id, teamId, playerService.findByUsername(userDetails.getUsername()));
        return ResponseEntity.ok(java.util.Map.of("invited", invited));
    }

    @GetMapping("/{id}/match-events")
    public ResponseEntity<com.maxtie.dto.response.MatchTimelineResponse> matchTimeline(@PathVariable Long id) {
        return ResponseEntity.ok(matchEventService.timeline(id));
    }

    @PutMapping("/{id}/result")
    public ResponseEntity<EventResponse> setResult(
        @PathVariable Long id,
        @RequestBody java.util.Map<String, String> body,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(
            eventService.setResult(id, body.get("result"), playerService.findByUsername(userDetails.getUsername()))
        );
    }

    @PostMapping("/{id}/match-events")
    public ResponseEntity<com.maxtie.dto.response.MatchEventResponse> logMatchEvent(
        @PathVariable Long id,
        @Valid @RequestBody com.maxtie.dto.request.MatchEventRequest req,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(
            matchEventService.log(id, req, playerService.findByUsername(userDetails.getUsername()))
        );
    }

    @DeleteMapping("/{id}/match-events/{matchEventId}")
    public ResponseEntity<Void> deleteMatchEvent(
        @PathVariable Long id,
        @PathVariable Long matchEventId,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        matchEventService.delete(matchEventId, playerService.findByUsername(userDetails.getUsername()));
        return ResponseEntity.noContent().build();
    }
}

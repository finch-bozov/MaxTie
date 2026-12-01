package com.maxtie.controller;

import com.maxtie.dto.response.NotificationResponse;
import com.maxtie.service.NotificationService;
import com.maxtie.service.PlayerService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final PlayerService playerService;

    /** The current user's notification feed (newest first). Fetched on bell open. */
    @GetMapping
    public ResponseEntity<Page<NotificationResponse>> list(
        @AuthenticationPrincipal UserDetails userDetails,
        Pageable pageable
    ) {
        return ResponseEntity.ok(
            notificationService.list(playerService.findByUsername(userDetails.getUsername()), pageable));
    }

    /** Unread count for the bell badge (fetched once on page load). */
    @GetMapping("/unread-count")
    public ResponseEntity<Map<String, Long>> unreadCount(@AuthenticationPrincipal UserDetails userDetails) {
        long count = notificationService.unreadCount(playerService.findByUsername(userDetails.getUsername()));
        return ResponseEntity.ok(Map.of("count", count));
    }

    @PostMapping("/{id}/read")
    public ResponseEntity<Void> markRead(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        notificationService.markRead(id, playerService.findByUsername(userDetails.getUsername()));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/read-all")
    public ResponseEntity<Void> markAllRead(@AuthenticationPrincipal UserDetails userDetails) {
        notificationService.markAllRead(playerService.findByUsername(userDetails.getUsername()));
        return ResponseEntity.noContent().build();
    }
}

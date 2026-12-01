package com.maxtie.repository;

import com.maxtie.entity.EventInvitation;
import com.maxtie.enums.InvitationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EventInvitationRepository extends JpaRepository<EventInvitation, Long> {

    Optional<EventInvitation> findByEventIdAndInvitedPlayerId(Long eventId, Long invitedPlayerId);

    boolean existsByEventIdAndInvitedPlayerId(Long eventId, Long invitedPlayerId);

    boolean existsByEventIdAndInvitedPlayerIdAndStatus(Long eventId, Long invitedPlayerId, InvitationStatus status);
}

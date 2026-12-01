package com.maxtie.repository;

import com.maxtie.entity.EventWaitlist;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EventWaitlistRepository extends JpaRepository<EventWaitlist, Long> {
    boolean existsByEventIdAndPlayerId(Long eventId, Long playerId);
    Optional<EventWaitlist> findByEventIdAndPlayerId(Long eventId, Long playerId);
    long countByEventId(Long eventId);
    List<EventWaitlist> findByEventIdOrderByJoinedAtAsc(Long eventId);
}

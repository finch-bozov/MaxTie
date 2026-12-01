package com.maxtie.scheduler;

import com.maxtie.entity.Event;
import com.maxtie.enums.EventStatus;
import com.maxtie.enums.RecurrenceType;
import com.maxtie.repository.EventRepository;
import com.maxtie.service.EventService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class RecurrenceScheduler {

    private final EventRepository eventRepository;
    private final EventService eventService;

    /**
     * Every 5 minutes, move events through their time-based lifecycle:
     * Will Be Played -> Ongoing (at start) -> Finished (start + match duration).
     * When an occurrence finishes, EventService tops up its series' rolling window.
     */
    @Scheduled(fixedRate = 5 * 60 * 1000)
    public void updateEventStatuses() {
        int changed = eventService.transitionDueEvents();
        if (changed > 0) log.info("Transitioned {} event(s) to their current time-based status", changed);
    }

    /**
     * Runs daily at midnight as a safety net: ensure every active recurring series
     * still has its full rolling window of upcoming occurrences materialised. The
     * window is normally maintained eagerly on create and when an occurrence
     * finishes; this guards against missed transitions (e.g. downtime).
     */
    @Scheduled(cron = "0 0 0 * * *")
    @Transactional
    public void generateUpcomingOccurrences() {
        OffsetDateTime now = OffsetDateTime.now();

        List<Event> recurringEvents = eventRepository
            .findByRecurrenceTypeNotAndRecurrenceUntilAfterAndStatusNot(
                RecurrenceType.NONE, now, EventStatus.CANCELLED
            );

        for (Event event : recurringEvents) {
            eventService.ensureSeriesWindow(event);
        }
    }
}

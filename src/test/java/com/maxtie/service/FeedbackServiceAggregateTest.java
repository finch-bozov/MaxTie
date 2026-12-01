package com.maxtie.service;

import com.maxtie.dto.response.FeedbackAggregateResponse;
import com.maxtie.entity.Event;
import com.maxtie.entity.EventFeedback;
import com.maxtie.entity.EventFeedbackRating;
import com.maxtie.entity.Player;
import com.maxtie.enums.MatchVibe;
import com.maxtie.enums.TeamBalance;
import com.maxtie.repository.EventFeedbackRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Unit tests for {@link FeedbackService#aggregate}. Pure Mockito — no Spring/DB. */
class FeedbackServiceAggregateTest {

    private EventFeedbackRepository feedbackRepository;
    private EventService eventService;
    private FeedbackService service;

    private Event event;
    private Player creator;

    @BeforeEach
    void setUp() {
        feedbackRepository = mock(EventFeedbackRepository.class);
        eventService = mock(EventService.class);
        service = new FeedbackService(feedbackRepository, eventService);

        creator = player(1L, "creator");
        event = new Event();
        event.setId(10L);
        event.setPlayers(new HashSet<>(Set.of(player(2L, "alice"), player(3L, "bob"), player(4L, "cara"))));
        when(eventService.findOrThrow(10L)).thenReturn(event);
        when(eventService.canManage(event, creator)).thenReturn(true);
    }

    private Player player(long id, String name) {
        Player p = new Player();
        p.setId(id);
        p.setName(name);
        return p;
    }

    private EventFeedback feedback(Player author, MatchVibe vibe, TeamBalance balance,
                                   short matchRating, boolean playAgain, Player mvp) {
        EventFeedback fb = new EventFeedback();
        fb.setEvent(event);
        fb.setPlayer(author);
        fb.setMatchVibe(vibe);
        fb.setTeamBalance(balance);
        fb.setMatchRating(matchRating);
        fb.setWouldPlayAgain(playAgain);
        fb.setMvp(mvp);
        fb.setRatings(new HashSet<>());
        return fb;
    }

    private void addRating(EventFeedback fb, Player rated, Short rating, boolean noShow) {
        EventFeedbackRating r = new EventFeedbackRating();
        r.setFeedback(fb);
        r.setRatedPlayer(rated);
        r.setRating(noShow ? null : rating);
        r.setNoShow(noShow);
        fb.getRatings().add(r);
    }

    @Test
    void rejectsNonManager() {
        Player stranger = player(9L, "stranger");
        when(eventService.canManage(event, stranger)).thenReturn(false);
        assertThatThrownBy(() -> service.aggregate(10L, stranger))
            .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
    }

    @Test
    void emptyFeedbackProducesZeroedSummary() {
        when(feedbackRepository.findByEvent_Id(10L)).thenReturn(List.of());

        FeedbackAggregateResponse agg = service.aggregate(10L, creator);

        assertThat(agg.registeredPlayers()).isEqualTo(3);
        assertThat(agg.responseCount()).isZero();
        assertThat(agg.averageMatchRating()).isNull();
        assertThat(agg.wouldPlayAgainPct()).isNull();
        assertThat(agg.mvpLeaderboard()).isEmpty();
        assertThat(agg.playerRatings()).isEmpty();
        // Distributions are present but all zero.
        assertThat(agg.matchVibeCounts()).containsEntry("Chill", 0L);
    }

    @Test
    void aggregatesRatingsVibesBalancesMvpAndPlayerRatings() {
        Player alice = player(2L, "alice");
        Player bob = player(3L, "bob");

        EventFeedback f1 = feedback(alice, MatchVibe.INTENSE, TeamBalance.WELL_BALANCED, (short) 4, true, bob);
        addRating(f1, bob, (short) 8, false);
        addRating(f1, player(4L, "cara"), null, true); // no-show

        EventFeedback f2 = feedback(bob, MatchVibe.INTENSE, TeamBalance.UNBALANCED, (short) 5, true, bob);
        addRating(f2, alice, (short) 6, false);

        EventFeedback f3 = feedback(player(4L, "cara"), MatchVibe.CHILL, TeamBalance.WELL_BALANCED, (short) 2, false, alice);

        when(feedbackRepository.findByEvent_Id(10L)).thenReturn(List.of(f1, f2, f3));

        FeedbackAggregateResponse agg = service.aggregate(10L, creator);

        assertThat(agg.responseCount()).isEqualTo(3);
        // (4 + 5 + 2) / 3 = 3.666... -> 3.7
        assertThat(agg.averageMatchRating()).isEqualTo(3.7);
        // 2 of 3 would play again -> 66.7%
        assertThat(agg.wouldPlayAgainPct()).isEqualTo(66.7);

        assertThat(agg.matchVibeCounts()).containsEntry("Intense", 2L).containsEntry("Chill", 1L);
        assertThat(agg.teamBalanceCounts())
            .containsEntry("Well Balanced", 2L).containsEntry("Unbalanced", 1L);

        // bob got 2 MVP votes, alice 1 -> bob first.
        assertThat(agg.mvpLeaderboard()).hasSize(2);
        assertThat(agg.mvpLeaderboard().get(0).playerName()).isEqualTo("bob");
        assertThat(agg.mvpLeaderboard().get(0).votes()).isEqualTo(2);

        // Player ratings: bob avg 8.0 (1 rating), alice avg 6.0 (1), cara no numeric + 1 no-show.
        var bobSummary = agg.playerRatings().stream().filter(p -> p.playerId().equals(3L)).findFirst().orElseThrow();
        assertThat(bobSummary.averageRating()).isEqualTo(8.0);
        assertThat(bobSummary.ratingCount()).isEqualTo(1);

        var caraSummary = agg.playerRatings().stream().filter(p -> p.playerId().equals(4L)).findFirst().orElseThrow();
        assertThat(caraSummary.averageRating()).isNull();
        assertThat(caraSummary.noShowCount()).isEqualTo(1);
        assertThat(caraSummary.ratingCount()).isZero();
    }
}

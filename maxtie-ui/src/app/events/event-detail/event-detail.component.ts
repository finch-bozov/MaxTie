import { Component, OnInit, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatChipsModule } from '@angular/material/chips';
import { MatDividerModule } from '@angular/material/divider';
import { MatDialogModule, MatDialog } from '@angular/material/dialog';
import { MatListModule } from '@angular/material/list';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatTooltipModule } from '@angular/material/tooltip';
import { NgFor, NgIf, DatePipe, TitleCasePipe, AsyncPipe, DecimalPipe } from '@angular/common';
import { BehaviorSubject, Observable, switchMap, forkJoin, of, filter } from 'rxjs';
import { EventService } from '../../core/services/event.service';
import { PlayerService } from '../../core/services/player.service';
import { NavigationService } from '../../core/services/navigation.service';
import { Event, Player, Feedback, EventTeam, MatchTimeline, MatchEvent, MatchEventKind } from '../../core/models/models';
import { CancelDialogComponent } from './cancel-dialog.component';
import { ConflictDialogComponent, ConflictDialogResult } from './conflict-dialog.component';
import { EditTeamsDialogComponent, SetTeamsPayload } from './edit-teams-dialog.component';
import { FeedbackDialogComponent } from './feedback-dialog.component';
import { WaitlistDialogComponent } from './waitlist-dialog.component';
import { InvitePlayersDialogComponent } from './invite-players-dialog.component';
import { FeedbackSummaryDialogComponent } from './feedback-summary-dialog.component';
import { LogMatchEventDialogComponent } from './log-match-event-dialog.component';
import { SeriesHistoryDialogComponent } from './series-history-dialog.component';
import { PlayerCardComponent } from '../../core/components/player-card/player-card.component';

@Component({
  selector: 'app-event-detail',
  standalone: true,
  imports: [MatCardModule, MatButtonModule, MatIconModule, MatChipsModule, MatDividerModule,
    MatDialogModule, MatListModule, MatButtonToggleModule, MatTooltipModule, NgFor, NgIf, DatePipe, TitleCasePipe, AsyncPipe, DecimalPipe, RouterLink, PlayerCardComponent],
  templateUrl: './event-detail.component.html',
  styleUrls: ['./event-detail.component.scss']
})
export class EventDetailComponent implements OnInit {
  event$!: Observable<Event>;
  /** Signal so the edit/manage buttons re-render when the user loads, regardless of change-detection timing. */
  me = signal<Player | undefined>(undefined);
  myFeedback: Feedback | null = null;
  timeline: MatchTimeline | null = null;

  /** Which sub-screen of the detail page is shown. */
  activeTab: 'lineups' | 'events' = 'lineups';

  private eventId!: number;
  private reload$ = new BehaviorSubject<void>(undefined);

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private eventService: EventService,
    private playerService: PlayerService,
    private dialog: MatDialog,
    public nav: NavigationService
  ) {}

  ngOnInit() {
    this.event$ = this.reload$.pipe(
      filter(() => Number.isFinite(this.eventId) && this.eventId > 0),
      switchMap(() => this.eventService.get(this.eventId))
    );

    this.playerService.me().subscribe(p => this.me.set(p));

    // React to the route id so navigating between occurrences (same component
    // instance, so ngOnInit does not re-run) reloads everything for the new id.
    this.route.paramMap.subscribe(params => {
      const id = Number(params.get('id'));
      if (!Number.isFinite(id) || id <= 0) return;
      this.eventId = id;
      this.myFeedback = null;
      this.timeline = null;
      this.activeTab = 'lineups';
      this.reload$.next();
      this.loadMyFeedback();
      this.loadTimeline();
    });
  }

  private loadTimeline() {
    if (!Number.isFinite(this.eventId) || this.eventId <= 0) return;
    this.eventService.matchTimeline(this.eventId).subscribe({
      // Assign a fresh reference so the view under the async pipe re-renders.
      next: t => this.timeline = { ...t, events: [...t.events] },
      error: () => this.timeline = null,
    });
  }

  private loadMyFeedback() {
    if (!Number.isFinite(this.eventId) || this.eventId <= 0) return;
    // 204 (no feedback yet) comes back as an empty body -> treat as null.
    this.eventService.myFeedback(this.eventId).subscribe({
      next: fb => this.myFeedback = fb ?? null,
      error: () => this.myFeedback = null,
    });
  }

  /** True if the current user is a registered participant of the event. */
  attended(event: Event): boolean {
    const me = this.me();
    return !!me && event.players.some(p => p.id === me.id);
  }

  /** Admin or the event's creator may edit/cancel/manage the event. */
  canEdit(event: Event): boolean {
    const me = this.me();
    if (!me) return false;
    const isAdmin = me.roles.includes('ADMIN');
    const isCreator = event.createdById != null && event.createdById === me.id;
    return isAdmin || isCreator;
  }

  /** True once the event is full (registered players + guests >= capacity). */
  isFull(event: Event): boolean {
    return this.totalPlayers(event) >= event.maxPlayers;
  }

  /** True if the current user is currently waiting on this event's waitlist. */
  canRegister(event: Event): boolean {
    return event.isOpen
      && event.status === 'Will Be Played'
      && !this.attended(event);
  }

  /** Label for the register button, reflecting capacity + waitlist state. */
  registerLabel(event: Event): string {
    if (this.isFull(event)) {
      return event.waitlistEnabled ? 'Join waitlist' : 'Full';
    }
    return 'Register';
  }

  /** Whether the register action should be disabled (full with no waitlist). */
  registerDisabled(event: Event): boolean {
    return this.isFull(event) && !event.waitlistEnabled;
  }

  openFeedback(event: Event) {
    const me = this.me();
    if (!me) return;
    const ref = this.dialog.open(FeedbackDialogComponent, {
      data: { event, me, existing: this.myFeedback },
    });
    ref.afterClosed().subscribe(payload => {
      if (!payload) return;
      this.eventService.submitFeedback(event.id, payload).subscribe(fb => {
        this.myFeedback = fb;
        this.reload$.next();
      });
    });
  }

  register(id: number) {
    // Warn if the user is already registered for another upcoming match that
    // is still going ahead ("Will Be Played"), regardless of its capacity.
    this.eventService.mine().subscribe(mine => {
      const now = Date.now();
      const conflicts = mine.filter(e =>
        e.id !== id &&
        e.status === 'Will Be Played' &&
        new Date(e.datetime).getTime() >= now
      );

      if (conflicts.length === 0) {
        this.doRegister(id);
        return;
      }

      const ref = this.dialog.open(ConflictDialogComponent, { data: { conflicts } });
      ref.afterClosed().subscribe((result?: ConflictDialogResult) => {
        if (!result) return; // dialog dismissed (backdrop/esc) === cancel
        switch (result.choice) {
          case 'ignore':
            this.doRegister(id);
            break;
          case 'cancel':
            break; // do nothing
          case 'switch':
            // Leave every conflicting event, then register here.
            forkJoin(
              result.conflicts.length
                ? result.conflicts.map(c => this.eventService.unregister(c.id))
                : [of(void 0)]
            ).subscribe(() => this.doRegister(id));
            break;
        }
      });
    });
  }

  private doRegister(id: number) {
    this.eventService.register(id).subscribe(() => this.reload$.next());
  }

  /** True if the event's scheduled time is still in the future. */
  isUpcoming(event: Event): boolean {
    return new Date(event.datetime).getTime() > Date.now();
  }

  /** Registered app players plus guest (name-only) players across all teams. */
  totalPlayers(event: Event): number {
    const guests = event.teams.reduce((sum, t) => sum + (t.guestPlayers?.length ?? 0), 0);
    return event.players.length + guests;
  }

  /**
   * Teams in a stable visual order: home side first, then away, falling back to
   * id so "Team A" (home) is always rendered on the left.
   */
  sortedTeams(event: Event): EventTeam[] {
    const sideRank = (s: string) => (s?.toLowerCase() === 'home' ? 0 : s?.toLowerCase() === 'away' ? 1 : 2);
    return [...event.teams].sort((a, b) => sideRank(a.side) - sideRank(b.side) || a.id - b.id);
  }

  /** Open a dialog listing the waitlisted players; managers can promote. */
  openWaitlist(event: Event) {
    const ref = this.dialog.open(WaitlistDialogComponent, {
      data: {
        waitlist: event.waitlist ?? [],
        canManage: this.canEdit(event),
        hasFreeSlot: !this.isFull(event),
      },
      width: '420px',
    });
    ref.afterClosed().subscribe((playerId?: number) => {
      if (playerId == null) return;
      this.eventService.promoteWaitlist(event.id, playerId).subscribe(() => this.reload$.next());
    });
  }

  reinstate(id: number) {
    this.eventService.reinstate(id).subscribe(() => this.reload$.next());
  }

  /** Open the invite dialog (creator/admin only). */
  openInvite(event: Event) {
    this.dialog.open(InvitePlayersDialogComponent, {
      data: { eventId: event.id },
      width: '560px',
      autoFocus: false,
    });
  }

  /** True when this event belongs to a recurrence series (root or child). */
  isSeries(event: Event): boolean {
    return event.parentEventId != null || event.recurrenceType !== 'None';
  }

  /**
   * Open a dialog listing past occurrences of this series. Available to any
   * player. Selecting an occurrence navigates to its detail page, where the
   * usual per-role gating applies (match events, score, feedback summary, etc.).
   */
  openHistory(event: Event) {
    const ref = this.dialog.open(SeriesHistoryDialogComponent, {
      data: { eventId: event.id },
      width: '440px',
      autoFocus: false,
    });
    ref.afterClosed().subscribe((eventId?: number) => {
      if (eventId == null || eventId === this.eventId) return;
      // The paramMap subscription in ngOnInit reloads the view for the new id.
      this.router.navigate(['/app/events', eventId]);
    });
  }

  /** Fetch and show the aggregate feedback summary (creator/admin only). */
  openFeedbackSummary(event: Event) {
    this.eventService.feedbackAggregate(event.id).subscribe(agg => {
      this.dialog.open(FeedbackSummaryDialogComponent, {
        data: { eventLocation: event.location, aggregate: agg },
        width: '600px',
        autoFocus: false,
      });
    });
  }

  /** Match events can be logged by creator/admin while Ongoing or Finished. */
  canLogMatchEvents(event: Event): boolean {
    return this.canEdit(event) && (event.status === 'Ongoing' || event.status === 'Finished');
  }

  /** Score to display: manual result wins, otherwise the goal-derived score. */
  displayScore(): string | null {
    if (!this.timeline) return null;
    return this.timeline.manualResult || this.timeline.derivedScore || null;
  }

  /** True when a manual override is set (shown as a hint next to the score). */
  get hasManualScore(): boolean {
    return !!this.timeline?.manualResult;
  }

  /** Open a log dialog for the given kind, then refresh the timeline. */
  openLog(event: Event, kind: MatchEventKind) {
    const ref = this.dialog.open(LogMatchEventDialogComponent, {
      data: { event, kind, teams: this.sortedTeams(event) },
      autoFocus: false,
    });
    ref.afterClosed().subscribe(req => {
      if (!req) return;
      this.eventService.logMatchEvent(event.id, req).subscribe(() => this.loadTimeline());
    });
  }

  deleteMatchEvent(event: Event, me: MatchEvent) {
    this.eventService.deleteMatchEvent(event.id, me.id).subscribe(() => this.loadTimeline());
  }

  /** Prompt for a manual score override (blank clears it), then refresh. */
  editScore(event: Event) {
    const current = this.timeline?.manualResult ?? '';
    const input = window.prompt('Set match score (e.g. "3-2"). Leave blank to clear and use the goal-derived score.', current);
    if (input === null) return; // cancelled
    this.eventService.setResult(event.id, input.trim() || null).subscribe(() => this.loadTimeline());
  }

  /** Icon for a timeline row by kind. */
  matchEventIcon(kind: MatchEventKind): string {
    switch (kind) {
      case 'Goal':         return 'sports_soccer';
      case 'Substitution': return 'swap_horiz';
      case 'Yellow Card':  return 'square';
      case 'Red Card':     return 'square';
    }
  }

  openEditTeams(event: Event) {
    const ref = this.dialog.open(EditTeamsDialogComponent, { data: { event } });
    ref.afterClosed().subscribe((payload?: SetTeamsPayload[]) => {
      if (!payload) return; // cancelled
      this.eventService.setTeams(event.id, payload).subscribe(() => this.reload$.next());
    });
  }

  removePlayer(id: number, player: Player) {
    this.eventService.removePlayer(id, player.id).subscribe(() => this.reload$.next());
  }

  openCancelDialog(id: number) {
    const ref = this.dialog.open(CancelDialogComponent);
    ref.afterClosed().subscribe(result => {
      if (result !== undefined) {
        this.eventService.cancel(id, result).subscribe(() => this.router.navigate(['/app/events']));
      }
    });
  }
}

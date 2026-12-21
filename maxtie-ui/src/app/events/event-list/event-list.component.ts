import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatDatepickerModule } from '@angular/material/datepicker';
import { MatNativeDateModule } from '@angular/material/core';
import { MatIconModule } from '@angular/material/icon';
import { MatChipsModule } from '@angular/material/chips';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { NgFor, NgIf, DatePipe, AsyncPipe } from '@angular/common';
import { BehaviorSubject, Observable, switchMap } from 'rxjs';
import { EventService } from '../../core/services/event.service';
import { PlayerService } from '../../core/services/player.service';
import { Event, EventStatus, MatchType, Page } from '../../core/models/models';

/** Sentinel form value for the "Any status" option (empty string = default active view). */
const ANY_STATUS = 'ANY';

@Component({
  selector: 'app-event-list',
  standalone: true,
  imports: [ReactiveFormsModule, MatCardModule, MatButtonModule, MatFormFieldModule, MatInputModule,
    MatSelectModule, MatDatepickerModule, MatNativeDateModule, MatIconModule, MatChipsModule,
    MatPaginatorModule, MatCheckboxModule, NgFor, NgIf, DatePipe, AsyncPipe, RouterLink],
  templateUrl: './event-list.component.html',
  styleUrls: ['./event-list.component.scss']
})
export class EventListComponent implements OnInit {
  page$!: Observable<Page<Event>>;
  pageSize = 10;
  page = 0;

  readonly anyStatus = ANY_STATUS;
  statuses: EventStatus[] = ['Will Be Played', 'Ongoing', 'Finished', 'Cancelled'];
  matchTypes: MatchType[] = ['6v6', '9v9', '10v10', '11v11'];

  filterForm!: FormGroup;

  private myId?: number;

  // Emits each time we need to (re)load: init, filter apply, page change.
  private reload$ = new BehaviorSubject<void>(undefined);

  constructor(
    private eventService: EventService,
    private playerService: PlayerService,
    private fb: FormBuilder,
    private route: ActivatedRoute,
    private router: Router
  ) {
    this.filterForm = this.fb.group({ status: [''], matchType: [''], dateFrom: [null as Date | null], dateTo: [null as Date | null], registeredFor: [false] });
  }

  /**
   * Default [from, to] window for a status, so the server query stays date-bounded.
   * - Finished: looks back 1 day (ending now).
   * - Active (empty status: upcoming & ongoing): now −2h .. now +7 days, to show
   *   the week's upcoming matches by default.
   * - Any other specific status: a tight window around now (−2h .. +2h).
   */
  private defaultRange(status: string): { from: Date; to: Date } {
    const now = new Date();
    const HOUR = 3600_000, DAY = 24 * HOUR;
    if (status === 'Finished') {
      return { from: new Date(now.getTime() - DAY), to: now };
    }
    if (status === '') {
      // Active view: upcoming & ongoing over the next week.
      return { from: new Date(now.getTime() - 2 * HOUR), to: new Date(now.getTime() + 7 * DAY) };
    }
    return { from: new Date(now.getTime() - 2 * HOUR), to: new Date(now.getTime() + 2 * HOUR) };
  }

  /** True if the current user is in the event's player list. */
  isRegistered(event: Event): boolean {
    return this.myId != null && event.players.some(p => p.id === this.myId);
  }

  /** Registered app players plus guest (name-only) players across all teams. */
  totalPlayers(event: Event): number {
    const guests = event.teams.reduce((sum, t) => sum + (t.guestPlayers?.length ?? 0), 0);
    return event.players.length + guests;
  }

  /** Display score for a finished match: manual result wins, else goal-derived. */
  scoreFor(event: Event): string | null {
    return event.result || event.derivedResult || null;
  }

  ngOnInit() {
    this.playerService.me().subscribe(p => this.myId = p.id);

    // Restore any filter/pagination state carried in the URL query params.
    // This makes the list survive a round-trip to an event's detail page and
    // back (browser back navigation re-reads these params).
    this.hydrateFromQueryParams(this.route.snapshot.queryParamMap);

    // Changing the status resets the date window to that status's default.
    this.filterForm.get('status')!.valueChanges.subscribe((status: string) => {
      const { from, to } = this.defaultRange(status ?? '');
      this.filterForm.patchValue({ dateFrom: from, dateTo: to }, { emitEvent: false });
    });

    this.page$ = this.reload$.pipe(
      switchMap(() => {
        const { status, matchType, dateFrom, dateTo, registeredFor } = this.filterForm.value;
        return this.eventService.list(
          {
            status: (status && status !== ANY_STATUS ? status : undefined) as any,
            anyStatus: status === ANY_STATUS,
            matchType: (matchType || undefined) as any,
            dateFrom: dateFrom ? new Date(dateFrom).toISOString() : undefined,
            dateTo: dateTo ? new Date(dateTo).toISOString() : undefined,
            registeredFor: !!registeredFor,
          },
          this.page, this.pageSize
        );
      })
    );
  }

  /** Populate the filter form + paging from URL query params (no reload trigger). */
  private hydrateFromQueryParams(qp: import('@angular/router').ParamMap) {
    const parseDate = (v: string | null) => (v ? new Date(v) : null);
    const status = qp.get('status') ?? '';
    const def = this.defaultRange(status);
    // Dates are mandatory: fall back to the status default when absent from the URL.
    this.filterForm.setValue({
      status,
      matchType: qp.get('matchType') ?? '',
      dateFrom: parseDate(qp.get('dateFrom')) ?? def.from,
      dateTo: parseDate(qp.get('dateTo')) ?? def.to,
      registeredFor: qp.get('registeredFor') === 'true',
    }, { emitEvent: false });
    const page = Number(qp.get('page'));
    const size = Number(qp.get('size'));
    if (Number.isFinite(page) && page >= 0) this.page = page;
    if (Number.isFinite(size) && size > 0) this.pageSize = size;
  }

  /** Mirror the current filter + paging state into the URL (replace, no history spam). */
  private syncQueryParams() {
    const { status, matchType, dateFrom, dateTo, registeredFor } = this.filterForm.value;
    const toIso = (d: Date | null) => (d ? new Date(d).toISOString() : null);
    this.router.navigate([], {
      relativeTo: this.route,
      queryParams: {
        status: status || null,
        matchType: matchType || null,
        dateFrom: toIso(dateFrom),
        dateTo: toIso(dateTo),
        registeredFor: registeredFor ? 'true' : null,
        page: this.page || null,
        size: this.pageSize !== 10 ? this.pageSize : null,
      },
      queryParamsHandling: 'merge',
      replaceUrl: true,
    });
  }

  private load() { this.reload$.next(); }

  /** Both dates are required before the list will load. */
  get datesValid(): boolean {
    const { dateFrom, dateTo } = this.filterForm.value;
    return !!dateFrom && !!dateTo;
  }

  applyFilters() {
    if (!this.datesValid) return;
    this.page = 0; this.syncQueryParams(); this.load();
  }
  clearFilters() {
    const def = this.defaultRange('');
    this.filterForm.reset(
      { status: '', matchType: '', dateFrom: def.from, dateTo: def.to, registeredFor: false },
      { emitEvent: false }
    );
    this.applyFilters();
  }
  onPage(e: PageEvent) { this.page = e.pageIndex; this.pageSize = e.pageSize; this.syncQueryParams(); this.load(); }

  statusClass(status: EventStatus) {
    return ({ 'Will Be Played': 'upcoming', Ongoing: 'ongoing', Finished: 'finished', Cancelled: 'cancelled' } as any)[status];
  }
}

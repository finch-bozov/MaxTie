import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe, NgFor, NgIf } from '@angular/common';
import { RouterLink } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { forkJoin } from 'rxjs';
import { EventService } from '../core/services/event.service';
import { TeamService } from '../core/services/team.service';
import { Event, Team } from '../core/models/models';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [NgIf, NgFor, DatePipe, RouterLink, MatCardModule, MatButtonModule, MatIconModule, MatProgressSpinnerModule],
  templateUrl: './dashboard.component.html',
  styleUrls: ['./dashboard.component.scss']
})
export class DashboardComponent implements OnInit {
  private eventService = inject(EventService);
  private teamService = inject(TeamService);

  upcoming = signal<Event[]>([]);
  pendingFeedback = signal<Event[]>([]);
  teams = signal<Team[]>([]);
  /** Collapsed lists show this many rows; the rest is behind "Show all". */
  readonly PREVIEW = 5;
  showAllPending = signal(false);
  showAllUpcoming = signal(false);
  visiblePending = computed(() => this.showAllPending() ? this.pendingFeedback() : this.pendingFeedback().slice(0, this.PREVIEW));
  visibleUpcoming = computed(() => this.showAllUpcoming() ? this.upcoming() : this.upcoming().slice(0, this.PREVIEW));
  loading = signal(true);
  error = signal('');

  ngOnInit() {
    // Always fetched fresh on entry so the dashboard reflects the latest data.
    forkJoin({
      mine: this.eventService.mine(),
      pending: this.eventService.pendingFeedback(),
      teams: this.teamService.mine(),
    }).subscribe({
      next: ({ mine, pending, teams }) => {
        this.upcoming.set(mine
          .filter(e => e.status === 'Will Be Played' || e.status === 'Ongoing')
          .sort((a, b) => new Date(a.datetime).getTime() - new Date(b.datetime).getTime()));
        this.pendingFeedback.set(pending);
        this.teams.set(teams);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Could not load your dashboard. Please try again.');
        this.loading.set(false);
      }
    });
  }

  totalPlayers(e: Event): number {
    return e.teams?.length
      ? e.teams.reduce((n, t) => n + t.players.length + (t.guestPlayers?.length ?? 0), 0)
      : e.players.length;
  }

  statusClass(status: Event['status']) {
    return ({ 'Will Be Played': 'upcoming', Ongoing: 'ongoing', Finished: 'finished', Cancelled: 'cancelled' } as any)[status];
  }
}

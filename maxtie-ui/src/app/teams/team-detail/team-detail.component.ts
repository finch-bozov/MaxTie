import { Component, OnInit, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatTooltipModule } from '@angular/material/tooltip';
import { MatIconModule } from '@angular/material/icon';
import { MatListModule } from '@angular/material/list';
import { MatDialogModule, MatDialog } from '@angular/material/dialog';
import { NgFor, NgIf, AsyncPipe } from '@angular/common';
import { BehaviorSubject, Observable, switchMap, shareReplay, forkJoin, of } from 'rxjs';
import { TeamJoinDialogComponent } from '../../shell/notification-bell/team-join-dialog.component';
import { MatSnackBar } from '@angular/material/snack-bar';
import { TeamService } from '../../core/services/team.service';
import { PlayerService } from '../../core/services/player.service';
import { Team, Player } from '../../core/models/models';
import { TeamInvitePlayersDialogComponent } from './team-invite-players-dialog.component';
import { PlayerCardComponent } from '../../core/components/player-card/player-card.component';
import { NavigationService } from '../../core/services/navigation.service';

@Component({
  selector: 'app-team-detail',
  standalone: true,
  imports: [MatTooltipModule, MatCardModule, MatButtonModule, MatIconModule, MatListModule,
    MatDialogModule, NgFor, NgIf, AsyncPipe, RouterLink, PlayerCardComponent],
  templateUrl: './team-detail.component.html',
  styleUrls: ['./team-detail.component.scss']
})
export class TeamDetailComponent implements OnInit {
  team$!: Observable<Team>;
  /** Current user, used to gate owner/admin-only actions. */
  me = signal<Player | undefined>(undefined);

  private teamId!: number;
  private reload$ = new BehaviorSubject<void>(undefined);

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private teamService: TeamService,
    private playerService: PlayerService,
    private dialog: MatDialog,
    private snack: MatSnackBar,
    public nav: NavigationService
  ) {}

  ngOnInit() {
    this.teamId = Number(this.route.snapshot.paramMap.get('id'));
    this.team$ = this.reload$.pipe(
      switchMap(() => this.teamService.get(this.teamId)),
      shareReplay({ bufferSize: 1, refCount: true })
    );
    this.playerService.me().subscribe(me => this.me.set(me));
  }

  /** Open the player search dialog (same UX as Events > Invite players). */
  openInvite(team: Team) {
    this.dialog.open(TeamInvitePlayersDialogComponent, {
      data: { teamId: team.id, teamName: team.name, memberIds: team.players.map(p => p.id) },
      width: '560px',
      autoFocus: false,
    });
  }

  /** Set once the current user has sent a join request in this session. */
  requested = signal(false);

  /** Non-managers can ask to join a team that is open for applications. */
  canRequestToJoin(team: Team): boolean {
    return !!this.me() && !!team.openForApplications && !this.isMember(team) && !this.canManage(team);
  }

  requestToJoin(team: Team) {
    this.teamService.requestToJoin(team.id).subscribe({
      next: () => { this.requested.set(true); this.snack.open('Request sent to the team owner', 'OK', { duration: 3000 }); },
      error: err => this.snack.open(err?.error?.error ?? 'Failed to send request', 'Dismiss', { duration: 4000 }),
    });
  }

  /** True when the current user is on this team's roster. */
  isMember(team: Team): boolean {
    const me = this.me();
    return !!me && team.players.some(p => p.id === me.id);
  }

  /**
   * An owner/admin who is not on the roster (e.g. removed themselves) can re-join
   * directly, with no invitation. If they are on other teams they choose what to do.
   */
  joinSelf(team: Team) {
    const me = this.me();
    if (!me) return;
    this.teamService.teamsByPlayer(me.id).subscribe(teams => {
      const otherTeams = teams.filter(t => t.id !== team.id);
      if (otherTeams.length === 0) { this.doJoin(team.id, me.id, []); return; }
      this.dialog.open(TeamJoinDialogComponent, { data: { targetTeamName: team.name, otherTeams } })
        .afterClosed().subscribe((leave?: boolean) => {
          if (leave === undefined) return;
          this.doJoin(team.id, me.id, leave ? otherTeams : []);
        });
    });
  }

  private doJoin(teamId: number, playerId: number, leave: Team[]) {
    forkJoin(leave.length ? leave.map(t => this.teamService.removePlayer(t.id, playerId)) : [of(null)])
      .pipe(switchMap(() => this.teamService.addPlayer(teamId, playerId)))
      .subscribe(() => this.reload$.next());
  }

  removePlayer(player: Player) {
    this.teamService.removePlayer(this.teamId, player.id).subscribe(() => this.reload$.next());
  }

  /** Position priority used to order a roster: GK → DEF → MID → FWD. */
  private static readonly POSITION_ORDER = ['GK', 'DEF', 'MID', 'FWD'];

  /** Rank of a player's best (highest-priority) preferred position. */
  private positionRank(p: Player): number {
    const order = TeamDetailComponent.POSITION_ORDER;
    const ranks = (p.preferredPositions ?? [])
      .map(pos => order.indexOf(pos))
      .filter(i => i >= 0);
    // Players with no/unknown position sort after all known positions.
    return ranks.length ? Math.min(...ranks) : order.length;
  }

  /**
   * Roster sorted by position (GK, DEF, MID, FWD), then alphabetically by name
   * within each position group.
   */
  sortedPlayers(players: Player[]): Player[] {
    return [...players].sort((a, b) =>
      this.positionRank(a) - this.positionRank(b) ||
      (a.name || '').localeCompare(b.name || '', undefined, { sensitivity: 'base' })
    );
  }

  /** Owner or admin may edit the team and manage its roster. Legacy teams without an owner are open to all. */
  canManage(team: Team): boolean {
    const me = this.me();
    if (!me) return false;
    return me.roles.includes('ADMIN') || team.createdById == null || team.createdById === me.id;
  }

  /** Deleting a team is admin-only on the backend. */
  isAdmin(): boolean {
    return !!this.me()?.roles.includes('ADMIN');
  }

  delete(id: number) {
    this.teamService.delete(id).subscribe(() => this.router.navigate(['/app/teams']));
  }
}

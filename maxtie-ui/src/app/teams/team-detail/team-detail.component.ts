import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatListModule } from '@angular/material/list';
import { MatAutocompleteModule } from '@angular/material/autocomplete';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatDialogModule, MatDialog } from '@angular/material/dialog';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { NgFor, NgIf, AsyncPipe } from '@angular/common';
import { BehaviorSubject, Observable, debounceTime, distinctUntilChanged, switchMap, forkJoin, of } from 'rxjs';
import { TeamService } from '../../core/services/team.service';
import { PlayerService } from '../../core/services/player.service';
import { Team, Player } from '../../core/models/models';
import { TeamConflictDialogComponent, TeamConflictResult } from './team-conflict-dialog.component';
import { PlayerCardComponent } from '../../core/components/player-card/player-card.component';
import { NavigationService } from '../../core/services/navigation.service';

@Component({
  selector: 'app-team-detail',
  standalone: true,
  imports: [MatCardModule, MatButtonModule, MatIconModule, MatListModule, MatAutocompleteModule,
    MatFormFieldModule, MatInputModule, MatDialogModule, ReactiveFormsModule, NgFor, NgIf, AsyncPipe, RouterLink, PlayerCardComponent],
  templateUrl: './team-detail.component.html',
  styleUrls: ['./team-detail.component.scss']
})
export class TeamDetailComponent implements OnInit {
  team$!: Observable<Team>;
  searchResults: Player[] = [];
  searchCtrl = new FormControl('');

  private teamId!: number;
  private currentMembers: Player[] = [];
  private reload$ = new BehaviorSubject<void>(undefined);

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private teamService: TeamService,
    private playerService: PlayerService,
    private dialog: MatDialog,
    public nav: NavigationService
  ) {}

  ngOnInit() {
    this.teamId = Number(this.route.snapshot.paramMap.get('id'));
    this.team$ = this.reload$.pipe(
      switchMap(() => this.teamService.get(this.teamId))
    );
    // Track current members so we can skip already-present players.
    this.team$.subscribe(t => { this.currentMembers = t.players; this.loadedName = t.name; });

    this.searchCtrl.valueChanges.pipe(
      debounceTime(300),
      distinctUntilChanged(),
      switchMap(() => this.playerService.list(0, 20))
    ).subscribe(p => {
      const q = (this.searchCtrl.value ?? '').toLowerCase();
      this.searchResults = p.content.filter(pl =>
        pl.name.toLowerCase().includes(q)
      );
    });
  }

  onPlayerSelected(player: Player) {
    this.searchCtrl.setValue('');
    this.searchResults = [];

    if (this.currentMembers.some(p => p.id === player.id)) {
      return; // already in this team
    }

    // Check whether the player is already on other teams.
    this.teamService.teamsByPlayer(player.id).subscribe(teams => {
      const otherTeams = teams.filter(t => t.id !== this.teamId);
      if (otherTeams.length === 0) {
        this.doAdd(player.id);
        return;
      }

      const ref = this.dialog.open(TeamConflictDialogComponent, {
        data: { playerName: player.name, targetTeamName: this.teamName(), otherTeams },
      });
      ref.afterClosed().subscribe((result?: TeamConflictResult) => {
        if (!result) return;
        switch (result.choice) {
          case 'ignore':
            this.doAdd(player.id);
            break;
          case 'cancel':
            break;
          case 'switch':
            // Leave all other teams, then join this one.
            forkJoin(
              result.otherTeams.length
                ? result.otherTeams.map(t => this.teamService.removePlayer(t.id, player.id))
                : [of(null)]
            ).subscribe(() => this.doAdd(player.id));
            break;
        }
      });
    });
  }

  private doAdd(playerId: number) {
    this.teamService.addPlayer(this.teamId, playerId).subscribe(() => this.reload$.next());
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

  private teamName(): string {
    return this.loadedName ?? 'this team';
  }
  private loadedName?: string;

  displayPlayer(p: Player) {
    return p ? p.name : '';
  }

  delete(id: number) {
    this.teamService.delete(id).subscribe(() => this.router.navigate(['/app/teams']));
  }
}

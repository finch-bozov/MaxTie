import { Component, Inject, OnInit } from '@angular/core';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatIconModule } from '@angular/material/icon';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSnackBar } from '@angular/material/snack-bar';
import { NgFor, NgIf } from '@angular/common';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { Subject, debounceTime, distinctUntilChanged, switchMap, startWith } from 'rxjs';
import { Player, Team, Page } from '../../core/models/models';
import { PlayerService } from '../../core/services/player.service';
import { TeamService } from '../../core/services/team.service';
import { InvitationService } from '../../core/services/invitation.service';

export interface InvitePlayersDialogData {
  eventId: number;
}

type View = 'players' | 'teams' | 'teamPlayers';

@Component({
  selector: 'app-invite-players-dialog',
  standalone: true,
  imports: [
    MatDialogModule, MatButtonModule, MatButtonToggleModule, MatIconModule,
    MatFormFieldModule, MatInputModule, MatPaginatorModule, MatProgressBarModule,
    ReactiveFormsModule, NgFor, NgIf
  ],
  templateUrl: './invite-players-dialog.component.html',
  styleUrls: ['./invite-players-dialog.component.scss']
})
export class InvitePlayersDialogComponent implements OnInit {
  view: View = 'players';
  loading = false;

  // View 1: all players (searchable, paginated)
  searchControl = new FormControl('', { nonNullable: true });
  playersPage?: Page<Player>;
  playerPageIndex = 0;
  playerPageSize = 10;
  private playerReload$ = new Subject<void>();
  invitedPlayerIds = new Set<number>();

  // View 2 & 3: teams
  teams: Team[] = [];
  invitedTeamIds = new Set<number>();

  // View 3: drilled-into team's players
  selectedTeam?: Team;

  constructor(
    public ref: MatDialogRef<InvitePlayersDialogComponent>,
    @Inject(MAT_DIALOG_DATA) public data: InvitePlayersDialogData,
    private playerService: PlayerService,
    private teamService: TeamService,
    private invitationService: InvitationService,
    private snack: MatSnackBar
  ) {}

  ngOnInit() {
    // Debounced search drives the paginated player list.
    this.searchControl.valueChanges.pipe(
      startWith(this.searchControl.value),
      debounceTime(300),
      distinctUntilChanged(),
    ).subscribe(() => {
      this.playerPageIndex = 0;
      this.loadPlayers();
    });

    this.loadPlayers();
    this.loadTeams();
  }

  setView(v: View) {
    this.view = v;
    if (v !== 'teamPlayers') this.selectedTeam = undefined;
  }

  // ---- View 1: all players ----
  loadPlayers() {
    this.loading = true;
    this.playerService.search(this.searchControl.value, this.playerPageIndex, this.playerPageSize)
      .subscribe({
        next: page => { this.playersPage = page; this.loading = false; },
        error: () => { this.loading = false; },
      });
  }

  onPlayerPage(e: PageEvent) {
    this.playerPageIndex = e.pageIndex;
    this.playerPageSize = e.pageSize;
    this.loadPlayers();
  }

  invitePlayer(player: Player) {
    this.invitationService.invitePlayers(this.data.eventId, [player.id]).subscribe({
      next: res => {
        this.invitedPlayerIds.add(player.id);
        this.toast(res.invited > 0 ? `Invited ${player.name}` : `${player.name} was already invited or registered`);
      },
      error: err => this.toastError(err),
    });
  }

  // ---- View 2 & 3: teams ----
  loadTeams() {
    this.teamService.list(0, 100).subscribe(page => this.teams = page.content);
  }

  inviteTeam(team: Team) {
    this.invitationService.inviteTeam(this.data.eventId, team.id).subscribe({
      next: res => {
        this.invitedTeamIds.add(team.id);
        this.toast(`Invited ${res.invited} player(s) from ${team.name}`);
      },
      error: err => this.toastError(err),
    });
  }

  // ---- View 3: team players ----
  openTeam(team: Team) {
    // Fetch the full team so we have its current roster.
    this.loading = true;
    this.teamService.get(team.id).subscribe({
      next: full => { this.selectedTeam = full; this.view = 'teamPlayers'; this.loading = false; },
      error: () => { this.loading = false; },
    });
  }

  backToTeams() {
    this.selectedTeam = undefined;
    this.view = 'teams';
  }

  private toast(msg: string) {
    this.snack.open(msg, 'OK', { duration: 2500 });
  }

  private toastError(err: any) {
    this.snack.open(err?.error?.error ?? 'Failed to send invite', 'Dismiss', { duration: 4000 });
  }
}

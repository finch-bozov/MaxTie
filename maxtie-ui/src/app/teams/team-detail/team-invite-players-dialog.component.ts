import { Component, Inject, OnInit, signal } from '@angular/core';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSnackBar } from '@angular/material/snack-bar';
import { NgFor, NgIf } from '@angular/common';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { Subject, debounceTime, distinctUntilChanged, switchMap, tap } from 'rxjs';
import { Page, Player } from '../../core/models/models';
import { PlayerService } from '../../core/services/player.service';
import { InvitationService } from '../../core/services/invitation.service';

export interface TeamInvitePlayersData {
  teamId: number;
  teamName: string;
  /** Ids of players already on the team. */
  memberIds: number[];
}

/** Search + paginate all players and add them to a team (same UX as Events > Invite players). */
@Component({
  selector: 'app-team-invite-players-dialog',
  standalone: true,
  imports: [
    MatDialogModule, MatButtonModule, MatIconModule, MatFormFieldModule, MatInputModule,
    MatPaginatorModule, MatProgressBarModule, ReactiveFormsModule, NgFor, NgIf
  ],
  templateUrl: './team-invite-players-dialog.component.html',
  styleUrls: ['../../events/event-detail/invite-players-dialog.component.scss']
})
export class TeamInvitePlayersDialogComponent implements OnInit {
  loading = signal(false);
  searchControl = new FormControl('', { nonNullable: true });
  playersPage = signal<Page<Player> | undefined>(undefined);
  playerPageIndex = 0;
  playerPageSize = 10;
  memberIds = signal(new Set<number>());
  myId = signal<number | undefined>(undefined);
  /** Players invited while this dialog is open. */
  invitedIds = signal(new Set<number>());

  private reload$ = new Subject<void>();

  constructor(
    public ref: MatDialogRef<TeamInvitePlayersDialogComponent>,
    @Inject(MAT_DIALOG_DATA) public data: TeamInvitePlayersData,
    private playerService: PlayerService,
    private invitationService: InvitationService,
    private snack: MatSnackBar
  ) {}

  ngOnInit() {
    this.memberIds.set(new Set(this.data.memberIds));
    this.playerService.me().subscribe(me => this.myId.set(me.id));

    this.reload$.pipe(
      tap(() => this.loading.set(true)),
      switchMap(() => this.playerService.search(this.searchControl.value, this.playerPageIndex, this.playerPageSize)),
    ).subscribe({
      next: page => { this.playersPage.set(page); this.loading.set(false); },
      error: () => this.loading.set(false),
    });

    this.searchControl.valueChanges.pipe(debounceTime(300), distinctUntilChanged()).subscribe(() => {
      this.playerPageIndex = 0;
      this.reload$.next();
    });

    this.reload$.next();
  }

  onPage(e: PageEvent) {
    this.playerPageIndex = e.pageIndex;
    this.playerPageSize = e.pageSize;
    this.reload$.next();
  }

  /** Sends an invitation; the player decides (including about any other teams) when they accept. */
  invite(player: Player) {
    if (this.memberIds().has(player.id) || this.invitedIds().has(player.id)) return;
    this.invitationService.inviteToTeam(this.data.teamId, [player.id]).subscribe({
      next: res => {
        this.invitedIds.update(s => new Set(s).add(player.id));
        this.snack.open(
          res.invited > 0 ? `Invited ${player.name}` : `${player.name} was already invited`,
          'OK', { duration: 2500 });
      },
      error: err => this.toastError(err),
    });
  }

  private toastError(err: any) {
    this.snack.open(err?.error?.error ?? 'Failed to send invite', 'Dismiss', { duration: 4000 });
  }
}

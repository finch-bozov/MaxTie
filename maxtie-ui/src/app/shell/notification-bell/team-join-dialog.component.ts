import { Component, Inject } from '@angular/core';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatListModule } from '@angular/material/list';
import { NgFor } from '@angular/common';
import { Team } from '../../core/models/models';

export interface TeamJoinDialogData {
  targetTeamName: string;
  otherTeams: Team[];
}

/** Shown to the invitee (not the inviter) when they accept while on other teams. Result: true = leave others, false = join both. */
@Component({
  selector: 'app-team-join-dialog',
  standalone: true,
  imports: [MatDialogModule, MatButtonModule, MatIconModule, MatListModule, NgFor],
  template: `
    <h2 mat-dialog-title>You're already on another team</h2>
    <mat-dialog-content>
      <p>You are currently part of {{ data.otherTeams.length === 1 ? 'team' : 'teams' }}:</p>
      <mat-list>
        <mat-list-item *ngFor="let t of data.otherTeams">
          <mat-icon matListItemIcon>shield</mat-icon>
          <span matListItemTitle>{{ t.name }}</span>
        </mat-list-item>
      </mat-list>
      <p>Do you want to leave {{ data.otherTeams.length === 1 ? 'it' : 'them' }} when joining <strong>{{ data.targetTeamName }}</strong>, or be part of both?</p>
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button [mat-dialog-close]="undefined">Cancel</button>
      <button mat-stroked-button color="warn" [mat-dialog-close]="true">Join &amp; leave other{{ data.otherTeams.length === 1 ? '' : 's' }}</button>
      <button mat-flat-button color="primary" [mat-dialog-close]="false">Join both</button>
    </mat-dialog-actions>
  `
})
export class TeamJoinDialogComponent {
  constructor(
    public ref: MatDialogRef<TeamJoinDialogComponent, boolean | undefined>,
    @Inject(MAT_DIALOG_DATA) public data: TeamJoinDialogData
  ) {}
}

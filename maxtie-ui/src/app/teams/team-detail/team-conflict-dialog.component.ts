import { Component, Inject } from '@angular/core';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatListModule } from '@angular/material/list';
import { NgFor } from '@angular/common';
import { Team } from '../../core/models/models';

export type TeamConflictChoice = 'ignore' | 'cancel' | 'switch';

export interface TeamConflictResult {
  choice: TeamConflictChoice;
  otherTeams: Team[];
}

export interface TeamConflictData {
  playerName: string;
  targetTeamName: string;
  otherTeams: Team[];
}

@Component({
  selector: 'app-team-conflict-dialog',
  standalone: true,
  imports: [MatDialogModule, MatButtonModule, MatIconModule, MatListModule, NgFor],
  templateUrl: './team-conflict-dialog.component.html',
  styleUrls: ['./team-conflict-dialog.component.scss']
})
export class TeamConflictDialogComponent {
  constructor(
    public ref: MatDialogRef<TeamConflictDialogComponent, TeamConflictResult>,
    @Inject(MAT_DIALOG_DATA) public data: TeamConflictData
  ) {}

  close(choice: TeamConflictChoice) {
    this.ref.close({ choice, otherTeams: this.data.otherTeams });
  }
}

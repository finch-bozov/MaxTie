import { Component, Inject } from '@angular/core';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatListModule } from '@angular/material/list';
import { NgFor, DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { Event } from '../../core/models/models';

export type ConflictChoice = 'ignore' | 'cancel' | 'switch';

export interface ConflictDialogResult {
  choice: ConflictChoice;
  /** For 'switch': the conflicting events to unregister from. */
  conflicts: Event[];
}

export interface ConflictDialogData {
  /** Events the user is already in that are full and will be played. */
  conflicts: Event[];
}

@Component({
  selector: 'app-conflict-dialog',
  standalone: true,
  imports: [MatDialogModule, MatButtonModule, MatIconModule, MatListModule, NgFor, DatePipe, RouterLink],
  templateUrl: './conflict-dialog.component.html',
  styleUrls: ['./conflict-dialog.component.scss']
})
export class ConflictDialogComponent {
  constructor(
    public ref: MatDialogRef<ConflictDialogComponent, ConflictDialogResult>,
    @Inject(MAT_DIALOG_DATA) public data: ConflictDialogData
  ) {}

  close(choice: ConflictChoice) {
    this.ref.close({ choice, conflicts: this.data.conflicts });
  }
}

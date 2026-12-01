import { Component, Inject } from '@angular/core';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { NgFor, NgIf } from '@angular/common';
import { Player } from '../../core/models/models';
import { PlayerCardComponent } from '../../core/components/player-card/player-card.component';

export interface WaitlistDialogData {
  waitlist: Player[];
  /** Creator/admin may promote; controls whether promote buttons show. */
  canManage: boolean;
  /** True when the event has a free slot a waitlisted player can take. */
  hasFreeSlot: boolean;
}

/** Result: the player id the manager chose to promote, or undefined on close. */
@Component({
  selector: 'app-waitlist-dialog',
  standalone: true,
  imports: [MatDialogModule, MatButtonModule, MatIconModule, NgFor, NgIf, PlayerCardComponent],
  templateUrl: './waitlist-dialog.component.html',
  styleUrls: ['./waitlist-dialog.component.scss']
})
export class WaitlistDialogComponent {
  constructor(
    public ref: MatDialogRef<WaitlistDialogComponent, number>,
    @Inject(MAT_DIALOG_DATA) public data: WaitlistDialogData
  ) {}

  promote(player: Player) {
    this.ref.close(player.id);
  }
}

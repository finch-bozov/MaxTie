import { Component, Inject } from '@angular/core';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatSelectModule } from '@angular/material/select';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { FormsModule } from '@angular/forms';
import { NgFor, NgIf } from '@angular/common';
import {
  Event, Player, Feedback, FeedbackRequest, MatchVibe, TeamBalance, PlayerRatingInput,
} from '../../core/models/models';

export interface FeedbackDialogData {
  event: Event;
  me: Player;
  existing: Feedback | null;
}

interface RatingRow {
  player: Player;
  rating: number | null;
  noShow: boolean;
}

@Component({
  selector: 'app-feedback-dialog',
  standalone: true,
  imports: [MatDialogModule, MatButtonModule, MatIconModule, MatFormFieldModule, MatSelectModule,
    MatCheckboxModule, MatButtonToggleModule, FormsModule, NgFor, NgIf],
  templateUrl: './feedback-dialog.component.html',
  styleUrls: ['./feedback-dialog.component.scss'],
})
export class FeedbackDialogComponent {
  vibes: MatchVibe[] = ['Chill', 'Intense', 'Unplayable'];
  balances: TeamBalance[] = ['Unbalanced', 'Somewhat Balanced', 'Well Balanced'];
  stars = [1, 2, 3, 4, 5];
  ratingScale = [1, 2, 3, 4, 5, 6, 7, 8, 9, 10];

  matchVibe: MatchVibe | null = null;
  teamBalance: TeamBalance | null = null;
  matchRating = 0;
  wouldPlayAgain = false;
  mvpPlayerId: number | null = null;

  /** Other players in the event (cannot rate yourself). */
  others: Player[] = [];
  rows: RatingRow[] = [];

  constructor(
    public ref: MatDialogRef<FeedbackDialogComponent, FeedbackRequest>,
    @Inject(MAT_DIALOG_DATA) public data: FeedbackDialogData
  ) {
    this.others = data.event.players.filter(p => p.id !== data.me.id);

    const existing = data.existing;
    if (existing) {
      this.matchVibe = existing.matchVibe;
      this.teamBalance = existing.teamBalance;
      this.matchRating = existing.matchRating;
      this.wouldPlayAgain = existing.wouldPlayAgain;
      this.mvpPlayerId = existing.mvpPlayerId ?? null;
    }

    const byId = new Map((existing?.ratings ?? []).map(r => [r.playerId, r]));
    this.rows = this.others.map(p => {
      const prev = byId.get(p.id);
      return { player: p, rating: prev ? prev.rating : null, noShow: prev ? prev.noShow : false };
    });
  }

  setRating(n: number) { this.matchRating = n; }

  get valid(): boolean {
    return !!this.matchVibe && !!this.teamBalance && this.matchRating >= 1 && this.matchRating <= 5;
  }

  save() {
    if (!this.valid) return;
    const ratings: PlayerRatingInput[] = this.rows
      .filter(r => r.noShow || r.rating != null)
      .map(r => ({ playerId: r.player.id, rating: r.noShow ? null : r.rating, noShow: r.noShow }));

    const payload: FeedbackRequest = {
      matchVibe: this.matchVibe!,
      teamBalance: this.teamBalance!,
      matchRating: this.matchRating,
      wouldPlayAgain: this.wouldPlayAgain,
      mvpPlayerId: this.mvpPlayerId,
      ratings,
    };
    this.ref.close(payload);
  }
}

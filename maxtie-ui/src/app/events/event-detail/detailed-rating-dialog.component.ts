import { Component, Inject } from '@angular/core';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatSelectModule } from '@angular/material/select';
import { FormsModule } from '@angular/forms';
import { NgFor } from '@angular/common';
import { ATTRIBUTE_GROUPS, ATTRIBUTE_MAX, ATTRIBUTE_MIN } from '../../core/utils/player-attributes';

export interface DetailedRatingDialogData {
  playerName: string;
  /** Current values (attribute key -> 1..20 or null). Not mutated; a copy is edited. */
  attrs: Record<string, number | null>;
}

/** Edit one player's optional detailed ratings (1-20 per attribute). Closes with the new values. */
@Component({
  selector: 'app-detailed-rating-dialog',
  standalone: true,
  imports: [MatDialogModule, MatButtonModule, MatFormFieldModule, MatSelectModule, FormsModule, NgFor],
  templateUrl: './detailed-rating-dialog.component.html',
  styleUrls: ['./detailed-rating-dialog.component.scss'],
})
export class DetailedRatingDialogComponent {
  groups = ATTRIBUTE_GROUPS;
  scale = Array.from({ length: ATTRIBUTE_MAX - ATTRIBUTE_MIN + 1 }, (_, i) => ATTRIBUTE_MIN + i);
  attrs: Record<string, number | null>;

  constructor(
    public ref: MatDialogRef<DetailedRatingDialogComponent, Record<string, number | null>>,
    @Inject(MAT_DIALOG_DATA) public data: DetailedRatingDialogData
  ) {
    this.attrs = { ...data.attrs };
  }

  clear() {
    for (const k of Object.keys(this.attrs)) this.attrs[k] = null;
  }

  save() {
    this.ref.close(this.attrs);
  }
}

import { Component, Inject } from '@angular/core';
import { MAT_DIALOG_DATA, MatDialogModule } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatDividerModule } from '@angular/material/divider';
import { NgFor, NgIf, DecimalPipe, KeyValuePipe } from '@angular/common';
import { FeedbackAggregate } from '../../core/models/models';

export interface FeedbackSummaryDialogData {
  eventLocation: string;
  aggregate: FeedbackAggregate;
}

@Component({
  selector: 'app-feedback-summary-dialog',
  standalone: true,
  imports: [MatDialogModule, MatButtonModule, MatIconModule, MatDividerModule, NgFor, NgIf, DecimalPipe, KeyValuePipe],
  templateUrl: './feedback-summary-dialog.component.html',
  styleUrls: ['./feedback-summary-dialog.component.scss']
})
export class FeedbackSummaryDialogComponent {
  agg: FeedbackAggregate;

  constructor(@Inject(MAT_DIALOG_DATA) public data: FeedbackSummaryDialogData) {
    this.agg = data.aggregate;
  }

  /** Percentage width (0-100) of a distribution bar for a given count. */
  barWidth(count: number): number {
    const total = this.agg.responseCount;
    return total > 0 ? Math.round((count / total) * 100) : 0;
  }

  /** Keep KeyValuePipe in insertion order (backend sends enum order). */
  keepOrder = (_a: any, _b: any) => 0;
}

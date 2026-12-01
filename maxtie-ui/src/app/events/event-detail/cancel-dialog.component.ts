import { Component } from '@angular/core';
import { MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';

@Component({
  selector: 'app-cancel-dialog',
  standalone: true,
  imports: [MatDialogModule, MatButtonModule],
  template: `
    <h2 mat-dialog-title>Cancel Event</h2>
    <mat-dialog-content>How would you like to cancel?</mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button (click)="ref.close()">Back</button>
      <button mat-stroked-button color="warn" (click)="ref.close(false)">This event only</button>
      <button mat-flat-button color="warn" (click)="ref.close(true)">Whole series</button>
    </mat-dialog-actions>
  `
})
export class CancelDialogComponent {
  constructor(public ref: MatDialogRef<CancelDialogComponent>) {}
}

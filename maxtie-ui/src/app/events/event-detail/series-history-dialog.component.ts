import { Component, Inject, OnInit, ChangeDetectorRef, NgZone } from '@angular/core';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { NgFor, NgIf, DatePipe } from '@angular/common';
import { Event, Page } from '../../core/models/models';
import { EventService } from '../../core/services/event.service';

export interface SeriesHistoryDialogData {
  eventId: number;
}

/** Result: the event id the user chose to open, or undefined on close. */
@Component({
  selector: 'app-series-history-dialog',
  standalone: true,
  imports: [MatDialogModule, MatButtonModule, MatIconModule, MatPaginatorModule,
    MatProgressBarModule, NgFor, NgIf, DatePipe],
  templateUrl: './series-history-dialog.component.html',
  styleUrls: ['./series-history-dialog.component.scss']
})
export class SeriesHistoryDialogComponent implements OnInit {
  pageData?: Page<Event>;
  loading = false;
  error = false;
  pageIndex = 0;
  pageSize = 10;

  constructor(
    public ref: MatDialogRef<SeriesHistoryDialogComponent, number>,
    @Inject(MAT_DIALOG_DATA) public data: SeriesHistoryDialogData,
    private eventService: EventService,
    private cdr: ChangeDetectorRef,
    private zone: NgZone
  ) {}

  ngOnInit() {
    this.load();
  }

  load() {
    this.loading = true;
    this.error = false;
    this.eventService.seriesHistory(this.data.eventId, this.pageIndex, this.pageSize).subscribe({
      next: page => this.zone.run(() => { this.pageData = page; this.loading = false; this.cdr.detectChanges(); }),
      error: () => this.zone.run(() => { this.error = true; this.loading = false; this.cdr.detectChanges(); }),
    });
  }

  onPage(e: PageEvent) {
    this.pageIndex = e.pageIndex;
    this.pageSize = e.pageSize;
    this.load();
  }

  open(occurrence: Event) {
    this.ref.close(occurrence.id);
  }

  /** Best available score: manual result wins, else goal-derived, else null. */
  score(e: Event): string | null {
    return e.result || e.derivedResult || null;
  }
}

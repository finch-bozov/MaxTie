import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatDatepickerModule } from '@angular/material/datepicker';
import { MatNativeDateModule } from '@angular/material/core';
import { MatButtonModule } from '@angular/material/button';
import { MatSlideToggleModule } from '@angular/material/slide-toggle';
import { MatIconModule } from '@angular/material/icon';
import { NgFor, NgIf } from '@angular/common';
import { EventService } from '../../core/services/event.service';
import { MatchType, RecurrenceType } from '../../core/models/models';

@Component({
  selector: 'app-event-form',
  standalone: true,
  imports: [ReactiveFormsModule, MatCardModule, MatFormFieldModule, MatInputModule, MatSelectModule,
    MatDatepickerModule, MatNativeDateModule, MatButtonModule, MatSlideToggleModule, MatIconModule, NgFor, NgIf, RouterLink],
  templateUrl: './event-form.component.html',
  styleUrls: ['./event-form.component.scss']
})
export class EventFormComponent implements OnInit {
  isEdit = false;
  eventId?: number;
  error = '';
  form!: FormGroup;
  minDate = new Date();

  matchTypes: MatchType[] = ['6v6', '9v9', '10v10', '11v11'];
  recurrenceTypes: RecurrenceType[] = ['None', 'Daily', 'Weekly', 'BiWeekly', 'Monthly'];

  constructor(private fb: FormBuilder, private route: ActivatedRoute, private router: Router, private eventService: EventService) {}

  ngOnInit() {
    this.form = this.fb.group({
      location:        ['', Validators.required],
      region:          [''],
      mapsLink:        [''],
      date:            [null as Date | null, Validators.required],
      time:            ['18:00', Validators.required],
      matchType:       ['6v6' as MatchType, Validators.required],
      maxPlayers:      [12, Validators.required],
      pitchPrice:      [null as number | null],
      language:        [''],
      recurrenceType:  ['None' as RecurrenceType],
      recurrenceUntil: [null as Date | null],
      isOpen:          [false],
      waitlistEnabled: [false]
    });

    const id = this.route.snapshot.paramMap.get('id');
    if (id && id !== 'new') {
      this.isEdit = true;
      this.eventId = Number(id);
      this.minDate = new Date(0); // allow past dates when editing
      this.eventService.get(this.eventId).subscribe(e => {
        const dt = new Date(e.datetime);
        this.form.patchValue({
          location: e.location, region: e.region ?? '', date: dt,
          time: `${String(dt.getHours()).padStart(2,'0')}:${String(dt.getMinutes()).padStart(2,'0')}`,
          mapsLink: e.mapsLink ?? '',
          matchType: e.matchType, maxPlayers: e.maxPlayers, pitchPrice: e.pitchPrice ?? null,
          language: e.language ?? '', recurrenceType: e.recurrenceType,
          recurrenceUntil: e.recurrenceUntil ? new Date(e.recurrenceUntil) : null,
          isOpen: e.isOpen, waitlistEnabled: e.waitlistEnabled
        });
      });
    }
  }

  submit() {
    if (this.form.invalid) return;
    const v = this.form.value;
    const [h, m] = (v.time ?? '00:00').split(':').map(Number);
    const dt = new Date(v.date!);
    dt.setHours(h, m, 0, 0);

    const payload = {
      location: v.location, region: v.region, datetime: dt.toISOString(),
      mapsLink: v.mapsLink?.trim() || null,
      matchType: v.matchType, maxPlayers: Number(v.maxPlayers), pitchPrice: v.pitchPrice,
      language: v.language, recurrenceType: v.recurrenceType,
      recurrenceUntil: v.recurrenceUntil ? new Date(v.recurrenceUntil).toISOString() : null,
      isOpen: v.isOpen, waitlistEnabled: v.waitlistEnabled
    };

    const req = this.isEdit
      ? this.eventService.update(this.eventId!, payload)
      : this.eventService.create(payload);

    req.subscribe({
      next: e => this.router.navigate(['/app/events', e.id]),
      error: err => this.error = err.error?.error ?? err.message ?? 'Failed to save event'
    });
  }
}

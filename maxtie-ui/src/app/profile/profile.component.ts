import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormControl, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { MatCardModule } from '@angular/material/card';
import { MatChipsModule } from '@angular/material/chips';
import { MatIconModule } from '@angular/material/icon';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { MatDividerModule } from '@angular/material/divider';
import { MatSelectModule } from '@angular/material/select';
import { MatSlideToggleModule } from '@angular/material/slide-toggle';
import { NgFor, NgIf, AsyncPipe, DatePipe } from '@angular/common';
import { BehaviorSubject, Observable, switchMap, tap } from 'rxjs';
import { PlayerService } from '../core/services/player.service';
import { ThemeService } from '../core/services/theme.service';
import { HttpClient } from '@angular/common/http';
import { Player, BootsPhoto } from '../core/models/models';
import { ImageUploadComponent } from '../core/components/image-upload/image-upload.component';

@Component({
  selector: 'app-profile',
  standalone: true,
  imports: [ReactiveFormsModule, MatCardModule, MatChipsModule, MatIconModule,
    MatFormFieldModule, MatInputModule, MatButtonModule, MatDividerModule, MatSelectModule, MatSlideToggleModule,
    NgIf, NgFor, AsyncPipe, DatePipe, ImageUploadComponent],
  templateUrl: './profile.component.html',
  styleUrls: ['./profile.component.scss']
})
export class ProfileComponent implements OnInit {
  positionOptions = ['GK', 'DEF', 'MID', 'FWD'];
  player$!: Observable<Player>;
  player?: Player;
  editing = false;
  error = '';
  saved = false;
  form!: FormGroup;

  // --- Football boots photo ---
  bootsArchive: BootsPhoto[] = [];
  bootsUpload = new FormControl<string | null>(null);
  bootsError = '';
  bootsSaving = false;

  private reload$ = new BehaviorSubject<void>(undefined);

  constructor(
    private playerService: PlayerService,
    private http: HttpClient,
    private fb: FormBuilder,
    public theme: ThemeService
  ) {}

  ngOnInit() {
    this.player$ = this.reload$.pipe(
      switchMap(() => this.playerService.me()),
      tap(p => {
        this.player = p;
        if (!this.editing) this.buildForm(p);
      })
    );
    this.loadBootsArchive();

    // When the boots uploader yields a new URL, persist it immediately.
    this.bootsUpload.valueChanges.subscribe(url => {
      if (url) this.onBootsUploaded(url);
    });
  }

  private loadBootsArchive() {
    this.playerService.bootsArchive().subscribe({
      next: list => this.bootsArchive = list,
      error: () => this.bootsArchive = [],
    });
  }

  /** Called when the boots image-upload control produces a freshly uploaded URL. */
  onBootsUploaded(url: string | null) {
    this.bootsError = '';
    if (!url) return; // cleared preview, nothing to persist
    this.bootsSaving = true;
    this.playerService.setBootsPhoto(url).subscribe({
      next: p => {
        this.player = p;
        this.bootsSaving = false;
        this.bootsUpload.reset(null, { emitEvent: false });
        this.loadBootsArchive();
      },
      error: err => {
        // 409 => already set today (1/day limit). Surface the server message.
        this.bootsError = err?.error?.error ?? 'Failed to set boots photo';
        this.bootsSaving = false;
        this.bootsUpload.reset(null, { emitEvent: false });
      },
    });
  }

  buildForm(p: Player) {
    this.form = this.fb.group({
      name:               [p.name ?? ''],
      email:              [p.email ?? ''],
      firstName:          [p.firstName ?? ''],
      lastName:           [p.lastName ?? ''],
      age:                [p.age ?? null],
      region:             [p.region ?? ''],
      preferredPositions: [p.preferredPositions ?? []],
      photo:              [p.photo ?? ''],
    });
  }

  toggleEdit() {
    this.editing = !this.editing;
    this.error = '';
    this.saved = false;
    if (!this.editing && this.player) this.buildForm(this.player);
  }

  save() {
    const v = this.form.value;
    const payload = {
      ...v,
      preferredPositions: Array.isArray(v.preferredPositions) ? v.preferredPositions : [],
    };
    this.http.patch<Player>(`/api/players/me`, payload).subscribe({
      next: p => {
        this.player = p;
        this.editing = false;
        this.saved = true;
        this.buildForm(p);
        this.reload$.next();
        setTimeout(() => this.saved = false, 3000);
      },
      error: err => this.error = err.error?.error ?? 'Failed to update profile'
    });
  }
}

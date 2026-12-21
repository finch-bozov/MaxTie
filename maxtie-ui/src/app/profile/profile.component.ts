import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormControl, FormGroup, FormsModule, ReactiveFormsModule } from '@angular/forms';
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
import { ImageUploadComponent, PositionedImage, cssToPos, posToCss } from '../core/components/image-upload/image-upload.component';
import { positionIcon } from '../core/utils/position-icon';
import { PlayerProfilePanelComponent } from '../players/player-profile-panel/player-profile-panel.component';

@Component({
  selector: 'app-profile',
  standalone: true,
  imports: [PlayerProfilePanelComponent, ReactiveFormsModule, FormsModule, MatCardModule, MatChipsModule, MatIconModule,
    MatFormFieldModule, MatInputModule, MatButtonModule, MatDividerModule, MatSelectModule, MatSlideToggleModule,
    NgIf, NgFor, AsyncPipe, DatePipe, ImageUploadComponent],
  templateUrl: './profile.component.html',
  styleUrls: ['./profile.component.scss']
})
export class ProfileComponent implements OnInit {
  positionIcon = positionIcon;
  positionOptions = ['GK', 'DEF', 'MID', 'FWD'];
  player$!: Observable<Player>;
  player?: Player;
  editing = false;
  error = '';
  saved = false;
  form!: FormGroup;

  // --- Football boots photo ---
  bootsArchive: BootsPhoto[] = [];
  bootsUpload = new FormControl<PositionedImage | null>(null);
  bootsError = '';
  bootsSaving = false;
  /** Pending reposition of the already-saved boots photo (separate from uploading a new one). */
  bootsReposition = new FormControl<PositionedImage | null>(null);
  bootsRepositioning = false;

  /**
   * Seed value for the boots reposition control. Held as a stable field (not a getter)
   * so [ngModel] doesn't see a new object every change-detection pass and loop forever.
   * Rebuilt only when the saved photo or its position actually changes.
   */
  bootsRepositionValue: PositionedImage | null = null;

  private refreshBootsRepositionValue(p: Player | undefined) {
    this.bootsRepositionValue = p?.footballBootsPhoto
      ? { url: p.footballBootsPhoto, position: cssToPos(p.footballBootsPhotoPosition) }
      : null;
  }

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
        this.refreshBootsRepositionValue(p);
        if (!this.editing) this.buildForm(p);
      })
    );
    this.loadBootsArchive();

    // When the boots uploader yields a new (positioned) image, persist it immediately.
    this.bootsUpload.valueChanges.subscribe(v => {
      if (v?.url) this.onBootsUploaded(v);
    });
  }

  private loadBootsArchive() {
    this.playerService.bootsArchive().subscribe({
      next: list => this.bootsArchive = list,
      error: () => this.bootsArchive = [],
    });
  }

  /** Called when the boots image-upload control produces a freshly uploaded image. */
  onBootsUploaded(v: PositionedImage | null) {
    this.bootsError = '';
    if (!v?.url) return; // cleared preview, nothing to persist
    this.bootsSaving = true;
    this.playerService.setBootsPhoto(v.url, posToCss(v.position)).subscribe({
      next: p => {
        this.player = p;
        this.refreshBootsRepositionValue(p);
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

  /** Persist a reposition of the already-saved boots photo (no new daily photo). */
  onBootsRepositioned(v: PositionedImage | null) {
    if (!v || !this.player?.footballBootsPhoto) return;
    this.bootsRepositioning = true;
    this.playerService.setBootsPhotoPosition(posToCss(v.position)).subscribe({
      next: p => { this.player = p; this.bootsRepositioning = false; },
      error: err => {
        this.bootsError = err?.error?.error ?? 'Failed to reposition boots photo';
        this.bootsRepositioning = false;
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
      photo:              [{ url: p.photo ?? null, position: cssToPos(p.photoPosition) } as PositionedImage],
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
    const photo = v.photo as PositionedImage | null;
    const payload = {
      ...v,
      photo: photo?.url ?? '',
      photoPosition: posToCss(photo?.position ?? null),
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

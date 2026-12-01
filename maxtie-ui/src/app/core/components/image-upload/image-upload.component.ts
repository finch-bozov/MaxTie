import { Component, Input, forwardRef, ChangeDetectorRef } from '@angular/core';
import { ControlValueAccessor, NG_VALUE_ACCESSOR } from '@angular/forms';
import { MatIconModule } from '@angular/material/icon';
import { MatButtonModule } from '@angular/material/button';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { NgIf } from '@angular/common';
import { UploadService } from '../../services/upload.service';

@Component({
  selector: 'app-image-upload',
  standalone: true,
  imports: [MatIconModule, MatButtonModule, MatProgressSpinnerModule, NgIf],
  templateUrl: './image-upload.component.html',
  styleUrls: ['./image-upload.component.scss'],
  providers: [
    { provide: NG_VALUE_ACCESSOR, useExisting: forwardRef(() => ImageUploadComponent), multi: true },
  ],
})
export class ImageUploadComponent implements ControlValueAccessor {
  @Input() label = 'image';

  value: string | null = null;
  uploading = false;
  error = '';
  dragOver = false;
  disabled = false;

  private onChange: (v: string | null) => void = () => {};
  private onTouched: () => void = () => {};

  constructor(private uploadService: UploadService, private cdr: ChangeDetectorRef) {}

  writeValue(v: string | null): void { this.value = v ?? null; }
  registerOnChange(fn: (v: string | null) => void): void { this.onChange = fn; }
  registerOnTouched(fn: () => void): void { this.onTouched = fn; }
  setDisabledState(d: boolean): void { this.disabled = d; }

  onFileSelected(event: Event) {
    const input = event.target as HTMLInputElement;
    if (input.files && input.files.length) this.upload(input.files[0]);
    input.value = '';
  }

  onDrop(event: DragEvent) {
    event.preventDefault();
    this.dragOver = false;
    if (this.disabled) return;
    const f = event.dataTransfer?.files?.[0];
    if (f) this.upload(f);
  }

  onDragOver(event: DragEvent) { event.preventDefault(); if (!this.disabled) this.dragOver = true; }
  onDragLeave(event: DragEvent) { event.preventDefault(); this.dragOver = false; }

  private upload(file: File) {
    this.error = '';
    const allowed = ['image/png', 'image/jpeg'];
    if (!allowed.includes(file.type)) { this.error = 'Only PNG or JPG images are allowed'; return; }
    if (file.size > 2 * 1024 * 1024) { this.error = 'Image must be 2MB or smaller'; return; }
    this.uploading = true;
    this.uploadService.uploadImage(file).subscribe({
      next: url => {
        this.value = url;
        this.onChange(url);
        this.onTouched();
        this.uploading = false;
        this.cdr.markForCheck();
      },
      error: err => {
        this.error = err?.error?.error ?? 'Upload failed';
        this.uploading = false;
        this.cdr.markForCheck();
      },
    });
  }

  remove() {
    this.value = null;
    this.onChange(null);
    this.onTouched();
  }
}

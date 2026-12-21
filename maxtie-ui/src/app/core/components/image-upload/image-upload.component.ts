import { Component, Input, forwardRef, ChangeDetectorRef, ElementRef, ViewChild } from '@angular/core';
import { ControlValueAccessor, NG_VALUE_ACCESSOR } from '@angular/forms';
import { MatIconModule } from '@angular/material/icon';
import { MatButtonModule } from '@angular/material/button';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { NgIf } from '@angular/common';
import { UploadService } from '../../services/upload.service';

/** CSS object-position pair (percentages 0..100). 50/50 = centered. */
export interface ImagePosition { x: number; y: number; }

/**
 * Value held by this control.
 * - In plain mode (no `shape` input) the form value is the URL string, as before.
 * - In reposition mode (`shape` set) the form value is `{ url, position }` so the
 *   stored image can be panned within a circular/square frame it overflows.
 */
export interface PositionedImage { url: string | null; position: ImagePosition | null; }

type Value = string | PositionedImage | null;

const CENTER: ImagePosition = { x: 50, y: 50 };

/** Parse a stored CSS object-position ("40% 70%") into an ImagePosition, or null. */
export function cssToPos(css: string | null | undefined): ImagePosition | null {
  if (!css) return null;
  const m = css.trim().match(/^(-?\d+(?:\.\d+)?)%\s+(-?\d+(?:\.\d+)?)%$/);
  if (!m) return null;
  return { x: +m[1], y: +m[2] };
}

/** Serialize an ImagePosition to CSS ("40% 70%"); null when centered/absent. */
export function posToCss(p: ImagePosition | null | undefined): string | null {
  if (!p) return null;
  const x = Math.round(p.x), y = Math.round(p.y);
  if (x === 50 && y === 50) return null; // centered is the default; store nothing
  return `${x}% ${y}%`;
}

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
  /** Enable drag-to-reposition inside a framed preview. Omit for plain (contain) uploads. */
  @Input() shape: 'circle' | 'square' | null = null;

  @ViewChild('frameImg') frameImg?: ElementRef<HTMLImageElement>;

  value: string | null = null;
  position: ImagePosition = { ...CENTER };
  uploading = false;
  error = '';
  dragOver = false;
  disabled = false;

  /** True once the loaded image overflows the frame on at least one axis. */
  canPan = false;
  private panAxis: { x: boolean; y: boolean } = { x: false, y: false };
  private dragging = false;

  private onChange: (v: Value) => void = () => {};
  private onTouched: () => void = () => {};

  constructor(private uploadService: UploadService, private cdr: ChangeDetectorRef) {}

  writeValue(v: Value): void {
    if (v && typeof v === 'object') {
      this.value = v.url ?? null;
      this.position = v.position ? { ...v.position } : { ...CENTER };
    } else {
      this.value = (v as string) ?? null;
      this.position = { ...CENTER };
    }
  }
  registerOnChange(fn: (v: Value) => void): void { this.onChange = fn; }
  registerOnTouched(fn: () => void): void { this.onTouched = fn; }
  setDisabledState(d: boolean): void { this.disabled = d; }

  get objectPosition(): string { return `${this.position.x}% ${this.position.y}%`; }

  private emit() {
    if (this.shape) {
      this.onChange({ url: this.value, position: this.value ? { ...this.position } : null });
    } else {
      this.onChange(this.value);
    }
  }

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
        this.position = { ...CENTER };
        this.canPan = false;
        this.emit();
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

  /** Once the framed image loads, decide whether it overflows (and so can be panned). */
  onFrameImgLoad() {
    const img = this.frameImg?.nativeElement;
    if (!img) return;
    const frame = img.parentElement!;
    const fw = frame.clientWidth, fh = frame.clientHeight;
    const nw = img.naturalWidth, nh = img.naturalHeight;
    // object-fit: cover scale — the image fills the frame, overflow on the longer axis.
    const scale = Math.max(fw / nw, fh / nh);
    const overflowX = nw * scale - fw;
    const overflowY = nh * scale - fh;
    this.panAxis = { x: overflowX > 1, y: overflowY > 1 };
    this.canPan = this.panAxis.x || this.panAxis.y;
    this.cdr.markForCheck();
  }

  // --- Drag to pan (pointer events cover mouse + touch) ---
  onPointerDown(e: PointerEvent) {
    if (!this.canPan || this.disabled) return;
    e.preventDefault();
    this.dragging = true;
    (e.target as HTMLElement).setPointerCapture?.(e.pointerId);
  }

  onPointerMove(e: PointerEvent) {
    if (!this.dragging) return;
    const img = this.frameImg?.nativeElement;
    if (!img) return;
    const frame = img.parentElement!;
    // Moving the pointer right should reveal the left part of the image, i.e.
    // decrease object-position. Scale pointer delta to the 0..100 range by the
    // overflow amount so one frame-width of drag spans the full travel.
    const fw = frame.clientWidth, fh = frame.clientHeight;
    const nw = img.naturalWidth, nh = img.naturalHeight;
    const scale = Math.max(fw / nw, fh / nh);
    const overflowX = Math.max(nw * scale - fw, 0);
    const overflowY = Math.max(nh * scale - fh, 0);
    if (this.panAxis.x && overflowX > 0) {
      this.position.x = this.clamp(this.position.x - (e.movementX / overflowX) * 100);
    }
    if (this.panAxis.y && overflowY > 0) {
      this.position.y = this.clamp(this.position.y - (e.movementY / overflowY) * 100);
    }
    this.cdr.markForCheck();
  }

  onPointerUp(e: PointerEvent) {
    if (!this.dragging) return;
    this.dragging = false;
    (e.target as HTMLElement).releasePointerCapture?.(e.pointerId);
    this.emit();
    this.onTouched();
  }

  recenter() {
    this.position = { ...CENTER };
    this.emit();
    this.onTouched();
  }

  remove() {
    this.value = null;
    this.position = { ...CENTER };
    this.canPan = false;
    this.emit();
    this.onTouched();
  }

  private clamp(v: number): number { return Math.min(100, Math.max(0, v)); }
}

import { Injectable, signal } from '@angular/core';

export type Theme = 'light' | 'dark';

const STORAGE_KEY = 'maxtie-theme';

/**
 * Light/dark theme manager. Persists the choice in localStorage and reflects it
 * onto <html data-theme="..."> which drives every design token in styles.scss.
 */
@Injectable({ providedIn: 'root' })
export class ThemeService {
  /** Reactive current theme (use in templates via `theme.current()`). */
  readonly current = signal<Theme>('light');

  constructor() {
    const stored = (typeof localStorage !== 'undefined'
      ? localStorage.getItem(STORAGE_KEY)
      : null) as Theme | null;
    // Fall back to the OS preference the first time the app is opened.
    const prefersDark = typeof matchMedia !== 'undefined'
      && matchMedia('(prefers-color-scheme: dark)').matches;
    this.apply(stored ?? (prefersDark ? 'dark' : 'light'), false);
  }

  /** Flip between light and dark. */
  toggle() {
    this.apply(this.current() === 'dark' ? 'light' : 'dark');
  }

  /** Set an explicit theme. */
  set(theme: Theme) {
    this.apply(theme);
  }

  private apply(theme: Theme, persist = true) {
    this.current.set(theme);
    if (typeof document !== 'undefined') {
      document.documentElement.setAttribute('data-theme', theme);
    }
    if (persist && typeof localStorage !== 'undefined') {
      localStorage.setItem(STORAGE_KEY, theme);
    }
  }
}

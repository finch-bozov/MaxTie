import { Injectable } from '@angular/core';
import { Location } from '@angular/common';
import { NavigationEnd, Router } from '@angular/router';
import { filter } from 'rxjs';

/**
 * Centralises "go back" behaviour for back-arrow buttons.
 *
 * Back arrows should return the user to wherever they actually came from
 * (preserving list filters, the previous occurrence of a match, the team they
 * drilled in from, etc.) rather than a hardcoded list route. We delegate to the
 * browser history via {@link Location.back}, which naturally restores the prior
 * URL — including any query params a list used to persist its filter state.
 *
 * When there is no in-app history to go back to (deep link or a hard refresh on
 * a detail page), falling back blindly would send the user to a blank/previous
 * site. In that case we navigate to a sensible default route instead.
 */
@Injectable({ providedIn: 'root' })
export class NavigationService {
  /** Number of in-app navigations seen this session. */
  private navigations = 0;

  constructor(private location: Location, private router: Router) {
    this.router.events
      .pipe(filter(e => e instanceof NavigationEnd))
      .subscribe(() => this.navigations++);
  }

  /**
   * Go back to the previous in-app page. If there is no in-app history (the
   * current page was the entry point), navigate to {@param fallback} instead.
   */
  back(fallback: string | any[] = '/app/events') {
    if (this.navigations > 1) {
      this.location.back();
    } else {
      this.router.navigate(Array.isArray(fallback) ? fallback : [fallback]);
    }
  }
}

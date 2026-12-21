import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { MatButtonModule } from '@angular/material/button';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatSelectModule } from '@angular/material/select';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { NgFor, NgIf, AsyncPipe } from '@angular/common';
import { BehaviorSubject, Observable, combineLatest, map, skip, startWith } from 'rxjs';
import { PlayerService } from '../../core/services/player.service';
import { Player } from '../../core/models/models';
import { positionIcon } from '../../core/utils/position-icon';

interface PlayerPage {
  items: Player[];
  total: number;
}

@Component({
  selector: 'app-player-list',
  standalone: true,
  imports: [MatCardModule, MatIconModule, MatFormFieldModule, MatInputModule, MatPaginatorModule,
    MatButtonModule, MatSelectModule, MatButtonToggleModule, ReactiveFormsModule, NgFor, NgIf, AsyncPipe, RouterLink],
  templateUrl: './player-list.component.html',
  styleUrls: ['./player-list.component.scss']
})
export class PlayerListComponent implements OnInit {
  searchCtrl = new FormControl('');
  positionCtrl = new FormControl('');
  positions = ['GK', 'DEF', 'MID', 'FWD'];
  view: 'grid' | 'list' = 'list';
  pageSize = 24;
  pageIndex = 0;

  page$!: Observable<PlayerPage>;
  private position$ = new BehaviorSubject<string>('');
  private paging$ = new BehaviorSubject<{ index: number; size: number }>({ index: 0, size: this.pageSize });

  constructor(
    private playerService: PlayerService,
    private route: ActivatedRoute,
    private router: Router
  ) {}

  ngOnInit() {
    // Restore filter/paging state from the URL so it survives navigating to a
    // player profile and back.
    const qp = this.route.snapshot.queryParamMap;
    const initialPosition = this.positions.includes(qp.get('position') ?? '') ? qp.get('position')! : '';
    this.searchCtrl.setValue(qp.get('q') ?? '', { emitEvent: false });
    this.positionCtrl.setValue(initialPosition, { emitEvent: false });
    this.position$.next(initialPosition);
    this.view = qp.get('view') === 'grid' ? 'grid' : 'list';
    const page = Number(qp.get('page'));
    const size = Number(qp.get('size'));
    if (Number.isFinite(page) && page >= 0) this.pageIndex = page;
    if (Number.isFinite(size) && size > 0) this.pageSize = size;
    this.paging$.next({ index: this.pageIndex, size: this.pageSize });

    const all$ = this.playerService.list(0, 1000).pipe(map(p => p.content));
    const query$ = this.searchCtrl.valueChanges.pipe(startWith(this.searchCtrl.value));

    this.page$ = combineLatest([all$, query$, this.position$, this.paging$]).pipe(
      map(([players, q, position, paging]) => {
        const term = (q ?? '').toLowerCase().trim();
        const filtered = players.filter(p =>
          (!term || p.name.toLowerCase().includes(term)) &&
          (!position || (p.preferredPositions ?? []).includes(position)));
        const sorted = [...filtered].sort((a, b) =>
          this.sortName(a).localeCompare(this.sortName(b), undefined, { sensitivity: 'base' })
        );
        const start = paging.index * paging.size;
        return { items: sorted.slice(start, start + paging.size), total: sorted.length };
      })
    );

    // Reset to first page whenever the search term changes.
    query$.pipe(skip(1)).subscribe(() => {
      if (this.pageIndex !== 0) {
        this.pageIndex = 0;
        this.paging$.next({ index: 0, size: this.pageSize });
      }
      this.syncQueryParams();
    });
  }

  positionIcon = positionIcon;

  setView(v: 'grid' | 'list') {
    this.view = v;
    this.syncQueryParams();
  }

  applyFilters() {
    this.position$.next(this.positionCtrl.value ?? '');
    this.resetPage();
    this.syncQueryParams();
  }

  clearFilters() {
    this.searchCtrl.setValue('');
    this.positionCtrl.setValue('');
    this.applyFilters();
  }

  private resetPage() {
    this.pageIndex = 0;
    this.paging$.next({ index: 0, size: this.pageSize });
  }

  onPage(e: PageEvent) {
    this.pageIndex = e.pageIndex;
    this.pageSize = e.pageSize;
    this.paging$.next({ index: e.pageIndex, size: e.pageSize });
    this.syncQueryParams();
  }

  /** Mirror filter + paging state into the URL (replace, no history spam). */
  private syncQueryParams() {
    this.router.navigate([], {
      relativeTo: this.route,
      queryParams: {
        q: (this.searchCtrl.value ?? '').trim() || null,
        position: this.position$.value || null,
        view: this.view === 'grid' ? 'grid' : null,
        page: this.pageIndex || null,
        size: this.pageSize !== 24 ? this.pageSize : null,
      },
      queryParamsHandling: 'merge',
      replaceUrl: true,
    });
  }

  /**
   * Sort key: order by first name then last name. If neither is set, fall back
   * to the display name so name-only players still sort sensibly in the list.
   */
  private sortName(p: Player): string {
    const first = (p.firstName ?? '').trim();
    const last = (p.lastName ?? '').trim();
    const full = `${first} ${last}`.trim();
    return (full || p.name || '').toLowerCase();
  }
}

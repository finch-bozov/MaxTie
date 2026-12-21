import { Component, OnInit } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { NgFor, NgIf, AsyncPipe } from '@angular/common';
import { BehaviorSubject, Observable, combineLatest, map, startWith } from 'rxjs';
import { PlayerService } from '../../core/services/player.service';
import { Player } from '../../core/models/models';

interface PlayerPage {
  items: Player[];
  total: number;
}

@Component({
  selector: 'app-player-list',
  standalone: true,
  imports: [MatCardModule, MatIconModule, MatFormFieldModule, MatInputModule, MatPaginatorModule,
    ReactiveFormsModule, NgFor, NgIf, AsyncPipe, RouterLink],
  templateUrl: './player-list.component.html',
  styleUrls: ['./player-list.component.scss']
})
export class PlayerListComponent implements OnInit {
  searchCtrl = new FormControl('');
  pageSize = 24;
  pageIndex = 0;

  page$!: Observable<PlayerPage>;
  private paging$ = new BehaviorSubject<{ index: number; size: number }>({ index: 0, size: this.pageSize });

  constructor(private playerService: PlayerService) {}

  ngOnInit() {
    const all$ = this.playerService.list(0, 1000).pipe(map(p => p.content));
    const query$ = this.searchCtrl.valueChanges.pipe(startWith(''));

    this.page$ = combineLatest([all$, query$, this.paging$]).pipe(
      map(([players, q, paging]) => {
        const term = (q ?? '').toLowerCase().trim();
        const filtered = term
          ? players.filter(p =>
              p.name.toLowerCase().includes(term))
          : players;
        const sorted = [...filtered].sort((a, b) =>
          this.sortName(a).localeCompare(this.sortName(b), undefined, { sensitivity: 'base' })
        );
        const start = paging.index * paging.size;
        return { items: sorted.slice(start, start + paging.size), total: sorted.length };
      })
    );

    // Reset to first page whenever the search term changes.
    query$.subscribe(() => {
      if (this.pageIndex !== 0) {
        this.pageIndex = 0;
        this.paging$.next({ index: 0, size: this.pageSize });
      }
    });
  }

  onPage(e: PageEvent) {
    this.pageIndex = e.pageIndex;
    this.pageSize = e.pageSize;
    this.paging$.next({ index: e.pageIndex, size: e.pageSize });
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

import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { NgFor, NgIf, AsyncPipe } from '@angular/common';
import { Observable, map, catchError, of } from 'rxjs';
import { TeamService } from '../../core/services/team.service';
import { Team } from '../../core/models/models';

@Component({
  selector: 'app-team-list',
  standalone: true,
  imports: [MatCardModule, MatButtonModule, MatIconModule, MatButtonToggleModule, NgFor, NgIf, AsyncPipe, RouterLink],
  templateUrl: './team-list.component.html',
  styleUrls: ['./team-list.component.scss']
})
export class TeamListComponent implements OnInit {
  teams$!: Observable<Team[]>;
  error = '';
  view: 'grid' | 'list' = 'list';

  constructor(
    private teamService: TeamService,
    private route: ActivatedRoute,
    private router: Router
  ) {}

  setView(v: 'grid' | 'list') {
    this.view = v;
    this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { view: v === 'grid' ? 'grid' : null },
      queryParamsHandling: 'merge',
      replaceUrl: true,
    });
  }

  ngOnInit() {
    this.view = this.route.snapshot.queryParamMap.get('view') === 'grid' ? 'grid' : 'list';
    this.teams$ = this.teamService.list().pipe(
      map(p => p.content),
      catchError(err => {
        this.error = `Failed to load teams: ${err.status} ${err.statusText}`;
        return of([] as Team[]);
      })
    );
  }
}

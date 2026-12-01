import { Component, OnInit } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { NgFor, NgIf, AsyncPipe } from '@angular/common';
import { Observable, map, catchError, of } from 'rxjs';
import { TeamService } from '../../core/services/team.service';
import { Team } from '../../core/models/models';

@Component({
  selector: 'app-team-list',
  standalone: true,
  imports: [MatCardModule, MatButtonModule, MatIconModule, NgFor, NgIf, AsyncPipe, RouterLink],
  templateUrl: './team-list.component.html',
  styleUrls: ['./team-list.component.scss']
})
export class TeamListComponent implements OnInit {
  teams$!: Observable<Team[]>;
  error = '';

  constructor(private teamService: TeamService) {}

  ngOnInit() {
    this.teams$ = this.teamService.list().pipe(
      map(p => p.content),
      catchError(err => {
        this.error = `Failed to load teams: ${err.status} ${err.statusText}`;
        return of([] as Team[]);
      })
    );
  }
}

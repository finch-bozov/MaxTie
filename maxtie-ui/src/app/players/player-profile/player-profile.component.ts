import { Component, OnInit } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatChipsModule } from '@angular/material/chips';
import { MatIconModule } from '@angular/material/icon';
import { MatButtonModule } from '@angular/material/button';
import { MatDividerModule } from '@angular/material/divider';
import { NgFor, NgIf, AsyncPipe, DatePipe } from '@angular/common';
import { Observable } from 'rxjs';
import { PlayerService } from '../../core/services/player.service';
import { NavigationService } from '../../core/services/navigation.service';
import { Player, BootsPhoto } from '../../core/models/models';
import { positionIcon } from '../../core/utils/position-icon';
import { PlayerProfilePanelComponent } from '../player-profile-panel/player-profile-panel.component';

@Component({
  selector: 'app-player-profile',
  standalone: true,
  imports: [PlayerProfilePanelComponent, MatCardModule, MatChipsModule, MatIconModule, MatButtonModule, MatDividerModule,
    NgFor, NgIf, AsyncPipe, DatePipe],
  templateUrl: './player-profile.component.html',
  styleUrls: ['./player-profile.component.scss']
})
export class PlayerProfileComponent implements OnInit {
  positionIcon = positionIcon;
  player$!: Observable<Player>;
  bootsArchive: BootsPhoto[] = [];

  constructor(
    private route: ActivatedRoute,
    private playerService: PlayerService,
    public nav: NavigationService
  ) {}

  ngOnInit() {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    this.player$ = this.playerService.get(id);
    this.playerService.bootsArchiveFor(id).subscribe({
      next: list => this.bootsArchive = list,
      error: () => this.bootsArchive = [],
    });
  }
}

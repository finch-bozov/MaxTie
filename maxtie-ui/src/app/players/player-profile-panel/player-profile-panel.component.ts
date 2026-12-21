import { Component, Input } from '@angular/core';
import { MatCardModule } from '@angular/material/card';
import { MatTabsModule } from '@angular/material/tabs';
import { PlayerAttributesComponent } from '../player-attributes/player-attributes.component';
import { PlayerAchievementsComponent } from '../player-achievements/player-achievements.component';

/** Profile panel with selectable Attributes and Achievements tabs. */
@Component({
  selector: 'app-player-profile-panel',
  standalone: true,
  imports: [MatCardModule, MatTabsModule, PlayerAttributesComponent, PlayerAchievementsComponent],
  templateUrl: './player-profile-panel.component.html',
  styleUrls: ['./player-profile-panel.component.scss']
})
export class PlayerProfilePanelComponent {
  @Input({ required: true }) playerId!: number;
}

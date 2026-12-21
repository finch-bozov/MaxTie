import { Component, Input, OnChanges, signal } from '@angular/core';
import { NgClass, NgFor, NgIf, DatePipe } from '@angular/common';
import { MatIconModule } from '@angular/material/icon';
import { MatTooltipModule } from '@angular/material/tooltip';
import { PlayerService } from '../../core/services/player.service';
import { PlayerAchievements, Achievement } from '../../core/models/models';

/**
 * Player achievements as a grid. Every achievement is shown; locked ones are greyed,
 * earned ones are in full color. Hovering shows the earn condition and, when earned,
 * the date it was unlocked.
 */
@Component({
  selector: 'app-player-achievements',
  standalone: true,
  imports: [NgClass, NgFor, NgIf, MatIconModule, MatTooltipModule],
  providers: [DatePipe],
  templateUrl: './player-achievements.component.html',
  styleUrls: ['./player-achievements.component.scss']
})
export class PlayerAchievementsComponent implements OnChanges {
  @Input({ required: true }) playerId!: number;

  // Signal so the async HTTP result re-renders under OnPush change detection.
  data = signal<PlayerAchievements | undefined>(undefined);

  // Placeholder icons; to be refined later.
  private readonly icons: Record<string, string> = {
    ANCHOR: 'anchor', ARCHITECT: 'architecture', ARTIST: 'palette', BACKBONE: 'linear_scale',
    CATALYST: 'bolt', DEADEYE: 'center_focus_strong', ENGINE: 'settings', FINISHER: 'sports_soccer',
    GLADIATOR: 'shield_moon', GUARDIAN: 'security', HAWK: 'visibility', HUNTER: 'my_location',
    MAESTRO: 'auto_awesome', MARKSMAN: 'gps_fixed', POWERHOUSE: 'fitness_center', SENTINEL: 'verified_user',
    SHADOW: 'dark_mode', SNIPER: 'crisis_alert',
    GLOVE: 'back_hand', CAT: 'pets', SHIELD: 'shield', WALL: 'blocks',
    GOAL_MACHINE: 'sports_soccer', TEAM_PLAYER: 'handshake', KING: 'crown', DEFENSIVE_WALL: 'fort',
  };

  constructor(private playerService: PlayerService, private datePipe: DatePipe) {}

  ngOnChanges() {
    this.playerService.achievements(this.playerId).subscribe({
      next: d => this.data.set(d),
      error: () => this.data.set(undefined),
    });
  }

  icon(key: string): string {
    // Count achievements are keyed e.g. GOAL_MACHINE_GOLD; map by their family prefix.
    for (const family of ['GOAL_MACHINE', 'TEAM_PLAYER', 'KING', 'DEFENSIVE_WALL']) {
      if (key.startsWith(family)) return this.icons[family];
    }
    return this.icons[key] ?? 'emoji_events';
  }

  /** Tooltip text: the earn condition, plus the unlock date when earned. */
  tooltip(a: Achievement): string {
    if (a.earned && a.unlockedAt) {
      const when = this.datePipe.transform(a.unlockedAt, 'MMM d, y · HH:mm');
      return `${a.description}\nAchieved at: ${when}`;
    }
    return a.description;
  }

  earnedCount(d: PlayerAchievements): number {
    return d.achievements.filter(a => a.earned).length;
  }
}

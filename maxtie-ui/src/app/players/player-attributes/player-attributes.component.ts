import { Component, Input, OnChanges, signal } from '@angular/core';
import { NgClass, NgFor, NgIf, DecimalPipe } from '@angular/common';
import { PlayerService } from '../../core/services/player.service';
import { PlayerAttributes, PlayerAttribute } from '../../core/models/models';
import { ATTRIBUTE_MAX } from '../../core/utils/player-attributes';

/** OVR (0-100) and the detailed attributes (1-20) of a player, built from match feedback. */
@Component({
  selector: 'app-player-attributes',
  standalone: true,
  imports: [NgClass, NgFor, NgIf, DecimalPipe],
  templateUrl: './player-attributes.component.html',
  styleUrls: ['./player-attributes.component.scss']
})
export class PlayerAttributesComponent implements OnChanges {
  @Input({ required: true }) playerId!: number;

  // Signal so the async HTTP result re-renders under OnPush change detection.
  data = signal<PlayerAttributes | undefined>(undefined);

  constructor(private playerService: PlayerService) {}

  ngOnChanges() {
    this.playerService.attributes(this.playerId).subscribe({
      next: d => this.data.set(d),
      error: () => this.data.set(undefined),
    });
  }

  /** Bar fill (0-100%) for an attribute value. */
  pct(a: PlayerAttribute): number {
    return a.value == null ? 0 : (a.value / ATTRIBUTE_MAX) * 100;
  }

  /** Color band: low / mid / high. */
  band(a: PlayerAttribute): string {
    if (a.value == null) return 'none';
    return a.value >= 15 ? 'high' : a.value >= 8 ? 'mid' : 'low';
  }
}

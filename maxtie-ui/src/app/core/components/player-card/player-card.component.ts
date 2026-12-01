import { Component, EventEmitter, Input, Output } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { MatButtonModule } from '@angular/material/button';
import { NgIf } from '@angular/common';
import { Player } from '../../models/models';

/**
 * Compact player card: avatar, name (links to profile), average rating.
 * Optionally shows a remove button when [removable] is true.
 */
@Component({
  selector: 'app-player-card',
  standalone: true,
  imports: [MatCardModule, MatIconModule, MatButtonModule, NgIf, RouterLink],
  templateUrl: './player-card.component.html',
  styleUrls: ['./player-card.component.scss']
})
export class PlayerCardComponent {
  @Input({ required: true }) player!: Player;
  @Input() removable = false;
  @Output() remove = new EventEmitter<Player>();
}

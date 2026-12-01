import { Component, Inject } from '@angular/core';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatSelectModule } from '@angular/material/select';
import { MatInputModule } from '@angular/material/input';
import { MatChipsModule } from '@angular/material/chips';
import { FormsModule } from '@angular/forms';
import { NgFor, NgIf } from '@angular/common';
import { Event, EventTeam, Player } from '../../core/models/models';

export interface EditTeamsData {
  event: Event;
}

/** Per-team editable state used by the dialog. */
interface TeamEdit {
  eventTeamId: number;
  name: string;
  guestPlayers: string[];
  newGuest: string;
}

export interface SetTeamsPayload {
  eventTeamId: number;
  playerIds: number[];
  guestPlayers: string[];
}

@Component({
  selector: 'app-edit-teams-dialog',
  standalone: true,
  imports: [MatDialogModule, MatButtonModule, MatIconModule, MatFormFieldModule,
    MatSelectModule, MatInputModule, MatChipsModule, FormsModule, NgFor, NgIf],
  templateUrl: './edit-teams-dialog.component.html',
  styleUrls: ['./edit-teams-dialog.component.scss']
})
export class EditTeamsDialogComponent {
  teams: TeamEdit[] = [];
  players: Player[] = [];
  /** player id -> eventTeamId (0 = unassigned) */
  assignment: Record<number, number> = {};

  constructor(
    public ref: MatDialogRef<EditTeamsDialogComponent, SetTeamsPayload[]>,
    @Inject(MAT_DIALOG_DATA) public data: EditTeamsData
  ) {
    const event = data.event;
    this.players = event.players;

    this.teams = event.teams.map((t: EventTeam) => ({
      eventTeamId: t.id,
      name: t.name,
      guestPlayers: [...(t.guestPlayers ?? [])],
      newGuest: '',
    }));

    // Seed current assignments from the event's team rosters.
    for (const p of this.players) this.assignment[p.id] = 0;
    for (const t of event.teams) {
      for (const p of t.players) this.assignment[p.id] = t.id;
    }
  }

  addGuest(t: TeamEdit) {
    const name = (t.newGuest ?? '').trim();
    if (name && !t.guestPlayers.includes(name)) {
      t.guestPlayers.push(name);
    }
    t.newGuest = '';
  }

  removeGuest(t: TeamEdit, name: string) {
    t.guestPlayers = t.guestPlayers.filter(g => g !== name);
  }

  /** Registered players currently assigned to a team + all guest names. */
  totalAssigned(): number {
    const assigned = this.players.filter(p => this.assignment[p.id] && this.assignment[p.id] !== 0).length;
    const guests = this.teams.reduce((sum, t) => sum + t.guestPlayers.length, 0);
    return assigned + guests;
  }

  isOverCapacity(): boolean {
    return this.totalAssigned() > this.data.event.maxPlayers;
  }

  save() {
    if (this.isOverCapacity()) return;
    const payload: SetTeamsPayload[] = this.teams.map(t => ({
      eventTeamId: t.eventTeamId,
      playerIds: this.players
        .filter(p => this.assignment[p.id] === t.eventTeamId)
        .map(p => p.id),
      guestPlayers: t.guestPlayers,
    }));
    this.ref.close(payload);
  }
}

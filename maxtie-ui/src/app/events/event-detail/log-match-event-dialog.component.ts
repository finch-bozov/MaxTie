import { Component, Inject } from '@angular/core';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatIconModule } from '@angular/material/icon';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { NgFor, NgIf } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Event, EventTeam, MatchEventKind, MatchEventRequest } from '../../core/models/models';

export interface LogMatchEventDialogData {
  event: Event;
  kind: MatchEventKind;
  /** Teams in home-first order, as computed by the parent. */
  teams: EventTeam[];
}

/** A selectable participant option: a registered player (id) or a guest (name). */
interface Option {
  label: string;
  playerId?: number;
  guestName?: string;
}

/**
 * Fewest-clicks dialog to log one match event. The kind is fixed on open
 * (Goal / Substitution / Yellow Card / Red Card); the form shows only the slots
 * that kind needs. Participant options list each team's registered players plus
 * its guest names.
 */
@Component({
  selector: 'app-log-match-event-dialog',
  standalone: true,
  imports: [
    MatDialogModule, MatButtonModule, MatButtonToggleModule, MatIconModule,
    MatFormFieldModule, MatInputModule, MatSelectModule, NgFor, NgIf, FormsModule
  ],
  templateUrl: './log-match-event-dialog.component.html',
  styleUrls: ['./log-match-event-dialog.component.scss']
})
export class LogMatchEventDialogComponent {
  kind: MatchEventKind;
  minute?: number | null;

  /** Current team options, recomputed only when the team changes (not per CD). */
  options: Option[] = [];
  /** Secondary options = team options minus the primary selection (no self-pairing). */
  secondaryOptions: Option[] = [];

  private _teamId?: number;
  private _primaryKey?: string;
  private _secondaryKey?: string;

  constructor(
    public ref: MatDialogRef<LogMatchEventDialogComponent, MatchEventRequest>,
    @Inject(MAT_DIALOG_DATA) public data: LogMatchEventDialogData
  ) {
    this.kind = data.kind;
    // Default to the first (home) team for convenience.
    this.teamId = data.teams[0]?.id;
  }

  // Selected options encoded as "p:<id>" or "g:<name>" so a single select can
  // mix registered players and guests.
  get primaryKey(): string | undefined { return this._primaryKey; }
  set primaryKey(key: string | undefined) {
    this._primaryKey = key;
    // The same participant cannot fill both slots (scorer==assist / in==out).
    if (key && this._secondaryKey === key) this._secondaryKey = undefined;
    this.rebuildSecondaryOptions();
  }

  get secondaryKey(): string | undefined { return this._secondaryKey; }
  set secondaryKey(key: string | undefined) { this._secondaryKey = key; }

  /**
   * Bound to the team toggle. Setting it rebuilds the options list once (rather
   * than a getter returning a fresh array every change-detection cycle, which
   * can send mat-select into a change-detection loop and freeze the page).
   */
  get teamId(): number | undefined { return this._teamId; }
  set teamId(id: number | undefined) {
    if (id === this._teamId) return;
    this._teamId = id;
    this.rebuildOptions();
    // Clear selections that no longer belong to the new team.
    this._primaryKey = undefined;
    this._secondaryKey = undefined;
    this.rebuildSecondaryOptions();
  }

  private rebuildOptions() {
    const team = this.data.teams.find(t => t.id === this._teamId);
    if (!team) { this.options = []; return; }
    const players: Option[] = team.players.map(p => ({ label: p.name, playerId: p.id }));
    const guests: Option[] = (team.guestPlayers ?? []).map(g => ({ label: `${g} (guest)`, guestName: g }));
    this.options = [...players, ...guests];
  }

  /** Exclude the chosen primary participant so the same player can't fill both slots. */
  private rebuildSecondaryOptions() {
    this.secondaryOptions = this.options.filter(o => this.optKey(o) !== this._primaryKey);
  }

  get title(): string {
    switch (this.kind) {
      case 'Goal':         return 'Log goal';
      case 'Substitution': return 'Log substitution';
      case 'Yellow Card':  return 'Log yellow card';
      case 'Red Card':     return 'Log red card';
    }
  }

  get primaryLabel(): string {
    switch (this.kind) {
      case 'Goal':         return 'Scorer';
      case 'Substitution': return 'Player coming on';
      default:             return 'Player';
    }
  }

  get secondaryLabel(): string {
    return this.kind === 'Goal' ? 'Assist (optional)' : 'Player going off';
  }

  get showSecondary(): boolean {
    return this.kind === 'Goal' || this.kind === 'Substitution';
  }

  optKey(o: Option): string {
    return o.playerId != null ? `p:${o.playerId}` : `g:${o.guestName}`;
  }

  get canSubmit(): boolean {
    if (this.teamId == null || !this.primaryKey) return false;
    if (this.kind === 'Substitution' && !this.secondaryKey) return false;
    // Guard: the same participant must not fill both slots.
    if (this.secondaryKey && this.secondaryKey === this.primaryKey) return false;
    return true;
  }

  submit() {
    if (!this.canSubmit || this.teamId == null) return;
    const req: MatchEventRequest = {
      kind: this.kind,
      eventTeamId: this.teamId,
      minute: this.minute != null && this.minute > 0 ? this.minute : null,
      ...this.decode(this.primaryKey!, 'primary'),
      ...(this.secondaryKey ? this.decode(this.secondaryKey, 'secondary') : {}),
    };
    this.ref.close(req);
  }

  /** Decode "p:<id>" / "g:<name>" into the request's player/guest fields. */
  private decode(key: string, slot: 'primary' | 'secondary'): Partial<MatchEventRequest> {
    const [type, rest] = [key.charAt(0), key.slice(2)];
    if (type === 'p') {
      return slot === 'primary' ? { primaryPlayerId: Number(rest) } : { secondaryPlayerId: Number(rest) };
    }
    return slot === 'primary' ? { primaryGuestName: rest } : { secondaryGuestName: rest };
  }
}

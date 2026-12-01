import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Team, Player, Page } from '../models/models';

@Injectable({ providedIn: 'root' })
export class TeamService {
  private base = '/api/teams';

  constructor(private http: HttpClient) {}

  list(page = 0, size = 50) {
    return this.http.get<Page<Team>>(this.base, { params: { page, size } });
  }

  get(id: number) {
    return this.http.get<Team>(`${this.base}/${id}`);
  }

  create(payload: { name: string; logo?: string }) {
    return this.http.post<Team>(this.base, payload);
  }

  update(id: number, payload: { name?: string; logo?: string }) {
    return this.http.patch<Team>(`${this.base}/${id}`, payload);
  }

  delete(id: number) {
    return this.http.delete<void>(`${this.base}/${id}`);
  }

  /** Add a player to a team (owner/admin). Returns the updated team. */
  addPlayer(teamId: number, playerId: number) {
    return this.http.post<Team>(`${this.base}/${teamId}/players/${playerId}`, null);
  }

  /** Remove a player from a team (owner/admin). Returns the updated team. */
  removePlayer(teamId: number, playerId: number) {
    return this.http.delete<Team>(`${this.base}/${teamId}/players/${playerId}`);
  }

  /** Teams a given player is a member of (for multi-team conflict detection). */
  teamsByPlayer(playerId: number) {
    return this.http.get<Team[]>(`${this.base}/by-player/${playerId}`);
  }
}

import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Player, Page, BootsPhoto } from '../models/models';

@Injectable({ providedIn: 'root' })
export class PlayerService {
  private base = '/api/players';

  constructor(private http: HttpClient) {}

  me() {
    return this.http.get<Player>(`${this.base}/me`);
  }

  list(page = 0, size = 50) {
    return this.http.get<Page<Player>>(this.base, {
      params: { page, size }
    });
  }

  /** Paginated player list with an optional case-insensitive search. */
  search(query: string, page = 0, size = 10) {
    let params: { [k: string]: string | number } = { page, size };
    if (query && query.trim()) params['search'] = query.trim();
    return this.http.get<Page<Player>>(this.base, { params });
  }

  get(id: number) {
    return this.http.get<Player>(`${this.base}/${id}`);
  }

  /** Set the current user's football-boots photo (one per day). Returns the updated player. */
  setBootsPhoto(url: string) {
    return this.http.post<Player>(`${this.base}/me/boots`, { url });
  }

  /** The current user's boots-photo archive (history), newest first. */
  bootsArchive() {
    return this.http.get<BootsPhoto[]>(`${this.base}/me/boots`);
  }

  /** Any player's boots-photo archive (history), newest first. */
  bootsArchiveFor(id: number) {
    return this.http.get<BootsPhoto[]>(`${this.base}/${id}/boots`);
  }
}

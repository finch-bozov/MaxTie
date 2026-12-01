import { Injectable, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { tap } from 'rxjs';
import { Notification, Page } from '../models/models';

@Injectable({ providedIn: 'root' })
export class NotificationService {
  /** Unread badge count. Loaded once on page load, refreshed after actions. */
  unreadCount = signal(0);

  constructor(private http: HttpClient) {}

  /** The current user's feed (newest first). Fetched when the bell is opened. */
  list(page = 0, size = 20) {
    return this.http.get<Page<Notification>>('/api/notifications', {
      params: { page, size }
    });
  }

  /** Fetch the unread count and update the badge signal. */
  refreshUnreadCount() {
    return this.http.get<{ count: number }>('/api/notifications/unread-count').pipe(
      tap(res => this.unreadCount.set(res.count))
    );
  }

  markRead(id: number) {
    return this.http.post<void>(`/api/notifications/${id}/read`, null);
  }

  markAllRead() {
    return this.http.post<void>('/api/notifications/read-all', null).pipe(
      tap(() => this.unreadCount.set(0))
    );
  }
}

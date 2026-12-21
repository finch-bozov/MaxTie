import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Event, EventFilters, Page, Feedback, FeedbackRequest, FeedbackAggregate, MatchTimeline, MatchEvent, MatchEventRequest } from '../models/models';

@Injectable({ providedIn: 'root' })
export class EventService {
  private base = '/api/events';

  constructor(private http: HttpClient) {}

  list(filters: EventFilters = {}, page = 0, size = 10) {
    let params = new HttpParams().set('page', page).set('size', size).set('sort', 'datetime,asc');
    if (filters.status)        params = params.set('status', filters.status);
    if (filters.anyStatus)     params = params.set('anyStatus', true);
    if (filters.matchType)     params = params.set('matchType', filters.matchType);
    if (filters.dateFrom)      params = params.set('dateFrom', filters.dateFrom);
    if (filters.dateTo)        params = params.set('dateTo', filters.dateTo);
    if (filters.registeredFor) params = params.set('registeredFor', true);
    return this.http.get<Page<Event>>(this.base, { params });
  }

  get(id: number) {
    return this.http.get<Event>(`${this.base}/${id}`);
  }

  /** Past occurrences of this event's recurrence series, newest first (paginated). */
  seriesHistory(id: number, page = 0, size = 10) {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<Page<Event>>(`${this.base}/${id}/history`, { params });
  }

  /** Events the authenticated user is registered for. */
  mine() {
    return this.http.get<Event[]>(`${this.base}/mine`);
  }

  /** Finished events the user attended but hasn't submitted feedback for. */
  pendingFeedback() {
    return this.http.get<Event[]>(`${this.base}/pending-feedback`);
  }

  create(payload: object) {
    return this.http.post<Event>(this.base, payload);
  }

  update(id: number, payload: object) {
    return this.http.put<Event>(`${this.base}/${id}`, payload);
  }

  cancel(id: number, wholeSeries = false) {
    return this.http.post<void>(`${this.base}/${id}/cancel`, null, {
      params: new HttpParams().set('wholeSeries', wholeSeries)
    });
  }

  /** Reinstate a cancelled event (must still be in the future). */
  reinstate(id: number) {
    return this.http.post<Event>(`${this.base}/${id}/reinstate`, null);
  }

  /** Replace the full team composition (creator/admin only). */
  setTeams(id: number, teams: { eventTeamId: number; playerIds: number[]; guestPlayers: string[] }[]) {
    return this.http.put<Event>(`${this.base}/${id}/teams`, { teams });
  }

  submitFeedback(id: number, payload: FeedbackRequest) {
    return this.http.post<Feedback>(`${this.base}/${id}/feedback`, payload);
  }

  myFeedback(id: number) {
    return this.http.get<Feedback>(`${this.base}/${id}/feedback/me`);
  }

  /** Aggregate feedback summary for an event (creator/admin only). */
  feedbackAggregate(id: number) {
    return this.http.get<FeedbackAggregate>(`${this.base}/${id}/feedback/aggregate`);
  }

  /** Match timeline + manual/derived score for an event. */
  matchTimeline(id: number) {
    return this.http.get<MatchTimeline>(`${this.base}/${id}/match-events`);
  }

  /** Log a match event (creator/admin, Ongoing/Finished). */
  logMatchEvent(id: number, req: MatchEventRequest) {
    return this.http.post<MatchEvent>(`${this.base}/${id}/match-events`, req);
  }

  /** Delete a logged match event (creator/admin). */
  deleteMatchEvent(id: number, matchEventId: number) {
    return this.http.delete<void>(`${this.base}/${id}/match-events/${matchEventId}`);
  }

  /** Set or clear the manual result override (creator/admin). Blank clears it. */
  setResult(id: number, result: string | null) {
    return this.http.put<Event>(`${this.base}/${id}/result`, { result: result ?? '' });
  }

  register(id: number) {
    return this.http.post<void>(`${this.base}/${id}/register`, null);
  }

  /** Current user leaves an event they are registered for. */
  unregister(id: number) {
    return this.http.delete<void>(`${this.base}/${id}/register`);
  }

  removePlayer(eventId: number, playerId: number) {
    return this.http.delete<void>(`${this.base}/${eventId}/players/${playerId}`);
  }

  /** Promote a specific waitlisted player into the event (creator/admin only). */
  promoteWaitlist(eventId: number, playerId: number) {
    return this.http.post<Event>(`${this.base}/${eventId}/waitlist/${playerId}/promote`, null);
  }
}

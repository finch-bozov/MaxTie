import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { EnrollResult } from '../models/models';

@Injectable({ providedIn: 'root' })
export class InvitationService {
  constructor(private http: HttpClient) {}

  /** Invite individual players to an event. Returns how many invites were created. */
  invitePlayers(eventId: number, playerIds: number[]) {
    return this.http.post<{ invited: number }>(
      `/api/events/${eventId}/invitations`, { playerIds });
  }

  /** Invite every member of a team individually. Returns how many invites were created. */
  inviteTeam(eventId: number, teamId: number) {
    return this.http.post<{ invited: number }>(
      `/api/events/${eventId}/invitations/team/${teamId}`, null);
  }

  /** Accept an invitation. Returns the enrollment outcome. */
  accept(invitationId: number) {
    return this.http.post<{ result: EnrollResult }>(
      `/api/invitations/${invitationId}/accept`, null);
  }

  decline(invitationId: number) {
    return this.http.post<void>(`/api/invitations/${invitationId}/decline`, null);
  }
}

import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { EnrollResult, TeamAcceptResponse } from '../models/models';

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

  /** Invite players to a team (team owner/admin). Returns how many invites were created. */
  inviteToTeam(teamId: number, playerIds: number[]) {
    return this.http.post<{ invited: number }>(`/api/teams/${teamId}/invitations`, { playerIds });
  }

  /**
   * Accept a team invitation. Omit leaveOtherTeams on the first call; if the player is on
   * other teams the server answers NEEDS_DECISION and the player picks, then call again.
   */
  acceptTeamInvitation(id: number, leaveOtherTeams?: boolean) {
    return this.http.post<TeamAcceptResponse>(
      `/api/team-invitations/${id}/accept`,
      leaveOtherTeams === undefined ? null : { leaveOtherTeams });
  }

  declineTeamInvitation(id: number) {
    return this.http.post<void>(`/api/team-invitations/${id}/decline`, null);
  }
}

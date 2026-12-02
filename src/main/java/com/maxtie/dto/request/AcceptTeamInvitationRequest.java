package com.maxtie.dto.request;

/**
 * The invitee's decision when they are already on other teams:
 * {@code true} = leave the other teams, {@code false} = stay on all of them.
 * {@code null} = not decided yet.
 */
public record AcceptTeamInvitationRequest(Boolean leaveOtherTeams) {}

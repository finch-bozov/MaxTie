import { Component, OnInit, ViewChild } from '@angular/core';
import { Router } from '@angular/router';
import { MatIconModule } from '@angular/material/icon';
import { MatButtonModule } from '@angular/material/button';
import { MatBadgeModule } from '@angular/material/badge';
import { MatMenuModule, MatMenuTrigger } from '@angular/material/menu';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSnackBar } from '@angular/material/snack-bar';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { TeamJoinDialogComponent } from './team-join-dialog.component';
import { NgFor, NgIf, DatePipe } from '@angular/common';
import { Notification, EnrollResult } from '../../core/models/models';
import { NotificationService } from '../../core/services/notification.service';
import { TeamService } from '../../core/services/team.service';
import { InvitationService } from '../../core/services/invitation.service';

@Component({
  selector: 'app-notification-bell',
  standalone: true,
  imports: [
    MatIconModule, MatButtonModule, MatBadgeModule, MatMenuModule,
    MatProgressSpinnerModule, MatDialogModule, NgFor, NgIf, DatePipe
  ],
  templateUrl: './notification-bell.component.html',
  styleUrls: ['./notification-bell.component.scss']
})
export class NotificationBellComponent implements OnInit {
  @ViewChild(MatMenuTrigger) menuTrigger?: MatMenuTrigger;
  notifications: Notification[] = [];
  loading = false;

  constructor(
    public notificationService: NotificationService,
    private invitationService: InvitationService,
    private teamService: TeamService,
    private router: Router,
    private snack: MatSnackBar,
    private dialog: MatDialog
  ) {}

  ngOnInit() {
    // One lightweight count fetch on load for the badge. No background polling.
    this.notificationService.refreshUnreadCount().subscribe();
  }

  /** Fetch the feed when the bell opens (fetch-on-open, no polling). */
  onOpen() {
    this.loading = true;
    this.notificationService.list(0, 20).subscribe({
      next: page => {
        this.notifications = page.content;
        this.loading = false;
        // Opening the bell marks everything read and clears the badge.
        if (this.notificationService.unreadCount() > 0) {
          this.notificationService.markAllRead().subscribe();
        }
      },
      error: () => { this.loading = false; },
    });
  }

  /** Navigate to the related event's detail page and close the menu. */
  openEvent(n: Notification, ev?: Event) {
    ev?.stopPropagation();
    if (!n.invitation) return;
    this.menuTrigger?.closeMenu();
    this.router.navigate(['/app/events', n.invitation.eventId]);
  }

  accept(n: Notification, ev: MouseEvent) {
    ev.stopPropagation();
    if (!n.invitation) return;
    this.invitationService.accept(n.invitation.id).subscribe({
      next: res => { this.applyResponse(n, 'Accepted'); this.toast(this.acceptMessage(res.result)); },
      error: err => this.toastError(err),
    });
  }

  decline(n: Notification, ev: MouseEvent) {
    ev.stopPropagation();
    if (!n.invitation) return;
    this.invitationService.decline(n.invitation.id).subscribe({
      next: () => { this.applyResponse(n, 'Declined'); this.toast('Invitation declined'); },
      error: err => this.toastError(err),
    });
  }

  /** Navigate to the invited team's page and close the menu. */
  openTeam(n: Notification, ev?: Event) {
    ev?.stopPropagation();
    if (!n.teamInvitation) return;
    this.menuTrigger?.closeMenu();
    this.router.navigate(['/app/teams', n.teamInvitation.teamId]);
  }

  acceptTeam(n: Notification, ev: MouseEvent) {
    ev.stopPropagation();
    if (!n.teamInvitation) return;
    this.sendTeamAccept(n, undefined);
  }

  /** First call has no choice; if the server says NEEDS_DECISION we ask the invitee, then retry. */
  private sendTeamAccept(n: Notification, leaveOtherTeams: boolean | undefined) {
    const inv = n.teamInvitation!;
    this.invitationService.acceptTeamInvitation(inv.id, leaveOtherTeams).subscribe({
      next: res => {
        if (res.result === 'NEEDS_DECISION') {
          this.dialog.open(TeamJoinDialogComponent, {
            data: { targetTeamName: inv.teamName, otherTeams: res.otherTeams },
          }).afterClosed().subscribe(choice => {
            if (choice !== undefined) this.sendTeamAccept(n, choice);
          });
          return;
        }
        inv.status = 'Accepted';
        this.toast(res.result === 'ALREADY_IN' ? 'You are already in this team' : `You joined ${inv.teamName}`);
      },
      error: err => this.toastError(err),
    });
  }

  declineTeam(n: Notification, ev: MouseEvent) {
    ev.stopPropagation();
    if (!n.teamInvitation) return;
    this.invitationService.declineTeamInvitation(n.teamInvitation.id).subscribe({
      next: () => { n.teamInvitation!.status = 'Declined'; this.toast('Invitation declined'); },
      error: err => this.toastError(err),
    });
  }

  openRequestTeam(n: Notification, ev?: Event) {
    ev?.stopPropagation();
    if (!n.joinRequest) return;
    this.menuTrigger?.closeMenu();
    this.router.navigate(['/app/teams', n.joinRequest.teamId]);
  }

  /** Open the profile of the player who sent a team or event invitation. */
  openInviter(n: Notification, ev: Event) {
    ev.stopPropagation();
    const id = n.teamInvitation?.invitedById ?? n.invitation?.invitedById;
    if (id == null) return;
    this.menuTrigger?.closeMenu();
    this.router.navigate(['/app/players', id]);
  }

  /** Open the applicant's player profile. */
  openRequestPlayer(n: Notification, ev: Event) {
    ev.stopPropagation();
    if (!n.joinRequest) return;
    this.menuTrigger?.closeMenu();
    this.router.navigate(['/app/players', n.joinRequest.playerId]);
  }

  acceptRequest(n: Notification, ev: MouseEvent) {
    ev.stopPropagation();
    const r = n.joinRequest;
    if (!r) return;
    this.teamService.acceptJoinRequest(r.id).subscribe({
      next: () => { r.status = 'Accepted'; this.toast(`${r.playerName} joined ${r.teamName}`); },
      error: err => this.toastError(err),
    });
  }

  declineRequest(n: Notification, ev: MouseEvent) {
    ev.stopPropagation();
    const r = n.joinRequest;
    if (!r) return;
    this.teamService.declineJoinRequest(r.id).subscribe({
      next: () => { r.status = 'Declined'; this.toast('Request declined'); },
      error: err => this.toastError(err),
    });
  }

  private applyResponse(n: Notification, status: 'Accepted' | 'Declined') {
    if (n.invitation) n.invitation.status = status;
  }

  private acceptMessage(result: EnrollResult): string {
    switch (result) {
      case 'REGISTERED':  return 'You are registered for the match';
      case 'WAITLISTED':  return 'The match is full — you were added to the waitlist';
      case 'ALREADY_IN':  return 'You are already in this match';
    }
  }

  private toast(msg: string) {
    this.snack.open(msg, 'OK', { duration: 3000 });
  }

  private toastError(err: any) {
    this.snack.open(err?.error?.error ?? 'Action failed', 'Dismiss', { duration: 4000 });
  }
}

export type EventStatus = 'Will Be Played' | 'Cancelled' | 'Finished' | 'Ongoing';
export type RecurrenceType = 'None' | 'Daily' | 'Weekly' | 'BiWeekly' | 'Monthly';
export type MatchType = '6v6' | '9v9' | '10v10' | '11v11';
export type FeedbackType = 'Positive' | 'Negative';
export type PlayerRole = 'PLAYER' | 'ADMIN';

export type MatchVibe = 'Chill' | 'Intense' | 'Unplayable';
export type TeamBalance = 'Unbalanced' | 'Somewhat Balanced' | 'Well Balanced';

export interface PlayerStats {
  matchesPlayed: number;
  goals: number;
  assists: number;
  cleanSheets: number;
  yellowCards: number;
  redCards: number;
  subbedIn: number;
  subbedOut: number;
}

export interface Player {
  id: number;
  username: string;
  name: string;
  email?: string;
  firstName?: string;
  lastName?: string;
  age?: number;
  preferredPositions?: string[];
  region?: string;
  photo?: string;
  photoPosition?: string | null;
  footballBootsPhoto?: string | null;
  footballBootsPhotoPosition?: string | null;
  roles: PlayerRole[];
  averageRating?: number | null;
  ratingCount?: number;
  stats?: PlayerStats;
}

/** One entry in a player's football-boots photo archive. */
export interface BootsPhoto {
  id: number;
  url: string;
  setAt: string;
}

/** Detailed ratings keyed by attribute (e.g. FIRST_TOUCH), each 1..20. */
export type AttributeRatings = Record<string, number>;

export interface PlayerRatingInput {
  playerId: number;
  rating: number | null;
  noShow: boolean;
  attributes?: AttributeRatings;
}

export interface PlayerRatingOutput {
  playerId: number;
  playerName: string;
  rating: number | null;
  noShow: boolean;
  attributes?: AttributeRatings;
}

export interface PlayerAttribute {
  key: string;
  label: string;
  /** Average 1..20, null when nobody has rated it yet. */
  value: number | null;
  votes: number;
}

export interface PlayerAttributeGroup {
  category: string;
  attributes: PlayerAttribute[];
}

export interface PlayerAttributes {
  /** Overall 0..100, null until at least one attribute is rated. */
  overall: number | null;
  /** Goalkeeping rating 0..100 for GK players; null for outfielders. */
  gkRating: number | null;
  groups: PlayerAttributeGroup[];
}

export interface Achievement {
  key: string;
  label: string;
  description: string;
  earned: boolean;
  goalkeeping: boolean;
  /** ISO timestamp of first unlock; null if not earned. */
  unlockedAt: string | null;
}

export interface PlayerAchievements {
  achievements: Achievement[];
}

export interface Feedback {
  id: number;
  eventId: number;
  playerId: number;
  matchVibe: MatchVibe;
  teamBalance: TeamBalance;
  matchRating: number;
  wouldPlayAgain: boolean;
  mvpPlayerId?: number | null;
  ratings: PlayerRatingOutput[];
}

export interface FeedbackRequest {
  matchVibe: MatchVibe;
  teamBalance: TeamBalance;
  matchRating: number;
  wouldPlayAgain: boolean;
  mvpPlayerId?: number | null;
  ratings: PlayerRatingInput[];
}

export interface MvpTally {
  playerId: number;
  playerName: string;
  votes: number;
}

export interface PlayerRatingSummary {
  playerId: number;
  playerName: string;
  averageRating?: number | null;
  ratingCount: number;
  noShowCount: number;
}

export interface FeedbackAggregate {
  registeredPlayers: number;
  responseCount: number;
  averageMatchRating?: number | null;
  wouldPlayAgainPct?: number | null;
  matchVibeCounts: { [label: string]: number };
  teamBalanceCounts: { [label: string]: number };
  mvpLeaderboard: MvpTally[];
  playerRatings: PlayerRatingSummary[];
}

export type MatchEventKind = 'Goal' | 'Substitution' | 'Yellow Card' | 'Red Card';

export interface MatchEvent {
  id: number;
  kind: MatchEventKind;
  eventTeamId: number;
  eventTeamName: string;
  minute?: number | null;
  primaryPlayerId?: number | null;
  primaryLabel?: string | null;
  secondaryPlayerId?: number | null;
  secondaryLabel?: string | null;
}

/** Payload to log a match event. Each slot: a playerId OR a guestName. */
export interface MatchEventRequest {
  kind: MatchEventKind;
  eventTeamId: number;
  minute?: number | null;
  primaryPlayerId?: number | null;
  primaryGuestName?: string | null;
  secondaryPlayerId?: number | null;
  secondaryGuestName?: string | null;
}

export interface MatchTimeline {
  manualResult?: string | null;
  derivedScore?: string | null;
  events: MatchEvent[];
}

export interface Team {
  id: number;
  name: string;
  logo?: string;
  createdById?: number;
  /** When true, players can ask to join and the owner/admin accepts or declines. */
  openForApplications?: boolean;
  players: Player[];
}

export interface EventTeam {
  id: number;
  name: string;
  side: string;
  teamId?: number;
  players: Player[];
  guestPlayers: string[];
}

export interface Event {
  id: number;
  parentEventId?: number;
  createdById?: number;
  location: string;
  region?: string;
  mapsLink?: string;
  datetime: string;
  status: EventStatus;
  matchType: MatchType;
  maxPlayers: number;
  pitchPrice?: number;
  language?: string;
  recurrenceType: RecurrenceType;
  recurrenceUntil?: string;
  isOpen: boolean;
  waitlistEnabled: boolean;
  waitlistCount: number;
  result?: string;
  /** Goal-derived score "home-away"; null when no goals logged. */
  derivedResult?: string | null;
  feedback?: FeedbackType;
  players: Player[];
  waitlist: Player[];
  teams: EventTeam[];
}

export interface Page<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
}

export interface EventFilters {
  location?: string;
  matchType?: MatchType;
  dateFrom?: string;
  dateTo?: string;
  status?: EventStatus;
  /** When true (and no status), return events of every status. */
  anyStatus?: boolean;
  registeredFor?: boolean;
}

export type InvitationStatus = 'Pending' | 'Accepted' | 'Declined';
export type NotificationType = 'Event Invitation' | 'Team Invitation' | 'Team Join Request' | 'Team Join Result';

/** Enrollment outcome returned when accepting an invitation. */
export type EnrollResult = 'REGISTERED' | 'WAITLISTED' | 'ALREADY_IN';

export interface Invitation {
  id: number;
  eventId: number;
  eventLocation: string;
  eventDatetime: string;
  invitedById?: number | null;
  invitedByName?: string | null;
  status: InvitationStatus;
}

export interface TeamInvitation {
  id: number;
  teamId: number;
  teamName: string;
  invitedById?: number | null;
  invitedByName?: string | null;
  status: InvitationStatus;
}

/** Outcome of accepting a team invitation. NEEDS_DECISION = invitee is on other teams and must choose. */
export interface TeamAcceptResponse {
  result: 'JOINED' | 'ALREADY_IN' | 'NEEDS_DECISION';
  otherTeams: Team[];
}

export interface TeamJoinRequest {
  id: number;
  teamId: number;
  teamName: string;
  playerId: number;
  playerName: string;
  status: InvitationStatus;
}

export interface Notification {
  id: number;
  type: NotificationType;
  message: string;
  read: boolean;
  createdAt: string;
  invitation?: Invitation | null;
  teamInvitation?: TeamInvitation | null;
  joinRequest?: TeamJoinRequest | null;
}

import { Routes } from '@angular/router';
import { authGuard } from './core/guards/auth.guard';

export const routes: Routes = [
  { path: 'login',    loadComponent: () => import('./auth/login/login.component').then(m => m.LoginComponent) },
  { path: 'register', loadComponent: () => import('./auth/register/register.component').then(m => m.RegisterComponent) },
  {
    path: 'app',
    canActivate: [authGuard],
    loadComponent: () => import('./shell/shell.component').then(m => m.ShellComponent),
    children: [
      { path: 'dashboard', loadComponent: () => import('./dashboard/dashboard.component').then(m => m.DashboardComponent) },
      { path: 'profile', loadComponent: () => import('./profile/profile.component').then(m => m.ProfileComponent) },
      { path: 'players',     loadComponent: () => import('./players/player-list/player-list.component').then(m => m.PlayerListComponent) },
      { path: 'players/:id', loadComponent: () => import('./players/player-profile/player-profile.component').then(m => m.PlayerProfileComponent) },
      { path: 'events',          loadComponent: () => import('./events/event-list/event-list.component').then(m => m.EventListComponent) },
      { path: 'events/new',       loadComponent: () => import('./events/event-form/event-form.component').then(m => m.EventFormComponent) },
      { path: 'events/:id',       loadComponent: () => import('./events/event-detail/event-detail.component').then(m => m.EventDetailComponent) },
      { path: 'events/:id/edit',  loadComponent: () => import('./events/event-form/event-form.component').then(m => m.EventFormComponent) },
      { path: 'teams',          loadComponent: () => import('./teams/team-list/team-list.component').then(m => m.TeamListComponent) },
      { path: 'teams/new',       loadComponent: () => import('./teams/team-form/team-form.component').then(m => m.TeamFormComponent) },
      { path: 'teams/:id',       loadComponent: () => import('./teams/team-detail/team-detail.component').then(m => m.TeamDetailComponent) },
      { path: 'teams/:id/edit',  loadComponent: () => import('./teams/team-form/team-form.component').then(m => m.TeamFormComponent) },
      { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
    ]
  },
  { path: '**', redirectTo: 'login' }
];

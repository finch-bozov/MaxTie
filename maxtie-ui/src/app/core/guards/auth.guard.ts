import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../services/auth.service';

export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (auth.isLoggedIn() && !auth.isTokenExpired()) return true;
  if (auth.isLoggedIn()) auth.logout();
  return router.createUrlTree(['/login']);
};

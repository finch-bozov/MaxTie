import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { AuthService } from '../services/auth.service';
import { catchError, throwError } from 'rxjs';
import { Router } from '@angular/router';

export const jwtInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  const token = auth.getToken();

  const cloned = token
    ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
    : req;

  return next(cloned).pipe(
    catchError(err => {
      // Only a 401 means the session is unauthenticated (missing/expired/invalid
      // token) and the user must re-login. A 403 means the user IS authenticated
      // but is not permitted to perform that specific action (e.g. a non-admin
      // hitting an admin-only endpoint) — surface it as an error, do NOT log out.
      // Ignore 401s from login/register themselves (bad credentials).
      if (err.status === 401 && !req.url.includes('/api/auth/')) {
        auth.logout();
        router.navigate(['/login']);
      }
      return throwError(() => err);
    })
  );
};

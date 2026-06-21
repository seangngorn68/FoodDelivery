import { HttpInterceptorFn, HttpErrorResponse, HttpRequest } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, switchMap, throwError } from 'rxjs';
import { AuthService } from '../services/auth.service';

function addBearer(req: HttpRequest<unknown>, token: string): HttpRequest<unknown> {
  return req.clone({ setHeaders: { Authorization: `Bearer ${token}` } });
}

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const isAuthCall = req.url.includes('/api/auth/');

  const token = auth.getToken();
  const outgoing = token && !isAuthCall ? addBearer(req, token) : req;

  return next(outgoing).pipe(
    catchError((err: HttpErrorResponse) => {
      // Only attempt refresh on a real 401 from a protected endpoint.
      if (err.status === 401 && !isAuthCall && auth.getRefreshToken()) {
        return auth.refreshToken().pipe(
          switchMap(refreshed => next(addBearer(req, refreshed.accessToken))),
          catchError((refreshErr: HttpErrorResponse) => {
            // Only force-logout if the refresh token itself is rejected (401).
            // A 404 / 500 / network error means the refresh endpoint is unavailable —
            // don't kick the user out; let the original error surface instead.
            if (refreshErr.status === 401) {
              auth.logout();
            }
            return throwError(() => err);
          })
        );
      }
      // No refresh token available and we got a 401 — clear session.
      if (err.status === 401 && !isAuthCall && !auth.getRefreshToken()) {
        auth.logout();
      }
      return throwError(() => err);
    })
  );
};

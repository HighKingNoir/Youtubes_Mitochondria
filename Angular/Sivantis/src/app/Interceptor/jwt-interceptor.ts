import { HttpErrorResponse, HttpHandlerFn, HttpInterceptorFn, HttpRequest } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError, switchMap, filter, take, BehaviorSubject } from 'rxjs';
import { AlertService } from '../Services/Alert/alert-service';
import { AuthenticationService } from '../Services/Authentication/authentication-service';
import { environment } from '../../Environment/environment';

const ATHENA_URL = environment.BackendURL;

// State variables for the lock mechanism
let isRefreshing = false;
const refreshTokenSubject = new BehaviorSubject<string | null>(null);

export const jwtInterceptor: HttpInterceptorFn = (req, next) => {
  const router = inject(Router);
  const alertService = inject(AlertService);
  const authService = inject(AuthenticationService);
  const token = authService.getToken();

  const isInternal = req.url.startsWith(ATHENA_URL);
  const isAuthEndpoint = req.url.startsWith(ATHENA_URL + 'Authentication');

  // 1. Attach the token if available and going to our backend
  if (authService.isLoggedIn() && isInternal && !isAuthEndpoint) {
    req = addTokenHeader(req, token);
  }

  return next(req).pipe(
  catchError((error: HttpErrorResponse) => {
    // 1. Handle standard 401 Unauthorized
    if (error.status === 401 && !isAuthEndpoint) {
      return handle401Error(req, next, authService, alertService);
    }

    // 2. Safely extract error payload (whether it's an Object, raw JSON String, or plain text)
    let errorMessage: string | undefined;

    if (typeof error.error === 'string') {
      try {
        // Try parsing stringified JSON (triggered when responseType is 'text')
        const parsedError = JSON.parse(error.error);
        errorMessage = parsedError?.message || error.error;
      } catch {
        // Fallback to the raw string if it's not valid JSON
        errorMessage = error.error;
      }
    } else if (typeof error.error === 'object' && error.error !== null) {
      // Standard JSON response handling
      errorMessage = error.error.message;
    }

    // Fallback to HTTP status text or generic message
    const backendMessage = errorMessage || error.message || 'Unknown error';

    // 3. Handle 403 Forbidden
    if (error.status === 403 && isInternal) {
      alertService.addAlert(backendMessage, 'danger');
      router.navigateByUrl('/');
    }

    // 4. Throw the clean string message to subscribers
    return throwError(() => backendMessage);
  })
);
};

// Helper to attach the token
function addTokenHeader(req: HttpRequest<any>, token: string | null) {
  if (!token) return req;
  return req.clone({
    headers: req.headers.set('Authorization', `Bearer ${token}`)
  });
}

// Helper to handle the Queueing / Race Condition logic
function handle401Error(
  req: HttpRequest<any>,
  next: HttpHandlerFn,
  authService: AuthenticationService,
  alertService: AlertService
) {
  if (!isRefreshing) {
    isRefreshing = true;
    refreshTokenSubject.next(null); 

    return authService.refreshToken().pipe(
      switchMap((data) => {
        isRefreshing = false;
        authService.setToken(data.jwtToken);
        refreshTokenSubject.next(data.jwtToken);

        return next(addTokenHeader(req, data.jwtToken));
      }),
      catchError((refreshError) => {
        isRefreshing = false;
        authService.logOut();
        alertService.addAlert('Session expired. Please log in again.', 'danger');
        return throwError(() => refreshError);
      })
    );
  } else {
    // If a refresh is already in progress, wait for the subject to emit a new token
    return refreshTokenSubject.pipe(
      filter((token) => token !== null),
      take(1),
      switchMap((token) => {
        return next(addTokenHeader(req, token as string));
      })
    );
  }

};

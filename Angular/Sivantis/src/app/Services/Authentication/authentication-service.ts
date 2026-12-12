import { inject, Service } from '@angular/core';
import { BehaviorSubject, catchError, debounceTime, map, Observable, of, switchMap, tap } from 'rxjs';
import { environment } from '../../../Environment/environment';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { AsyncValidatorFn, AbstractControl, ValidationErrors } from '@angular/forms';

export interface ForgotPasswordPayload {
    username: string;
    newPassword: string | null
    secret: string
}

export interface GoogleLoginPayload {
    googleJWT: string;
    code: string;
}

export interface AuthenticationResponse {
    jwtToken: string;
    mfaEnabled: boolean;
    secretImageUri: string;
    newUser: boolean;
    invalidEmail: boolean;
    secret: string;
    email: string;
}

export interface LoginRequestPayload {
    username: string;
    password: string;
    code: string;
    recaptchaToken: string
}

export interface SignUpRequestPayload {
    email: string;
    username: string;
    password: string;
    recaptchaToken: string
}

const ATHENA_URL = environment.BackendURL + "Authentication";

@Service()
export class AuthenticationService {

    private httpClient = inject(HttpClient);
    private router = inject(Router);

    private tokenSubject = new BehaviorSubject<string | null>(null);
    public token$ = this.tokenSubject.asObservable();

    public isLoggedInProfile$ = this.token$.pipe(
        map(token => !!token && token.trim().length > 0)
    );
   
    private redirectList: string[] = [
        '/',
        '/Innovations',
        '/Inventions',
        '/ShortFilms',
        '/UpcomingReleases',
        '/MostHyped',
        '/Movies',
        '/Sports',
        '/Search',
        '/Channels',
        '/LeaderBoard',
        '/Concerts',
        '/Subscriptions/Channels'
    ];

    public checkInitialAuth(): Observable<boolean> {
    return this.refreshToken().pipe(
        map(() => true),  
        catchError(() => {
            this.tokenSubject.next(null);
            return of(false);
        })
    );
}

    public setToken(token: string): void {
        this.tokenSubject.next(token); 
    }

    public getToken(): string | null {
        return this.tokenSubject.value;
    }

    public isLoggedIn(): boolean {
        return !!this.tokenSubject.value;
    }

    logOut() {
    // 1. Send request to backend to purge the HttpOnly cookie
    this.httpClient.post(`${ATHENA_URL}/Logout`, {}, { withCredentials: true }).subscribe({
        next: () => this.performClientCleanup(),
        error: () => this.performClientCleanup() 
    });
}

private performClientCleanup() {
    window.localStorage.clear();
    window.sessionStorage.clear();
    this.tokenSubject.next(null);

    const currentUrl = this.router.url;
    const trimmedUrl = this.trimUrl(currentUrl);

    if (
        !this.redirectList.includes(trimmedUrl) &&
        !trimmedUrl.startsWith("/Buy") &&
        !trimmedUrl.startsWith("/Auction") &&
        !trimmedUrl.startsWith("/Channel")
    ) {
        this.router.navigate(['']);
    } else {
        const urlTree = this.router.parseUrl(currentUrl);
        const primarySegments = urlTree.root.children['primary']?.segments;
        const targetPath = primarySegments
            ? primarySegments.map(segment => segment.path).join('/')
            : '';

        this.router.navigate(
            [targetPath],
            { queryParams: urlTree.queryParams }
        );
    }
}

    forgotPassword(forgotPasswordPayload: ForgotPasswordPayload): Observable<any> {
        return this.httpClient.put<AuthenticationResponse>(
            `${ATHENA_URL}/ForgotPassword`,
            forgotPasswordPayload
        );
    }

    googleLogin(googleLoginPayload: GoogleLoginPayload): Observable<any> {
        return this.httpClient.post<AuthenticationResponse>(
            `${ATHENA_URL}/GoogleLogin`,
            googleLoginPayload,
            { withCredentials: true }
        );
    }

    login(LoginRequestPayload: LoginRequestPayload): Observable<any> {
        return this.httpClient.post<AuthenticationResponse>(
            `${ATHENA_URL}/Login`,
            LoginRequestPayload,
            { withCredentials: true }
        );
    }

    public refreshToken(): Observable<AuthenticationResponse> {
        return this.httpClient.post<AuthenticationResponse>(
            `${ATHENA_URL}/Refresh`,
            {},
            { withCredentials: true } // Crucial: Tells browser to send the HttpOnly cookie
        ).pipe(
            tap(response => {
                this.setToken(response.jwtToken);
            })
        );
    }

   enableUser(secret: string): Observable<any> {
        return this.httpClient.post(
            `${ATHENA_URL}/AccountVerified/${secret}`,
            null
        );
    }

    resendActivationEmail(email: string): Observable<any> {
        return this.httpClient.get(
            `${ATHENA_URL}/ResendActivationEmail/${email}`,
            { responseType: "text" }
        );
    }

    resendForgotPasswordEmail(email: string): Observable<any> {
        return this.httpClient.get(
            `${ATHENA_URL}/ResendForgotPasswordEmail/${email}`,
            { responseType: "text" }
        );
    }

    signup(SignUpRequestPayload: SignUpRequestPayload): Observable<any> {
        return this.httpClient.post(
            `${ATHENA_URL}/Register`,
            SignUpRequestPayload,
            { responseType: 'text' }
        );
    }


validateEmailAvailability(): AsyncValidatorFn {
    return (control: AbstractControl): Observable<ValidationErrors | null> => {
      return control.valueChanges.pipe(
        debounceTime(300),
        switchMap((email: string) => {
          if (!email || email === '') {
            return of(null);
          }
          return this.httpClient.get(`${ATHENA_URL}/Exist/Email/${email}`).pipe(
            map((notAvailable) => {
              if (notAvailable) {
                control.setErrors({ emailTaken: true });
                return of({ emailTaken: true });
              } else {
                return of(null);
              }
            }),
            catchError(() => of(null))
          );
        })
      );
    };
  }

  validateUsernameAvailability(): AsyncValidatorFn {
    return (control: AbstractControl): Observable<ValidationErrors | null> => {
      return control.valueChanges.pipe(
        debounceTime(500),
        switchMap((username: string) => {
          if (!username || username === '') {
            return of(null);
          }
          return this.httpClient.get(`${ATHENA_URL}/Exist/Username/${username}`).pipe(
            map((notAvailable) => {
              if (notAvailable) {
                control.setErrors({ usernameTaken: true });
                return of({ usernameTaken: true });
              } else {
                return of(null);
              }
            }),
            catchError(() => of(null))
          );
        })
      );
    };
  }

    private trimUrl(url: string): string {
        const urlTree = this.router.parseUrl(url);
        const primarySegmentGroup = urlTree.root.children['primary'];

        if (primarySegmentGroup?.segments) {
            const primarySegmentPath = primarySegmentGroup.segments
                .map(segment => segment.path)
                .join('/');
            return `/${primarySegmentPath}`;
        }
        return url;
    }
}

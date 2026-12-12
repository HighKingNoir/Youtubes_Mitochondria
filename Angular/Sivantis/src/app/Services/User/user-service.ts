import { inject, Service } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { BehaviorSubject, Observable, of, switchMap, tap } from 'rxjs';
import { AuthenticationService } from '../Authentication/authentication-service';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../Environment/environment';

export interface User {
    userId: string;
    email: string;
    username: string;
    personalWallet: string | null;
    allowedDevelopingVideos: number;
    role: string;
    broughtMasterPass: boolean;
    broughtArchonPass:boolean;
    mfaEnabled: boolean;
    totalHype: number;
    rank: number;
    nextWalletChangeTime: string;
    contentCreator: boolean;
    videosPosted: number;
}

export interface PersonalWalletPayload {
    personalWallet: string;
    code: string
}

export interface ChangeEmailRequestPayload {
    currentEmailVerificationCode: string
    newEmailVerificationCode: string
    code: string
}

export interface UsernameChangePayload {
    username: string
    code: string
}

export interface PasswordChangePayload {
    currentPassword: string
    newPassword: string
    code: string
}


const ATHENA_URL = environment.BackendURL + "User";

@Service()
export class UserService {
    private httpClient = inject(HttpClient);
    private authService = inject(AuthenticationService);
    private DefaultUser: User = {
        userId: '',
        email: '',
        username: '',
        personalWallet: null,
        allowedDevelopingVideos: 0,
        role: "USER",
        broughtMasterPass: false,
        broughtArchonPass: false,
        mfaEnabled: false,
        totalHype: 0,
        rank: 0,
        nextWalletChangeTime: '',
        contentCreator: false,
        videosPosted: 0,
    };
    isLoggedIn = toSignal(this.authService.isLoggedInProfile$, { requireSync: true });

    private userSubject = new BehaviorSubject<User>(this.DefaultUser);
    userProfile$ = this.userSubject.asObservable();

    private getUser = toSignal(
        toObservable(this.isLoggedIn).pipe(
            switchMap((loggedIn) => {
                if (loggedIn) {
                    return this.httpClient.get<User>(ATHENA_URL).pipe(
                        tap((user: User) => this.userSubject.next(user))
                    );
                } else {
                    this.userSubject.next(this.DefaultUser);
                    return of(this.DefaultUser);
                }
            })
        ),
        { initialValue: this.DefaultUser }
    );

    getRole(): string{
        const currentUser = this.userSubject.getValue();
        return currentUser.role;
    }

    setArchonPassTrue() {
        const currentUser = this.userSubject.getValue();
  
        if (currentUser) {
            const updatedUser = { 
            ...currentUser, 
            broughtArchonPass: true 
            };
            
            this.userSubject.next(updatedUser);
        }

    }

    setMasterPassTrue() {
        const currentUser = this.userSubject.getValue();
  
        if (currentUser) {
            const updatedUser = { 
            ...currentUser, 
            broughtMasterPass: true 
            };
            
            this.userSubject.next(updatedUser);
        }
    }

    setUsername(username: string){
        const currentUser = this.userSubject.getValue();
  
        if (currentUser) {
            const updatedUser = { 
            ...currentUser, 
            username: username 
            };
            
            this.userSubject.next(updatedUser);
        }
    }

    setEmail(email: string) {
        const currentUser = this.userSubject.getValue();
  
        if (currentUser) {
            const updatedUser = { 
            ...currentUser, 
            email: email 
            };
            
            this.userSubject.next(updatedUser);
        }
    }

    setTFA(enabled: boolean) {
        const currentUser = this.userSubject.getValue();
  
        if (currentUser) {
            const updatedUser = { 
            ...currentUser, 
            mfaEnabled: enabled 
            };
            
            this.userSubject.next(updatedUser);
        }
    }

    setPersonalWallet(personalWallet: string){
        const currentUser = this.userSubject.getValue();
  
        if (currentUser) {
            const updatedUser = { 
            ...currentUser, 
            personalWallet: personalWallet 
            };
            
            this.userSubject.next(updatedUser);
        }
    }

    incrementVideosPosted() {
        const currentUser = this.userSubject.getValue();
  
        if (currentUser) {
            const updatedUser = { 
            ...currentUser, 
            videosPosted: currentUser.videosPosted + 1 
            };
            
            this.userSubject.next(updatedUser);
        }
    }

    deleteUser(code: string): Observable<any> {
        return this.httpClient.put(`${ATHENA_URL}/Delete`, null, { params: { code }, responseType: 'json' });
    }

    changeEmail(payload: ChangeEmailRequestPayload): Observable<any> {
        return this.httpClient.put(`${ATHENA_URL}/Change/Email`, payload, { responseType: 'json' });
    }

    changeEmailInitiation(newEmail: string): Observable<any> {
        return this.httpClient.put(`${ATHENA_URL}/Change/Email/Initiate/${newEmail}`, null, { responseType: 'text' });
    }

    changeUsername(payload: UsernameChangePayload): Observable<any> {
        return this.httpClient.put(`${ATHENA_URL}/Change/Username`, payload, { responseType: 'json' });
    }

    changePassword(payload: PasswordChangePayload): Observable<any> {
        return this.httpClient.put(`${ATHENA_URL}/Change/Password`, payload, { responseType: 'json' });
    }

    setUserPersonalWallet(payload: PersonalWalletPayload): Observable<any> {
        return this.httpClient.patch(`${ATHENA_URL}/PersonalWallet`, payload, { responseType: 'json' });
    }

    toggle2FA(code: string): Observable<any> {
        return this.httpClient.put(`${ATHENA_URL}/Toggle2FA`, null, { params: { code }, responseType: 'json' });
    }

    getAllActiveHype(): Observable<number> {
        return this.httpClient.get<number>(`${ATHENA_URL}/ActiveHype`);
    }
}

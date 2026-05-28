import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { BehaviorSubject, Observable, throwError } from 'rxjs';
import { catchError, tap } from 'rxjs/operators';
import { JwtResponse, RegisterRequest } from '../models/auth.model';

// All calls go exclusively through the Gateway (port 8082)
const GATEWAY   = 'http://localhost:8082';
const TOKEN_KEY = 'ia_token';
const REFRESH_KEY = 'ia_refresh_token';
const USER_KEY  = 'ia_user';

export interface LoginRequest {
  username: string;
  password: string;
}

@Injectable({ providedIn: 'root' })
export class AuthService {

  currentUser$ = new BehaviorSubject<JwtResponse | null>(this.getSavedUser());

  constructor(private http: HttpClient) {}

  // ─── LOGIN  (username + password → OAuth2 tokens, hidden from user) ──────
  login(credentials: LoginRequest): Observable<any> {
    return this.http
      .post<any>(`${GATEWAY}/api/v1/auth/login`, credentials)
      .pipe(
        tap(res => {
          this.saveToken(res.token);
          const user: JwtResponse = {
            token:    res.token,
            type:     'Bearer',
            id:       0,
            username: res.username,
            email:    '',
            roles:    [res.role]
          };
          this.saveUser(user);
          this.currentUser$.next(user);
        }),
        catchError(err => throwError(() => err))
      );
  }

  // ─── REGISTER ────────────────────────────────────────────────────────────
  register(data: RegisterRequest): Observable<any> {
    return this.http.post(`${GATEWAY}/api/v1/auth/register`, data);
  }

  // ─── REFRESH TOKEN ────────────────────────────────────────────────────────
  refreshToken(): Observable<any> {
    const refreshToken = localStorage.getItem(REFRESH_KEY);
    if (!refreshToken) {
      return throwError(() => new Error('No refresh token'));
    }
    return this.http
      .post<any>(`${GATEWAY}/api/v1/auth/refresh`, { refresh_token: refreshToken })
      .pipe(
        tap(res => {
          this.saveToken(res.access_token);
          if (res.refresh_token) {
            localStorage.setItem(REFRESH_KEY, res.refresh_token);
          }
          const user = this.getCurrentUser();
          if (user) {
            user.token = res.access_token;
            this.saveUser(user);
            this.currentUser$.next(user);
          }
        })
      );
  }

  // ─── LOGOUT ──────────────────────────────────────────────────────────────
  logout(): void {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(REFRESH_KEY);
    localStorage.removeItem(USER_KEY);
    this.currentUser$.next(null);
  }

  // ─── TOKEN ───────────────────────────────────────────────────────────────
  saveToken(token: string): void  { localStorage.setItem(TOKEN_KEY, token); }
  getToken(): string | null        { return localStorage.getItem(TOKEN_KEY); }
  removeToken(): void              { localStorage.removeItem(TOKEN_KEY); }

  // ─── USER ────────────────────────────────────────────────────────────────
  private saveUser(user: JwtResponse): void {
    localStorage.setItem(USER_KEY, JSON.stringify(user));
  }
  getCurrentUser(): JwtResponse | null { return this.currentUser$.getValue(); }
  getUser(): JwtResponse | null        { return this.getCurrentUser(); }

  private getSavedUser(): JwtResponse | null {
    const raw = localStorage.getItem(USER_KEY);
    return raw ? JSON.parse(raw) : null;
  }

  // ─── CHECKS ──────────────────────────────────────────────────────────────
  isLoggedIn(): boolean  { return !!this.getToken(); }

  isAdmin(): boolean {
    return this.getCurrentUser()?.roles?.includes('ROLE_ADMIN') ?? false;
  }

  isModerator(): boolean {
    const roles = this.getCurrentUser()?.roles ?? [];
    return roles.includes('ROLE_MODERATEUR') || roles.includes('ROLE_ADMIN');
  }
}

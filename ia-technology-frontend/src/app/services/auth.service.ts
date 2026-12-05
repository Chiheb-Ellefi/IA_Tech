import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { BehaviorSubject, Observable, throwError } from 'rxjs';
import { catchError, tap } from 'rxjs/operators';
import { JwtResponse, RegisterRequest } from '../models/auth.model';
import { environment } from '../../environments/environment';

// Auth endpoints live in the Spring Boot monolith (port 8082)
const AUTH_URL  = environment.authUrl;
const TOKEN_KEY = 'ia_token';
const USER_KEY  = 'ia_user';

export interface LoginRequest {
  email: string;
  password: string;
}

@Injectable({ providedIn: 'root' })
export class AuthService {

  currentUser$ = new BehaviorSubject<JwtResponse | null>(this.getSavedUser());

  constructor(private http: HttpClient) {}

  // ─── LOGIN  (email + password → JWT) ──────
  login(credentials: LoginRequest): Observable<any> {
    return this.http
      .post<any>(`${AUTH_URL}/login`, credentials)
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

  forgotPassword(email: string): Observable<{ message: string }> {
    return this.http.post<{ message: string }>(`${AUTH_URL}/forgot-password`, { email });
  }

  resetPassword(token: string, password: string): Observable<{ message: string }> {
    return this.http.post<{ message: string }>(`${AUTH_URL}/reset-password`, { token, password });
  }

  // ─── REGISTER ────────────────────────────────────────────────────────────
  register(data: RegisterRequest): Observable<any> {
    return this.http.post(`${AUTH_URL}/register`, data);
  }

  // ─── LOGOUT ──────────────────────────────────────────────────────────────
  logout(): void {
    localStorage.removeItem(TOKEN_KEY);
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

  private hasAny(...roles: string[]): boolean {
    const mine = this.getCurrentUser()?.roles ?? [];
    return roles.some(r => mine.includes(r));
  }

  /** Le super-administrateur a tous les droits de l'administrateur (§4.2). */
  isAdmin(): boolean { return this.hasAny('ROLE_ADMIN', 'ROLE_SUPER_ADMIN'); }

  isSuperAdmin(): boolean { return this.hasAny('ROLE_SUPER_ADMIN'); }

  isModerator(): boolean { return this.hasAny('ROLE_MODERATEUR', 'ROLE_ADMIN', 'ROLE_SUPER_ADMIN'); }

  isChercheur(): boolean { return this.hasAny('ROLE_CHERCHEUR'); }
}

import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { AuthResponse } from './models';

const API_URL = '/api';
const TOKEN_KEY = 'creditwise.accessToken';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  get token(): string | null {
    return localStorage.getItem(TOKEN_KEY);
  }

  login(usernameOrEmail: string, password: string): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${API_URL}/users/login`, { username: usernameOrEmail, password })
      .pipe(tap(response => localStorage.setItem(TOKEN_KEY, response.accessToken)));
  }

  register(username: string, email: string, password: string): Observable<unknown> {
    return this.http.post(`${API_URL}/users/register`, { username, email, password });
  }

  logout(): void {
    localStorage.removeItem(TOKEN_KEY);
    void this.router.navigate(['/auth']);
  }
}


import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { tap } from 'rxjs';
import {
  Api,
  LoginResponse,
  Role,
  TypeResponsable
} from '../api/api';

const TOKEN_KEY = 'oc_token';
const USER_KEY = 'oc_user';

type SessionUser = Pick<LoginResponse, 'role' | 'nomComplet' | 'typeResponsable'>;

@Injectable({ providedIn: 'root' })
export class AuthService {
  private api = inject(Api);
  private router = inject(Router);

  private _token = signal<string | null>(localStorage.getItem(TOKEN_KEY));
  private _user = signal<SessionUser | null>(this.readUser());

  readonly user = this._user.asReadonly();

  readonly role = computed<Role | null>(
    () => this._user()?.role ?? null
  );

  readonly typeResponsable = computed<TypeResponsable | null>(
    () => this._user()?.typeResponsable ?? null
  );

  get token(): string | null {
    return this._token();
  }

  isLoggedIn(): boolean {
    const t = this._token();

    if (!t) return false;

    const exp = this.expiry(t);

    return exp === null || exp * 1000 > Date.now();
  }

  hasRole(...roles: Role[]): boolean {
    const r = this.role();
    return !!r && roles.includes(r);
  }

  login(email: string, motDePasse: string) {
    return this.api.login(email, motDePasse).pipe(
      tap(res => {
        localStorage.setItem(TOKEN_KEY, res.token);

        const user: SessionUser = {
          role: res.role,
          nomComplet: res.nomComplet,
          typeResponsable: res.typeResponsable ?? null
        };

        localStorage.setItem(USER_KEY, JSON.stringify(user));

        this._token.set(res.token);
        this._user.set(user);
      })
    );
  }

  logout(redirect = true): void {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);

    this._token.set(null);
    this._user.set(null);

    if (redirect) {
      this.router.navigate(['/login']);
    }
  }

  homeFor(role: Role | null): string {
    switch (role) {
      case 'ADMINISTRATEUR':
        return '/admin';

      case 'RESPONSABLE':
        return '/';

      case 'AGRICULTEUR':
        return '/declarations';

      default:
        return '/';
    }
  }

  private readUser(): SessionUser | null {
    try {
      const raw = localStorage.getItem(USER_KEY);
      return raw ? JSON.parse(raw) as SessionUser : null;
    } catch {
      return null;
    }
  }

  private expiry(token: string): number | null {
    try {
      const payload = token.split('.')[1]
        .replace(/-/g, '+')
        .replace(/_/g, '/');

      const json = JSON.parse(atob(payload));

      return typeof json.exp === 'number' ? json.exp : null;
    } catch {
      return null;
    }
  }
}

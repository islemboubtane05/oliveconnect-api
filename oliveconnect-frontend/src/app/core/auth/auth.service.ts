
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { tap } from 'rxjs';
import {
  Api,
  LoginResponse,
  RegisterRequest,
  Role
} from '../api/api';

// Clés utilisées pour conserver les informations de session.
const TOKEN_KEY = 'oc_token';
const USER_KEY = 'oc_user';

/**
 * Informations utilisateur conservées après la connexion.
 *
 * typeResponsable est renvoyé par le backend dans AuthResponse.
 * Il n'est pas demandé dans le formulaire de connexion.
 */
type SessionUser = Pick<
  LoginResponse,
  'role' | 'nomComplet' | 'typeResponsable'
>;

@Injectable({ providedIn: 'root' })
export class AuthService {

  // Services nécessaires à l'authentification et à la navigation.
  private api = inject(Api);
  private router = inject(Router);

  // Récupère le JWT éventuellement déjà enregistré dans le navigateur.
  private _token = signal<string | null>(
    localStorage.getItem(TOKEN_KEY)
  );

  // Recharge les informations utilisateur lors de l'initialisation du service.
  private _user = signal<SessionUser | null>(
    this.readUser()
  );

  // Expose les informations utilisateur en lecture seule.
  readonly user = this._user.asReadonly();

  // Récupère le rôle de l'utilisateur connecté.
  readonly role = computed<Role | null>(
    () => this._user()?.role ?? null
  );

  /**
   * Récupère le type du profil responsable.
   *
   * Cette valeur est null pour les agriculteurs et administrateurs.
   */
  readonly typeResponsable = computed(
    () => this._user()?.typeResponsable ?? null
  );

  // Permet aux autres services de récupérer le JWT.
  get token(): string | null {
    return this._token();
  }

  /**
   * Vérifie si une session existe et si le JWT n'est pas expiré.
   */
  isLoggedIn(): boolean {
    const token = this._token();

    if (!token) {
      return false;
    }

    const exp = this.expiry(token);

    return exp === null || exp * 1000 > Date.now();
  }

  /**
   * Vérifie si l'utilisateur possède l'un des rôles demandés.
   */
  hasRole(...roles: Role[]): boolean {
    const currentRole = this.role();

    return !!currentRole && roles.includes(currentRole);
  }

  /**
   * Connecte l'utilisateur auprès du backend.
   *
   * Le backend vérifie les identifiants et renvoie :
   * - le JWT ;
   * - le rôle ;
   * - le nom complet ;
   * - le type de responsable si le rôle est RESPONSABLE.
   */
  login(email: string, motDePasse: string) {
    return this.api.login(email, motDePasse).pipe(
      tap((res: LoginResponse) => {

        // Enregistre le JWT retourné par le backend.
        localStorage.setItem(TOKEN_KEY, res.token);

        // Construit les informations de session.
        const user: SessionUser = {
          role: res.role,
          nomComplet: res.nomComplet,
          typeResponsable: res.typeResponsable ?? null
        };

        // Conserve les informations utilisateur pour les prochaines visites.
        localStorage.setItem(
          USER_KEY,
          JSON.stringify(user)
        );

        // Met à jour les signaux Angular pour actualiser l'interface.
        this._token.set(res.token);
        this._user.set(user);
      })
    );
  }

  /**
   * Inscrit un nouvel utilisateur.
   *
   * L'inscription actuelle du backend crée un compte AGRICULTEUR
   * avec le statut EN_ATTENTE. Elle ne connecte pas automatiquement
   * l'utilisateur.
   */
  register(request: RegisterRequest) {
    return this.api.register(request);
  }

  /**
   * Déconnecte l'utilisateur et supprime les informations de session.
   *
   * @param redirect Redirige vers la page de connexion si true.
   */
  logout(redirect = true): void {

    // Supprime les informations enregistrées dans le navigateur.
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);

    // Réinitialise les signaux Angular.
    this._token.set(null);
    this._user.set(null);

    // Retourne à la page de connexion si demandé.
    if (redirect) {
      this.router.navigate(['/login']);
    }
  }

  /**
   * Détermine la page d'accueil selon le rôle de l'utilisateur.
   */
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

  /**
   * Recharge les informations utilisateur depuis localStorage.
   *
   * La normalisation de typeResponsable permet de lire les anciennes
   * sessions qui ne contenaient pas encore cette propriété.
   */
  private readUser(): SessionUser | null {
    try {
      const raw = localStorage.getItem(USER_KEY);

      if (!raw) {
        return null;
      }

      const storedUser = JSON.parse(raw) as Partial<SessionUser>;

      return {
        role: storedUser.role as Role,
        nomComplet: storedUser.nomComplet as string,
        typeResponsable: storedUser.typeResponsable ?? null
      };

    } catch {
      // En cas de données invalides, aucune session utilisateur n'est chargée.
      return null;
    }
  }

  /**
   * Lit la date d'expiration (exp) contenue dans le JWT.
   *
   * La date d'expiration du JWT est exprimée en secondes.
   */
  private expiry(token: string): number | null {
    try {
      const payload = token.split('.')[1]
        .replace(/-/g, '+')
        .replace(/_/g, '/');

      const json = JSON.parse(atob(payload));

      return typeof json.exp === 'number'
        ? json.exp
        : null;

    } catch {
      // Si le token est invalide ou illisible, aucune expiration n'est extraite.
      return null;
    }
  }
}

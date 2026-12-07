
import { Component, OnInit, OnDestroy } from '@angular/core';
import {
  Router,
  NavigationEnd,
  RouterOutlet,
  RouterLink,
  RouterLinkActive
} from '@angular/router';
import { CommonModule } from '@angular/common';
import { Subscription, filter } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';

@Component({
  selector: 'app-layout',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, CommonModule],
  template: `
    <div class="promo" *ngIf="!isLoggedIn">
      <svg class="leafmark" viewBox="0 0 26 14" width="18" height="10" aria-hidden="true">
        <use href="#leaf" transform="translate(0 7)"/>
      </svg>
      <a routerLink="/login">
        La campagne de récolte est ouverte : déclarez vos vergers
      </a>
      <svg class="leafmark" viewBox="0 0 26 14" width="18" height="10" aria-hidden="true">
        <use href="#leaf" transform="translate(0 7)"/>
      </svg>
    </div>

    <header class="navbar">
      <div class="navbar-container">

        <!-- Logo -->
        <a routerLink="/" class="brand" (click)="menuOpen = false">
          <svg class="logo" viewBox="0 0 40 34" width="38" height="32"
               aria-hidden="true" focusable="false">
            <path d="M5 24Q14.3 14 27.5 11"
                  fill="none" stroke="#6b4a32"
                  stroke-width="1.6" stroke-linecap="round"/>
            <use href="#leaf" transform="translate(14.5 16.2) rotate(7.2) scale(0.5)"/>
            <use href="#leafL" transform="translate(20.7 13.1) rotate(-61.4) scale(0.5)"/>
            <use href="#leafD" transform="translate(27.5 11) rotate(33.3) scale(0.6)"/>
            <use href="#leaf" transform="translate(27.5 11) rotate(-12.9) scale(0.6)"/>
            <use href="#oliveB" transform="translate(20 26) rotate(0) scale(1.1)"/>
            <use href="#olive" transform="translate(12 28) rotate(0) scale(0.9)"/>
          </svg>
          <span class="brand-text">OliveConnect</span>
        </a>

        <!-- Menu mobile -->
        <button
          class="burger"
          type="button"
          *ngIf="isLoggedIn"
          [attr.aria-expanded]="menuOpen"
          aria-controls="main-nav"
          aria-label="Menu"
          (click)="menuOpen = !menuOpen">
          <span></span>
          <span></span>
          <span></span>
        </button>

        <!-- Navigation selon le rôle -->
        <nav
          id="main-nav"
          class="nav-links"
          [class.open]="menuOpen"
          *ngIf="isLoggedIn"
          aria-label="Navigation principale">

          <!-- Carte : tous les utilisateurs connectés -->
          <a
            routerLink="/carte"
            routerLinkActive="active"
            (click)="menuOpen = false">
            La carte
          </a>

          <!-- Agriculteur et responsable collecte -->
          <a
            *ngIf="hasRole(['AGRICULTEUR', 'RESPONSABLE_COLLECTE']) || isAdmin"
            routerLink="/declarations"
            routerLinkActive="active"
            (click)="menuOpen = false">
            Récoltes
          </a>

          <!-- Ressources : logistique et collecte -->
          <a
            *ngIf="hasRole(['RESPONSABLE_LOGISTIQUE', 'RESPONSABLE_COLLECTE'])"
            routerLink="/ressources"
            routerLinkActive="active"
            (click)="menuOpen = false">
            Ressources
          </a>

          <!-- Analyses KPI -->
          <a
            *ngIf="hasRole(['RESPONSABLE_COLLECTE', 'RESPONSABLE_PRESSOIR']) || isAdmin"
            routerLink="/kpis"
            routerLinkActive="active"
            (click)="menuOpen = false">
            Analyses
          </a>

          <!-- Vergers -->
          <a
            *ngIf="hasRole(['AGRICULTEUR', 'RESPONSABLE_COLLECTE'])"
            routerLink="/vergers"
            routerLinkActive="active"
            (click)="menuOpen = false">
            Vergers
          </a>

          <!-- Tournées -->
          <a
            *ngIf="hasRole([
              'CHEF_EQUIPE',
              'RESPONSABLE_COLLECTE',
            ]) || isAdmin"
            routerLink="/tournees"
            routerLinkActive="active"
            (click)="menuOpen = false">
            Tournées
          </a>

          <!-- Notifications : tous les utilisateurs connectés -->
          <a
            routerLink="/notifications"
            routerLinkActive="active"
            (click)="menuOpen = false">
            Notifications
          </a>

          <!-- Administration -->
          <a
            *ngIf="isAdmin"
            routerLink="/admin"
            routerLinkActive="active"
            (click)="menuOpen = false">
            Administration
          </a>

        </nav>

        <!-- Informations utilisateur -->
        <div class="navbar-actions">
          <ng-container *ngIf="isLoggedIn">

            <div class="user-profile">
              <span class="user-name">{{ userName }}</span>
              <span class="user-role">{{ userRole }}</span>
            </div>

            <button
              class="btn-logout"
              type="button"
              (click)="logout()">
              Déconnexion
            </button>

          </ng-container>

          <a
            *ngIf="!isLoggedIn"
            routerLink="/login"
            class="btn-login">
            Connexion
          </a>
        </div>

      </div>
    </header>

    <!-- Contenu des pages -->
    <main class="main-content" [class.bleed]="isHome">
      <router-outlet></router-outlet>
    </main>
  `,

  styles: [`
    :host {
      display: block;
    }

    .promo {
      display: flex;
      align-items: center;
      justify-content: center;
      gap: 12px;
      background: var(--sage-soft);
      border-bottom: var(--line);
      padding: 8px 20px;
      font-family: var(--font-display);
      font-style: italic;
      font-size: 1.05rem;
      text-align: center;
    }

    .promo a {
      text-decoration: none;
      color: var(--olive-deep);
    }

    .promo a:hover {
      text-decoration: underline;
      text-underline-offset: 4px;
      text-decoration-style: wavy;
    }

    .promo svg {
      flex: none;
    }

    .navbar {
      background: rgba(246, 239, 224, .94);
      backdrop-filter: blur(6px);
      border-bottom: var(--line);
      position: sticky;
      top: 0;
      z-index: 1000;
    }

    .navbar-container {
      max-width: var(--shell);
      margin: 0 auto;
      padding: 0 var(--gutter);
      height: 76px;
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 24px;
    }

    .brand {
      display: flex;
      align-items: center;
      gap: 10px;
      text-decoration: none;
    }

    .brand-text {
      font-family: var(--font-display);
      font-size: 1.85rem;
      line-height: 1;
      color: var(--olive-deep);
    }

    .nav-links {
      display: flex;
      gap: 8px;
      margin-left: auto;
    }

    .nav-links a {
      color: var(--ink);
      text-decoration: none;
      font-family: var(--font-display);
      font-style: italic;
      font-size: 1.2rem;
      padding: 4px 14px;
      position: relative;
      transition: color .2s;
    }

    .nav-links a:hover {
      color: var(--olive);
    }

    /* Soulignement ondulé pour la page active */
    .nav-links a.active::after {
      content: '';
      position: absolute;
      left: 10px;
      right: 10px;
      bottom: -4px;
      height: 8px;
      background: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 60 8' preserveAspectRatio='none'%3E%3Cpath d='M1 5C8 1 14 7 22 4S36 2 44 5 54 3 59 4' fill='none' stroke='%235a6b3a' stroke-width='1.6' stroke-linecap='round'/%3E%3C/svg%3E") center / 100% 100% no-repeat;
    }

    .navbar-actions {
      display: flex;
      align-items: center;
      gap: 16px;
    }

    .user-profile {
      display: flex;
      flex-direction: column;
      align-items: flex-end;
      line-height: 1.25;
    }

    .user-name {
      font-family: var(--font-display);
      font-size: 1.1rem;
      color: var(--olive-deep);
    }

    .user-role {
      font-family: var(--font-hand);
      font-size: 1.05rem;
      color: var(--muted);
    }

    .btn-logout,
    .btn-login {
      background: transparent;
      color: var(--olive-deep);
      border: 1.4px solid var(--olive-deep);
      padding: 7px 22px;
      border-radius: var(--hand-r);
      cursor: pointer;
      font-family: var(--font-display);
      font-style: italic;
      font-size: 1.1rem;
      text-decoration: none;
      transition: background-color .25s, color .25s, transform .25s;
    }

    .btn-logout:hover,
    .btn-login:hover {
      background: var(--olive);
      color: var(--paper-soft);
      transform: rotate(-1.5deg);
    }

    .main-content {
      padding: var(--gutter);
      max-width: 1400px;
      margin: 0 auto;
      width: 100%;
    }

    .main-content.bleed {
      padding: 0;
      max-width: none;
    }

    .burger {
      display: none;
      width: 44px;
      height: 44px;
      border: 1.4px solid var(--olive-deep);
      border-radius: 50% 46% 52% 48%;
      background: transparent;
      cursor: pointer;
      flex-direction: column;
      justify-content: center;
      align-items: center;
      gap: 4px;
      margin-left: auto;
    }

    .burger span {
      width: 17px;
      height: 1.5px;
      background: var(--ink);
      border-radius: 2px;
    }

    @media (max-width: 900px) {
      .burger {
        display: flex;
      }

      .nav-links {
        display: none;
        position: absolute;
        top: 100%;
        left: 0;
        right: 0;
        flex-direction: column;
        gap: 2px;
        background: var(--paper);
        border-bottom: var(--line);
        padding: 12px var(--gutter) 20px;
        margin: 0;
      }

      .nav-links.open {
        display: flex;
      }

      .nav-links a {
        padding: 10px 6px;
        font-size: 1.35rem;
      }

      .nav-links a.active::after {
        left: 4px;
        right: auto;
        width: 70px;
      }

      .user-profile {
        display: none;
      }

      .navbar-container {
        gap: 12px;
      }
    }
  `]
})
export class Layout implements OnInit, OnDestroy {

  isLoggedIn = false;
  isAdmin = false;
  isHome = false;
  menuOpen = false;

  userName = '';
  userRole = '';

  private sub?: Subscription;

  constructor(
    private authService: AuthService,
    private router: Router
  ) {}

  ngOnInit(): void {

    this.isLoggedIn = this.authService.isLoggedIn();

    const user = this.authService.user();

    if (user) {
      this.userName = user.nomComplet;

      // Pour un responsable, afficher son sous-rôle.
      this.userRole = user.typeResponsable ?? user.role;

      this.isAdmin = user.role === 'ADMINISTRATEUR';
    }

    // La page d'accueil prend toute la largeur.
    this.isHome = this.isHomeUrl(this.router.url);

    this.sub = this.router.events
      .pipe(
        filter((e): e is NavigationEnd => e instanceof NavigationEnd)
      )
      .subscribe(e => {
        this.isHome = this.isHomeUrl(e.urlAfterRedirects);
        this.menuOpen = false;
      });
  }

  ngOnDestroy(): void {
    this.sub?.unsubscribe();
  }

  private isHomeUrl(url: string): boolean {
    const path = url.split(/[?#]/)[0];
    return path === '/' || path === '';
  }

  // Vérifie le rôle principal ou le sous-rôle du responsable.
  hasRole(roles: string[]): boolean {

    const primaryRole = this.authService.role();
    const subtype = this.authService.typeResponsable();

    return (
      roles.includes(primaryRole ?? '') ||
      roles.includes(subtype ?? '')
    );
  }

  logout(): void {
    this.authService.logout();
  }
}

import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CommonModule } from '@angular/common';
import { AuthService } from '../../core/auth/auth.service';
import { Router, RouterLink } from '@angular/router';
import { OcTree } from '../../shared/art/oc-tree';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [FormsModule, CommonModule, RouterLink, OcTree],
  template: `
    <div class="login-page">

      <!-- Colonne illustrée -->
      <aside class="side">
        <a routerLink="/" class="back">← Retour à la carte des vergers</a>
        <div class="side__body">
          <p class="note">Coopérative de Sfax</p>
          <h2>De l'arbre <em>au pressoir.</em></h2>
          <p class="lede">Déclarez vos récoltes, suivez chaque étape et soyez prévenu à chaque décision.</p>
        </div>
        <oc-tree class="side__tree" />
      </aside>

      <!-- Carte de connexion -->
      <main class="panel">
        <div class="login-card">
          <h1>OliveConnect</h1>
          <p class="welcome">{{ mode === 'login' ? 'Ravi de vous revoir.' : 'Rejoignez la coopérative.' }}</p>

          <div *ngIf="error" class="alert alert-error" role="alert">
            {{ error }}
          </div>

          <div *ngIf="success" class="alert alert-ok" role="status">
            {{ success }}
          </div>

          <div class="tabs" role="tablist">
            <button
              class="tab-btn"
              [class.active]="mode === 'login'"
              (click)="mode = 'login'"
              role="tab"
              [attr.aria-selected]="mode === 'login'"
              type="button">
              Connexion
            </button>

            <button
              class="tab-btn"
              [class.active]="mode === 'register'"
              (click)="mode = 'register'"
              role="tab"
              [attr.aria-selected]="mode === 'register'"
              type="button">
              Inscription
            </button>
          </div>

          <!-- Formulaire de connexion -->
          <form
            *ngIf="mode === 'login'"
            (ngSubmit)="onLogin()">

            <div class="form-group">
              <label for="email">Email</label>
              <input
                id="email"
                [(ngModel)]="loginEmail"
                name="email"
                type="email"
                autocomplete="username"
                required>
            </div>

            <div class="form-group">
              <label for="password">Mot de passe</label>
              <input
                id="password"
                [(ngModel)]="loginPassword"
                name="password"
                type="password"
                autocomplete="current-password"
                required>
            </div>

            <button class="btn" type="submit">
              Se connecter
            </button>
          </form>

          <!-- Formulaire d'inscription d'un agriculteur -->
          <form
            *ngIf="mode === 'register'"
            (ngSubmit)="onRegister()">

            <div class="form-group">
              <label for="nom">Nom complet</label>
              <input
                id="nom"
                [(ngModel)]="regNom"
                name="nom"
                autocomplete="name"
                required>
            </div>

            <div class="form-group">
              <label for="registerEmail">Email</label>
              <input
                id="registerEmail"
                [(ngModel)]="regEmail"
                name="registerEmail"
                type="email"
                autocomplete="email"
                required>
            </div>

            <div class="form-group">
              <label for="region">Région</label>
              <input
                id="region"
                [(ngModel)]="regRegion"
                name="region">
            </div>

            <div class="form-group">
              <label for="registerPassword">Mot de passe</label>
              <input
                id="registerPassword"
                [(ngModel)]="regPassword"
                name="registerPassword"
                type="password"
                autocomplete="new-password"
                required>
            </div>

            <button class="btn" type="submit">
              Créer mon compte
            </button>
          </form>
        </div>
      </main>
    </div>
  `,
  styles: [`
    :host { display: block; }

    .login-page { display: grid; grid-template-columns: minmax(0, 5fr) minmax(0, 6fr); min-height: 100vh; background: var(--paper); }

    /* ---- Colonne illustrée ---- */
    .side { position: relative; background: var(--sage); display: flex; flex-direction: column; padding: clamp(24px, 4vw, 48px); overflow: hidden; }
    .side::after {
      content: ''; position: absolute; top: 0; bottom: 0; right: -1px; width: 46px;
      background: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 46 600' preserveAspectRatio='none'%3E%3Cpath d='M46 0C20 60 40 120 22 190S34 300 18 370 36 500 24 600H46Z' fill='%23f6efe0'/%3E%3C/svg%3E") right / 100% 100% no-repeat;
    }
    .back { font-family: var(--font-display); font-style: italic; font-size: 1.2rem; color: var(--olive-deep); text-decoration: none; align-self: flex-start; }
    .back:hover { text-decoration: underline wavy; text-underline-offset: 5px; }
    .side__body { margin-top: clamp(28px, 6vh, 72px); display: flex; flex-direction: column; gap: 12px; max-width: 30ch; }
    .side h2 { font-size: clamp(2.4rem, 4.4vw, 3.6rem); }
    .side h2 em { color: var(--olive-deep); }
    .lede { color: var(--ink-soft); font-size: 1.1rem; }
    .side__tree { margin-top: auto; width: min(100%, 380px); align-self: center; padding-top: 24px; }

    /* ---- Carte ---- */
    .panel { display: flex; justify-content: center; align-items: center; padding: clamp(24px, 4vw, 56px); }
    .login-card {
      width: 100%; max-width: 460px; background: var(--paper-soft);
      border: 1.4px solid rgba(107, 74, 50, .5); border-radius: 34px 24px 36px 22px / 24px 36px 22px 34px;
      padding: clamp(24px, 4vw, 40px); box-shadow: 0 28px 50px -34px rgba(58, 42, 28, .6);
    }
    h1 { font-size: clamp(2.4rem, 4.4vw, 3.2rem); color: var(--olive-deep); }
    .welcome { font-family: var(--font-hand); font-size: 1.7rem; color: var(--olive-line); margin: 2px 0 18px; }

    .tabs { display: flex; gap: 6px; border-bottom: 1.4px dashed rgba(107, 74, 50, .45); margin-bottom: 22px; }
    .tab-btn { flex: 1; background: none; border: 0; padding: 10px 12px; cursor: pointer; font-family: var(--font-display); font-style: italic; font-size: 1.35rem; color: var(--muted); border-radius: 18px 18px 0 0; transition: color .2s, background-color .2s; }
    .tab-btn:hover { color: var(--olive-deep); }
    .tab-btn.active { background: var(--sage-soft); color: var(--olive-deep); box-shadow: inset 0 -3px 0 var(--olive); }

    form { display: flex; flex-direction: column; gap: 16px; }
    .form-group { display: flex; flex-direction: column; gap: 6px; }
    label { font-family: var(--font-display); font-style: italic; font-size: 1.2rem; color: var(--ink-soft); }
    input {
      min-height: 52px; padding: 0 16px; font-family: var(--font-body); font-size: 1.02rem; color: var(--ink);
      border: 1.4px solid rgba(107, 74, 50, .6); border-radius: 16px 11px 15px 12px / 12px 16px 11px 15px; background: #fffdf6;
      transition: border-color .2s, box-shadow .2s;
    }
    input:focus { outline: none; border-color: var(--olive); box-shadow: 0 0 0 4px rgba(138, 154, 91, .28); }

    .btn {
      width: 100%; min-height: 54px; margin-top: 6px; background: var(--olive); color: var(--paper-soft); cursor: pointer;
      border: 1.5px solid var(--olive-deep); border-radius: 28px 20px 26px 18px / 20px 28px 18px 26px;
      font-family: var(--font-display); font-style: italic; font-size: 1.35rem; transition: background-color .2s, transform .2s;
    }
    .btn:hover { background: var(--olive-deep); transform: rotate(-.8deg) translateY(-1px); }

    .alert { padding: 11px 16px; margin-bottom: 16px; border-radius: 18px 12px 16px 12px / 12px 18px 12px 16px; font-weight: 500; }
    .alert-error { background: #f6ddd4; color: #8e2f20; border: 1px solid rgba(142, 47, 32, .35); }
    .alert-ok { background: #dbe5c0; color: #34421f; border: 1px solid rgba(63, 77, 44, .35); }

    @media (max-width: 860px) {
      .login-page { grid-template-columns: 1fr; }
      .side { padding-bottom: 8px; }
      .side::after { display: none; }
      .side__body { margin-top: 16px; }
      .side__tree { width: 200px; margin-top: 0; }
    }
  `]
})
export class Login {

  // Détermine le formulaire affiché : connexion ou inscription.
  mode: 'login' | 'register' = 'login';

  // Valeurs du formulaire de connexion.
  loginEmail = 'ahmed@olive.tn';
  loginPassword = 'Password123!';

  // Valeurs du formulaire d'inscription.
  regNom = '';
  regEmail = '';
  regRegion = 'Sfax Nord';
  regPassword = '';

  // Messages affichés à l'utilisateur.
  error = '';
  success = '';

  constructor(
    private authService: AuthService,
    private router: Router
  ) {}

  /**
   * Connecte l'utilisateur avec son email et son mot de passe.
   *
   * Le backend renvoie le rôle et, si nécessaire,
   * le type de responsable dans LoginResponse.
   */
  onLogin(): void {
    this.error = '';
    this.success = '';

    this.authService
      .login(this.loginEmail, this.loginPassword)
      .subscribe({
        next: () => {
          // Redirige l'utilisateur selon son rôle après connexion.
          const destination = this.authService.homeFor(
            this.authService.role()
          );

          this.router.navigate([destination]);
        },
        error: (err: any) => {
          // Affiche le message retourné par le backend si disponible.
          this.error =
            err?.error?.message ||
            err?.error ||
            err?.message ||
            'Échec de la connexion. Vérifiez vos identifiants.';
        }
      });
  }

  /**
   * Inscrit un nouvel agriculteur.
   *
   * Le backend attribue automatiquement le rôle AGRICULTEUR
   * et crée son profil avec le statut EN_ATTENTE.
   */
  onRegister(): void {
    this.error = '';
    this.success = '';

    const request = {
      nomComplet: this.regNom,
      email: this.regEmail,
      region: this.regRegion,
      motDePasse: this.regPassword
    };

    this.authService.register(request).subscribe({
      next: (res: string) => {
        // Le backend renvoie un message de confirmation.
        this.success = res || 'Inscription effectuée avec succès.';

        // Réinitialise les champs après une inscription réussie.
        this.regNom = '';
        this.regEmail = '';
        this.regRegion = 'Sfax Nord';
        this.regPassword = '';

        // L'utilisateur doit attendre l'activation de son compte.
        // On ne le connecte donc pas automatiquement.
      },
      error: (err: any) => {
        this.error =
          err?.error?.message ||
          err?.error ||
          err?.message ||
          'Échec de l’inscription. Vérifiez les informations saisies.';
      }
    });
  }
}

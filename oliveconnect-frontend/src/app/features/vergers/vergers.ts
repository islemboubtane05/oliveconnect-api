import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

import {
  Api,
  Verger,
  VergerRequest,
  MaturiteReportRequest,
  IndiceMaturite
} from '../../core/api/api';

import { AuthService } from '../../core/auth/auth.service';
import { UI_STYLES } from '../../shared/ui-styles';
import { OcBranch } from '../../shared/art/oc-branch';

@Component({
  selector: 'app-vergers',
  standalone: true,
  imports: [FormsModule, OcBranch],

  template: `
    <div class="page">

      <header class="page-head">
        <div>
          <p class="note">{{ canManage ? 'Mes parcelles' : 'Les parcelles' }}</p>
          <h1>Vergers</h1>
          <p class="sub">Consultez les vergers de la coopérative et suivez leur maturité.</p>
        </div>

        @if (canManage) {
          <button class="btn" type="button" (click)="openCreateForm()">Ajouter un verger</button>
        }
      </header>

      @if (error()) { <p class="banner error" role="alert">{{ error() }}</p> }
      @if (success()) { <p class="banner ok" role="status">{{ success() }}</p> }

      <!-- Création / modification -->
      @if (showForm()) {
        <section class="card form-card">
          <oc-branch class="deco" aria-hidden="true" />

          <h2>{{ editingId() ? 'Modifier le verger' : 'Nouveau verger' }}</h2>

          <form class="form" (ngSubmit)="saveVerger()" novalidate>
            <div class="grid">
              <label>
                Nom du verger
                <input type="text" name="nom" [(ngModel)]="form.nom" required />
              </label>

              <label>
                Zone
                <input type="text" name="zone" [(ngModel)]="form.zone" required />
              </label>

              <label>
                Variété
                <input type="text" name="variete" [(ngModel)]="form.variete" required />
              </label>

              <label>
                Latitude
                <input type="number" name="latitude" step="any" [(ngModel)]="form.latitude" required />
              </label>

              <label>
                Longitude
                <input type="number" name="longitude" step="any" [(ngModel)]="form.longitude" required />
              </label>
            </div>

            <div class="row">
              <button class="btn" type="submit" [disabled]="loading()">
                {{ loading() ? 'Enregistrement…' : 'Enregistrer' }}
              </button>
              <button class="btn outline" type="button" (click)="closeForm()">Annuler</button>
            </div>
          </form>
        </section>
      }

      <!-- Signalement de maturité -->
      @if (maturityVerger(); as mv) {
        <section class="card form-card">
          <oc-branch class="deco" aria-hidden="true" />

          <h2>Signaler la maturité</h2>
          <p class="sub">Verger : <b>{{ mv.nom }}</b></p>

          <form class="form" (ngSubmit)="reportMaturity()" novalidate>
            <label>
              Indice de maturité
              <select name="indice" [(ngModel)]="maturityForm.indice" required>
                <option [ngValue]="''" disabled>Sélectionner un indice</option>
                @for (option of maturityOptions; track option.value) {
                  <option [ngValue]="option.value">{{ option.label }}</option>
                }
              </select>
            </label>

            <label>
              Problème éventuel
              <textarea name="probleme" rows="3" placeholder="Description facultative"
                        [(ngModel)]="maturityForm.probleme"></textarea>
            </label>

            <div class="row">
              <button class="btn" type="submit" [disabled]="loading()">Envoyer le signalement</button>
              <button class="btn outline" type="button" (click)="maturityVerger.set(null)">Annuler</button>
            </div>
          </form>
        </section>
      }

      <!-- Liste -->
      <section class="card">
        <div class="list-head">
          <div class="title-count">
            <h2>Liste des vergers</h2>
            <span class="count">{{ vergers().length }}</span>
          </div>

          <button class="btn sm outline" type="button" (click)="loadVergers()" [disabled]="loading()">
            Actualiser
          </button>
        </div>

        <ul class="items">
          @for (v of vergers(); track v.id) {
            <li class="item">

              <div class="item__top">
                <div>
                  <h3>{{ v.nom }}</h3>
                  <p class="meta">
                    <b>{{ v.zone }}</b>
                    <span class="dotsep"></span>
                    {{ v.variete }}
                  </p>
                </div>

                <span class="badge">{{ statutLabel(v.statutRecolte) }}</span>
              </div>

              <p class="detail">
                Latitude <b>{{ v.latitude }}</b>
                <span class="gap"></span>
                Longitude <b>{{ v.longitude }}</b>
              </p>

              @if (canManage || canReportMaturity) {
                <div class="actions">

                  @if (deletingId() === v.id) {
                    <span class="ask">Supprimer ce verger ?</span>
                    <button class="btn sm danger" type="button" [disabled]="loading()" (click)="confirmDelete(v)">
                      Confirmer
                    </button>
                    <button class="btn sm outline" type="button" (click)="deletingId.set(null)">Annuler</button>
                  } @else {
                    @if (canManage) {
                      <button class="btn sm outline" type="button" (click)="openEditForm(v)">Modifier</button>
                      <button class="btn sm danger" type="button" (click)="deletingId.set(v.id)">Supprimer</button>
                    }
                    @if (canReportMaturity) {
                      <button class="btn sm" type="button" (click)="openMaturityForm(v)">Signaler la maturité</button>
                    }
                  }

                </div>
              }
            </li>
          } @empty {
            <li class="empty">{{ loading() ? 'Chargement…' : 'Aucun verger trouvé.' }}</li>
          }
        </ul>
      </section>
    </div>
  `,

  styles: [
    UI_STYLES,
    `
      /* ---- Messages ---- */
      .banner { padding: 12px 18px; border-radius: 18px 12px 16px 12px / 12px 18px 12px 16px; margin: 0; }
      .banner.error { background: #fbf1ec; border: 1.2px solid rgba(142, 47, 32, .4); }
      .banner.ok { background: var(--sage-soft); border: 1.2px solid rgba(63, 77, 44, .4); color: var(--olive-deep); font-weight: 600; }

      /* ---- Formulaires ---- */
      .form-card { position: relative; overflow: hidden; }
      .deco { position: absolute; top: -6px; right: -10px; width: 92px; opacity: .85; pointer-events: none; }
      .form { display: flex; flex-direction: column; gap: 18px; }
      .grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap: 16px; }
      textarea { padding: 12px 14px; font: inherit; font-style: normal; color: var(--ink); background: #fffdf6; resize: vertical;
        border: 1.4px solid rgba(107, 74, 50, .55); border-radius: 18px 12px 16px 12px / 12px 18px 12px 16px; }
      textarea:focus-visible { outline: 2px dashed var(--olive); outline-offset: 3px; }

      /* ---- Liste ---- */
      .list-head { display: flex; align-items: center; justify-content: space-between; gap: 12px; flex-wrap: wrap; margin-bottom: 4px; }
      .title-count { display: flex; align-items: center; gap: 12px; }
      .title-count h2 { margin-bottom: 0; }
      .count { min-width: 40px; height: 40px; padding: 0 12px; display: grid; place-items: center; border-radius: 50% 46% 52% 48%;
        background: var(--sage); border: 1.3px solid rgba(63, 77, 44, .45); font-family: var(--font-display); font-size: 1.4rem; color: var(--olive-deep); }

      .items { list-style: none; padding: 0; margin-top: 16px; display: grid; grid-template-columns: repeat(auto-fill, minmax(310px, 1fr)); gap: 16px; }
      .item { position: relative; display: flex; flex-direction: column; gap: 12px; padding: 18px 20px 18px 26px; background: #fffdf6;
        border: 1.3px solid rgba(107, 74, 50, .4); border-radius: 26px 18px 28px 16px / 18px 28px 16px 26px; }
      .item::before { content: ''; position: absolute; left: 10px; top: 18px; bottom: 18px; width: 5px; border-radius: 4px; background: var(--olive); }

      .item__top { display: flex; justify-content: space-between; align-items: flex-start; gap: 12px; flex-wrap: wrap; }
      h3 { font-size: 1.6rem; line-height: 1.1; }
      .meta { display: flex; align-items: center; gap: 10px; color: var(--ink-soft); margin-top: 4px; }
      .meta b { color: var(--olive-deep); font-weight: 600; }
      .dotsep { width: 5px; height: 5px; border-radius: 50%; background: var(--clay); }

      .detail { display: flex; flex-wrap: wrap; align-items: center; gap: 6px; padding: 10px 16px; margin: 0; background: var(--sage-soft);
        border-radius: 18px 12px 16px 12px / 12px 18px 12px 16px; font-size: .98rem; }
      .detail b { font-weight: 600; }
      .gap { width: 14px; }

      .actions { display: flex; gap: 10px; flex-wrap: wrap; align-items: center; padding-top: 12px; border-top: 1px dashed rgba(107, 74, 50, .4); }
      .ask { font-family: var(--font-display); font-style: italic; font-size: 1.1rem; color: #8e2f20; }

      li.empty { list-style: none; grid-column: 1 / -1; padding: 34px 8px; }
    `
  ]
})
export class Vergers implements OnInit {

  private api = inject(Api);
  private auth = inject(AuthService);

  /* =========================================================
     ÉTATS DE LA PAGE
     ========================================================= */

  vergers = signal<Verger[]>([]);
  loading = signal(false);
  error = signal('');
  success = signal('');

  // Formulaire de création et de modification.
  showForm = signal(false);
  editingId = signal<string | null>(null);
  form: VergerRequest = this.emptyForm();

  // Verger dont la suppression attend une confirmation.
  deletingId = signal<string | null>(null);

  // Valeurs exactes autorisées par l'enum IndiceMaturite du backend.
  maturityOptions: { value: IndiceMaturite; label: string }[] = [
    { value: 'IMMATURE', label: 'Immature' },
    { value: 'EN_COURS', label: 'En cours de maturation' },
    { value: 'OPTIMALE', label: 'Maturité optimale' },
    { value: 'DEPASSEE', label: 'Maturité dépassée' }
  ];

  // Verger concerné par le signalement de maturité.
  maturityVerger = signal<Verger | null>(null);

  maturityForm: { indice: IndiceMaturite | ''; probleme?: string } = {
    indice: '',
    probleme: ''
  };

  /* =========================================================
     DROITS
     ========================================================= */

  // Seul un agriculteur peut gérer ses vergers.
  get canManage(): boolean {
    return this.auth.role() === 'AGRICULTEUR';
  }

  // Le backend autorise l'agriculteur et le chef d'équipe
  // à signaler la maturité d'un verger.
  get canReportMaturity(): boolean {
    return this.auth.role() === 'AGRICULTEUR'
      || (
        this.auth.role() === 'RESPONSABLE'
        && this.auth.typeResponsable() === 'CHEF_EQUIPE'
      );
  }

  ngOnInit(): void {
    this.loadVergers();
  }

  /* =========================================================
     AFFICHAGE
     ========================================================= */

  // Rend le statut technique lisible (EN_COURS → En cours).
  statutLabel(statut?: string | null): string {
    if (!statut) return 'Non renseigné';
    const text = statut.replace(/_/g, ' ').toLowerCase();
    return text.charAt(0).toUpperCase() + text.slice(1);
  }

  private emptyForm(): VergerRequest {
    return { nom: '', zone: '', variete: '', longitude: 0, latitude: 0 };
  }

  /* =========================================================
     CHARGEMENT
     ========================================================= */

  loadVergers(): void {
    this.loading.set(true);
    this.error.set('');

    this.api.getVergers().subscribe({
      next: data => {
        this.vergers.set(data);
        this.loading.set(false);
      },
      error: err => {
        this.loading.set(false);
        this.error.set(this.getErrorMessage(err, 'Impossible de charger les vergers.'));
      }
    });
  }

  /* =========================================================
     CRÉATION / MODIFICATION
     ========================================================= */

  openCreateForm(): void {
    this.clearMessages();
    this.editingId.set(null);
    this.form = this.emptyForm();
    this.showForm.set(true);
  }

  openEditForm(verger: Verger): void {
    this.clearMessages();
    this.editingId.set(verger.id);

    this.form = {
      nom: verger.nom,
      zone: verger.zone,
      variete: verger.variete,
      longitude: verger.longitude,
      latitude: verger.latitude
    };

    this.showForm.set(true);
  }

  saveVerger(): void {
    if (!this.canManage || this.loading()) return;

    this.clearMessages();

    if (
      !this.form.nom.trim()
      || !this.form.zone.trim()
      || !this.form.variete.trim()
      || !Number.isFinite(Number(this.form.longitude))
      || !Number.isFinite(Number(this.form.latitude))
    ) {
      this.error.set('Veuillez remplir correctement tous les champs.');
      return;
    }

    const request: VergerRequest = {
      nom: this.form.nom.trim(),
      zone: this.form.zone.trim(),
      variete: this.form.variete.trim(),
      longitude: Number(this.form.longitude),
      latitude: Number(this.form.latitude)
    };

    const id = this.editingId();
    this.loading.set(true);

    const operation = id
      ? this.api.updateVerger(id, request)
      : this.api.createVerger(request);

    operation.subscribe({
      next: () => {
        this.loading.set(false);
        this.showForm.set(false);
        this.editingId.set(null);
        this.success.set(id ? 'Verger modifié avec succès.' : 'Verger créé avec succès.');
        this.loadVergers();
      },
      error: err => {
        this.loading.set(false);
        this.error.set(this.getErrorMessage(err, "Impossible d'enregistrer le verger."));
      }
    });
  }

  closeForm(): void {
    this.showForm.set(false);
    this.editingId.set(null);
    this.form = this.emptyForm();
  }

  /* =========================================================
     SUPPRESSION (confirmation dans la carte, sans fenêtre)
     ========================================================= */

  confirmDelete(verger: Verger): void {
    if (!this.canManage || this.loading()) return;

    this.clearMessages();
    this.loading.set(true);

    this.api.deleteVerger(verger.id).subscribe({
      next: () => {
        this.loading.set(false);
        this.deletingId.set(null);
        this.success.set('Verger supprimé avec succès.');
        this.loadVergers();
      },
      error: err => {
        this.loading.set(false);
        this.error.set(this.getErrorMessage(err, 'Impossible de supprimer le verger.'));
      }
    });
  }

  /* =========================================================
     SIGNALEMENT DE MATURITÉ
     ========================================================= */

  openMaturityForm(verger: Verger): void {
    this.clearMessages();
    this.maturityVerger.set(verger);
    this.maturityForm = { indice: '', probleme: '' };
  }

  reportMaturity(): void {
    const verger = this.maturityVerger();
    if (!this.canReportMaturity || !verger || this.loading()) return;

    this.clearMessages();

    if (!this.maturityForm.indice) {
      this.error.set('Veuillez sélectionner un indice de maturité.');
      return;
    }

    const request: MaturiteReportRequest = {
      indice: this.maturityForm.indice,
      probleme: this.maturityForm.probleme?.trim() || undefined
    };

    this.loading.set(true);

    this.api.reportMaturite(verger.id, request).subscribe({
      next: () => {
        this.loading.set(false);
        this.maturityVerger.set(null);
        this.success.set('Signalement de maturité envoyé avec succès.');
        this.loadVergers();
      },
      error: err => {
        this.loading.set(false);
        this.error.set(this.getErrorMessage(err, "Impossible d'envoyer le signalement de maturité."));
      }
    });
  }

  /* =========================================================
     OUTILS
     ========================================================= */

  private clearMessages(): void {
    this.error.set('');
    this.success.set('');
  }

  // Extrait un message lisible depuis une réponse HTTP.
  private getErrorMessage(err: any, fallback: string): string {
    return (
      err?.error?.message
      || (typeof err?.error === 'string' ? err.error : null)
      || err?.message
      || fallback
    );
  }
}

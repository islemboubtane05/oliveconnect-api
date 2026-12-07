import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Observable } from 'rxjs';

import {
  Api,
  Tournee,
  TourneeRequest,
  Verger,
  Ressource
} from '../../core/api/api';

import { AuthService } from '../../core/auth/auth.service';
import { UI_STYLES } from '../../shared/ui-styles';
import { OcBranch } from '../../shared/art/oc-branch';

@Component({
  selector: 'app-tournees',
  standalone: true,
  imports: [FormsModule, OcBranch],

  template: `
    <div class="page">

      <header class="page-head">
        <div>
          <p class="note">{{ isChefEquipe ? 'Sur le terrain' : 'Planification' }}</p>
          <h1>Tournées</h1>
          <p class="sub">
            {{ isChefEquipe
              ? 'Démarrez vos tournées du jour, saisissez la quantité récoltée et terminez.'
              : 'Planifiez et suivez les opérations de collecte.' }}
          </p>
        </div>

        @if (isResponsableCollecte) {
          <button class="btn" type="button" (click)="openCreateForm()">Planifier une tournée</button>
        }
      </header>

      @if (error()) { <p class="banner error" role="alert">{{ error() }}</p> }
      @if (success()) { <p class="banner ok" role="status">{{ success() }}</p> }

      <!-- Filtres : responsables autorisés et administrateur -->
      @if (canFilter) {
        <section class="card">
          <h2>Filtrer</h2>

          <form class="row filters" (ngSubmit)="applyFilters()" novalidate>
            <label>
              Statut
              <input type="text" name="filterStatut" [(ngModel)]="filters.statut" placeholder="Statut exact" />
            </label>
            <label>
              Du
              <input type="date" name="filterFrom" [(ngModel)]="filters.from" />
            </label>
            <label>
              Au
              <input type="date" name="filterTo" [(ngModel)]="filters.to" />
            </label>

            <button class="btn sm" type="submit" [disabled]="loading()">Appliquer</button>
            <button class="btn sm outline" type="button" (click)="resetFilters()" [disabled]="loading()">Réinitialiser</button>
          </form>
        </section>
      }

      <!-- Création / modification -->
      @if (showForm()) {
        <section class="card form-card">
          <oc-branch class="deco" aria-hidden="true" />

          <h2>{{ editingId() ? 'Modifier la tournée' : 'Nouvelle tournée' }}</h2>

          <form class="form" (ngSubmit)="saveTournee()" novalidate>
            <div class="grid">
              <label>
                Date et heure de début
                <input type="datetime-local" name="dateDebut" [(ngModel)]="form.dateDebut" required />
              </label>

              <label>
                Verger concerné
                <select name="vergerId" [(ngModel)]="form.vergerId" required>
                  <option [ngValue]="''" disabled>Sélectionner un verger</option>
                  @for (verger of vergers(); track verger.id) {
                    <option [ngValue]="verger.id">{{ verger.nom }} — {{ verger.zone }}</option>
                  }
                </select>
              </label>

              <label>
                Identifiant du chef d'équipe
                <input type="text" name="chefEquipeId" [(ngModel)]="form.chefEquipeId"
                       placeholder="Identifiant du chef d'équipe" required />
                <small class="hint">Saisissez l'identifiant du chef d'équipe affecté à cette tournée.</small>
              </label>
            </div>

            <fieldset class="checks">
              <legend>Ressources à affecter</legend>

              @if (ressources().length === 0) {
                <p class="hint">Aucune ressource disponible dans la liste.</p>
              }

              @for (r of ressources(); track r.id) {
                <label class="check" [class.on]="form.ressourceIds.includes(r.id)">
                  <input type="checkbox"
                         [checked]="form.ressourceIds.includes(r.id)"
                         (change)="toggleResource(r.id, $any($event.target).checked)" />
                  <span>
                    <b>{{ r.nom }}</b>
                    <small>{{ r.type }} · {{ r.statut }}</small>
                  </span>
                </label>
              }

              <p class="hint">Sélectionnez au moins une ressource.</p>
            </fieldset>

            <label>
              Identifiants des déclarations (facultatif)
              <textarea name="declarationIds" rows="3" [(ngModel)]="declarationIdsText"
                        placeholder="Séparez les identifiants par des virgules"></textarea>
            </label>

            <div class="row">
              <button class="btn" type="submit" [disabled]="loading()">
                {{ loading() ? 'Enregistrement…' : 'Enregistrer la tournée' }}
              </button>
              <button class="btn outline" type="button" (click)="closeForm()">Annuler</button>
            </div>
          </form>
        </section>
      }

      <!-- Avancement (chef d'équipe) -->
      @if (progressTournee(); as pt) {
        <section class="card form-card">
          <oc-branch class="deco" aria-hidden="true" />

          <h2>Quantité récoltée</h2>
          <p class="sub">Tournée : <b>{{ snapshotLabel(pt.vergerConcerne) }}</b></p>

          <form class="form narrow" (ngSubmit)="saveProgress()" novalidate>
            <label>
              Quantité récoltée (kg)
              <input type="number" name="quantiteRecolteeKg" inputmode="decimal"
                     min="0.01" step="0.01" [(ngModel)]="quantiteRecolteeKg" required />
            </label>

            <div class="row">
              <button class="btn" type="submit" [disabled]="loading()">Enregistrer</button>
              <button class="btn outline" type="button" (click)="progressTournee.set(null)">Annuler</button>
            </div>
          </form>
        </section>
      }

      <!-- Détails -->
      @if (selectedTournee(); as st) {
        <section class="card">
          <div class="list-head">
            <h2>Détails de la tournée</h2>
            <button class="btn sm outline" type="button" (click)="selectedTournee.set(null)">Fermer</button>
          </div>

          <div class="tiles">
            <div class="tile"><span class="k">Identifiant</span><b>{{ st.id }}</b></div>
            <div class="tile"><span class="k">Début</span><b>{{ formatDate(st.dateDebut) }}</b></div>
            <div class="tile"><span class="k">Fin</span><b>{{ st.dateFin ? formatDate(st.dateFin) : 'Non terminée' }}</b></div>
            <div class="tile"><span class="k">Statut</span><b>{{ st.statut }}</b></div>
            <div class="tile"><span class="k">Verger</span><b>{{ snapshotLabel(st.vergerConcerne) }}</b></div>
            <div class="tile"><span class="k">Chef d'équipe</span><b>{{ snapshotLabel(st.chefEquipe) }}</b></div>
            <div class="tile"><span class="k">Quantité récoltée</span><b>{{ st.quantiteRecolteeKg ?? 0 }} kg</b></div>
          </div>
        </section>
      }

      <!-- Liste -->
      <section class="card">
        <div class="list-head">
          <div class="title-count">
            <h2>{{ isChefEquipe ? 'Mes tournées' : 'Liste des tournées' }}</h2>
            <span class="count">{{ tournees().length }}</span>
          </div>

          <button class="btn sm outline" type="button" (click)="loadTournees()" [disabled]="loading()">Actualiser</button>
        </div>

        <ul class="items">
          @for (t of tournees(); track t.id) {
            <li class="item" [class.green]="tone(t.statut) === 'green'"
                             [class.orange]="tone(t.statut) === 'orange'"
                             [class.red]="tone(t.statut) === 'red'">

              <div class="item__top">
                <div>
                  <h3>{{ snapshotLabel(t.vergerConcerne) }}</h3>
                  <p class="meta">
                    <b>{{ formatDate(t.dateDebut) }}</b>
                    <span class="dotsep"></span>
                    {{ snapshotLabel(t.chefEquipe) }}
                  </p>
                </div>

                <span class="badge" [class.green]="tone(t.statut) === 'green'"
                                    [class.orange]="tone(t.statut) === 'orange'"
                                    [class.red]="tone(t.statut) === 'red'">{{ t.statut }}</span>
              </div>

              <p class="detail">Quantité récoltée <b>{{ t.quantiteRecolteeKg ?? 0 }} kg</b></p>

              <div class="actions">
                @if (cancellingId() === t.id) {
                  <span class="ask">Annuler cette tournée ?</span>
                  <button class="btn sm danger" type="button" [disabled]="loading()" (click)="confirmCancel(t)">Confirmer</button>
                  <button class="btn sm outline" type="button" (click)="cancellingId.set(null)">Retour</button>

                } @else if (finishingId() === t.id) {
                  <span class="ask ok">Confirmer la fin de la tournée ?</span>
                  <button class="btn sm" type="button" [disabled]="loading()" (click)="confirmFinish(t)">Confirmer</button>
                  <button class="btn sm outline" type="button" (click)="finishingId.set(null)">Retour</button>

                } @else {
                  @if (isChefEquipe) {
                    <button class="btn" type="button" [disabled]="loading()" (click)="startTournee(t)">Démarrer</button>
                    <button class="btn outline" type="button" (click)="openProgressForm(t)">Quantité</button>
                    <button class="btn outline" type="button" (click)="finishingId.set(t.id)">Terminer</button>
                  }

                  @if (isResponsableCollecte) {
                    <button class="btn sm outline" type="button" (click)="openEditForm(t)">Modifier</button>
                    <button class="btn sm danger" type="button" (click)="cancellingId.set(t.id)">Annuler</button>
                  }

                  <button class="btn sm outline" type="button" (click)="viewDetails(t)">Détails</button>
                }
              </div>
            </li>
          } @empty {
            <li class="empty">{{ loading() ? 'Chargement…' : 'Aucune tournée trouvée.' }}</li>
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
      .form.narrow { max-width: 360px; }
      .grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(230px, 1fr)); gap: 16px; }
      .filters { align-items: flex-end; }
      .filters label { min-width: 170px; }
      .hint { color: var(--muted); font-size: .88rem; font-family: var(--font-body); font-style: normal; margin: 0; }
      textarea { padding: 12px 14px; font: inherit; font-style: normal; color: var(--ink); background: #fffdf6; resize: vertical;
        border: 1.4px solid rgba(107, 74, 50, .55); border-radius: 18px 12px 16px 12px / 12px 18px 12px 16px; }
      textarea:focus-visible { outline: 2px dashed var(--olive); outline-offset: 3px; }

      .checks { border: 0; padding: 0; display: grid; grid-template-columns: repeat(auto-fit, minmax(230px, 1fr)); gap: 10px; }
      .checks legend { font-family: var(--font-display); font-style: italic; font-size: 1.12rem; color: var(--ink-soft); margin-bottom: 6px; }
      .checks .hint { grid-column: 1 / -1; }
      .check { flex-direction: row; align-items: center; gap: 14px; padding: 10px 16px; cursor: pointer; font-style: normal; font-family: var(--font-body); color: var(--ink);
        border: 1.4px solid rgba(107, 74, 50, .45); border-radius: 22px 14px 20px 14px / 14px 22px 14px 20px; background: #fffdf6; transition: border-color .2s, background-color .2s; }
      .check input { width: 22px; min-height: 22px; height: 22px; accent-color: var(--olive); flex: none; }
      .check span { display: flex; flex-direction: column; line-height: 1.3; }
      .check b { font-family: var(--font-display); font-weight: 400; font-size: 1.25rem; }
      .check small { color: var(--muted); font-size: .88rem; }
      .check:hover { border-color: var(--olive); }
      .check.on { border-color: var(--olive); background: var(--sage-soft); }

      /* ---- Liste ---- */
      .list-head { display: flex; align-items: center; justify-content: space-between; gap: 12px; flex-wrap: wrap; margin-bottom: 4px; }
      .list-head h2 { margin-bottom: 0; }
      .title-count { display: flex; align-items: center; gap: 12px; }
      .title-count h2 { margin-bottom: 0; }
      .count { min-width: 40px; height: 40px; padding: 0 12px; display: grid; place-items: center; border-radius: 50% 46% 52% 48%;
        background: var(--sage); border: 1.3px solid rgba(63, 77, 44, .45); font-family: var(--font-display); font-size: 1.4rem; color: var(--olive-deep); }

      .items { list-style: none; padding: 0; margin-top: 16px; display: grid; grid-template-columns: repeat(auto-fill, minmax(330px, 1fr)); gap: 16px; }
      .item { position: relative; display: flex; flex-direction: column; gap: 12px; padding: 18px 20px 18px 26px; background: #fffdf6;
        border: 1.3px solid rgba(107, 74, 50, .4); border-radius: 26px 18px 28px 16px / 18px 28px 16px 26px; }
      .item::before { content: ''; position: absolute; left: 10px; top: 18px; bottom: 18px; width: 5px; border-radius: 4px; background: rgba(107, 74, 50, .3); }
      .item.green::before { background: var(--olive); }
      .item.orange::before { background: var(--clay); }
      .item.red::before { background: #8e2f20; }
      .item.red { background: #fbf1ec; }

      .item__top { display: flex; justify-content: space-between; align-items: flex-start; gap: 12px; flex-wrap: wrap; }
      h3 { font-size: 1.6rem; line-height: 1.1; }
      .meta { display: flex; align-items: center; flex-wrap: wrap; gap: 10px; color: var(--ink-soft); margin-top: 4px; }
      .meta b { color: var(--olive-deep); font-weight: 600; }
      .dotsep { width: 5px; height: 5px; border-radius: 50%; background: var(--clay); }

      .detail { margin: 0; padding: 10px 16px; background: var(--sage-soft); border-radius: 18px 12px 16px 12px / 12px 18px 12px 16px; font-size: .98rem; }
      .detail b { font-weight: 600; }

      .actions { display: flex; gap: 10px; flex-wrap: wrap; align-items: center; padding-top: 12px; border-top: 1px dashed rgba(107, 74, 50, .4); }
      .ask { font-family: var(--font-display); font-style: italic; font-size: 1.1rem; color: #8e2f20; }
      .ask.ok { color: var(--olive-deep); }

      li.empty { list-style: none; grid-column: 1 / -1; padding: 34px 8px; }

      /* ---- Détails ---- */
      .tiles { display: grid; grid-template-columns: repeat(auto-fit, minmax(210px, 1fr)); gap: 12px; margin-top: 12px; }
      .tile { display: flex; flex-direction: column; gap: 2px; padding: 12px 16px; background: var(--sage-soft); overflow-wrap: anywhere;
        border-radius: 18px 12px 16px 12px / 12px 18px 12px 16px; }
      .tile .k { font-family: var(--font-hand); font-size: 1.2rem; color: var(--ink-soft); line-height: 1.1; }
      .tile b { font-weight: 600; }
    `
  ]
})
export class Tournees implements OnInit {

  private api = inject(Api);
  private auth = inject(AuthService);

  /* =========================================================
     ÉTATS DE LA PAGE
     ========================================================= */

  tournees = signal<Tournee[]>([]);
  vergers = signal<Verger[]>([]);
  ressources = signal<Ressource[]>([]);

  loading = signal(false);
  error = signal('');
  success = signal('');

  showForm = signal(false);
  editingId = signal<string | null>(null);

  progressTournee = signal<Tournee | null>(null);
  selectedTournee = signal<Tournee | null>(null);

  // Confirmations affichées dans la carte (sans fenêtre du navigateur).
  cancellingId = signal<string | null>(null);
  finishingId = signal<string | null>(null);

  quantiteRecolteeKg = 0;
  declarationIdsText = '';

  filters = { statut: '', from: '', to: '' };

  form: {
    dateDebut: string;
    vergerId: string;
    chefEquipeId: string;
    ressourceIds: string[];
  } = this.emptyForm();

  /* =========================================================
     RÔLES : rôle principal et sous-type du responsable
     ========================================================= */

  get isResponsableCollecte(): boolean {
    return this.auth.role() === 'RESPONSABLE'
      && this.auth.typeResponsable() === 'RESPONSABLE_COLLECTE';
  }

  get isChefEquipe(): boolean {
    return this.auth.role() === 'RESPONSABLE'
      && this.auth.typeResponsable() === 'CHEF_EQUIPE';
  }

  get isResponsableLogistique(): boolean {
    return this.auth.role() === 'RESPONSABLE'
      && this.auth.typeResponsable() === 'RESPONSABLE_LOGISTIQUE';
  }

  get isAdmin(): boolean {
    return this.auth.role() === 'ADMINISTRATEUR';
  }

  get isAgriculteur(): boolean {
    return this.auth.role() === 'AGRICULTEUR';
  }

  // Les filtres ne concernent que les profils qui voient toutes les tournées.
  get canFilter(): boolean {
    return this.isResponsableCollecte || this.isResponsableLogistique || this.isAdmin;
  }

  ngOnInit(): void {
    this.loadTournees();

    // Vergers et ressources : uniquement pour la planification.
    if (this.isResponsableCollecte) {
      this.loadFormDependencies();
    }
  }

  private emptyForm() {
    return { dateDebut: '', vergerId: '', chefEquipeId: '', ressourceIds: [] as string[] };
  }

  /* =========================================================
     CHARGEMENT
     ========================================================= */

  loadTournees(preserveMessages = false): void {
    this.loading.set(true);

    if (!preserveMessages) {
      this.clearMessages();
    }

    let request: Observable<Tournee[]>;

    if (this.isChefEquipe) {
      request = this.api.getMesTournees();
    } else if (this.isAgriculteur) {
      request = this.api.getTourneesAgriculteur();
    } else if (this.canFilter) {
      request = this.api.getTournees(
        this.filters.statut.trim() || undefined,
        this.filters.from || undefined,
        this.filters.to || undefined
      );
    } else {
      this.loading.set(false);
      this.error.set('Votre rôle ne permet pas de consulter les tournées.');
      return;
    }

    request.subscribe({
      next: data => {
        this.tournees.set(data);
        this.loading.set(false);
      },
      error: err => {
        this.loading.set(false);
        this.error.set(this.getErrorMessage(err, 'Impossible de charger les tournées.'));
      }
    });
  }

  private loadFormDependencies(): void {
    this.api.getVergers().subscribe({
      next: data => this.vergers.set(data),
      error: err => this.error.set(this.getErrorMessage(err, 'Impossible de charger les vergers.'))
    });

    this.api.getRessources().subscribe({
      next: data => this.ressources.set(data),
      error: err => this.error.set(this.getErrorMessage(err, 'Impossible de charger les ressources.'))
    });
  }

  /* =========================================================
     AFFICHAGE
     ========================================================= */

  // Couleur d'une tournée selon son statut.
  tone(statut: string): 'green' | 'orange' | 'red' | '' {
    const s = (statut ?? '').toUpperCase();
    if (s.includes('ANNUL')) return 'red';
    if (s.includes('TERMIN') || s.includes('PLANIF')) return 'green';
    if (s.includes('COURS')) return 'orange';
    return '';
  }

  formatDate(value: string): string {
    const date = new Date(value);
    if (Number.isNaN(date.getTime())) return value || '—';
    return date.toLocaleString('fr-FR', { dateStyle: 'medium', timeStyle: 'short' });
  }

  // Affiche un nom ou un identifiant depuis un snapshot.
  snapshotLabel(value: unknown): string {
    if (!value || typeof value !== 'object') return '—';

    const snapshot = value as Record<string, unknown>;
    if (typeof snapshot['nom'] === 'string') return snapshot['nom'];
    if (typeof snapshot['nomComplet'] === 'string') return snapshot['nomComplet'];
    if (typeof snapshot['id'] === 'string') return snapshot['id'];
    return '—';
  }

  /* =========================================================
     CRÉATION / MODIFICATION
     ========================================================= */

  openCreateForm(): void {
    if (!this.isResponsableCollecte) return;

    this.clearMessages();
    this.editingId.set(null);
    this.form = this.emptyForm();
    this.declarationIdsText = '';
    this.showForm.set(true);
  }

  // Récupère les identifiants contenus dans les snapshots du backend.
  private snapshotId(value: unknown): string {
    if (!value || typeof value !== 'object') return '';
    const snapshot = value as Record<string, unknown>;
    return typeof snapshot['id'] === 'string' ? snapshot['id'] : '';
  }

  // Prépare le formulaire de modification à partir du détail de la tournée.
  openEditForm(tournee: Tournee): void {
    if (!this.isResponsableCollecte) return;

    this.clearMessages();
    this.loading.set(true);

    this.api.getTournee(tournee.id).subscribe({
      next: detail => {
        const vergerId = this.snapshotId(detail.vergerConcerne);
        const chefEquipeId = detail.chefEquipeId || this.snapshotId(detail.chefEquipe);

        const resourceIds = (detail.ressources || [])
          .map(resource => this.snapshotId(resource))
          .filter(id => id.length > 0);

        this.editingId.set(detail.id);
        this.form = {
          dateDebut: this.toDateTimeLocal(detail.dateDebut),
          vergerId,
          chefEquipeId,
          ressourceIds: resourceIds
        };

        this.declarationIdsText = '';
        this.showForm.set(true);
        this.loading.set(false);

        if (!vergerId || resourceIds.length === 0) {
          this.error.set(
            'Certains identifiants ne sont pas présents dans les snapshots. Vérifiez le verger et les ressources avant de modifier la tournée.'
          );
        }
      },
      error: err => {
        this.loading.set(false);
        this.error.set(this.getErrorMessage(err, 'Impossible de récupérer les détails de cette tournée.'));
      }
    });
  }

  // Ajoute ou retire une ressource de la sélection.
  toggleResource(id: string, checked: boolean): void {
    if (checked) {
      if (!this.form.ressourceIds.includes(id)) {
        this.form.ressourceIds = [...this.form.ressourceIds, id];
      }
    } else {
      this.form.ressourceIds = this.form.ressourceIds.filter(resourceId => resourceId !== id);
    }
  }

  // Convertit la date locale du formulaire en chaîne ISO pour Instant.
  private toIsoDate(value: string): string {
    return new Date(value).toISOString();
  }

  // Convertit une date ISO en valeur compatible avec datetime-local.
  private toDateTimeLocal(value: string): string {
    const date = new Date(value);
    if (Number.isNaN(date.getTime())) return '';

    const localDate = new Date(date.getTime() - date.getTimezoneOffset() * 60000);
    return localDate.toISOString().slice(0, 16);
  }

  saveTournee(): void {
    if (!this.isResponsableCollecte || this.loading()) return;

    this.clearMessages();

    if (!this.form.dateDebut) { this.error.set('Veuillez saisir la date de début.'); return; }
    if (!this.form.vergerId) { this.error.set('Veuillez sélectionner un verger.'); return; }
    if (!this.form.chefEquipeId.trim()) { this.error.set("Veuillez saisir l'identifiant du chef d'équipe."); return; }
    if (this.form.ressourceIds.length === 0) { this.error.set('Veuillez sélectionner au moins une ressource.'); return; }

    if (Number.isNaN(new Date(this.form.dateDebut).getTime())) {
      this.error.set('La date de début est invalide.');
      return;
    }

    const declarationIds = this.declarationIdsText
      .split(',')
      .map(id => id.trim())
      .filter(id => id.length > 0);

    const request: TourneeRequest = {
      dateDebut: this.toIsoDate(this.form.dateDebut),
      vergerId: this.form.vergerId,
      chefEquipeId: this.form.chefEquipeId.trim(),
      ressourceIds: [...this.form.ressourceIds],
      declarationIds: declarationIds.length > 0 ? declarationIds : undefined
    };

    const id = this.editingId();
    this.loading.set(true);

    const operation = id
      ? this.api.updateTournee(id, request)
      : this.api.createTournee(request);

    operation.subscribe({
      next: () => {
        this.loading.set(false);
        this.showForm.set(false);
        this.editingId.set(null);
        this.form = this.emptyForm();
        this.success.set(id ? 'Tournée modifiée avec succès.' : 'Tournée planifiée avec succès.');
        this.loadTournees(true);
      },
      error: err => {
        this.loading.set(false);
        this.error.set(this.getErrorMessage(err, "Impossible d'enregistrer la tournée."));
      }
    });
  }

  closeForm(): void {
    this.showForm.set(false);
    this.editingId.set(null);
    this.form = this.emptyForm();
    this.declarationIdsText = '';
  }

  /* =========================================================
     ANNULATION (responsable de collecte)
     ========================================================= */

  confirmCancel(tournee: Tournee): void {
    if (!this.isResponsableCollecte || this.loading()) return;

    this.clearMessages();
    this.loading.set(true);

    this.api.annulerTournee(tournee.id).subscribe({
      next: () => {
        this.loading.set(false);
        this.cancellingId.set(null);
        this.success.set('Tournée annulée avec succès.');
        this.loadTournees(true);
      },
      error: err => {
        this.loading.set(false);
        this.error.set(this.getErrorMessage(err, 'Impossible d’annuler cette tournée.'));
      }
    });
  }

  /* =========================================================
     TERRAIN (chef d'équipe)
     ========================================================= */

  startTournee(tournee: Tournee): void {
    if (!this.isChefEquipe || this.loading()) return;

    this.clearMessages();
    this.loading.set(true);

    this.api.demarrerTournee(tournee.id).subscribe({
      next: () => {
        this.loading.set(false);
        this.success.set('Tournée démarrée avec succès.');
        this.loadTournees(true);
      },
      error: err => {
        this.loading.set(false);
        this.error.set(this.getErrorMessage(err, 'Impossible de démarrer cette tournée.'));
      }
    });
  }

  openProgressForm(tournee: Tournee): void {
    if (!this.isChefEquipe) return;

    this.clearMessages();
    this.progressTournee.set(tournee);
    this.quantiteRecolteeKg = tournee.quantiteRecolteeKg ?? 0;
  }

  saveProgress(): void {
    const tournee = this.progressTournee();
    if (!this.isChefEquipe || !tournee || this.loading()) return;

    this.clearMessages();

    if (!Number.isFinite(this.quantiteRecolteeKg) || this.quantiteRecolteeKg <= 0) {
      this.error.set('La quantité récoltée doit être supérieure à zéro.');
      return;
    }

    this.loading.set(true);

    this.api.updateAvancementTournee(tournee.id, this.quantiteRecolteeKg).subscribe({
      next: () => {
        this.loading.set(false);
        this.progressTournee.set(null);
        this.success.set('Avancement mis à jour avec succès.');
        this.loadTournees(true);
      },
      error: err => {
        this.loading.set(false);
        this.error.set(this.getErrorMessage(err, "Impossible de mettre à jour l'avancement."));
      }
    });
  }

  confirmFinish(tournee: Tournee): void {
    if (!this.isChefEquipe || this.loading()) return;

    this.clearMessages();
    this.loading.set(true);

    this.api.terminerTournee(tournee.id).subscribe({
      next: () => {
        this.loading.set(false);
        this.finishingId.set(null);
        this.success.set('Tournée terminée avec succès.');
        this.loadTournees(true);
      },
      error: err => {
        this.loading.set(false);
        this.error.set(this.getErrorMessage(err, 'Impossible de terminer cette tournée.'));
      }
    });
  }

  /* =========================================================
     DÉTAILS ET FILTRES
     ========================================================= */

  viewDetails(tournee: Tournee): void {
    this.clearMessages();
    this.loading.set(true);

    this.api.getTournee(tournee.id).subscribe({
      next: detail => {
        this.selectedTournee.set(detail);
        this.loading.set(false);
      },
      error: err => {
        this.loading.set(false);
        this.error.set(this.getErrorMessage(err, 'Impossible de charger les détails de la tournée.'));
      }
    });
  }

  applyFilters(): void {
    this.loadTournees();
  }

  resetFilters(): void {
    this.filters = { statut: '', from: '', to: '' };
    this.loadTournees();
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

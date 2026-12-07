import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
  Api,
  Ressource,
  RessourceRequest,
  TypeRessource
} from '../../core/api/api';
import { AuthService } from '../../core/auth/auth.service';
import { UI_STYLES } from '../../shared/ui-styles';
import { OcBranch } from '../../shared/art/oc-branch';

/* Libellés affichés pour les valeurs de l'enum TypeRessource. */
const TYPE_LABELS: Record<string, string> = {
  BENNE: 'Benne',
  TRACTEUR: 'Tracteur',
  OUVRIER: 'Ouvrier',
  MATERIEL: 'Matériel'
};

@Component({
  selector: 'app-ressources',
  standalone: true,
  imports: [FormsModule, OcBranch],

  template: `
    <div class="page">

      <header class="page-head">
        <div>
          <p class="note">Logistique</p>
          <h1>Ressources</h1>
          <p class="sub">
            {{ canEdit()
              ? 'Ajoutez et supprimez les ressources de la coopérative.'
              : 'Consultez les ressources disponibles.' }}
          </p>
        </div>
      </header>

      @if (error()) { <p class="banner error" role="alert">{{ error() }}</p> }

      <!-- Formulaire réservé au responsable logistique -->
      @if (canEdit()) {
        <section class="card form-card">
          <oc-branch class="deco" aria-hidden="true" />

          <h2>Ajouter une ressource</h2>

          <form class="form" (ngSubmit)="add()" novalidate>
            <div class="grid">

              <label>
                Nom
                <input name="nom" [(ngModel)]="nom" placeholder="Camion 3" required />
              </label>

              <label>
                Type
                <select name="type" [(ngModel)]="type" required>
                  @for (t of types; track t) {
                    <option [ngValue]="t">{{ typeLabel(t) }}</option>
                  }
                </select>
              </label>

              <label>
                Capacité
                <input type="number" name="capacite" [(ngModel)]="capacite" min="0"
                       [required]="type === 'BENNE'" placeholder="Exemple : 500" />
                <small class="hint">{{ type === 'BENNE' ? 'Obligatoire pour une benne' : 'Facultative' }}</small>
              </label>

              <label>
                Entrepôt
                <input name="nomEntrepot" [(ngModel)]="nomEntrepot" placeholder="Entrepôt principal" />
                <small class="hint">Facultatif</small>
              </label>

            </div>

            <div class="row">
              <button class="btn" type="submit"
                      [disabled]="!nom.trim() || (type === 'BENNE' && (capacite === null || capacite <= 0))">
                Ajouter la ressource
              </button>
            </div>
          </form>
        </section>
      }

      @if (canView()) {
        <section class="card">
          <div class="list-head">
            <div class="title-count">
              <h2>Liste des ressources</h2>
              <span class="count">{{ items().length }}</span>
            </div>

            <button class="btn sm outline" type="button" (click)="reload()" [disabled]="loading()">Actualiser</button>
          </div>

          <ul class="items">
            @for (r of items(); track r.id) {
              <li class="item" [class.green]="tone(r.statut) === 'green'" [class.red]="tone(r.statut) === 'red'">

                <div class="item__top">
                  <div>
                    <h3>{{ r.nom }}</h3>
                    <p class="meta">
                      <b>{{ typeLabel(r.type) }}</b>
                      @if (r.capacite != null) {
                        <span class="dotsep"></span>
                        Capacité {{ r.capacite }}
                      }
                    </p>
                  </div>

                  <span class="badge" [class.green]="tone(r.statut) === 'green'" [class.red]="tone(r.statut) === 'red'">
                    {{ statutLabel(r.statut) }}
                  </span>
                </div>

                @if (canEdit()) {
                  <div class="actions">
                    @if (confirmId() === r.id) {
                      <span class="ask">Supprimer cette ressource ?</span>
                      <button class="btn sm danger" type="button" [disabled]="busyId() === r.id" (click)="remove(r)">Confirmer</button>
                      <button class="btn sm outline" type="button" (click)="confirmId.set(null)">Annuler</button>
                    } @else {
                      <button class="btn sm danger" type="button" [disabled]="busyId() === r.id" (click)="confirmId.set(r.id)">Supprimer</button>
                    }
                  </div>
                }
              </li>
            } @empty {
              <li class="empty">{{ loading() ? 'Chargement…' : 'Aucune ressource enregistrée.' }}</li>
            }
          </ul>
        </section>
      }

    </div>
  `,

  styles: [
    UI_STYLES,
    `
      /* ---- Messages ---- */
      .banner { padding: 12px 18px; border-radius: 18px 12px 16px 12px / 12px 18px 12px 16px; margin: 0; }
      .banner.error { background: #fbf1ec; border: 1.2px solid rgba(142, 47, 32, .4); }

      /* ---- Formulaire ---- */
      .form-card { position: relative; overflow: hidden; }
      .deco { position: absolute; top: -6px; right: -10px; width: 92px; opacity: .85; pointer-events: none; }
      .form { display: flex; flex-direction: column; gap: 18px; }
      .grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap: 16px; }
      .hint { color: var(--muted); font-size: .88rem; font-family: var(--font-body); font-style: normal; }

      /* ---- Liste ---- */
      .list-head { display: flex; align-items: center; justify-content: space-between; gap: 12px; flex-wrap: wrap; margin-bottom: 4px; }
      .title-count { display: flex; align-items: center; gap: 12px; }
      .title-count h2 { margin-bottom: 0; }
      .count { min-width: 40px; height: 40px; padding: 0 12px; display: grid; place-items: center; border-radius: 50% 46% 52% 48%;
        background: var(--sage); border: 1.3px solid rgba(63, 77, 44, .45); font-family: var(--font-display); font-size: 1.4rem; color: var(--olive-deep); }

      .items { list-style: none; padding: 0; margin-top: 16px; display: grid; grid-template-columns: repeat(auto-fill, minmax(280px, 1fr)); gap: 16px; }
      .item { position: relative; display: flex; flex-direction: column; gap: 12px; padding: 18px 20px 18px 26px; background: #fffdf6;
        border: 1.3px solid rgba(107, 74, 50, .4); border-radius: 26px 18px 28px 16px / 18px 28px 16px 26px; }
      .item::before { content: ''; position: absolute; left: 10px; top: 18px; bottom: 18px; width: 5px; border-radius: 4px; background: rgba(107, 74, 50, .3); }
      .item.green::before { background: var(--olive); }
      .item.red::before { background: #8e2f20; }
      .item.red { background: #fbf1ec; }

      .item__top { display: flex; justify-content: space-between; align-items: flex-start; gap: 12px; flex-wrap: wrap; }
      h3 { font-size: 1.6rem; line-height: 1.1; }
      .meta { display: flex; align-items: center; gap: 10px; color: var(--ink-soft); margin-top: 4px; }
      .meta b { color: var(--olive-deep); font-weight: 600; }
      .dotsep { width: 5px; height: 5px; border-radius: 50%; background: var(--clay); }

      .actions { display: flex; gap: 10px; flex-wrap: wrap; align-items: center; padding-top: 12px; border-top: 1px dashed rgba(107, 74, 50, .4); }
      .ask { font-family: var(--font-display); font-style: italic; font-size: 1.1rem; color: #8e2f20; }

      li.empty { list-style: none; grid-column: 1 / -1; padding: 34px 8px; }
    `
  ]
})
export class Ressources {

  private api = inject(Api);
  private auth = inject(AuthService);

  // Liste des ressources reçues du backend.
  items = signal<Ressource[]>([]);
  loading = signal(true);
  error = signal('');

  // Ressource en cours de suppression / en attente de confirmation.
  busyId = signal<string | null>(null);
  confirmId = signal<string | null>(null);

  // Champs du formulaire de création.
  nom = '';
  type: TypeRessource = 'BENNE';
  capacite: number | null = null;
  nomEntrepot = '';

  // Valeurs exactes de TypeRessource définies dans api.ts.
  types: TypeRessource[] = [
    'BENNE',
    'TRACTEUR',
    'OUVRIER',
    'MATERIEL'
  ];

  // Vérifie le profil du responsable.
  isResponsible = computed(
    () => this.auth.role() === 'RESPONSABLE'
  );

  isLogistique = computed(
    () =>
      this.isResponsible() &&
      this.auth.typeResponsable() === 'RESPONSABLE_LOGISTIQUE'
  );

  isCollecte = computed(
    () =>
      this.isResponsible() &&
      this.auth.typeResponsable() === 'RESPONSABLE_COLLECTE'
  );

  // L'administrateur peut également consulter les ressources.
  isAdmin = computed(
    () => this.auth.role() === 'ADMINISTRATEUR'
  );

  // Les responsables logistique, collecte et administrateurs peuvent consulter.
  canView = computed(
    () => this.isLogistique() || this.isCollecte() || this.isAdmin()
  );

  // Seul le responsable logistique peut modifier les ressources.
  canEdit = computed(
    () => this.isLogistique()
  );

  constructor() {
    if (this.canView()) {
      this.reload();
    } else {
      this.loading.set(false);
      this.error.set(
        "Vous n'êtes pas autorisé à consulter les ressources."
      );
    }
  }

  /* =========================================================
     AFFICHAGE
     ========================================================= */

  typeLabel(type: string): string {
    return TYPE_LABELS[type] ?? type;
  }

  // Rend le statut technique lisible (NON_DISPONIBLE → Non disponible).
  statutLabel(statut?: string | null): string {
    if (!statut) return 'Non renseigné';
    const text = statut.replace(/_/g, ' ').toLowerCase();
    return text.charAt(0).toUpperCase() + text.slice(1);
  }

  // Vert si disponible, rouge si indisponible, neutre sinon.
  tone(statut?: string | null): 'green' | 'red' | '' {
    const s = (statut ?? '').toUpperCase();
    if (s.includes('INDISPO') || s.includes('NON_DISPO') || s.includes('NON DISPO')) return 'red';
    if (s.includes('DISPO')) return 'green';
    return '';
  }

  /* =========================================================
     CHARGEMENT
     ========================================================= */

  // Charge les ressources depuis le backend.
  reload(): void {
    if (!this.canView()) return;

    this.loading.set(true);
    this.error.set('');

    this.api.getRessources().subscribe({
      next: list => {
        this.items.set(list);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Impossible de charger les ressources.');
        this.loading.set(false);
      }
    });
  }

  /* =========================================================
     CRÉATION
     ========================================================= */

  // Crée une ressource pour le responsable logistique.
  add(): void {
    if (!this.canEdit()) return;

    const nom = this.nom.trim();

    if (!nom) {
      this.error.set('Veuillez saisir le nom de la ressource.');
      return;
    }

    // Une BENNE doit obligatoirement avoir une capacité positive.
    if (
      this.type === 'BENNE' &&
      (this.capacite === null || this.capacite <= 0)
    ) {
      this.error.set(
        'La capacité est obligatoire et doit être supérieure à zéro pour une BENNE.'
      );
      return;
    }

    // Une capacité négative n'est jamais acceptée.
    if (this.capacite !== null && this.capacite < 0) {
      this.error.set('La capacité ne peut pas être négative.');
      return;
    }

    this.error.set('');

    const request: RessourceRequest = {
      nom,
      type: this.type,
      capacite: this.capacite ?? undefined,
      nomEntrepot: this.nomEntrepot.trim() || undefined
    };

    this.api.addRessource(request).subscribe({
      next: resource => {
        this.items.update(list => [...list, resource]);

        // Réinitialisation du formulaire.
        this.nom = '';
        this.type = 'BENNE';
        this.capacite = null;
        this.nomEntrepot = '';
      },
      error: () => {
        this.error.set("L'ajout a échoué. Réessayez.");
      }
    });
  }

  /* =========================================================
     SUPPRESSION (confirmation dans la carte)
     ========================================================= */

  remove(resource: Ressource): void {
    if (!this.canEdit()) return;

    this.busyId.set(resource.id);
    this.error.set('');

    this.api.deleteRessource(resource.id).subscribe({
      next: () => {
        this.items.update(list =>
          list.filter(item => item.id !== resource.id)
        );

        this.busyId.set(null);
        this.confirmId.set(null);
      },
      error: () => {
        this.error.set('La suppression a échoué. Réessayez.');
        this.busyId.set(null);
      }
    });
  }
}

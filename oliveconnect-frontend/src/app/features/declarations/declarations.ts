import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

import {
  Api,
  Declaration,
  DeclarationRequest,
  Verger
} from '../../core/api/api';

import { AuthService } from '../../core/auth/auth.service';
import { UI_STYLES } from '../../shared/ui-styles';
import { OcBranch } from '../../shared/art/oc-branch';

/* =========================================================
   LIBELLÉS DES STATUTS

   Valeurs exactes de l'enum StatutDeclaration :
   SOUMISE, VALIDEE, REJETEE, PLANIFIEE,
   EN_COURS, TERMINEE, ANNULEE.
   ========================================================= */

const STATUT_LABELS: Record<string, string> = {
  SOUMISE: 'Soumise',
  VALIDEE: 'Validée',
  REJETEE: 'Rejetée',
  PLANIFIEE: 'Planifiée',
  EN_COURS: 'En cours',
  TERMINEE: 'Terminée',
  ANNULEE: 'Annulée'
};

@Component({
  selector: 'app-declarations',
  standalone: true,
  imports: [FormsModule, OcBranch],

  template: `
    <div class="page">

      <header class="page-head">
        <div>
          <p class="note">{{ isFarmer() ? 'Mes récoltes' : 'Suivi des collectes' }}</p>
          <h1>Déclarations</h1>
          <p class="sub">{{ subtitle() }}</p>
        </div>
      </header>

      <div class="layout" [class.solo]="!isFarmer()">

        <!-- Formulaire réservé à l'agriculteur -->
        @if (isFarmer()) {
          <section class="card form-card">
            <oc-branch class="deco" aria-hidden="true" />

            <h2>Déclarer une récolte</h2>

            <form class="form" (ngSubmit)="send()" novalidate>

              <label>
                Verger

                <select
                  name="verger"
                  [(ngModel)]="vergerId"
                  required
                >
                  <option [ngValue]="null" disabled>
                    Choisir un verger
                  </option>

                  @for (v of vergers(); track v.id) {
                    <option [ngValue]="v.id">
                      {{ v.nom }}
                    </option>
                  }
                </select>
              </label>

              <fieldset class="types">
                <legend>Type de déclaration</legend>

                <label class="type" [class.on]="typeDeclaration === 'PLANIFIEE'">
                  <input
                    type="radio"
                    name="type"
                    value="PLANIFIEE"
                    [(ngModel)]="typeDeclaration"
                  />
                  <span>
                    <b>Planifiée</b>
                    <small>La collecte est organisée à l'avance</small>
                  </span>
                </label>

                <label class="type urgent" [class.on]="typeDeclaration === 'URGENTE'">
                  <input
                    type="radio"
                    name="type"
                    value="URGENTE"
                    [(ngModel)]="typeDeclaration"
                  />
                  <span>
                    <b>Urgente</b>
                    <small>Les olives doivent être cueillies vite</small>
                  </span>
                </label>
              </fieldset>

              <label>
                Quantité estimée (kg)

                <input
                  type="number"
                  name="qte"
                  inputmode="numeric"
                  min="1"
                  [(ngModel)]="quantite"
                  required
                />
              </label>

              <div class="row">
                <button
                  class="btn outline"
                  type="button"
                  (click)="locate()"
                >
                  {{
                    coords()
                      ? 'Position enregistrée localement'
                      : 'Utiliser ma position GPS'
                  }}
                </button>
              </div>

              @if (formError()) {
                <p class="error" role="alert">
                  {{ formError() }}
                </p>
              }

              <button
                class="btn"
                type="submit"
                [disabled]="sending()"
              >
                {{
                  sending()
                    ? 'Envoi…'
                    : 'Envoyer la déclaration'
                }}
              </button>

            </form>
          </section>
        }

        <!-- Liste des déclarations -->
        <section class="card list-card">

          <div class="list-head">
            <h2>
              {{
                isFarmer()
                  ? 'Mes déclarations'
                  : 'Déclarations reçues'
              }}
            </h2>

            @if (isFarmer() || isCollecte()) {
              <span class="count">{{ items().length }}</span>
            }
          </div>

          @if (!isFarmer() && !isCollecte()) {
            <p class="sub">
              La gestion des déclarations est réservée
              aux agriculteurs et au responsable de collecte.
            </p>
          }

          @if (error()) {
            <p class="error" role="alert">
              {{ error() }}
            </p>
          }

          @if (isFarmer() || isCollecte()) {
            <ul class="items">

              @for (d of items(); track d.id) {
                <li
                  class="item"
                  [class.green]="
                    d.statutActuel === 'VALIDEE' ||
                    d.statutActuel === 'PLANIFIEE' ||
                    d.statutActuel === 'TERMINEE'
                  "
                  [class.orange]="
                    d.statutActuel === 'SOUMISE' ||
                    d.statutActuel === 'EN_COURS'
                  "
                  [class.red]="
                    d.statutActuel === 'REJETEE' ||
                    d.statutActuel === 'ANNULEE'
                  "
                >

                  <div class="item__top">
                    <div class="item__title">
                      <h3>{{ vergerNom(d) }}</h3>
                      <p class="meta" [class.urg]="d.type === 'URGENTE'">
                        <b>{{ d.quantiteEstimee }} kg</b>
                        <span class="dotsep"></span>
                        {{
                          d.type === 'URGENTE'
                            ? 'Collecte urgente'
                            : 'Collecte à planifier'
                        }}
                      </p>
                    </div>

                    <div class="badges">
                      <span
                        class="badge"
                        [class.green]="
                          d.statutActuel === 'VALIDEE' ||
                          d.statutActuel === 'PLANIFIEE' ||
                          d.statutActuel === 'TERMINEE'
                        "
                        [class.orange]="
                          d.statutActuel === 'SOUMISE' ||
                          d.statutActuel === 'EN_COURS'
                        "
                        [class.red]="
                          d.statutActuel === 'REJETEE' ||
                          d.statutActuel === 'ANNULEE'
                        "
                      >
                        {{ label(d.statutActuel) }}
                      </span>
                    </div>
                  </div>

                  @if (d.datePrevue || d.tourneeId) {
                    <div class="detail">
                      @if (d.datePrevue) {
                        <p>Date prévue : <b>{{ d.datePrevue }}</b></p>
                      }

                      @if (d.tourneeId) {
                        <p>Tournée : <b>{{ d.tourneeId }}</b></p>
                      }
                    </div>
                  }

                  <!--
                    Seul le responsable de collecte peut
                    valider ou rejeter une déclaration soumise.
                  -->

                  @if (
                    isCollecte() &&
                    d.statutActuel === 'SOUMISE'
                    ) {

                    @if (refusingId() === d.id) {

                      <div class="actions refuse">

                        <input
                          placeholder="Motif du refus"
                          [(ngModel)]="motif"
                          name="motif-{{ d.id }}"
                        />

                        <button
                          class="btn sm danger"
                          type="button"
                          [disabled]="processingId() === d.id"
                          (click)="rejeter(d)"
                        >
                          Confirmer le refus
                        </button>

                        <button
                          class="btn sm outline"
                          type="button"
                          (click)="cancelRefuse()"
                        >
                          Annuler
                        </button>

                      </div>

                    } @else {

                      <div class="actions">

                        <button
                          class="btn sm"
                          type="button"
                          [disabled]="processingId() === d.id"
                          (click)="valider(d)"
                        >
                          Valider
                        </button>

                        <button
                          class="btn sm danger"
                          type="button"
                          [disabled]="processingId() === d.id"
                          (click)="startRefuse(d)"
                        >
                          Refuser
                        </button>

                      </div>

                    }
                  }

                </li>

              } @empty {

                <li class="empty">
                  {{
                    loading()
                      ? 'Chargement…'
                      : 'Aucune déclaration pour le moment.'
                  }}
                </li>

              }

            </ul>
          }

        </section>
      </div>
    </div>
  `,

  styles: [
    UI_STYLES,
    `
      /* ---- Mise en page : formulaire à gauche, liste à droite ---- */
      .layout { display: grid; grid-template-columns: minmax(300px, 410px) minmax(0, 1fr); gap: 26px; align-items: start; }
      .layout.solo { grid-template-columns: 1fr; }
      @media (max-width: 960px) { .layout { grid-template-columns: 1fr; } }

      /* ---- Formulaire ---- */
      .form-card { position: sticky; top: 108px; overflow: hidden; }
      @media (max-width: 960px) { .form-card { position: static; } }
      .deco { position: absolute; top: -6px; right: -10px; width: 92px; opacity: .85; pointer-events: none; }
      .form { display: flex; flex-direction: column; gap: 18px; }

      .types { border: 0; display: flex; flex-direction: column; gap: 10px; }
      .types legend { font-family: var(--font-display); font-style: italic; font-size: 1.12rem; color: var(--ink-soft); margin-bottom: 6px; }
      .type { flex-direction: row; align-items: center; gap: 14px; padding: 12px 16px; cursor: pointer; font-style: normal; font-family: var(--font-body); color: var(--ink);
        border: 1.4px solid rgba(107, 74, 50, .45); border-radius: 22px 14px 20px 14px / 14px 22px 14px 20px; background: #fffdf6; transition: border-color .2s, background-color .2s; }
      .type span { display: flex; flex-direction: column; line-height: 1.3; }
      .type b { font-family: var(--font-display); font-weight: 400; font-size: 1.3rem; }
      .type small { color: var(--muted); font-size: .88rem; }
      .type:hover { border-color: var(--olive); }
      .type.on { border-color: var(--olive); background: var(--sage-soft); }
      .type.urgent.on { border-color: #8e2f20; background: #f9e6dd; }

      /* ---- Liste ---- */
      .list-head { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-bottom: 4px; }
      .list-head h2 { margin-bottom: 0; }
      .count { min-width: 40px; height: 40px; padding: 0 12px; display: grid; place-items: center; border-radius: 50% 46% 52% 48%; background: var(--sage); border: 1.3px solid rgba(63, 77, 44, .45); font-family: var(--font-display); font-size: 1.4rem; color: var(--olive-deep); }

      .items { list-style: none; display: flex; flex-direction: column; gap: 14px; margin-top: 16px; }
      .item { position: relative; display: flex; flex-direction: column; gap: 12px; padding: 18px 20px 18px 26px; background: #fffdf6;
        border: 1.3px solid rgba(107, 74, 50, .4); border-radius: 26px 18px 28px 16px / 18px 28px 16px 26px; }
      .item::before { content: ''; position: absolute; left: 10px; top: 18px; bottom: 18px; width: 5px; border-radius: 4px; background: rgba(107, 74, 50, .3); }
      .item.green::before { background: var(--olive); }
      .item.orange::before { background: var(--clay); }
      .item.red::before { background: #8e2f20; }
      .item.red { background: #fbf1ec; }

      .item__top { display: flex; justify-content: space-between; align-items: flex-start; gap: 14px; flex-wrap: wrap; }
      h3 { font-size: 1.6rem; line-height: 1.1; }
      .meta { display: flex; align-items: center; gap: 10px; color: var(--ink-soft); margin-top: 4px; }
      .meta b { color: var(--olive-deep); font-weight: 600; }
      .meta.urg { color: #8e2f20; font-weight: 600; }
      .meta.urg .dotsep { background: #8e2f20; }
      .dotsep { width: 5px; height: 5px; border-radius: 50%; background: var(--clay); }
      .badges { display: flex; gap: 8px; flex-wrap: wrap; }

      .detail { display: flex; gap: 10px 24px; flex-wrap: wrap; padding: 10px 16px; background: var(--sage-soft); border-radius: 18px 12px 16px 12px / 12px 18px 12px 16px; font-size: .98rem; }
      .detail b { font-weight: 600; }

      .actions { display: flex; gap: 10px; flex-wrap: wrap; align-items: center; padding-top: 12px; border-top: 1px dashed rgba(107, 74, 50, .4); }
      .actions.refuse input { flex: 1 1 220px; }

      li.empty { list-style: none; padding: 34px 8px; }
    `
  ]
})
export class Declarations {

  private api = inject(Api);
  private auth = inject(AuthService);

  /* =========================================================
     DONNÉES ET ÉTATS DE LA PAGE
     ========================================================= */

  items = signal<Declaration[]>([]);
  vergers = signal<Verger[]>([]);

  loading = signal(true);
  error = signal('');

  // Champs du formulaire agriculteur.
  vergerId: string | null = null;
  quantite: number | null = null;

  typeDeclaration: 'PLANIFIEE' | 'URGENTE' = 'PLANIFIEE';

  /*
   * Position conservée localement uniquement.
   * DeclarationRequest ne possède actuellement aucun champ GPS.
   */
  coords = signal<{ lat: number; lng: number } | null>(null);

  sending = signal(false);
  formError = signal('');

  // Gestion du refus d'une déclaration.
  refusingId = signal<string | null>(null);
  processingId = signal<string | null>(null);

  motif = '';

  /* =========================================================
     RÔLES ET PROFILS
     ========================================================= */

  // Vérifie si l'utilisateur est un agriculteur.
  isFarmer = computed(
    () => this.auth.role() === 'AGRICULTEUR'
  );

  // Vérifie si l'utilisateur est responsable de collecte.
  isCollecte = computed(
    () =>
      this.auth.role() === 'RESPONSABLE' &&
      this.auth.typeResponsable() === 'RESPONSABLE_COLLECTE'
  );

  // Description affichée sous le titre.
  subtitle = computed(() => {

    if (this.isFarmer()) {
      return 'Déclarez vos récoltes et suivez leur validation.';
    }

    if (this.isCollecte()) {
      return 'Consultez, validez ou refusez les déclarations reçues.';
    }

    return 'La gestion des déclarations est réservée aux agriculteurs et au responsable de collecte.';
  });

  /* =========================================================
     INITIALISATION
     ========================================================= */

  constructor() {

    // Chargement adapté au rôle connecté.
    this.reload();

    // Les vergers sont chargés uniquement pour l'agriculteur.
    if (this.isFarmer()) {

      this.api.getVergers().subscribe({

        next: vergers => {
          this.vergers.set(vergers);
        },

        error: () => {
          this.formError.set(
            'Impossible de charger vos vergers.'
          );
        }

      });
    }
  }

  /* =========================================================
     AFFICHAGE
     ========================================================= */

  // Transforme le statut technique en texte lisible.
  label(statut: string): string {
    return STATUT_LABELS[statut] ?? statut;
  }

  // Extrait le nom du snapshot du verger.
  vergerNom(d: Declaration): string {

    const verger = d.verger as {
      nom?: string;
    };

    return verger?.nom ?? 'Verger non renseigné';
  }

  /* =========================================================
     CHARGEMENT DES DÉCLARATIONS
     ========================================================= */

  reload(): void {

    this.loading.set(true);
    this.error.set('');

    /*
     * Agriculteur :
     * GET /api/declarations/mine
     *
     * Responsable collecte :
     * GET /api/declarations
     *
     * Les autres profils ne doivent pas appeler
     * ces endpoints de gestion des déclarations.
     */

    if (this.isFarmer()) {

      this.api.getMesDeclarations().subscribe({

        next: declarations => {
          this.items.set(declarations);
          this.loading.set(false);
        },

        error: () => {
          this.error.set(
            'Impossible de charger vos déclarations.'
          );

          this.loading.set(false);
        }

      });

      return;
    }

    if (this.isCollecte()) {

      this.api.getDeclarations().subscribe({

        next: declarations => {
          this.items.set(declarations);
          this.loading.set(false);
        },

        error: () => {
          this.error.set(
            'Impossible de charger les déclarations reçues.'
          );

          this.loading.set(false);
        }

      });

      return;
    }

    // Aucun appel API pour les autres profils.
    this.items.set([]);
    this.loading.set(false);
  }

  /* =========================================================
     GÉOLOCALISATION
     ========================================================= */

  locate(): void {

    if (!navigator.geolocation) {

      this.formError.set(
        "La géolocalisation n'est pas disponible sur cet appareil."
      );

      return;
    }

    navigator.geolocation.getCurrentPosition(

      position => {

        this.coords.set({
          lat: position.coords.latitude,
          lng: position.coords.longitude
        });

        this.formError.set('');
      },

      () => {

        this.formError.set(
          'Position refusée. Autorisez la localisation dans votre navigateur.'
        );
      }

    );
  }

  /* =========================================================
     CRÉATION D'UNE DÉCLARATION
     ========================================================= */

  send(): void {

    // Vérification des champs obligatoires.
    if (
      !this.vergerId ||
      this.quantite === null ||
      !Number.isFinite(this.quantite) ||
      this.quantite <= 0
    ) {

      this.formError.set(
        'Choisissez un verger et indiquez une quantité valide en kg.'
      );

      return;
    }

    this.sending.set(true);
    this.formError.set('');

    // Correspond au DTO DeclarationRequest backend.
    const request: DeclarationRequest = {
      vergerId: this.vergerId,
      type: this.typeDeclaration,
      quantiteEstimee: this.quantite
    };

    this.api.createDeclaration(request).subscribe({

      next: () => {

        // Réinitialisation du formulaire après succès.
        this.vergerId = null;
        this.quantite = null;
        this.typeDeclaration = 'PLANIFIEE';
        this.coords.set(null);

        this.sending.set(false);

        // Actualisation de la liste.
        this.reload();
      },

      error: () => {

        this.formError.set(
          "L'envoi a échoué. Vérifiez les informations et réessayez."
        );

        this.sending.set(false);
      }

    });
  }

  /* =========================================================
     VALIDATION D'UNE DÉCLARATION
     ========================================================= */

  valider(d: Declaration): void {

    // Seul le responsable collecte peut valider une déclaration soumise.
    if (
      !this.isCollecte() ||
      d.statutActuel !== 'SOUMISE' ||
      this.processingId() !== null
    ) {
      return;
    }

    this.processingId.set(d.id);
    this.error.set('');

    this.api.validerDeclaration(d.id).subscribe({

      next: () => {

        this.processingId.set(null);

        // Recharger pour obtenir le statut réel du backend.
        this.reload();
      },

      error: () => {

        this.processingId.set(null);

        this.error.set(
          'La validation a échoué. Vérifiez les autorisations et réessayez.'
        );
      }

    });
  }

  /* =========================================================
     REFUS D'UNE DÉCLARATION
     ========================================================= */

  // Affiche le champ permettant de saisir le motif.
  startRefuse(d: Declaration): void {

    if (
      !this.isCollecte() ||
      d.statutActuel !== 'SOUMISE' ||
      this.processingId() !== null
    ) {
      return;
    }

    this.motif = '';
    this.refusingId.set(d.id);
  }

  // Ferme le formulaire de refus.
  cancelRefuse(): void {
    this.refusingId.set(null);
    this.motif = '';
  }

  // Envoie le motif au backend.
  rejeter(d: Declaration): void {

    if (
      !this.isCollecte() ||
      d.statutActuel !== 'SOUMISE' ||
      this.processingId() !== null
    ) {
      return;
    }

    const motif = this.motif.trim();

    if (!motif) {

      this.error.set(
        'Veuillez saisir un motif pour refuser la déclaration.'
      );

      return;
    }

    this.processingId.set(d.id);
    this.error.set('');

    this.api.rejeterDeclaration(d.id, motif).subscribe({

      next: () => {

        this.processingId.set(null);
        this.refusingId.set(null);
        this.motif = '';

        // Recharger les données actualisées.
        this.reload();
      },

      error: () => {

        this.processingId.set(null);

        this.error.set(
          'Le refus a échoué. Vérifiez les informations et réessayez.'
        );
      }

    });
  }
}

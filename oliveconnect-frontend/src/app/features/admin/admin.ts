import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Api, Role, User } from '../../core/api/api';
import { UI_STYLES } from '../../shared/ui-styles';

// Libellés correspondant aux rôles principaux du backend.
const ROLE_LABELS: Record<Role, string> = {
  ADMINISTRATEUR: 'Administrateur',
  AGRICULTEUR: 'Agriculteur',
  RESPONSABLE: 'Responsable'
};

// Libellés des sous-types de responsable (affichés si le backend les renvoie).
const SUBTYPE_LABELS: Record<string, string> = {
  RESPONSABLE_COLLECTE: 'Responsable de collecte',
  RESPONSABLE_LOGISTIQUE: 'Responsable logistique',
  RESPONSABLE_PRESSOIR: 'Responsable du pressoir',
  CHEF_EQUIPE: "Chef d'équipe"
};

type StatusFilter = 'TOUS' | 'ACTIF' | 'SUSPENDU';

@Component({
  selector: 'app-admin',
  standalone: true,
  imports: [RouterLink],

  template: `
    <div class="page">

      <header class="page-head">
        <div>
          <p class="note">Administration</p>
          <h1>Gestion des comptes</h1>
          <p class="sub">Suspendez ou réactivez les comptes de la coopérative.</p>
        </div>

        <a routerLink="/kpis" class="btn outline">Consulter les KPI</a>
      </header>

      <!-- Compteurs -->
      <div class="stats">
        <div class="stat sage">
          <span class="stat__v">{{ users().length }}</span>
          <span class="stat__k">comptes</span>
        </div>
        <div class="stat sand">
          <span class="stat__v">{{ activeCount() }}</span>
          <span class="stat__k">actifs</span>
        </div>
        <div class="stat paper">
          <span class="stat__v">{{ suspendedCount() }}</span>
          <span class="stat__k">suspendus</span>
        </div>
      </div>

      <section class="card">

        <!-- Recherche et filtres -->
        <div class="toolbar">
          <label class="search">
            Rechercher
            <input type="search" placeholder="Nom ou e-mail" [value]="query()"
                   (input)="query.set($any($event.target).value)" />
          </label>

          <label class="role-filter">
            Rôle
            <select (change)="roleFilter.set($any($event.target).value)">
              <option value="TOUS" [selected]="roleFilter() === 'TOUS'">Tous les rôles</option>
              @for (r of roles; track r) {
                <option [value]="r" [selected]="roleFilter() === r">{{ ROLE_LABELS[r] }}</option>
              }
            </select>
          </label>
        </div>

        <div class="filters" role="group" aria-label="Filtrer par statut">
          <button type="button" class="chip" [class.on]="statusFilter() === 'TOUS'"
                  [attr.aria-pressed]="statusFilter() === 'TOUS'" (click)="statusFilter.set('TOUS')">
            Tous ({{ users().length }})
          </button>
          <button type="button" class="chip" [class.on]="statusFilter() === 'ACTIF'"
                  [attr.aria-pressed]="statusFilter() === 'ACTIF'" (click)="statusFilter.set('ACTIF')">
            Actifs ({{ activeCount() }})
          </button>
          <button type="button" class="chip" [class.on]="statusFilter() === 'SUSPENDU'"
                  [attr.aria-pressed]="statusFilter() === 'SUSPENDU'" (click)="statusFilter.set('SUSPENDU')">
            Suspendus ({{ suspendedCount() }})
          </button>
        </div>

        @if (error()) { <p class="error" role="alert">{{ error() }}</p> }

        <ul class="items">
          @for (u of filtered(); track u.id) {
            <li class="item" [class.off]="u.statutCompte === 'SUSPENDU'">

              <span class="avatar" aria-hidden="true">{{ initials(u.nomComplet) }}</span>

              <div class="who">
                <h3>{{ u.nomComplet }}</h3>
                <p class="mail">{{ u.email }}</p>
              </div>

              <span class="role">{{ roleText(u) }}</span>

              <span class="badge" [class.green]="u.statutCompte === 'ACTIF'" [class.red]="u.statutCompte === 'SUSPENDU'">
                {{ u.statutCompte === 'ACTIF' ? 'Actif' : 'Suspendu' }}
              </span>

              <div class="act">
                <!-- Une seule action : l'inverse du statut actuel. -->
                @if (u.statutCompte === 'ACTIF') {
                  @if (confirmId() === u.id) {
                    <span class="ask">Suspendre ce compte ?</span>
                    <button class="btn sm danger" type="button" [disabled]="busyId() === u.id" (click)="change(u, 'SUSPENDU')">
                      Confirmer
                    </button>
                    <button class="btn sm outline" type="button" (click)="confirmId.set(null)">Annuler</button>
                  } @else {
                    <button class="btn sm danger" type="button" [disabled]="busyId() === u.id" (click)="confirmId.set(u.id)">
                      Suspendre
                    </button>
                  }
                } @else {
                  <button class="btn sm" type="button" [disabled]="busyId() === u.id" (click)="change(u, 'ACTIF')">
                    Activer
                  </button>
                }
              </div>
            </li>
          } @empty {
            <li class="empty">
              {{ loading() ? 'Chargement…' : (users().length ? 'Aucun compte ne correspond à votre recherche.' : 'Aucun utilisateur.') }}
            </li>
          }
        </ul>
      </section>
    </div>
  `,

  styles: [
    UI_STYLES,
    `
      /* ---- Compteurs ---- */
      .stats { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 14px; }
      .stat { display: flex; flex-direction: column; gap: 2px; padding: 14px 18px 12px;
        border-radius: 26px 18px 28px 16px / 18px 28px 16px 26px; }
      .stat.sage { background: var(--sage-soft); }
      .stat.sand { background: var(--sand); }
      .stat.paper { background: var(--paper); border: 1px solid rgba(107, 74, 50, .25); }
      .stat__v { font-family: var(--font-display); font-size: clamp(1.7rem, 3vw, 2.3rem); line-height: 1.1; color: var(--olive-deep); }
      .stat__k { font-family: var(--font-hand); font-size: 1.25rem; line-height: 1.1; color: var(--ink-soft); }
      @media (max-width: 520px) { .stats { grid-template-columns: 1fr; } }

      /* ---- Recherche et filtres ---- */
      .toolbar { display: flex; gap: 16px; flex-wrap: wrap; align-items: flex-end; margin-bottom: 14px; }
      .search { flex: 1 1 260px; }
      .role-filter { flex: 0 1 240px; }
      .filters { display: flex; gap: 10px; flex-wrap: wrap; margin-bottom: 6px; }
      .chip { min-height: 44px; padding: 0 20px; cursor: pointer; font-family: var(--font-display); font-size: 1.2rem; color: var(--ink);
        background: #fffdf6; border: 1.4px solid rgba(107, 74, 50, .45);
        border-radius: 22px 14px 20px 14px / 14px 22px 14px 20px; transition: border-color .2s, background-color .2s; }
      .chip:hover { border-color: var(--olive); }
      .chip.on { border-color: var(--olive); background: var(--sage-soft); color: var(--olive-deep); }

      /* ---- Liste des comptes ---- */
      .items { list-style: none; padding: 0; margin-top: 16px; display: flex; flex-direction: column; gap: 12px; }
      .item { display: flex; align-items: center; gap: 16px; flex-wrap: wrap; padding: 14px 20px; background: #fffdf6;
        border: 1.3px solid rgba(107, 74, 50, .4); border-radius: 26px 18px 28px 16px / 18px 28px 16px 26px; }
      .item.off { background: #f7f2e6; }
      .item.off .who h3, .item.off .avatar { opacity: .7; }

      .avatar { flex: none; width: 46px; height: 46px; display: grid; place-items: center; border-radius: 50% 46% 52% 48%;
        background: var(--sage); border: 1.3px solid rgba(63, 77, 44, .45); font-family: var(--font-display); font-size: 1.3rem; color: var(--olive-deep); }
      .who { flex: 1 1 220px; min-width: 0; }
      .who h3 { font-size: 1.4rem; line-height: 1.1; }
      .mail { color: var(--muted); font-size: .92rem; overflow-wrap: anywhere; margin: 2px 0 0; }
      .role { font-family: var(--font-hand); font-size: 1.3rem; color: var(--ink-soft); flex: 0 1 190px; }
      .act { display: flex; gap: 10px; align-items: center; flex-wrap: wrap; justify-content: flex-end; min-width: 150px; }
      .ask { font-family: var(--font-display); font-style: italic; font-size: 1.1rem; color: #8e2f20; }

      li.empty { list-style: none; padding: 34px 8px; }
    `
  ]
})
export class Admin {
  private api = inject(Api);

  readonly ROLE_LABELS = ROLE_LABELS;
  readonly roles = Object.keys(ROLE_LABELS) as Role[];

  // Liste des utilisateurs.
  users = signal<User[]>([]);
  loading = signal(true);

  // Les identifiants MongoDB sont des chaînes.
  busyId = signal<string | null>(null);
  // Compte dont la suspension attend une confirmation.
  confirmId = signal<string | null>(null);

  error = signal('');

  // Recherche et filtres.
  query = signal('');
  statusFilter = signal<StatusFilter>('TOUS');
  roleFilter = signal<Role | 'TOUS'>('TOUS');

  activeCount = computed(() => this.users().filter(u => u.statutCompte === 'ACTIF').length);
  suspendedCount = computed(() => this.users().filter(u => u.statutCompte === 'SUSPENDU').length);

  // Liste affichée : recherche + statut + rôle, triée par nom.
  filtered = computed(() => {
    const q = this.query().trim().toLowerCase();
    const status = this.statusFilter();
    const role = this.roleFilter();

    return this.users()
      .filter(u => status === 'TOUS' || u.statutCompte === status)
      .filter(u => role === 'TOUS' || u.role === role)
      .filter(u =>
        !q
        || (u.nomComplet ?? '').toLowerCase().includes(q)
        || (u.email ?? '').toLowerCase().includes(q)
      )
      .sort((a, b) => (a.nomComplet ?? '').localeCompare(b.nomComplet ?? '', 'fr'));
  });

  constructor() {
    this.api.getUsers().subscribe({
      next: list => {
        this.users.set(list);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Impossible de charger les utilisateurs.');
        this.loading.set(false);
      }
    });
  }

  // Convertit le rôle technique en libellé lisible.
  roleLabel(role: Role): string {
    return ROLE_LABELS[role] ?? role;
  }

  // Affiche le sous-type du responsable s'il est fourni, sinon le rôle principal.
  roleText(user: User): string {
    const subtype = (user as unknown as Record<string, unknown>)['typeResponsable'];
    if (typeof subtype === 'string' && subtype) {
      return SUBTYPE_LABELS[subtype] ?? subtype;
    }
    return this.roleLabel(user.role);
  }

  // Initiales affichées dans la pastille du compte.
  initials(name?: string | null): string {
    const parts = (name ?? '').trim().split(/\s+/).filter(Boolean);
    if (parts.length === 0) return '?';
    return (parts[0][0] + (parts.length > 1 ? parts[1][0] : '')).toUpperCase();
  }

  // Modifie le statut d'un compte.
  change(user: User, statutCompte: User['statutCompte']): void {
    this.busyId.set(user.id);
    this.error.set('');

    this.api.setUserStatut(user.id, statutCompte).subscribe({
      next: () => {
        // Met à jour uniquement l'utilisateur concerné.
        this.users.update(list =>
          list.map(u =>
            u.id === user.id ? { ...u, statutCompte } : u
          )
        );

        this.busyId.set(null);
        this.confirmId.set(null);
      },
      error: () => {
        this.error.set('Le changement de statut a échoué. Réessayez.');
        this.busyId.set(null);
      }
    });
  }
}

import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { Api, NotificationResponse } from '../../core/api/api';
import { UI_STYLES } from '../../shared/ui-styles';
import { OcBranch } from '../../shared/art/oc-branch';

type NotificationFilter = 'TOUTES' | 'NON_LUES' | 'LUES';
type IconKind = 'doc' | 'leaf' | 'truck' | 'press' | 'box' | 'bell';

/* Libellés français des types définis dans le backend. */
const TYPE_LABELS: Record<string, string> = {
  NOUVELLE_DECLARATION: 'Nouvelle déclaration',
  MATURITE_SIGNALEE: 'Maturité signalée',
  DECLARATION_VALIDEE: 'Déclaration validée',
  DECLARATION_REJETEE: 'Déclaration rejetée',
  TOURNEE_PLANIFIEE: 'Tournée planifiée',
  TOURNEE_MODIFIEE: 'Tournée modifiée',
  TOURNEE_ANNULEE: 'Tournée annulée',
  NOUVELLE_TOURNEE_CHEF_EQUIPE: 'Nouvelle tournée attribuée',
  DEMANDE_VERIF_RESOURCES_LOGISTIQUE: 'Vérification des ressources demandée',
  DISPO_CONFIRMEE_RESP_COLLECTE: 'Disponibilité confirmée',
  VERIF_DISPO_PRESSOIR: 'Vérification du pressoir demandée',
  PRESSOIR_PRET_CHEF_EQUIPE: 'Pressoir prêt'
};

@Component({
  selector: 'app-notifications',
  standalone: true,
  imports: [DatePipe, OcBranch],

  template: `
    <div class="page">

      <header class="page-head">
        <div>
          <p class="note">Votre activité</p>
          <h1>Notifications</h1>
          <p class="sub">Consultez les informations et les mises à jour qui vous concernent.</p>
        </div>

        <div class="head-actions">
          <button class="btn sm outline" type="button" (click)="loadNotifications()" [disabled]="loading()">
            Actualiser
          </button>
          <button class="btn sm" type="button" (click)="markAllAsRead()" [disabled]="unreadCount() === 0 || loading()">
            Tout marquer comme lu
          </button>
        </div>
      </header>

      <!-- Compteurs -->
      <div class="stats">
        <div class="stat sage">
          <span class="stat__v">{{ notifications().length }}</span>
          <span class="stat__k">au total</span>
        </div>
        <div class="stat sand">
          <span class="stat__v">{{ unreadCount() }}</span>
          <span class="stat__k">non lues</span>
        </div>
        <div class="stat paper">
          <span class="stat__v">{{ notifications().length - unreadCount() }}</span>
          <span class="stat__k">lues</span>
        </div>
      </div>

      <section class="card list-card">

        <!-- Filtres -->
        <div class="filters" role="group" aria-label="Filtrer les notifications">
          <button type="button" class="chip" [class.on]="filter() === 'TOUTES'"
                  [attr.aria-pressed]="filter() === 'TOUTES'" (click)="changeFilter('TOUTES')">Toutes</button>
          <button type="button" class="chip" [class.on]="filter() === 'NON_LUES'"
                  [attr.aria-pressed]="filter() === 'NON_LUES'" (click)="changeFilter('NON_LUES')">Non lues</button>
          <button type="button" class="chip" [class.on]="filter() === 'LUES'"
                  [attr.aria-pressed]="filter() === 'LUES'" (click)="changeFilter('LUES')">Lues</button>
        </div>

        @if (error()) {
          <p class="error" role="alert">{{ error() }}</p>
        }

        <ul class="items">
          @for (n of notifications(); track n.id) {
            <li class="item" [class.unread]="!n.lue" [class.red]="isNegative(n.type)">

              <span class="ico" aria-hidden="true">
                <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor"
                     stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round">
                  @switch (iconKind(n.type)) {
                    @case ('doc') { <path d="M7 3h8l4 4v14H7z M15 3v4h4 M10 12h6 M10 16h6"/> }
                    @case ('leaf') { <path d="M5 19C5 10 11 5 20 5c0 9-5 15-14 15 M5 19L13 11"/> }
                    @case ('truck') { <path d="M2 7h11v9H2z M13 10h5l3 3v3h-8z"/><circle cx="7" cy="18" r="2"/><circle cx="17" cy="18" r="2"/> }
                    @case ('press') { <path d="M12 3v8 M6 11h12 M8 11v9 M16 11v9 M6 20h12"/> }
                    @case ('box') { <path d="M3 8l9-5 9 5v9l-9 5-9-5z M3 8l9 5 9-5 M12 13v9"/> }
                    @default { <path d="M6 16v-5a6 6 0 0 1 12 0v5l2 2H4z M10 21h4"/> }
                  }
                </svg>
              </span>

              <div class="item__body">
                <div class="item__top">
                  <h3>{{ label(n.type) }}</h3>
                  @if (!n.lue) {
                    <span class="badge green">Non lue</span>
                  }
                </div>

                <p class="msg">{{ n.message }}</p>

                <p class="meta">
                  <span>{{ n.dateCreation | date: "dd/MM/yyyy 'à' HH:mm" }}</span>
                  @if (n.refType) {
                    <span class="dotsep"></span>
                    <span>{{ n.refType }}</span>
                  }
                </p>
              </div>

              @if (!n.lue) {
                <button class="btn sm outline read" type="button" (click)="markAsRead(n)" [disabled]="loading()">
                  Marquer comme lue
                </button>
              }
            </li>
          } @empty {
            <li class="empty">
              @if (loading()) {
                Chargement…
              } @else if (!error()) {
                <oc-branch class="empty-art" aria-hidden="true" />
                <span class="empty-title">Aucune notification</span>
                <span>Il n'y a rien dans cette catégorie pour le moment.</span>
              }
            </li>
          }
        </ul>
      </section>
    </div>
  `,

  styles: [
    UI_STYLES,
    `
      .head-actions { display: flex; gap: 10px; flex-wrap: wrap; align-items: center; }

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

      /* ---- Filtres ---- */
      .filters { display: flex; gap: 10px; flex-wrap: wrap; margin-bottom: 4px; }
      .chip { min-height: 44px; padding: 0 20px; cursor: pointer; font-family: var(--font-display); font-size: 1.2rem; color: var(--ink);
        background: #fffdf6; border: 1.4px solid rgba(107, 74, 50, .45);
        border-radius: 22px 14px 20px 14px / 14px 22px 14px 20px; transition: border-color .2s, background-color .2s; }
      .chip:hover { border-color: var(--olive); }
      .chip.on { border-color: var(--olive); background: var(--sage-soft); color: var(--olive-deep); }

      /* ---- Liste ---- */
      .items { list-style: none; display: flex; flex-direction: column; gap: 14px; margin-top: 16px; padding: 0; }
      .item { position: relative; display: flex; align-items: flex-start; gap: 14px; padding: 18px 20px 18px 26px; background: #fffdf6;
        border: 1.3px solid rgba(107, 74, 50, .4); border-radius: 26px 18px 28px 16px / 18px 28px 16px 26px; }
      .item::before { content: ''; position: absolute; left: 10px; top: 18px; bottom: 18px; width: 5px; border-radius: 4px; background: rgba(107, 74, 50, .25); }
      .item.unread::before { background: var(--olive); }
      .item.unread { background: #fbfaef; }
      .item.red::before { background: #8e2f20; }
      .item.red { background: #fbf1ec; }

      .ico { flex: none; width: 44px; height: 44px; display: grid; place-items: center; color: var(--olive-deep);
        background: var(--sage-soft); border-radius: 50% 46% 52% 48%; border: 1.2px solid rgba(63, 77, 44, .35); }
      .item.red .ico { color: #8e2f20; background: #f3dcd2; border-color: rgba(142, 47, 32, .35); }

      .item__body { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 4px; }
      .item__top { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
      h3 { font-size: 1.45rem; line-height: 1.1; }
      .msg { color: var(--ink-soft); line-height: 1.5; overflow-wrap: anywhere; margin: 2px 0; }
      .meta { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; color: var(--muted); font-size: .92rem; }
      .dotsep { width: 5px; height: 5px; border-radius: 50%; background: var(--clay); }
      .read { flex: none; align-self: center; }

      li.empty { list-style: none; padding: 34px 8px; display: flex; flex-direction: column; align-items: center; gap: 6px; text-align: center; }
      .empty-art { width: 70px; opacity: .85; margin-bottom: 6px; }
      .empty-title { font-family: var(--font-display); font-size: 1.5rem; color: var(--ink); }

      @media (max-width: 650px) {
        .item { flex-wrap: wrap; }
        .read { margin-left: 58px; }
      }
    `
  ]
})
export class Notifications {
  private api = inject(Api);

  notifications = signal<NotificationResponse[]>([]);
  filter = signal<NotificationFilter>('TOUTES');
  loading = signal(false);
  error = signal('');

  unreadCount = computed(
    () => this.notifications().filter(n => !n.lue).length
  );

  constructor() {
    this.loadNotifications();
  }

  /* =========================================================
     CHARGEMENT
     ========================================================= */

  // Charge les notifications selon le filtre sélectionné.
  loadNotifications(): void {
    this.loading.set(true);
    this.error.set('');

    let lue: boolean | undefined;
    if (this.filter() === 'NON_LUES') lue = false;
    else if (this.filter() === 'LUES') lue = true;

    this.api.getNotifications(lue, 0, 20).subscribe({
      next: data => {
        this.notifications.set(data);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Impossible de charger les notifications.');
        this.loading.set(false);
      }
    });
  }

  // Change le filtre et recharge la liste.
  changeFilter(filter: NotificationFilter): void {
    this.filter.set(filter);
    this.loadNotifications();
  }

  /* =========================================================
     MARQUER COMME LUE
     ========================================================= */

  markAsRead(notification: NotificationResponse): void {
    if (notification.lue) return;

    this.api.marquerNotificationLue(notification.id).subscribe({
      next: updated => {
        if (this.filter() === 'NON_LUES') {
          this.notifications.update(list => list.filter(item => item.id !== updated.id));
        } else {
          this.notifications.update(list => list.map(item => (item.id === updated.id ? updated : item)));
        }
      },
      error: () => this.error.set('Impossible de marquer cette notification comme lue.')
    });
  }

  markAllAsRead(): void {
    if (this.unreadCount() === 0) return;

    this.loading.set(true);
    this.error.set('');

    this.api.marquerToutesNotificationsLues().subscribe({
      next: () => {
        if (this.filter() === 'NON_LUES') {
          this.notifications.set([]);
        } else {
          this.notifications.update(list => list.map(item => ({ ...item, lue: true })));
        }
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Impossible de marquer toutes les notifications comme lues.');
        this.loading.set(false);
      }
    });
  }

  /* =========================================================
     AFFICHAGE
     ========================================================= */

  label(type: string): string {
    return TYPE_LABELS[type] ?? type;
  }

  // Rejet ou annulation : affichés avec le liseré rouge.
  isNegative(type: string): boolean {
    return type.includes('REJETEE') || type.includes('ANNULEE');
  }

  // Choisit le pictogramme selon la catégorie de notification.
  iconKind(type: string): IconKind {
    if (type.includes('DECLARATION')) return 'doc';
    if (type.includes('MATURITE')) return 'leaf';
    if (type.includes('TOURNEE')) return 'truck';
    if (type.includes('PRESSOIR')) return 'press';
    if (type.includes('RESOURCES') || type.includes('RESSOURCES') || type.includes('DISPO')) return 'box';
    return 'bell';
  }
}

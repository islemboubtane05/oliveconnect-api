import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { catchError, forkJoin, of } from 'rxjs';
import {
  Api,
  Declaration,
  Kpi,
  Tournee,
  TypeKPI
} from '../../core/api/api';
import { AuthService } from '../../core/auth/auth.service';
import { UI_STYLES } from '../../shared/ui-styles';
import { ChartDatum, OcBars, OcDonut, OcGauge, PALETTE } from '../../shared/charts';

/* Libellés lisibles des types de KPI du backend. */
const TYPE_LABELS: Record<string, string> = {
  RENDEMENT: 'Rendement',
  DELAI_COLLECTE: 'Délai de collecte',
  TAUX_REMPLISSAGE: 'Taux de remplissage'
};

/* Couleurs des statuts de déclaration (graphique d'activité). */
const STATUT_COLORS: Record<string, string> = {
  SOUMISE: '#b99572',
  VALIDEE: '#8a9a5b',
  PLANIFIEE: '#5a6b3a',
  EN_COURS: '#6b4a32',
  TERMINEE: '#3f4d2c',
  REJETEE: '#8e2f20',
  ANNULEE: '#9b9588'
};
const STATUT_LABELS: Record<string, string> = {
  SOUMISE: 'Soumise', VALIDEE: 'Validée', PLANIFIEE: 'Planifiée', EN_COURS: 'En cours',
  TERMINEE: 'Terminée', REJETEE: 'Rejetée', ANNULEE: 'Annulée'
};

const avg = (l: number[]) => (l.length ? Math.round((l.reduce((s, n) => s + n, 0) / l.length) * 100) / 100 : null);

@Component({
  selector: 'app-kpis',
  standalone: true,
  imports: [FormsModule, OcBars, OcDonut, OcGauge],
  template: `
    <div class="page">

      <header class="page-head">
        <div>
          <p class="note">Analyses</p>
          <h1>Indicateurs</h1>
          <p class="sub">Suivez la collecte et le pressage en un coup d'œil.</p>
        </div>
        <span class="spacer"></span>
        <button class="btn outline" type="button" (click)="exportCsv()" [disabled]="!kpis().length">
          Exporter en CSV
        </button>
      </header>

      <!-- ===== Filtres ===== -->
      <section class="card">
        <form class="row end" (ngSubmit)="load()" novalidate>
          <label>
            Période
            <input type="month" name="periode" [(ngModel)]="periode" placeholder="AAAA-MM" autocomplete="off" required />
          </label>

          <label>
            Type d'indicateur
            <select name="type" [(ngModel)]="type">
              <option value="">Tous les types</option>
              @for (t of types; track t) {
                <option [value]="t">{{ typeLabel(t) }}</option>
              }
            </select>
          </label>

          <label>
            Zone
            <input type="text" name="kpi-zone" [(ngModel)]="zone" placeholder="Toutes les zones" autocomplete="off" autocapitalize="off" spellcheck="false" />
          </label>

          <button class="btn" type="submit" [disabled]="!periode.trim() || loading()">
            {{ loading() ? 'Chargement…' : 'Filtrer' }}
          </button>

          @if (type || zone.trim()) {
            <button class="btn ghost" type="button" (click)="resetFilters()">Retirer les filtres</button>
          }
        </form>
      </section>

      @if (error()) {
        <p class="error" role="alert">{{ error() }}</p>
      }

      <!-- ===== Chiffres clés ===== -->
      <div class="tiles">
        <div class="tile"><b>{{ kpis().length }}</b><span>indicateurs calculés</span></div>
        <div class="tile"><b>{{ fmt(moyenne('RENDEMENT')) }}</b><span>rendement moyen (kg/ha)</span></div>
        <div class="tile"><b>{{ fmt(moyenne('DELAI_COLLECTE')) }}</b><span>délai moyen (jours)</span></div>
        <div class="tile"><b>{{ fmt(moyenne('TAUX_REMPLISSAGE')) }}</b><span>remplissage moyen (%)</span></div>
      </div>

      <!-- ===== Graphiques issus des KPI du backend ===== -->
      @if (kpis().length) {
        <div class="grid">

          @if (rows('RENDEMENT').length) {
            <section class="card">
              <h2>Rendement par verger</h2>
              <p class="sub">Kilos récoltés par hectare.</p>
              <oc-bars [data]="rows('RENDEMENT')" unite="kg/ha" />
            </section>
          }

          @if (rows('DELAI_COLLECTE').length) {
            <section class="card">
              <h2>Délai de collecte</h2>
              <p class="sub">Jours entre la déclaration et le début de la tournée.</p>
              <oc-bars [data]="rows('DELAI_COLLECTE')" unite="j" />
            </section>
          }

          @if (rows('TAUX_REMPLISSAGE').length) {
            <section class="card">
              <h2>Remplissage des bennes</h2>
              <p class="sub">Poids réceptionné par rapport à la capacité.</p>
              <div class="gauge-row">
                <oc-gauge [value]="moyenne('TAUX_REMPLISSAGE') ?? 0" [max]="100" [objectif]="85" unite="% en moyenne" />
                <oc-bars class="grow" [data]="rows('TAUX_REMPLISSAGE')" unite="%" />
              </div>
            </section>
          }

          <section class="card">
            <h2>Répartition par zone</h2>
            <p class="sub">Nombre d'indicateurs par zone.</p>
            <oc-donut [data]="zoneData()" [centre]="'' + kpis().length" sousCentre="indicateurs" ariaLabel="Indicateurs par zone" />
          </section>
        </div>
      } @else if (!loading()) {

        <section class="card sand why">
          @if ((type || zone.trim()) && (unfiltered()?.length ?? 0) > 0) {

            <!-- Le serveur a des résultats : ce sont les filtres qui les masquent -->
            <h2>Vos filtres masquent {{ unfiltered()?.length }} indicateur(s)</h2>
            <p class="sub">
              Pour <b>{{ periode }}</b>, le serveur a bien des résultats, mais aucun ne correspond
              @if (type) { au type <b>{{ typeLabel(type) }}</b> }
              @if (type && zone.trim()) { et }
              @if (zone.trim()) { à la zone <b>« {{ zone }} »</b> }.
            </p>

            @if (zonesDisponibles().length) {
              <p class="hint">Zones disponibles :</p>
              <div class="chips">
                @for (z of zonesDisponibles(); track z) {
                  <button class="chip" type="button" (click)="useZone(z)">{{ z }}</button>
                }
              </div>
            }
            <div class="row"><button class="btn" type="button" (click)="resetFilters()">Retirer les filtres</button></div>

          } @else {

            <!-- Aucune donnée, même sans filtre -->
            <h2>Aucun indicateur pour cette période</h2>
            <p class="sub">
              Le serveur a répondu correctement, mais il n'a trouvé aucune donnée à calculer pour <b>{{ periode }}</b>.
              Chaque indicateur a besoin de données précises :
            </p>
            <ul class="needs">
              <li><b>Rendement</b> : des vergers dont le rendement actuel (kg/ha) est renseigné.</li>
              <li><b>Délai de collecte</b> : des tournées qui démarrent dans le mois choisi, avec des déclarations rattachées.</li>
              <li><b>Taux de remplissage</b> : des réceptions au pressoir dans le mois choisi, pour des tournées équipées de bennes avec une capacité.</li>
            </ul>

            <div class="row">
              <button class="btn outline" type="button" (click)="probeMonths()" [disabled]="probing()">
                {{ probing() ? 'Recherche…' : 'Chercher un mois avec des données' }}
              </button>
            </div>

            @if (foundMonths(); as fm) {
              @if (fm.length) {
                <p class="hint">Mois qui contiennent des indicateurs :</p>
                <div class="chips">
                  @for (m of fm; track m.periode) {
                    <button class="chip" type="button" (click)="setPeriode(m.periode)">{{ m.periode }} · {{ m.count }}</button>
                  }
                </div>
              } @else {
                <p class="error">Aucun résultat sur les 12 derniers mois : il manque des données côté serveur (voir la liste ci-dessus).</p>
              }
            }
          }
        </section>
      }

      <!-- ===== Activité en direct (calculée ici à partir des déclarations et tournées) ===== -->
      @if (isCollecte()) {
        <section class="card sage activity">
          <h2>Activité de la coopérative</h2>
          <p class="sub">Mise à jour en direct à partir des déclarations et des tournées.</p>

          @if (!declarations().length && !tournees().length) {
            <p class="empty">{{ activityLoading() ? 'Chargement…' : 'Pas encore d’activité à afficher.' }}</p>
          } @else {
            <div class="tiles slim">
              <div class="tile"><b>{{ declarations().length }}</b><span>déclarations</span></div>
              <div class="tile"><b>{{ fmt(totalEstime()) }}</b><span>kg estimés</span></div>
              <div class="tile"><b>{{ fmt(totalRecolte()) }}</b><span>kg récoltés</span></div>
              <div class="tile"><b>{{ tauxValidation() === null ? '—' : tauxValidation() + ' %' }}</b><span>taux de validation</span></div>
            </div>

            <div class="grid inner">
              <div>
                <h3>Déclarations par statut</h3>
                <oc-donut [data]="statutData()" [centre]="'' + declarations().length" sousCentre="déclarations" ariaLabel="Déclarations par statut" />
              </div>
              <div>
                <h3>Planifiées ou urgentes</h3>
                <oc-donut [data]="typeData()" [centre]="'' + declarations().length" sousCentre="déclarations" ariaLabel="Déclarations par type" />
              </div>
              <div>
                <h3>Kilos estimés par verger</h3>
                <oc-bars [data]="volumeData()" unite="kg" />
              </div>
              <div>
                <h3>Réalisation de la récolte</h3>
                <p class="hint">Quantité récoltée par rapport à l'estimation.</p>
                <oc-gauge [value]="realisation()" [max]="100" [objectif]="90" unite="% récolté" />
              </div>
            </div>
          }
        </section>
      }

      <!-- ===== Détail de chaque indicateur ===== -->
      @if (kpis().length) {
        <section class="card">
          <h2>Détail des indicateurs</h2>
          <div class="detail">
            @for (k of kpis(); track k.id) {
              <article class="kpi">
                <p class="kpi__type">{{ typeLabel(k.typeKPI) }}</p>
                <div class="metric"><strong>{{ k.valeur }}</strong><span>{{ k.unite || '' }}</span></div>
                <p class="hint">
                  {{ k.periode }}@if (k.zone) { — {{ k.zone }} }
                  @if (k.verger) { <br>Verger : {{ vergerLabel(k) }} }
                </p>
              </article>
            }
          </div>
        </section>
      }

      @if (isAdmin()) {
        <section class="card">
          <h2>Calculer et mettre en cache les indicateurs</h2>
          <p class="sub">Cette action demande au backend de calculer et de mettre en cache les indicateurs de la période sélectionnée.</p>
          <button class="btn" type="button" (click)="cacheKpis()" [disabled]="loading() || !periode.trim()">
            Calculer les indicateurs
          </button>
        </section>
      }
    </div>
  `,
  styles: [
    UI_STYLES,
    `
      /* Chrome colorie en bleu les champs auto-remplis : on garde la couleur du papier. */
      input:-webkit-autofill, input:-webkit-autofill:focus {
        -webkit-box-shadow: 0 0 0 1000px #fffdf6 inset; -webkit-text-fill-color: var(--ink); font-family: var(--font-body);
      }

      /* ---- Mise en page autonome (même rendu quel que soit ui-styles.ts) ---- */
      .page { max-width: 1180px; margin: 0 auto; padding: clamp(32px, 4vw, 56px) clamp(20px, 4vw, 48px) 110px; display: flex; flex-direction: column; gap: 40px; }
      .page-head { display: flex; gap: 20px; align-items: flex-end; flex-wrap: wrap; }
      .page-head h1 { display: block; width: fit-content; padding-bottom: 12px; position: relative; }
      .page-head h1::after { content: ''; position: absolute; left: 0; bottom: 0; width: min(100%, 220px); height: 9px;
        background: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 120 9' preserveAspectRatio='none'%3E%3Cpath d='M1 5C14 1 22 8 36 4S58 2 72 5 100 3 119 4' fill='none' stroke='%235a6b3a' stroke-width='2' stroke-linecap='round'/%3E%3C/svg%3E") left / 100% 100% no-repeat; }
      .note { display: block; width: fit-content; }
      .tiles { display: grid; grid-template-columns: repeat(auto-fit, minmax(210px, 1fr)); gap: 18px; }
      .tile { display: flex; flex-direction: column; gap: 4px; padding: 20px 24px; border-radius: 26px 18px 24px 16px / 18px 26px 16px 24px; background: var(--sage-soft); border: 1px solid rgba(107, 74, 50, .25); }
      .tile:nth-child(2n) { background: var(--sand); }
      .tile:nth-child(3n) { background: var(--paper-deep); }
      .tile b { display: block; font-family: var(--font-display); font-weight: 400; font-size: clamp(2.2rem, 3.6vw, 3rem); line-height: 1.05; color: var(--olive-deep); }
      .tile span { font-family: var(--font-hand); font-size: 1.4rem; line-height: 1.1; color: var(--ink-soft); }
      .card h2 { margin-bottom: 10px; }
      .card .sub { margin-top: 0; margin-bottom: 14px; }
      .chips { display: flex; gap: 10px; flex-wrap: wrap; margin: 8px 0 16px; }
      .chip { padding: 6px 18px; border-radius: 999px; border: 1.3px solid rgba(107, 74, 50, .5); background: transparent; font-family: var(--font-display); font-style: italic; font-size: 1.1rem; cursor: pointer; color: var(--ink-soft); transition: background-color .2s; }
      .chip:hover { background: var(--sage); }
      .hint { font-family: var(--font-body); font-style: normal; font-size: .95rem; color: var(--muted); }
      .row { display: flex; gap: 16px; flex-wrap: wrap; align-items: center; }
      .row.end { align-items: flex-end; gap: 18px 22px; }
      .spacer { flex: 1; }
      form label { display: flex; flex-direction: column; gap: 8px; }
      .why { display: flex; flex-direction: column; gap: 8px; }
      .why .row { margin-top: 14px; }
      .why .btn { margin-top: 6px; }

      .grid { grid-template-columns: repeat(auto-fit, minmax(380px, 1fr)); gap: 26px; }
      .grow { flex: 1; min-width: 220px; }
      .gauge-row { display: flex; gap: 22px; align-items: center; flex-wrap: wrap; margin-top: 8px; }
      .tiles.slim { margin: 16px 0 22px; }
      .inner { margin-top: 6px; }
      .inner h3 { margin-bottom: 8px; }
      .activity { background: var(--sage-soft); }

      .why .needs { list-style: none; display: flex; flex-direction: column; gap: 10px; margin: 14px 0; }
      .why .needs li { position: relative; padding-left: 34px; }
      .why .needs li::before { content: ''; position: absolute; left: 0; top: .3em; width: 22px; height: 18px; transform: rotate(-12deg);
        background: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 26 14'%3E%3Cpath d='M0 7C7 1 18 1 26 7C18 13 7 13 0 7Z' fill='%238a9a5b' stroke='%234b5a30' stroke-width='.9'/%3E%3Cpath d='M2 7H23' stroke='%234b5a30' stroke-width='.7'/%3E%3C/svg%3E") center / contain no-repeat; }

      .detail { display: grid; grid-template-columns: repeat(auto-fill, minmax(230px, 1fr)); gap: 14px; margin-top: 8px; }
      .kpi { padding: 16px 18px; background: #fffdf6; border: 1.3px solid rgba(107, 74, 50, .4); border-radius: 24px 16px 26px 14px / 16px 26px 14px 24px; }
      .kpi__type { font-family: var(--font-hand); font-size: 1.4rem; line-height: 1; color: var(--olive-line); }
      .metric { display: flex; align-items: baseline; gap: 10px; margin: 6px 0 4px; }
      .metric strong { font-family: var(--font-display); font-weight: 400; font-size: 2.4rem; line-height: 1; color: var(--olive-deep); }
      .metric span { color: var(--ink-soft); }
    `
  ]
})
export class Kpis {
  private api = inject(Api);
  private auth = inject(AuthService);

  kpis = signal<Kpi[]>([]);
  // Résultat du même mois SANS filtre (rempli seulement si le résultat filtré est vide).
  loading = signal(true);
  error = signal('');

  // La période est transmise directement au backend (format AAAA-MM).
  periode = new Date().toISOString().slice(0, 7);

  type = '';
  zone = '';

  // Valeurs possibles à ajuster selon l'enum TypeKPI du backend.
  types: TypeKPI[] = [
    'RENDEMENT',
    'DELAI_COLLECTE',
    'TAUX_REMPLISSAGE'
  ];

  isAdmin = computed(
    () => this.auth.role() === 'ADMINISTRATEUR'
  );

  // Le responsable de collecte peut lire les déclarations et les tournées.
  isCollecte = computed(
    () =>
      this.auth.role() === 'RESPONSABLE' &&
      this.auth.typeResponsable() === 'RESPONSABLE_COLLECTE'
  );

  /* ---- Activité (déclarations + tournées) ---- */
  declarations = signal<Declaration[]>([]);
  tournees = signal<Tournee[]>([]);
  activityLoading = signal(false);

  constructor() {
    this.load();
    if (this.isCollecte()) {
      this.loadActivity();
    }
  }

  // Charge les indicateurs selon la période, le type et la zone.
  load(): void {
    if (!this.periode.trim()) return;

    this.loading.set(true);
    this.error.set('');

    this.api.getKpis(
      this.periode.trim(),
      this.type ? this.type as TypeKPI : undefined,
      this.zone.trim() || undefined
    ).subscribe({
      next: list => {
        this.kpis.set(list);
        this.loading.set(false);
        this.diagnose(list);
      },
      error: () => {
        this.error.set(
          'Impossible de charger les indicateurs.'
        );
        this.loading.set(false);
      }
    });
  }

  /* ---- Aide au diagnostic quand le serveur renvoie une liste vide ---- */
  unfiltered = signal<Kpi[] | null>(null);
  foundMonths = signal<{ periode: string; count: number }[] | null>(null);
  probing = signal(false);

  zonesDisponibles = computed<string[]>(() => [
    ...new Set((this.unfiltered() ?? []).map(k => k.zone).filter((z): z is string => !!z))
  ]);

  // Si la liste est vide avec des filtres, on redemande sans filtre pour savoir qui est en cause.
  private diagnose(list: Kpi[]): void {
    this.foundMonths.set(null);
    if (list.length) { this.unfiltered.set(null); return; }
    if (!(this.type || this.zone.trim())) { this.unfiltered.set([]); return; }

    this.api.getKpis(this.periode.trim()).subscribe({
      next: all => this.unfiltered.set(all),
      error: () => this.unfiltered.set(null)
    });
  }

  resetFilters(): void { this.type = ''; this.zone = ''; this.load(); }
  useZone(z: string): void { this.zone = z; this.load(); }
  setPeriode(p: string): void { this.periode = p; this.load(); }

  // Interroge les 12 derniers mois pour trouver ceux qui contiennent des indicateurs.
  probeMonths(): void {
    const months: string[] = [];
    const now = new Date();
    for (let i = 0; i < 12; i++) {
      const d = new Date(now.getFullYear(), now.getMonth() - i, 1);
      months.push(`${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`);
    }
    this.probing.set(true);
    forkJoin(months.map(p => this.api.getKpis(p).pipe(catchError(() => of([] as Kpi[]))))).subscribe(res => {
      this.foundMonths.set(res.map((l, i) => ({ periode: months[i], count: l.length })).filter(x => x.count > 0));
      this.probing.set(false);
    });
  }

  // Charge les données du graphique d'activité (échec silencieux : c'est un bonus).
  private loadActivity(): void {
    this.activityLoading.set(true);

    this.api.getDeclarations(undefined, undefined, 0, 200).subscribe({
      next: list => { this.declarations.set(list); this.activityLoading.set(false); },
      error: () => this.activityLoading.set(false)
    });

    this.api.getTournees(undefined, undefined, undefined, 0, 200).subscribe({
      next: list => this.tournees.set(list),
      error: () => { /* l'activité reste affichée sans les tournées */ }
    });
  }

  // Lance le calcul et le cache côté backend.
  cacheKpis(): void {
    if (!this.isAdmin() || !this.periode.trim()) return;

    this.loading.set(true);
    this.error.set('');

    this.api.cacheKpis(this.periode.trim()).subscribe({
      next: list => {
        this.kpis.set(list);
        this.loading.set(false);
        this.diagnose(list);
      },
      error: () => {
        this.error.set(
          'Le calcul des indicateurs a échoué.'
        );
        this.loading.set(false);
      }
    });
  }

  // Affiche le nom du verger si le snapshot en contient un.
  vergerLabel(kpi: Kpi): string {
    const verger = kpi.verger as
      | { nom?: string }
      | null
      | undefined;

    return verger?.nom || 'Non précisé';
  }

  /* =========================================================
     DONNÉES DES GRAPHIQUES
     ========================================================= */

  typeLabel(t: string): string {
    return TYPE_LABELS[t] ?? t;
  }

  fmt(n: number | null): string {
    return n === null || n === undefined ? '—' : new Intl.NumberFormat('fr-FR').format(Math.round(n * 10) / 10);
  }

  // Moyenne des valeurs d'un type de KPI (null s'il n'y en a pas).
  moyenne(t: TypeKPI): number | null {
    return avg(this.kpis().filter(k => k.typeKPI === t).map(k => k.valeur ?? 0));
  }

  // Une barre par verger pour un type de KPI donné.
  rows(t: TypeKPI): ChartDatum[] {
    return this.kpis()
      .filter(k => k.typeKPI === t)
      .map(k => ({ label: this.vergerLabel(k), value: k.valeur ?? 0 }))
      .sort((a, b) => b.value - a.value)
      .slice(0, 8);
  }

  zoneData = computed<ChartDatum[]>(() => {
    const m = new Map<string, number>();
    this.kpis().forEach(k => m.set(k.zone || 'Sans zone', (m.get(k.zone || 'Sans zone') ?? 0) + 1));
    return [...m.entries()].map(([label, value], i) => ({ label, value, color: PALETTE[i % PALETTE.length] }));
  });

  statutData = computed<ChartDatum[]>(() => {
    const m = new Map<string, number>();
    this.declarations().forEach(d => m.set(d.statutActuel, (m.get(d.statutActuel) ?? 0) + 1));
    return [...m.entries()].map(([s, value]) => ({ label: STATUT_LABELS[s] ?? s, value, color: STATUT_COLORS[s] ?? '#9b9588' }));
  });

  typeData = computed<ChartDatum[]>(() => {
    const l = this.declarations();
    return [
      { label: 'Planifiées', value: l.filter(d => d.type !== 'URGENTE').length, color: '#5a6b3a' },
      { label: 'Urgentes', value: l.filter(d => d.type === 'URGENTE').length, color: '#8e2f20' }
    ];
  });

  volumeData = computed<ChartDatum[]>(() => {
    const m = new Map<string, number>();
    this.declarations()
      .filter(d => !['REJETEE', 'ANNULEE'].includes(d.statutActuel))
      .forEach(d => {
        const nom = (d.verger as { nom?: string } | null)?.nom ?? 'Verger';
        m.set(nom, (m.get(nom) ?? 0) + (d.quantiteEstimee ?? 0));
      });
    return [...m.entries()].map(([label, value]) => ({ label, value }))
      .sort((a, b) => b.value - a.value).slice(0, 6);
  });

  totalEstime = computed<number>(() =>
    this.declarations().filter(d => !['REJETEE', 'ANNULEE'].includes(d.statutActuel))
      .reduce((s, d) => s + (d.quantiteEstimee ?? 0), 0));

  totalRecolte = computed<number>(() =>
    this.tournees().reduce((s, t) => s + (t.quantiteRecolteeKg ?? 0), 0));

  realisation = computed<number>(() => {
    const e = this.totalEstime();
    return e > 0 ? Math.min(100, Math.round((this.totalRecolte() / e) * 100)) : 0;
  });

  // Part des déclarations traitées qui ont été acceptées.
  tauxValidation = computed<number | null>(() => {
    const l = this.declarations();
    const refus = l.filter(d => d.statutActuel === 'REJETEE').length;
    const traitees = l.filter(d => d.statutActuel !== 'SOUMISE').length;
    return traitees > 0 ? Math.round(((traitees - refus) / traitees) * 100) : null;
  });

  // Exporte les indicateurs reçus du backend en CSV.
  exportCsv(): void {
    const lines = [
      'periode;typeKPI;zone;verger;valeur;unite'
    ];

    for (const k of this.kpis()) {
      lines.push([
        k.periode,
        k.typeKPI,
        k.zone || '',
        this.vergerLabel(k),
        k.valeur ?? '',
        k.unite || ''
      ].join(';'));
    }

    const blob = new Blob(
      ['\ufeff' + lines.join('\n')],
      { type: 'text/csv;charset=utf-8' }
    );

    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');

    a.href = url;
    a.download = 'kpis-oliveconnect.csv';
    a.click();

    URL.revokeObjectURL(url);
  }
}

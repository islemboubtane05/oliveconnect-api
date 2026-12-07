import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
  Api,
  Kpi,
  TypeKPI
} from '../../core/api/api';
import { AuthService } from '../../core/auth/auth.service';
import { UI_STYLES } from '../../shared/ui-styles';

// Couleurs utilisées pour distinguer les indicateurs.
const COLORS = [
  '#556B2F',
  '#8A9A5B',
  '#C4A37C',
  '#6B4A32',
  '#2E7D32',
  '#EF6C00'
];

interface Slice {
  label: string;
  value: number;
  color: string;
  dash: string;
  offset: number;
  pct: number;
}

@Component({
  selector: 'app-kpis',
  standalone: true,
  imports: [FormsModule],
  template: `
<div class="page">
<header class="row">
  <div>
    <h1>Indicateurs</h1>
  <p class="sub">
  Suivez la collecte et le pressage en un coup d'œil.
</p>
</div>

<span class="spacer"></span>

  <button
class="btn outline"
type="button"
(click)="exportCsv()"
  [disabled]="!kpis().length"
  >
  Exporter en CSV
</button>
</header>

<section class="card">
<form class="row" (ngSubmit)="load()" novalidate>
<label>
  Période
<input
type="text"
name="periode"
  [(ngModel)]="periode"
placeholder="Ex. 2026-12"
required
/>
</label>

<label>
Type d'indicateur
<select name="type" [(ngModel)]="type">
<option value="">Tous les types</option>
@for (t of types; track t) {
  <option [value]="t">{{ t }}</option>
}
</select>
</label>

<label>
Zone
<input
type="text"
name="zone"
  [(ngModel)]="zone"
placeholder="Toutes les zones"
  />
  </label>

  <button
class="btn"
type="submit"
style="align-self:flex-end"
  [disabled]="!periode.trim()"
  >
  Filtrer
  </button>
  </form>
  </section>

@if (error()) {
  <p class="error" role="alert">{{ error() }}</p>
}

<div class="grid">
  @for (k of kpis(); track k.id) {
  <section class="card">
    <h2>{{ k.typeKPI }}</h2>

  <p class="sub">
    {{ k.periode }}
@if (k.zone) {
  — {{ k.zone }}
  }
  </p>

  <div class="metric">
    <strong>{{ k.valeur ?? 0 }}</strong>
  <span>{{ k.unite || '' }}</span>
  </div>

@if (k.verger) {
    <p class="sub">
      Verger : {{ vergerLabel(k) }}
    </p>
  }
  </section>
} @empty {
<p class="empty card">
  {{
  loading()
    ? 'Chargement…'
    : 'Aucun indicateur pour cette période.'
}}
</p>
}
</div>

@if (isAdmin()) {
  <section class="card">
    <h2>Calculer et mettre en cache les indicateurs</h2>

  <p class="sub">
    Cette action demande au backend de calculer et de mettre
  en cache les indicateurs de la période sélectionnée.
  </p>

  <button
  class="btn"
  type="button"
  (click)="cacheKpis()"
    [disabled]="loading() || !periode.trim()"
    >
    Calculer les indicateurs
  </button>
  </section>
}
</div>
  `,
  styles: [
    UI_STYLES,
    `
  .grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(250px, 1fr));
  gap: 16px;
}

.metric {
  display: flex;
  align-items: baseline;
  gap: 10px;
  margin: 20px 0;
}

.metric strong {
  font-size: 2rem;
  color: #556B2F;
}

.metric span {
  font-size: 0.95rem;
  color: #666;
}
`
  ]
})
export class Kpis {
  private api = inject(Api);
  private auth = inject(AuthService);

  kpis = signal<Kpi[]>([]);
  loading = signal(true);
  error = signal('');

  // La période est transmise directement au backend.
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

  constructor() {
    this.load();
  }

  // Charge les indicateurs selon la période, le type et la zone.
  load(): void {
    if (!this.periode.trim()) return;

    this.loading.set(true);
    this.error.set('');

    this.api.getKpis(
      this.periode.trim(),
      this.type ? this.type as TypeKPI : undefined,      this.zone.trim() || undefined
    ).subscribe({
      next: list => {
        this.kpis.set(list);
        this.loading.set(false);
      },
      error: () => {
        this.error.set(
          'Impossible de charger les indicateurs.'
        );
        this.loading.set(false);
      }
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

import { Component, Input, computed, signal } from '@angular/core';

export interface ChartDatum { label: string; value: number; color?: string; }
export const PALETTE = ['#5a6b3a', '#b99572', '#8a9a5b', '#6b4a32', '#cdb892', '#3f4d2c', '#9b7650', '#b4c08a'];

/* ----------------------------------------------------------- Donut ---- */
@Component({
  selector: 'oc-donut',
  standalone: true,
  template: `
    <div class="wrap">
      <svg viewBox="0 0 120 120" role="img" [attr.aria-label]="ariaLabel">
        <circle cx="60" cy="60" r="46" fill="none" stroke="#e6d8bb" stroke-width="16" opacity=".45"/>
        @for (s of slices(); track s.label; let i = $index) {
          <circle class="arc" cx="60" cy="60" r="46" fill="none" [attr.stroke]="s.color" stroke-width="16"
                  [attr.stroke-dasharray]="s.dash" [attr.stroke-dashoffset]="s.offset" transform="rotate(-90 60 60)"
                  [style.animation-delay.ms]="i * 90"/>
        }
        <text x="60" y="63" text-anchor="middle" class="big">{{ centre }}</text>
        @if (sousCentre) { <text x="60" y="78" text-anchor="middle" class="small">{{ sousCentre }}</text> }
      </svg>
      <ul class="legend">
        @for (s of slices(); track s.label) {
          <li><i [style.background]="s.color"></i><span>{{ s.label }}</span><b>{{ s.value }}</b><em>{{ s.pct }} %</em></li>
        } @empty { <li class="none">Aucune donnée</li> }
      </ul>
    </div>`,
  styles: [`
    :host { display: block; }
    .wrap { display: flex; gap: 22px; align-items: center; flex-wrap: wrap; }
    svg { width: 170px; height: 170px; flex: none; }
    .arc { animation: arc .8s cubic-bezier(.3,.7,.3,1) both; }
    @keyframes arc { from { stroke-width: 0; opacity: 0; } to { stroke-width: 16; opacity: 1; } }
    .big { font-family: var(--font-display); font-size: 22px; fill: var(--olive-deep); }
    .small { font-family: var(--font-hand); font-size: 11px; fill: var(--ink-soft); }
    .legend { list-style: none; display: flex; flex-direction: column; gap: 7px; flex: 1; min-width: 170px; }
    .legend li { display: grid; grid-template-columns: 14px 1fr auto auto; gap: 10px; align-items: center; font-size: .95rem; }
    .legend i { width: 14px; height: 14px; border-radius: 50%; border: 1px solid rgba(58,42,28,.4); }
    .legend b { font-weight: 600; } .legend em { color: var(--muted); font-style: normal; min-width: 42px; text-align: right; }
    .none { color: var(--muted); font-style: italic; display: block !important; }
    @media (prefers-reduced-motion: reduce) { .arc { animation: none; } }
  `]
})
export class OcDonut {
  private _d = signal<ChartDatum[]>([]);
  @Input() set data(v: ChartDatum[] | null) { this._d.set(v ?? []); }
  @Input() centre = '';
  @Input() sousCentre = '';
  @Input() ariaLabel = 'Répartition';
  private readonly C = 2 * Math.PI * 46;
  readonly slices = computed(() => {
    const d = this._d().filter(x => x.value > 0);
    const total = d.reduce((s, x) => s + x.value, 0) || 1;
    let acc = 0;
    return d.map((x, i) => {
      const len = (x.value / total) * this.C;
      const s = { label: x.label, value: x.value, color: x.color ?? PALETTE[i % PALETTE.length], dash: `${len} ${this.C - len}`, offset: -acc, pct: Math.round((x.value / total) * 100) };
      acc += len; return s;
    });
  });
}

/* ------------------------------------------------------ Barres horizontales ---- */
@Component({
  selector: 'oc-bars',
  standalone: true,
  template: `
    <ul class="bars">
      @for (b of rows(); track b.label; let i = $index) {
        <li>
          <span class="l" [title]="b.label">{{ b.label }}</span>
          <span class="t"><span class="f" [style.width.%]="b.pct" [style.background]="b.color" [style.animation-delay.ms]="i * 70"></span></span>
          <span class="v">{{ b.value }}{{ unite ? ' ' + unite : '' }}</span>
        </li>
      } @empty { <li class="none">Aucune donnée</li> }
    </ul>`,
  styles: [`
    :host { display: block; }
    .bars { list-style: none; display: flex; flex-direction: column; gap: 10px; }
    li { display: grid; grid-template-columns: minmax(90px, 140px) 1fr minmax(64px, auto); gap: 12px; align-items: center; }
    .l { font-size: .95rem; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
    .t { height: 16px; background: rgba(230,216,187,.6); border-radius: 10px 8px 10px 8px / 8px 10px 8px 10px; overflow: hidden; }
    .f { display: block; height: 100%; border-radius: inherit; transform-origin: left; animation: grow .7s cubic-bezier(.3,.7,.3,1) both; }
    @keyframes grow { from { transform: scaleX(0); } to { transform: scaleX(1); } }
    .v { text-align: right; font-weight: 600; font-size: .95rem; }
    .none { color: var(--muted); font-style: italic; display: block !important; }
    @media (prefers-reduced-motion: reduce) { .f { animation: none; } }
  `]
})
export class OcBars {
  private _d = signal<ChartDatum[]>([]);
  @Input() set data(v: ChartDatum[] | null) { this._d.set(v ?? []); }
  @Input() unite = '';
  readonly rows = computed(() => {
    const d = this._d(); const max = Math.max(...d.map(x => x.value), 1);
    return d.map((x, i) => ({ label: x.label, value: x.value, pct: (x.value / max) * 100, color: x.color ?? PALETTE[i % PALETTE.length] }));
  });
}

/* ------------------------------------------------------------- Colonnes ---- */
@Component({
  selector: 'oc-columns',
  standalone: true,
  template: `
    <svg viewBox="0 0 360 170" role="img" [attr.aria-label]="ariaLabel">
      <path d="M20 132H350" stroke="rgba(107,74,50,.5)" stroke-width="1.2" stroke-linecap="round"/>
      @for (c of cols(); track c.label; let i = $index) {
        <g>
          <rect class="col" [attr.x]="c.x" [attr.y]="c.y" [attr.width]="c.w" [attr.height]="c.h" rx="5" [attr.fill]="c.color" [style.animation-delay.ms]="i * 70"/>
          <text [attr.x]="c.x + c.w / 2" [attr.y]="c.y - 6" text-anchor="middle" class="val">{{ c.text }}</text>
          <text [attr.x]="c.x + c.w / 2" y="150" text-anchor="middle" class="lab">{{ c.label }}</text>
        </g>
      } @empty { <text x="180" y="80" text-anchor="middle" class="lab">Aucune donnée</text> }
    </svg>`,
  styles: [`
    :host { display: block; }
    svg { width: 100%; height: auto; overflow: visible; }
    .col { transform-box: fill-box; transform-origin: bottom; animation: rise .7s cubic-bezier(.3,.7,.3,1) both; }
    @keyframes rise { from { transform: scaleY(0); } to { transform: scaleY(1); } }
    .val { font-family: var(--font-body); font-size: 10px; font-weight: 600; fill: var(--ink); }
    .lab { font-family: var(--font-hand); font-size: 14px; fill: var(--ink-soft); }
    @media (prefers-reduced-motion: reduce) { .col { animation: none; } }
  `]
})
export class OcColumns {
  private _d = signal<ChartDatum[]>([]);
  @Input() set data(v: ChartDatum[] | null) { this._d.set(v ?? []); }
  @Input() ariaLabel = 'Histogramme';
  readonly cols = computed(() => {
    const d = this._d(); if (!d.length) { return []; }
    const max = Math.max(...d.map(x => x.value), 1);
    const slot = 330 / d.length; const w = Math.min(38, slot * 0.6);
    return d.map((x, i) => {
      const h = Math.max(2, (x.value / max) * 100);
      return { label: x.label, x: 20 + i * slot + (slot - w) / 2, w, h, y: 132 - h,
               color: x.color ?? PALETTE[i % PALETTE.length], text: x.value >= 1000 ? `${Math.round(x.value / 100) / 10}k` : `${Math.round(x.value * 10) / 10}` };
    });
  });
}

/* ---------------------------------------------------------------- Jauge ---- */
@Component({
  selector: 'oc-gauge',
  standalone: true,
  template: `
    <svg viewBox="0 0 200 124" role="img" [attr.aria-label]="'Jauge : ' + shown() + ' ' + unite">
      <path d="M20 100A80 80 0 0 1 180 100" fill="none" stroke="#e6d8bb" stroke-width="16" stroke-linecap="round"/>
      <path class="val" d="M20 100A80 80 0 0 1 180 100" fill="none" [attr.stroke]="colour()" stroke-width="16" stroke-linecap="round"
            pathLength="100" [attr.stroke-dasharray]="pct() + ' 100'"/>
      @if (tick(); as t) { <line [attr.x1]="t.x1" [attr.y1]="t.y1" [attr.x2]="t.x2" [attr.y2]="t.y2" stroke="#3a2a1c" stroke-width="2" stroke-linecap="round"/> }
      <text x="100" y="92" text-anchor="middle" class="big">{{ shown() }}</text>
      <text x="100" y="112" text-anchor="middle" class="small">{{ unite }}@if (objectif != null) { · objectif {{ objectif }} }</text>
    </svg>`,
  styles: [`
    :host { display: block; max-width: 340px; }
    svg { width: 100%; height: auto; overflow: visible; }
    .val { animation: fill .9s cubic-bezier(.3,.7,.3,1) both; }
    @keyframes fill { from { stroke-dasharray: 0 100; } }
    .big { font-family: var(--font-display); font-size: 34px; fill: var(--olive-deep); }
    .small { font-family: var(--font-hand); font-size: 15px; fill: var(--ink-soft); }
    @media (prefers-reduced-motion: reduce) { .val { animation: none; } }
  `]
})
export class OcGauge {
  private _v = signal(0);
  @Input() set value(v: number) { this._v.set(Number.isFinite(v) ? v : 0); }
  @Input() max = 100;
  @Input() objectif: number | null = null;
  @Input() unite = '';
  readonly shown = computed(() => Math.round(this._v() * 10) / 10);
  readonly pct = computed(() => Math.max(0, Math.min(100, (this._v() / (this.max || 100)) * 100)));
  readonly colour = computed(() => (this.objectif == null || this._v() >= this.objectif ? '#5a6b3a' : '#b99572'));
  readonly tick = computed(() => {
    if (this.objectif == null) { return null; }
    const a = Math.PI * (1 - Math.min(1, this.objectif / (this.max || 100)));
    return { x1: 100 + 70 * Math.cos(a), y1: 100 - 70 * Math.sin(a), x2: 100 + 92 * Math.cos(a), y2: 100 - 92 * Math.sin(a) };
  });
}

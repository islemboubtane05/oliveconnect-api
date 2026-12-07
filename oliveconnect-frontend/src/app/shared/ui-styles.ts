/**
 * Styles "pages de l'application" d'OliveConnect, au thème du site
 * (papier, olivier, contours dessinés à la main).
 *
 * Aucune variable n'est redéfinie ici : tout vient de :root dans src/styles.css
 * (--paper, --olive, --font-display, --hand-r2, ...).
 * Utilisation : @Component({ styles: [UI_STYLES, `...`] })
 */
export const UI_STYLES = `
  :host { display: block; color: var(--ink); font-family: var(--font-body); }

  .page { max-width: var(--shell); margin: 0 auto; padding: 8px 0 72px; display: flex; flex-direction: column; gap: 22px; }
  .page-head { display: flex; justify-content: space-between; align-items: flex-end; gap: 16px; flex-wrap: wrap; }

  h1 { font-size: clamp(2.2rem, 4.5vw, 3.2rem); }
  h2 { font-size: 1.7rem; margin-bottom: 12px; }
  .sub { color: var(--muted); margin: 4px 0 0; }

  .card { background: var(--paper-soft); border: 1.4px solid rgba(107, 74, 50, .5); border-radius: var(--hand-r2);
    padding: 22px; box-shadow: 0 18px 30px -24px rgba(58, 42, 28, .45); }
  .row { display: flex; gap: 12px; flex-wrap: wrap; align-items: center; }
  .spacer { flex: 1; }

  /* ---- Formulaires ---- */
  label { display: flex; flex-direction: column; gap: 6px; font-family: var(--font-display); font-style: italic; font-size: 1.12rem; color: var(--ink-soft); }
  input, select { min-height: 48px; padding: 0 14px; font: inherit; font-style: normal; color: var(--ink); background: #fffdf6;
    border: 1.4px solid rgba(107, 74, 50, .55); border-radius: 18px 12px 16px 12px / 12px 18px 12px 16px; }
  input:focus-visible, select:focus-visible { outline: 2px dashed var(--olive); outline-offset: 3px; }

  /* ---- Boutons ---- */
  .btn { min-height: 48px; padding: 0 26px; display: inline-flex; align-items: center; justify-content: center; gap: 8px; cursor: pointer;
    font-family: var(--font-display); font-style: italic; font-size: 1.2rem; line-height: 1.2; text-decoration: none;
    color: var(--paper-soft); background: var(--olive); border: 1.4px solid var(--olive-deep); border-radius: var(--hand-r);
    transition: background-color .25s, color .25s, transform .25s; }
  .btn:hover:not(:disabled) { background: var(--olive-deep); transform: rotate(-1deg) translateY(-1px); }
  .btn:disabled { opacity: .5; cursor: not-allowed; }
  .btn.outline { background: transparent; color: var(--olive-deep); }
  .btn.outline:hover:not(:disabled) { background: var(--sage-soft); transform: rotate(1deg); }
  .btn.danger { background: transparent; color: #8e2f20; border-color: #8e2f20; }
  .btn.danger:hover:not(:disabled) { background: #f9e6dd; transform: rotate(1deg); }
  .btn.sm { min-height: 40px; padding: 0 18px; font-size: 1.05rem; }

  /* ---- Statuts : seules couleurs vives ---- */
  .badge { display: inline-block; padding: 3px 12px; border-radius: 999px; font-size: .8rem; font-weight: 600; letter-spacing: .02em;
    color: var(--paper-soft); background: var(--brown); white-space: nowrap; }
  .badge.green { background: var(--olive); }
  .badge.orange { background: #b45f0a; }
  .badge.red { background: #8e2f20; }

  .error { color: #8e2f20; font-weight: 600; margin: 0; }
  .empty { color: var(--muted); text-align: center; padding: 24px 8px; margin: 0; font-family: var(--font-display); font-style: italic; font-size: 1.2rem; }

  /* ---- Tableaux ---- */
  .table-wrap { overflow-x: auto; }
  table { width: 100%; border-collapse: collapse; }
  th, td { text-align: left; padding: 12px 10px; border-bottom: 1px dashed rgba(107, 74, 50, .35); vertical-align: middle; }
  th { font-family: var(--font-hand); font-size: 1.25rem; font-weight: 400; color: var(--muted); }

  .switch { display: flex; align-items: center; gap: 12px; min-height: 48px; }
  .switch input { width: 24px; min-height: 24px; height: 24px; accent-color: var(--olive); }
`;

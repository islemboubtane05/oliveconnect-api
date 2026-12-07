/** Mouvements doux partagés par toutes les illustrations. */
export const ART_CSS = `
    /* ---------- Illustrations : mouvements doux ---------- */
    .canopy, .limb { animation: sway var(--t, 7s) ease-in-out var(--d, 0s) infinite alternate; }
    .canopy { --t: 11s; }
    @keyframes sway { from { transform: rotate(-1.1deg); } to { transform: rotate(1.3deg); } }

    .rays { animation: turn 70s linear infinite; }
    @keyframes turn { to { transform: rotate(360deg); } }

    .cloud { animation: drift var(--t, 50s) ease-in-out infinite alternate; }
    @keyframes drift { to { transform: translateX(var(--dx, 60px)); } }

    .bird { animation: flap 3.4s ease-in-out var(--dl, 0s) infinite alternate; }
    @keyframes flap { from { transform: translateY(0); } to { transform: translateY(-6px); } }

    .fall { transform: translate(var(--x), var(--y)); opacity: 0; animation: fall var(--dur, 12s) ease-in-out var(--dl, 0s) infinite; }
    @keyframes fall {
      0%   { opacity: 0; transform: translate(var(--x), var(--y)) rotate(0deg); }
      12%  { opacity: .9; }
      50%  { transform: translate(calc(var(--x) + 46px), calc(var(--y) + 150px)) rotate(130deg); }
      88%  { opacity: .9; }
      100% { opacity: 0; transform: translate(calc(var(--x) - 20px), calc(var(--y) + 300px)) rotate(260deg); }
    }

    .tag { animation: swing 4.5s ease-in-out infinite alternate; }
    @keyframes swing { from { transform: rotate(-5deg); } to { transform: rotate(5deg); } }

    .route { animation: march 1.6s linear infinite; }
    @keyframes march { to { stroke-dashoffset: -24; } }
    .truck { animation: bob 1.1s ease-in-out infinite alternate; }
    @keyframes bob { to { transform: translateY(-1.6px); } }
    .pin { animation: hop 2.2s ease-in-out infinite; }
    @keyframes hop { 0%, 100% { transform: translateY(0); } 50% { transform: translateY(-5px); } }

    /* Pressoir */
    .screw { animation: press 7s ease-in-out infinite; }
    @keyframes press { 0%, 100% { transform: translateY(0); } 50% { transform: translateY(15px); } }
    .lever { animation: turnbar 7s ease-in-out infinite; }
    @keyframes turnbar { 0%, 100% { transform: scaleX(1); } 50% { transform: scaleX(-1); } }
    .mdrip { opacity: 0; animation: mdrip 3.2s ease-in infinite; }
    .mdrip.d2 { animation-delay: -1.1s; } .mdrip.d3 { animation-delay: -2.2s; }
    @keyframes mdrip { 0% { opacity: 0; transform: translateY(0); } 20% { opacity: 1; } 80% { opacity: 1; transform: translateY(8px); } 100% { opacity: 0; transform: translateY(8px); } }
    .spdrop { animation: spdrop 2.4s cubic-bezier(.5,0,1,.6) infinite; }
    @keyframes spdrop { 0% { opacity: 0; transform: translateY(0); } 15% { opacity: 1; } 70% { opacity: 1; transform: translateY(30px); } 100% { opacity: 0; transform: translateY(32px); } }
    .ripple { transform-box: fill-box; transform-origin: center; animation: ripple 2.4s ease-out infinite; opacity: 0; }
    @keyframes ripple { 0%, 68% { opacity: 0; transform: scale(.4); } 75% { opacity: .9; } 100% { opacity: 0; transform: scale(2.6); } }

    /* Cadres : le trait se dessine une fois */
    .ring path { stroke-dasharray: 1; stroke-dashoffset: 1; animation: draw 1.6s cubic-bezier(.4,.1,.2,1) forwards; }
    @keyframes draw { to { stroke-dashoffset: 0; } }

    @media (prefers-reduced-motion: reduce) {
      .canopy, .limb, .rays, .cloud, .bird, .fall, .tag, .route, .truck, .pin, .screw, .lever, .mdrip, .spdrop, .ripple { animation: none !important; }
      .fall, .mdrip, .spdrop, .ripple { display: none; }
      .ring path { animation: none !important; stroke-dashoffset: 0; }
    }
`;

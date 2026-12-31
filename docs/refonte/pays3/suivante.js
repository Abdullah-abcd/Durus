/*
 * suivante.js : en haut d'une maquette, quelle version on regarde, et un signe quand une plus récente
 * est prête, sans jamais recharger la page. Usage : <script src="suivante.js" data-n="9"></script>
 * Claude écrit dans la base de la page : version/suivante {n: 10, url: "https://claude.ai/artifact/…", quoi: "une ligne"}
 */
(() => {
  'use strict';
  const n = Number(document.currentScript.dataset.n) || 0;
  const hote = document.createElement('div');
  hote.style.cssText = 'position:fixed;z-index:2147483647;left:0;right:0;top:env(safe-area-inset-top,0px);pointer-events:none';
  const r = hote.attachShadow({ mode: 'open' });
  r.innerHTML = `<style>
    .b{margin:6px auto 0;width:max-content;max-width:calc(100% - 16px);display:flex;align-items:center;gap:10px;
       font:600 14px/19px system-ui,sans-serif;border-radius:22px;pointer-events:auto;box-shadow:0 4px 14px -4px #0008}
    .v{background:#16263fd9;color:#fff;padding:3px 12px;font-size:12px}
    .neuf{background:#ffd34d;color:#17233a;padding:6px 6px 6px 14px}
    a{flex:none;background:#17233a;color:#fff;text-decoration:none;border-radius:18px;padding:9px 14px}
    small{display:block;font-weight:400;font-size:12px}
  </style><div class="b v"></div>`;
  const b = r.querySelector('.b');
  const nom = 'Version ' + n;
  b.textContent = nom;
  const poser = () => document.body.appendChild(hote);
  document.body ? poser() : addEventListener('DOMContentLoaded', poser);

  function montrer(s) {
    const ok = s && Number(s.n) > n && /^https:\/\/claude\.ai\//.test(s.url || '');
    b.className = 'b ' + (ok ? 'neuf' : 'v');
    b.textContent = ok ? '' : nom;
    if (!ok) return;
    const t = document.createElement('span');
    t.textContent = 'Version ' + Number(s.n) + ' prête';
    const d = document.createElement('small');
    d.textContent = 'Finis et envoie ton avis sur la ' + n + ' d’abord';
    t.appendChild(d);
    const a = document.createElement('a');
    a.href = s.url; a.target = '_blank'; a.rel = 'noopener';
    a.textContent = 'Voir la ' + Number(s.n);
    b.append(t, a);
  }

  if (!window.claude || !window.claude.use) return;
  window.claude.use('db').then(db => db && db.doc('version/suivante')
    .onSnapshot(snap => montrer(snap.exists ? snap.data() : null), () => {}));
})();

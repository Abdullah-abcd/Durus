/* Quelle version on regarde, et un signe quand une plus récente est prête, sans jamais recharger la page.
   Tirée de /mnt/project-files/durus/suivante, mais posée DANS la page : elle ne cache ni le haut ni le micro.
   Chaque version est une nouvelle page : ne jamais republier celle qu'il regarde. Changer data-n dans index.html.
   Claude écrit dans la base des pages d'avant : version/suivante {n, url, quoi} */
(() => {
  'use strict';
  const n = window.VERSION = Number(document.currentScript.dataset.n) || 0, b = document.createElement('div');
  b.id = 'suivante'; b.hidden = true; b.setAttribute('role', 'status');
  document.getElementById('page').prepend(b);
  const taille = () => document.body.style.setProperty('--hs', (b.hidden ? 0 : b.offsetHeight + 6) + 'px');
  addEventListener('resize', taille);
  function montrer(s) {
    b.hidden = !(s && Number(s.n) > n && /^https:\/\/claude\.ai\//.test(s.url || ''));
    b.textContent = '';
    if (!b.hidden) {
      const t = document.createElement('span'), d = document.createElement('small'), a = document.createElement('a');
      t.textContent = 'Version ' + Number(s.n) + ' prête'; d.textContent = 'Finis d’abord ton avis ici'; t.append(d);
      a.href = s.url; a.target = '_blank'; a.rel = 'noopener'; a.textContent = 'Voir la ' + Number(s.n);
      b.append(t, a);
    }
    taille(); dispatchEvent(new Event('resize'));
  }
  Promise.resolve(window.claude?.use?.('db')).then(db => db?.doc('version/suivante').onSnapshot(s => montrer(s.exists ? s.data() : null), () => {})).catch(() => {});
})();

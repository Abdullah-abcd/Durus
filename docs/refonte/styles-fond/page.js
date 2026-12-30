/* page.js : la page de choix. Une seule boucle peint ce qui est visible, et ralentit d'elle-même si le téléphone peine. */
{
  const $ = (s, r = document) => r.querySelector(s), $$ = (s, r = document) => [...r.querySelectorAll(s)];
  const I = {
    coeur: 'M12 20s-7.500-4.600-7.500-10A4.300 4.300 0 0 1 12 7.300 4.300 4.300 0 0 1 19.500 10c0 5.400-7.500 10-7.500 10z', trois: 'M4 6h4v12H4zM10 6h4v12h-4zM16 6h4v12h-4z', x: 'M6 6l12 12M18 6L6 18', autre: 'M20 11a8 8 0 1 0-2 6M20 5v6h-6',
    plume: 'M4 9.500C1.500 7 1.500 17 4 14.500S9 7 12 12s5.500 5 8 2.500 2.500-7.500 0-5S15 17 12 12 6.500 7 4 9.500z', leger: 'M20 4C10 4 5 9 5 16l-1 4M5 16c8 1 13-3 15-12M9 12h5',
    livre: 'M12 6c-2-1.600-5-2-8-1.500V18c3-.500 6 0 8 1.500 2-1.500 5-2 8-1.500V4.500C17 4 14 4.400 12 6zM12 6v13', pause: 'M9 6v12M15 6v12', lire: 'M8 5.500v13l10.500-6.500z', arr: 'M11 7l-6 5 6 5zM19 7l-6 5 6 5z', av: 'M13 7l6 5-6 5zM5 7l6 5-6 5z',
    jour: 'M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8M12 3v1.500M12 19.500V21M3 12h1.500M19.500 12H21', loupe: 'M11 5a6 6 0 1 0 0 12 6 6 0 0 0 0-12M15.500 15.500L20 20', moi: 'M12 5a3.500 3.500 0 1 0 0 7 3.500 3.500 0 0 0 0-7M5 20c1-4 4-5.500 7-5.500s6 1.500 7 5.500',
  };
  const ic = n => `<svg viewBox="0 0 24 24" aria-hidden="true"><path d="${I[n]}"/></svg>`;
  const STYLES = [
    { id: 'gouache', nom: 'Gouache douce', ecoute: ['cascade', 0], menu: ['prairie', 0], var: [['prairie', 1], ['cascade', 1], ['cascade', 2]], dif: 2, mot: 'Moyen' },
    { id: 'ciel', nom: 'Ciel de film', ecoute: ['crepuscule', 0], menu: ['boreale', 0], var: [['crepuscule', 3], ['crepuscule', 1], ['boreale', 1]], dif: 1, mot: 'Facile' },
    { id: 'lumiere', nom: 'Lumière et rosée', ecoute: ['rosee', 0], menu: ['rive', 0], var: [['rosee', 1], ['rive', 1], ['rosee', 2]], dif: 3, mot: 'Plus long' },
    { id: 'aplats', nom: 'Aplats simples', ecoute: ['campagne', 0], menu: ['riziere', 0], var: [['riziere', 1], ['campagne', 1], ['riziere', 2]], dif: 1, mot: 'Facile' },
  ];
  const UI = {
    ecoute: `<span class="ui ecoute"><span class="t"><b>Savant</b><span>Leçon 4</span></span><span class="rond">${ic('livre')}</span><span class="st">Voici la suite de la leçon.</span><span class="lect"><i></i><div>${ic('arr')}${ic('pause')}${ic('av')}</div></span></span>`,
    menu: `<span class="ui menu"><h3>Aujourd’hui</h3><span class="gr"><span><b>Leçon 4</b><small>encore 12 min</small></span><em>${ic('lire')}</em></span><span class="lg">${ic('autre')}<span><b>Réviser</b><small>5 cartes</small></span></span><span class="lg">${ic('livre')}<span><b>Lire</b><small>2 pages</small></span></span><span class="nav"><span class="o">${ic('jour')}Aujourd’hui</span><span>${ic('livre')}Leçons</span><span>${ic('loupe')}Chercher</span><span>${ic('moi')}Moi</span></span></span>`,
    nu: '',
  };
  UI.ecoute = UI.ecoute.replace('<div>', '<div role="presentation">').replaceAll('<h3', '<h3');
  const tel = (k, g, ui, nom) => `<div class="tel" role="button" tabindex="0" data-k="${k}" data-g="${g}" data-ui="${ui}" aria-label="${nom}, voir en grand" style="background-image:url(img/${k}-${g}.jpg)"><canvas aria-hidden="true"></canvas>${UI[ui]}</div>`;
  $('#styles').innerHTML = STYLES.map(s => `<section id="s-${s.id}" data-id="${s.id}"><h2>${s.nom}</h2>
    <div class="paire">${tel(...s.ecoute, 'ecoute', s.nom + ', leçon')}${tel(...s.menu, 'menu', s.nom + ', menu')}</div>
    <ul class="infos"><li><span class="pts" aria-hidden="true">${[1, 2, 3].map(i => `<i class="${i <= s.dif ? 'o' : ''}"></i>`).join('')}</span>${s.mot}<small>à créer</small></li><li>${ic('leger')}Très léger<small>aucune vidéo</small></li><li>${ic('plume')}À l’infini<small>jamais en boucle</small></li></ul>
    <div class="actes"><button class="vars" aria-expanded="false">${ic('trois')}3 variantes</button><button class="aime" aria-pressed="false">${ic('coeur')}<span>Je préfère celui-ci</span></button></div>
    <div class="trio" hidden>${s.var.map((v, i) => tel(...v, 'nu', s.nom + ', variante ' + (i + 1))).join('')}</div></section>`).join('');

  /* ---------- le choix : ici d'abord, puis dans la base de la page si elle existe ---------- */
  const CLE = 'styles-fond:choix'; let choisi = null; try { choisi = localStorage.getItem(CLE); } catch { /* stockage fermé */ }
  let base = null; const ouvreBase = Promise.resolve().then(() => window.claude?.use?.('db')).then(d => base = d || null).catch(() => null);
  const marque = () => $$('.aime').forEach(b => { const o = (b.closest('[data-id]')?.dataset.id) === choisi; b.setAttribute('aria-pressed', o); $('span', b).textContent = o ? 'Mon préféré' : b.closest('#plein') ? 'Je préfère' : 'Je préfère celui-ci'; });
  let td; const dit = t => { const d = $('#dit'); d.textContent = t; d.classList.add('vu'); clearTimeout(td); td = setTimeout(() => d.classList.remove('vu'), 2200); };
  async function choisis(id) {
    choisi = id; let ici = true; try { localStorage.setItem(CLE, id); } catch { ici = false; } marque(); const s = STYLES.find(x => x.id === id); dit(s.nom + (ici ? ' : c’est noté' : ' : choisi'));
    await ouvreBase; if (!base || choisi !== id) return;
    try { await base.collection('choix').doc('style-fond').set({ style: id, nom: s.nom, le: new Date().toISOString() }); } catch { dit('Gardé sur ce téléphone seulement'); }
  }

  /* ---------- la peinture ---------- */
  const reduit = matchMedia('(prefers-reduced-motion: reduce)'), scenes = new Map(), vus = new Set(), MAX = 7;
  let marche = false; try { marche = ouvre(); } catch { marche = false; }
  let echelle = 1, dernier = 0, lent = 0, n = 0, ms = 0;
  const oeil = new IntersectionObserver(l => l.forEach(e => { e.isIntersecting ? vus.add(e.target) : vus.delete(e.target); if (reduit.matches) reveille(); }), { rootMargin: '60px' });
  const panne = e => { marche = false; console.error(e); $$('.tel canvas').forEach(c => c.classList.remove('la')); };
  function scene(el) {
    const c = el.dataset.k + ':' + el.dataset.g; let s = scenes.get(c); if (s) { scenes.delete(c); scenes.set(c, s); return s; }
    s = new Scene(el.dataset.k, +el.dataset.g); scenes.set(c, s);
    if (scenes.size > MAX) for (const [k, v] of scenes) { if (scenes.size <= MAX) break; if (![...vus].some(e => e.dataset.k + ':' + e.dataset.g === k)) { v.efface(); scenes.delete(k); $$('.tel').filter(e => e.dataset.k + ':' + e.dataset.g === k).forEach(e => $('canvas', e).classList.remove('la')); } }
    return s;
  }
  function montre(el, s, dt) {
    const c = $('canvas', el), grand = !!el.closest('#plein'), l = Math.min(grand ? 620 : 380, el.clientWidth * Math.min(devicePixelRatio || 1, 2)) * echelle, w = Math.max(120, Math.round(l / 20) * 20), h = Math.round(w * H);
    if (toile.width < w || toile.height < h) { toile.width = Math.max(toile.width, w); toile.height = Math.max(toile.height, h); }
    s.peins(w, h, dt); if (c.width !== w || c.height !== h) { c.width = w; c.height = h; }
    const x = c.getContext('2d', { alpha: false }); x.drawImage(toile, 0, toile.height - h, w, h, 0, 0, w, h); if (!c.classList.contains('la')) c.classList.add('la');
  }
  let prevu = 0; const reveille = () => { if (!prevu && marche) prevu = requestAnimationFrame(tour); };
  function tour(t) {
    prevu = 0; if (!marche || document.hidden) return;
    const ecart = t - dernier; if (!reduit.matches && ecart < 30) return reveille();
    dernier = t; const dt = Math.min(ecart, 100) / 1000, plein = $('#plein .tel'), l = plein ? [plein] : [...vus].filter(e => e.isConnected); let reste = false;
    try {
      const t0 = performance.now(), faits = new Set(); let faites = 0;
      for (const el of l) {
        const s = scene(el); if (!s.pret) { if (faites++ < 1) { reduit.matches ? s.tout() : s.avance(3); } if (!s.pret) { reste = true; continue; } }
        montre(el, s, reduit.matches || faits.has(s) ? 0 : dt); faits.add(s);
      }
      ms = ms * .9 + (performance.now() - t0) * .1;
      /* le téléphone peine : images un peu moins fines, jamais saccadées */
      if (!reste && ecart < 400) { lent = lent * .92 + ecart * .08; if (++n > 40 && lent > 46 && echelle > .5) { echelle = Math.max(.5, echelle - .14); n = 0; } }
    } catch (e) { return panne(e); }
    if (!reduit.matches || reste) reveille();
  }
  if (marche) { toile.addEventListener('webglcontextlost', e => { e.preventDefault(); panne(new Error('contexte perdu')); }); }
  $$('.tel').forEach(e => oeil.observe(e)); addEventListener('visibilitychange', () => { dernier = performance.now(); reveille(); }); reduit.addEventListener('change', reveille); reveille();
  window.Mesure = () => ({ ms, lent, echelle, scenes: [...scenes.keys()], pretes: [...scenes.values()].filter(s => s.pret).length, vus: vus.size, marche });

  /* ---------- en grand ---------- */
  const pl = $('#plein'); let retour = null, liste = [], rang = 0, uiG = 'ecoute';
  const place = () => { const [k, g] = liste[rang]; $('.tel', pl)?.remove(); pl.insertAdjacentHTML('afterbegin', tel(k, g, uiG, 'Fond')); const e = $('.tel', pl); e.setAttribute('aria-label', 'Cacher ou montrer les écrits'); reveille(); };
  function ouvrir(el) {
    const st = STYLES.find(s => s.id === el.closest('section').dataset.id); retour = el; liste = [st.ecoute, st.menu, ...st.var]; rang = liste.findIndex(([k, g]) => k === el.dataset.k && g === +el.dataset.g); uiG = el.dataset.ui === 'menu' ? 'menu' : 'ecoute';
    pl.dataset.id = st.id; pl.innerHTML = `<button class="x" aria-label="Fermer">${ic('x')}</button><div class="cmd"><button class="autre">${ic('autre')}Un autre</button><button class="aime" aria-pressed="false">${ic('coeur')}<span></span></button></div>`;
    pl.hidden = false; document.body.style.overflow = 'hidden'; $('main').inert = true; place(); marque(); $('.x', pl).focus({ preventScroll: true }); history.pushState({ grand: 1 }, '');
  }
  function fermer() { if (pl.hidden) return; pl.hidden = true; pl.innerHTML = ''; $('main').inert = false; document.body.style.overflow = ''; retour?.focus({ preventScroll: true }); reveille(); }
  addEventListener('popstate', fermer);
  addEventListener('click', e => {
    const b = e.target.closest('button,.tel'); if (!b) return;
    if (b.classList.contains('aime')) return void choisis(b.closest('[data-id]').dataset.id);
    if (b.classList.contains('x')) return void (history.state?.grand ? history.back() : fermer());
    if (b.classList.contains('autre')) { rang = (rang + 1) % liste.length; return place(); }
    if (b.classList.contains('vars')) { const t = $('.trio', b.closest('section')), o = t.hidden; t.hidden = !o; b.setAttribute('aria-expanded', o); if (o) t.scrollIntoView({ block: 'nearest', behavior: reduit.matches ? 'auto' : 'smooth' }); return; }
    if (b.closest('#plein')) return void b.classList.toggle('nu'); if (b.classList.contains('tel')) ouvrir(b);
  });
  addEventListener('keydown', e => { if (e.key === 'Escape' && !pl.hidden) $('.x', pl).click(); if ((e.key === 'Enter' || e.key === ' ') && e.target.classList?.contains('tel')) { e.preventDefault(); e.target.click(); } });
  marque();
}

/* Scènes vivantes, moteur commun à toutes les images : ciel et nuages derrière, décor, eau, pièces rigides devant.
   Une scène = des fichiers préparés par prep.py (aucune image n'est déformée, sauf les reflets de l'eau). */
(() => {
  'use strict';
  const ORDRE = window.ORDRE, main = document.querySelector('main');
  let meteo = false, audio = null, son = null, filtre = null;
  const M = window.Moments;
  const puces = [];
  /* l'horloge : u avance vers le moment choisi, ou sans s'arrêter avec « La journée » */
  let u = 1, cible = 1, vitesse = 0, defile = false, dernier = null, affiche = -1;
  const PAR_MOMENT = 9; /* secondes entre deux moments pendant « La journée » */
  function marquer() { const n = Math.round(u) % 5; if (n === affiche) return; affiche = n; for (const [b, id] of puces) b.setAttribute('aria-pressed', id === M.liste[n].id); }
  function avancer(ms, pret) {
    if (ms === dernier) return; const dt = dernier === null ? 0 : Math.min(.05, (ms - dernier) / 1000); dernier = ms;
    const suivant = (Math.floor(u + 1e-6) + 1) % 5;
    if (!pret(Math.floor(u) % 5) || !pret(suivant)) return; /* on attend que les images soient prêtes, jamais de saut */
    if (defile) u = (u + dt / PAR_MOMENT) % 5;
    else { const reste = (cible - u + 5) % 5; if (reste > 1e-4) u = reste <= vitesse * dt ? cible : (u + vitesse * dt) % 5; }
    marquer();
  }
  function arreter() { defile = false; for (const b of document.querySelectorAll('.defile')) b.setAttribute('aria-pressed', false); }
  function journee() { if (defile) { arreter(); cible = Math.ceil(u - 1e-4) % 5; vitesse = .5; } else { defile = true; for (const b of document.querySelectorAll('.defile')) b.setAttribute('aria-pressed', true); } }
  function choisir(n) { arreter(); cible = n; const reste = (n - u + 5) % 5; vitesse = reste / Math.min(4.5, 1.6 * reste || 1); affiche = -1; for (const [b, id] of puces) b.setAttribute('aria-pressed', id === M.liste[n].id); affiche = n; }
  const boutons = [];
  window.__heure = v => { arreter(); u = cible = v; };
  const hasard = (a, b) => a + Math.random() * (b - a), pris = l => l[Math.random() * l.length | 0];
  const nomMeteo = s => s.meteo === 'sable' ? 'Vent de sable' : 'Pluie';
  function preparerSon() {
    const A = window.AudioContext || window.webkitAudioContext; if (!A) return;
    audio = new A();
    const n = audio.sampleRate * 4, tampon = audio.createBuffer(1, n, audio.sampleRate), d = tampon.getChannelData(0);
    let b = 0;
    for (let i = 0; i < n; i++) { const blanc = Math.random() * 2 - 1; b = .96 * b + .04 * blanc; d[i] = b * 2.2 + blanc * .12 + (Math.random() < .0009 ? blanc * .9 : 0); }
    const src = audio.createBufferSource(); src.buffer = tampon; src.loop = true;
    filtre = audio.createBiquadFilter(); filtre.type = 'lowpass'; filtre.frequency.value = 3200;
    son = audio.createGain(); son.gain.value = 0;
    src.connect(filtre); filtre.connect(son); son.connect(audio.destination); src.start();
  }
  function basculer() {
    meteo = !meteo;
    try { if (!audio) preparerSon(); audio && audio[meteo ? 'resume' : 'suspend'](); } catch { /* sans son */ }
    for (const [b, s] of boutons) { b.setAttribute('aria-pressed', meteo); b.textContent = meteo ? 'Arrêter' : nomMeteo(s); }
  }
  function cadrer() {
    for (const s of main.children) {
      const W = s.clientWidth, H = s.clientHeight, r = 941 / 1672, large = W / H > .8;
      const k = large ? Math.min(W / r, H) : Math.max(W / r, H), l = k * r;
      Object.assign(s.querySelector('.plan').style, { width: l + 'px', height: k + 'px', left: (W - l) / 2 + 'px', top: (H - k) / 2 + 'px' });
      s.querySelector('.flou').style.display = large ? 'block' : 'none';
    }
  }

  async function noter(nom, d) { try { const db = await window.claude?.use?.('db'); await db?.doc('diag/' + nom).set({ at: Date.now(), ...d }); } catch { /* sans base */ } }

  const toile = (w, h) => { const c = document.createElement('canvas'); c.width = w; c.height = h; return c; };
  function monter(S, rang) {
    const id = S.id, el = document.createElement('section');
    el.innerHTML = `<div class="flou" style="background-image:url(${id}-fond.webp)"></div><div class="plan"><img src="${id}-fond.webp" alt="${S.nom}" loading="lazy"><canvas class="fond"></canvas><canvas class="dessus"></canvas></div><div class="pied"><nav>${M.liste.map(m => `<button data-m="${m.id}" aria-pressed="${m.id === 'jour'}">${m.nom}</button>`).join('')}</nav><p><button class="meteo" aria-pressed="false">${nomMeteo(S)}</button><button class="defile" aria-pressed="false">La journée ▶</button></p><h2>${S.nom}<small>${S.detail} · ${rang + 1}/${ORDRE.length} · touche, ou glisse de côté</small></h2></div>`;
    main.appendChild(el);
    const plan = el.querySelector('.plan'), cf = plan.querySelector('.fond'), cd = plan.querySelector('.dessus'), bouton = el.querySelector('.meteo');
    for (const b of el.querySelectorAll('nav button')) { puces.push([b, b.dataset.m]); b.onclick = () => choisir(M.liste.findIndex(m => m.id === b.dataset.m)); }
    el.querySelector('.defile').onclick = journee;
    boutons.push([bouton, S]); bouton.onclick = basculer;

    /* les images ne se chargent que quand la scène approche */
    const img = {}; let pret = false, demande = false;
    const charger = (cle, f) => new Promise((ok, non) => { const i = new Image(); i.onload = () => { img[cle] = i; ok(); }; i.onerror = non; i.src = f; });
    function chargerTout() {
      if (demande) return; demande = true;
      const l = [charger('decor', `${id}-decor.webp`)];
      if (S.pieces.length) l.push(charger('pieces', `${id}-pieces.webp`));
      if (S.eau) l.push(charger('eau', `${id}-eau.webp`));
      if (S.touffes) l.push(charger('touffes', `${id}-touffes.webp`));
      Promise.all(l).then(() => { pret = true; }).catch(() => { demande = false; });
    }
    let vu = false;
    new IntersectionObserver(es => es.forEach(e => { if (e.isIntersecting) chargerTout(); }), { rootMargin: '100% 0px' }).observe(el);
    new IntersectionObserver(es => es.forEach(e => { vu = e.isIntersecting; if (!vu && typeof moments !== 'undefined') setTimeout(() => { if (!vu) { travail = null; moments.fill(null); } }, 4000); }), { threshold: .1 }).observe(el);

    /* à quelle profondeur est un point : plus gros devant */
    const sol0 = Math.min(...S.sols.map(p => p[1]));
    const prof = y => .45 + Math.max(0, y - sol0) / 600;

    /* pétales : ils partent d'une fleur et se posent sur le sol, ou sur l'eau où le courant les emporte */
    const surEau = S.petales === 'eau';
    /* un pétale qui passerait sur un pot ou un autre objet aurait l'air de flotter dessus : ce chemin est refusé */
    const cache = (x0, y0, x1, y1) => (S.obstacles || []).some(([ox, oy, ow, oh]) => {
      for (let k = .2; k <= 1.001; k += .05) { const h = k < .7 ? k * 1.1 : .77 + .23 * (1 - Math.pow(1 - (k - .7) / .3, 2)), x = x0 + (x1 - x0) * k, y = y0 + (y1 - y0) * Math.min(1, h); if (x > ox - 24 && x < ox + ow + 24 && y > oy - 14 && y < oy + oh + 14) return true; }
      return false;
    });
    const bouquet = S.fleurs.length >= 8 ? 2 : S.fleurs.length >= 3 ? 1 : 0;
    const naitre = (q, t) => {
      q.n = Math.random() * S.fleurs.length | 0; const cote = Math.random() < .5 ? -1 : 1, x0 = S.fleurs[q.n][0] + cote * hasard(18, 26), y0 = S.fleurs[q.n][1] + hasard(4, 18), cibles = surEau ? S.surface : S.sols; let but = pris(cibles);
      for (let i = 0; i < 60 && (Math.abs(but[0] - x0) > 300 || but[1] < y0 + 80 || cache(x0, y0, but[0], but[1])); i++) but = pris(cibles);
      q.cache = cache(x0, y0, but[0], but[1]);
      Object.assign(q, { x0, y0, x1: but[0], y1: Math.max(but[1], y0 + 80), t0: t, duree: Math.max(3, (but[1] - y0) / hasard(75, 120)), a: hasard(0, 6.3), r: hasard(9, 14), ton: Math.random() < .5 ? '#f58aa0' : '#ffabb8' });
    };
    const petales = !bouquet ? [] : Array.from({ length: bouquet > 1 ? 9 : 2 }, (_, i) => { const q = {}; naitre(q, 0); q.attente = 1.5 + i * (bouquet > 1 ? 2.4 : 11) + hasard(0, 1); q.t0 = null; return q; });

    /* météo : des couches de pluie réparties également sur tout l'écran (une goutte par tranche de largeur) */
    const couche = (n, z) => Array.from({ length: n }, (_, i) => ({ x: (i + Math.random()) / n, p: (i * .618) % 1, v: hasard(.9, 1.1), z }));
    const rideau = [...couche(240, 0), ...couche(130, .5), ...couche(55, 1)];
    const clairseme = (pts, ecart, max) => { const l = []; for (let i = 0; i < pts.length && l.length < max; i++) { const q = pts[i]; if (l.every(p => Math.hypot(p[0] - q[0], (p[1] - q[1]) * 2) > ecart)) l.push(q); } return l; };
    const places = clairseme(S.sols, 46, 200), placesEau = S.surface ? clairseme(S.surface, 60, 200) : [];
    const impacts = Array.from({ length: Math.min(60, places.length) }, (_, i) => ({ i, p: (i * .618) % 1, d: hasard(.55, .95) }));
    const ronds = Array.from({ length: Math.min(46, placesEau.length) }, (_, i) => ({ i, p: (i * .618) % 1, d: hasard(1.1, 1.8) }));
    const reflets = !S.surface ? [] : Array.from({ length: 34 }, () => { const [x, y] = pris(S.surface); return { x, y, p: hasard(0, 6.3), l: hasard(8, 26) }; });
    const filets = S.murs.map(([x, y0, y1]) => ({ x, y0, y1, p: Math.random(), v: hasard(45, 90) }));
    /* sable : des grains un par un, surtout sur le sol, et des bouffées de poussière douce */
    const vent = S.meteo === 'sable';
    const grains = !vent ? [] : Array.from({ length: 5200 }, (_, i) => {
      const haut = i % 12 === 11, y = haut ? hasard(sol0 - 480, sol0) : sol0 - 40 + (1710 - sol0) * Math.random();
      const k = Math.max(.55, prof(y));
      return { x: Math.random() * 1300, y, k, v: hasard(250, 520) * k, p: hasard(0, 6.3), r: (haut ? hasard(.7, 1.5) : hasard(.9, 2)) * Math.min(1.15, k), ton: Math.random() * 4 | 0, rang: Math.random() };
    });
    const bouffees = !vent ? [] : Array.from({ length: 46 }, (_, i) => ({ x: (i * .618) % 1, y: hasard(sol0 - 60, 1660), r: hasard(80, 210), v: hasard(90, 190), p: hasard(0, 6.3) }));
    const trainees = [], bouffee = document.createElement('canvas'); bouffee.width = 384; bouffee.height = 96; let souffle = false, depart = -1e9, fin = -1e9;

    const bruit = v => { const i = Math.floor(v), f = v - i, h = n => { const z = Math.sin(n * 127.1 + rang * 31.7) * 43758.5; return (z - Math.floor(z)) * 2 - 1; }; return h(i) + (h(i + 1) - h(i)) * f * f * (3 - 2 * f); };
    const souffleDe = v => .12 + .55 * bruit(v * .42) + .3 * bruit(v * .97 + 40); /* la rafale commune */
    const ressorts = new Map();
    const touches = []; /* un doigt sur le paysage : un souffle part de là, et tout le suit comme une rafale */
    const rafaleDe = (x, t) => {
      const a = ((t - x / 330 + rang * 3.7) % 13 + 13) % 13; let f = a < 3.6 ? Math.sin(a / 3.6 * Math.PI) ** 2 : 0;
      for (const o of touches) { const b = t - o.t - Math.abs(x - o.x) / 520; if (b > 0 && b < 2.2) f += 1.3 * Math.sin(b / 2.2 * Math.PI) ** 2 * Math.max(.25, 1 - Math.abs(x - o.x) / 900); }
      return Math.min(1.6, f);
    };
    let glisse = null, vientDeGlisser = 0;
    const lieu = e => { const q = plan.getBoundingClientRect(); return [(e.clientX - q.left) / q.width * 941, (e.clientY - q.top) / q.height * 1672]; };
    plan.addEventListener('pointerdown', e => { glisse = { x: e.clientX, y: e.clientY, u, actif: false, der: 0 }; });
    plan.addEventListener('pointermove', e => {
      if (!glisse) return; const dx = e.clientX - glisse.x;
      if (!glisse.actif) { if (Math.abs(dx) < 14 || Math.abs(dx) < 1.4 * Math.abs(e.clientY - glisse.y)) return; glisse.actif = true; glisse.u = u; glisse.x = e.clientX; arreter(); try { plan.setPointerCapture(e.pointerId); } catch { /* doigt déjà parti */ } return; }
      const v = (((glisse.u + dx / plan.clientWidth * 3.4) % 5) + 5) % 5;
      if (moments[Math.floor(v) % 5] && moments[(Math.floor(v) + 1) % 5]) { arreter(); u = cible = v; marquer(); }
      const t = performance.now() / 1000; if (t - glisse.der > .07) { glisse.der = t; const [x, y] = lieu(e); eclater(x, y, t, 2, .35); }
    });
    for (const fin of ['pointerup', 'pointercancel']) plan.addEventListener(fin, () => { if (glisse && glisse.actif) vientDeGlisser = performance.now(); glisse = null; });
    plan.addEventListener('click', e => {
      if (performance.now() - vientDeGlisser < 350) return;
      const q = plan.getBoundingClientRect(), x = (e.clientX - q.left) / q.width * 941, y = (e.clientY - q.top) / q.height * 1672, t = performance.now() / 1000;
      while (touches.length && t - touches[0].t > 5) touches.shift();
      if (touches.length > 3) touches.shift();
      let fleur = -1, pres = 190; S.fleurs.forEach(([fx, fy], i) => { const d = Math.hypot(fx - x, fy - y); if (d < pres) { pres = d; fleur = i; } });
      const petits = fleur >= 0 && S.fleurs.length >= 3 ? Array.from({ length: 12 }, () => ({ dx: hasard(-60, 60), dy: hasard(-20, 40), vx: hasard(-70, 170), vy: hasard(35, 90), a: hasard(0, 6.3), r: hasard(8, 13), duree: hasard(3.5, 6) })) : [];
      let eau = false; if (img.eau && y > S.eau) { const k = toile(1, 1).getContext('2d', { willReadFrequently: true }); k.drawImage(img.eau, x, y - S.eau, 1, 1, 0, 0, 1, 1); eau = k.getImageData(0, 0, 1, 1).data[3] > 128; }
      touches.push({ x, y, t, fleur, petits, eau });
      ondes.push({ x, y, t }); eclater(x, y, t, 24, 1.15);
    });
    const etoile = (() => { const e = toile(64, 64), x = e.getContext('2d');
      let g = x.createRadialGradient(32, 32, 0, 32, 32, 32); g.addColorStop(0, 'rgba(255,214,110,.75)'); g.addColorStop(.35, 'rgba(255,190,80,.28)'); g.addColorStop(1, 'rgba(255,180,70,0)'); x.fillStyle = g; x.fillRect(0, 0, 64, 64);
      const pointes = (r, col) => { x.fillStyle = col; x.beginPath(); x.moveTo(32, 32 - r); for (const [a, b] of [[32 + r, 32], [32, 32 + r], [32 - r, 32], [32, 32 - r]]) x.quadraticCurveTo(32 + (a > 32 ? 1 : a < 32 ? -1 : (b > 32 ? 1 : -1)) * r * .13, 32 + (b > 32 ? 1 : b < 32 ? -1 : (a > 32 ? -1 : 1)) * r * .13, a, b); x.fill(); };
      pointes(27, '#ffd45e'); pointes(17, '#fff6cf'); return e; })();
    const eclats = [];
    function eclater(x, y, t, n, force) {
      for (let i = 0; i < n; i++) { const a = i / n * 6.283 + hasard(-.35, .35), v = hasard(150, 430) * force;
        eclats.push({ x, y, t, vx: Math.cos(a) * v, vy: Math.sin(a) * v - 90 * force, r: hasard(13, 40) * (.5 + force / 2), a: hasard(-.6, .6), rot: hasard(-2.4, 2.4), duree: hasard(.65, 1.35) }); }
      if (eclats.length > 160) eclats.splice(0, eclats.length - 160);
    }
    const ondes = [];
    function etoiles(c, t) {
      c.save(); c.globalCompositeOperation = 'source-over';
      for (let i = ondes.length - 1; i >= 0; i--) { const o = ondes[i], q = (t - o.t) / .55; if (q >= 1) { ondes.splice(i, 1); continue; } if (q < 0) continue;
        const R = 18 + 150 * (1 - (1 - q) ** 3);
        c.globalAlpha = (1 - q) ** 1.5; c.lineWidth = 2 + 9 * (1 - q); c.strokeStyle = '#ffe7a0'; c.beginPath(); c.arc(o.x, o.y, R, 0, 6.3); c.stroke();
        c.lineWidth = 2; c.strokeStyle = '#ffffff'; c.beginPath(); c.arc(o.x, o.y, R * .82, 0, 6.3); c.stroke();
        if (q < .45) { const g = c.createRadialGradient(o.x, o.y, 0, o.x, o.y, 90); g.addColorStop(0, `rgba(255,252,232,${.95 * (1 - q / .45)})`); g.addColorStop(1, 'rgba(255,210,110,0)'); c.globalAlpha = 1; c.fillStyle = g; c.beginPath(); c.arc(o.x, o.y, 90, 0, 6.3); c.fill(); }
      }
      for (let i = eclats.length - 1; i >= 0; i--) { const e = eclats[i], b = t - e.t, q = b / e.duree; if (q >= 1) { eclats.splice(i, 1); continue; } if (b < 0) continue;
        const frein = (1 - Math.exp(-3 * b)) / 3, x = e.x + e.vx * frein, y = e.y + e.vy * frein + 170 * b * b;
        const r = e.r * (q < .15 ? q / .15 * 1.25 : 1.25 - (q - .15) * 1.2) * (1 + .22 * Math.sin(b * 22 + e.a * 9));
        if (r <= 1) continue;
        c.globalAlpha = Math.min(1, (1 - q) * 2.2); c.translate(x, y); c.rotate(e.a + e.rot * b); c.drawImage(etoile, -r * 1.2, -r * 1.2, r * 2.4, r * 2.4); c.rotate(-e.a - e.rot * b); c.translate(-x, -y);
      }
      c.restore();
    }
    function reponses(c, t) { /* ce que le doigt réveille : des ronds sur l'eau, des pétales près des fleurs */
      for (const o of touches) {
        const age = t - o.t; if (age < 0) continue;
        if (o.eau && age < 2.4) {
          c.strokeStyle = rgb([242, 255, 253]); c.lineWidth = 3;
          for (const d of [0, .35, .7]) { const q = (age - d) / 1.6; if (q <= 0 || q >= 1) continue; c.globalAlpha = (1 - q) * .8; c.beginPath(); c.ellipse(o.x, o.y, 10 + 120 * q, 4 + 38 * q, 0, 0, 6.3); c.stroke(); }
        }
        if (o.fleur >= 0) for (const m of o.petits) {
          if (age > m.duree) continue;
          const x = o.x + m.dx + m.vx * age + Math.sin(age * 2 + m.a) * 18, y = o.y + m.dy + m.vy * age + 16 * age * age;
          c.save(); c.translate(x, y); c.rotate(m.a + Math.sin(age * 1.7 + m.a)); c.globalAlpha = Math.min(1, age * 4) * Math.min(1, (m.duree - age) / 1.2); c.scale(1, Math.max(.25, Math.abs(Math.cos(age * 2.4 + m.a))));
          forme(c, m.r, Math.cos(age * 2.4 + m.a) < 0, (S.couleurs && S.couleurs[o.fleur]) || [247, 150, 170]); c.restore();
        }
      }
      c.globalAlpha = 1;
    }
    let poussee = 0; /* ce que les rafales ont ajouté à la course des nuages */
    /* les images de chaque moment : calculées par petites tranches, à l'avance, puis gardées */
    const moments = [null, null, null, null, null]; let travail = null, T = M.instant(1);
    const pret1 = n => !!moments[n];
    /* variété : selon l'image, les nuages peints d'origine (1), de longs filets (2) ou les ronds (0) */
    const genres = ['ibn-tulun', 'mostar', 'wadi-rum', 'ruelle1'].includes(id) ? [1, 1, 2, 1, 1, 2] : [[0, 1, 2, 0, 1, 0], [1, 0, 1, 2, 1, 0]][rang % 2];
    const nuagesDe = m => [...(S.cumulus || []), [330, 170], [520, 300]].slice(0, 6).map(([y, w], i) => ({ y, w: genres[i] === 2 ? w * 1.15 : w, im: M.nuage(genres[i] === 2 ? w * 1.15 : w, i + rang * 7 + 1, m, genres[i]), x0: (i * .618 + .1) % 1, v: [15, 6, 22, 10, 18][i % 5] * (.85 + .3 * ((i * .618 + rang * .37) % 1)) }));
    function devant(decor) { /* tout ce qui n'est pas de l'eau, sur la hauteur de l'eau : il ne doit pas onduler avec elle */
      const haut = S.eau, c = toile(941, 1672 - haut), x = c.getContext('2d');
      x.drawImage(decor, 0, haut, 941, 1672 - haut, 0, 0, 941, 1672 - haut);
      x.globalCompositeOperation = 'destination-out'; x.drawImage(img.eau, 0, 0);
      return c;
    }
    function* fabriquer(n) {
      const m = M.liste[n], jour = m.id === 'jour', res = { nuages: nuagesDe(m) };
      for (const [cle, fen] of [['decor', S.fenetres], ['pieces'], ['eau'], ['touffes']]) {
        if (!img[cle]) continue;
        if (jour) { res[cle] = img[cle]; continue; }
        const c = yield* M.teinter(img[cle], m, fen); yield;
        let b; createImageBitmap(c).then(v => { b = v; }); while (!b) yield; /* une image que la carte graphique dessine vite */
        res[cle] = b;
      }
      if (res.eau) res.devant = devant(res.decor);
      moments[n] = res;
    }
    function calculer() {
      if (!moments[1]) { for (const _ of fabriquer(1)); }
      const debut = performance.now();
      while (performance.now() - debut < 6) {
        if (!travail) {
          const i = Math.floor(u) % 5, voulu = [i, (i + 1) % 5, (i + 2) % 5, (i + 3) % 5, (i + 4) % 5].find(n => !moments[n]);
          if (voulu === undefined) return; travail = { n: voulu, g: fabriquer(voulu), ms: 0 };
        }
        const t0 = performance.now(), fini = travail.g.next().done; travail.ms += performance.now() - t0;
        if (fini) { el.dataset.calcul = Math.round(travail.ms); travail = null; return; }
      }
    }
    function lever() { /* là où le ciel descend le plus bas, à gauche pour le lever, à droite pour le coucher */
      const l = toile(94, 167).getContext('2d', { willReadFrequently: true }); l.drawImage(img.decor, 0, 0, 94, 167);
      const a = l.getImageData(0, 0, 94, 167).data, toit = x => { for (let y = 0; y < 167; y++) if (a[(y * 94 + x) * 4 + 3] > 128) return y; return 130; };
      const bas = (de, a2) => { let mieux = [0, de]; for (let x = de; x <= a2; x++) { let h = 999; for (let k = -3; k <= 3; k++) h = Math.min(h, toit(x + k)); if (h > mieux[0]) mieux = [h, x]; } return mieux; };
      let g = bas(12, 44), d = bas(50, 82);
      const fond = g[0] > d[0] ? g : d;
      if (g[0] < fond[0] - 30) g = [fond[0], Math.max(8, fond[1] - 12)];
      if (d[0] < fond[0] - 30) d = [fond[0], Math.min(86, fond[1] + 12)];
      S.lever = [g[1] * 10, toit(g[1]) * 10 + 4]; S.coucher = [d[1] * 10, toit(d[1]) * 10 + 4];
    }
    const fondus = [];
    function fondu(k, a, b, i, q) { /* la couleur d'un nuage entre deux moments : un mélange exact, jamais deux voiles superposés */
      if (!q) return a;
      const f = fondus[k] || (fondus[k] = { c: toile(a.width, a.height), cle: '' }), cle = i + ':' + q;
      if (f.cle !== cle) { f.cle = cle; const x = f.c.getContext('2d'); x.globalCompositeOperation = 'copy'; x.globalAlpha = 1 - q; x.drawImage(a, 0, 0); x.globalCompositeOperation = 'lighter'; x.globalAlpha = q; x.drawImage(b, 0, 0); }
      return f.c;
    }
    /* deux moments se fondent l'un dans l'autre : un mélange exact des deux images (jamais deux couches superposées, qui feraient un saut à la fin) */
    const melanges = {};
    function couches(dessine) {
      const A = moments[T.i] || moments[1], B = moments[T.j] || A, pas = Math.round(T.q * 240) / 240;
      dessine(new Proxy({}, { get: (_, cle) => {
        const a = A[cle], f = melanges[cle] || (melanges[cle] = { c: toile(a.width, a.height), cle: '' }), k = T.i + ':' + pas;
        if (f.cle !== k || f.de !== a) { f.cle = k; f.de = a; const x = f.c.getContext('2d'); x.globalCompositeOperation = 'copy'; x.globalAlpha = 1 - pas; x.drawImage(a, 0, 0); x.globalCompositeOperation = 'lighter'; x.globalAlpha = pas; x.drawImage(B[cle], 0, 0); }
        return f.c;
      } }), 1);
    }
    function dessinerFond(c, t, force) {
      const dtv = Math.min(.05, Math.max(0, t - (ressorts.t || t))); ressorts.t = t; poussee += dtv * .9 * rafaleDe(470, t);
      const bas = S.ciel[S.ciel.length - 1][0], g = c.createLinearGradient(0, 0, 0, bas);
      const ca = M.cielDe(T.a, S, bas), cb = M.cielDe(T.b, S, bas);
      M.ARRETS.forEach((v, k) => g.addColorStop(v, `rgb(${ca[k].map((q, n) => Math.round(q + (cb[k][n] - q) * T.q))})`));
      c.fillStyle = g; c.fillRect(0, 0, 941, 1672);
      M.astres(c, T, S, t, bas);
      const opaque = m => m.id === 'nuit' ? .72 : m.id === 'crepuscule' ? .88 : 1;
      const A = moments[T.i] || moments[1], B = moments[T.j] || A, pas = Math.round(T.q * 240) / 240;
      c.globalAlpha = opaque(T.a) + (opaque(T.b) - opaque(T.a)) * T.q;
      A.nuages.forEach((n, k) => {
        const long = 941 + n.w, X = (n.x0 * long + (t + poussee) * n.v) % long - n.w;
        c.drawImage(fondu(k, n.im, B.nuages[k].im, T.i, pas), X, n.y - n.im.height / 2);
      });
      c.globalAlpha = 1;
      couches((m, al) => { c.globalAlpha = al; c.drawImage(m.decor, 0, 0, 941, 1672); });
      c.globalAlpha = 1;
      const soleilHaut = Math.max(T.jour, T.u >= 1 && T.u < 2 ? 1 - T.q : 0);
      if (!S.ombres && soleilHaut > .02 && force < .5) {
        c.save(); c.beginPath(); c.rect(0, sol0, 941, 1672 - sol0); c.clip(); c.globalAlpha = soleilHaut * (1 - 2 * force);
        for (const [p, y, l] of [[.1, sol0 + (1672 - sol0) * .3, 520], [.65, sol0 + (1672 - sol0) * .72, 640]]) {
          c.save(); c.translate(((t + poussee) * 24 + p * 2200) % 2200 - 620, y); c.scale(1, .26);
          const g = c.createRadialGradient(0, 0, 0, 0, 0, l); g.addColorStop(0, 'rgba(96,74,120,.13)'); g.addColorStop(.65, 'rgba(96,74,120,.09)'); g.addColorStop(1, 'rgba(96,74,120,0)');
          c.fillStyle = g; c.beginPath(); c.arc(0, 0, l, 0, 6.3); c.fill(); c.restore();
        }
        c.restore(); c.globalAlpha = 1;
      }
      if (S.ombres && soleilHaut > .02) { /* l'ombre des nuages passe lentement sur les dalles */
        c.save(); c.beginPath(); S.ombres.forEach(([x, y], i) => i ? c.lineTo(x, y) : c.moveTo(x, y)); c.clip(); c.globalAlpha = soleilHaut;
        for (const [p, y, l] of [[0, 1220, 640], [.55, 1500, 720]]) {
          c.save(); c.translate((t * 26 + p * 1900) % 1900 - 480, y); c.scale(1, .34);
          const g = c.createRadialGradient(0, 0, 0, 0, 0, l); g.addColorStop(0, 'rgba(96,74,120,.17)'); g.addColorStop(.7, 'rgba(96,74,120,.13)'); g.addColorStop(1, 'rgba(96,74,120,0)');
          c.fillStyle = g; c.beginPath(); c.arc(0, 0, l, 0, 6.3); c.fill(); c.restore();
        }
        c.restore();
      }
      if (img.eau) { /* les reflets ondulent */
        const haut = S.eau;
        couches((m, al) => {
          c.globalAlpha = al;
          for (let y = haut; y < 1672; y += 5) {
            const creux = Math.min(1, .45 + (y - haut) / 200), dx = (Math.sin(t * 1.7 + y * .085) + .5 * Math.sin(t * 2.6 - y * .031)) * 2.6 * creux * (1 + force + .9 * rafaleDe(470, t));
            c.drawImage(m.eau, 0, y - haut, 941, Math.min(5, 1672 - y), dx, y, 941, Math.min(5, 1672 - y));
          }
        });
        const sol = M.soleil(S, T.u), lun = M.lune(S, T.u);
        for (const [ax, fort, teinte2] of [[sol && sol[0], sol ? M.presence(T.u) : 0, '255,226,170'], [lun && lun[0], lun ? lun[2] : 0, '255,243,214']]) {
          if (fort < .03 || force > .6) continue;
          for (let i = 0; i < 46; i++) { /* un chemin de petits éclats qui s'élargit vers nous */
            const q = i / 45, y = haut + 8 + q * (1672 - haut - 40), a = .5 + .5 * Math.sin(t * (1.3 + (i % 5) * .23) + i * 2.4);
            const l2 = (10 + 62 * q) * (.35 + .65 * a), x = ax + Math.sin(i * 7.3 + t * .7) * (14 + 70 * q) * (.35 + .65 * Math.abs(Math.sin(i * 3.1)));
            c.globalAlpha = fort * (1 - force) * a * (.75 - .4 * q); c.fillStyle = `rgb(${teinte2})`; c.beginPath(); c.ellipse(x, y, l2 / 2, 1.6 + 2 * q, 0, 0, 6.3); c.fill();
          }
        }
        c.globalAlpha = 1;
        couches((m, al) => { c.globalAlpha = al; c.drawImage(m.devant, 0, haut); });
        c.strokeStyle = `rgb(${[234, 255, 251].map((v, k) => Math.round(T.nuage[k] + (v - T.nuage[k]) * T.jour))})`; c.lineCap = 'round'; c.lineWidth = 3;
        for (const o of reflets) {
          const a = Math.sin(t * 1.1 + o.p); if (a <= 0) continue;
          c.globalAlpha = .65 * a; c.beginPath(); c.moveTo(o.x - o.l * a / 2 + t % 6, o.y); c.lineTo(o.x + o.l * a / 2 + t % 6, o.y); c.stroke();
        }
        c.globalAlpha = 1;
      }
      
      const balance = (q, px, vit, ph) => { /* de -1 à 1 : la plante plie sous la rafale, revient, dépasse un peu : jamais un métronome */
        let e = ressorts.get(q);
        if (!e) ressorts.set(q, e = { x: 0, v: 0, w: 6.283 * (.34 + .22 * vit / 2.2 + .12 * Math.sin(ph * 7)) });
        const vent = (souffleDe(t - px / 420) + .8 * rafaleDe(px, t)) * (1 + .6 * force) + .28 * bruit(t * 1.9 + ph * 13) + .16 * bruit(t * 4.1 + ph * 29);
        e.v += (e.w * e.w * (vent - e.x) - 2 * .2 * e.w * e.v) * dtv; e.x += e.v * dtv;
        return Math.tanh(e.x * 1.15);
      };
      const piece = q => { const [ax, ay, w, h, x, y, px, py, amp, vit, ph, ech] = q, souple = amp > .19, k = balance(q, px, vit, ph); /* une fleur seule : elle penche, glisse et s'aplatit un peu sous le vent */
        c.save(); c.translate(px + (souple ? k * 3.2 : 0), py + (souple ? Math.abs(k) * 1.2 : 0)); c.rotate(souple ? k * .09 : amp * k); c.scale(ech * (souple ? 1 - .035 * Math.abs(k) : 1), ech);
        couches((m, al) => { c.globalAlpha = al; c.drawImage(m.pieces, ax, ay, w, h, x - px, y - py, w, h); });
        c.restore();
      };
      for (const q of S.touffes || []) { /* la touffe entière, puis ses fleurs qui la suivent */
        const [ax, ay, w, h, x, y, px, py, amp, vit, ph, enfants, enPot] = q;
        /* une touffe coupée par le bord de l'image est poussée un peu dehors : le bord ne se découvre jamais */
        const marge = enPot ? 0 : Math.min(16, amp * Math.max(w, h) * .8), dx = x <= 2 ? -marge : x + w >= 939 ? marge : 0, dy = y + h >= 1670 ? marge : 0;
        c.save(); c.translate(px + dx, py + dy); c.rotate(amp * balance(q, px, vit, ph)); c.translate(-px, -py);
        couches((m, al) => { c.globalAlpha = al; c.drawImage(m.touffes, ax, ay, w, h, x, y, w, h); });
        for (const k of enfants) piece(S.pieces[k]);
        c.restore();
      }
      if (img.pieces) { const prises = new Set((S.touffes || []).flatMap(q => q[11])); S.pieces.forEach((p, k) => { if (!prises.has(k)) piece(p); }); }
      c.globalAlpha = 1;
      M.eclairage(c, T, S);
      if (T.feux > .01) M.lueurs(c, T, S, t);
    }

    let mouille = 0;
    function teinteDe(m, [r, v, b]) { if (!m.ombre) return [r, v, b]; const l = .3 * r + .59 * v + .11 * b; return [r, v, b].map((p, k) => Math.max(0, Math.min(255, Math.round((l + (p - l) * m.sat) * (m.ombre[k] + (m.lumiere[k] - m.ombre[k]) * l / 255))))); }
    function teinte(rvb) { /* la même couleur d'heure et de pluie que les fleurs de l'image */
      const a = teinteDe(T.a, rvb), z = teinteDe(T.b, rvb);
      return a.map((p, k) => Math.max(0, Math.min(255, Math.round((p + (z[k] - p) * T.q) * (1 - .24 * mouille)))));
    }
    const rgb = v => `rgb(${teinte(v)})`;
    function couleursDesFleurs() { /* chaque pétale a la couleur de la fleur d'où il part */
      const x = toile(941, 1672).getContext('2d', { willReadFrequently: true }); x.drawImage(img.decor, 0, 0);
      if (img.touffes) for (const [ax, ay, w, h, px, py] of S.touffes) x.drawImage(img.touffes, ax, ay, w, h, px, py, w, h);
      S.couleurs = S.fleurs.map(([fx, fy]) => {
        const p = x.getImageData(fx - 10, fy - 10, 20, 20).data, l = [];
        for (let i = 0; i < p.length; i += 4) if (p[i + 3] > 200 && p[i] > 190 && p[i] - p[i + 1] > 45 && p[i + 2] > 80) l.push([p[i], p[i + 1], p[i + 2]]);
        l.sort((a, b) => a[1] - b[1]); return l.length > 12 ? l[l.length >> 1] : null;
      });
    }
    function forme(c, taille, retourne, couleur) { /* un vrai pétale : pointe douce, petite échancrure, nervure, dessus et dessous */
      const clair = couleur.map(v => v + (255 - v) * (retourne ? .62 : .42)), fonce = couleur.map((v, k) => v * [.97, .82, .88][k]);
      const g = c.createLinearGradient(-taille, 0, taille, 0); g.addColorStop(0, rgb(fonce)); g.addColorStop(.55, rgb(couleur)); g.addColorStop(1, rgb(clair));
      const n = taille * 1.2;
      c.fillStyle = g; c.beginPath(); c.moveTo(-n, 0);
      c.bezierCurveTo(-n * .55, -n * .42, n * .1, -n * .86, n * .86, -n * .48); c.quadraticCurveTo(n * 1.08, -n * .25, n * .82, 0);
      c.quadraticCurveTo(n * 1.08, n * .25, n * .86, n * .48); c.bezierCurveTo(n * .1, n * .86, -n * .55, n * .42, -n, 0); c.fill();
      c.strokeStyle = rgb(clair); c.lineWidth = Math.max(.8, taille * .09); c.lineCap = 'round'; c.beginPath(); c.moveTo(-n * .75, 0); c.quadraticCurveTo(-n * .1, -n * .12, n * .45, 0); c.stroke();
    }
    /* trois pétales sortent de l'image : ils quittent la fleur et viennent vers nous en grandissant */
    const proches = bouquet < 2 ? [] : [0, 1, 2].map(i => ({ t0: null, attente: 4 + i * 6.5 }));
    function proche(c, q, t) {
      if (q.t0 === null) q.t0 = t + q.attente;
      const age = t - q.t0; if (age < 0) return;
      if (q.x0 === undefined) { const n = Math.random() * S.fleurs.length | 0; Object.assign(q, { x0: S.fleurs[n][0] + (Math.random() < .5 ? -22 : 22), y0: S.fleurs[n][1] + 10, n, duree: hasard(7, 9.5), a: hasard(0, 6.3), dx: hasard(-160, 160) }); }
      const k = age / q.duree;
      if (k >= 1) { q.x0 = undefined; q.t0 = t + hasard(3, 9); return; }
      const x = q.x0 + ((q.x0 - 470) * .9 + q.dx) * k * k + Math.sin(age * 1.5 + q.a) * 40 * k + 26 * Math.sin(Math.min(1, k * 2) * 1.57);
      const y = q.y0 + (1780 - q.y0) * Math.pow(k, 2);
      const taille = 9 + 34 * k * k, tour = Math.cos(age * 2.3 + q.a);
      c.save(); c.translate(x, y); c.rotate(q.a + Math.sin(age * 1.1 + q.a) * 1.3 + age * .35);
      c.globalAlpha = Math.min(1, age * 2.5) * (1 - .25 * k); c.shadowColor = 'rgba(70,40,80,.22)'; c.shadowBlur = 8 + 14 * k; c.shadowOffsetY = 6 * k;
      c.scale(1, Math.max(.2, Math.abs(tour))); forme(c, taille, tour < 0, (S.couleurs && S.couleurs[q.n]) || [247, 150, 170]); c.restore();
      c.globalAlpha = 1;
    }

    function petale(c, q, t) {
      if (q.t0 === null) q.t0 = t + q.attente; /* le premier arrive après un instant, puis un par un */
      let age = t - q.t0;
      if (age < 0) return;
      if (q.cache) { naitre(q, t + hasard(.5, 3)); return; }
      const reste = surEau ? 9 : 12;
      if (age > q.duree + reste) { naitre(q, t + (bouquet > 1 ? hasard(.5, 5) : hasard(9, 22))); return; }
      const lin = Math.min(1, age / q.duree), k = lin < .3 ? lin * lin / .51 : (lin - .15) / .85, apres = Math.max(0, age - q.duree), pose = Math.min(1, apres / 1.1), doux = 1 - Math.pow(1 - pose, 3);
      const sens = q.a < 3.15 ? 1 : -1, tombe = Math.min(age, q.duree);
      const h = k < .7 ? k * 1.1 : .77 + .23 * (1 - Math.pow(1 - (k - .7) / .3, 2));
      let x = q.x0 + (q.x1 - q.x0) * k + Math.sin(tombe * 1.7 + q.a) * 34 * Math.sin(k * Math.PI) + sens * 16 * doux;
      let y = q.y0 + (q.y1 - q.y0) * Math.min(1, h);
      x += 46 * rafaleDe(x, t) * (1 - doux) * Math.sin(k * Math.PI);
      if (surEau) { x += apres * 9; y += apres * 6 + Math.sin(apres * 2.4) * 2.5 * pose; }
      const taille = q.r * (1 + (Math.min(1.25, prof(q.y1)) - 1) * k) * Math.min(1, .45 + age * .45);
      const angle = q.a + Math.sin(tombe * 1.4 + q.a), plat = .35 + .35 * Math.abs(Math.sin(tombe * 2.1 + q.a));
      const fini = Math.round(angle / Math.PI) * Math.PI + sens * .25;
      const rot = angle + (fini - angle) * doux + (surEau ? Math.sin(apres * .7) * .5 : 0);
      const alpha = .95 * Math.min(1, age * 1.3) * Math.min(1, Math.max(0, (q.duree + reste - age) / 2.5));
      if (surEau && apres > 0 && apres < 1.4) { /* l'eau fait deux ronds quand il la touche */
        c.strokeStyle = rgb([242, 255, 253]); c.lineWidth = 2;
        for (const d of [0, .35]) { const s = (apres - d) / 1.05; if (s <= 0 || s >= 1) continue; c.globalAlpha = (1 - s) * .8; c.beginPath(); c.ellipse(q.x1 + sens * 8, q.y1, (8 + 34 * s), (3 + 11 * s), 0, 0, 6.3); c.stroke(); }
      }
      if (!surEau && k > .75) { c.globalAlpha = .22 * alpha * (k - .75) / .25; c.fillStyle = '#6a5f8c'; c.beginPath(); c.ellipse(x + 3, q.y1 + 4, taille * .9, taille * .28, 0, 0, 6.3); c.fill(); }
      const tour = Math.cos(tombe * 2.1 + q.a), ouvert = Math.max(.22, Math.abs(tour));
      c.save(); c.translate(x, y); c.rotate(rot); c.globalAlpha = alpha; c.scale(1, ouvert + (.45 - ouvert) * doux);
      forme(c, taille, tour < 0 && pose < .5, (S.couleurs && S.couleurs[q.n]) || (q.ton === '#f58aa0' ? [245, 138, 160] : [255, 171, 184])); c.restore();
      c.globalAlpha = 1;
    }

    function pluie(c, t, force) {
      const pente = S.penchant;
      c.lineCap = 'round'; c.strokeStyle = rgb([232, 242, 255]);
      for (const g of rideau) { /* trois profondeurs : loin fin et pâle, près long et rare */
        const l = 22 + 62 * g.z, long = 1672 + l, y = (g.p * long + t * (1150 + 1100 * g.z) * g.v) % long, x = (((g.x * 1400 + y * pente) % 1400) + 1400) % 1400 - 230;
        c.globalAlpha = (.34 + .3 * g.z) * force; c.lineWidth = 1.2 + 1.8 * g.z;
        c.beginPath(); c.moveTo(x - l * pente, y - l); c.lineTo(x, y); c.stroke();
      }
      c.fillStyle = rgb([255, 255, 255]);
      for (const o of impacts) { /* sur la pierre : trois gouttelettes qui sautent, sans rond */
        const n = t / o.d + o.p, s = (n % 1) / .42; if (s >= 1) continue;
        const [x, y] = places[(o.i * 7 + Math.floor(n) * 13) % places.length], k = prof(y);
        c.globalAlpha = (1 - s) * .95 * force;
        for (const d of [-1, .15, 1]) { c.beginPath(); c.arc(x + d * (2 + s * 11) * k, y - Math.sin(s * 3.14) * (d === .15 ? 13 : 8) * k, 2.6 * k * (1 - s * .5), 0, 6.3); c.fill(); }
      }
      c.strokeStyle = rgb([242, 255, 253]);
      for (const o of ronds) { /* sur l'eau : un rond qui s'élargit et disparaît */
        const n = t / o.d + o.p, s = n % 1, [x, y] = placesEau[(o.i * 7 + Math.floor(n) * 13) % placesEau.length], k = Math.max(.25, .35 + (y - S.eau) / 700);
        c.globalAlpha = (1 - s) * (1 - s) * .9 * force; c.lineWidth = 2;
        c.beginPath(); c.ellipse(x, y, (2 + 30 * s) * k, (1 + 9 * s) * k, 0, 0, 6.3); c.stroke();
      }
      for (const f of filets) { /* une goutte d'eau qui glisse sur le mur, maigrit et s'efface */
        const long = f.y1 - f.y0, cycle = long / (f.v * 1.9) + .9, q = ((t / cycle) + f.p) % 1, a = Math.min(1, q * 1.3);
        const glisse = Math.pow(a, 1.55), y = f.y0 + long * Math.min(1, glisse);
        const vie = Math.min(1, q * 9) * Math.max(0, 1 - Math.max(0, a - .35) / .65), r = 2.9 * (1 - .55 * a), traine = Math.min(70, y - f.y0);
        if (vie <= 0) continue;
        const deg = c.createLinearGradient(0, y - traine, 0, y); deg.addColorStop(0, 'rgba(92,108,150,0)'); deg.addColorStop(1, 'rgba(92,108,150,.42)');
        c.globalAlpha = force * vie; c.strokeStyle = deg; c.lineWidth = r * .9; c.beginPath(); c.moveTo(f.x, y - traine); c.lineTo(f.x, y); c.stroke();
        c.fillStyle = 'rgba(150,176,214,.62)'; c.beginPath(); c.moveTo(f.x, y - r * 3.2); c.quadraticCurveTo(f.x + r * 1.25, y - r * .2, f.x, y + r); c.quadraticCurveTo(f.x - r * 1.25, y - r * .2, f.x, y - r * 3.2); c.fill();
        c.fillStyle = 'rgba(255,255,255,.65)'; c.beginPath(); c.arc(f.x - r * .3, y, r * .28, 0, 6.3); c.fill();
      }
      c.globalAlpha = 1;
    }

    /* vent de sable dessiné comme l'image : des formes pleines aux couleurs du sol, jamais de grain ni de flou */
    let solRVB = null;
    function couleurDuSol() {
      const x = toile(941, 1672).getContext('2d', { willReadFrequently: true }); x.drawImage(img.decor, 0, 0);
      const l = []; for (let i = 0; i < S.sols.length; i += Math.max(1, S.sols.length / 80 | 0)) { const p = x.getImageData(S.sols[i][0] | 0, S.sols[i][1] | 0, 1, 1).data; if (p[3] > 200 && p[0] >= p[2]) l.push([p[0], p[1], p[2]]); }
      if (!l.length) return [240, 196, 150];
      l.sort((a, b) => a[0] + a[1] + a[2] - b[0] - b[1] - b[2]); return l[l.length * .6 | 0];
    }
    const graine = n => { let z = n * 9973 + 17; return (de, a) => { z = (z * 48271) % 2147483647; return de + (a - de) * z / 2147483647; }; };
    /* un banc de poussière : des lobes éclairés d'en haut, une base posée au sol, une longue traîne ; chacun a sa forme */
    const bancs = Array.from({ length: 7 }, (_, v) => {
      const h = graine(v + 3), lobes = [];
      for (let i = 0; i < 15; i++) { const q = i / 14, r = (14 + 46 * Math.sin(Math.pow(q, 1.5) * 2.75 + .15)) * h(.7, 1.15); lobes.push([70 + 350 * q + h(-14, 14), 150 - r * h(.55, .95), r]); }
      for (let i = 0; i < 9; i++) { const q = h(.35, .95), r = h(11, 27); lobes.push([70 + 350 * q, 150 - h(18, 70) * Math.sin(q * 2.6), r]); }
      lobes.sort((a, b) => a[1] - a[2] - (b[1] - b[2]));
      const traits = Array.from({ length: 16 }, () => [h(0, 330), h(108, 158), h(40, 130), h(1.6, 4.2), h(-5, 5), h(0, 1)]);
      return { c: toile(520, 190), cle: '', lobes, traits };
    });
    function peindre(b, tons) {
      const [clair, moyen, creux, liseré] = tons, x = b.c.getContext('2d');
      x.globalCompositeOperation = 'source-over'; x.globalAlpha = 1; x.clearRect(0, 0, 520, 190);
      const disque = (cx, cy, r, col, a = 1) => { x.globalAlpha = a; x.fillStyle = col; x.beginPath(); x.arc(cx, cy, r, 0, 6.3); x.fill(); };
      const masse = new Path2D(); for (const [cx, cy, r] of b.lobes) { masse.moveTo(cx + r, cy); masse.arc(cx, cy, r, 0, 6.3); }
      x.fillStyle = moyen; x.fill(masse);
      x.save(); x.clip(masse); /* des facettes éclairées d'en haut à gauche, qui se fondent dans la masse comme les plis d'un rocher */
      for (const [cx, cy, r] of b.lobes) { if (r < 24) continue;
        const pli = (col, dx, dy, k, a) => { const g = x.createLinearGradient(0, cy + dy * r - k * r, 0, cy + dy * r + k * r); g.addColorStop(0, col); g.addColorStop(1, col.replace('rgb(', 'rgba(').replace(')', ',0)')); x.globalAlpha = a; x.fillStyle = g; x.beginPath(); x.ellipse(cx + dx * r, cy + dy * r, k * r, k * r * .82, -.25, 0, 6.3); x.fill(); };
        pli(creux, .16, .14, .9, .38); pli(clair, -.12, -.2, .86, 1); pli(liseré, -.26, -.5, .46, .8);
      }
      let o = x.createLinearGradient(0, 96, 0, 160); o.addColorStop(0, 'rgba(0,0,0,0)'); o.addColorStop(1, creux); x.globalAlpha = .6; x.fillStyle = o; x.fillRect(0, 96, 520, 70);
      x.restore();
      x.globalAlpha = 1;
      for (const [tx, ty, l, e, o, q] of b.traits) { /* des stries fines, comme les strates des rochers */
        x.fillStyle = q < .4 ? clair : q < .75 ? moyen : creux; x.beginPath(); x.moveTo(tx, ty);
        x.quadraticCurveTo(tx + l * .5, ty - e + o, tx + l, ty); x.quadraticCurveTo(tx + l * .5, ty + e * .6 + o, tx, ty); x.fill();
      }
      x.globalCompositeOperation = 'destination-out'; /* la base se mêle au sol, la traîne s'efface */
      let g = x.createLinearGradient(0, 118, 0, 172); g.addColorStop(0, 'rgba(0,0,0,0)'); g.addColorStop(1, 'rgba(0,0,0,1)'); x.fillStyle = g; x.fillRect(0, 118, 520, 72);
      g = x.createLinearGradient(0, 0, 260, 0); g.addColorStop(0, 'rgba(0,0,0,1)'); g.addColorStop(1, 'rgba(0,0,0,0)'); x.fillStyle = g; x.fillRect(0, 0, 260, 190);
    }
    const nuees = !vent ? [] : Array.from({ length: 18 }, (_, i) => { const z = i % 3; return { z, f: i % 7, x: (i * .618 + .07) % 1, y: sol0 + (1672 - sol0) * [.06, .34, .74][z] + hasard(-40, 60), k: [.42, .72, 1.15][z] * hasard(.85, 1.2), v: [95, 150, 235][z] * hasard(.9, 1.1), p: hasard(0, 6.3) }; }).sort((a, b) => a.z - b.z);
    const rubans = !vent ? [] : Array.from({ length: 9 }, (_, i) => ({ x: (i * .618 + .3) % 1, y: sol0 - 120 + (1720 - sol0) * ((i * .381) % 1), l: hasard(170, 360), v: hasard(260, 420), p: hasard(0, 6.3) }));
    const brins = !vent ? [] : Array.from({ length: 150 }, (_, i) => { const y = sol0 - 60 + (1710 - sol0) * Math.random(), k = Math.max(.55, prof(y)); return { x: Math.random() * 1300, y, k, v: hasard(220, 430) * k, p: hasard(0, 6.3), r: hasard(3, 7) * Math.min(1.2, k), ton: i % 3, rang: Math.random() }; });
    function sable(c, t, force) {
      if (!solRVB) solRVB = couleurDuSol();
      const mele = (a, b, q) => a.map((v, k) => v + (b[k] - v) * q);
      const tons = [mele(solRVB, [255, 236, 204], .58), mele(solRVB, [255, 224, 188], .14), mele(solRVB, [182, 116, 120], .38), mele(solRVB, [255, 248, 226], .82)].map(v => rgb(v.map(Math.round)));
      const cle = tons.join();
      if (meteo !== souffle) { souffle = meteo; if (meteo) { depart = t; fin = -1e9; } else fin = t; }
      const front = souffle || fin > 0 ? -220 + (t - depart) * 330 : -1e9, queue = souffle ? -1e9 : -220 + (t - fin) * 420;
      const dedans = x => Math.max(0, Math.min(1, (front - x) / 420, (x - queue) / 420));
      const voile = Math.max(0, Math.min(1, (front - 200) / 800, (1100 - queue) / 800));
      if (voile > .02) { /* un voile plat, de la couleur claire du sol */
        const col = teinte(mele(solRVB, [255, 228, 192], .3).map(Math.round)).join(','), g = c.createLinearGradient(0, sol0 - 420, 0, 1672);
        g.addColorStop(0, `rgba(${col},0)`); g.addColorStop(.4, `rgba(${col},${.3 * voile})`); g.addColorStop(1, `rgba(${col},${.16 * voile})`);
        c.fillStyle = g; c.fillRect(0, sol0 - 420, 941, 2092 - sol0); }
      for (const n of nuees) { /* des volutes qui roulent, en deux tons comme les nuages de l'image */
        const coup = rafaleDe(n.x * 941, t), d = dedans((n.x * 1900 + t * n.v) % 1900 - 560);
        const a = Math.max(d, n.z === 0 ? .6 * coup : 0) * [.92, .9, .78][n.z]; if (a < .03) continue;
        const x = (n.x * 1900 + t * n.v) % 1900 - 560, y = n.y + Math.sin(t * .7 + n.p) * 9 * n.k, k = n.k * (1 + .06 * Math.sin(t * 1.3 + n.p));
        const banc = bancs[n.f]; if (banc.cle !== cle) { banc.cle = cle; peindre(banc, tons); }
        c.globalAlpha = a; c.save(); c.translate(x, y); c.scale(k, k * (1 + .05 * Math.sin(t * 2 + n.p))); c.drawImage(banc.c, -260, -150); c.restore();
      }
      for (const r of rubans) { /* des bandes effilées qui ondulent avec le vent */
        const x = (r.x * 1700 + t * r.v) % 1700 - 400, a = Math.max(dedans(x), .45 * rafaleDe(x, t)); if (a < .05) continue;
        const onde = Math.sin(t * 1.6 + r.p) * 16;
        c.globalAlpha = .75 * a; c.fillStyle = tons[0]; c.beginPath(); c.moveTo(x - r.l, r.y);
        c.bezierCurveTo(x - r.l * .6, r.y - onde - 9, x - r.l * .3, r.y + onde - 9, x, r.y - 2);
        c.quadraticCurveTo(x + 10, r.y + 2, x, r.y + 5);
        c.bezierCurveTo(x - r.l * .3, r.y + onde + 7, x - r.l * .6, r.y - onde + 4, x - r.l, r.y); c.fill();
      }
      for (const g of brins) { /* quelques éclats plats emportés */
        const x = (g.x + t * g.v) % 1300 - 180; if (x < -8 || x > 950) continue;
        const a = Math.max(g.rang < .12 ? .6 : 0, dedans(x), g.rang < .3 ? rafaleDe(x, t) : 0); if (a < .08) continue;
        const y = g.y + (Math.sin(x * .021 + g.p - t * 2.2) * 14 + Math.sin(x * .006 + g.p * 3 + t) * 18) * g.k;
        c.globalAlpha = .85 * a; c.fillStyle = tons[g.ton]; c.beginPath(); c.ellipse(x, y, g.r, g.r * .45, Math.sin(t * 3 + g.p) * .5, 0, 6.3); c.fill();
      }
      c.globalAlpha = 1;
    }

    let force = 0, avant = 0, nb = 0, note = false;
    const image = ms => {
      requestAnimationFrame(image);
      const t = ms / 1000, dt = Math.min(.05, t - avant); avant = t;
      if (!vu || !pret) return;
      if (!S.lever) { lever(); if (S.fleurs.length) couleursDesFleurs(); }
      calculer();
      avancer(ms, pret1); T = M.instant(u);
      force += ((meteo ? 1 : 0) - force) * Math.min(1, dt * (S.meteo === 'sable' ? .45 : .9));
      const r = plan.getBoundingClientRect(), d = Math.min(devicePixelRatio || 1, 2), W = Math.round(r.width * d), H = Math.round(r.height * d);
      if (cf.width !== W || cf.height !== H) { cf.width = cd.width = W; cf.height = cd.height = H; }
      const a = cf.getContext('2d'), c = cd.getContext('2d');
      a.setTransform(W / 941, 0, 0, H / 1672, 0, 0); dessinerFond(a, t, force);
      cf.style.filter = S.meteo !== 'sable' && force > .02 ? `brightness(${1 - .24 * force}) saturate(${1 - .2 * force}) hue-rotate(${8 * force}deg)` : '';
      c.setTransform(1, 0, 0, 1, 0, 0); c.clearRect(0, 0, W, H); c.setTransform(W / 941, 0, 0, H / 1672, 0, 0);
      mouille = S.meteo === 'sable' ? 0 : force;
      for (const q of petales) petale(c, q, t);
      if (S.meteo === 'sable') sable(c, t, force); else if (force > .02) pluie(c, t, force);
      for (const q of proches) proche(c, q, t);
      reponses(c, t);
      etoiles(c, t);
      if (son && meteo) { filtre.frequency.value = S.meteo === 'sable' ? 600 : 3200; son.gain.value = force * .22; }
      /* note ce que le téléphone arrive à faire (images par seconde), pour vérifier sans lui demander */
      if (!nb++) { const t0 = ms; setTimeout(async () => {
        if (note) return; note = true;
        try { const db = await window.claude?.use?.('db'); await db?.doc('diag/dernier').set({ at: Date.now(), scene: id, ips: Math.round(nb / ((performance.now() - t0) / 1000)), ecran: innerWidth + 'x' + innerHeight, reduit: matchMedia('(prefers-reduced-motion: reduce)').matches }); } catch { /* sans base */ }
      }, 6000); }
    };
    requestAnimationFrame(image);
  }
  ORDRE.forEach((id, i) => monter(window.SCENE[id], i));
  addEventListener('resize', cadrer); cadrer();
})();

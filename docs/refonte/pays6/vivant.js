/* Scènes vivantes, moteur commun à toutes les images : ciel et nuages derrière, décor, eau, pièces rigides devant.
   Une scène = des fichiers préparés par prep.py (aucune image n'est déformée, sauf les reflets de l'eau). */
(() => {
  'use strict';
  const ORDRE = window.ORDRE, main = document.querySelector('main');
  let meteo = false, audio = null, son = null, filtre = null;
  const M = window.Moments; let moment = M.liste[1];
  const puces = [];
  function choisir(m) {
    moment = m; for (const [b, id] of puces) b.setAttribute('aria-pressed', id === m.id);
  }
  const boutons = [];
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

  function monter(S, rang) {
    const id = S.id, el = document.createElement('section');
    el.innerHTML = `<div class="flou" style="background-image:url(${id}-fond.webp)"></div><div class="plan"><img src="${id}-fond.webp" alt="${S.nom}" loading="lazy"><canvas class="fond"></canvas><canvas class="voile"></canvas><canvas class="dessus"></canvas></div><div class="pied"><nav>${M.liste.map(m => `<button data-m="${m.id}" aria-pressed="${m.id === moment.id}">${m.nom}</button>`).join('')}</nav><button class="meteo" aria-pressed="false">${nomMeteo(S)}</button><h2>${S.nom}<small>${S.detail} · ${rang + 1}/${ORDRE.length}</small></h2></div>`;
    main.appendChild(el);
    const plan = el.querySelector('.plan'), cf = plan.querySelector('.fond'), cd = plan.querySelector('.dessus'), bouton = el.querySelector('.meteo');
    const voile = plan.querySelector('.voile');
    for (const b of el.querySelectorAll('nav button')) { puces.push([b, b.dataset.m]); b.onclick = () => choisir(M.liste.find(m => m.id === b.dataset.m)); }
    boutons.push([bouton, S]); bouton.onclick = basculer;

    /* les images ne se chargent que quand la scène approche */
    const img = {}; let pret = false, demande = false;
    const charger = (cle, f) => new Promise((ok, non) => { const i = new Image(); i.onload = () => { img[cle] = i; ok(); }; i.onerror = non; i.src = f; });
    function chargerTout() {
      if (demande) return; demande = true;
      const l = [charger('decor', `${id}-decor.webp`)];
      if (S.pieces.length) l.push(charger('pieces', `${id}-pieces.webp`));
      if (S.balance) l.push(charger('ciel', `${id}-ciel.webp`)); else l.push(charger('nuages', `${id}-nuages.webp`));
      if (S.eau) l.push(charger('eau', `${id}-eau.webp`));
      Promise.all(l).then(() => { pret = true; }).catch(() => { demande = false; });
    }
    let vu = false;
    new IntersectionObserver(es => es.forEach(e => { if (e.isIntersecting) chargerTout(); }), { rootMargin: '100% 0px' }).observe(el);
    new IntersectionObserver(es => es.forEach(e => { vu = e.isIntersecting; }), { threshold: .1 }).observe(el);

    /* à quelle profondeur est un point : plus gros devant */
    const sol0 = Math.min(...S.sols.map(p => p[1]));
    const prof = y => .45 + Math.max(0, y - sol0) / 600;

    /* pétales : ils partent d'une fleur et se posent sur le sol, ou sur l'eau où le courant les emporte */
    const surEau = S.petales === 'eau';
    const naitre = (q, t) => {
      const [x0, y0] = pris(S.fleurs), cibles = surEau ? S.surface : S.sols; let but = pris(cibles);
      for (let i = 0; i < 30 && (Math.abs(but[0] - x0) > 300 || but[1] < y0 + 80); i++) but = pris(cibles);
      Object.assign(q, { x0, y0, x1: but[0], y1: Math.max(but[1], y0 + 80), t0: t, duree: Math.max(3, (but[1] - y0) / hasard(75, 120)), a: hasard(0, 6.3), r: hasard(9, 14), ton: Math.random() < .5 ? '#f58aa0' : '#ffabb8' });
    };
    const petales = !S.fleurs.length ? [] : Array.from({ length: 30 }, () => { const q = {}; naitre(q, 0); q.t0 = -hasard(0, q.duree + 9); return q; });

    /* météo */
    const gouttes = Array.from({ length: 220 }, () => { const [x, y] = pris(S.sols); return { x, y, p: Math.random(), v: hasard(1500, 2300) }; });
    const rideau = Array.from({ length: 260 }, () => ({ x: Math.random(), p: Math.random(), v: hasard(1400, 2400), z: Math.random() }));
    const impacts = Array.from({ length: 140 }, () => { const [x, y] = pris(S.sols); return { x, y, p: Math.random(), d: hasard(.45, .8) }; });
    const ronds = !S.surface ? [] : Array.from({ length: 80 }, () => { const [x, y] = pris(S.surface); return { x, y, p: Math.random(), d: hasard(.9, 1.6) }; });
    const reflets = !S.surface ? [] : Array.from({ length: 34 }, () => { const [x, y] = pris(S.surface); return { x, y, p: hasard(0, 6.3), l: hasard(8, 26) }; });
    const filets = S.murs.map(([x, y0, y1]) => ({ x, y0, y1, p: Math.random(), v: hasard(45, 90) }));
    const grains = S.meteo !== 'sable' ? [] : Array.from({ length: 900 }, () => { const [x, y] = pris(S.sols); return { x, y: y + hasard(-40, 20), v: hasard(160, 420), p: hasard(0, 6.3), r: hasard(1, 2.8) }; });
    const voiles = S.meteo !== 'sable' ? [] : Array.from({ length: 22 }, () => ({ x: Math.random(), y: hasard(sol0 - 60, 1600), v: hasard(60, 150), l: hasard(180, 420), p: hasard(0, 6.3) }));

    let pour = null, teint = {};
    function preparer() { /* refait les images du moment choisi, une seule fois par changement */
      const t0 = performance.now(), m = moment, jour = m.id === 'jour', bas = S.balance ? 900 : S.ciel[S.ciel.length - 1][0];
      if (pour) { voile.width = cf.width; voile.height = cf.height; voile.getContext('2d').drawImage(cf, 0, 0); voile.style.filter = cf.style.filter; voile.classList.remove('part'); voile.style.opacity = 1; void voile.offsetWidth; voile.classList.add('part'); voile.style.opacity = 0; }
      teint = jour ? {} : { decor: M.teinter(img.decor, m, S.fenetres) };
      if (!jour) {
        if (img.pieces) teint.pieces = M.teinter(img.pieces, m);
        if (img.eau) teint.eau = M.teinter(img.eau, m);
        if (img.nuages) teint.nuages = M.teinterNuages(img.nuages, m);
        if (img.ciel) teint.ciel = M.teinterCiel(img.ciel, m, bas);
      }
      pour = m; el.dataset.calcul = Math.round(performance.now() - t0);
    }
    function dessinerFond(c, t, force) {
      const I = k => teint[k] || img[k], nuit = pour.id !== 'jour';
      if (S.balance) { /* les nuages de l'image vont et viennent derrière les toits */
        const dx = 55 * Math.sin(t * .17), k = I('ciel');
        c.drawImage(k, dx, 0, 941, 1672);
        c.save(); c.translate(dx > 0 ? dx : 1882 + dx, 0); c.scale(-1, 1); c.drawImage(k, 0, 0, 941, 1672); c.restore();
        if (nuit) M.astres(c, pour, S, t, 900);
      } else { /* ciel uni et nuages un par un */
        const bas = S.ciel[S.ciel.length - 1][0], g = c.createLinearGradient(0, 0, 0, bas);
        if (nuit) for (const v of [0, .28, .55, .78, 1]) g.addColorStop(v, `rgb(${M.teinteCiel(pour, v)})`);
        else for (const [y, r, v, b] of S.ciel) g.addColorStop(y / bas, `rgb(${r},${v},${b})`);
        c.fillStyle = g; c.fillRect(0, 0, 941, 1672);
        if (nuit) M.astres(c, pour, S, t, bas);
        for (const [ax, ay, w, h, x, y, sens] of S.nuages) {
          const X = sens ? x + sens * 42 * (1 - Math.cos(t * .2 + y)) / 2 : ((x + t * (7 + h / 30) + w) % (941 + w)) - w;
          c.drawImage(I('nuages'), ax, ay, w, h, X, y, w, h);
        }
      }
      c.drawImage(I('decor'), 0, 0, 941, 1672);
      if (S.ombres && (!nuit || pour.id === 'aube')) { /* l'ombre des nuages passe lentement sur les dalles */
        c.save(); c.beginPath(); S.ombres.forEach(([x, y], i) => i ? c.lineTo(x, y) : c.moveTo(x, y)); c.clip();
        for (const [p, y, l] of [[0, 1220, 640], [.55, 1500, 720]]) {
          c.save(); c.translate((t * 26 + p * 1900) % 1900 - 480, y); c.scale(1, .34);
          const g = c.createRadialGradient(0, 0, 0, 0, 0, l); g.addColorStop(0, 'rgba(96,74,120,.17)'); g.addColorStop(.7, 'rgba(96,74,120,.13)'); g.addColorStop(1, 'rgba(96,74,120,0)');
          c.fillStyle = g; c.beginPath(); c.arc(0, 0, l, 0, 6.3); c.fill(); c.restore();
        }
        c.restore();
      }
      if (img.eau) { /* les reflets ondulent */
        const haut = S.eau;
        for (let y = haut; y < 1672; y += 5) {
          const creux = Math.min(1, (y - haut) / 120), dx = (Math.sin(t * 1.7 + y * .085) + .5 * Math.sin(t * 2.6 - y * .031)) * 2.6 * creux * (1 + force);
          c.drawImage(I('eau'), 0, y - haut, 941, Math.min(5, 1672 - y), dx, y, 941, Math.min(5, 1672 - y));
        }
        c.strokeStyle = !nuit ? '#eafffb' : `rgb(${pour.nuage[0]})`; c.lineCap = 'round'; c.lineWidth = 3;
        for (const o of reflets) {
          const a = Math.sin(t * 1.1 + o.p); if (a <= 0) continue;
          c.globalAlpha = .65 * a; c.beginPath(); c.moveTo(o.x - o.l * a / 2 + t % 6, o.y); c.lineTo(o.x + o.l * a / 2 + t % 6, o.y); c.stroke();
        }
        c.globalAlpha = 1;
      }
      if (img.pieces) for (const [ax, ay, w, h, x, y, px, py, amp, vit, ph, bob] of S.pieces) {
        const rafale = .72 + .28 * Math.sin(t * .55 - px * .007) + force * (S.meteo === 'sable' ? 1.1 : .3);
        const angle = amp * (Math.sin(t * vit + ph) + .35 * Math.sin(t * vit * 2.3 + ph * 1.7)) / 1.2 * rafale + (S.meteo === 'sable' ? amp * force : 0);
        c.save(); c.translate(px, py + bob * Math.sin(t * vit * 1.3 + ph)); c.rotate(angle);
        c.drawImage(I('pieces'), ax, ay, w, h, x - px, y - py, w, h);
        c.restore();
      }
      if (nuit) M.lueurs(c, pour, S, t);
    }

    function petale(c, q, t) {
      let age = t - q.t0;
      const reste = surEau ? 9 : 12;
      if (age > q.duree + reste) { naitre(q, t); age = 0; }
      const k = Math.min(1, age / q.duree), apres = Math.max(0, age - q.duree), pose = Math.min(1, apres / 1.1), doux = 1 - Math.pow(1 - pose, 3);
      const sens = q.a < 3.15 ? 1 : -1, tombe = Math.min(age, q.duree);
      const h = k < .7 ? k * 1.1 : .77 + .23 * (1 - Math.pow(1 - (k - .7) / .3, 2));
      let x = q.x0 + (q.x1 - q.x0) * k + Math.sin(tombe * 1.7 + q.a) * 34 * Math.sin(k * Math.PI) + sens * 16 * doux;
      let y = q.y0 + (q.y1 - q.y0) * Math.min(1, h);
      if (surEau) { x += apres * 9; y += apres * 6 + Math.sin(apres * 2.4) * 2.5 * pose; }
      else y -= Math.abs(Math.sin(pose * Math.PI * 2)) * 9 * (1 - pose);
      const taille = q.r * (1 + (Math.min(1.25, prof(q.y1)) - 1) * k);
      const angle = q.a + Math.sin(tombe * 1.4 + q.a), plat = .35 + .35 * Math.abs(Math.sin(tombe * 2.1 + q.a));
      const fini = Math.round(angle / Math.PI) * Math.PI + sens * .25;
      const rot = angle + (fini - angle) * doux + (surEau ? Math.sin(apres * .7) * .5 : 0);
      const alpha = .95 * Math.min(1, age * 3) * Math.min(1, Math.max(0, (q.duree + reste - age) / 2.5));
      if (surEau && apres > 0 && apres < 1.4) { /* l'eau fait deux ronds quand il la touche */
        c.strokeStyle = '#f2fffd'; c.lineWidth = 2;
        for (const d of [0, .35]) { const s = (apres - d) / 1.05; if (s <= 0 || s >= 1) continue; c.globalAlpha = (1 - s) * .8; c.beginPath(); c.ellipse(q.x1 + sens * 8, q.y1, (8 + 34 * s), (3 + 11 * s), 0, 0, 6.3); c.stroke(); }
      }
      if (!surEau && k > .75) { c.globalAlpha = .22 * alpha * (k - .75) / .25; c.fillStyle = '#6a5f8c'; c.beginPath(); c.ellipse(x + 3, q.y1 + 4, taille * .9, taille * .28, 0, 0, 6.3); c.fill(); }
      c.save(); c.translate(x, y); c.rotate(rot); c.globalAlpha = alpha; c.fillStyle = moment.id === 'nuit' ? (q.ton === '#f58aa0' ? '#76588c' : '#8c6a9a') : moment.id === 'crepuscule' ? '#c07a9c' : q.ton;
      c.beginPath(); c.ellipse(0, 0, taille, taille * (plat + (.38 - plat) * doux), 0, 0, 6.3); c.fill(); c.restore();
      c.globalAlpha = 1;
    }

    function pluie(c, t, force) {
      const pente = S.penchant;
      c.lineCap = 'round'; c.strokeStyle = '#e8f2ff';
      for (const g of rideau) { /* le rideau, sur toute la largeur */
        const l = 30 + 55 * g.z, long = 1672 + l, y = (g.p * long + t * g.v * (.6 + .5 * g.z)) % long, x = (((g.x * 1400 + y * pente) % 1400) + 1400) % 1400 - 230;
        c.globalAlpha = (.14 + .24 * g.z) * force; c.lineWidth = .8 + 1.4 * g.z;
        c.beginPath(); c.moveTo(x - l * pente, y - l); c.lineTo(x, y); c.stroke();
      }
      for (const g of gouttes) { /* les gouttes proches s'arrêtent sur le sol qu'elles visent */
        const k = prof(g.y), chute = (g.y + 120) / (g.v * Math.sqrt(k)), splash = .28, cycle = chute + splash, a = (t + g.p * cycle) % cycle;
        if (a < chute) {
          const y = -120 + (g.y + 120) * a / chute, l = 62 * k, x = g.x - (g.y - y) * pente;
          c.strokeStyle = '#e8f2ff'; c.globalAlpha = (.22 + .26 * k) * force; c.lineWidth = .9 + 1.7 * k;
          c.beginPath(); c.moveTo(x - l * pente, y - l); c.lineTo(x, y); c.stroke();
        } else eclat(c, g.x, g.y, (a - chute) / splash, k, force);
      }
      for (const o of impacts) eclat(c, o.x, o.y, ((t + o.p * o.d) % o.d) / o.d, prof(o.y), force * .9);
      c.strokeStyle = '#f2fffd';
      for (const o of ronds) { /* les ronds sur la rivière */
        const s = ((t + o.p * o.d) % o.d) / o.d, k = .5 + (o.y - 900) / 600;
        for (const d of [0, .3]) { if (s <= d) continue; c.globalAlpha = (1 - s) * .75 * force; c.lineWidth = 1.6; c.beginPath(); c.ellipse(o.x, o.y, (s - d) * 36 * k, (s - d) * 11 * k, 0, 0, 6.3); c.stroke(); }
      }
      for (const f of filets) { /* l'eau qui descend sur les murs */
        const long = f.y1 - f.y0, a = (t * f.v + f.p * (long + 120)) % (long + 120), y = f.y0 + Math.min(a, long), fin = a > long ? 1 - (a - long) / 120 : 1, traine = Math.min(55, y - f.y0);
        const deg = c.createLinearGradient(0, y - traine, 0, y); deg.addColorStop(0, 'rgba(120,140,190,0)'); deg.addColorStop(1, 'rgba(120,140,190,.75)');
        c.globalAlpha = force * fin; c.strokeStyle = deg; c.lineWidth = 3.2; c.beginPath(); c.moveTo(f.x, y - traine); c.lineTo(f.x, y); c.stroke();
        c.fillStyle = '#f4f8ff'; c.beginPath(); c.ellipse(f.x, y, 3.2, 4.6, 0, 0, 6.3); c.fill();
      }
      c.globalAlpha = 1;
    }
    function eclat(c, x, y, s, k, force) {
      c.strokeStyle = '#ffffff'; c.fillStyle = '#ffffff'; c.globalAlpha = (1 - s) * .8 * force; c.lineWidth = 1.6 * k;
      c.beginPath(); c.ellipse(x, y, (4 + 18 * s) * k, (1.2 + 4.5 * s) * k, 0, 0, 6.3); c.stroke();
      for (const d of [-1, 0, 1]) { c.beginPath(); c.arc(x + d * s * 15 * k, y - Math.sin(s * 3.14) * (d ? 9 : 16) * k, 1.7 * k, 0, 6.3); c.fill(); }
    }

    function sable(c, t, force) {
      const f = .28 + .72 * force; /* une brise tout le temps, la tempête légère au bouton */
      const teinte = (r, v, b) => (moment.lumiere ? [r, v, b].map((q, i) => q * moment.lumiere[i] | 0) : [r, v, b]).join(',');
      for (const v of voiles) { /* les nappes de poussière au ras du sol */
        const x = ((v.x * 1400 + t * v.v * (.6 + f)) % 1500) - 400, y = v.y + Math.sin(t * .7 + v.p) * 14;
        c.save(); c.translate(x, y); c.scale(1, .2);
        const g = c.createRadialGradient(0, 0, 0, 0, 0, v.l); g.addColorStop(0, `rgba(${teinte(255, 226, 190)},${(moment.lumiere ? .55 : .8) * f})`); g.addColorStop(1, `rgba(${teinte(255, 226, 190)},0)`);
        c.fillStyle = g; c.beginPath(); c.arc(0, 0, v.l, 0, 6.3); c.fill(); c.restore();
      }
      c.lineCap = 'round';
      for (let i = 0; i < grains.length; i++) {
        if (i > grains.length * f) break;
        const g = grains[i], k = prof(g.y), x = ((g.x + t * g.v * k * (1 + force)) % 1100) - 80, y = g.y + Math.sin(x * .018 + g.p) * 12 * k;
        c.strokeStyle = `rgb(${i % 3 ? teinte(255, 227, 189) : teinte(201, 130, 92)})`; c.globalAlpha = .75; c.lineWidth = g.r * k * (1 + .5 * force);
        c.beginPath(); c.moveTo(x, y); c.lineTo(x - (6 + 46 * force) * k, y - 1); c.stroke();
      }
      if (force > .02) { /* la poussière monte du sol, le ciel reste clair */
        const g = c.createLinearGradient(0, sol0 - 500, 0, sol0 + 100); g.addColorStop(0, `rgba(${teinte(226, 165, 115)},0)`); g.addColorStop(1, `rgba(${teinte(226, 165, 115)},${.3 * force})`);
        c.globalAlpha = 1; c.fillStyle = g; c.fillRect(0, sol0 - 500, 941, 1672); }
      c.globalAlpha = 1;
    }

    let force = 0, avant = 0, nb = 0, note = false;
    const image = ms => {
      requestAnimationFrame(image);
      const t = ms / 1000, dt = Math.min(.05, t - avant); avant = t;
      if (!vu || !pret) return;
      if (pour !== moment) {
        const voulu = moment.id; let erreur = '';
        try { preparer(); } catch (e) { erreur = String(e); teint = {}; pour = M.liste[1]; choisir(pour); }
        if (voulu !== 'jour') noter('moment', { scene: id, moment: voulu, ms: +el.dataset.calcul || 0, erreur }); /* vérifie sur le vrai téléphone */
      }
      force += ((meteo ? 1 : 0) - force) * Math.min(1, dt * 1.5);
      const r = plan.getBoundingClientRect(), d = Math.min(devicePixelRatio || 1, 2), W = Math.round(r.width * d), H = Math.round(r.height * d);
      if (cf.width !== W || cf.height !== H) { cf.width = cd.width = W; cf.height = cd.height = H; }
      const a = cf.getContext('2d'), c = cd.getContext('2d');
      a.setTransform(W / 941, 0, 0, H / 1672, 0, 0); dessinerFond(a, t, force);
      cf.style.filter = S.meteo !== 'sable' && force > .02 ? `brightness(${1 - .24 * force}) saturate(${1 - .2 * force}) hue-rotate(${8 * force}deg)` : '';
      c.setTransform(1, 0, 0, 1, 0, 0); c.clearRect(0, 0, W, H); c.setTransform(W / 941, 0, 0, H / 1672, 0, 0);
      for (const q of petales) petale(c, q, t);
      if (S.meteo === 'sable') sable(c, t, force); else if (force > .02) pluie(c, t, force);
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

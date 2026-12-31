  /* ====================== la page ====================== */
  /* les lieux et leurs cinq moments ; chaque lieu s'ouvre sur le moment qu'il a approuvé */
  const LIEUX = [['dunes', LES_DUNES, 'nuit'], ['plage', PLAGE, 'couchant'], ['grandes', GRANDES_DUNES, 'couchant'], ['mer', PLEINE_MER, 'matin'], ['monts', MONTS, 'matin'], ['nuages', NUAGES, 'jour'], ['vallee', VALLEE, 'matin']];
  const HEURES = [['aube', 'Aube'], ['matin', 'Matin'], ['jour', 'Jour'], ['couchant', 'Couchant'], ['nuit', 'Nuit'], ['aurore', 'Aurores']];
  let i = 0, motif = null, t = 0, avant = 0, dernier = 0, faits = {};
  const choisi = LIEUX.map(l => l[2]);
  /* les trois choix en plus : la saison, le temps, les nuages. Un toucher passe au suivant */
  const CHOIX = { saison: [['ete', 'Été'], ['automne', 'Automne'], ['hiver', 'Hiver'], ['printemps', 'Printemps']], temps: [['clair', ''], ['pluie', 'Pluie'], ['arc', 'Arc-en-ciel'], ['brume', 'Brume']], nuees: [[1, ''], [2, 'Nuageux'], [3, 'Très nuageux'], [0, 'Ciel dégagé']] };
  const SIGNE = { ete: '', automne: '^', hiver: '*', printemps: '~' };
  const etat = k => k === 'saison' ? saison : k === 'temps' ? temps : nuees;
  const courant2 = () => { const [c, faire] = LIEUX[i], m = choisi[i] + SIGNE[saison], k = [c, m, temps, nuees].join('/'); if (!faits[k] && Object.keys(faits).length > 8) faits = {}; return faits[k] || (faits[k] = faire(m)); };
  const taille = () => { R = Math.min(2, devicePixelRatio || 1); W = toile.width = Math.round(innerWidth * R); H = toile.height = Math.round(innerHeight * R); u = Math.max(.6, Math.min(W, H * .62) / 390); motif = grain(); faits = {}; };
  const nom = document.getElementById('nom'), aimeB = document.querySelector('[data-a="aime"]'), heures = document.getElementById('heures'), aimes = new Set();
  const cleDe = () => LIEUX[i][0] + '-' + choisi[i];
  const choix = document.getElementById('choix');
  const dis = () => { document.getElementById('bascule').hidden = i >= 6; const s = courant2(), mots = [HEURES.find(h => h[0] === choisi[i])[1]];
    for (const b of choix.querySelectorAll('[data-c]')) { const k = b.dataset.c, l = CHOIX[k].find(v => v[0] === etat(k)); [...b.children].forEach(e => e.toggleAttribute('hidden', e.dataset.e !== String(etat(k)))); b.classList.toggle('on', etat(k) !== CHOIX[k][0][0]); b.disabled = k === 'nuees' && LIEUX[i][0] === 'nuages'; if (l[1] && !b.disabled) mots.push(l[1]); }
    nom.innerHTML = `${i + 1} · ${s.nom}<small>${mots.join(' · ')}</small>`; aimeB.classList.toggle('on', aimes.has(cleDe())); aimeB.setAttribute('aria-pressed', aimes.has(cleDe()));
    [...heures.children].forEach(b => { const on = b.dataset.h === choisi[i]; b.classList.toggle('on', on); b.setAttribute('aria-pressed', on); }); son.regle(); };
  /* le son d'ambiance, fabriqué sur place, coupé tant qu'on ne le demande pas : pluie, vagues ou vent */
  const son = (() => { let ac = null, pl, mer, vent, actif = false;
    const bruit = (brun) => { const n = ac.sampleRate * 3, buf = ac.createBuffer(1, n, ac.sampleRate), d = buf.getChannelData(0); let v = 0; for (let k = 0; k < n; k++) { const w = Math.random() * 2 - 1; v = (v + .02 * w) / 1.02; d[k] = brun ? v * 3.5 : w * .5; } const src = ac.createBufferSource(); src.buffer = buf; src.loop = true; src.start(); return src; };
    const voie = (brun, type, freq, houle = 0, vit = .1) => { const f = ac.createBiquadFilter(); f.type = type; f.frequency.value = freq; const onde = ac.createGain(), vol = ac.createGain(); vol.gain.value = 0; bruit(brun).connect(f); f.connect(onde); onde.connect(vol); vol.connect(ac.destination); if (houle) { const o = ac.createOscillator(), k = ac.createGain(); o.frequency.value = vit; k.gain.value = houle; o.connect(k); k.connect(onde.gain); o.start(); } return vol; };
    const regle = () => { if (!ac) return; const c = LIEUX[i][0], eau = ['plage', 'mer', 'monts', 'vallee'].includes(c) && saison !== 'hiver', p = actif && temps === 'pluie' && saison !== 'hiver';
      pl.gain.setTargetAtTime(p ? .16 : 0, ac.currentTime, .4); mer.gain.setTargetAtTime(actif && eau ? (c === 'monts' || c === 'vallee' ? .08 : .22) : 0, ac.currentTime, .6); vent.gain.setTargetAtTime(actif && !eau ? (saison === 'hiver' ? .2 : .11) : 0, ac.currentTime, .6); };
    return { regle, bascule() { actif = !actif; if (actif && !ac) { ac = new AudioContext(); pl = voie(false, 'bandpass', 2200); mer = voie(true, 'lowpass', 900, .75, .11); vent = voie(true, 'bandpass', 420, .5, .07); } if (actif) ac.resume(); regle(); return actif; } }; })();
  choix.addEventListener('click', e => { const b = e.target.closest('button'); if (!b) return; e.stopPropagation(); if (b.id === 'son') { const on = son.bascule(); b.classList.toggle('on', on); b.setAttribute('aria-pressed', on); return; }
    const k = b.dataset.c, l = CHOIX[k], v = l[(l.findIndex(x => x[0] === etat(k)) + 1) % l.length][0]; if (k === 'saison') saison = v; else if (k === 'temps') temps = v; else nuees = v; dis(); dernier = 0; });
  /* avant / après : la même vue, animée, dans la version d'avant */
  const bascule = document.getElementById('bascule'); let voirAvant = false;
  const compare = () => { [...bascule.children].forEach(b => { const on = (b.dataset.v === '1') === voirAvant; b.classList.toggle('on', on); b.setAttribute('aria-pressed', on); }); };
  bascule.addEventListener('click', e => { const b = e.target.closest('[data-v]'); if (b) { e.stopPropagation(); voirAvant = b.dataset.v === '1'; compare(); dernier = 0; } });
  const va = n => { i = (n + LIEUX.length) % LIEUX.length; try { localStorage.setItem('paysages15', i); } catch { /* rien */ } dis(); dernier = 0; };
  let base = null; (async () => { try { base = await window.claude?.use?.('db') || null; if (!base) return; const r = await base.collection('choix').get(); for (const d of r.docs) { const x = d.data(); if (x.aime) aimes.add(x.style); } dis(); } catch { /* la page marche sans */ } })();
  const actes = { avant: () => va(i - 1), apres: () => va(i + 1), voir: () => document.body.classList.add('seul'),
    aime: () => { const k = cleDe(), on = !aimes.has(k); on ? aimes.add(k) : aimes.delete(k); dis(); base?.doc('choix/' + k).set({ style: k, nom: courant2().nom, aime: on, le: new Date().toISOString() }).catch(() => {}); } };
  document.getElementById('cote').addEventListener('click', e => { const b = e.target.closest('[data-a]'); if (b) { e.stopPropagation(); actes[b.dataset.a](); } });
  heures.addEventListener('click', e => { const b = e.target.closest('[data-h]'); if (b) { e.stopPropagation(); choisi[i] = b.dataset.h; dis(); dernier = 0; } });
  toile.addEventListener('click', () => document.body.classList.toggle('seul'));
  addEventListener('keydown', e => { if (e.target !== document.body) return; if (e.key === 'ArrowUp' || e.key === 'ArrowLeft') va(i - 1); if (e.key === 'ArrowDown' || e.key === 'ArrowRight') va(i + 1); });
  addEventListener('resize', () => { taille(); dis(); dernier = 0; });
  /* le savant et sa voix ; les mots qui s'allument */
  const mots = 'ذَهَبَ الطَّالِبُ فِي الصَّبَاحِ إِلَى الْمَدْرَسَةِ وَمَعَهُ كِتَابٌ'.split(' '), ar = document.getElementById('ar'); ar.innerHTML = mots.map(m => `<span>${m}</span>`).join(' ');
  const v = document.querySelector('#savant canvas'), vg = v.getContext('2d'), haut = new Float32Array(36); let niv = 0;
  const voix = s => { const L = v.clientWidth, D = Math.min(2, devicePixelRatio || 1); if (!L) return; if (v.width !== Math.round(L * D)) v.width = v.height = Math.round(L * D);
    const k = Math.floor(s / .62) % (mots.length + 2), dit = k < mots.length; [...ar.children].forEach((e, n) => e.classList.toggle('lu', n <= k));
    niv += ((dit ? .35 + .65 * Math.sin((s / .62 % 1) * Math.PI) : .04) - niv) * .15; const m = L / 2, r = L * .3; vg.setTransform(D, 0, 0, D, 0, 0); vg.clearRect(0, 0, L, L); vg.lineCap = 'round'; vg.lineWidth = Math.max(2, L * .016);
    for (let n = 0; n < 36; n++) { haut[n] += (niv * (.3 + .7 * Math.abs(Math.sin(n * .9 + s * 3) * Math.sin(n * .37 - s * 1.7))) - haut[n]) * .25; const l = 1 + L * .14 * haut[n];
      for (const c of [1, -1]) { const a = Math.PI / 2 + c * (n + .5) * Math.PI / 36; vg.strokeStyle = `rgba(255,220,150,${.45 + .5 * haut[n]})`; vg.beginPath(); vg.moveTo(m + Math.cos(a) * r, m + Math.sin(a) * r); vg.lineTo(m + Math.cos(a) * (r + l), m + Math.sin(a) * (r + l)); vg.stroke(); } } };
  const tour = ms => { requestAnimationFrame(tour); if (document.hidden || ms - avant < 30) return; const d = Math.min(.1, (ms - avant) / 1000); avant = ms; if (!calme) t += d;
    voix(t); if (calme && dernier) return; dernier = ms; if (voirAvant && window.AVANT && i < 6) { AVANT.peins(i, choisi[i] === 'aube' ? 'matin' : choisi[i], t, W, H, u, saison === 'hiver' ? 'neige' : temps === 'pluie' ? 'pluie' : ''); return; }
    const s = courant2(); if (!s.c) s.fais(); s.peins(t); g.fillStyle = motif; g.fillRect(0, 0, W, H); };
  taille(); try { i = +localStorage.getItem('paysages15') || 0; } catch { /* rien */ } const [h, m] = location.hash.slice(1).split('.'); if (+h) i = +h - 1; if (!LIEUX[i]) i = 0; if (m) { const [mm, sa, te, nu] = m.split('+'); choisi[i] = mm; if (sa) saison = sa; if (te) temps = te; if (nu) nuees = +nu; } va(i); requestAnimationFrame(tour);
})();

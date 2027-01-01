  /* ====================== la page ====================== */
  /* les lieux et leurs cinq moments ; chaque lieu s'ouvre sur le moment qu'il a approuvé */
  const LIEUX = [['dunes', LES_DUNES, 'nuit'], ['plage', PLAGE, 'couchant'], ['grandes', GRANDES_DUNES, 'couchant'], ['mer', PLEINE_MER, 'matin'], ['monts', MONTS, 'matin'], ['nuages', NUAGES, 'jour'], ['vallee', VALLEE, 'matin'], ['volcan', LE_VOLCAN, 'aube'], ['collines', LES_COLLINES, 'couchant'], ['miroir', LE_MIROIR, 'nuit'], ['voiliers', LES_VOILIERS, 'couchant'], ['grandnuages', GRANDS_NUAGES, 'couchant'], ['sousmarin', SOUS_LA_MER, 'jour']];
  const HEURES = [['aube', 'Aube'], ['matin', 'Matin'], ['jour', 'Jour'], ['couchant', 'Couchant'], ['nuit', 'Nuit'], ['aurore', 'Aurores']];
  let i = 0, motif = null, t = 0, avant = 0, dernier = 0, faits = {};
  const choisi = LIEUX.map(l => l[2]);
  /* les trois choix en plus : la saison, le temps, les nuages. Un toucher passe au suivant */
  const CHOIX = { saison: [['ete', 'Été'], ['automne', 'Automne'], ['hiver', 'Hiver'], ['printemps', 'Printemps'], ['auto', 'Comme dehors']], temps: [['clair', ''], ['pluie', 'Pluie'], ['pluiebrume', 'Pluie et brume'], ['brume', 'Brume']], nuees: [[1, ''], [2, 'Nuageux'], [0, 'Ciel dégagé']], lumiere: [[0, ''], [1, 'Lumineux']], ballons: [[0, ''], [1, 'Montgolfières']], filantes: [[0, ''], [1, 'Étoiles filantes']], voie: [[0, ''], [1, 'Voie lactée']], eruption: [[0, ''], [1, 'Éruption']], bateaux: [[0, ''], [1, 'Voiliers']], passe: [[0, ''], [1, 'Le temps passe']] };
  let lumiere = 0, ballons = 0, filant = 0, bateaux = 0, passe = 0;
  /* « le temps passe » : l'aube, le matin, le jour, le couchant, la nuit se suivent ; chaque moment se fond dans le suivant */
  const FIL = ['aube', 'matin', 'jour', 'couchant', 'nuit'], DUREE = 22, FONDU = 6; let depuis = 0, fondu = null;
  /* un mode n'est proposé que là où il va bien avec le paysage */
  const BALLONS_OK = ['plage', 'monts', 'collines', 'miroir', 'voiliers', 'grandnuages'], SOIR = ['aube', 'couchant', 'nuit', 'aurore'];
  const permis = k => k === 'passe' ? true : k === 'ballons' ? BALLONS_OK.includes(LIEUX[i][0]) : k === 'bateaux' ? !!FLOTTES[LIEUX[i][0]] && saison !== 'hiver' : k === 'filantes' ? LIEUX[i][0] !== 'sousmarin' : k === 'voie' ? !['sousmarin', 'miroir'].includes(LIEUX[i][0]) : k === 'eruption' ? LIEUX[i][0] === 'volcan' : k === 'saison' ? LIEUX[i][0] !== 'sousmarin' : k === 'lumiere' || !['nuages', 'sousmarin'].includes(LIEUX[i][0]);
  const SIGNE = { ete: '', automne: '^', hiver: '*', printemps: '~' };
  /* « comme dehors » : la saison suit le mois, l'heure suit l'horloge */
  let choixSaison = 'ete';
  const deSaison = () => ['hiver', 'hiver', 'printemps', 'printemps', 'printemps', 'ete', 'ete', 'ete', 'automne', 'automne', 'automne', 'hiver'][new Date().getMonth()];
  const deHeure = () => { const h = new Date().getHours(); return h < 5 || h >= 20 ? 'nuit' : h < 8 ? 'aube' : h < 12 ? 'matin' : h < 17 ? 'jour' : 'couchant'; };
  const etat = k => k === 'passe' ? passe : k === 'saison' ? choixSaison : k === 'temps' ? temps : k === 'lumiere' ? lumiere : k === 'ballons' ? ballons : k === 'filantes' ? filant : k === 'voie' ? voieOn : k === 'eruption' ? eruption : k === 'bateaux' ? bateaux : nuees;
  const courant2 = () => { const [c, faire] = LIEUX[i], m = choisi[i] + SIGNE[saison], k = [c, m, temps, nuees, voieOn, eruption].join('/'); if (!faits[k] && Object.keys(faits).length > 8) faits = {}; return faits[k] || (faits[k] = faire(m)); };
  const taille = () => { R = Math.min(2, devicePixelRatio || 1); W = toile.width = Math.round(innerWidth * R); H = toile.height = Math.round(innerHeight * R); u = Math.max(.6, Math.min(W, H * .62) / 390); motif = grain(); faits = {}; };
  const nom = document.getElementById('nom'), aimeB = document.querySelector('[data-a="aime"]'), heures = document.getElementById('heures'), aimes = new Set();
  const cleDe = () => LIEUX[i][0] + '-' + choisi[i];
  const choix = document.getElementById('choix');
  const dis = () => { const s = courant2(), mots = [HEURES.find(h => h[0] === choisi[i])[1]];
    for (const b of choix.querySelectorAll('[data-c]')) { const k = b.dataset.c, l = CHOIX[k].find(v => v[0] === etat(k)); [...b.children].forEach(e => e.toggleAttribute('hidden', e.dataset.e !== String(etat(k)))); b.classList.toggle('on', etat(k) !== CHOIX[k][0][0]); b.disabled = !permis(k); b.hidden = b.disabled; if (b.disabled) b.classList.remove('on'); if (l[1] && !b.disabled) mots.push(l[1]); }
    nom.innerHTML = `${i + 1} · ${s.nom}<small>${mots.join(' · ')}</small>`; aimeB.classList.toggle('on', aimes.has(cleDe())); aimeB.setAttribute('aria-pressed', aimes.has(cleDe()));
    [...heures.children].forEach(b => { const on = b.dataset.h === choisi[i]; b.classList.toggle('on', on); b.setAttribute('aria-pressed', on); }); son.regle(); };
  /* le son d'ambiance : de vrais enregistrements (pluie, vagues, vent, ruisseau), chargés seulement si on les demande, coupés par défaut.
     Chaque son est rejoué par morceaux pris au hasard, fondus l'un dans l'autre : la suite n'est jamais deux fois la même */
  const son = (() => { let ac = null, actif = false; const voies = {};
    const voie = nom => { if (voies[nom]) return voies[nom]; const vol = ac.createGain(); vol.gain.value = 0; vol.connect(ac.destination); const o = voies[nom] = { vol, buf: null, fin: 0 };
      const s = document.createElement('script'); s.src = 'sons/' + nom + '.js'; s.onload = () => { const b = atob(window.SONS[nom]), a = new Uint8Array(b.length); for (let k = 0; k < b.length; k++) a[k] = b.charCodeAt(k); delete window.SONS[nom]; ac.decodeAudioData(a.buffer, buf => { o.buf = buf; suite(); }); }; document.head.append(s); return o; };
    const suite = () => { if (!ac || !actif) return; for (const o of Object.values(voies)) { if (!o.buf || o.fin - ac.currentTime > 6) continue; const F = 5, d = Math.min(o.buf.duration - 1, 24 + 22 * Math.random()), t0 = Math.max(ac.currentTime, o.fin - F), src = ac.createBufferSource(), g1 = ac.createGain(); src.buffer = o.buf;
      g1.gain.setValueAtTime(0, t0); g1.gain.linearRampToValueAtTime(1, t0 + F); g1.gain.setValueAtTime(1, t0 + d - F); g1.gain.linearRampToValueAtTime(0, t0 + d); src.connect(g1); g1.connect(o.vol); src.start(t0, Math.random() * (o.buf.duration - d), d); o.fin = t0 + d; } };
    const regle = () => { if (!ac) return; const c = LIEUX[i][0], h = saison === 'hiver', p = temps.startsWith('pluie') && !h && c !== 'nuages' && c !== 'sousmarin', v = { pluie: p ? .9 : 0, mer: 0, vent: 0, ruisseau: 0 };
      if (c === 'sousmarin') v.mer = .45; else if ((c === 'plage' || c === 'mer' || c === 'voiliers' || c === 'grandnuages') && !h) v.mer = 1; else if ((c === 'monts' || c === 'volcan') && !h) v.ruisseau = .35; else v.vent = h ? .9 : .7;
      if (p) for (const k of ['mer', 'vent', 'ruisseau']) v[k] *= .45;
      for (const [nom, a] of Object.entries(v)) { if (actif && a) voie(nom); voies[nom]?.vol.gain.setTargetAtTime(actif ? a : 0, ac.currentTime, .7); } suite(); };
    setInterval(suite, 2000);
    return { regle, bascule() { actif = !actif; if (actif && !ac) ac = new (window.AudioContext || window.webkitAudioContext)(); if (actif) ac.resume(); regle(); return actif; } }; })();
  choix.addEventListener('click', e => { const b = e.target.closest('button'); if (!b) return; e.stopPropagation(); if (b.id === 'son') { const on = son.bascule(); b.classList.toggle('on', on); b.setAttribute('aria-pressed', on); return; }
    const k = b.dataset.c, l = CHOIX[k], v = l[(l.findIndex(x => x[0] === etat(k)) + 1) % l.length][0]; if (k === 'saison') { choixSaison = v; saison = v === 'auto' ? deSaison() : v; if (v === 'auto') choisi.fill(deHeure()); } else if (k === 'temps') temps = v; else if (k === 'lumiere') lumiere = v; else if (k === 'ballons') ballons = v; else if (k === 'filantes') { filant = v; if (v && !SOIR.includes(choisi[i])) choisi[i] = 'nuit'; } else if (k === 'voie') { voieOn = v; if (v && !['nuit', 'aurore'].includes(choisi[i])) choisi[i] = 'nuit'; } else if (k === 'eruption') eruption = v; else if (k === 'bateaux') bateaux = v; else if (k === 'passe') { passe = v; depuis = t - DUREE + 3; fondu = null; } else nuees = v; dis(); dernier = 0; });
  /* avant / après : la même vue, animée, dans la version d'avant */
  const bascule = document.getElementById('bascule'); let voirAvant = false;
  const compare = () => { [...bascule.children].forEach(b => { const on = (b.dataset.v === '1') === voirAvant; b.classList.toggle('on', on); b.setAttribute('aria-pressed', on); }); };
  bascule.addEventListener('click', e => { const b = e.target.closest('[data-v]'); if (b) { e.stopPropagation(); voirAvant = b.dataset.v === '1'; compare(); dernier = 0; } });
  const va = n => { i = (n + LIEUX.length) % LIEUX.length; depuis = t; fondu = null; try { localStorage.setItem('paysages34', i); } catch { /* rien */ } dis(); dernier = 0; };
  let base = null; (async () => { try { base = await window.claude?.use?.('db') || null; if (!base) return; const r = await base.collection('choix').get(); for (const d of r.docs) { const x = d.data(); if (x.aime) aimes.add(x.style); } dis(); } catch { /* la page marche sans */ } })();
  const actes = { avant: () => va(i - 1), apres: () => va(i + 1), voir: () => document.body.classList.add('seul'),
    aime: () => { const k = cleDe(), on = !aimes.has(k); on ? aimes.add(k) : aimes.delete(k); dis(); base?.doc('choix/' + k).set({ style: k, nom: courant2().nom, aime: on, le: new Date().toISOString() }).catch(() => {}); } };
  document.getElementById('cote').addEventListener('click', e => { const b = e.target.closest('[data-a]'); if (b) { e.stopPropagation(); actes[b.dataset.a](); } });
  heures.addEventListener('click', e => { const b = e.target.closest('[data-h]'); if (b) { e.stopPropagation(); choisi[i] = b.dataset.h; depuis = t; fondu = null; dis(); dernier = 0; } });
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
  const tour = ms => { requestAnimationFrame(tour); if (document.hidden || ms - avant < 30) return; const d = Math.min(.1, (ms - avant) / 1000); avant = ms; t += d;
    voix(t); dernier = ms; bascule.style.visibility = i < 7 ? '' : 'hidden'; if (voirAvant && window.AVANT && i < 7) { AVANT.peins(i, choisi[i], t, W, H, u, saison, temps === 'pluiebrume' ? 'pluie' : temps, nuees); return; }
    if (passe && t - depuis > DUREE) { const [e, x] = toileN(); x.drawImage(toile, 0, 0); fondu = { e, t0: t }; depuis = t; choisi[i] = FIL[(FIL.indexOf(choisi[i]) + 1) % FIL.length]; dis(); }
    const s = courant2(); if (!s.c) s.fais(); s.peins(t); const c = LIEUX[i][0]; if (filant && permis('filantes') && SOIR.includes(choisi[i])) filantes(t, c, choisi[i]); if (bateaux && permis('bateaux')) for (let n = FLOTTES[c].length - 1; n >= 0; n--) bateau(t, FLOTTES[c][n], MOMENTS[choisi[i]]); if (ballons && permis('ballons')) montgolfieres(t, choisi[i], c); if (lumiere) lueurs(t, LIEUX[i][0], choisi[i]); g.fillStyle = motif; g.fillRect(0, 0, W, H);
    if (fondu) { const q = (t - fondu.t0) / FONDU; if (q >= 1 || fondu.e.width !== W) fondu = null; else { g.globalAlpha = 1 - q * q * (3 - 2 * q); g.drawImage(fondu.e, 0, 0); g.globalAlpha = 1; } } };
  taille(); try { i = +(localStorage.getItem('paysages34') ?? 6); } catch { /* rien */ } const [h, m] = location.hash.slice(1).split('.'); if (+h) i = +h - 1; if (!LIEUX[i]) i = 0; if (m) { const [mm, sa, te, nu, lu, ba, fi, bo, vl, er] = m.split('+'); if (vl) voieOn = +vl ? 1 : 0; if (er) eruption = +er ? 1 : 0; if (fi) filant = +fi ? 1 : 0; if (bo) bateaux = +bo ? 1 : 0; if (ba) ballons = +ba ? 1 : 0; if (lu) lumiere = +lu ? 1 : 0; choisi[i] = mm; if (sa) { choixSaison = sa; saison = sa === 'auto' ? deSaison() : sa; } if (te && te !== 'arc') temps = te; if (nu) nuees = Math.min(2, +nu); } va(i); requestAnimationFrame(tour);
})();

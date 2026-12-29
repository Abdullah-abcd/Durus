/* Lot A « apprendre » : savant et voix, mots, test d'arabe, étape finie, sentier qui se débloque, question du soir */
(window.LOTS = window.LOTS || []).push(api => {
  const { E, F, A, DEMO, TICK, NOMV, NOMF, ic, esc, nb, img, min, bt, moi, sen, ici, GENS, CARTES, SENTIERS, leconFilm, motChoisi, tete } = api;
  const S = () => api.S, q = s => api.boite?.querySelector(s);
  const complet = s => (S().faits[s.id] || 0) >= s.pas.length;
  const eclats = n => `<span class="eclats" aria-hidden="true">${Array.from({ length: n }, (_, i) => `<i style="--a:${Math.round(i * 360 / n + (i % 3) * 7)}deg;--r:${96 + (i * 37) % 52}px;--t:${(i % 5) * .05}s"></i>`).join('')}</span>`;
  const cadenas = (c = '') => `<svg class="ic cad ${c}" viewBox="0 0 24 24" aria-hidden="true"><path class="anse" d="M8 11V8a4 4 0 0 1 8 0v3"/><rect x="5.5" y="11" width="13" height="9.5" rx="2.6"/></svg>`;

  /* ---------- 1. le savant dans un rond net, sa voix tout autour ---------- */
  const N = 60, barres = new Float32Array(N); let derniereImage = 0;
  const calme = matchMedia('(prefers-reduced-motion:reduce)').matches;
  /* une parole simulée : des syllabes, des respirations. Une vraie version lit le volume réel du son */
  const parole = t => { const souffle = Math.max(0, Math.min(1, 1.5 * Math.sin(t * .95) + 1.15)); return souffle * (.42 + .3 * Math.sin(t * 9.1) + .28 * Math.sin(t * 14.7 + 1.3 * Math.sin(t * 2.1))); };
  function voix(ms) {
    requestAnimationFrame(voix);
    if (ms - derniereImage < 30 || document.hidden) return; derniereImage = ms;
    const c = q('canvas.vr'); if (!c || !c.clientWidth) return;
    const L = c.clientWidth, D = 2, va = S().l?.joue && !calme, t = ms / 1000, e = va ? Math.max(.08, parole(t)) : 0;
    if (c.width !== L * D) c.width = c.height = L * D;
    const g = c.getContext('2d'), m = L / 2, r = m * .6, h = m - r - 3;
    g.setTransform(D, 0, 0, D, 0, 0); g.clearRect(0, 0, L, L); g.lineCap = 'round'; g.lineWidth = Math.max(2, L / 62);
    for (let i = 0; i < N; i++) {
      const k = Math.abs(i - N / 2) / (N / 2), v = va ? e * (.35 + .65 * Math.abs(Math.sin(k * 11 + t * 3.1) * Math.cos(k * 5 - t * 1.7))) : calme ? .2 + .3 * Math.abs(Math.sin(k * 11)) : .05;
      barres[i] += (v - barres[i]) * (v > barres[i] ? .55 : .2);
      const a = i / N * Math.PI * 2 - Math.PI / 2, x = Math.cos(a), y = Math.sin(a), l = 2 + barres[i] * h;
      g.strokeStyle = `rgba(243,200,120,${(.4 + .6 * Math.min(1, barres[i] * 1.6)).toFixed(2)})`; g.beginPath(); g.moveTo(m + x * r, m + y * r); g.lineTo(m + x * (r + l), m + y * (r + l)); g.stroke();
    }
    c.parentNode.style.setProperty('--v', barres[N >> 2].toFixed(2));
  }
  requestAnimationFrame(voix);
  const rondVoix = portrait => `<div class="vsav rondv">${`<canvas class="vr grandes ${S().l.joue ? 'va' : ''}" aria-hidden="true"></canvas>`}${portrait ? `<i class="portr" ${img('fawzan')}></i>` : `<i class="sansp">${ic('Sound')}</i>`}</div>`;

  /* ---------- 2. les mots : rien à faire par défaut, on touche ce qu'on ne connaît pas ---------- */
  /* chaque phrase d'exemple : [mot, sens, mot dans la phrase française, difficulté de 1 à 6 (0 : petit mot, jamais proposé)] */
  const PHR = [[['نَكْتُبُ', 'nous écrivons', 'Nous écrivons', 1], ['الدَّرْسَ', 'la leçon', 'la leçon', 1], ['فِي', 'dans', 'dans', 0], ['الدَّفْتَرِ', 'le cahier', 'le cahier', 2]],
    [['اَلْيَوْمَ', 'aujourd’hui', 'Aujourd’hui', 1], ['نَقْرَأُ', 'nous lisons', 'nous lisons', 1], ['بَابًا', 'un chapitre', 'chapitre', 3], ['جَدِيدًا', 'nouveau', 'nouveau', 2]]];
  const FR = CARTES.filter(c => c.t === 'mot').map(c => c.d.replace(/<[^>]+>/g, ''));
  const carteSue = w => CARTES.some((c, k) => c.ar === w && S().sus.has(k)), su = m => !m[3] || S().connus.has(m[0]) || carteSue(m[0]);
  const DUCOURS = PHR.flat().filter(m => m[3]), nSus = () => DUCOURS.filter(su).length;
  const cleCours = l => l.s ? l.s + ':' + l.i : l.t0;
  const phraseIci = () => Math.floor(S().l.t / 6) % PHR.length;
  const focus = i => { const f = S().foc?.[i]; return f && !su(f) ? f : motChoisi(i); };
  const pris = () => (S().pris ||= new Set());
  function texte() {
    const i = S().stA = phraseIci(), P = PHR[i], m = focus(i), tout = P.every(su), cours = nSus() === DUCOURS.length;
    const fr = m ? esc(FR[i]).replace(esc(m[2]), '<span class="neuf">$&</span>') : esc(FR[i]);
    return `<small class="exlab">Exemple</small><p class="ar motsj ${tout ? 'brille1' : ''}" lang="ar">${P.map((x, k) => `<button data-a="inconnu:${i}:${k}" class="${m && x[0] === m[0] ? 'foc' : pris().has(x[0]) ? 'pris' : ''}" style="--k:${k}" aria-pressed="${!su(x) && (pris().has(x[0]) || m?.[0] === x[0])}">${x[0]}</button>`).join(' ')}</p><p class="stf">${fr}</p>
      ${m ? `<div class="motd"><b class="ar" lang="ar">${m[0]}</b><span>${m[1]}</span><button data-a="connu:${i}" aria-label="Je connais déjà ce mot">${ic('Check')}Je sais</button></div><p class="aidm">${pris().size ? `${ic('Words')}${pris().size > 1 ? pris().size + ' mots gardés' : 'Mot gardé'} pour tes cartes` : `${ic('Main')}Un autre mot inconnu ? Touche-le.`}</p>`
        : `<p class="toutsu ${cours ? 'grand1' : ''}">${ic(cours ? 'Star' : 'Check')}Tu connais ${cours ? 'tous les mots' : 'toute la phrase'}</p><span class="pmots" role="img" aria-label="${nSus()} mots connus sur ${DUCOURS.length} dans ce cours">${DUCOURS.map((_, k) => `<i class="${k < nSus() ? 'on' : ''}"></i>`).join('')}</span>`}`;
  }
  const refait = anim => { const e = q('#sta'); if (!e) return; e.innerHTML = texte(); if (anim) { e.classList.remove('entre2'); void e.offsetWidth; e.classList.add('entre2'); } };
  const joie = (sel, n) => { const e = q(sel); if (e) e.insertAdjacentHTML('beforeend', eclats(n)); };
  A.inconnu = (i, k) => { const m = PHR[i][k], s = S(); if (!m[3]) return api.dire('« ' + m[1] + ' »'); s.connus.delete(m[0]); if (carteSue(m[0])) s.sus.delete(CARTES.findIndex(c => c.ar === m[0])); pris().add(m[0]); (s.foc ||= {})[i] = m; refait(); q('#sta .motd')?.classList.add('saute1'); };
  A.connu = i => {
    const s = S(), m = focus(+i); if (!m) return; s.connus.add(m[0]); pris().delete(m[0]); if (s.foc) delete s.foc[i];
    refait(); if (!PHR[i].every(su)) return q('#sta .motd')?.classList.add('saute1');
    const tout = nSus() === DUCOURS.length; if (tout) (s.coursSus ||= new Set()).add(cleCours(s.l)); joie('#sta .toutsu', tout ? 20 : 10);
  };
  const lecteurAvant = E.lecteur;
  E.lecteur = v => {
    const r = lecteurAvant(v); let c = r.corps;
    c = c.replace(/<div class="vsav[^]*?<\/i><\/span><\/div>/, x => rondVoix(x.includes('portr')));
    const a = c.indexOf('<div class="st" id="st">'), b = c.search(/<\/div>\s*<div class="vbas">/);
    if (a > 0 && b > a) c = c.slice(0, a) + `<div class="st" id="sta">${texte()}</div>` + c.slice(b);
    r.corps = c; return r;
  };
  TICK.push((dt, n) => { if (n === 'lecteur' && S().l && q('#sta') && phraseIci() !== S().stA) refait(true); });

  /* ---------- 3. le test d'arabe : quelques phrases, on touche ce qu'on ne connaît pas ---------- */
  /* phrases d'exemple, de la plus facile (1) à la plus rare (6). Le vrai test prendra ses mots dans une liste de fréquence */
  const T = [
    [['هٰذَا', 'ceci est'], ['بَيْتٌ', 'une maison'], ['كَبِيرٌ', 'grande']],
    [['ذَهَبَ', 'il est allé'], ['الْوَلَدُ', 'le garçon'], ['إِلَى', 'à', 0], ['الْمَدْرَسَةِ', 'l’école'], ['صَبَاحًا', 'le matin']],
    [['قَرَأَ', 'il a lu'], ['الطَّالِبُ', 'l’élève'], ['كِتَابًا', 'un livre'], ['فِي', 'dans', 0], ['الْمَكْتَبَةِ', 'la bibliothèque']],
    [['يَحْتَاجُ', 'il a besoin'], ['الْمُسَافِرُ', 'le voyageur'], ['إِلَى', 'de', 0], ['خَرِيطَةٍ', 'une carte'], ['وَاضِحَةٍ', 'claire']],
    [['أَدْرَكَ', 'il a compris'], ['التَّاجِرُ', 'le commerçant'], ['قِيمَةَ', 'la valeur'], ['الْوَقْتِ', 'le temps'], ['بَعْدَ', 'après', 0], ['خَسَارَتِهِ', 'sa perte']],
    [['أَسْهَبَ', 'il s’est étendu'], ['الْكَاتِبُ', 'l’écrivain'], ['فِي', 'dans', 0], ['وَصْفِ', 'la description'], ['الْقَرْيَةِ', 'le village'], ['الْمَهْجُورَةِ', 'abandonné']]];
  const TI = [['يَتَعَلَّمُ', 'il apprend', 0], ['الطَّالِبُ', 'l’élève', 0], ['أَحْكَامَ', 'les règles'], ['الْوُضُوءِ', 'les ablutions'], ['وَالصَّلَاةِ', 'et la prière'], ['وَالصِّيَامِ', 'et le jeûne']];
  const MOTSNIV = [0, 100, 300, 700, 1500, 3000, 5000], compte = m => m[2] !== 0;
  const phraseT = t => t.isl ? TI : T[t.b - 1];
  A.testarabe = () => { const s = S(); if (s.l) api.pauseFilm(); s.ta = { b: 3, bas: 0, haut: 7, vues: [], sans: new Set(), isl: false, nIsl: 0, su: [], q: null, fin: false, n: 0 }; api.aller({ n: 'testarabe', k: 0 }); };
  const suitT = () => { S().ta.sans = new Set(); api.vue().k++; api.dessine(false); };
  A.ta = (x, k) => {
    const s = S(), t = s.ta;
    if (x === 'mot') { t.sans.has(+k) ? t.sans.delete(+k) : t.sans.add(+k); return api.dessine(); }
    if (x === 'rien') { phraseT(t).forEach((m, i) => compte(m) && t.sans.add(i)); return A.ta('suite'); }
    if (x === 'suite') {
      const P = phraseT(t), C = P.map((m, i) => [m, i]).filter(y => compte(y[0])), ok = C.filter(y => !t.sans.has(y[1])).map(y => y[0]), part = ok.length / C.length; t.n++;
      if (t.isl) { t.nIsl = ok.length; t.isl = false; t.pIsl = 1; const d = t.su.filter(m => m.b >= Math.max(...t.su.map(z => z.b))); if (!d.length) return finT();
        const m = d[d.length - 1], P2 = T.flat().filter(z => compte(z) && z[1] !== m.m[1]), g = [P2[(m.b * 5) % P2.length], P2[(m.b * 5 + 8) % P2.length]].map(z => z[1]); g.splice(m.b % 3, 0, m.m[1]); if (S().lang === 'ar') return finT(); t.q = { m, g }; return suitT(); }
      t.vues.push([t.b, part]); ok.forEach(m => t.su.push({ m, b: t.b })); (s.taSans ||= new Set()); P.forEach((m, i) => t.sans.has(i) && s.taSans.add(m[0]));
      if (part >= .75) t.bas = Math.max(t.bas, t.b); else if (part <= .4) { t.haut = part ? t.b : Math.min(t.b, 2); t.bas = Math.min(t.bas, t.haut - 1); } else { t.bas = Math.max(t.bas, t.b - 1 + part); t.haut = t.b; }
      const pas = t.haut - t.bas; if (pas > 1 && t.vues.length < 3) t.b = Math.round((Math.floor(t.bas) + t.haut) / 2) || 1; else if (t.vues.length < 2) t.b = Math.max(1, Math.min(6, part >= .5 ? t.b + 1 : t.b - 1)); else t.isl = true;
      return suitT();
    }
    if (x === 'dit') { if (t.q.g[k] !== t.q.m.m[1]) { t.bas = Math.max(0, t.bas - 1); t.su = t.su.filter(z => z !== t.q.m); } return finT(); }
    if (x === 'fini' || x === 'passe') {
      if (x === 'fini') { s.arabe = { niv: t.bas, isl: t.nIsl }; DUCOURS.forEach(m => m[3] <= t.bas && s.connus.add(m[0])); }
      const f = s.retourTest; s.retourTest = null; if (typeof f === 'function') return f(s.arabe); return A.retour();
    }
  };
  const finT = () => { S().ta.fin = true; S().ta.q = null; suitT(); };
  const environ = n => { const a = Math.floor(n), v = MOTSNIV[a] + (n - a) * ((MOTSNIV[a + 1] || MOTSNIV[a]) - MOTSNIV[a]); return Math.round(v / 50) * 50; };
  E.testarabe = () => {
    const t = S().ta || (S().ta = { b: 3, bas: 0, haut: 7, vues: [], sans: new Set(), isl: false, nIsl: 0, su: [], q: null, fin: false, n: 0 }), et = t.fin ? 4 : t.q ? 3 : t.isl ? 2 : Math.min(1, t.vues.length);
    const haut = `<header class="tete">${bt('ta:passe', 'Close', 'Passer le test')}<span class="barres">${[0, 1, 2, 3].map(i => `<i class="${i <= et ? 'on' : ''}"></i>`).join('')}</span><span class="icone"></span></header>`;
    if (t.fin) { const n = environ(t.bas), nI = TI.filter(compte).length; return { scene: 'village', type: 'plein', cl: 'testa', seul: 1, corps: `<div class="bravo taf"><h1>${n ? 'On connaît ton arabe' : 'On part du début'}</h1><div class="tar"><span><i>${ic('Chat')}</i><b>${n ? '≈ ' + n.toLocaleString('fr-FR') : 'Débutant'}</b><small>${n ? 'mots de tous les jours' : 'mots de tous les jours'}</small></span><span class="v"><i>${ic('OpenBook')}</i><b>${t.nIsl} sur ${nI}</b><small>mots des cours</small></span></div><ul class="points"><li>${ic('Next')}Durus saute les mots que tu connais.</li><li>${ic('Undo')}Une erreur ? Touche le mot, il revient.</li></ul><small class="exlab">Estimation, chiffres d’exemple</small></div>`, pied: `<button class="plein" data-a="ta:fini">${ic('Check')}C’est parti</button>` }; }
    if (t.q) return { scene: 'livres', type: 'plein', cl: 'testa', seul: 1, corps: `${haut}<div class="tap"><h1>Et ce mot, ici ?</h1><div class="st tas"><small class="exlab">Exemple</small><p class="ar motsj" lang="ar">${T[t.q.m.b - 1].map(m => `<span class="${m === t.q.m.m ? 'foc' : ''}">${m[0]}</span>`).join(' ')}</p></div><div class="tac">${t.q.g.map((g, i) => `<button class="pale" data-a="ta:dit:${i}">${g}</button>`).join('')}</div></div>`, pied: `<button class="discret" data-a="ta:dit:9">Je ne sais plus</button>` };
    const P = phraseT(t), n = t.sans.size;
    return { scene: t.isl ? 'livres' : 'dunes-nuit', type: 'plein', cl: 'testa', seul: 1, corps: `${haut}<div class="tap"><span class="sorte1">${ic(t.isl ? 'OpenBook' : 'Chat')}${t.isl ? 'Mots des cours' : 'Mots de tous les jours'}</span><h1>Touche les mots que tu ne <span class="nc">connais pas</span></h1><div class="st tas"><small class="exlab">Exemple</small><p class="ar motsj" lang="ar">${P.map((m, i) => `<button data-a="ta:mot:${i}" class="${t.sans.has(i) ? 'pris' : ''}" aria-pressed="${t.sans.has(i)}">${m[0]}<small lang="fr">${t.sans.has(i) ? m[1] : ''}</small></button>`).join(' ')}</p></div></div>`,
      pied: `<button class="plein" data-a="ta:suite">${ic(n ? 'Right' : 'Check')}${n ? 'Suite' : 'Je connais tout'}</button><button class="discret" data-a="ta:rien">Je ne comprends rien</button>` };
  };
  NOMV.testarabe = 'Test d’arabe';
  const profilAvant = F.profil;
  F.profil = a => profilAvant(a).replace('<button class="ligne" data-a="feuille:phrases">', x => `<button class="ligne" data-a="testarabe">${ic('Text')}<span><b>Mon niveau d’arabe</b><small>${S().arabe ? 'Refaire le test' : 'Un test de 20 secondes'}</small></span></button>` + x);

  /* ---------- 4. finir débloque la suite ---------- */
  /* l'ordre est un exemple : les ablutions puis la prière (son idée), les fondements puis les 40 hadiths */
  const SUITE = { wudu: 'priere', fond: 'nawawi-1' };
  const avantQui = id => Object.keys(SUITE).find(k => SUITE[k] === id);
  const clos = s => { const a = avantQui(s.id); return a && !complet(sen(a)) && !(S().faits[s.id] > 0) && !S().ouverts?.has(s.id) && S().mon !== s.id; };
  const apres = s => s.livre ? sen(`${s.livre}-${s.chap + 1}`) : SUITE[s.id] && sen(SUITE[s.id]);
  const nomDe = s => s.livre && s.chap > 1 ? 'Chapitre ' + s.chap : s.nom;
  const vueDe = s => s.pas[0][3];
  const monAvant = A.mon; A.mon = id => { (S().ouverts ||= new Set()).add(id); monAvant(id); };
  /* « Reprendre » après un sentier fini : la suite débloquée, jamais un sentier encore fermé */
  const avance = () => { const s = sen(S().mon); if (!complet(s)) return; const x = apres(s), o = x && !complet(x) ? x : SENTIERS.find(y => !complet(y) && !clos(y) && (!y.livre || y.chap === 1 || complet(sen(`${y.livre}-${y.chap - 1}`)))); if (o) S().mon = o.id; };
  for (const k of ['reprendre', 'casque']) { const f = A[k]; A[k] = (...a) => { avance(); f(...a); }; }
  const sentiersAvant = F.sentiers;
  F.sentiers = a => sentiersAvant(a).split('<button').map(x => { const id = x.match(/data-a="mon:([^"]+)"/)?.[1], s = id && sen(id); return s && clos(s) ? x.replace(`mon:${id}`, `feuille:verrou:${id}`).replace(/class="([^"]*)">/, 'class="$1 closA">').replace(/<b>\d+<\/b>/, `<b>${cadenas()}</b>`).replace(/<small>.*?<\/small>/, `<small>Après « ${esc(sen(avantQui(id)).nom)} »</small>`) : x; }).join('<button');
  F.verrou = id => { const s = sen(id), a = sen(avantQui(id)), f = S().faits[a.id] || 0; return `<div class="porte petite"><i ${img(vueDe(s))}></i><em>${cadenas()}</em></div><h2 class="cen">${esc(s.nom)}</h2><p class="cen">Finis « ${esc(a.nom)} » pour <span class="nc">l’ouvrir.</span></p><span class="pmots gr" role="img" aria-label="${f} étapes sur ${a.pas.length}">${a.pas.map((_, k) => `<i class="${k < f ? 'on' : ''}"></i>`).join('')}</span><button class="plein" data-a="lecon:${a.id}:${ici(a)}">${ic('PlayFilled')}<span>${esc(a.nom)} <span class="nc">· étape ${ici(a) + 1}</span></span></button><button class="discret" data-a="mon:${id}">Ouvrir quand même</button>`; };
  NOMF.verrou = 'Sentier fermé';

  /* la lune : toujours en haut, elle se remplit à chaque étape */
  const lune = f => { const v = Math.max(.1, Math.min(1, f)), r = 20, x = Math.abs(1 - 2 * v) * r; return `<svg class="lune" viewBox="0 0 48 48" aria-hidden="true"><circle cx="24" cy="24" r="20" class="nuitl"/><path d="M24 4A20 20 0 0 1 24 44A${x.toFixed(1)} 20 0 0 ${v > .5 ? 1 : 0} 24 4Z"/></svg>`; };
  const sentierAvant = E.sentier;
  E.sentier = v => {
    const r = sentierAvant(v), s = sen(S().mon), f = S().faits[s.id] || 0, x = apres(s), fini = complet(s);
    r.corps = r.corps.replace(/<span>(\d+ sur \d+)<\/span><\/div>/, (_, t) => `<button class="blune" data-a="lune" aria-label="Voir la fin du sentier, ${t}">${lune(f / s.pas.length)}<span>${t}</span></button></div>`);
    if (x) r.corps = r.corps.replace(/<div class="sommet">[^]*?<\/div>/, m => `<div class="sommet"><div class="porte petite ${fini ? 'libre1' : ''}"><i ${img(vueDe(x))}></i><em>${fini ? ic('Check') : cadenas()}</em></div><small>${fini ? 'C’est ouvert' : 'Au bout, tu ouvres'}</small><b>${esc(nomDe(x))}</b>${m.match(/<span class="tranches"[^]*<\/span>/)?.[0] || ''}</div>`);
    if (fini && x) r.pied = `<button class="plein" data-a="mon:${x.id}">${ic('Right')}${esc(nomDe(x))}</button>`;
    if (['monts', 'route'].includes(r.scene)) r.cl += ' sansl';
    if (S().coursSus?.size) s.pas.forEach((p, j) => { if (S().coursSus.has(s.id + ':' + j)) r.corps = r.corps.replace(new RegExp(`(data-a="lecon:${s.id}:${j}"[^]*?<small>\\d[^<]*</small>)`), `$1<span class="dit2 tsu">${ic('Star')}Tous les mots</span>`); });
    return r;
  };
  A.lune = () => { const z = q('.zone'), e = q('#ici'), haut = z.scrollTop < 60; z.scrollTo({ top: haut && e ? e.offsetTop + (e.offsetParent === z ? 0 : e.offsetParent.offsetTop) - z.clientHeight * .56 : 0, behavior: 'smooth' }); };

  /* ---------- 5. l'étape finie : une image nette et vivante, et la suite qui s'ouvre ---------- */
  const anneauPas = (f, n) => { const c = 100 / n; return `<svg class="seg1" viewBox="0 0 100 100" aria-hidden="true">${Array.from({ length: n }, (_, i) => `<circle cx="50" cy="50" r="47" pathLength="100" stroke-dasharray="${n < 2 ? '100 0' : (c - 2.6).toFixed(2) + ' ' + (102.6 - c).toFixed(2)}" stroke-dashoffset="${(-i * c - 1.3).toFixed(2)}" class="${i < f - 1 ? 'on' : i === f - 1 ? 'on neuf1' : ''}"/>`).join('')}</svg>`; };
  const finiAvant = E.fini;
  E.fini = v => {
    const s = v.s && sen(v.s); if (!s) return finiAvant(v);
    const p = s.pas[v.i], fini = complet(s), x = fini && apres(s), j = ici(s), nx = s.pas[j], cle = v.s + ':' + v.i, n = CARTES.length - S().sus.size, vus = Math.max(v.i + 1, S().faits[s.id] || 0);
    const gestes = `<div class="gestes fins"><button data-a="parler:raconte" class="${S().recits[cle] ? 'fait' : ''}"><i>${ic(S().recits[cle] ? 'Check' : 'Mic')}</i>${S().recits[cle] ? 'Raconté' : 'Raconte'}</button><button data-a="parler:pratique" class="${S().pratique ? 'fait' : ''}"><i>${ic(S().pratique ? 'Check' : 'Leaf')}</i>Je l’applique</button></div>`;
    const cartes = `${ic('Words')}${n > 1 ? 'Tes ' + n + ' cartes' : 'Ta dernière carte'}`, tousM = S().coursSus?.has(cle) ? `<p class="toutsu">${ic('Star')}Tu connais tous ses mots</p>` : '';
    if (x) return { scene: 'dunes-nuit', type: 'plein', cl: 'finA', seul: 1, corps: `<div class="bravo"><small class="finip">${ic('Check')}${s.livre ? 'Chapitre ' + s.chap + ' fini' : '« ' + esc(s.nom) + ' », fini'}</small><div class="porte ouvre"><i ${img(vueDe(x))}></i>${anneauPas(1, 1)}<em>${cadenas('va')}</em>${eclats(18)}</div><small class="deb">Tu débloques</small><h1>${esc(nomDe(x))}</h1>${tousM}${gestes}</div>`,
      pied: `<button class="plein" data-a="mon:${x.id}">${ic('Right')}Découvrir</button><div class="deux">${n ? `<button class="pale" data-a="cartes">${cartes}</button>` : ''}<button class="pale" data-a="voirsentier">${ic('Montee')}Sentier</button></div>` };
    return { scene: nx[3], type: 'plein', cl: 'finA', seul: 1, corps: `<div class="bravo"><div class="porte vive"><i ${img(p[3])}></i><u></u>${anneauPas(vus, s.pas.length)}<em>${ic('Check')}</em>${eclats(14)}</div><h1>${fini ? '« ' + esc(s.nom) + ' », fini' : 'Étape ' + (v.i + 1) + ' finie'}</h1>${tousM}
      ${fini ? '' : `<button class="nextA" data-a="lecon:${s.id}:${j}"><i ${img(nx[3])}><em>${cadenas('va')}</em></i><span><small>Débloquée · ${min(nx[2])}</small><b>${nb(nx[0])}</b></span>${ic('PlayFilled')}</button><p class="libre2">Continue tant que tu veux.</p>`}${gestes}</div>`,
      pied: `${n ? `<button class="plein" data-a="cartes">${cartes}</button>` : fini ? `<button class="plein" data-a="feuille:sentiers">${ic('Path')}Choisir la suite</button>` : `<button class="plein" data-a="lecon:${s.id}:${j}">${ic('PlayFilled')}Étape suivante</button>`}<div class="deux"><button class="pale" data-a="voirsentier">${ic('Montee')}Sentier</button><button class="pale" data-a="onglet:jour">Terminer</button></div>` };
  };

  /* ---------- 6. la question du soir : sobre, au choix, et la carte revient à qui veut ---------- */
  const SOIRC = [2, 4];
  E.soir = () => {
    const o = S().soir, c = CARTES[SOIRC[o.n % SOIRC.length]], d = S().dabord || 'jeune';
    return { scene: 'the', type: 'plein', cl: 'soirq soirn', seul: 1, corps: `<header class="tete">${bt('retour', 'Close', 'Fermer')}<span class="titrec"><b>Question du soir</b></span>${bt('dire:La question, lue à voix haute. Maquette, sans son', 'Sound', 'Lire la question à voix haute')}</header>
      <div class="soirc"><h1>${c.q}</h1>${o.vu ? `<div class="soirr"><p>${c.r}</p><div class="ar" lang="ar">${c.a}</div><small>${c.s}</small></div><b>Qui veut la revoir ?</b><div class="qui multi">${['moi', 'mere', 'pere', 'frere'].map(k => `<button data-a="soir:qui:${k}" class="${o.qui.has(k) ? 'on' : ''}" aria-pressed="${o.qui.has(k)}">${moi(k, 'gd')}<b>${GENS[k][0]}</b></button>`).join('')}</div>`
        : `<div class="quid"><small>Qui répond en premier ?</small><div class="deux" role="group" aria-label="Qui répond en premier">${[['jeune', 'Le plus jeune', 'Leaf'], ['age', 'Le plus âgé', 'Star']].map(x => `<button class="${d === x[0] ? 'on' : ''}" data-a="dabord:${x[0]}" aria-pressed="${d === x[0]}">${ic(x[2])}${x[1]}</button>`).join('')}</div></div><p class="hvoix">À voix haute, ou dans sa tête.</p>`}</div>`,
      pied: o.vu ? `<button class="plein" data-a="soir:fin">${ic(o.qui.size ? 'Words' : 'Check')}${o.qui.size ? 'Remettre dans ' + (o.qui.has('moi') ? o.qui.size > 1 ? 'nos' : 'mes' : o.qui.size > 1 ? 'leurs' : 'ses') + ' cartes' : 'Tout le monde la sait'}</button>` : `<button class="plein" data-a="soir:voir">${ic('Eye')}Voir la réponse</button>` };
  };
  A.dabord = x => { S().dabord = x; api.dessine(); };
  const soirAvant = A.soir;
  A.soir = (x, k) => {
    if (x !== 'fin') return soirAvant(x, k);
    const s = S(), o = s.soir, c = SOIRC[o.n % SOIRC.length], l = [...o.qui]; s.revient = l.length ? { c, l } : null;
    l.forEach(g => { if (g === 'moi') s.sus.delete(c); else s.msgs[g].push({ de: 'moi', carte: c }); });
    soirAvant(x, k); if (l.length) { q('.dit').hidden = true; q('.revient')?.scrollIntoView({ block: 'center' }); }
  };
  const familleAvant = E.famille;
  E.famille = v => { const r = familleAvant(v), x = S().revient; if (x) r.corps = r.corps.replace(/(<button class="cbar soirb"[^]*?<\/button>)/, `$1<div class="revient"><i ${img('monts')}>${ic('Undo')}</i><span><b>Elle revient demain</b><small>Chez ${x.l.map(k => k === 'moi' ? 'toi' : GENS[k][0]).join(', ').replace(/, ([^,]+)$/, ' et $1')}</small></span><span class="tetes">${x.l.map(k => moi(k, 'mini1')).join('')}</span></div>`); return r; };

  /* ---------- démonstrations ---------- */
  const enCours = (t = 262) => { const s = S(); s.l = { joue: true, ...leconFilm('fond', 2), t }; s.son = 'film'; s.pile.push({ n: 'lecteur' }); };
  DEMO.savantrond = ['', () => enCours(120)];
  DEMO.motsjeu = ['.motsj', () => enCours(262)];
  DEMO.motstous = ['', () => { const s = S(); DUCOURS.forEach(m => m[0] !== PHR[1][2][0] && s.connus.add(m[0])); enCours(258); s.l.joue = false; }];
  DEMO.testar = ['', () => A.testarabe()];
  DEMO.etapefinie = ['', () => { const s = S(); s.faits.fond = 3; s.leconJour = true; s.pile.push({ n: 'fini', s: 'fond', i: 2 }); }];
  DEMO.debloque = ['', () => { const s = S(); s.mon = 'wudu'; s.faits.wudu = 3; s.leconJour = true; s.pile.push({ n: 'fini', s: 'wudu', i: 2 }); }];
  DEMO.lune = ['', () => { S().pile = [{ n: 'sentier' }]; }];
  DEMO.soirsobre = ['', () => { S().pile = [{ n: 'famille' }, { n: 'soir' }]; }];
});
(window.NEUFS_LOTS = window.NEUFS_LOTS || []).push(
  { k: 'testar', nom: 'Ton niveau en 20 secondes', i: 'Text', im: 'dunes-nuit', d: 'Touche les mots que tu ne connais pas, puis « Suite ».' },
  { k: 'motsjeu', nom: 'Les mots, sans effort', i: 'Words', im: 'plume', d: 'Le mot nouveau est pris tout seul. Touche un autre mot inconnu.' },
  { k: 'motstous', nom: 'Tu connais tout le cours', i: 'Star', im: 'lac-rose', d: 'Il reste un mot. Touche « Je sais ».' },
  { k: 'savantrond', nom: 'Le savant et sa voix', i: 'Sound', im: 'monts', d: 'Un rond net, la voix autour. Touche pause, elle s’arrête.' },
  { k: 'etapefinie', nom: 'Étape finie, sans limite', i: 'Check', im: 'dunes', d: 'La suite s’ouvre. Touche la carte, ou arrête quand tu veux.' },
  { k: 'debloque', nom: 'Finir ouvre la suite', i: 'Lock', im: 'eau', d: 'Les ablutions finies, la prière s’ouvre. Touche « Découvrir ».' },
  { k: 'lune', nom: 'La lune du sentier', i: 'Crescent', im: 'route', d: 'Elle se remplit à chaque étape. Un appui montre le bout.' },
  { k: 'soirsobre', nom: 'La question du soir', i: 'Table', im: 'the', d: 'Choisis qui commence. La carte revient à qui veut la revoir.' });

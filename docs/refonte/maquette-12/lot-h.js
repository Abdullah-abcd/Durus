/* Lot H (maquette 23) : la journée est un seul paysage. Une grande dune, son arête est le chemin : la leçon, puis ses mots, puis le sommet.
   Chaque pas fait avance vraiment (voyage.js). Partout, un seul bouton doré, à la même place : ce qu'il faut faire maintenant. */
(window.LOTS = window.LOTS || []).push(api => {
  const { E, F, A, TICK, ic, esc, img, nb, moi, anneau, min, sen, bt, GENS, CARTES, fawzan } = api, V = window.Voyage, S = () => api.S;
  const tpl = h => { const t = document.createElement('template'); t.innerHTML = h; return t; };
  const DE_BASE = CARTES.length; let essai = null;
  /* les mots touchés pendant la leçon deviennent de vraies cartes ; un nouvel essai repart des cartes de départ */
  const range = () => { if (essai !== S()) { essai = S(); CARTES.length = DE_BASE; } [...(S().pris || [])].filter(([ar]) => !CARTES.some(c => c.ar === ar)).forEach(([ar, fr]) => CARTES.push({ t: 'mot', touche: 1, ar, fr, ph: `<span class="neuf">${ar}</span>`, d: esc(fr), son: ar, n: 'Touché pendant ta leçon', im: 'livres' })); };
  const resteC = () => S().petit ? S().petit.carte ? 0 : 1 : CARTES.length - S().sus.size;
  const motsFaits = () => resteC() <= 0;
  /* où il en est : 0 la leçon, 1 ses mots, 2 au sommet. Une fois arrivé, on le reste jusqu'à demain ; raconter est un plaisir, jamais une étape */
  const pas = () => S().arrive ? 2 : !S().leconJour ? 0 : !motsFaits() ? 1 : 2;
  const JOURS = ['Lundi', 'Mardi', 'Mercredi', 'Jeudi', 'Vendredi', 'Samedi', 'Dimanche'], auj = () => S().jour ?? (new Date().getDay() + 6) % 7;
  const lecon = () => { const s = sen(S().mon), i = Math.min(S().faits[s.id] || 0, s.pas.length - 1); return { s, i, p: s.pas[i], av: S().avance[s.id + ':' + i] || 0 }; };
  const enRoute = () => S().son === 'film' && S().l;
  /* la maison de chacun : allumée s'il a appris aujourd'hui et s'il veut bien le montrer. Éteinte, elle ne dit pas pourquoi */
  const LUMIERE = { pere: true, mere: true, frere: false }, allumee = g => g === 'moi' ? pas() === 2 && (S().cam ?? 0) >= 2 : LUMIERE[g];

  window.FAM24 = { allumee };
  /* ---------- l'écran : un seul paysage, la lumière monte ---------- */
  const jourAvant = E.jour; let autres = '';
  const ARRETS = [['PlayFilled', 'Ta leçon', 'reprendre'], ['Words', 'Tes mots', 'cartes']], FINI = ['Leçon finie', 'Tu les connais'];
  E.jour = v => {
    range(); const s = S(), k = pas(), L = lecon(), n = resteC(), brut = tpl(jourAvant(v).corps).content;
    const pr = brut.querySelector('.priere')?.outerHTML || '', j = auj(), jeune = j === 0 || j === 3;
    autres = [...brut.querySelectorAll('.semaine,.annonces,.prat,.d-comp')].map(x => x.outerHTML).join('');
    const maj = brut.querySelector('.prat.maj')?.outerHTML || '', rappel = brut.querySelector('.prat:not(.maj),.d-comp');
    if (s.cam === undefined) s.cam = k; const marche = s.cam < k, va = enRoute() && s.l.s === L.s.id;
    const mots = [...CARTES.keys()].filter(i => CARTES[i].t === 'mot' && !s.sus.has(i)).sort((a, b) => (CARTES[b].touche || 0) - (CARTES[a].touche || 0)).slice(0, n > 1 ? 3 : 0).map(i => CARTES[i].ar);
    const rond = i => i === 0 ? `${anneau(L.av)}<i class="vsa" ${img(fawzan(L.p[1]) ? 'fawzan' : L.p[3] || 'livres')}></i><em>${ic(va && s.l.joue ? 'PauseFilled' : 'PlayFilled')}</em>` : ic(ARRETS[i][0]);
    const arrets = ARRETS.map((a, i) => `<button class="arret a${i} ${i === Math.round(s.cam) ? 'pres' : ''}" data-i="${i}" data-a="${i === k && !(i === 0 && va) ? a[2] : i === k ? 'film:joue' : `voyplus:${i}`}" aria-label="${a[1]}${i < k ? ', fait' : i > k ? ', après' : ''}"><span class="rond"><span class="r1">${rond(i)}</span><span class="r2">${ic('Check')}</span></span><b>${a[1]}</b></button>`).join('');
    const siens = ['moi', 'pere', 'mere', 'frere'].map(g => { const on = g === 'moi' || allumee(g); return `<button class="${on ? 'lit' : ''}" data-a="${g === 'moi' ? 'feuille:profil' : 'va:conv:' + g}" aria-label="${GENS[g][0]}${on ? ', leçon faite' : ''}">${moi(g)}</button>`; }).join('');
    const texte = [
      `<small>${esc(L.p[1].replace(/^Cheikh /, ''))} · étape ${L.i + 1 + DEC28(L.s)} sur ${L.s.pas.length + DEC28(L.s)}</small><h1>${nb(L.p[0])}</h1>`,
      `<small>${n > 1 ? n + ' cartes · 2 min' : 'Une seule carte'}</small><h1>Tes mots de la leçon</h1>${mots.length ? `<p class="vmots" lang="ar" dir="rtl">${mots.map(x => `<span class="ar">${x}</span>`).join('')}</p>` : ''}`,
      `<h1>C’est fini<br>pour aujourd’hui</h1><p>${s.opt.lumiere ? 'Ta lumière brille chez ta famille.' : 'Ta lumière brille, pour toi seul.'}</p><div class="siens">${siens}</div>`][k];
    const or = (a, i, t) => `<button class="plein dore" data-a="${a}">${ic(i)}${t}</button>`, bas = (a, i, t) => `<button class="discret" data-a="${a}">${i ? ic(i) : ''}${t}</button>`;
    const pied = [
      va ? or('va:lecteur', s.l.joue ? 'Sound' : 'PlayFilled', 'Retourner à ta leçon') : or('reprendre', 'PlayFilled', `${L.av ? 'Reprendre' : 'Commencer'} · ${min(L.p[2] * (1 - L.av))}`) + bas('troismin', 'Clock', 'Que 3 minutes ?'),
      or('cartes', 'Words', n > 1 ? 'Voir mes mots' : 'Voir ma carte'),
      va ? or('va:lecteur', s.l.joue ? 'Sound' : 'PlayFilled', 'Retourner à ta leçon') : or('va:soir28', 'Lanterne', 'Ce soir, tous ensemble') + `<div class="fin28">${s.partage ? '' : bas('parler:raconte', 'Mic', 'Raconter')}${bas('reprendre', 'PlayFilled', 'Encore une, si tu veux')}</div>`][k];
    return { type: 'rien', scene: 'dunes', cl: `voyon accueil k${k} ${va ? 'enroute' : ''} ${marche ? 'marche' : ''}`, corps: `<div class="voyage"><header class="tete">${api.toi?.() || `<button class="moib" data-a="feuille:profil" aria-label="Toi, à ma façon">${moi('moi')}</button>`}<button class="vjour" data-a="feuille:f_semaine" aria-label="${JOURS[j]}, ta semaine">${ic(jeune ? 'Jeune' : j === 4 ? 'Mosquee' : 'Sun')}<span>${JOURS[j]}${jeune ? '<small>jeûne</small>' : ''}</span>${rappel ? '<u></u>' : ''}</button><span class="vpr">${pr}</span></header>
      <div class="arrets">${arrets}</div><p class="vfait" role="status">${marche ? FINI[k - 1] : ''}</p><div class="voyt">${texte}</div></div>`,
      pied: maj + pied, apres: z => place(z, k, marche) };
  };
  /* pose les étapes sur l'arête, là où le paysage les montre ; appelé à chaque image pendant la montée */
  const suit = () => { const h = api.q$('.voyage'); if (!h) return; const y0 = h.getBoundingClientRect().top - V.toile.getBoundingClientRect().top, e = api.S.opt.gros ? 1.14 : 1, app = api.boite.querySelector('.app'), part = app.classList.contains('avance');
    h.querySelectorAll('.arret').forEach(b => { const i = +b.dataset.i, p = V.lieu(i), d = i - V.cam, ok = d < -.02 || b.classList.contains('fait'), o = i === 0 ? 1 - Math.min(1, Math.max(0, -d) * 1.6) : 1 - Math.min(1, Math.max(0, -d) * 1.6); b.style.transform = `translate(${(p.x / e).toFixed(1)}px,${((p.y - y0) / e).toFixed(1)}px)`; b.style.opacity = o.toFixed(2); b.inert = o < .3; b.style.visibility = o < .02 ? 'hidden' : ''; b.classList.toggle('pres', part ? d < .25 : i === Math.round(V.cam) && Math.abs(d) < .3); b.classList.toggle('ok', ok); }); };
  V.suivi = suit;
  const lumieres = () => { V.lumieres = window.FAM24.horizon ? window.FAM24.horizon() : ['pere', 'mere', 'frere'].map(g => ({ c: GENS[g][2], on: allumee(g) })); };
  const place = (z, k, marche) => {
    const s = S(), app = api.boite.querySelector('.app'); V.sur(app); V.montre(true); lumieres();
    { const t = z.querySelector('.voyt'), b = V.toile.getBoundingClientRect(), y = (t.getBoundingClientRect().top - b.top) * V.toile.offsetHeight / (b.height || 1); V.pose(y - (k === 2 ? 118 : V.toile.offsetHeight < 620 ? 62 : 82)); }
    if (!marche) { if (!V.marche || V.cam !== s.cam) V.va(s.cam, true); if (k === 2) s.arrive = true; return suit(); }
    if (V.marche && place.vers === k) { app.classList.add('avance'); return suit(); }
    /* l'étape est faite : on le voit, puis la lumière monte jusqu'à la suivante */
    V.va(s.cam, true); const b = z.querySelector(`.arret.a${k - 1}`); suit();
    const part = () => { if (S() !== s || s.cam >= k || api.vue().n !== 'jour') return; const app = api.boite.querySelector('.app'); app.classList.add('avance'); place.vers = k; V.va(k, false, () => { place.vers = null; if (S() !== s) return; s.cam = k; if (k === 2) { s.arrive = true; try { navigator.vibrate?.(18); } catch { /* sans vibration */ } } api.boite.querySelector('.app').classList.remove('marche', 'avance', 'vfaitv'); api.q$('.vfait')?.replaceChildren(); suit(); }); };
    { const f = z.querySelector('.vfait'), q = V.lieu(k - 1), b = V.toile.getBoundingClientRect(); f.style.top = q.y + 74 - z.getBoundingClientRect().top + b.top + 'px'; }
    clearTimeout(place.t); requestAnimationFrame(() => { b?.classList.add('fait', 'ok'); app.classList.add('vfaitv'); }); place.t = setTimeout(part, k === 2 ? 700 : 1500);
  };
  A.voyplus = i => { api.dire(+i < pas() ? FINI[i] : 'D’abord ta leçon'); };

  /* ---------- la chaîne : une étape finie ramène sur le chemin, jamais dans un menu ---------- */
  const auChemin = v => { for (const c of Object.keys(v)) delete v[c]; v.n = 'jour'; S().pile = [v]; return E.jour(v); };
  const finiAvant = E.fini, fini3Avant = E.fini3, cartesAvant = E.cartes;
  E.fini = v => { range(); const v0 = v.i; if (v.s && !S().ensFin && S().leconJour && S().cam !== undefined && ((S().faits[v.s] || 0) < sen(v.s).pas.length || S().cam === 0)) { S().finie = [v.s, v.i]; if (S().cam > 0) setTimeout(() => api.dire(`Étape ${+v0 + 1 + (v.s ? DEC28(sen(v.s)) : 0)} finie`), 80); return auChemin(v); } return finiAvant(v); };
  E.fini3 = v => { if (S().cam !== undefined) { S().finie = [v.s, v.i]; return auChemin(v); } return fini3Avant(v); };
  E.cartes = v => { if (!S().file?.length && S().leconJour && S().cam === 1) return auChemin(v); const r = cartesAvant(v); if (S().file?.length) r.cl = (r.cl || '') + ' carteh'; return r; };
  const cartesA = A.cartes; A.cartes = (...x) => { range(); if (S().leconJour && S().cam === undefined) S().cam = pas(); return cartesA(...x); };
  const noteAvant = A.raconter;
  A.raconter = d => { if (api.vue().n !== 'jour') return noteAvant(d); const s = S(), L = lecon(), f = s.finie || [L.s.id, L.i], v = api.vue(); s.partage = true; v.s = f[0]; v.i = f[1]; const dire = v; noteAvant(d); if (dire.n === 'jour') { delete dire.s; delete dire.i; } };

  /* la semaine et ce qui n'a pas besoin d'être sur l'écran : à un toucher, derrière le jour */
  const semAvant = F.f_semaine;
  F.f_semaine = (...x) => `<div class="fsem">${semAvant(...x).replace('<h2>Tes lumières</h2>', '<h2>Ta semaine</h2>' + (autres.match(/<div class="semaine"[\s\S]*?<\/div>/)?.[0] || ''))}${autres.replace(/<div class="semaine"[\s\S]*?<\/div>/, '')}</div>`;

  /* ---------- un seul bouton doré par onglet, à la même place ---------- */
  const dore = (r, a, i, t) => { if (!S().son) r.pied = `<button class="plein dore" data-a="${a}">${ic(i)}${t}</button>`; return r; };
  /* le Coran : le grand rond écoute, le bouton du bas reprend la lecture. Deux gestes, jamais deux fois le même */
  const coranAvant = E.coran;
  E.coran = v => { const r = coranAvant(v), t = tpl(r.corps), c = t.content, lire = c.querySelector('.g-reprendre'); if (!c.querySelector('.hero') || !lire) return r;
    const page = lire.textContent.match(/page \d+/)?.[0] || ''; lire.remove(); r.corps = t.innerHTML; r.cl = (r.cl || '') + ' coran23'; return dore(r, 'g_malecture', 'OpenBook', `Reprendre${page ? ' · ' + page : ''}`); };
  const explorerAvant = E.explorer;
  E.explorer = v => { const r = explorerAvant(v); if (S().sujet !== null) return r; const t = tpl(r.corps), e = t.content.querySelector('.c-entrees');
    if (e && !e.querySelector('[data-a="d_parler"]')) e.insertAdjacentHTML('beforeend', `<button data-a="d_parler" ${img('monts')}>${ic('Mic')}<b>Parler</b><small>En arabe</small></button>`);
    t.content.querySelector('.micg')?.classList.add('micx'); r.corps = t.innerHTML; r.cl = (r.cl || '') + ' expl22'; return S().q ? r : dore(r, 'dicter', 'Mic', 'Pose ta question'); };
  /* ---------- la famille : leurs maisons sur la dune, puis tout de suite ce qu'ils ont envoyé et à qui parler ---------- */
  const PLUS = [['Tante', 'Star', '#b0487c'], ['Oncle', 'Montee', '#5b7f2f'], ['Cousine', 'Heart', '#b5483f'], ['Cousin', 'Boussole', '#3b62b0']];
const FORMES = ['M6 70V38C6 20 20 13 32 2 44 13 58 20 58 38V70Z', 'M2 70V44C2 22 16 14 32 14S62 22 62 44V70Z', 'M9 70V32C9 13 20 6 32 6S55 13 55 32V70Z', 'M4 70V42C4 26 18 22 32 10 46 22 60 26 60 42V70Z'];
  const maison = (i, c, icone, on, forme) => `<span class="mais ${on ? 'lit' : ''}" style="--c:${c}"><svg viewBox="0 0 64 70" aria-hidden="true"><defs><linearGradient id="mc${i}" x1="0" y1="0" x2=".35" y2="1"><stop offset="0" style="stop-color:color-mix(in srgb,var(--c) 80%,#ffc27a)"/><stop offset="1" style="stop-color:color-mix(in srgb,var(--c) 94%,#8a3f5a)"/></linearGradient><linearGradient id="mo${i}" x1="0" y1="0" x2="0" y2="1"><stop offset="0" style="stop-color:color-mix(in srgb,var(--c) 72%,#2b1f55)"/><stop offset="1" style="stop-color:color-mix(in srgb,var(--c) 60%,#1f1846)"/></linearGradient><clipPath id="mf${i}"><path d="${forme}"/></clipPath></defs><path d="${forme}" fill="url(#mo${i})"/><g clip-path="url(#mf${i})"><path d="M32 0C26 16 45 22 42 38S34 58 42 72H70V0Z" fill="url(#mc${i})"/></g></svg><i>${ic(icone)}</i></span>`;
  /* la crête : une seule longue vague ; chaque maison est posée dessus */
  const crete = x => 104 - 9 * Math.sin(x / 74 + .5) - 5 * Math.sin(x / 41);
  const rue = () => { const l = ['moi', 'pere', 'mere', 'frere'].map(g => ({ g, n: GENS[g][0], i: GENS[g][1], c: GENS[g][2], on: allumee(g) })); if (S().grande) PLUS.forEach(([n, i, c], k) => l.push({ n, i, c, on: k % 2 === 0 }));
    const P = 78, larg = Math.max(430, l.length * P + 100), pt = []; for (let x = 0; x <= larg + 6; x += 6) pt.push(`${x} ${crete(x).toFixed(1)}`);
    const ombre = pt.filter((_, i) => i % 2 === 0).map(q => { const [x, y] = q.split(' '); return `${x} ${(+y + 20 + 12 * Math.sin(x / 60 + 2)).toFixed(1)}`; }).reverse();
    return `<div class="rue" tabindex="0" role="group" aria-label="Les maisons de ta famille"><div style="width:${larg}px"><svg class="sable" width="${larg}" height="190" viewBox="0 0 ${larg} 190" preserveAspectRatio="none" aria-hidden="true"><defs><linearGradient id="sa" x1="0" y1="0" x2="0" y2="1"><stop offset=".45" stop-color="#f29a70"/><stop offset=".62" stop-color="#9c5478"/><stop offset=".8" stop-color="#3b2f63" stop-opacity="0"/></linearGradient><linearGradient id="so" x1="0" y1="0" x2="0" y2="1"><stop offset=".4" stop-color="#5a4680"/><stop offset=".78" stop-color="#1c2036" stop-opacity="0"/></linearGradient></defs><path d="M0 190L${pt.join('L')}L${larg} 190Z" fill="url(#sa)"/><path d="M0 190V${ombre.at(-1).split(' ')[1]}L${ombre.slice().reverse().join('L')}L${larg} 190Z" fill="url(#so)"/></svg>
      ${l.map((m, i) => { const x = 50 + i * P; return `<button class="toit" style="left:${x}px;top:${(crete(x) + 14).toFixed(0)}px" data-a="${m.g === 'moi' ? 'feuille:profil' : m.g ? 'va:conv:' + m.g : 'dire:Un exemple, pour voir une grande famille'}" aria-label="${m.g === 'moi' ? 'Ta maison' : 'Écrire à ' + m.n}${m.on ? ', leçon faite aujourd’hui' : ''}">${maison(i, m.c, m.i, m.on, FORMES[i % 4])}<b>${m.n}</b></button>`; }).join('')}
      <button class="toit plus1" style="left:${50 + l.length * P}px;top:${(crete(50 + l.length * P) + 2).toFixed(0)}px" data-a="feuille:inviter" aria-label="Inviter quelqu’un"><span class="mais"><i>${ic('Ajout')}</i></span><b>Inviter</b></button></div></div>`; };
  const familleAvant = E.famille;
  E.famille = v => { const r = familleAvant(v), t = tpl(r.corps), c = t.content, h = c.querySelector('.hero'), corps = c.querySelector('.corps'); if (!h || !corps) return r;
    const titre = c.querySelector('.ens h2')?.textContent || '', s = S(); if (s.cam === undefined) s.cam = pas();
    h.className = 'vfam'; h.innerHTML = h.querySelector('.tete').outerHTML + rue();
    /* d'abord ce qu'ils ont envoyé et à qui parler ; ensuite les choses à faire ensemble */
    const inv = [...corps.querySelectorAll('.conv')].at(-1); if (inv?.dataset.a === 'feuille:inviter') inv.remove(); const conv = [...corps.querySelectorAll('.conv,.c-prive')], recu = corps.querySelector('.recue1'), soir = corps.querySelector('.soirb');
    const semaine = tpl(`<h2 class="vh2">Ensemble</h2><button class="cbar vsem" data-a="ensemble"><span class="rp">${ic('PlayFilled')}</span><span class="t"><b>La vidéo de la semaine</b><small>${esc(titre)}</small></span>${ic('Right')}</button>`).content, choix = tpl(`<button class="cbar vsem" data-a="va:ens"><span class="rp">${ic('Heart')}</span><span class="t"><b>Choisir la prochaine</b><small>Chacun propose une vidéo</small></span>${ic('Right')}</button>`).content;
    conv.forEach(x => { if (x.classList.contains('c-prive')) x.remove(); }); const suite = document.createElement('div'); suite.className = 'vensemble'; suite.append(semaine, choix); if (soir) suite.append(soir);
    const ordre = [recu, ...conv.filter(x => !x.classList.contains('c-prive')), suite].filter(Boolean); corps.prepend(...ordre);
    r.corps = t.innerHTML; r.type = 'rien'; r.scene = 'dunes'; r.cl = (r.cl || '') + ' vfamv'; return r; };
  document.addEventListener('ecran', e => { if (!api.boite?.contains(e.target)) return; if (api.vue().n !== 'jour') V.montre(false); });

  /* la première leçon dit une fois comment faire pause */
  const repr = A.reprendre; A.reprendre = (...x) => { const r = repr(...x), s = S(); if (!s.astuce) { s.astuce = 1; setTimeout(() => api.vue().n === 'lecteur' && S() === s && api.dire('Touche l’écran pour faire pause'), 1400); } return r; };

  /* s'il hésite, le bouton doré respire : il montre où toucher, sans un mot */
  let calmeDepuis = Date.now(); for (const x of ['pointerdown', 'scroll', 'ecran']) document.addEventListener(x, () => { calmeDepuis = Date.now(); api.boite?.querySelectorAll('.respire').forEach(b => b.classList.remove('respire')); }, true);
  TICK.push(() => { if (Date.now() - calmeDepuis > 6000 && !S().feuille) api.q$('.pied .dore')?.classList.add('respire'); });

  /* ---------- démonstrations ---------- */
  const D = api.DEMO;
  D['calme-guide'] = ['', () => {}];
  D['voyage-lecon'] = ['', () => { const s = S(); s.cam = 0; s.finie = ['fond', 2]; s.faits.fond = 3; delete s.avance['fond:2']; s.leconJour = true; }];
  D['voyage-fin'] = ['', () => { const s = S(); range(); s.faits.fond = 3; s.leconJour = true; s.cam = 1; CARTES.forEach((_, i) => s.sus.add(i)); }];
  D['famille-dune'] = ['', () => { S().pile = [{ n: 'famille' }]; }];
  D['famille-grande'] = ['', () => { S().grande = true; S().pile = [{ n: 'famille' }]; }];
  D['coran-calme'] = ['', () => { S().pile = [{ n: 'coran' }]; }];
});
(window.NEUFS_LOTS = window.NEUFS_LOTS || []).push(
  { v: 23, k: 'guide', demo: 'calme-guide', nom: 'Aujourd’hui : un seul paysage', i: 'Path', im: 'dunes', d: 'Une grande dune. Son arête est ton chemin.' },
  { v: 23, k: 'avance22', demo: 'voyage-lecon', nom: 'Ta lumière monte', i: 'Montee', im: 'dunes', d: 'La leçon finie, elle avance sous tes yeux, et le soir tombe.' },
  { v: 23, k: 'arrive22', demo: 'voyage-fin', nom: 'Le sommet, la nuit', i: 'Star', im: 'dunes-nuit', d: 'C’est fini pour aujourd’hui. Raconter, seulement si tu veux.' },
  { v: 23, k: 'famille22', demo: 'famille-dune', nom: 'Famille : utile tout de suite', i: 'Gens', im: 'dunes', d: 'Leurs maisons, ce qu’ils ont envoyé, à qui écrire.' },
  { v: 23, k: 'famille23', demo: 'famille-grande', nom: 'Une grande famille', i: 'Home', im: 'dunes', d: 'Une maison de plus par personne. Fais glisser.' },
  { v: 23, k: 'mots23', demo: 'calmelecon', nom: 'Les mots naissent doucement', i: 'Text', im: 'mer', d: 'Même taille partout. La flèche redit la phrase, toujours.' },
  { v: 23, k: 'coran22', demo: 'coran-calme', nom: 'Coran sans doublon', i: 'OpenBook', im: 'dunes-nuit', d: 'Le rond : écouter. Le bouton : reprendre ta lecture.' },
);

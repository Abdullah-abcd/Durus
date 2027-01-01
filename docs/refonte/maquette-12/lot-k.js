/* Lot K (maquette 26) : le village est une oasis, on se voit apprendre, on apprend côte à côte, la pluie vient de la science. */
(window.LOTS = window.LOTS || []).push(api => {
  const { E, F, A, ic, esc, img, nb, moi, anneau, bt, GENS, sen } = api, X = window.FAM24, M = window.MAISONS, O = window.OASIS, V = window.Voyage, S = () => api.S, { plan, film, deF } = X.outils;
  ICONES.HeartFilled = `<g fill="currentColor">${ICONES.Heart}</g>`;
  ICONES.Doigt = '<path d="M9 12.500V4.500a1.750 1.750 0 0 1 3.500 0V10M12.500 10.500V9a1.600 1.600 0 0 1 3.200 0v2M15.700 11v-.6a1.600 1.600 0 0 1 3.200 0V15c0 4-2.600 6.500-6.200 6.500-2.900 0-4.400-1.200-5.900-3.800l-2.300-3.500c-.9-1.600 1.200-3 2.500-1.700L9 14.500"/>';
  const tpl = h => { const t = document.createElement('template'); t.innerHTML = h; return t; }, pl = (n, m) => `${n} ${m}${n > 1 ? 's' : ''}`;

  /* ================= QUI APPREND EN CE MOMENT =================
     On montre seulement une présence, jamais une absence : personne n'est désigné parce qu'il n'est pas là */
  const LA = { pere: ['Les ablutions', .62], onc: ['Les ablutions', .62], soeur: ['Al-Mulk', .35], gmere: ['Al-Mulk', .35], ami: ['La prière', .5], a4: ['Les bases', .2], a9: ['An-Naba', .7], cousine: ['Les mots', .44], c4: ['La prière', .3] };
  const la = k => { const s = S(); s.la ||= Object.fromEntries(Object.entries(LA).map(([k, x]) => [k, [...x]])); return s.seul26 ? undefined : k === 'moi' ? undefined : s.la[k]; };
  const etapes = k => k === 'moi' ? 5 + (X.allumee('moi') ? 1 : 0) : (S().pas26 ||= {})[k] ??= 3 + [...k].reduce((a, x) => a + x.charCodeAt(0) * 7, 0) % 10;
  const etat = () => { const l = X.gensDe(), n = l.filter(X.allume).length, act = l.filter(la); return { l, n, tous: n === l.length, act, acquis: S().tous25 ? 5 : 4 }; };
  const vert26 = () => S().vert26 ?? .74;
  let tic = 0; api.TICK.push(dt => { const s = S(); if (!s?.la || (tic += dt) < 1) return; tic = 0; for (const x of Object.values(s.la)) x[1] = Math.min(.97, x[1] + .004); api.boite?.querySelectorAll('[data-la]').forEach(e => { const x = s.la[e.dataset.la]; if (x) e.style.setProperty('--p', x[1]); }); });
  const rond = (k, cl = '') => `<i class="rond26 ${cl}" data-la="${k}" style="--p:${la(k)?.[1] ?? 1};--c:${GENS[k][2]}">${ic(GENS[k][1])}</i>`;
  Object.assign(X, { la, rond, etapes });
  const noms = l => l.length === 1 ? GENS[l[0]][0] : l.length === 2 ? `${GENS[l[0]][0]} et ${GENS[l[1]][0]}` : `${GENS[l[0]][0]} et ${l.length - 1} autres`;

  /* ================= LE VILLAGE ================= */
  const peins = b => {
    const s = S(), { l, acquis } = etat(), R = X.outils.rangs(l.length), W = b.clientWidth, Hv = b.parentElement.clientHeight, bas = b.parentElement.querySelector('.e24')?.offsetHeight || 0;
    const o = O.peins({ W, H: Hv, rangs: R, bas: bas + 6, petit: Hv < 560, masjid: s.v27?.niv ?? 2, acquis: s.bati26 ?? acquis, gens: l.map(k => ({ cle: k, pas: etapes(k), on: X.allume(k), la: !!la(k), plan: plan(k, { film: film(k) }) })) });
    b.style.height = o.H + 'px';
    b.innerHTML = o.svg + '<canvas class="pluie26" hidden></canvas>' + o.places.map(p => { const k = p.cle, on = X.allume(k), a = la(k); return `<button class="h26 ${k === 'moi' ? 'moi26' : ''}" style="left:${(p.x - p.w / 2).toFixed(1)}px;top:${(p.y - p.h * .86).toFixed(1)}px;width:${p.w.toFixed(1)}px;height:${(p.h * .86 + 25).toFixed(1)}px" data-a="${'jardin27:' + k}" aria-label="${k === 'moi' ? 'Ton jardin' : 'Chez ' + GENS[k][0]}${a ? ', apprend en ce moment' : on ? ', a appris aujourd’hui' : ''}">${s.nonLu[k] ? '<u></u>' : ''}<b>${GENS[k][0]}</b></button>`; }).join('');
    b._m = o.mas; b._pl = o.places; b._eau = o.eau; X.porte?.(b.parentElement); O.vert(b, vert26()); return o; };
  const pleut = (b, de, a, ms = 5200) => { const c = b.querySelector('.pluie26'), H = b.offsetHeight; c.hidden = false; O.vert(b, de); O.pluie(c, b.clientWidth, H, ms, () => { c.hidden = true; }, b._eau); setTimeout(() => b.isConnected && O.vert(b, a, 2600), 900); try { navigator.vibrate?.([8, 90, 8, 90, 14]); } catch { /* sans vibration */ } };
  X.ecran = () => { const s = S(); s.proches ||= { amis: X.outils.AMIS, loin: X.outils.COUSINS, groupes: [{ k: 'gamis', g: 'amis', m: X.outils.AMIS }, { k: 'gcousins', g: 'loin', m: X.outils.COUSINS }], neuf: { nom: 0, m: new Set() } };
    for (const k of Object.keys(GENS)) s.msgs[k] ||= []; const L = X.lieux(), w = X.vil(), fam = w.ou === 'famille' && !s.sansGroupe, gr = { amis: 'gamis', loin: 'gcousins', foyer: 'gfoyer' }[w.ou], e = etat(), pluie = s.pluie26;
    const tuile = (a, i, t, n) => `<button data-a="${a}"><i>${ic(i)}</i><b>${t}</b>${n ? `<u>${n}</u>` : ''}</button>`;
    const bas = fam ? `<div class="e24 e26">${tuile('va:conv:famille', 'Chat', 'Message', s.nonLu.famille)}${tuile('soir:ouvre', s.soir.fait ? 'Check' : 'Bulle', 'Question du soir')}${tuile('va:soir28', 'Lanterne', 'Ce soir, ensemble')}</div>` : gr ? `<div class="e24 e26">${tuile('va:conv:' + gr, 'Chat', GENS[gr]?.[0] || 'Message')}</div>` : '';
    /* une seule phrase, toujours utile : qui apprend maintenant ; sinon, ce qui manque pour la pluie */
    const reste = e.l.length - e.n, pil = pluie ? '' : e.act.length ? `<button class="la26" data-a="feuille:ensemble26"><span class="pile26">${e.act.slice(0, 3).map(k => rond(k)).join('')}</span><span><b>${noms(e.act)}</b><small>${e.act.length > 1 ? 'apprennent' : 'apprend'} en ce moment</small></span>${ic('Right')}</button>` : `<button class="la26" data-a="feuille:cadeau25"><span class="goutte26">${ic('Goutte')}</span><span><b>${e.tous ? 'Tout le monde a appris' : `Encore ${pl(reste, 'goutte')}`}</b><small>${e.tous ? 'La pluie est tombée' : 'et la pluie tombe'}</small></span>${ic('Right')}</button>`;
    const r = { scene: 'dunes', type: 'rien', cl: 'fam24 fam26' + (pluie ? ' pleut26' : ''), corps: `<div class="v26"></div><header class="tete"><h1>${s.sansGroupe ? 'Mes proches' : L.length > 1 ? '' : 'Famille'}</h1>${L.length > 1 ? `<nav class="l24" aria-label="Quel village">${L.map(x => `<button data-a="lieu24:${x[0]}" class="${w.ou === x[0] ? 'on' : ''}" aria-pressed="${w.ou === x[0]}">${ic(x[2])}${x[1]}</button>`).join('')}</nav>` : ''}<span class="droite">${bt(fam ? 'feuille:inviter' : 'feuille:ajouter', 'Ajout', 'Ajouter quelqu’un', 'verre')}</span></header>${pil}${pluie ? `<div class="bravo26" role="status"><b>${pluie === 'tous' ? 'Tout le monde a appris !' : 'Ta leçon fait pleuvoir'}</b><span>${pluie === 'tous' ? 'Le village fleurit' : 'Le village reverdit'}</span></div>` : ''}${bas}`,
      apres: z => { const b = z.querySelector('.v26'); peins(b); if (pluie && !s.vuPluie26) { s.vuPluie26 = 1; const [de, a] = pluie === 'tous' ? [vert26(), 1.02] : [s.sec26 ?? .3, s.but26 ?? .74]; O.vert(b, de); setTimeout(() => S() === s && b.isConnected && pleut(b, de, a), 700); setTimeout(() => { if (S() !== s) return; s.vert26 = a; s.pluie26 = null; s.vuPluie26 = 0; api.vue().n === 'famille' && !s.feuille && api.dessine(); }, pluie === 'tous' ? 13500 : 7600); if (pluie === 'tous') X.floraison?.(z, b); }
        let w0 = b.clientWidth, h0 = z.clientHeight; const ob = new ResizeObserver(() => { if (!b.isConnected) return ob.disconnect(); if (b.clientWidth !== w0 || Math.abs(z.clientHeight - h0) > 2) { w0 = b.clientWidth; h0 = z.clientHeight; peins(b); } }); ob.observe(z); } };
    return r; };
  A.fete25 = () => { const s = S(); s.feuille = null; s.tous25 = true; s.pluie26 = 'tous'; api.dessine(); };
  /* vivre une pluie : ta leçon finie, elle tombe sur le village */
  A.pleut26 = () => { const s = S(); s.feuille = null; s.sec26 = vert26(); s.but26 = Math.min(1.02, vert26() + .2); s.pluie26 = 'moi'; s.pile = [{ n: 'famille' }]; api.dessine(); };

  /* ---------- chez quelqu'un : ce qu'il apprend, son palmier, et trois gestes ---------- */
  F.chez26 = k => { const a = la(k), v = X.envoi(k), n = etapes(k), on = X.allume(k);
    return `<div class="ch26"><svg viewBox="0 0 300 150" aria-hidden="true">${O.BATI.jarre(70, 143, .9)}${O.BATI.jarre(88, 146, .62, '#e0a06f')}<image href="img/o-palmB-v.webp" x="${206 - (56 + n * 3.500) / 2}" y="${146 - (56 + n * 3.500) * 1.378}" width="${56 + n * 3.500}" height="${(56 + n * 3.500) * 1.378}"/><image href="img/o-touffe-v.webp" x="98" y="128" width="44" height="17"/>${Array.from({ length: Math.min(9, n) }, (_, i) => O.fleur(100 + i * 5, 134 + i * 5 % 9, 3.800, ['#e8674f', '#f3a0a8', '#fff3dc', '#f2b84b'][i % 4], 0)).join('')}</svg>${M.svg(plan(k, { on: true, gros: 1 }))}${a ? rond(k, 'gd') : ''}</div>
      <h2>${GENS[k][0]}</h2><p class="mt26">${a ? `<b class="viv26">Apprend en ce moment</b> ${esc(a[0])}` : on ? 'A appris aujourd’hui' : 'Son palmier a grandi avec lui'.replace('avec lui', 'à chaque étape')}</p><div class="st26"><span>${ic('Palmier')}<b>${n}</b> étapes</span><span>${ic('Words')}<b>${n * 9}</b> mots</span></div>
      ${v !== undefined && !a ? `<button class="plein" data-a="recu:${v}">${ic('PlayFilled')}Voir la vidéo reçue</button>` : `<button class="plein" data-a="cote26:${k}">${ic('PlayFilled')}${a ? 'Apprendre à côté' : 'Lui faire de la compagnie'}</button>`}<div class="deux"><button class="pale" data-a="goutte26:${k}">${ic('Goutte')}Encourager</button><button class="pale" data-a="va:conv:${k}">${ic('Chat')}Écrire</button></div>`; };
  /* tous ceux qui apprennent maintenant : on s'assoit avec eux */
  F.ensemble26 = () => { const e = etat(); return `<h2>Ils apprennent maintenant</h2><div class="en26">${e.act.map(k => `<button data-a="feuille:chez26/${k}">${M.svg(plan(k, { on: true, gros: 1 }))}${rond(k)}<b>${GENS[k][0]}</b><small>${esc(la(k)[0])}</small></button>`).join('')}</div><p>Commence ta leçon : ils verront ta lumière à côté de la leur.</p><button class="plein" data-a="cote26:${e.act[0]}">${ic('PlayFilled')}M’installer avec eux</button>`; };
  Object.assign(api.NOMF, { chez26: 'Chez quelqu’un', ensemble26: 'Ils apprennent maintenant' });
  A.cote26 = k => { const s = S(); s.feuille = null; s.cote = k; A.reprendre(); };
  A.goutte26 = k => { const s = S(), b = api.q$('.v26'), h = [...(b?.querySelectorAll('.h26') || [])].find(x => x.dataset.a.endsWith('/' + k)); s.feuille = null; (s.pas26 ||= {})[k] = etapes(k); api.dessine(); api.dire(`${GENS[k][0]} reçoit ton encouragement`);
    setTimeout(() => { const h = [...(api.boite?.querySelectorAll('.h26') || [])].find(x => x.dataset.a.endsWith('/' + k)); if (!h) return; h.insertAdjacentHTML('beforeend', `<em class="go26">${Array.from({ length: 9 }, (_, i) => `<i style="--x:${(i * 37 % 60) - 30}px;--d:${i * .07}s"></i>`).join('')}</em>`); h.scrollIntoView({ block: 'nearest', behavior: 'smooth' }); setTimeout(() => h.querySelector('.go26')?.remove(), 2600); }, 250); };

  /* ---------- pendant la leçon : il est là, à côté. Deux lumières qui avancent, rien à toucher ---------- */
  const lecA = E.lecteur;
  E.lecteur = v => { const r = lecA(v), s = S(), l = s.l; if (!l || s.mots || l.ens || l.ch !== undefined) return r; const act = ['pere', 'soeur', 'ami'].filter(la), k = s.cote && la(s.cote) ? s.cote : act[0]; if (!k) return r;
    r.corps = r.corps.replace(/(<header class="tete">[\s\S]*?<\/button>)<span><\/span>/, `$1<span class="cote26">${rond(k)}<b>${GENS[k][0]} apprend aussi</b></span>`); return r; };

  /* ---------- Aujourd'hui : une phrase sous le bouton dit qui est déjà au travail ---------- */
  const jourA = E.jour;
  E.jour = v => { const r = jourA(v), act = X.dansF().filter(la), t = tpl(r.corps), p = t.content.querySelector('.avec25'); if (p && act.length) { p.classList.add('av26'); p.innerHTML = `<button data-a="feuille:ensemble26"><span class="pile26">${act.slice(0, 3).map(k => rond(k)).join('')}</span>${noms(act)} ${act.length > 1 ? 'apprennent' : 'apprend'}</button>`; } r.corps = t.innerHTML; return r; };
  const horA = X.horizon; X.horizon = () => horA().map(q => ({ ...q, la: !!la(q.cle) }));

  /* ---------- le cadeau de la famille : ce que chaque pluie apporte ---------- */
  const DON = [['Lanternes', 'lanterne', 1.5], ['Ponts', 'pont', 0], ['Jarres', 'jarre', 1.9], ['Fontaine', 'fontaine', 1.15], ['Pergola', 'pergola', 1]];
  const don = (k, e) => `<svg class="don26" viewBox="-36 -52 72 62" aria-hidden="true"><defs><radialGradient id="o26h"><stop offset="0" stop-color="#fff0b8" stop-opacity=".9"/><stop offset="1" stop-color="#ffc25e" stop-opacity="0"/></radialGradient></defs>${k === 'pont' ? O.BATI.pont(0, -6, 58) : O.BATI[k](0, 4, e)}</svg>`;
  F.cadeau25 = () => { const e = etat(), a = e.acquis, i = Math.min(e.tous ? a - 1 : a, 4), [n, k, z] = DON[i];
    return `<div class="cad26">${don(k, z)}</div><h2>${e.tous ? 'Gagné ensemble' : 'Quand tout le monde a appris'}</h2><p>${e.tous ? 'C’est au village, pour toujours.' : 'La pluie tombe, tout fleurit, et ceci arrive au village.'}</p><div class="col26">${DON.map(([t, q, z], j) => `<span class="${j < a ? 'on' : ''}">${don(q, z)}<b>${j < a ? t : 'Bientôt'}</b></span>`).join('')}</div>${e.tous ? `<button class="plein" data-a="feuille:">${ic('Check')}Al-hamdou lillah</button>` : `<button class="plein" data-a="fete25">${ic('Goutte')}Voir la pluie</button>`}`; };

  /* ================= CE QUE TU AIMES : un cœur partout, une seule rangée ================= */
  /* trois sortes, chacune son signe : à écouter, à dire, à lire. Un toucher, et on y est */
  const SORTE = f => f.v !== undefined ? ['OpenBook', 'Verset', 'v'] : f.z || f.dua ? ['Dua', 'Invocation', 'i'] : ['Sound', 'À écouter', 'a'];
  const bascule = (test, neuf) => { const l = S().favs, i = l.findIndex(test); i < 0 ? l.unshift(neuf()) : l.splice(i, 1); api.dessine(); api.dire(i < 0 ? 'Dans ce que tu aimes' : 'Retiré'); };
  const coeur = (on, a) => `<button class="coeur26 ${on ? 'on' : ''}" data-a="${a}" aria-pressed="${on}" aria-label="${on ? 'Je l’aime. Retirer' : 'J’aime'}">${ic(on ? 'HeartFilled' : 'Heart')}</button>`;
  const favA = A.fav; A.fav = k => { const f = S().favs[k]; if (f.v !== undefined) return A.g_lire(LIRE26.sourate(f.v), f.v); if (f.dua) { const [s, c, i] = f.dua.split('.'); A.d_sit(s, c); S().d.inv.i = +i; return api.dessine(); }
    favA(k); if (!f.z) { A.g_lire(f.n); } };
  A.aimeverset = a => bascule(f => f.v === +a, () => ({ v: +a, nom: `${SOURATES[LIRE26.sourate(+a) - 1][1]} ${LIRE26.verset(+a) + 1}` }));
  const verA = F.g_verset; F.g_verset = () => { const a = LIRE26.O().v ?? 0, on = S().favs.some(f => f.v === a); return verA().replace('</h2>', `</h2>${coeur(on, 'aimeverset:' + a)}`); };
  api.TICK.push((dt, n) => { if (n !== 'g_lire') return; api.boite.querySelectorAll('.aime26').forEach(e => { if (!S().favs.some(f => f.v === +e.dataset.v)) e.classList.remove('aime26'); }); for (const f of S().favs) if (f.v !== undefined) api.q$(`.g-v[data-v="${f.v}"]`)?.classList.add('aime26'); });
  const duaA = E.d_dua; E.d_dua = v => { const r = duaA(v), i = S().d.inv, k = `${i.sit}.${i.c}.${i.i}`, t = tpl(r.corps), h = t.content.querySelector('.tete h1'); const on = S().favs.some(f => f.dua === k); t.content.querySelector('.d-milieu').insertAdjacentHTML('afterbegin', coeur(on, 'aimedua')); r.corps = t.innerHTML; S().nomdua = `${h?.textContent || 'Invocation'}, ${['courte', 'moyenne', 'longue'][i.i]}`; return r; };
  A.aimedua = () => { const i = S().d.inv, k = `${i.sit}.${i.c}.${i.i}`; bascule(f => f.dua === k, () => ({ dua: k, nom: S().nomdua })); };
  /* le lecteur du Coran et les invocations du matin : le même cœur, à la même place, en haut du milieu */
  const deplace = (r, a, ou) => { const t = tpl(r.corps), b = t.content.querySelector(`[data-a="${a}"]`), m = t.content.querySelector(ou); if (b && m) { const on = b.classList.contains('on'); b.remove(); m.insertAdjacentHTML('afterbegin', coeur(on, a)); r.corps = t.innerHTML; } return r; };
  const lcA = E.lecteurcoran; E.lecteurcoran = v => deplace(lcA(v), 'coran:garde', '.lcm'); const zkA = E.zikr; E.zikr = v => deplace(zkA(v), 'zk:garde', '.zmil');
  const corA = E.coran; E.coran = v => { const r = corA(v), t = tpl(r.corps), f = t.content.querySelector('.fv25'); if (f) f.innerHTML = `<h2>${ic('HeartFilled')}Ce que tu aimes</h2><div>${S().favs.map((x, k) => { const [i, n, c] = SORTE(x); return `<button data-a="fav:${k}" class="s26${c}"><i>${ic(i)}</i><span><b>${esc(x.nom)}</b><small>${n}</small></span></button>`; }).join('')}<button class="aj" data-a="feuille:coeur26"><i>${ic('Heart')}</i><span><b>Ajouter</b><small>avec le cœur</small></span></button></div>`; const iv = t.content.querySelector('.iv25'); iv?.classList.add('iv26'); r.corps = t.innerHTML; return r; };
  F.coeur26 = () => `<h2>Touche le cœur</h2><div class="ou26">${[['Sound', 'Tu écoutes', 'Le passage est gardé, à la seconde', 'sourate:' + S().c.n], ['OpenBook', 'Tu lis', 'Touche un verset, puis le cœur', 'g_malecture'], ['Dua', 'Tu invoques', 'Le cœur est en haut', 'd_invoc']].map(([i, t, d, a]) => `<button data-a="${a}"><i>${ic(i)}</i><span><b>${t}</b><small>${d}</small></span>${ic('HeartFilled')}</button>`).join('')}</div>`; api.NOMF.coeur26 = 'Ce que tu aimes';

  /* ================= LA PLUIE, POUR DONNER ENVIE =================
     la place de la scène : au tout premier lancement, et avant un sentier. Le tableau définitif vient de la page « visuel de l'audio » */
  E.eveil26 = v => ({ scene: 'dunes', type: 'rien', seul: 1, cl: 'ev26', corps: `<div class="evi26" aria-hidden="true"><img src="img/o-sec.webp" alt=""><img class="ve" src="img/o-vert.webp" alt=""><canvas class="pluie26"></canvas></div><div class="evt26"><p>« La guidance et la science avec lesquelles Allah m’a envoyé sont comparables à une pluie abondante qui arrose le sol. »</p><small>Le Prophète ﷺ · al-Bukhari, n° 79</small></div>`,
    pied: `<button class="plein" data-a="eveil26">${v.de === 'sentier' ? ic('PlayFilled') + 'Commencer mon sentier' : 'Commencer' + ic('Right')}</button>`,
    apres: z => { const ve = z.querySelector('.ve'), c = z.querySelector('.evi26 .pluie26'); if (!ve || ve._va) return; ve._va = 1; if (v.vu) { ve.style.opacity = 1; z.querySelector('.evt26').classList.add('la'); return c.remove(); } v.vu = 1; const t0 = performance.now(); O.pluie(c, z.clientWidth, z.clientHeight, 8200, () => c.remove());
      const pas = t => { if (!ve.isConnected) return; const q = Math.max(0, Math.min(1, (t - t0 - 1600) / 5200)); ve.style.opacity = q * q * (3 - 2 * q); if (t - t0 > 1200) z.querySelector('.evt26')?.classList.add('la'); if (q < 1) requestAnimationFrame(pas); }; requestAnimationFrame(pas); } });
  A.eveil26 = () => { const de = api.vue().de; A.retour(); if (de === 'sentier') A.reprendre(); };
  const motA = A.d_motive; A.d_motive = t => t === 'sentier' ? (S().pile.push({ n: 'eveil26', de: 'sentier' }), api.dessine()) : motA(t);

  /* ================= GUIDÉ : LES MAINS LIBRES, ET LE DOIGT QUI MONTRE ================= */
  /* prière et ablutions : on se met debout, on suit ; la suite vient toute seule */
  const TOUR = 11; const pasA = E.d_pas; E.d_pas = v => { const r = pasA(v); r.pied = r.pied.replace('<div class="d-cmd">', `<div class="d-cmd"><button data-a="libre26" class="li26 ${S().libre26 ? 'on' : ''}" aria-pressed="${!!S().libre26}">${ic('Main')}<b>Mains libres</b></button>`); return r; };
  A.libre26 = () => { const s = S(); s.libre26 = !s.libre26; s.tl26 = 0; api.dessine(); api.dire(s.libre26 ? 'La suite vient toute seule' : 'Tu avances toi-même'); };
  const vaA = A.d_va; A.d_va = i => { S().tl26 = 0; vaA(i); };
  api.TICK.push((dt, n) => { const s = S(); if (n !== 'd_pas' || !s?.libre26 || s.feuille || !api.q$('.li26')) return; if (api.q$('.gf.arret')) return; s.tl26 = (s.tl26 || 0) + dt; const b = api.q$('.pied .plein, .bas .plein, .deux .plein'); if (b) b.style.setProperty('--li', Math.min(1, s.tl26 / TOUR)); b?.classList.add('lib26'); if (s.tl26 >= TOUR) A.d_va(api.vue().i + 1); });
  /* personne ne touche depuis un moment : un doigt montre le bouton, une fois par écran, et s'en va dès qu'on touche */
  let calme = 0, montre = ''; const oust = () => { calme = 0; document.querySelectorAll('.doigt26').forEach(e => e.remove()); };
  addEventListener('pointerdown', oust, true); addEventListener('scroll', () => { calme = 0; }, true);
  api.TICK.push((dt, n) => { if (!['jour', 'sentier', 'd_ordre', 'd_pas'].includes(n) || S().feuille || S().libre26 || S().notif) { calme = 0; return; } if (n !== montre) { montre = n; calme = 0; } if (calme < 0) return; calme += dt; if (calme < 7) return; calme = -1e9; const b = [...api.boite.querySelectorAll('.plein')].at(-1); if (b) { if (getComputedStyle(b).position === 'static') b.style.position = 'relative'; b.insertAdjacentHTML('beforeend', `<span class="doigt26" aria-hidden="true">${ic('Doigt')}</span>`); } });

  /* ================= démonstrations ================= */
  const D = api.DEMO, ouvre = (n, f) => ['', () => { f?.(S()); S().pile = [{ n }]; }];
  D.v26famille = ouvre('famille'); D.v26sec = ouvre('famille', s => { s.vert26 = .02; s.bati26 = 0; s.seul26 = 1; });
  D.v26pluie = ouvre('famille', s => { s.sec26 = .02; s.but26 = .74; s.pluie26 = 'moi'; }); D.v26tous = ouvre('famille', s => { s.tous25 = true; s.pluie26 = 'tous'; });
  D.v26chez = ouvre('famille', s => { s.feuille = 'chez26/pere'; }); D.v26avec = ouvre('famille', s => { s.feuille = 'ensemble26'; });
  D.v26coran = ouvre('coran', s => { s.favs = [{ v: 7 + 254, nom: 'Al-Baqara 255' }, { n: 67, t: .3, nom: 'Al-Mulk', im: 'lac' }, { dua: 'p0.0.0', nom: 'Sommeil, courte' }]; }); D.v26verset = ouvre('coran', s => { s.favs.unshift({ v: 7 + 254, nom: 'Al-Baqara 255' }); setTimeout(() => { if (S() !== s) return; A.fav(0); A.g_v(261); }, 60); }); D.v26lire = ouvre('coran', s => { setTimeout(() => S() === s && A.fav(s.favs.length - 1), 60); });
  D.v26dua = ouvre('jour', () => setTimeout(() => A.d_sit('p0', 0), 60));
  D.v26jour = ouvre('jour'); D.v26eveil = ouvre('jour', s => { setTimeout(() => S() === s && A.d_motive('sentier'), 60); });
  D.v26trois = ouvre('jour', s => { setTimeout(() => { if (S() !== s || api.vue().n !== 'jour') return; s.notif = { i: 'Goutte', nom: 'Plus que trois lumières', t: 'Ta leçon peut faire tomber la pluie', a: 'reprendre' }; api.dessine(); }, 900); });
  D.v26priere = ['', () => { S().pile = [{ n: 'jour' }, { n: 'd_guide' }, { n: 'd_ordre', g: 'priere' }]; }]; D.v26ablutions = ['', () => { S().pile = [{ n: 'jour' }, { n: 'd_guide' }, { n: 'd_ordre', g: 'ablutions' }]; }];
  D.v26libre = ['', () => { S().libre26 = true; S().pile = [{ n: 'jour' }, { n: 'd_guide' }, { n: 'd_ordre', g: 'priere' }, { n: 'd_pas', g: 'priere', i: 0 }]; }];
  const preA = D.premier; if (preA) D.premier = [preA[0], () => { preA[1](); S().pile.push({ n: 'eveil26' }); }];
  D.v26cote = ouvre('jour', s => { setTimeout(() => S() === s && A.cote26('pere'), 60); }); D.v26amis = ouvre('famille', s => { X.vil().ou = 'amis'; });
});
(window.NEUFS_LOTS = window.NEUFS_LOTS || []).unshift(
  { v: 26, k: 'v26a', demo: 'v26priere', nom: 'La prière, corrigée', i: 'Mosquee', im: 'tapis', d: 'Genoux, pieds, mains, index, salut. Étapes 1, 2, 3.' },
  { v: 26, k: 'v26b', demo: 'v26ablutions', nom: 'Les ablutions, d’ici à là', i: 'd_eau', im: 'eau', d: 'L’eau montre d’où à où laver.' },
  { v: 26, k: 'v26c', demo: 'v26libre', nom: 'Mains libres', i: 'Main', im: 'tapis', d: 'Lève-toi et suis : la suite vient toute seule.' },
  { v: 26, k: 'v26d', demo: 'v26pluie', nom: 'Le village est une oasis', i: 'Palmier', im: 'dunes', d: 'Chaque leçon fait pleuvoir. Tout reverdit.' },
  { v: 26, k: 'v26e', demo: 'v26avec', nom: 'Qui apprend en ce moment', i: 'Gens', im: 'village', d: 'Vois-les avancer, assieds-toi à côté.' },
  { v: 26, k: 'v26f', demo: 'v26cote', nom: 'Apprendre à côté de Père', i: 'PlayFilled', im: 'maison', d: 'Deux lumières avancent ensemble.' },
  { v: 26, k: 'v26g', demo: 'v26trois', nom: 'Parmi les trois derniers', i: 'Bell', im: 'dunes', d: 'Un mot doux : ta leçon peut faire pleuvoir.' },
  { v: 26, k: 'v26h', demo: 'v25sentier', nom: 'La dune du sentier', i: 'Path', im: 'dunes', d: 'Une vraie dune, qui se déplace avec toi.' },
  { v: 26, k: 'v26i', demo: 'v26jour', nom: 'Ta maison s’allume', i: 'Sun', im: 'dunes', d: 'Doucement, sans saut d’image.' },
  { v: 26, k: 'v26j', demo: 'v26coran', nom: 'Un cœur partout', i: 'Heart', im: 'dunes-nuit', d: 'À écouter, à lire, à invoquer : un toucher.' },
  { v: 26, k: 'v26k', demo: 'v26eveil', nom: 'La pluie te donne envie', i: 'Goutte', im: 'dunes', d: 'Au premier lancement et avant un sentier.' },
);

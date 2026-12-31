/* Lot I (maquette 24) : un lieu vivant par menu (fonds24.js), la famille en village, un Coran qu'on reconnaît d'un coup d'œil, des compilations rangées, la question du soir à voix haute. */
(window.LOTS = window.LOTS || []).push(api => {
  const { E, F, A, ic, esc, img, nb, moi, anneau, min, bt, GENS, CARTES, COMPILATIONS } = api, V = window.Voyage, P = window.Paysages, S = () => api.S;
  const tpl = h => { const t = document.createElement('template'); t.innerHTML = h; return t; };
  const dore = (r, a, i, t) => { if (!S().son) r.pied = `<button class="plein dore" data-a="${a}">${ic(i)}${t}</button>`; return r; };
  const simple = s => s.normalize('NFD').replace(/[\u0300-\u036f\u02bf\u02be’'ʿ-]/g, '').toLowerCase();
  /* un petit monde : un paysage dans un rond, un signe dessus */
  const monde = (im, i, cl = '') => `<i class="monde ${cl}" ${img(im)}>${ic(i)}</i>`;

  /* ---------- la famille : un village. Une maison par personne, toujours à la même place, dans sa couleur ---------- */
  const PLUS = { gmere: ['Grand-mère', 'Fleur', '#c2558f'], gpere: ['Grand-père', 'Palmier', '#4f8f3e'], soeur: ['Sœur', 'Goutte', '#2596a8'], petit: ['Petit frère', 'Boussole', '#c98a1e'], onc: ['Oncle', 'Lanterne', '#a34a2c'], tan: ['Tante', 'Heart', '#c23f52'], cou: ['Cousin', 'Montee', '#5c6bc0'], cousi: ['Cousine', 'Star', '#a05fc4'], neveu: ['Neveu', 'Vague', '#2f8a78'], niece: ['Nièce', 'Plume', '#8c7a2c'], beau: ['Beau-frère', 'Tasse', '#7b5744'] };
  Object.assign(GENS, PLUS);
  const BASE = ['pere', 'mere', 'frere', 'moi'], GRANDE = ['gmere', 'gpere', 'pere', 'mere', 'moi', 'frere', 'soeur', 'petit', 'onc', 'tan', 'cou', 'cousi', 'neveu', 'niece', 'beau'];
  const allume = k => GENS[k] === undefined ? false : k in PLUS ? !['petit', 'cousi', 'beau'].includes(k) : k === 'ami' || k === 'cousine' ? true : !!window.FAM24.allumee(k);
  const vil = () => S().vil ||= { ou: 'famille', devant: [] };
  const dansF = () => S().sansGroupe ? ['mere', 'ami', 'cousine', 'voisin'] : S().grande ? GRANDE : BASE;
  const lieux = () => { const p = S().proches; return S().sansGroupe ? [] : [['famille', 'Famille', 'Home'], ...(p ? [['amis', 'Amis', 'Leaf'], ['loin', 'Cousins', 'Montee']] : [])]; };
  const gensDe = () => { const v = vil(), l = v.ou === 'famille' ? dansF() : S().proches[v.ou]; return [...v.devant.filter(k => l.includes(k)), ...l.filter(k => !v.devant.includes(k))]; };
  window.FAM24.horizon = () => dansF().filter(k => k !== 'moi').map(k => ({ c: GENS[k][2], on: allume(k) }));
  /* la vidéo que quelqu'un t'a envoyée : la dernière, une par personne */
  const envoi = k => vil().ou !== 'famille' ? undefined : api.devant().find(i => [].concat(api.recue(i).de)[0] === k);
  const FORMES = ['M6 72V38C6 20 20 13 32 2 44 13 58 20 58 38V72Z', 'M2 72V44C2 22 16 13 32 13S62 22 62 44V72Z', 'M7 72V32C7 13 19 5 32 5S57 13 57 32V72Z', 'M3 72V42C3 26 18 21 32 9 46 21 61 26 61 42V72Z'];
  let nm = 0;
  const maison = (k, i) => { const [, icone, c] = GENS[k], on = allume(k), id = 'm24' + (nm = (nm + 1) % 9999), f = FORMES[i % 4], r = envoi(k), film = r === undefined ? '' : img(api.recue(r).im);
    return `<span class="m24 ${on ? 'lit' : ''} ${film ? 'film' : ''}" style="--c:${c}"><svg viewBox="0 0 64 74" aria-hidden="true"><defs><linearGradient id="${id}a" x1=".1" y1="0" x2=".5" y2="1"><stop offset="0" style="stop-color:color-mix(in srgb,var(--c) 70%,#ffd9a0)"/><stop offset="1" style="stop-color:color-mix(in srgb,var(--c) 92%,#5a2f63)"/></linearGradient><linearGradient id="${id}b" x1="0" y1="0" x2="0" y2="1"><stop offset="0" style="stop-color:color-mix(in srgb,var(--c) 66%,#241a4c)"/><stop offset="1" style="stop-color:color-mix(in srgb,var(--c) 46%,#1a1440)"/></linearGradient><linearGradient id="${id}c" x1="1" y1="0" x2=".2" y2=".9"><stop offset="0" stop-color="#fff0cf"/><stop offset=".6" stop-color="#ffd9a0" stop-opacity=".35"/><stop offset="1" stop-color="#ffd9a0" stop-opacity="0"/></linearGradient><clipPath id="${id}"><path d="${f}"/></clipPath></defs><path d="${f}" fill="url(#${id}b)"/><g clip-path="url(#${id})"><path d="M32 0C25 17 45 23 41 40S33 60 41 76H70V0Z" fill="url(#${id}a)"/></g><path d="${f}" fill="none" stroke="url(#${id}c)" stroke-width="1.6"/></svg>${film ? `<i class="ec" ${film}>${ic('PlayFilled')}</i>` : ''}<i class="qui">${ic(icone)}</i>${api.S.nonLu[k] ? '<u></u>' : ''}</span>`; };
  /* les rangs, du plus près au plus loin : trois ou quatre maisons par rang, les plus loin plus petites */
  const rangs = n => n <= 3 ? [n] : n === 4 ? [2, 2] : n <= 6 ? [3, n - 3] : n <= 8 ? [4, n - 4] : n <= 9 ? [3, 3, 3] : n <= 12 ? (n === 10 ? [3, 3, 4] : n === 11 ? [3, 4, 4] : [4, 4, 4]) : [...(n <= 15 ? [3] : [4]), ...Array(Math.ceil((n - (n <= 15 ? 3 : 4)) / 4)).fill(4)];
  const TAILLE = [[132], [126, 108], [92, 80, 70], [70, 60, 54, 48]];
  const TEINTE = [['#f2956f', '#7d4676', '#3a2b61'], ['#e78a78', '#7b4b80', '#443268'], ['#d98a8c', '#7a568c', '#54407a'], ['#cf8f9c', '#806296', '#66508a']];
  const crete = (x, k) => 26 + 9 * Math.sin(x / 58 + k * 1.9) + 5 * Math.sin(x / 31 + k);
  const village = () => { const l = gensDe(), R = rangs(l.length), T = TAILLE[Math.min(R.length, 4) - 1]; let p = 0;
    const blocs = R.map((n, k) => { const g = l.slice(p, p + n), i0 = p; p += n; const h = T[Math.min(k, T.length - 1)], c = TEINTE[Math.min(k, 3)], pt = Array.from({ length: 61 }, (_, i) => `${i * 6} ${crete(i * 6, k).toFixed(1)}`), om = pt.map(q => { const [x, y] = q.split(' '); return `${x} ${(+y + 14 + 11 * Math.sin(x / 47 + k * 2.3)).toFixed(1)}`; });
      return `<div class="r24" style="--h:${h}px"><svg class="s24" viewBox="0 0 360 200" preserveAspectRatio="none" aria-hidden="true"><defs><linearGradient id="s24${k}" x1="0" y1="0" x2="0" y2="1"><stop offset=".06" stop-color="${c[0]}"/><stop offset=".6" stop-color="${c[1]}"/></linearGradient><linearGradient id="t24${k}" x1="0" y1="0" x2="0" y2="1"><stop offset=".1" stop-color="${c[1]}"/><stop offset=".7" stop-color="${c[2]}"/></linearGradient></defs><path d="M0 200L${pt.join('L')}L360 200Z" fill="url(#s24${k})"/><path d="M0 200L${om.join('L')}L360 200Z" fill="url(#t24${k})"/><path d="M${pt.join('L')}" fill="none" stroke="#ffe3b4" stroke-opacity=".55" stroke-width="1.4" vector-effect="non-scaling-stroke"/></svg>${g.map((q, i) => { const x = 360 * (i + .5) / n, r = envoi(q); return `<button class="h24" style="--dy:${(crete(x, k) - 26).toFixed(1)}px" data-a="${q === 'moi' ? 'feuille:icone' : 'va:conv:' + q}" aria-label="${q === 'moi' ? 'Ta maison' : 'Chez ' + GENS[q][0]}${r === undefined ? '' : ', t’a envoyé une vidéo'}${allume(q) ? ', leçon faite aujourd’hui' : ''}">${maison(q, i0 + i)}<b>${GENS[q][0]}</b></button>`; }).join('')}</div>`; });
    return `<div class="v24 n${Math.min(R.length, 4)}">${blocs.reverse().join('')}</div>`; };
  const famAvant = E.famille;
  E.famille = v => { const s = S(); famAvant(v); for (const k of Object.keys(PLUS)) s.msgs[k] ||= []; const L = lieux(), w = vil(), fam = w.ou === 'famille' && !s.sansGroupe, gr = { amis: 'gamis', loin: 'gcousins' }[w.ou];
    const rs = fam ? api.devant() : [], f = rs.length ? api.recue(rs[0]) : null;
    const tuile = (a, im, i, t, n) => `<button data-a="${a}">${monde(im, i)}<b>${t}</b>${n ? `<u>${n}</u>` : ''}</button>`;
    const bas = fam ? `<div class="e24">${tuile('va:conv:famille', 'maison', 'Chat', 'Tous ensemble', s.nonLu.famille)}${tuile('soir:ouvre', 'dunes-nuit', s.soir.fait ? 'Check' : 'Bulle', 'Question du soir')}${tuile('va:ens', 'lac-rose', 'Films', 'Vidéo de la semaine')}</div>` : gr ? `<div class="e24">${tuile('va:conv:' + gr, 'maison', 'Chat', GENS[gr][0])}</div>` : '';
    const r = { scene: 'dunes', type: 'rien', cl: 'fam24', corps: `<header class="tete"><h1>${s.sansGroupe ? 'Mes proches' : L.length > 1 ? '' : 'Famille'}</h1>${L.length > 1 ? `<nav class="l24" aria-label="Quel village">${L.map(x => `<button data-a="lieu24:${x[0]}" class="${w.ou === x[0] ? 'on' : ''}" aria-pressed="${w.ou === x[0]}">${ic(x[2])}${x[1]}</button>`).join('')}</nav>` : ''}<span class="droite">${bt(w.ou === 'famille' && !s.sansGroupe ? 'feuille:inviter' : 'feuille:ajouter', 'Ajout', 'Ajouter quelqu’un', 'verre')}</span></header>${gensDe().length > 4 ? `<button class="dv24" data-a="feuille:devant24">${ic('Up')}Qui est devant ?</button>` : ''}${village()}${bas}` };
    if (!f || s.son) return r; const q = [].concat(f.de)[0]; r.pied = `<button class="plein dore env24" data-a="recu:${rs[0]}">${moi(q, 'mini1')}<span>De ${GENS[q][0]}<small>${esc(f.t0)}</small></span>${ic('PlayFilled')}</button>`; return r; };
  A.lieu24 = k => { vil().ou = k; api.dessine(); };
  /* qui est devant : un toucher, et sa maison vient au premier rang, en grand */
  F.devant24 = () => { const d = vil().devant, l = vil().ou === 'famille' ? dansF() : S().proches[vil().ou]; return `<h2>Qui veux-tu devant ?</h2><p>Leur maison vient au premier rang.</p><div class="d24">${l.map(k => `<button data-a="devant24:${k}" class="${d.includes(k) ? 'on' : ''}" aria-pressed="${d.includes(k)}">${moi(k, 'gd')}${d.includes(k) ? `<em>${ic('Check')}</em>` : ''}<b>${GENS[k][0]}</b></button>`).join('')}</div><button class="plein" data-a="feuille:">${ic('Check')}C’est bon</button>`; };
  A.devant24 = k => { const d = vil().devant, i = d.indexOf(k); if (i >= 0) d.splice(i, 1); else if (d.length < 4) d.push(k); else return api.dire('Quatre au plus'); api.dessine(); };
  Object.assign(api.NOMF, { devant24: 'Qui est devant', sourates24: 'Trouver une sourate' });
  /* chez quelqu'un : ce qu'il t'a envoyé d'abord, en grand ; dessous, vos messages */
  const convAvant = E.conv;
  E.conv = v => { const r = convAvant(v), w = vil().ou; vil().ou = 'famille'; const k = envoi(v.id); vil().ou = w; if (k === undefined) return r; const x = api.recue(k); r.cl += ' chez24'; r.bas = false; r.corps = `<button class="c24" data-a="recu:${k}" ${img(x.im)}><span class="d">${moi(v.id)}Pour toi, de ${GENS[v.id][0]}</span><span class="rp">${ic('PlayFilled')}</span><b>${nb(x.t0)}<small>${min(x.d)}</small></b></button>` + r.corps; return r; };

  /* ---------- le Coran ---------- */
  /* « par cœur » : un cœur de sable, sa face au soleil, le livre au milieu. Les invocations : deux mains ouvertes, entre le jour et la nuit */
  const COEUR = '<svg viewBox="0 0 120 104" class="art24" aria-hidden="true"><defs><linearGradient id="ca" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#ffd7a0"/><stop offset=".55" stop-color="#f09070"/><stop offset="1" stop-color="#b9557c"/></linearGradient><linearGradient id="cb" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#7a4b86"/><stop offset="1" stop-color="#3f2c66"/></linearGradient><clipPath id="cc"><path d="M60 100C24 74 8 56 8 34 8 16 21 6 35 6c11 0 20 6 25 15C65 12 74 6 85 6c14 0 27 10 27 28 0 22-16 40-52 66z"/></clipPath><radialGradient id="cd"><stop offset="0" stop-color="#fff3d2"/><stop offset=".5" stop-color="#ffd58c" stop-opacity=".5"/><stop offset="1" stop-color="#ffd58c" stop-opacity="0"/></radialGradient></defs><g clip-path="url(#cc)"><path d="M0 0h120v104H0z" fill="url(#ca)"/><path d="M60 21C50 40 78 48 64 70S52 90 60 104H-4V60C10 50 0 40 20 40S50 36 60 21z" fill="url(#cb)"/></g><path d="M60 100C24 74 8 56 8 34 8 16 21 6 35 6c11 0 20 6 25 15C65 12 74 6 85 6c14 0 27 10 27 28 0 22-16 40-52 66z" fill="none" stroke="#ffe9c4" stroke-opacity=".7" stroke-width="1.6"/><circle cx="60" cy="50" r="38" fill="url(#cd)"/><path d="M60 40c-8-6-18-7-27-4v29c9-3 19-2 27 4 8-6 18-7 27-4V36c-9-3-19-2-27 4z" fill="#fffaf0"/><path d="M60 40v29" stroke="#d9a35c" stroke-width="2"/><path d="M39 44c5-1 10 0 15 3M39 51c5-1 10 0 15 3M39 58c5-1 10 0 15 3M81 44c-5-1-10 0-15 3M81 51c-5-1-10 0-15 3M81 58c-5-1-10 0-15 3" fill="none" stroke="#c9b48f" stroke-width="1.8" stroke-linecap="round"/></svg>';
  const coranAvant = E.coran;
  E.coran = v => { const r = coranAvant(v), t = tpl(r.corps), c = t.content, corps = c.querySelector('.corps'), g = [...c.querySelectorAll('.g-sourates')]; if (!corps || !g.length) return r;
    const favs = S().favs.map((f, k) => `<button data-a="fav:${k}" ${img(f.z ? 'dunes' : 'monts')}>${ic('Heart')}<b>${esc(f.nom)}</b></button>`).join('');
    const suite = [...g[0].parentNode.children].filter(x => x.matches('.g-titre,.g-sourates')).map(x => x.outerHTML).join('');
    corps.innerHTML = `<div class="k24"><button class="pc24" data-a="d_hifz" ${img('dunes-nuit')}>${COEUR}<b>Par cœur</b></button><div class="iv24"><button data-a="d_invoc" ${img('mer')}>${ic('Dua')}<b>Invocations</b></button><span><button data-a="zikr:matin" ${img('village')}>${ic('Sun')}Matin</button><button data-a="zikr:soir" ${img('lac')}>${ic('Crescent')}Soir</button></span></div></div>
      <section class="fv24"><h2>${ic('Heart')}Tes passages favoris</h2><div>${favs}<button class="aj" data-a="dire:Pendant l’écoute, touche le cœur : le passage vient ici">${ic('Ajout')}<b>Ajouter</b></button></div></section>
      <button class="tr24" data-a="feuille:sourates24">${ic('Search')}<b>Trouver une sourate</b><small>nom ou numéro</small></button>
      <button class="en24" data-a="d_motive:coran"><i ${img('route')}>${ic('PlayFilled')}</i><span><b>Envie d’apprendre ?</b><small>Un savant t’encourage, en une minute</small></span></button>${suite}`;
    r.corps = t.innerHTML; r.cl = (r.cl || '') + ' coran24'; return r; };
  const nomS = n => SOURATES[n - 1][1];
  const lSour = q => { const m = simple(q).replace(/\s+/g, ''), ch = m.replace(/^(al|an|ar|as|at|az|ad|ash|adh)/, ''), n = /^\d+$/.test(m) ? +m : 0, brut = q.replace(/[\u064b-\u0652\u0670]/g, '').trim();
    const rec = [S().c.n, 18, 36, 67, 112].filter((x, i, a) => a.indexOf(x) === i), l = !m ? rec : SOURATES.map((_, i) => i + 1).filter(i => n ? String(i).startsWith(m) : simple(nomS(i)).replace(/\s+/g, '').includes(ch || m) || /[\u0600-\u06ff]/.test(brut) && SOURATES[i - 1][0].replace(/[\u064b-\u0652\u0670]/g, '').includes(brut));
    if (n) l.sort((a, b) => (b === n) - (a === n)); return l.slice(0, 12).map(i => `<button data-a="g_lire:${i}"><em>${i}</em><b>${esc(nomS(i))}</b><span class="ar" lang="ar">${SOURATES[i - 1][0]}</span></button>`).join('') || '<p>Rien à ce nom. Essaie le début du nom, ou son numéro.</p>'; };
  F.sourates24 = () => `<label class="champ ch24">${ic('Search')}<input id="q24" placeholder="Nom ou numéro" autocomplete="off" enterkeyhint="go"></label><div class="ls24">${lSour('')}</div>`;
  document.addEventListener('input', e => { if (e.target.id === 'q24') e.target.closest('.feuille').querySelector('.ls24').innerHTML = lSour(e.target.value); });
  const lireAvant = A.g_lire; A.g_lire = (...x) => { if (S().feuille === 'sourates24') S().feuille = null; return lireAvant(...x); };
  document.addEventListener('ecran', () => { if (S().feuille === 'sourates24') api.q$('#q24')?.focus({ preventScroll: true }); });

  /* ---------- explorer : tout sur un écran ---------- */
  const SUJ = [['dunes', 'Mosquee'], ['eau', 'Goutte'], ['monts', 'Star'], ['plume', 'Arabic'], ['dattes', 'Palmier'], ['livres', 'Book']];
  const TH = { PRAYER: ['Prière', 'dunes', 'Mosquee'], ARABIC: ['Arabe', 'plume', 'Arabic'], AQIDA: ['Croyance', 'monts', 'Star'], HEREAFTER: ['Croyance', 'monts', 'Star'], HADITH: ['Hadiths', 'livres', 'Book'], FASTING: ['Jeûne', 'dattes', 'Palmier'], HAJJ: ['Hajj', 'route', 'Boussole'], WOMEN: ['Femmes', 'lac-rose', 'Fleur'], FIQH: ['Vivre', 'the', 'Scale'], TAFSIR: ['Coran', 'dunes-nuit', 'OpenBook'] };
  const explAvant = E.explorer;
  E.explorer = v => { const r = explAvant(v); if (S().sujet !== null || S().q) return r; const t = tpl(r.corps), c = t.content;
    const e = c.querySelector('.c-entrees'); if (e) e.innerHTML = [...e.children].map((b, i) => `<button data-a="${b.dataset.a}">${monde(['eau', 'lac', 'route', 'dattes'][i], ['Shorts', 'Tasse', 'OpenBook', 'Mic'][i])}<b>${b.querySelector('b').textContent}</b><small>${['3 min max', 'Écouter', 'Jusqu’à 1 h', 'En arabe'][i]}</small></button>`).join('');
    const tu = c.querySelector('.tuiles'); if (tu) { tu.classList.add('tu24'); [...tu.children].forEach((b, k) => { b.style.backgroundImage = `url(img/${SUJ[k][0]}.webp)`; b.insertAdjacentHTML('afterbegin', ic(SUJ[k][1])); }); }
    c.querySelectorAll('.defile .compil').forEach(b => { const x = COMPILATIONS.find(x => 'compil:' + x.id === b.dataset.a), h = TH[x.sujet]; b.style.backgroundImage = `url(img/${h[1]}.webp)`; b.classList.add('cp24'); b.querySelector('.etq').innerHTML = ic(h[2]) + h[0]; b.querySelector('small').textContent = min(x.ex.reduce((a, y) => a + y[1], 0)) + ' · ' + b.querySelector('small').textContent; });
    r.corps = t.innerHTML; r.cl = (r.cl || '') + ' expl24'; return r; };

  /* ---------- les compilations : rangées par sujet ; sous l'arabe, chacune dit ce qu'elle a de différent ---------- */
  const AR = { 'arabe-3': ['Pourquoi l’apprendre ?', 'Heart'], 'arabe-4': ['Par où commencer ?', 'Path'], 'arabe-1': ['Conseils pour l’apprendre', 'Star'], 'arabe-2': ['Le pratiquer', 'Chat'], 'arabe-5': ['Exercices et correction', 'Pen'] };
  E.compils = () => { const f = S().comp24 || 'Tout', noms = [...new Set(COMPILATIONS.map(c => TH[c.sujet][0]))].sort((a, b) => (b === 'Arabe') - (a === 'Arabe')), th = n => Object.values(TH).find(x => x[0] === n);
    const l = noms.filter(n => f === 'Tout' || n === f).map(n => { const h = th(n), cs = COMPILATIONS.filter(c => TH[c.sujet][0] === n); if (n === 'Arabe') { const o = Object.keys(AR); cs.sort((a, b) => o.indexOf(a.id) - o.indexOf(b.id)); }
      return `<section><h2>${ic(h[2])}${n}</h2>${cs.map(c => { const [t, i] = AR[c.id] || [c.t, h[2]]; return `<button class="ci24" data-a="compil:${c.id}">${monde(AR[c.id] ? ['dattes', 'route', 'plume', 'the', 'livres'][Object.keys(AR).indexOf(c.id)] : h[1], i)}<span><b>${nb(t)}</b><small>${min(c.ex.reduce((a, x) => a + x[1], 0))} · ${new Set(c.ex.map(x => x[0])).size} savants</small></span>${ic('PlayFilled')}</button>`; }).join('')}</section>`; }).join('');
    return { scene: 'mer', type: 'rien', seul: 1, cl: 'comp24', corps: `<header class="tete">${api.retour}<h1>Compilations</h1></header><nav class="ft24">${['Tout', ...noms].map(n => `<button data-a="comp24:${n}" class="${n === f ? 'on' : ''}" aria-pressed="${n === f}">${n === 'Tout' ? monde('mer', 'Films') : monde(th(n)[1], th(n)[2])}<b>${n}</b></button>`).join('')}</nav><div class="cl24">${l}</div>` }; };
  A.comp24 = n => { S().comp24 = n; const x = api.q$('.ft24').scrollLeft; api.dessine(); const e = api.q$('.ft24'); e.scrollLeft = x; };

  /* ---------- la question du soir : l'un répond à voix haute, les autres disent s'ils savaient ---------- */
  const Q24 = [2, 4], jeu = () => S().jeu ||= { l: [], t: null }, table = () => { const l = dansF().filter(k => !S().absents?.has(k)); return l.length ? l : ['moi']; };
  const repond = () => { const o = S().soir; if (!table().includes(o.rep)) { const l = table(); o.rep = l[(l.indexOf('moi') + 1 + o.n) % l.length]; } return o.rep; };
  const dequi = k => k === 'moi' ? 'Tu réponds' : GENS[k][0] + ' répond';
  E.soir = () => { const o = S().soir, j = jeu(), c = CARTES[Q24[o.n % 2]], q = repond(), nl = j.l.reduce((a, x) => a + x.length, 0) + (o.vu ? o.qui.size : 0);
    const haut = `<header class="tete">${bt('retour', 'Close', 'Fermer')}<span class="barres">${Q24.map((_, i) => `<i class="${i <= o.n || o.fin ? 'on' : ''}"></i>`).join('')}</span>${bt('dire:La question, lue à voix haute. Maquette, sans son', 'Sound', 'Lire la question à voix haute')}</header>`;
    const base = { scene: 'dunes-nuit', type: 'plein', cl: 'soir24', seul: 1 };
    if (o.fin) return { ...base, corps: `${haut}<div class="q24 fin"><div class="lu24">${j.l.flat().map((k, i) => `<i style="--c:${GENS[k][2]};--t:${i * .07}s">${ic(GENS[k][1])}</i>`).join('')}</div><h1>${nl ? nl + (nl > 1 ? ' lumières' : ' lumière') + ' ce soir' : 'À demain'}</h1><p>Ce que vous avez oublié revient demain.</p></div>`, pied: `<button class="plein" data-a="soir:fin">${ic('Check')}Bonne nuit</button>` };
    const gens = (l, a, on) => `<div class="g24 ${l.length > 8 ? 'nb' : ''}">${l.map(k => `<button data-a="${a}:${k}" class="${on(k) ? 'on' : ''}" aria-pressed="${!!on(k)}">${moi(k, 'gd')}<b>${GENS[k][0]}</b></button>`).join('')}</div>`;
    return { ...base, corps: `${haut}<div class="q24"><small class="vu24">${ic('Path')}Vu dans vos sentiers</small><h1>${c.q}</h1>${o.vu ? `<div class="r24a"><p>${c.r}</p><div class="ar" lang="ar">${c.a}</div><small>${c.s}</small></div><h2>Qui le savait ?</h2>${gens(table(), 'soir:qui', k => o.qui.has(k))}`
      : j.t ? `<div class="sablier s24b" id="sablier" role="timer"><svg viewBox="0 0 100 100" aria-hidden="true"><circle cx="50" cy="50" r="46"/><circle class="s1" cx="50" cy="50" r="46" pathLength="100"/></svg>${moi(q, 'tgd')}<b>${Math.ceil(j.t.r)}</b></div><h2>${dequi(q)}${q === 'moi' ? '' : ''}, à voix haute</h2>`
      : `<h2>Qui répond ?</h2>${gens(table(), 'soir:rep', k => k === q)}`}</div>`,
      pied: o.vu ? `<button class="plein" data-a="soir:suite">${ic(o.n ? 'Check' : 'Right')}${o.n ? 'Finir' : 'Question suivante'}</button>` : j.t ? `<button class="plein" data-a="soir:voir">${ic('Eye')}Voir la réponse</button>` : `<button class="plein" data-a="soir:va">${ic('Mic')}${dequi(q)}</button>` }; };
  const soirA = A.soir;
  A.soir = (x, k) => { const s = S(), o = s.soir; if (x === 'rep') { o.rep = k; return api.dessine(); } if (x === 'voir') { o.vu = true; jeu().t = null; return api.dessine(); }
    if (x === 'suite') { jeu().l.push([...o.qui]); const c = Q24[o.n], non = table().filter(g => !o.qui.has(g)); if (non.includes('moi')) s.sus.delete(c); o.qui = new Set(); o.vu = false; const dit = o.rep; o.rep = null; if (!o.n) { o.n = 1; const l = table(); o.rep = l[(l.indexOf(dit) + 1) % l.length]; } else o.fin = true; return api.dessine(); }
    return soirA(x, k); };

  /* ---------- un lieu vivant par écran ; l'écran d'avant s'efface pendant que le suivant naît ---------- */
  const LIEU = { coran: 'dunes-nuit', explorer: 'mer-aube', famille: 'grandes', compils: 'mer', soir: 'dunes-aurore', recues: 'mer-soir', ens: 'mer-soir', conv: 'grandes-nuit', d_hifz: 'dunes-nuit', d_invoc: 'mer-aube', zikr: 'mer-soir', lecteurcoran: 'dunes-aurore', d_guide: 'mer-aube', d_ordre: 'grandes-nuit', d_pas: 'grandes-nuit' };
  let vuV = false;
  for (const [n, l] of Object.entries(LIEU)) if (E[n]) { const avant = E[n]; E[n] = v => { const r = avant(v), ap = r.apres; r.cl = (r.cl || '') + ' pay pay-' + n; r.apres = z => { const app = api.boite.querySelector('.app'), lieu = n === 'zikr' ? S().z?.q === 'matin' ? 'grandes-matin' : 'mer-nuit' : l; P.sur(app, lieu, vuV ? V.toile : null); vuV = false; ap?.(z); }; return r; }; }
  const jourAvant = E.jour;
  E.jour = v => { const r = jourAvant(v), ap = r.apres, t = tpl(r.corps), s = t.content.querySelector('.siens');
    if (s) { const l = ['moi', ...dansF().filter(k => k !== 'moi')], m = l.length > 6 ? 5 : l.length; s.innerHTML = l.slice(0, m).map(g => { const on = g === 'moi' || allume(g); return `<button class="${on ? 'lit' : ''}" data-a="${g === 'moi' ? 'feuille:profil' : 'va:conv:' + g}" aria-label="${GENS[g][0]}${on ? ', leçon faite' : ''}">${moi(g)}</button>`; }).join('') + (l.length > m ? `<button data-a="onglet:famille" class="lit" aria-label="Et ${l.length - m} autres"><span class="moi" style="--c:#ffffff2e">+${l.length - m}</span></button>` : ''); r.corps = t.innerHTML; }
    r.apres = z => { const app = api.boite.querySelector('.app'), de = !P.toile.hidden && P.toile.isConnected; ap?.(z); vuV = true; if (de) { P.fondu(app, P.toile); P.montre(false); } }; return r; };
  document.addEventListener('ecran', e => { if (!api.boite?.contains(e.target)) return; const n = api.vue().n; if (!LIEU[n]) P.montre(false); P.prepare(() => api.boite?.querySelector('.app'), [LIEU.coran, LIEU.explorer, LIEU.famille]); if (n !== 'jour' && !LIEU[n]) vuV = false; });

  /* ---------- démonstrations ---------- */
  const D = api.DEMO, ouvre = (n, f) => ['', () => { f?.(S()); S().pile = [{ n }]; }];
  D.v24famille = ouvre('famille'); D.v24grande = ouvre('famille', s => { s.grande = true; }); D.v24seuls = ouvre('famille', s => { s.sansGroupe = true; });
  D.v24loin = ['', () => { const s = S(); s.grande = true; s.faits.fond = 3; s.leconJour = true; s.cam = 1; CARTES.forEach((_, i) => s.sus.add(i)); }];
  D.v24coran = ouvre('coran'); D.v24explorer = ouvre('explorer'); D.v24compils = ['', () => { S().pile = [{ n: 'explorer' }, { n: 'compils' }]; }]; D.v24soir = ['', () => { S().pile = [{ n: 'famille' }]; A.soir('ouvre'); }]; D.v24priere = ['', () => { S().pile = [{ n: 'explorer' }]; A.d_guide('priere', 3); }];
});
(window.NEUFS_LOTS = window.NEUFS_LOTS || []).unshift(
  { v: 24, k: 'v24a', demo: 'calmelecon', nom: 'Les mots s’allument tout de suite', i: 'Text', im: 'mer', d: 'Plus rien ne monte. Tu peux lire en avance.' },
  { v: 24, k: 'v24b', demo: 'v24famille', nom: 'Ta famille, un village', i: 'Home', im: 'dunes', d: 'La vidéo est dans la maison de celui qui l’envoie.' },
  { v: 24, k: 'v24c', demo: 'v24grande', nom: 'Une famille de 15', i: 'Gens', im: 'village', d: 'Tous sur un écran. Tu choisis qui est devant.' },
  { v: 24, k: 'v24d', demo: 'v24seuls', nom: 'Sans groupe, juste tes proches', i: 'Leaf', im: 'maison', d: 'Le même village, avec tes contacts.' },
  { v: 24, k: 'v24e', demo: 'v24loin', nom: 'Leurs sommets, au loin', i: 'Montee', im: 'dunes-nuit', d: 'Chacun sa couleur, allumé s’il a appris aujourd’hui.' },
  { v: 24, k: 'v24f', demo: 'v24coran', nom: 'Coran', i: 'OpenBook', im: 'dunes-nuit', d: 'Par cœur, invocations, favoris. Trouve une sourate en un mot.' },
  { v: 24, k: 'v24g', demo: 'v24explorer', nom: 'Explorer, en un écran', i: 'Search', im: 'mer', d: 'Tes paysages sont devenus les icônes.' },
  { v: 24, k: 'v24h', demo: 'v24compils', nom: 'Choisir une compilation', i: 'Films', im: 'plume', d: 'Par sujet. Les cinq sur l’arabe ne se ressemblent plus.' },
  { v: 24, k: 'v24i', demo: 'shorts', nom: 'Shorts de 3 minutes', i: 'Shorts', im: 'eau', d: 'Un passage d’une longue leçon. Le trait montre où il est.' },
  { v: 24, k: 'v24j', demo: 'v24soir', nom: 'La question du soir', i: 'Bulle', im: 'monts', d: 'L’un répond à voix haute, les autres disent s’ils savaient.' },
  { v: 24, k: 'v24k', demo: 'v24priere', nom: 'Les gestes de la prière', i: 'Mosquee', im: 'route', d: 'Redessinés dans la lumière de tes dunes.' },
);

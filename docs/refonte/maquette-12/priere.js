/* Les alertes de prière (maquette 16), dans la liste des prières : on touche une prière, on règle la sienne.
   Une glissière de -30 à +30 min, trois sons (aucun, doux, adhan). Heures d'exemple ; rien ne sonne vraiment, sauf les sons doux fabriqués ici. */
(window.NEUFS_LOTS = window.NEUFS_LOTS || []).push(
  { v: 16, k: 'p-alertes', nom: 'Chaque prière te prévient', i: 'Bell', im: 'village', d: 'Touche une prière, puis glisse.' },
  { v: 16, k: 'p-gestes', nom: 'La prière en mouvement', i: 'Mosquee', im: 'eau', d: 'Le dessin bouge. Touche une image pour l’arrêter.' },
);
(window.LOTS = window.LOTS || []).push(api => {
  const { E, F, A, DEMO, TICK, NOMF, PLUS, PRIERES, prochaine, reste, hm, ic, lie } = api;
  Object.assign(PLUS, {
    p_muet: '<path d="M6 9.500a6 6 0 0 1 9.800-4.600M18 11c0 4 1.500 5 2 6H8M6 11.500C6 15 4.500 16 4 17h1M10 20.500h4M4 3.500l16.500 17"/>',
    p_doux: '<path d="M9.500 17.500V6l9-2v11"/><circle cx="7" cy="17.500" r="2.500"/><circle cx="16" cy="15" r="2.500"/>',
    p_adhan: '<path d="M9 21V11h6v10M8 11h8M10 11V7.500h4V11M10 7.500c0-2 2-2.500 2-4.500 0 2 2 2.500 2 4.500M6.500 21h11M4 8.500c-1 1.500-1 3.500 0 5M20 8.500c1 1.500 1 3.500 0 5"/>',
  });
  const S = () => api.S, MAXI = 30, DOUX = ['Goutte', 'Brise', 'Bois'];
  const P = () => S().pri ||= { ici: null, l: PRIERES.map(() => ({ on: S().opt.priere, d: -10, son: 'doux', doux: 0 })) };
  const quand = d => d ? `${Math.abs(d)} min ${d < 0 ? 'avant' : 'après'}` : 'À l’heure';
  const sonne = i => hm((PRIERES[i][1] + P().l[i].d + 1440) % 1440);
  const resume = x => x.on ? x.son === 'adhan' && x.d ? (x.d < 0 ? `${quand(x.d)}, puis adhan` : `Adhan, puis ${quand(x.d)}`) : `${quand(x.d)}${x.son === 'adhan' ? ' · adhan' : x.son === 'rien' ? ' · sans son' : ''}` : 'Coupée';
  /* « depuis » et « dans » : des faits d'horloge, jamais un avis sur le temps permis pour prier */
  const etat = i => { const p = prochaine(); return i === p.k ? `<em>dans ${reste(p.r)}</em>` : ''; };
  const dit = i => { const x = P().l[i], n = PRIERES[i][0]; return x.d < 0 ? `${n} dans ${-x.d} min` : x.d ? `${n}, depuis ${x.d} min` : `${n}, c’est l’heure`; };
  const regle = i => { const x = P().l[i]; return `<div class="p-regle ${x.d < 0 ? 'av' : x.d ? 'ap' : ''}" style="--p:${(x.d + MAXI) / MAXI / 2}">
      <div class="p-dit"><b id="p-quand">${quand(x.d)}</b><small id="p-msg">${sonne(i)} · « ${dit(i)} »</small></div>
      <div class="p-piste"><i></i><u></u><input id="p-min" type="range" min="${-MAXI}" max="${MAXI}" step="5" value="${x.d}" data-i="${i}" aria-label="Quand te prévenir pour ${PRIERES[i][0]}" aria-valuetext="${quand(x.d)}"></div>
      <div class="p-rep" aria-hidden="true"><span>Avant</span><span>L’heure</span><span>Après</span></div>
      <div class="p-sons" role="group" aria-label="Son">${[['rien', 'p_muet', 'Sans son'], ['doux', 'p_doux', x.son === 'doux' ? DOUX[x.doux] : 'Son doux'], ['adhan', 'p_adhan', 'Adhan']].map(s => `<button data-a="p_son:${i}:${s[0]}" class="${x.son === s[0] ? 'on' : ''}" aria-pressed="${x.son === s[0]}">${ic(s[1])}<b>${s[2]}</b></button>`).join('')}</div>
      ${x.son === 'adhan' ? `<small class="p-note">${lie(`L’adhan sonne à l’heure : ${hm(PRIERES[i][1])}.`)}</small>` : x.son === 'doux' ? '<small class="p-note">Touche encore pour changer de son.</small>' : ''}
      <button class="p-tous" data-a="p_tous:${i}">${ic('Layers')}Pareil pour les cinq</button></div>`; };
  F.f_heures = () => { const k = prochaine().k, o = P().ici; requestAnimationFrame(montre); return `<h2>Les prières <em class="c-ex">Exemple</em></h2><ul class="p-liste" data-k="${k}">${PRIERES.map((x, i) => { const a = P().l[i]; return `<li class="${i === k ? 'ici' : ''} ${i === o ? 'ouv' : ''}"><div><button class="p-nom" data-a="p_touche:${i}" aria-expanded="${i === o}"><span><b>${x[0]}</b><small>${resume(a)}</small></span><span class="p-h"><b>${hm(x[1])}</b>${etat(i)}</span></button><button class="p-cloche ${a.on ? 'on' : ''}" data-a="p_cloche:${i}" role="switch" aria-checked="${a.on}" aria-label="Me prévenir pour ${x[0]}">${ic(a.on ? 'Bell' : 'p_muet')}</button></div>${i === o ? regle(i) : ''}</li>`; }).join('')}</ul>
    <p class="f-source">${ic('Mosquee')}<span>L’heure vient du calendrier de la mosquée, sinon du pays, sinon calculée.</span></p>
    <button class="pale" data-a="d_guide">${ic('Path')}Apprendre à prier</button>`; };
  F.f_notif = F.f_heures;
  /* à l'ouverture, la glissière est à l'écran */
  const montre = () => { const g = api.q$('.p-liste li.ouv .p-piste'), f = g?.closest('.feuille'); if (!f) return; const li = g.closest('li'), bas = li.querySelector('.p-sons').getBoundingClientRect().bottom + 6 - f.getBoundingClientRect().bottom; if (bas > 0) f.scrollTop += Math.min(bas, li.getBoundingClientRect().top - f.getBoundingClientRect().top); };
  const redit = () => { S().opt.priere = P().l.some(x => x.on); api.dessine(); };
  /* on touche Maghrib : c'est Maghrib qui s'ouvre */
  A.p_ouvre = i => { P().ici = i === undefined || i === '' ? null : +i; S().feuille = 'f_heures'; api.dessine(); api.q$('.p-liste li.ouv')?.scrollIntoView({ block: 'nearest' }); };
  A.p_touche = i => { const p = P(); p.ici = p.ici === +i ? null : +i; if (p.ici !== null) p.l[p.ici].on = true; redit(); api.q$('.p-liste li.ouv')?.scrollIntoView({ block: 'nearest', behavior: 'smooth' }); };
  A.p_cloche = i => { const p = P(), x = p.l[i]; x.on = !x.on; if (!x.on && p.ici === +i) p.ici = null; redit(); };
  A.p_son = (i, s) => { const x = P().l[i]; if (s === 'doux') { if (x.son === 'doux') x.doux = (x.doux + 1) % DOUX.length; joue(x.doux); } else if (s === 'adhan') api.dire('Adhan : voix à choisir. Maquette, sans son'); x.son = s; redit(); };
  A.p_tous = i => { const p = P(); p.l = p.l.map(() => ({ ...p.l[i], on: true })); redit(); api.dire('Pareil pour les cinq prières'); };
  /* la glissière bouge sans tout redessiner */
  let branche = null;
  const ecoute = () => { const b = api.boite; if (!b || b === branche) return; branche = b;
    b.addEventListener('input', e => { if (e.target.id !== 'p-min') return; const i = +e.target.dataset.i, x = P().l[i]; x.d = +e.target.value; const z = e.target.closest('.p-regle'); z.className = `p-regle ${x.d < 0 ? 'av' : x.d ? 'ap' : ''}`; z.style.setProperty('--p', (x.d + MAXI) / MAXI / 2); z.querySelector('#p-quand').textContent = quand(x.d); z.querySelector('#p-msg').textContent = `${sonne(i)} · « ${dit(i)} »`; e.target.setAttribute('aria-valuetext', quand(x.d)); e.target.closest('li').querySelector('.p-nom small').textContent = resume(x); }); };
  /* trois sons doux, fabriqués par le téléphone : aucun fichier */
  let ctx = null;
  const joue = k => { try { ctx ||= new (window.AudioContext || window.webkitAudioContext)(); ctx.resume(); const t = ctx.currentTime + .03, g0 = ctx.createGain(); g0.gain.value = .25; g0.connect(ctx.destination);
    const note = (f, d, l, type = 'sine', f2 = f) => { const o = ctx.createOscillator(), g = ctx.createGain(); o.type = type; o.frequency.setValueAtTime(f, t + d); o.frequency.exponentialRampToValueAtTime(f2, t + d + l * .3); g.gain.setValueAtTime(.0001, t + d); g.gain.exponentialRampToValueAtTime(1, t + d + .012); g.gain.exponentialRampToValueAtTime(.0001, t + d + l); o.connect(g).connect(g0); o.start(t + d); o.stop(t + d + l + .05); };
    if (k === 0) { note(520, 0, .5, 'sine', 1040); note(660, .32, .7, 'sine', 1320); } else if (k === 2) { note(392, 0, .28, 'triangle', 380); note(523, .24, .45, 'triangle', 510); }
    else { const n = ctx.createBufferSource(), b = ctx.createBuffer(1, ctx.sampleRate * 2, ctx.sampleRate), d = b.getChannelData(0); for (let i = 0; i < d.length; i++) d[i] = Math.random() * 2 - 1; const f = ctx.createBiquadFilter(), g = ctx.createGain(); f.type = 'bandpass'; f.Q.value = 1.2; f.frequency.setValueAtTime(350, t); f.frequency.linearRampToValueAtTime(900, t + .8); f.frequency.linearRampToValueAtTime(300, t + 1.9); g.gain.setValueAtTime(.0001, t); g.gain.linearRampToValueAtTime(.8, t + .7); g.gain.linearRampToValueAtTime(.0001, t + 1.9); n.buffer = b; n.connect(f).connect(g).connect(g0); n.start(t); n.stop(t + 2); }
  } catch { /* pas de son sur cet appareil */ } };
  /* la carte d'Aujourd'hui : toucher un nom ouvre cette prière-là, pas la suivante */
  const jourAvant = E.jour;
  E.jour = v => { const r = jourAvant(v), k = prochaine().k; r.corps = r.corps.replace(/<button class="priere([^"]*)" data-a="[^"]*"( aria-label="[^"]*")>([\s\S]*?)<span class="cinq">[\s\S]*?<\/span><\/span>\s*<\/button>/, (m, c, l, h) => `<div class="priere${c}" data-k="${k}"><button class="p-haut" data-a="p_ouvre:${k}"${l}>${h}</button><div class="cinq p-cinq">${PRIERES.map((x, i) => `<button data-a="p_ouvre:${i}" class="${i === k ? 'ici' : ''}" aria-label="${x[0]}, ${hm(x[1])}">${x[0]}</button>`).join('')}</div></div>`); return r; };
  /* l'heure passe pendant que l'écran est ouvert : le nom change en même temps que le temps qui reste (il montrait Maghrib avec le temps d'Isha) */
  TICK.push((dt, n) => { ecoute(); if (n !== 'jour') return; const e = api.q$('.p-liste') || api.q$('.priere[data-k]'); if (e && +e.dataset.k !== prochaine().k && document.activeElement?.id !== 'p-min') api.dessine(); });
  const profilAvant = F.profil;
  F.profil = a => { const on = P().l.filter(x => x.on).length; return profilAvant(a).replace(/data-a="feuille:f_notif">([\s\S]*?)<small>[^<]*<\/small>/, (m, d) => `data-a="p_ouvre">${d}<small>${on === 5 ? 'Les cinq' : on ? on + ' sur 5' : 'Coupé'}</small>`); };
  Object.assign(NOMF, { f_heures: 'Les prières', f_notif: 'Les prières' });
  DEMO['p-alertes'] = ['.p-liste li.ouv .p-dit', () => { S().pile = [{ n: 'jour' }]; P().ici = 3; S().feuille = 'f_heures'; }];
  DEMO['p-gestes'] = ['', () => { S().pile = [{ n: 'jour' }, { n: 'd_guide' }, { n: 'd_ordre', g: 'priere' }, { n: 'd_pas', g: 'priere', i: 3 }]; }];
});

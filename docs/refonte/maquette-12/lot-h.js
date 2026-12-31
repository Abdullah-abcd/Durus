/* Lot H (maquette 21) : « une chose à la fois ». Le même fil partout : Écoute, Tes mots, Partage. Le reste se range. */
(window.LOTS = window.LOTS || []).push(api => {
  const { E, A, ic, esc, img, CARTES } = api, S = () => api.S;
  const mots = () => S().petit?.carte || CARTES.length - S().sus.size <= 0;
  const etats = () => [!!S().leconJour, !!S().leconJour && mots(), !!S().partage];
  const PAS_ = [['PlayFilled', 'Écoute', 'reprendre'], ['Words', 'Tes mots', 'cartes'], ['Gens', 'Partage', 'jpartage']];
  const fil = () => { const e = etats(), ici = e.indexOf(false); return `<nav class="fil" aria-label="Ta journée, trois pas">${PAS_.map((p, i) => `<button class="${e[i] ? 'ok' : i === ici ? 'ici' : ''}" data-a="${p[2]}"${i === ici ? ' aria-current="step"' : ''}><i>${ic(e[i] ? 'Check' : p[0])}</i><span>${p[1]}</span></button>`).join('<u></u>')}</nav>`; };
  /* les mots touchés pendant la leçon deviennent de vraies cartes */
  const neufs = () => [...(S().pris || [])].filter(([ar]) => !CARTES.some(c => c.ar === ar));
  const range = () => neufs().forEach(([ar, fr]) => CARTES.push({ t: 'mot', ar, fr, ph: `<span class="neuf">${ar}</span>`, d: esc(fr), son: ar, n: 'Touché pendant ta leçon', im: 'livres' }));
  const avantCartes = A.cartes;
  A.cartes = (...x) => { range(); return avantCartes(...x); };
  A.jpartage = () => { S().partage = true; A.onglet('famille'); api.dire('Raconte une chose apprise'); };
  A.jtard = () => { S().partage = true; api.dessine(); };
  A.jplus = () => { S().jplus = !S().jplus; api.dessine(); };
  const bloc = h => { const t = document.createElement('template'); t.innerHTML = h; return t; };

  api.DEMO['calme-guide'] = ['', () => { api.S.jplus = false; }];
  const jourAvant = E.jour;
  E.jour = v => {
    range(); const r = jourAvant(v), t = bloc(r.corps), c = t.content, s = S(), e = etats(), tete = c.querySelector('.hero>header'), milieu = c.querySelector('.hmil'), corps = c.querySelector('.corps');
    if (!tete || !milieu || !corps) return r;
    c.querySelectorAll('.semaine,.pasj,.f-lum').forEach(x => x.remove());
    tete.insertAdjacentHTML('beforeend', `<button class="jsem" data-a="feuille:f_semaine" aria-label="Ta semaine">${ic('Sun')}<span>Ma semaine</span></button>`);
    tete.insertAdjacentHTML('afterend', fil());
    if (e[1] && !e[2]) { milieu.className = 'hmil'; milieu.innerHTML = `<h1>Dis-le à ta famille</h1><button class="geant" data-a="jpartage" aria-label="Partager avec ta famille"><span>${ic('Gens')}</span></button><b>Une seule chose apprise</b><button class="petitj" data-a="jtard">Plus tard</button>`; }
    else if (e[0] && !e[1]) { const p = [...(s.pris || [])].slice(-3); if (p.length) milieu.insertAdjacentHTML('beforeend', `<p class="jmots">${p.map(x => `<span class="ar" lang="ar">${x[0]}</span>`).join('')}<small>touchés pendant ta leçon</small></p>`); }
    const reste = [...corps.children].filter(x => !x.matches('.priere'));
    if (reste.length) { const d = document.createElement('div'); d.className = 'jreste'; d.hidden = !s.jplus; d.append(...reste); corps.insertAdjacentHTML('beforeend', `<button class="jplusb" data-a="jplus" aria-expanded="${!!s.jplus}">${s.jplus ? 'Cacher' : 'Voir le reste'}${ic('Down')}</button>`); corps.append(d); }
    r.corps = t.innerHTML; return r;
  };
  /* à la fin d'une leçon ou des cartes, on voit toujours où on en est */
  const avecFil = E_ => v => { range(); const r = E_(v); if (/class="bravo/.test(r.corps) && !(v.s === undefined && v.n === 'fini')) r.corps = r.corps.replace(/(<div class="bravo[^"]*">)/, `${fil()}$1`); return r; };
  E.fini = avecFil(E.fini); E.cartes = avecFil(E.cartes);
});
(window.NEUFS_LOTS = window.NEUFS_LOTS || []).push(
  { v: 18, k: 'guide', demo: 'calme-guide', nom: 'Une chose à la fois', i: 'Path', im: 'dunes', d: 'Écoute, tes mots, partage : un seul bouton à toucher.' },
  { v: 18, k: 'pascompris', demo: 'calmelecon', nom: 'Je n’ai pas compris', i: 'Repeat', im: 'mer', d: 'Touche la flèche : il redit. Encore : en français. Encore : demande à ta famille.' },
);

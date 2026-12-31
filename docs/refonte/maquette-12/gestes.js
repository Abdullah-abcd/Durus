/* La prière et les ablutions, en images peintes (img/g-*.webp). Un seul personnage : qamis blanc, bonnet blanc, barbe ;
   ni visage ni cou (effacés après la peinture, voir docs/refonte/dessins/LIRE.md).
   Règle : on ne montre que ce que la source citée dit ; ce qui n'a pas de source est écrit « à vérifier » sur l'écran (VOIR).
   GESTES.dessin(cle, classe) rend une image ; GESTES.film(cle) rend le mouvement ; GESTES.vit(boite) le fait passer. */
window.GESTES = (() => {
  /* i : les images traversées, dans l'ordre, chacune avec son mot ; but : celle qui montre le geste ; z : ses gros plans ; parle : la bulle ; ou : l'autre façon */
  const ETAPES = {
    debout: { i: ['debout'], m: ['Debout'], dit: 'Un homme debout' },
    takbir: { i: ['debout', 'takbir'], m: ['Debout', 'Mains levées'], z: ['paumes'], parle: 1, dit: 'Debout, il lève les mains et dit le takbir' },
    fatiha: { i: ['takbir', 'fatiha'], m: ['Takbir', 'Mains posées'], z: ['mains'], parle: 1, dit: 'Debout, la main droite posée sur la gauche, il récite' },
    incline: { i: ['fatiha', 'mi', 'incline'], m: ['Debout', 'Il descend', 'Dos droit'], z: ['genou'], dit: 'Il s’incline, dos droit, les mains tiennent les genoux' },
    releve: { i: ['incline', 'mi', 'takbir'], m: ['Incliné', 'Il remonte', 'Mains levées'], dit: 'Il se relève en levant les mains' },
    prosterne: { i: ['debout', 'prosterne'], m: ['Debout', 'Prosterné'], z: ['pied', 'doigts'], dit: 'Il est prosterné, les orteils pliés contre le tapis' },
    redresse: { i: ['prosterne', 'leve', 'assis'], m: ['Prosterné', 'Il remonte', 'Assis'], dit: 'Il se redresse et s’assoit' },
    entre: { i: ['prosterne', 'assis', 'prosterne'], m: ['Prosterné', 'Assis', 'Prosterné'], but: 1, z: ['pied'], dit: 'Assis sur le pied gauche, le pied droit dressé sur ses orteils' },
    tashahhud: { i: ['prosterne', 'dernier'], m: ['Prosterné', 'Assis au sol'], z: ['index', 'dessous'], parle: 1, ou: ['tash1', '1er', 'Dernier'], dit: 'Au dernier tashahhud, assis au sol, le pied gauche sort sous la jambe droite, l’index levé' },
    tash1: { i: ['prosterne', 'tash1'], m: ['Prosterné', 'Sur le pied gauche'], z: ['index', 'pied'], parle: 1, ou: ['tashahhud', '1er', 'Dernier'], dit: 'Au premier tashahhud, assis sur le pied gauche, le pied droit dressé, l’index levé' },
    salut: { i: ['repos', 'droite', 'gauche'], m: ['Assis', 'À droite', 'À gauche'], suite: 1, dit: 'Assis, il tourne la tête à droite, puis à gauche' },
    visage: { e: 1, i: ['visage'], m: ['Visage'], dit: 'Il lave son visage, du front au menton' },
    bras: { e: 1, y: 72, i: ['bras', 'coude'], m: ['Dès les doigts', 'Le coude aussi'], dit: 'Il lave le bras, des doigts jusqu’au coude compris' },
    tete: { e: 1, i: ['tete'], m: ['Tête'], dit: 'Ses mains mouillées vont du front à la nuque, puis reviennent' },
    pieds: { e: 1, y: 88, i: ['pieds'], m: ['Pieds'], dit: 'Il lave le pied, des orteils jusqu’à la cheville comprise' },
  };
  /* gros plans : une image à part [mot, image], ou un morceau d'image [mot, image, x, y, taille] */
  const LOUPE = { paumes: ['Paumes devant', 'takbir', .625, .215, .22], mains: ['Droite sur gauche', 'l-mains'], genou: ['Doigts écartés', 'l-genou'], pied: ['Orteils pliés', 'l-pied'], doigts: ['Doigts serrés', 'prosterne', .71, .86, .24], index: ['Index levé', 'l-index'], dessous: ['Gauche dessous', 'dernier', .36, .855, .26] };
  /* le trajet de l'eau : d'ici à là, en parts de 1000 de l'image */
  const TRAJET = {
    visage: ['M575 262 C625 320 610 430 520 525', [575, 262, 'Front', 1], [520, 525, 'Menton', 0]],
    bras: ['M850 690 C800 660 720 660 640 668 S540 672 490 668', [850, 690, 'Doigts', 1], [490, 668, 'Coude', 0]],
    coude: ['M885 330 C780 400 700 450 640 540 S560 690 500 745', [885, 330, 'Doigts', 1], [500, 745, 'Coude', 0]],
    tete: ['M640 175 C560 60 370 50 300 190 C270 270 270 330 290 390', [640, 175, 'Front', 1], [290, 390, 'Nuque', 0], 1],
    pieds: ['M850 850 C760 820 640 760 560 700 S470 690 430 700', [850, 850, 'Orteils', 1], [430, 700, 'Cheville', 0]],
  };
  const VOIR = k => ({ takbir: 'Épaules ou oreilles : les deux sont rapportés', releve: 'Ibn ʿUmar : mains levées (Bukhari)', fatiha: 'Waʾil : main, poignet, avant-bras (Abu Dawud)', incline: 'Bukhari 828 ; Waʾil : doigts écartés', prosterne: 'Bukhari 828 : orteils vers la qibla', entre: 'Abu Humayd (Bukhari 828)', redresse: 'Abu Humayd (Bukhari 828)', tash1: 'Bukhari 828. Index courbé : avis partagés', tashahhud: 'Bukhari 828. Index courbé : avis partagés', salut: 'À droite puis à gauche : Ibn Masʿud (Nasaʾi)', tete: 'ʿAbdullah ibn Zayd (Bukhari, Tirmidhi)', bras: 'Abu Hurayra : le coude compris (Muslim)', pieds: 'Abu Hurayra : la cheville comprise (Muslim)' })[k] || (ETAPES[k].e ? 'Dessin à vérifier' : 'Pieds : à vérifier');
  const src = n => `img/g-${n}.webp`, but = e => e.but ?? e.i.length - 1;
  const dessin = (k, cl = '') => { const e = ETAPES[k]; return `<img class="ps-des ${cl}" src="${src(e.i[but(e)])}" alt="${e.dit}" decoding="async">`; };
  const loupe = (n, i) => { const [mot, im, x, y, t] = LOUPE[n], p = v => Math.round((v - t / 2) / (1 - t) * 1000) / 10; return `<span class="gf-z z${i}"><i style="background-image:url(${src(im)});${t ? `background-size:${Math.round(100 / t)}%;background-position:${p(x)}% ${p(y)}%` : 'background-size:cover;background-position:50% 50%'}"></i><b>${mot}</b></span>`; };
  const pt = ([x, y, mot, de]) => `<g class="gf-pt ${de ? 'de' : 'la'}"><circle cx="${x}" cy="${y}" r="21"/><g transform="translate(${x} ${y + (de ? 74 : 74)})"><rect x="${-mot.length * 13 - 24}" y="-34" width="${mot.length * 26 + 48}" height="58" rx="29"/><text y="9">${mot}</text></g></g>`;
  const eau = n => { const t = TRAJET[n]; return t ? `<svg class="gf-t ${t[3] ? 'ar' : ''}" viewBox="0 0 1000 1000" aria-hidden="true"><path class="f" d="${t[0]}" pathLength="100"/><path class="c" d="${t[0]}" pathLength="100"/>${pt(t[2])}${pt(t[1])}</svg>` : ''; };
  /* sous l'image, la bande : une vignette par étape, numérotée, dans l'ordre. On voit d'un coup le début, la suite et la fin */
  const film = k => { const e = ETAPES[k], n = e.i.length, b = but(e);
    return `<div class="ps-film gf ${e.ou ? 'gf-2 ' : ''}${e.e ? 'gf-eau' : ''}" data-g="${k}" ${e.y ? `style="--y:${e.y}%"` : ''} data-n="${b}" ${e.suite ? 'data-suite="1"' : ''}><button class="gf-s ps-grand" data-gpause aria-label="${e.dit}. Arrêter ou relancer">${e.i.map((x, i) => `<span class="gf-i ${i === b ? 'on' : ''}"><img src="${src(x)}" alt="">${eau(x)}</span>`).join('')}</button>${(e.z || []).map(loupe).join('')}${e.parle ? '<span class="gf-p"><i><u></u><u></u><u></u><u></u></i></span>' : ''}${e.ou ? `<span class="gf-ou">${[k === 'tash1', k !== 'tash1'].map((on, i) => `<button ${on ? 'aria-pressed="true"' : `data-gou="${e.ou[0]}"`}>${e.ou[i + 1]}</button>`).join('')}</span>` : ''}${n > 1 ? `<span class="gf-b n${n}">${e.i.map((x, i) => `<button data-gv="${i}" aria-label="Étape ${i + 1} sur ${n} : ${e.m[i]}"><i style="background-image:url(${src(x)})"></i><u>${i + 1}</u><b>${e.m[i]}</b></button>`).join('')}</span>` : ''}</div>`; };
  /* chaque image reste le temps de la regarder ; le geste, plus longtemps. Un toucher arrête, un autre relance */
  const vit = boite => boite?.querySelectorAll('.gf:not([data-vit])').forEach(z => {
    z.dataset.vit = 1; const l = [...z.querySelectorAll('.gf-i')], b = [...z.querySelectorAll('[data-gv]')], n = l.length, fin = +z.dataset.n, suite = z.dataset.suite; let i = 0, arret = false, t = 0;
    const pose = () => { l.forEach((x, j) => x.classList.toggle('on', j === i)); b.forEach((x, j) => { x.classList.toggle('on', j === i); x.classList.toggle('vu', j < i); }); z.classList.toggle('fin', i === fin); z.classList.toggle('arret', arret); z.dataset.i = i; clearTimeout(t); if (!arret && n > 1) t = setTimeout(() => { if (z.isConnected) { i = (i + 1) % n; pose(); } }, suite ? (i === fin ? 2600 : 1500) : z.classList.contains('gf-eau') ? 3800 : i === fin ? 4200 : 1500); };
    z.addEventListener('click', e => { const v = e.target.closest('[data-gv]'), o = e.target.closest('[data-gou]'); if (o) { clearTimeout(t); const p = z.parentElement; z.outerHTML = film(o.dataset.gou); const a = p.querySelector('.d-avoir'); if (a) a.lastChild.textContent = VOIR(o.dataset.gou); return vit(p); } if (v) { i = +v.dataset.gv; arret = true; pose(); } else if (e.target.closest('[data-gpause]')) { arret = !arret; pose(); } });
    pose();
  });
  return { dessin, film, voir: VOIR, vit, cles: Object.keys(ETAPES), LOUPE };
})();

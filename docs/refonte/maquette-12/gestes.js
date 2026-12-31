/* La prière et les ablutions, en images peintes (img/g-*.webp). Un seul personnage : qamis blanc, bonnet blanc, barbe ;
   ni visage ni cou (effacés après la peinture, voir docs/refonte/dessins/LIRE.md).
   Règle : on ne montre que ce que la source citée dit ; ce qui n'a pas de source est écrit « à vérifier » sur l'écran (VOIR).
   GESTES.dessin(cle, classe) rend une image ; GESTES.film(cle) rend le mouvement ; GESTES.vit(boite) le fait passer. */
window.GESTES = (() => {
  /* i : les images traversées, dans l'ordre ; z : la loupe [mot, x, y, taille] en parts de la dernière image ; parle : la bulle */
  const ETAPES = {
    debout: { i: ['debout'], dit: 'Un homme debout' },
    takbir: { i: ['debout', 'takbir'], z: 1, parle: 1, dit: 'Debout, il lève les mains et dit le takbir' },
    fatiha: { i: ['takbir', 'fatiha'], z: 1, parle: 1, dit: 'Debout, main droite sur la gauche, il récite' },
    incline: { i: ['fatiha', 'mi', 'incline'], z: 1, dit: 'Il s’incline, les mains sur les genoux' },
    releve: { i: ['incline', 'mi', 'takbir'], dit: 'Il se relève en levant les mains' },
    prosterne: { i: ['debout', 'prosterne'], z: 1, dit: 'Il est prosterné' },
    redresse: { i: ['prosterne', 'leve', 'assis'], dit: 'Il se redresse' },
    entre: { i: ['prosterne', 'assis', 'prosterne'], but: 1, z: 1, dit: 'Il est assis entre deux prosternations' },
    tashahhud: { i: ['assis', 'tashahhud'], z: 1, parle: 1, dit: 'Assis, il récite, l’index levé' },
    salut: { i: ['assis'], parle: 2, dit: 'Assis, il salue deux fois' },
    visage: { e: 1, i: ['visage'], dit: 'Il lave son visage, du front au menton' },
    bras: { e: 1, i: ['bras'], dit: 'Une main lave l’autre bras jusqu’au coude' },
    tete: { e: 1, i: ['tete'], dit: 'Ses mains mouillées passent sur toute la tête' },
    pieds: { e: 1, i: ['pieds'], dit: 'Une main lave le pied jusqu’à la cheville' },
  };
  const LOUPE = { takbir: ['Paumes en avant', .625, .215, .22], fatiha: ['Droite sur gauche', .575, .355, .2], incline: ['Mains aux genoux', .46, .68, .22], prosterne: ['Doigts serrés', .71, .86, .24], assis: ['Mains à plat', .6, .755, .22], tashahhud: ['L’index levé', .6, .735, .2] };
  const VOIR = k => ({ takbir: 'Mains aux épaules ou aux oreilles : les deux sont rapportés', releve: 'Mains levées : Ibn ʿUmar (Bukhari, Muslim)', fatiha: 'Sahl ibn Saʿd (Bukhari 740). La hauteur : à vérifier', incline: 'Abu Humayd (Bukhari), Waʾil : doigts écartés', prosterne: 'Waʾil : doigts serrés. La descente : à vérifier', tashahhud: 'Ibn ʿUmar (Muslim 580)', entre: 'Ibn ʿUmar (Muslim 580)', salut: 'Ibn ʿUmar (Muslim 580)', redresse: 'Ibn ʿUmar (Muslim 580)', tete: 'ʿAbdullah ibn Zayd (Bukhari, Tirmidhi)' })[k] || (ETAPES[k].e ? 'Dessin à vérifier' : 'Pieds : à vérifier');
  const src = n => `img/g-${n}.webp`, but = e => e.but ?? e.i.length - 1;
  const dessin = (k, cl = '') => { const e = ETAPES[k]; return `<img class="ps-des ${cl}" src="${src(e.i[but(e)])}" alt="${e.dit}" decoding="async">`; };
  const loupe = n => { const l = LOUPE[n]; if (!l) return ''; const [mot, x, y, t] = l, p = v => Math.round((v - t / 2) / (1 - t) * 1000) / 10; return `<span class="gf-z"><i style="background-image:url(${src(n)});background-size:${Math.round(100 / t)}%;background-position:${p(x)}% ${p(y)}%"></i><b>${mot}</b></span>`; };
  const film = k => { const e = ETAPES[k], n = e.i.length, b = but(e);
    return `<div class="ps-film gf ${e.e ? 'gf-eau' : ''}" data-g="${k}" data-n="${b}"><button class="gf-s ps-grand" data-gpause aria-label="${e.dit}. Arrêter ou relancer">${e.i.map((x, i) => `<img src="${src(x)}" alt="" class="${i === b ? 'on' : ''}">`).join('')}</button>${e.z ? loupe(e.i[b]) : ''}${e.parle ? `<span class="gf-p">${(e.parle === 2 ? ['1', '2'] : ['']).map(x => `<i>${x || '<u></u><u></u><u></u><u></u>'}</i>`).join('')}</span>` : ''}${n > 1 ? `<span class="gf-b">${e.i.map((x, i) => `<button data-gv="${i}" aria-label="Image ${i + 1} sur ${n}"><i></i></button>`).join('')}</span>` : ''}</div>`; };
  /* chaque image reste le temps de la regarder ; la dernière plus longtemps. Un toucher arrête, un autre relance */
  const vit = boite => boite?.querySelectorAll('.gf:not([data-vit])').forEach(z => {
    z.dataset.vit = 1; const l = [...z.querySelectorAll('.gf-s img')], b = [...z.querySelectorAll('[data-gv]')], n = l.length, fin = +z.dataset.n; let i = 0, arret = false, t = 0;
    const pose = () => { l.forEach((x, j) => x.classList.toggle('on', j === i)); b.forEach((x, j) => x.classList.toggle('on', j === i)); z.classList.toggle('fin', i === fin); z.classList.toggle('arret', arret); z.dataset.i = i; clearTimeout(t); if (!arret && n > 1) t = setTimeout(() => { if (z.isConnected) { i = (i + 1) % n; pose(); } }, i === fin ? 3600 : 1300); };
    z.addEventListener('click', e => { const v = e.target.closest('[data-gv]'); if (v) { i = +v.dataset.gv; arret = true; pose(); } else if (e.target.closest('[data-gpause]')) { arret = !arret; pose(); } });
    pose();
  });
  return { dessin, film, voir: VOIR, vit, cles: Object.keys(ETAPES), LOUPE };
})();

/* Les dessins de la prière et des ablutions. Un seul personnage : qamis et manteau blancs, bonnet blanc, barbe ; jamais de tête ni de trait.
   Règle : on ne montre que ce que la source citée dit. La place des mains debout, incliné et assis, la façon de descendre
   et la position des pieds assis n'ont pas de source dans le dépôt : le manteau les couvre, l'écran écrit « à vérifier ».
   GESTES.dessin(cle, classe, t) rend une image ; GESTES.film(cle) rend le dessin animé et ses images ; GESTES.vit(boite) les fait bouger.
   Quand la place des mains aura sa source : la dessiner dans POSES (champ main) et retirer la ligne de VOIR. */
window.GESTES = (() => {
  const n1 = v => Math.round(v * 10) / 10, mix = (a, b, t) => a + (b - a) * t;
  /* une courbe douce qui passe par les points ; un 3e chiffre = un coin net */
  const trace = (P, ferme) => {
    const n = P.length, a = i => ferme ? P[(i + n) % n] : P[Math.max(0, Math.min(n - 1, i))], T = i => a(i)[2] ? [0, 0] : [(a(i + 1)[0] - a(i - 1)[0]) / 6, (a(i + 1)[1] - a(i - 1)[1]) / 6];
    let d = `M${n1(P[0][0])} ${n1(P[0][1])}`;
    for (let i = 0; i < (ferme ? n : n - 1); i++) { const p = a(i), q = a(i + 1), u = T(i), v = T(i + 1); d += `C${n1(p[0] + u[0])} ${n1(p[1] + u[1])} ${n1(q[0] - v[0])} ${n1(q[1] - v[1])} ${n1(q[0])} ${n1(q[1])}`; }
    return d + (ferme ? 'z' : '');
  };

  /* ---------- le personnage, de profil. Mêmes points dans chaque posture : le passage de l'une à l'autre se calcule ---------- */
  const C = 1;
  const POSES = {
    debout: { t: [101, 33, 0],
      robe: [[84, 104], [80, 137], [78, 171, C], [97, 174], [119, 171, C], [116, 138], [112, 104]],
      manteau: [[95, 48, C], [84, 54], [77, 68], [75, 95], [73, 126], [71, 152, C], [88, 156], [107, 153, C], [113, 125], [118, 95], [118, 70], [114, 55], [108, 49, C]],
      galon: [[108, 49], [115, 62], [118, 85], [115, 115], [107, 153]],
      plis: [[[85, 66], [82, 100], [81, 148]], [[97, 78], [96, 110], [94, 150]], [[107, 80], [107, 110], [101, 150]]],
      piedA: [92, 176, 0], piedB: [101, 175, 0], main: [118, 120, 0, 0] },
    mi: { t: [143, 55, 42],
      robe: [[72, 98], [71, 134], [75, 171, C], [94, 174], [115, 171, C], [115, 136], [112, 104]],
      manteau: [[133, 64, C], [119, 61], [103, 67], [84, 83], [69, 103], [64, 132, C], [80, 140], [100, 141, C], [113, 130], [127, 113], [138, 95], [142, 81], [141, 71, C]],
      galon: [[141, 71], [143, 84], [135, 103], [120, 124], [100, 141]],
      plis: [[[104, 75], [84, 98], [74, 130]], [[116, 80], [98, 106], [86, 135]], [[128, 86], [116, 110], [99, 134]]],
      piedA: [88, 176, 0], piedB: [97, 175, 0], main: [118, 120, 0, 0] },
    incline: { t: [153, 89, 48],
      robe: [[62, 92], [66, 132], [74, 171, C], [92, 174], [112, 171, C], [108, 136], [104, 104]],
      manteau: [[144, 83, C], [128, 78], [106, 78], [84, 79], [66, 85], [58, 100, C], [62, 124], [72, 133, C], [96, 131], [118, 127], [136, 118], [146, 106], [146, 95, C]],
      galon: [[146, 95], [146, 107], [134, 119], [112, 128], [72, 133]],
      plis: [[[80, 87], [74, 104], [76, 126]], [[102, 86], [97, 104], [98, 125]], [[124, 86], [119, 102], [119, 121]]],
      piedA: [86, 176, 0], piedB: [95, 175, 0], main: [118, 120, 0, 0] },
    prosterne: { t: [156, 163, 118],
      robe: [[62, 122], [46, 146], [30, 170, C], [58, 177], [97, 176, C], [101, 152], [94, 128]],
      manteau: [[143, 152, C], [131, 136], [112, 122], [90, 112], [68, 113], [54, 130, C], [66, 143], [86, 147, C], [102, 154], [114, 164], [126, 168], [137, 167], [142, 161, C]],
      galon: [[142, 161], [136, 168], [122, 167], [106, 156], [86, 147]],
      plis: [[[74, 120], [67, 129], [72, 140]], [[96, 121], [90, 132], [95, 145]], [[118, 132], [111, 143], [115, 158]]],
      piedA: [28, 166, 1], piedB: [34, 166, 1], main: [139, 177, 1, 1] },
    leve: { t: [128, 99, 42],
      robe: [[66, 132], [52, 152], [42, 172, C], [74, 178], [115, 176, C], [119, 160], [104, 146]],
      manteau: [[119, 109, C], [105, 106], [90, 111], [74, 124], [62, 141], [55, 160, C], [72, 166], [96, 164, C], [111, 158], [122, 148], [128, 137], [129, 125], [127, 116, C]],
      galon: [[127, 116], [130, 128], [125, 146], [113, 157], [96, 164]],
      plis: [[[92, 119], [76, 136], [70, 158]], [[104, 122], [92, 140], [86, 159]], [[116, 127], [108, 144], [100, 157]]],
      piedA: [40, 171, .6], piedB: [45, 171, .6], main: [126, 172, 1, .3] },
    assis: { t: [92, 81, 0],
      robe: [[62, 146], [50, 160], [47, 174, C], [88, 179], [132, 176, C], [136, 164], [112, 152]],
      manteau: [[86, 96, C], [75, 102], [67, 117], [63, 136], [57, 153], [51, 169, C], [72, 174], [96, 168, C], [105, 154], [110, 138], [110, 119], [106, 104], [99, 97, C]],
      galon: [[99, 97], [107, 111], [110, 131], [106, 151], [96, 168]],
      plis: [[[76, 114], [71, 138], [65, 164]], [[87, 122], [84, 144], [79, 168]], [[98, 124], [98, 143], [90, 163]]],
      piedA: [58, 176, 0], piedB: [60, 176, 0], main: [100, 160, 0, 0] },
  };
  const entre = (a, b, t) => { const m = (x, y) => typeof x === 'number' ? mix(x, y, t) : Array.isArray(x) ? x.map((v, i) => m(v, y[i])) : Object.fromEntries(Object.keys(x).map(k => [k, m(x[k], y[k])])); return m(a, b); };
  const PEAU = 'url(#ps-peau)';
  const pied = ([x, y, plie], cl) => `<path class="${cl}" transform="translate(${n1(x)} ${n1(y)}) rotate(${n1(plie * 58)})" d="M-9 1c-1-5 1-8 4-9l7 0c3 2 8 5 14 6 3 1 4 3 2 4-8 1-19 1-27-1z" fill="${PEAU}"/>`;
  const perso = p => {
    const [x, y, r] = p.t, [mx, my, , op] = p.main;
    return `<g>${pied(p.piedB, 'ps-loin')}${pied(p.piedA, '')}
      <path d="${trace(p.robe, 1)}" fill="url(#ps-robe)"/>
      ${op > .02 ? `<g opacity="${n1(op)}"><path d="M${n1(mx - 27)} ${n1(my - 18)}q8 14 20 16l6-9q-9-4-10-13z" fill="url(#ps-robe)"/><path d="M${n1(mx - 10)} ${n1(my - 6)}c5-3 9-1 13 1 5 1 9 2 11 4 1 2-1 2-3 2h-20c-4-1-4-5-1-7z" fill="${PEAU}"/></g>` : ''}
      <path d="${trace(p.manteau, 1)}" fill="url(#ps-manteau)"/>
      <g class="ps-plis">${p.plis.map(l => `<path d="${trace(l)}"/>`).join('')}</g><path class="ps-galon" d="${trace(p.galon)}"/>
      <g transform="translate(${n1(x)} ${n1(y)}) rotate(${n1(r)})"><path d="M-6 1.500C-6.500 8-3 14 3 18c3 2 7 1 8-2 1-4 1.500-8 .5-11.500-2 1.500-5 1.500-7.500.5C1 4-1 1-2-1.500-4-2-5.700-1-6 1.500z" fill="url(#ps-barbe)"/><path class="ps-poil" d="M-3 2C-3 8-1 13 4 16.500M0 6c1 4 3 7 6 9.500M4 7c1 3 2 5 4 7"/><path d="M-11.500-4.500C-12.500-12-9-17 0-17.200S12.200-12.500 11.800-5.500C4-3.300-4-3-11.500-4.500z" fill="url(#ps-bonnet)"/><path class="ps-brode" d="M-11.500-7.300C-4-5.800 4-6 11.800-8.200"/></g></g>`;
  };
  const tapis = '<ellipse cx="100" cy="184" rx="86" ry="9" fill="#02070d" opacity=".45"/><path d="M22 178h156l12 11H10z" fill="url(#ps-tapis)"/><path d="M27 180.500h146M17 186.500h166" stroke="#e7bd6c" stroke-width="1.200" opacity=".75"/><path d="M10 189h180v2.500H10z" fill="#5d1f2b"/>';
  const bulle = (x, y, k, v) => `<g class="ps-bulle" transform="translate(${x} ${y}) scale(${n1(.6 + .4 * v)})" opacity="${n1(v)}"><path d="M-3 4c-4 5-8 7-12 8 4-4 4-8 4-11z" fill="#f6d79a"/><rect x="-14" y="-24" width="48" height="30" rx="13" fill="#f6d79a"/>${k === 'long' ? '<path d="M-5-16h30M-5-9.500h30M-5-3h18" stroke="#4a3210" stroke-width="3" stroke-linecap="round"/>' : k ? `<text x="10" y="-2" text-anchor="middle" font-size="20" font-weight="800" fill="#4a3210">${k}</text>` : '<circle cx="0" cy="-9" r="3.500" fill="#4a3210"/><path d="M7-15q6 6 0 12M14-19q9 10 0 20" fill="none" stroke="#4a3210" stroke-width="3.500" stroke-linecap="round"/>'}</g>`;
  const fleche = d => `<path class="ps-fleche" d="${d}"/>`;

  /* ---------- les mains : des doigts ronds et propres ---------- */
  const doigt = (d, w = 11) => `<path d="${d}" class="ps-dt1" stroke-width="${w + 2}"/><path d="${d}" class="ps-dt" stroke-width="${w}"/>`;
  const goutte = (x, y, s = 1, o = 1) => `<path transform="translate(${n1(x)} ${n1(y)}) scale(${s})" opacity="${n1(o)}" d="M0-7C3-2 5 0 5 3.500a5 5 0 0 1-10 0C-5 0-3-2 0-7z" fill="url(#ps-eau)"/>`;
  const pluie = (l, t, h) => l.map(([x, y, s], i) => { const u = (t * 1.6 + i * .37) % 1; return goutte(x, y + u * h, s, Math.min(1, (1 - u) * 2.2) * Math.min(1, u * 6)); }).join('');
  const buste = (cap = 1) => `<path d="M100 97c-10 0-16 3-24 8-24 7-42 16-47 38l-7 48h156l-7-48c-5-22-23-31-47-38-8-5-14-8-24-8z" fill="url(#ps-manteau)"/><path d="M86 101c3 9 9 13 14 14 5-1 11-5 14-14" fill="none" stroke="#a9b7c8" stroke-width="2.200" stroke-linecap="round"/><path d="M100 115v52" stroke="#b9c5d3" stroke-width="2"/><path d="M50 142c5 16 6 32 4 48M150 142c-5 16-6 32-4 48" class="ps-plis1"/>
    <path d="M69 62c0 26 10 45 31 47 21-2 31-21 31-47-5 8-10 13-17 14-5-3-9-4-14-4s-9 1-14 4c-7-1-12-6-17-14z" fill="url(#ps-barbe)"/><path class="ps-poil ps-gros" d="M77 78c2 11 7 19 15 24M86 82c1 9 4 15 9 20M100 82v21M114 82c-1 9-4 15-9 20M123 78c-2 11-7 19-15 24"/>${cap ? '<path d="M67 36c-1-19 11-30 33-30s34 11 33 30c-20-5-46-5-66 0z" fill="url(#ps-bonnet)"/><path class="ps-brode" d="M67 30c20-5 46-5 66 0"/>' : ''}`;
  /* une main vue de dos, doigts vers le haut, poignet en 0,0 ; le pouce à gauche */
  const mainDos = `<path d="M-13 34L-10 4h21l4 30z" fill="${PEAU}"/>${doigt('M-12-8C-20-14-23-20-24-27', 10)}<path d="M-14-2c-2-10-3-20-1-27h27c3 8 3 18 0 28-3 6-9 9-13 9s-10-3-13-10z" fill="${PEAU}"/>${doigt('M-10-26C-11-38-12-46-12-52', 9.500)}${doigt('M-2-28C-2-42-3-50-3-58', 9.500)}${doigt('M6-27C7-40 7-47 7-54', 9.500)}${doigt('M13-24C15-33 16-39 16-44', 8.500)}`;
  const manche = 'M-24 130L-17 26c9-5 24-5 33 0l8 104z';
  const bras = (x, y, r, sym) => `<g transform="translate(${n1(x)} ${n1(y)}) scale(${sym} 1) rotate(${n1(r)})">${mainDos}<path d="${manche}" fill="url(#ps-manteau)"/><path d="${manche}" fill="none" stroke="#8fa2ba" stroke-width="1.500" opacity=".6"/><path d="M-17.500 25c10-5 25-5 34 0l.5 6c-10-5-25-5-35 0z" fill="#fff"/></g>`;
  const lisse = t => t * t * (3 - 2 * t), clamp = v => Math.max(0, Math.min(1, v));
  const EAU = {
    /* le visage : les deux mains pleines d'eau montent devant, puis descendent ; l'eau coule de la barbe */
    visage: t => { const m = lisse(clamp(t / .34)) * (1 - lisse(clamp((t - .88) / .12))), f = t > .4 && t < .88 ? Math.sin((t - .4) / .48 * Math.PI * 4) * 5 : 0, y = mix(176, 110, m) + f;
      return `${buste()}${m > .8 ? `<g class="ps-filet" opacity="${n1((m - .8) * 5)}"><path d="M68 58c-3 16 0 32 8 44M132 58c3 16 0 32-8 44M88 104c0 8 1 12 0 20M112 104c0 8-1 12 0 20"/></g>` : ''}${bras(74, y, 7, 1)}${bras(126, y, 7, -1)}${m < 1 ? `<path d="M79 ${n1(y - 44)}q21 10 42 0-3 16-21 17-18-1-21-17z" fill="url(#ps-eau)" opacity="${n1(1 - m)}"/>` : ''}${m > .8 ? pluie([[64, 84, 1], [86, 122, .8], [100, 108, 1.100], [114, 124, .8], [136, 82, 1]], t * 2, 56) : pluie([[92, y - 20, .8], [109, y - 16, .7]], t * 2, 34)}`; },
    /* le bras : l'autre main frotte, jusqu'au coude */
    bras: t => { const x = 100 + Math.cos(t * Math.PI * 4) * 28;
      return `${doigt('M66 88C56 79 50 70 45 62', 12)}${doigt('M50 92C36 88 24 87 12 88', 11.500)}${doigt('M50 101C34 99 20 99 7 101', 11.500)}${doigt('M52 110C38 110 24 112 12 115', 11)}${doigt('M56 117C46 120 35 124 26 129', 10)}<path d="M46 88c8-9 26-9 42-7 24 0 50-4 84-9v50c-34-3-62-2-86-1-14 6-32 8-41 1-6-9-6-24 1-34z" fill="${PEAU}"/>
        <path class="ps-filet" d="M20 84C46 80 60 84 88 79 110 78 130 76 146 73M30 134C50 128 66 128 88 124c24-1 40-1 58-1"/>
        <path d="M152 58c22-8 40-8 58-6v92c-20 0-40-4-56-14-8-22-9-48-2-72z" fill="url(#ps-manteau)"/><path d="M151 57c9 22 10 50 3 74 7 5 11 6 15 7 9-26 9-58 0-86-7 1-13 2-18 5z" fill="#fff"/><path d="M180 58c8 26 8 54 0 80M196 56c5 26 5 58 0 84" class="ps-plis1"/>
        <g transform="translate(${n1(x)} 78)"><path d="M-28-84L32-84 22-22h-40z" fill="url(#ps-manteau)"/><path d="M-20-30c14 5 30 5 44 0l-2 10c-12 4-28 4-40 0z" fill="#fff"/><path d="M-14-24h33l3 24h-39z" fill="${PEAU}"/>${doigt('M-18 6C-28 12-31 20-32 28', 11)}<path d="M-18-4c8-7 34-7 42 0 2 8 2 14 0 20h-42c-3-6-3-13 0-20z" fill="${PEAU}"/>${doigt('M-13 12C-15 24-15 32-13 40', 11)}${doigt('M-2 14C-3 27-3 36-2 44', 11)}${doigt('M9 14C9 27 9 35 9 43', 11)}${doigt('M20 12C21 23 21 30 20 37', 10)}</g>
        ${pluie([[34, 128, 1], [62, 122, 1.200], [92, 122, 1], [122, 122, 1.200], [146, 124, .9]], t * 2, 52)}`; },
    /* la tête : la source dit « toute la tête, y compris les oreilles ». Les mains passent partout ; la tête n'est pas dessinée */
    tete: t => { const u = (1 - Math.cos(t * Math.PI * 4)) / 2, r = mix(-78, -14, u), a = r * Math.PI / 180, wx = mix(48, 45, u), wy = mix(27, 80, u);
      const dx = -Math.sin(a), dy = Math.cos(a), ex = wx + dx * 42, ey = wy + dy * 42, X = v => n1(100 + v);
      const cote = s => `<g transform="${s < 0 ? 'translate(200 0) scale(-1 1)' : ''}"><g transform="translate(${X(wx)} ${n1(wy)}) rotate(${n1(r)}) scale(.86)">${mainDos}</g><path d="M${X(50)} 140L${X(ex)} ${n1(ey)}L${X(wx + dx * 24)} ${n1(wy + dy * 24)}" fill="none" stroke="#8fa2ba" stroke-width="33.500" stroke-linejoin="round" stroke-linecap="butt"/><path d="M${X(50)} 141L${X(ex)} ${n1(ey)}L${X(wx + dx * 24)} ${n1(wy + dy * 24)}" fill="none" stroke="url(#ps-ombre)" stroke-width="31" stroke-linejoin="round" stroke-linecap="butt"/><path d="M${X(wx + dx * 29)} ${n1(wy + dy * 29)}L${X(wx + dx * 23)} ${n1(wy + dy * 23)}" stroke="#fff" stroke-width="34"/><circle cx="150" cy="142" r="16" fill="url(#ps-ombre)"/></g>`;
      return `${buste(0)}<path class="ps-trajet" d="M92 6C70 8 58 22 57 44M108 6c22 2 34 16 35 38"/>${cote(-1)}${cote(1)}${pluie([[58, 72, .8], [142, 72, .8], [82, 104, .8], [118, 104, .8]], t * 2, 40)}`; },
    /* le pied : une main tient, l'autre frotte, jusqu'à la cheville */
    pieds: t => { const x = Math.cos(t * Math.PI * 4) * 20;
      return `<path d="M96 0h66l6 62c-24 8-52 8-78 0z" fill="url(#ps-manteau)"/><path d="M112 4c0 24-2 40-6 58M134 4c1 24 2 42 1 62M152 4c3 24 6 42 8 58" class="ps-plis1"/>
        ${[[37, 141, 8], [45, 137, 7.500], [53, 134, 7]].reverse().map(([a, b, w]) => `<ellipse cx="${a}" cy="${b}" rx="${w}" ry="${w * .8}" fill="#c08660"/>`).join('')}<path d="M108 66h46c0 22 4 36 8 50 5 20 1 36-14 39-32 4-84 4-116 1-14-1-20-10-15-18 4-6 12-7 20-6 20-5 42-14 55-28 11-12 15-20 16-38z" fill="${PEAU}"/><path d="M19 141c1-4 5-6 9-6" stroke="#fbe6d2" stroke-width="3.500" stroke-linecap="round" fill="none"/><path d="M37 134c4 3 6 8 5 13" stroke="#a8704c" stroke-width="1.500" stroke-linecap="round" fill="none" opacity=".7"/><path d="M134 104a9 9 0 0 1 15 6" stroke="#a8704c" stroke-width="2" stroke-linecap="round" fill="none" opacity=".6"/>
        <path class="ps-filet" d="M20 131c30-4 56-14 74-34 5-6 8-10 10-14M158 90c4 14 9 28 9 40 0 14-6 24-14 28"/>
        <g transform="translate(${n1(82 + x)} ${n1(104 - x * .42)}) rotate(-24)"><path d="M-26-120h60L22-26h-38z" fill="url(#ps-manteau)" stroke="#8fa2ba" stroke-width="1.200"/><path d="M-19-34c14 5 30 5 43 0l-2 10c-12 4-28 4-40 0z" fill="#fff"/><path d="M-13-26h32l4 24h-38z" fill="${PEAU}"/>${doigt('M-17 0C-27 6-31 14-32 21', 11)}<path d="M-18-8c8-7 34-7 42 0 2 8 2 14 0 20h-42c-3-6-3-13 0-20z" fill="${PEAU}"/>${doigt('M-13 8C-15 19-15 26-13 33', 11)}${doigt('M-2 10C-3 22-3 30-2 37', 11)}${doigt('M9 10C9 22 9 29 9 36', 11)}${doigt('M20 8C21 18 21 24 20 30', 10)}</g>
        <path d="M89 54c26 8 54 8 80 0l1 11c-28 9-56 9-82 0z" fill="#fff"/>
        ${pluie([[40, 154, 1], [66, 158, 1.100], [94, 158, 1], [124, 158, 1.200], [150, 152, .9]], t * 2, 32)}`; },
  };

  /* ---------- les étapes : les postures traversées, puis la parole. fondu = on ne sait pas, d'après la source, comment on y va ---------- */
  const ETAPES = {
    debout: { v: ['debout'], dit: 'Un homme debout' },
    takbir: { v: ['debout'], parle: '', dit: 'Debout, il dit le takbir' },
    fatiha: { v: ['debout'], parle: 'long', dit: 'Debout, il récite' },
    incline: { v: ['debout', 'mi', 'incline'], dit: 'Il s’incline', f: 'M150 38c16 8 24 20 25 36m-8-8l8 9 6-10' },
    releve: { v: ['incline', 'mi', 'debout'], dit: 'Il se relève', ombre: 'incline', f: 'M172 72c-3-20-16-34-36-40m10-7l-11 6 7 10' },
    prosterne: { v: ['debout', 'prosterne'], fondu: 1, dit: 'Il est prosterné' },
    redresse: { v: ['prosterne', 'leve', 'assis'], dit: 'Il se redresse', ombre: 'prosterne', f: 'M172 142c0-24-14-46-42-58m12-6l-13 5 6 12' },
    entre: { v: ['prosterne', 'leve', 'assis', 'leve', 'prosterne'], but: 'assis', dit: 'Il est assis entre deux prosternations', deux: 1 },
    tashahhud: { v: ['assis'], parle: 'long', dit: 'Assis, il récite' },
    salut: { v: ['assis'], parle: '2', dit: 'Assis, il salue deux fois' },
    visage: { e: 1, dit: 'Il lave son visage avec ses deux mains pleines d’eau', im: [.12, .42, .7] },
    bras: { e: 1, dit: 'Une main lave l’autre bras jusqu’au coude', im: [0, .12, .25] },
    tete: { e: 1, dit: 'Ses mains mouillées passent sur toute la tête', im: [0, .13, .25] },
    pieds: { e: 1, dit: 'Une main lave le pied jusqu’à la cheville', im: [.25, .12, 0] },
  };
  const pBulle = p => p === 'assis' ? [132, 74] : [142, 30];
  const pas = 1.5, pause = 1.3;
  const duree = k => { const s = ETAPES[k]; return s.e ? 4.4 : s.v.length > 1 ? pause + (s.v.length - 1) * (s.fondu ? 1 : pas / 2) + 2.6 : 4; };
  /* l'image à l'instant s (en secondes) ; fin = l'image arrêtée, qui dit tout */
  const image = (k, s, fin) => {
    const e = ETAPES[k]; if (e.e) return EAU[k](fin ? e.im[1] : s / duree(k) % 1);
    const n = e.v.length, but = e.but || e.v[n - 1]; let corps;
    if (fin) corps = perso(POSES[but]);
    else if (n === 1) { const r = Math.sin(s * 1.57) * .5, p = POSES[but]; corps = perso({ ...p, t: [p.t[0], p.t[1] + r * .5, p.t[2]] }); }
    else if (e.fondu) { const u = lisse(clamp(s - pause)); corps = `<g opacity="${n1(1 - u)}">${perso(POSES[e.v[0]])}</g><g opacity="${n1(u)}">${perso(POSES[but])}</g>`; }
    else { let x = (s - pause) / (pas / 2); if (k === 'entre' && x > 2) x = Math.max(2, x - 1.6); x = Math.max(0, Math.min(n - 1, x)); if (n === 3) x = lisse(x / 2) * 2; const i = Math.min(n - 2, Math.floor(x)); corps = perso(entre(POSES[e.v[i]], POSES[e.v[i + 1]], x - i)); }
    const [bx, by] = pBulle(but);
    const mots = e.parle === undefined ? '' : e.parle === '2' ? (fin ? bulle(bx, by, '1', 1) + bulle(bx + 14, by + 38, '2', 1) : bulle(bx, by, '1', lisse(clamp((s - .4) * 3))) + bulle(bx + 14, by + 38, '2', lisse(clamp((s - 1.800) * 3)))) : bulle(bx, by, e.parle, fin ? 1 : lisse(clamp((s - .4) * 3)));
    const ombre = fin && e.ombre ? `<g opacity=".2">${perso(POSES[e.ombre])}</g>` : '', fl = e.f && fin ? fleche(e.f) : '';
    const deux = fin && e.deux ? `<g opacity=".2">${perso(POSES.prosterne)}</g>` : '';
    return tapis + ombre + deux + corps + fl + mots;
  };
  /* ce qui n'a pas encore sa source dans le dépôt, écrit sur le dessin */
  const VOIR = k => ETAPES[k].e ? 'Geste à vérifier' : k === 'prosterne' ? 'Place des mains à vérifier' : 'Mains et pieds : à vérifier';
  const DEFS = `<svg id="ps-defs" width="0" height="0" style="position:absolute" aria-hidden="true"><defs>
    <linearGradient id="ps-manteau" x1="1" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#ffffff"/><stop offset=".5" stop-color="#eef1f5"/><stop offset="1" stop-color="#b4c2d4"/></linearGradient>
    <linearGradient id="ps-robe" x1="1" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#e9eef4"/><stop offset="1" stop-color="#9dafc5"/></linearGradient>
    <linearGradient id="ps-ombre" gradientUnits="userSpaceOnUse" x1="0" y1="60" x2="0" y2="160"><stop offset="0" stop-color="#f2f5f9"/><stop offset="1" stop-color="#b4c2d4"/></linearGradient>
    <linearGradient id="ps-bonnet" x1=".8" y1="0" x2=".1" y2="1"><stop offset="0" stop-color="#fff"/><stop offset="1" stop-color="#c3cedb"/></linearGradient>
    <linearGradient id="ps-barbe" x1="1" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#6b4a35"/><stop offset="1" stop-color="#36231a"/></linearGradient>
    <linearGradient id="ps-peau" x1=".8" y1="0" x2=".2" y2="1"><stop offset="0" stop-color="#e3ad84"/><stop offset="1" stop-color="#c98d63"/></linearGradient>
    <linearGradient id="ps-tapis" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#7a2a38"/><stop offset=".5" stop-color="#a23d4b"/><stop offset="1" stop-color="#7a2a38"/></linearGradient>
    <linearGradient id="ps-eau" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#d6f3ff"/><stop offset="1" stop-color="#55b6ea"/></linearGradient></defs></svg>`;
  const poseDefs = () => { if (!document.getElementById('ps-defs')) document.body.insertAdjacentHTML('beforeend', DEFS); };
  const svg = (k, d, cl, plus = '') => `<svg class="ps-des ${ETAPES[k].e ? 'ps-eau' : ''} ${cl}" viewBox="0 0 200 196" role="img" aria-label="${ETAPES[k].dit}" ${plus}>${d}</svg>`;
  const dessin = (k, cl = '', s) => { poseDefs(); return svg(k, image(k, s, s === undefined), cl); };
  /* les images d'un mouvement : trois au plus, dans l'ordre */
  const vues = k => { const e = ETAPES[k], d = duree(k); return e.e ? e.im.map(x => x * d) : e.v.length === 1 ? [] : e.fondu ? [0, d - .1] : k === 'entre' ? [0, pause + pas + .5, d - .1] : [0, pause + pas / 2, d - .1]; };
  const film = k => { poseDefs(); const v = vues(k);
    return `<div class="ps-film" data-g="${k}"><button class="ps-scene" data-gpause aria-label="Arrêter ou relancer le mouvement">${svg(k, image(k, 0), 'ps-grand')}</button>${v.length ? `<div class="ps-bande">${v.map((s, i) => `<button data-gv="${s}" aria-label="Image ${i + 1} sur ${v.length}">${svg(k, image(k, s), 'ps-petit')}<b>${i + 1}</b></button>`).join('')}</div>` : ''}</div>`; };
  const calme = () => matchMedia('(prefers-reduced-motion: reduce)').matches;
  /* branche les films visibles ; chacun s'arrête seul quand il quitte la page */
  const vit = boite => { boite?.querySelectorAll('.ps-film:not([data-vit])').forEach(z => {
    z.dataset.vit = 1; const k = z.dataset.g, g = z.querySelector('.ps-grand'), l = [...z.querySelectorAll('[data-gv]')], v = l.map(b => +b.dataset.gv), d = duree(k); let s = 0, av = 0, arret = calme();
    const peint = () => { g.innerHTML = image(k, s); let q = 0; v.forEach((x, i) => { if (ETAPES[k].e ? true : s >= x - .25) q = i; }); if (ETAPES[k].e) q = v.reduce((a, x, i) => Math.abs(x - s % (d / (k === 'visage' ? 1 : 2))) < Math.abs(v[a] - s % (d / (k === 'visage' ? 1 : 2))) ? i : a, 0); l.forEach((b, i) => b.classList.toggle('on', i === q)); z.classList.toggle('arret', arret); };
    if (arret) g.innerHTML = image(k, 0, true);
    z.addEventListener('click', e => { const b = e.target.closest('[data-gv]'); if (b) { s = +b.dataset.gv; arret = true; peint(); } else if (e.target.closest('[data-gpause]')) { arret = !arret; peint(); } });
    const tour = t => { if (!z.isConnected) return; if (!arret && av && t - av >= 30) { s = (s + Math.min(.1, (t - av) / 1000)) % d; peint(); } if (!av || t - av >= 30) av = t; requestAnimationFrame(tour); };
    requestAnimationFrame(tour);
  }); };
  return { dessin, film, voir: VOIR, vit, duree, vues, cles: Object.keys(ETAPES) };
})();

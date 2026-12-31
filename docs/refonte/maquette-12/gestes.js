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

  /* ---------- le personnage, de profil : des membres articulés. h hanche, n cou, k genou, a cheville, s épaule, e coude, w poignet, f bout des doigts.
     Mêmes points dans chaque posture : le passage de l'une à l'autre se calcule. ---------- */
  const P = (t, h, n, k, a, s, e, w, f, pied) => ({ t, h, n, k, a, s, e, w, f, pied });
  const POSES = {
    debout:    P([103,33,0],  [100,108],[101,57], [101,143],[99,171], [99,67],  [101,93], [103,115],[104,128], [100,176,0]),
    takbir:    P([101,33,0],  [100,108],[100,57], [101,143],[99,171], [101,68], [120,85], [129,57], [131,36],  [100,176,0]),
    fatiha:    P([103,34,4],  [100,108],[101,57], [101,143],[99,171], [99,67],  [94,94],  [115,89], [128,86],  [100,176,0]),
    mi:        P([152,56,40], [88,105], [137,75], [96,141], [91,171], [132,81], [121,104],[109,124],[101,134], [92,176,0]),
    incline:   P([150,99,72], [76,101], [134,99], [88,139], [83,171], [128,101],[108,118],[92,134], [87,148],  [84,176,0]),
    prosterne: P([152,164,104],[72,128],[134,158],[88,168], [48,170], [126,155],[117,143],[138,172],[153,175], [42,171,1]),
    leve:      P([130,91,30], [74,134], [120,108],[100,168],[54,172], [116,117],[122,143],[134,167],[147,172], [48,173,.8]),
    assis:     P([84,85,0],   [80,154], [82,106], [126,167],[68,173], [82,116], [87,141], [108,156],[123,161], [62,175,.3]),
  };
  const entre = (a, b, t) => { const m = (x, y) => typeof x === 'number' ? mix(x, y, t) : Array.isArray(x) ? x.map((v, i) => m(v, y[i])) : Object.fromEntries(Object.keys(x).map(k => [k, m(x[k], y[k])])); return m(a, b); };
  const PEAU = 'url(#ps-peau)', BORD = '#7f93ae';
  /* un membre : deux ronds et leurs tangentes */
  const cap = (p, r1, q, r2) => { const d = Math.max(Math.hypot(q[0] - p[0], q[1] - p[1]), Math.abs(r1 - r2) + .1), a = Math.atan2(q[1] - p[1], q[0] - p[0]), b = Math.acos((r1 - r2) / d), at = (c, r, x) => `${n1(c[0] + r * Math.cos(x))} ${n1(c[1] + r * Math.sin(x))}`;
    return `M${at(p, r1, a + b)}L${at(q, r2, a + b)}A${r2} ${r2} 0 ${2 * b > Math.PI ? 1 : 0} 0 ${at(q, r2, a - b)}L${at(p, r1, a - b)}A${r1} ${r1} 0 ${2 * b < Math.PI ? 1 : 0} 0 ${at(p, r1, a + b)}z`; };
  /* une seule silhouette : tous les contours d'abord, les pleins par-dessus */
  const forme = (l, plein, bord = BORD) => `<g fill="${bord}" stroke="${bord}" stroke-width="3" stroke-linejoin="round">${l.map(d => `<path d="${d}"/>`).join('')}</g><g fill="${plein}">${l.map(d => `<path d="${d}"/>`).join('')}</g>`;
  const milieu = (a, b, t = .5) => [mix(a[0], b[0], t), mix(a[1], b[1], t)];
  const pied = ([x, y, plie], cl) => `<path class="${cl}" transform="translate(${n1(x)} ${n1(y)}) rotate(${n1(plie * 62)})" d="M-8 1c-1-5 1-8 4-9l7 0c3 2 8 5 13 6 3 1 4 3 2 4-8 1-18 1-25-1z" fill="${PEAU}"/>`;
  const jambes = p => [cap(p.h, 17.5, p.n, 13), cap(p.h, 17.5, p.k, 14.5), cap(p.k, 14.5, p.a, 12.5), cap(p.h, 17, milieu(p.k, p.a, .5), 14)];
  const brasP = (p, loin) => { const main = milieu(p.w, p.f, .55), pouce = [main[0] + 3, main[1] - 5];
    const m = [cap(p.w, 4.2, p.f, 2.6), cap(p.w, 3, pouce, 1.8)]; return `<g fill="${loin ? '#8a5f52' : PEAU}">${m.map(d => `<path d="${d}"/>`).join('')}</g>${loin ? '' : `<path d="${cap(p.s, 10.5, p.e, 9)}${cap(p.e, 9, p.w, 9)}" fill="#5c6798" opacity=".35" transform="translate(-2 3)"/>`}${robe([cap(p.s, 9.5, p.e, 8), cap(p.e, 8, p.w, 8)], loin)}`; };
  const teteP = ([x, y, r]) => `<g transform="translate(${n1(x)} ${n1(y)}) rotate(${n1(r)})"><path d="M-6 1.500C-6.500 8-3 14 3 18c3 2 7 1 8-2 1-4 1.500-8 .5-11.500-2 1.500-5 1.500-7.500.5C1 4-1 1-2-1.500-4-2-5.700-1-6 1.500z" fill="url(#ps-barbe)"/><path d="M-6 1.500C-6.500 8-3 14 3 18c3 2 7 1 8-2 1-4 1.500-8 .5-11.500-3 2-8 2-11-1C-1 1-3-1-6 1.500z" fill="url(#ps-barbe)"/><path d="M-11.500-4.500C-12.500-12-9-17 0-17.200S12.200-12.500 11.800-5.500C4-3.300-4-3-11.500-4.500z" fill="url(#ps-bonnet)"/><path class="ps-brode" d="M-11.500-7.300C-4-5.800 4-6 11.800-8.200"/></g>`;
  /* le qamis : la même langue que les dunes. Une face au soleil, une face à l'ombre, un liseré de lumière ; aucun trait autour */
  let nv = 0;
  const robe = (l, loin) => { const id = 'ps-r' + (nv = (nv + 1) % 4000), d = l.join(''); return `<clipPath id="${id}">${l.map(x => `<path d="${x}"/>`).join('')}</clipPath><g fill="${loin ? '#7f8bb8' : 'url(#ps-soleil)'}">${l.map(x => `<path d="${x}"/>`).join('')}</g>${loin ? '' : `<g clip-path="url(#${id})"><g filter="url(#ps-flou)" transform="translate(-7 3)" fill="url(#ps-nuit)">${l.map(x => `<path d="${x}"/>`).join('')}</g></g>`}`; };
  const perso = p => {
    const loin = v => [v[0] - 6, v[1] - 2], L = { ...p, h: loin(p.h), n: loin(p.n), k: loin(p.k), a: loin(p.a), s: loin(p.s), e: loin(p.e), w: loin(p.w), f: loin(p.f) };
    return `<g>${brasP(L, 1)}${pied(loin(p.pied).concat(p.pied[2]), 'ps-loin')}${robe([cap(L.h, 17, L.k, 13.5), cap(L.k, 13.5, L.a, 12)], 1)}${pied(p.pied, '')}${robe(jambes(p))}${teteP(p.t)}${brasP(p)}</g>`;
  };
  /* la loupe : la main en grand, là où sa place compte */
  const trait = (d, w, c = PEAU) => `<path d="${d}" fill="none" stroke="#8a5c3d" stroke-width="${w + 1.6}" stroke-linecap="round"/><path d="${d}" fill="none" stroke="${c === PEAU ? '#dba279' : c}" stroke-width="${w}" stroke-linecap="round"/>`;
  const LOUPE = {
    takbir: ['Paume en avant', () => `<path d="M-11 24L-8 6h17l3 18z" fill="${PEAU}"/>${trait('M-8 4C-14 0-16-5-17-9', 6)}<rect x="-10" y="-6" width="20" height="18" rx="8" fill="#dba279"/>${[-7, -2, 3, 8].map((x, i) => trait(`M${x}-3V${[-19, -23, -22, -17][i]}`, 4.6)).join('')}`],
    fatiha: ['Droite sur gauche', () => `<path d="M-32 6h50v15h-50z" fill="#f4f7fb"/><path d="M14 8c10-2 18 1 20 5s-4 8-20 7z" fill="#dba279"/><path d="M32-20L6-6l8 12 22-14z" fill="#f4f7fb"/><rect x="-10" y="-4" width="24" height="15" rx="7" fill="#dba279" transform="rotate(-14)"/>${[0, 4.6, 9.2].map(y => trait(`M-6 ${y - 1}L-20 ${y + 6}`, 3.8)).join('')}`],
    incline: ['Doigts écartés', () => `<path d="M-19 40V9C-19-4-11-11 0-11S19-4 19 9v31z" fill="#eef2f7" stroke="#8fa2ba" stroke-width="1.500"/><g transform="translate(0 -15) rotate(180) scale(.55)">${mainDos}<path d="${manche}" fill="#dfe6ee" stroke="#8fa2ba" stroke-width="2.500"/></g>`],
    tashahhud: ['L’index levé', () => `<path d="M-32 8h64v20h-64z" fill="#eef2f7"/><path d="M-33-12l14-4 6 18-18 6z" fill="#f4f7fb" stroke="#8fa2ba"/><rect x="-18" y="-7" width="23" height="17" rx="8" fill="#dba279"/>${trait('M1-3C10-6 17-9 25-13', 4.6)}${[2, 6.6].map(y => trait(`M2 ${y}c6 0 7 4 2 5`, 4.2)).join('')}${trait('M-7 8c4 4 8 3 11 0', 4)}`],
    assis: ['Main à plat', () => `<path d="M-32 6h54c6 0 10 5 10 11v13h-64z" fill="#eef2f7" stroke="#8fa2ba"/><path d="M-33-10l14-4 6 17-18 5z" fill="#f4f7fb" stroke="#8fa2ba"/><rect x="-18" y="-5" width="24" height="13" rx="6" fill="#dba279"/>${[-2.5, 1.6, 5.7].map(y => trait(`M3 ${y}C11 ${y} 17 ${y + 2} 23 ${y + 5}`, 3.8)).join('')}`],
    prosterne: ['Doigts sur le sol', () => `<rect x="-34" y="13" width="68" height="24" fill="#8d3341"/><path d="M-34 13h68" stroke="#e7bd6c" stroke-width="2.500"/><path d="M-32-20l13-5 12 24-13 8z" fill="#f4f7fb" stroke="#8fa2ba"/><path d="M-19-3L-7-6C2-3 6 3 6 9c0 2-1 3-3 3h-12c-5 0-9-8-10-15z" fill="#dba279"/>${trait('M-2 9.500L23 10', 6)}${trait('M-4 3C2 2 6 5 12 9', 4.6)}<path d="M9 8.500h12" stroke="#8a5c3d" stroke-width=".8" stroke-linecap="round"/>`],
  };
  const loupe = (k, v) => { const [mot, art] = LOUPE[k]; return v < .02 ? '' : `<g opacity="${n1(v)}" transform="translate(46 40)"><circle r="33" fill="#2a2260" stroke="#f0b95a" stroke-width="2"/><clipPath id="ps-rond-${k}"><circle r="33"/></clipPath><g clip-path="url(#ps-rond-${k})">${art()}</g><text y="46" text-anchor="middle" font-size="10.5" font-weight="700" fill="#f8e3b6">${mot}</text></g>`; };
  const tapis = '<ellipse cx="82" cy="190" rx="110" ry="9" fill="#1d1436" opacity=".35"/><ellipse cx="100" cy="184" rx="86" ry="9" fill="#02070d" opacity=".45"/><path d="M22 178h156l12 11H10z" fill="url(#ps-tapis)"/><path d="M27 180.500h146M17 186.500h166" stroke="#e7bd6c" stroke-width="1.200" opacity=".75"/><path d="M10 189h180v2.500H10z" fill="#5d1f2b"/>';
  const bulle = (x, y, k, v) => `<g class="ps-bulle" transform="translate(${x} ${y}) scale(${n1(.6 + .4 * v)})" opacity="${n1(v)}"><path d="M-3 4c-4 5-8 7-12 8 4-4 4-8 4-11z" fill="#f6d79a"/><rect x="-14" y="-24" width="48" height="30" rx="13" fill="#f6d79a"/>${k === 'long' ? '<path d="M-5-16h30M-5-9.500h30M-5-3h18" stroke="#4a3210" stroke-width="3" stroke-linecap="round"/>' : k ? `<text x="10" y="-2" text-anchor="middle" font-size="20" font-weight="800" fill="#4a3210">${k}</text>` : '<circle cx="0" cy="-9" r="3.500" fill="#4a3210"/><path d="M7-15q6 6 0 12M14-19q9 10 0 20" fill="none" stroke="#4a3210" stroke-width="3.500" stroke-linecap="round"/>'}</g>`;
  const fleche = d => `<path class="ps-fleche" d="${d}"/>`;

  /* ---------- les mains : des doigts ronds et propres ---------- */
  const doigt = (d, w = 11) => `<path d="${d}" class="ps-dt1" stroke-width="${w + 2}"/><path d="${d}" class="ps-dt" stroke-width="${w}"/>`;
  const goutte = (x, y, s = 1, o = 1) => `<path transform="translate(${n1(x)} ${n1(y)}) scale(${s})" opacity="${n1(o)}" d="M0-7C3-2 5 0 5 3.500a5 5 0 0 1-10 0C-5 0-3-2 0-7z" fill="url(#ps-eau)"/>`;
  const pluie = (l, t, h) => l.map(([x, y, s], i) => { const u = (t * 1.6 + i * .37) % 1; return goutte(x, y + u * h, s, Math.min(1, (1 - u) * 2.2) * Math.min(1, u * 6)); }).join('');
  const buste = (cap = 1) => `<path d="M100 97c-10 0-16 3-24 8-24 7-42 16-47 38l-7 48h156l-7-48c-5-22-23-31-47-38-8-5-14-8-24-8z" fill="url(#ps-lin)"/><path d="M86 101c3 9 9 13 14 14 5-1 11-5 14-14" fill="none" stroke="#c4a9b8" stroke-width="2.200" stroke-linecap="round"/><path d="M100 115v52" stroke="#cbb5c6" stroke-width="2"/><path d="M50 142c5 16 6 32 4 48M150 142c-5 16-6 32-4 48" class="ps-plis1"/>
    <path d="M68 34h64v32c0 24-12 38-32 38S68 90 68 66z" fill="url(#ps-tete)"/><path d="M69 62c0 26 10 45 31 47 21-2 31-21 31-47-5 8-10 13-17 14-5-3-9-4-14-4s-9 1-14 4c-7-1-12-6-17-14z" fill="url(#ps-barbe)"/><path class="ps-poil ps-gros" d="M77 78c2 11 7 19 15 24M86 82c1 9 4 15 9 20M100 82v21M114 82c-1 9-4 15-9 20M123 78c-2 11-7 19-15 24"/>${cap ? '<path d="M67 36c-1-19 11-30 33-30s34 11 33 30c-20-5-46-5-66 0z" fill="url(#ps-bonnet)"/><path class="ps-brode" d="M67 30c20-5 46-5 66 0"/>' : ''}`;
  /* une main vue de dos, doigts vers le haut, poignet en 0,0 ; le pouce à gauche */
  const mainDos = `<path d="M-13 34L-10 4h21l4 30z" fill="${PEAU}"/>${doigt('M-12-8C-20-14-23-20-24-27', 10)}<path d="M-14-2c-2-10-3-20-1-27h27c3 8 3 18 0 28-3 6-9 9-13 9s-10-3-13-10z" fill="${PEAU}"/>${doigt('M-10-26C-11-38-12-46-12-52', 9.500)}${doigt('M-2-28C-2-42-3-50-3-58', 9.500)}${doigt('M6-27C7-40 7-47 7-54', 9.500)}${doigt('M13-24C15-33 16-39 16-44', 8.500)}`;
  const manche = 'M-24 130L-17 26c9-5 24-5 33 0l8 104z';
  const bras = (x, y, r, sym) => `<g transform="translate(${n1(x)} ${n1(y)}) scale(${sym} 1) rotate(${n1(r)})">${mainDos}<path d="${manche}" fill="url(#ps-lin)"/><path d="M-17.500 25c10-5 25-5 34 0l.5 6c-10-5-25-5-35 0z" fill="url(#ps-ourlet)"/></g>`;
  const lisse = t => t * t * (3 - 2 * t), clamp = v => Math.max(0, Math.min(1, v));
  const EAU = {
    /* le visage : les deux mains pleines d'eau montent devant, puis descendent ; l'eau coule de la barbe */
    /* le visage : les deux mains pleines d'eau montent jusqu'au front, puis descendent sur tout le visage jusqu'au menton */
    visage: t => { const monte = lisse(clamp(t / .3)), desc = lisse(clamp((t - .4) / .48)), y = mix(mix(180, 92, monte), 164, desc);
      return `<g transform="translate(24 16) scale(.92)">${buste()}${desc > .05 ? `<g class="ps-filet" opacity="${n1(desc)}"><path d="M68 58c-3 16 0 32 8 44M132 58c3 16 0 32-8 44M88 104c0 8 1 12 0 20M112 104c0 8-1 12 0 20"/></g>` : ''}${bras(74, y, 7, 1)}${bras(126, y, 7, -1)}${pluie([[64, 110, 1], [100, 120, 1.100], [136, 110, 1]], t * 2, 46)}</g><path class="ps-fleche" d="M25 34v66m-8-10l8 11 8-11"/><text x="25" y="25" text-anchor="middle" font-size="12" font-weight="800" fill="#fff0cf">front</text><text x="25" y="118" text-anchor="middle" font-size="12" font-weight="800" fill="#fff0cf">menton</text>`; },
    /* le bras : l'autre main frotte, jusqu'au coude */
    bras: t => { const u = (1 - Math.cos(t * Math.PI * 4)) / 2, x = mix(58, 140, u);
      const corps = [cap([22, 122], 11, [58, 120], 14), cap([58, 120], 14, [150, 124], 24), cap([150, 126], 24, [166, 58], 21), cap([154, 134], 20, [158, 136], 18)];
      return `${[[30, 112, 4, 100], [28, 122, 2, 120], [32, 131, 8, 139]].map(([a, b, c, d]) => doigt(`M${a} ${b}L${c} ${d}`, 10)).join('')}${doigt('M50 108C44 96 36 92 28 92', 10)}${forme(corps, PEAU, '#c08a63')}
        ${forme([cap([163, 66], 28, [178, 14], 31)], 'url(#ps-lin)', '#c9b6cf')}<path d="M135 62c16 12 40 14 56 6l-2 14c-16 8-38 6-52-4z" fill="#fff"/>
        <circle cx="156" cy="130" r="25" fill="none" stroke="#f0b95a" stroke-width="3" stroke-dasharray="5 4"/><text x="156" y="178" text-anchor="middle" font-size="13" font-weight="800" fill="#fff0cf">coude</text><path class="ps-fleche" d="M28 166h92m-9-7l10 7-10 7M37 159l-10 7 10 7"/>
        <g transform="translate(${n1(x)} 100) scale(.78)"><path d="M-30-112L30-104 24-30h-40z" fill="url(#ps-lin)"/><path d="M-20-36c14 5 30 5 46 0l-2 11c-12 4-30 4-42 0z" fill="#fff"/><path d="M-14-28h34l3 26h-40z" fill="${PEAU}"/><path d="M-20-6c10-9 38-9 46 0 3 10 2 20-2 28h-42c-5-9-5-19-2-28z" fill="${PEAU}" stroke="#b98058" stroke-width="1"/>${[-13, -1, 11].map(a => doigt(`M${a} 18C${a - 2} 30 ${a - 2} 40 ${a} 50`, 11)).join('')}${doigt('M22 16C23 26 23 34 22 42', 10)}</g>
        ${pluie([[48, 142, 1], [78, 146, 1.200], [108, 150, 1]], t * 2, 34)}`; },
    /* la tête, vue de dessus, sans visage : du devant jusqu'à la nuque, puis retour ; les oreilles avec */
    tete: t => { const u = (1 - Math.cos(t * Math.PI * 4)) / 2, y = mix(166, 62, u), retour = (t * 2) % 1 > .5;
      const main = (sx) => `<g transform="translate(${100 + sx * 24} ${n1(y)}) scale(${-sx * .82} .82) rotate(14)">${mainDos}<path d="${manche}" fill="url(#ps-lin)"/></g>`;
      return `<ellipse cx="46" cy="100" rx="9" ry="15" fill="${PEAU}"/><ellipse cx="154" cy="100" rx="9" ry="15" fill="${PEAU}"/><ellipse cx="100" cy="96" rx="52" ry="64" fill="url(#ps-barbe)"/><ellipse cx="100" cy="96" rx="36" ry="48" fill="none" stroke="#8a654a" stroke-width="2" stroke-dasharray="2 8" stroke-linecap="round"/>${main(-1)}${main(1)}<path class="ps-fleche" d="${retour ? 'M176 48v104m-8-10l8 11 8-11' : 'M176 152V48m-8 10l8-11 8 11'}"/><text x="100" y="22" text-anchor="middle" font-size="12" font-weight="800" fill="#fff0cf">nuque</text><text x="34" y="172" text-anchor="middle" font-size="12" font-weight="800" fill="#fff0cf">devant</text><text x="174" y="174" text-anchor="middle" font-size="12" font-weight="800" fill="#fff0cf">${retour ? '2. retour' : '1. aller'}</text>`; },
    /* le pied : une main tient, l'autre frotte, jusqu'à la cheville */
    pieds: t => { const x = Math.cos(t * Math.PI * 4) * 20;
      return `<path d="M96 0h66l6 62c-24 8-52 8-78 0z" fill="url(#ps-lin)"/><path d="M112 4c0 24-2 40-6 58M134 4c1 24 2 42 1 62M152 4c3 24 6 42 8 58" class="ps-plis1"/>
        ${[[37, 141, 8], [45, 137, 7.500], [53, 134, 7]].reverse().map(([a, b, w]) => `<ellipse cx="${a}" cy="${b}" rx="${w}" ry="${w * .8}" fill="#c08660"/>`).join('')}<path d="M108 66h46c0 22 4 36 8 50 5 20 1 36-14 39-32 4-84 4-116 1-14-1-20-10-15-18 4-6 12-7 20-6 20-5 42-14 55-28 11-12 15-20 16-38z" fill="${PEAU}"/><path d="M19 141c1-4 5-6 9-6" stroke="#fbe6d2" stroke-width="3.500" stroke-linecap="round" fill="none"/><path d="M37 134c4 3 6 8 5 13" stroke="#a8704c" stroke-width="1.500" stroke-linecap="round" fill="none" opacity=".7"/><path d="M134 104a9 9 0 0 1 15 6" stroke="#a8704c" stroke-width="2" stroke-linecap="round" fill="none" opacity=".6"/>
        <path class="ps-filet" d="M20 131c30-4 56-14 74-34 5-6 8-10 10-14M158 90c4 14 9 28 9 40 0 14-6 24-14 28"/>
        <g transform="translate(${n1(82 + x)} ${n1(104 - x * .42)}) rotate(-24)"><path d="M-26-120h60L22-26h-38z" fill="url(#ps-lin)"/><path d="M-19-34c14 5 30 5 43 0l-2 10c-12 4-28 4-40 0z" fill="#fff"/><path d="M-13-26h32l4 24h-38z" fill="${PEAU}"/>${doigt('M-17 0C-27 6-31 14-32 21', 11)}<path d="M-18-8c8-7 34-7 42 0 2 8 2 14 0 20h-42c-3-6-3-13 0-20z" fill="${PEAU}"/>${doigt('M-13 8C-15 19-15 26-13 33', 11)}${doigt('M-2 10C-3 22-3 30-2 37', 11)}${doigt('M9 10C9 22 9 29 9 36', 11)}${doigt('M20 8C21 18 21 24 20 30', 10)}</g>
        <path d="M89 54c26 8 54 8 80 0l1 11c-28 9-56 9-82 0z" fill="#fff"/>
        <circle cx="140" cy="132" r="13" fill="none" stroke="#f0b95a" stroke-width="3" stroke-dasharray="5 4"/><text x="148" y="110" text-anchor="middle" font-size="11.5" font-weight="800" fill="#fff" style="paint-order:stroke" stroke="#7a4434" stroke-width="3" stroke-linejoin="round">cheville</text><text x="166" y="174" text-anchor="middle" font-size="12" font-weight="800" fill="#fff0cf">talon</text>
        <g transform="translate(36 42)"><circle r="33" fill="#2a2260" stroke="#f0b95a" stroke-width="2"/><path d="M-4-25c10-1 15 7 13 17-2 8 0 13 0 21 0 8-6 13-12 12-8-1-10-9-8-18 1-7-3-12-3-19 0-8 4-13 10-13z" fill="#dba279"/>${[[-9, -28, 4], [-1, -30, 3.4], [5, -28, 3], [10, -24, 2.6]].map(([a, b, r]) => `<circle cx="${a}" cy="${b + 2}" r="${r}" fill="#dba279"/>`).join('')}<text y="45" text-anchor="middle" font-size="10.5" font-weight="700" fill="#f8e3b6">dessous aussi</text></g>
        ${pluie([[40, 154, 1], [66, 158, 1.100], [94, 158, 1], [122, 158, 1.200]], t * 2, 32)}`; },
  };

  /* ---------- les étapes : les postures traversées, puis la parole. fondu = on ne sait pas, d'après la source, comment on y va ---------- */
  const ETAPES = {
    debout: { v: ['debout'], dit: 'Un homme debout' },
    takbir: { v: ['debout', 'takbir'], parle: '', main: 'takbir', dit: 'Debout, il lève les mains et dit le takbir' },
    fatiha: { v: ['takbir', 'fatiha'], parle: 'long', main: 'fatiha', dit: 'Debout, main droite sur la gauche, il récite' },
    incline: { v: ['takbir', 'mi', 'incline'], main: 'incline', dit: 'Il s’incline, les mains sur les genoux' },
    releve: { v: ['incline', 'mi', 'takbir'], main: 'takbir', ombre: 'incline', dit: 'Il se relève en levant les mains', f: 'M168 74c-2-22-16-36-38-42m10-7l-11 6 7 10' },
    prosterne: { v: ['debout', 'prosterne'], fondu: 1, main: 'prosterne', dit: 'Il est prosterné' },
    redresse: { v: ['prosterne', 'leve', 'assis'], main: 'assis', ombre: 'prosterne', dit: 'Il se redresse', f: 'M172 142c0-24-14-46-42-58m12-6l-13 5 6 12' },
    entre: { v: ['prosterne', 'leve', 'assis', 'leve', 'prosterne'], but: 'assis', main: 'assis', dit: 'Il est assis entre deux prosternations', deux: 1 },
    tashahhud: { v: ['assis'], parle: 'long', main: 'tashahhud', dit: 'Assis, il récite, l’index levé' },
    salut: { v: ['assis'], parle: '2', main: 'assis', dit: 'Assis, il salue deux fois' },
    visage: { e: 1, dit: 'Il lave son visage, du front au menton', im: [.32, .62, .86] },
    bras: { e: 1, dit: 'Une main lave l’autre bras jusqu’au coude', im: [0, .12, .25] },
    tete: { e: 1, dit: 'Ses mains mouillées passent sur toute la tête', im: [0, .13, .25] },
    pieds: { e: 1, dit: 'Une main lave le pied jusqu’à la cheville', im: [.25, .12, 0] },
  };
  const pBulle = p => p === 'assis' ? [132, 74] : [148, 30];
  const pas = 1.5, pause = 1.3;
  const duree = k => { const s = ETAPES[k]; return s.e ? 4.4 : s.v.length > 1 ? pause + (s.v.length - 1) * (s.fondu ? 1 : pas / 2) + 2.6 : 4; };
  /* l'image à l'instant s (en secondes) ; fin = l'image arrêtée, qui dit tout */
  const image = (k, s, fin, petit) => {
    const e = ETAPES[k]; if (e.e) return EAU[k](fin ? e.im[1] : s / duree(k) % 1);
    const n = e.v.length, but = e.but || e.v[n - 1]; let corps;
    if (fin) corps = perso(POSES[but]);
    else if (n === 1) { const r = Math.sin(s * 1.57) * .5, p = POSES[but]; corps = perso({ ...p, n: [p.n[0], p.n[1] + r * 1.4], s: [p.s[0], p.s[1] + r * 1.4] }); }
    else if (e.fondu) { const u = lisse(clamp(s - pause)); corps = `<g opacity="${n1(1 - u)}">${perso(POSES[e.v[0]])}</g><g opacity="${n1(u)}">${perso(POSES[but])}</g>`; }
    else { let x = (s - pause) / (pas / 2); if (k === 'entre' && x > 2) x = Math.max(2, x - 1.6); x = Math.max(0, Math.min(n - 1, x)); if (n === 3) x = lisse(x / 2) * 2; const i = Math.min(n - 2, Math.floor(x)); corps = perso(entre(POSES[e.v[i]], POSES[e.v[i + 1]], x - i)); }
    const [bx, by] = pBulle(but);
    const mots = e.parle === undefined ? '' : e.parle === '2' ? (fin ? bulle(bx, by, '1', 1) + bulle(bx + 14, by + 38, '2', 1) : bulle(bx, by, '1', lisse(clamp((s - .4) * 3))) + bulle(bx + 14, by + 38, '2', lisse(clamp((s - 1.800) * 3)))) : bulle(bx, by, e.parle, fin ? 1 : lisse(clamp((s - .4) * 3)));
    const ombre = fin && e.ombre ? `<g opacity=".2">${perso(POSES[e.ombre])}</g>` : '', fl = e.f && fin ? fleche(e.f) : '';
    const deux = fin && e.deux ? `<g opacity=".2">${perso(POSES.prosterne)}</g>` : '';
    return tapis + ombre + deux + corps + fl + mots + (e.main && !petit ? loupe(e.main, fin || n === 1 ? 1 : lisse(clamp((s - pause - (n - 1) * (e.fondu ? 1 : pas / 2)) * 2.5))) : '');
  };
  /* ce qui n'a pas encore sa source dans le dépôt, écrit sur le dessin */
  const VOIR = k => ({ takbir: 'Mains aux épaules ou aux oreilles : les deux sont rapportés', releve: 'Mains levées : Ibn ʿUmar (Bukhari, Muslim)', fatiha: 'Sahl ibn Saʿd (Bukhari 740). La hauteur : à vérifier', incline: 'Abu Humayd (Bukhari), Waʾil : doigts écartés', prosterne: 'Waʾil : doigts serrés. La descente : à vérifier', tashahhud: 'Ibn ʿUmar (Muslim 580)', entre: 'Ibn ʿUmar (Muslim 580)', salut: 'Ibn ʿUmar (Muslim 580)', redresse: 'Ibn ʿUmar (Muslim 580)', tete: 'ʿAbdullah ibn Zayd (Bukhari, Tirmidhi)' })[k] || (ETAPES[k].e ? 'Dessin à vérifier' : 'Pieds : à vérifier');
  const DEFS = `<svg id="ps-defs" width="0" height="0" style="position:absolute" aria-hidden="true"><defs>
    <linearGradient id="ps-manteau" x1="1" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#ffffff"/><stop offset=".5" stop-color="#eef1f5"/><stop offset="1" stop-color="#b4c2d4"/></linearGradient>
    <filter id="ps-flou" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation="3.2"/></filter>
    <linearGradient id="ps-soleil" gradientUnits="userSpaceOnUse" x1="0" y1="20" x2="0" y2="180"><stop offset="0" stop-color="#fffaf0"/><stop offset="1" stop-color="#ffe3cf"/></linearGradient><linearGradient id="ps-nuit" gradientUnits="userSpaceOnUse" x1="0" y1="20" x2="0" y2="180"><stop offset="0" stop-color="#dfe0f2"/><stop offset="1" stop-color="#9a9fcb"/></linearGradient>
    <linearGradient id="ps-lin" x1="1" y1=".1" x2="0" y2=".5"><stop offset="0" stop-color="#fffaf0"/><stop offset=".42" stop-color="#ffeedd"/><stop offset=".62" stop-color="#dcd6ea"/><stop offset="1" stop-color="#a7a6cf"/></linearGradient><linearGradient id="ps-ourlet" x1="1" y1="0" x2="0" y2="0"><stop offset="0" stop-color="#fff"/><stop offset="1" stop-color="#cfcae6"/></linearGradient><linearGradient id="ps-tete" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#7a5a63"/><stop offset="1" stop-color="#4a3233"/></linearGradient>
    <linearGradient id="ps-robe" x1="1" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#e9eef4"/><stop offset="1" stop-color="#9dafc5"/></linearGradient>
    <linearGradient id="ps-ombre" gradientUnits="userSpaceOnUse" x1="0" y1="60" x2="0" y2="160"><stop offset="0" stop-color="#f2f5f9"/><stop offset="1" stop-color="#b4c2d4"/></linearGradient>
    <linearGradient id="ps-bonnet" x1=".8" y1="0" x2=".1" y2="1"><stop offset="0" stop-color="#fff"/><stop offset="1" stop-color="#c3cedb"/></linearGradient>
    <linearGradient id="ps-barbe" x1="1" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#6b4a35"/><stop offset="1" stop-color="#36231a"/></linearGradient>
    <linearGradient id="ps-peau" x1=".8" y1="0" x2=".2" y2="1"><stop offset="0" stop-color="#f3c39a"/><stop offset=".5" stop-color="#dda27a"/><stop offset="1" stop-color="#b5765c"/></linearGradient>
    <linearGradient id="ps-tapis" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#7a2a38"/><stop offset=".5" stop-color="#a23d4b"/><stop offset="1" stop-color="#7a2a38"/></linearGradient>
    <linearGradient id="ps-eau" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#d6f3ff"/><stop offset="1" stop-color="#55b6ea"/></linearGradient></defs></svg>`;
  const poseDefs = () => { if (!document.getElementById('ps-defs')) document.body.insertAdjacentHTML('beforeend', DEFS); };
  const svg = (k, d, cl, plus = '') => `<svg class="ps-des ${ETAPES[k].e ? 'ps-eau' : ''} ${cl}" viewBox="0 0 200 196" role="img" aria-label="${ETAPES[k].dit}" ${plus}>${d}</svg>`;
  const dessin = (k, cl = '', s) => { poseDefs(); return svg(k, image(k, s, s === undefined, /mini|moy/.test(cl)), cl); };
  /* les images d'un mouvement : trois au plus, dans l'ordre */
  const vues = k => { const e = ETAPES[k], d = duree(k); return e.e ? e.im.map(x => x * d) : e.v.length === 1 ? [] : e.fondu ? [0, d - .1] : k === 'entre' ? [0, pause + pas + .5, d - .1] : [0, pause + pas / 2, d - .1]; };
  const film = k => { poseDefs(); const v = vues(k);
    return `<div class="ps-film" data-g="${k}"><button class="ps-scene" data-gpause aria-label="Arrêter ou relancer le mouvement">${svg(k, image(k, 0), 'ps-grand')}</button>${v.length ? `<div class="ps-bande">${v.map((s, i) => `<button data-gv="${s}" aria-label="Image ${i + 1} sur ${v.length}">${svg(k, image(k, s, false, true), 'ps-petit')}<b>${i + 1}</b></button>`).join('')}</div>` : ''}</div>`; };
  const calme = () => matchMedia('(prefers-reduced-motion: reduce)').matches;
  /* branche les films visibles ; chacun s'arrête seul quand il quitte la page */
  const vit = boite => { boite?.querySelectorAll('.ps-film:not([data-vit])').forEach(z => {
    z.dataset.vit = 1; const k = z.dataset.g, g = z.querySelector('.ps-grand'), l = [...z.querySelectorAll('[data-gv]')], v = l.map(b => +b.dataset.gv), d = duree(k); let s = 0, av = 0, arret = calme();
    const peint = () => { g.innerHTML = image(k, s); let q = 0; v.forEach((x, i) => { if (ETAPES[k].e ? true : s >= x - .25) q = i; }); if (ETAPES[k].e) q = v.reduce((a, x, i) => Math.abs(x - s % (d / (k === 'visage' ? 1 : 2))) < Math.abs(v[a] - s % (d / (k === 'visage' ? 1 : 2))) ? i : a, 0); l.forEach((b, i) => b.classList.toggle('on', i === q)); z.classList.toggle('arret', arret); };
    if (arret) g.innerHTML = image(k, 0, true);
    z.addEventListener('click', e => { const b = e.target.closest('[data-gv]'); if (b) { s = +b.dataset.gv; arret = true; peint(); } else if (e.target.closest('[data-gpause]')) { arret = !arret; peint(); } });
    const tour = t => { if (!z.isConnected) return; if (!arret && av && t - av >= 30) { s = (s + Math.min(.1, (t - av) / 1000) * (ETAPES[k].e || s >= pause && s < d - 2.6 ? .22 : 1)) % d; peint(); } if (!av || t - av >= 30) av = t; requestAnimationFrame(tour); };
    requestAnimationFrame(tour);
  }); };
  return { dessin, film, voir: VOIR, vit, duree, vues, cles: Object.keys(ETAPES) };
})();

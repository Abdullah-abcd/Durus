  const VILLE = scene('La ville au loin', 'Posée sur sa colline, le soir', 61,
    c => { ciel(c, [[0, '#1e1238'], [.34, '#55305e'], [.56, '#b4656e'], [.7, '#f5ae70'], [1, '#f5ae70']]); halo(c, W * .5, H * .68, W * .95, '#ffc98a', .65); lune(c, W * .24, H * .14, W * .05); },
    [[2.2, c => { dune(c, W * .12, H * .625, W * .5, W * .8, H * .74, ['#c9808a', '#b4707f'], ['#8a5a7e', '#9a6480'], '#e8a080'); dune(c, W * .92, H * .645, W * .6, W * .4, H * .75, ['#c9808a', '#b4707f'], ['#8a5a7e', '#9a6480'], '#e8a080'); }],
     [.5, c => { const cl = ['#d98a78', '#8c4c68'], om = ['#7a466c', '#4a2c54'], x = W * .52, y = H * .682;
        minaret(c, x - W * .15, y, W * .022, H * .115, cl, om); minaret(c, x + W * .15, y, W * .022, H * .115, cl, om);
        bloc(c, x - W * .12, y, W * .24, H * .045, cl, om, .72); coupole(c, x - W * .08, y - H * .045, W * .032, cl, om); coupole(c, x + W * .08, y - H * .045, W * .032, cl, om); coupole(c, x, y - H * .045, W * .07, ['#eba080', '#a85a6c'], om);
        for (const k of [-.07, -.035, .035, .07]) fenetre(c, x + W * k, y - H * .014, W * .011, H * .013); fenetre(c, x, y - H * .006, W * .024, H * .025);
        village(c, H * .7, .08, .9, 5, 15, .012, .036, ['#c47a72', '#7c4262'], ['#6a3a62', '#42264e'], .5);
        village(c, H * .722, .02, .94, 12, 14, .012, .032, ['#a86470', '#633458'], ['#562e58', '#341e46'], .55);
        /* la colline : elle porte le village, rien ne flotte */
        c.beginPath(); c.moveTo(-9, H * .755); c.bezierCurveTo(W * .2, H * .712, W * .7, H * .718, W + 9, H * .748); c.lineTo(W + 9, H + 9); c.lineTo(-9, H + 9); c.closePath(); c.fillStyle = degr(c, H * .72, H * .9, '#8a4a68', '#3c2250'); c.fill(); }],
     [.6, c => sol(c, H * .775, ['#c8706e', '#7c4266'], ['#52285a', '#6a3862'], '#c8787a')],
     [.7, c => dune(c, W * .72, H * .89, W * .8, W * .55, H * 1.12, ['#7c3e62', '#331a40'], ['#22102e', '#261232'], '#4c2444')]], .34);

  const LAC = scene('La tente au bord du lac', 'Vue de loin, près d’un petit feu', 67,
    c => { ciel(c, [[0, '#05202c'], [.32, '#0f4452'], [.55, '#3f7d7c'], [.68, '#b8cda4'], [1, '#b8cda4']]); halo(c, W * .76, H * .58, W * .9, '#f0e6b0', .5); lune(c, W * .74, H * .15, W * .055); },
    [[2.4, c => dune(c, W * .16, H * .56, W * .6, W * .8, H * .69, ['#6c9a94', '#4f807e'], ['#356668', '#44746f'], '#a8c0a0')],
     [1.2, c => dune(c, W * .76, H * .59, W * .85, W * .5, H * .7, ['#4f8884', '#2c5c62'], ['#163e48', '#245056'], '#7fa494')],
     [.5, c => { eau(c, H * .675, [[0, '#8fb49c'], [.12, '#3c7474'], [.45, '#154750'], [1, '#06222c']], W * .74, '#fff0c0'); reflets(c, W * .42, H * .775, '#ffb45a', 22); }],
     [.4, c => { c.beginPath(); c.moveTo(-9, H * .748); c.bezierCurveTo(W * .25, H * .738, W * .55, H * .748, W * .72, H * .77); c.bezierCurveTo(W * .5, H * .79, W * .2, H * .8, -9, H * .815); c.closePath(); c.fillStyle = degr(c, H * .74, H * .815, '#a08e62', '#34463e'); c.fill();
        tente(c, W * .27, H * .764, W * .2, H * .052); halo(c, W * .47, H * .768, W * .12, '#ff9a40', .55); }],
     [.8, c => dune(c, W * .86, H * .875, W * .95, W * .5, H * 1.12, ['#2f5a58', '#102e34'], ['#06181e', '#081c22'], '#1c3c40')]], .42,
    flamme(.47, .769));

  const ROCHERS = scene('Le grand rocher', 'Un seul massif, loin dans le désert', 71,
    c => { ciel(c, [[0, '#27163c'], [.32, '#6e2f55'], [.56, '#cf6a5c'], [.72, '#ffbe72'], [1, '#ffbe72']]); halo(c, W * .2, H * .66, W * .95, '#ffd590', .75); },
    [[.5, c => soleil(c, W * .18, H * .635, W * .06)],
     [.5, c => { roche(c, P([[.34, .84], [.38, .665, 8], [.43, .655, 4], [.45, .565, 8], [.5, .548, 6], [.62, .552, 10], [.66, .575, 3], [.75, .57, 8], [.79, .6, 5], [.81, .66, 4], [.88, .672, 8], [.94, .84]]), .66, ['#f09a70', '#a4485e'], ['#8a3c62', '#5e2c56']);
        roche(c, P([[.8, .84], [.85, .64, 5], [.87, .622, 7], [.93, .62, 7], [.96, .65, 4], [1.04, .84]]), .55, ['#e58a68', '#96445e'], ['#7c3660', '#542854']); }],
     [.7, c => dune(c, W * .14, H * .715, W * .5, W * .95, H * .82, ['#f0a06e', '#c0646a'], ['#8c4668', '#a0546a'], '#f0a476')],
     [.6, c => sol(c, H * .735, ['#e08a68', '#a04e66'], ['#6a325a', '#823e62'], '#e09070')],
     [.7, c => dune(c, W * .7, H * .875, W * .8, W * .55, H * 1.12, ['#8c4660', '#3a1c40'], ['#24102e', '#281232'], '#4c2444')]], .32);

  const LAMPE = scene('La fenêtre', 'Chez soi, la lanterne sur le rebord', 73,
    c => { ciel(c, [[0, '#14163c'], [.3, '#3c2c60'], [.5, '#9c5670'], [.6, '#e8956a'], [1, '#e8956a']]); lune(c, W * .62, H * .3, W * .04); },
    [[1.6, c => { dune(c, W * .3, H * .545, W * .4, W * .6, H * .62, ['#c07078', '#94546c'], ['#64406a', '#7a4c6c'], '#d88c74'); dune(c, W * .8, H * .57, W * .6, W * .3, H * .66, ['#a45c74', '#6c3c62'], ['#48305c', '#553460'], '#b86c70'); }],
     [.5, c => { const x0 = W * .2, x1 = W * .8, haut = H * .23, bas = H * .665, sol = H * .83;
        const mur = () => { c.beginPath(); c.rect(-9, -9, W + 18, H + 18); arche(c, x0, x1, haut, bas); };
        mur(); c.fillStyle = degr(c, 0, H, '#24122e', '#3a1c34'); c.fill('evenodd');
        c.save(); mur(); c.clip('evenodd'); halo(c, W / 2, bas, W * .85, '#ff9a50', .5); c.restore();
        /* l'épaisseur du mur puis le cadre et les croisillons de bois */
        c.save(); c.beginPath(); arche(c, x0, x1, haut, bas); c.clip();
        c.beginPath(); arche(c, x0, x1, haut, bas); arche(c, x0 + W * .035, x1 - W * .035, haut + H * .018, bas); c.fillStyle = lin(c, x0, 0, x1, 0, [[0, '#6c344a'], [.35, '#b4665a'], [.65, '#a45a54'], [1, '#4a2240']]); c.fill('evenodd');
        c.strokeStyle = '#3a1c2c'; c.lineWidth = 4 * u; c.beginPath(); c.moveTo(W / 2, haut); c.lineTo(W / 2, bas); c.moveTo(x0, H * .43); c.lineTo(x1, H * .43); c.stroke(); c.restore();
        /* le rebord qui avance : dessus éclairé, face, et son ombre sur le mur */
        c.fillStyle = degr(c, bas + H * .032, bas + H * .075, 'rgba(14,4,22,.6)', 'rgba(14,4,22,0)'); c.fillRect(W * .15, bas + H * .032, W * .7, H * .045);
        c.fillStyle = degr(c, bas, bas + H * .012, '#f0b478', '#c87c58'); poly(c, [[W * .18, bas], [W * .82, bas], [W * .86, bas + H * .012], [W * .14, bas + H * .012]]); c.fill();
        c.fillStyle = degr(c, bas + H * .012, bas + H * .034, '#8c4a4c', '#5c2c40'); poly(c, [[W * .14, bas + H * .012], [W * .86, bas + H * .012], [W * .86, bas + H * .034, 3], [W * .14, bas + H * .034, 3]]); c.fill();
        /* le rideau, retenu d'un côté */
        const rideau = () => { c.beginPath(); c.moveTo(W * .06, H * .17); c.lineTo(W * .33, H * .17); c.bezierCurveTo(W * .3, H * .34, W * .2, H * .44, W * .16, H * .52); c.bezierCurveTo(W * .2, H * .6, W * .2, H * .72, W * .22, sol); c.lineTo(W * .04, sol); c.bezierCurveTo(W * .09, H * .7, W * .1, H * .6, W * .1, H * .52); c.bezierCurveTo(W * .06, H * .42, W * .05, H * .3, W * .06, H * .17); c.closePath(); };
        rideau(); c.fillStyle = lin(c, W * .04, 0, W * .33, 0, [[0, '#3c1630'], [.3, '#8c3448'], [.5, '#5a2040'], [.75, '#a04450'], [1, '#64263e']]); c.fill();
        c.fillStyle = '#e8b46c'; c.beginPath(); c.ellipse(W * .128, H * .52, W * .042, H * .006, 0, 0, TAU); c.fill(); c.fillRect(W * .03, H * .165, W * .94, 4 * u);
        /* le sol de la pièce et le tapis */
        c.fillStyle = degr(c, sol, H, '#5c2c3a', '#1c0c20'); c.fillRect(-9, sol, W + 18, H - sol + 9); c.fillStyle = 'rgba(255,190,130,.25)'; c.fillRect(-9, sol, W + 18, 2 * u);
        c.fillStyle = degr(c, H * .855, H, '#8a3440', '#3c1430'); poly(c, [[W * .2, H * .862], [W * .8, H * .862], [W * 1.02, H], [-W * .02, H]]); c.fill(); c.strokeStyle = 'rgba(232,180,108,.55)'; c.lineWidth = 3 * u; poly(c, [[W * .235, H * .878], [W * .765, H * .878], [W * .945, H * .985], [W * .055, H * .985]]); c.stroke();
        halo(c, W * .5, H * .9, W * .5, '#ffb45a', .28); halo(c, W / 2, bas, W * .5, '#ffb45a', .5); }],
     [.4, c => { c.fillStyle = 'rgba(30,8,24,.45)'; c.beginPath(); c.ellipse(W * .57, H * .671, W * .075, H * .004, 0, 0, TAU); c.fill(); lanterne(c, W * .57, H * .67, W * .12, H * .165); }]], .16,
    lueur(.57, .6, .18, '#ffb050', .25));


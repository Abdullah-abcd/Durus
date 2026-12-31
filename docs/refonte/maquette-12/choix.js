/* Le comparateur : ce qui a changé (le plus récent en haut), le choix qui reste, puis « Mon appli ». Garde ses choix ici, et les envoie : base (choix/<id>) ET commentaire qui réveille Claude. */
(() => {
'use strict';
const MAQUETTE = 'durus-look-v3', CLE = 'durus-look-3', $ = s => document.querySelector(s), ic = MiniApp.ic;
/* ce qui a changé : un appui, et on le voit dans le vrai écran */
/* le plus récent en haut, numéroté : « le nouveau 3 » suffit pour en parler. `demo` : l'écran montré, si ce n'est pas `k` */
const NEUFS = [
  { k: 'trois', nom: 'Que 3 minutes', i: 'Clock', im: 'pic', n: 1, d: 'Jour chargé : la leçon avance de 3 min, une carte, et c’est réussi.' },
  { k: 'arrivee', nom: 'Arriver en confiance', i: 'Cadenas', im: 'maison', n: 1, d: 'Une vidéo d’abord, puis son vrai prénom. Touche Rejoindre.' },
  { k: 'partage', demo: 'whatsapp', nom: 'Par WhatsApp', i: 'Send', im: 'mer', n: 1, d: 'Dans Durus, ou juste la vidéo. Touche le lien pour voir.' },
  { k: 'pourtoi', demo: 'recues', nom: 'Tout ce que tu reçois', i: 'Films', im: 'pierres', n: 1, d: 'Recommandé ou envoyé dans le chat. Glisse d’une personne à l’autre.' },
  { k: 'ens', nom: 'La vidéo de la semaine', i: 'Gens', im: 'village', n: 1, d: 'Chacun propose. Touche un cœur : la plus aimée passe lundi.' },
  { k: 'phrases', nom: 'Tes phrases à toi', i: 'Chat', im: 'plume', n: 1, d: 'Touche + et écris-la une fois. Elle marche aussi dans les vidéos.' },
  { k: 'barre', nom: 'Les cœurs sur la barre', i: 'Heart', im: 'lac-rose', n: 1, d: 'Touche un rond : tu vas à ce moment. Glisse aussi ton doigt.' },
  { k: 'son', nom: 'Paysage et savant', i: 'Wave', im: 'monts', n: 1, d: 'Le savant derrière sa voix. Se retire dans « À ma façon ».' },
  { k: 'sortes', nom: 'Un fond par carte', i: 'Words', im: 'dunes', n: 1, d: 'Mot arabe, question, liste, hadith : un paysage chacun.' },
  { k: 'chapitres', nom: 'Un livre en chapitres', i: 'OpenBook', im: 'lampe', n: 1, d: 'Un long livre est coupé en petits chapitres qu’on arrive à finir.' },
  { k: 'mosquee', demo: 'semaine', nom: 'Une vraie mosquée', i: 'Mosquee', im: 'route', n: 1, d: 'Dôme, minarets, croissant : on la reconnaît. Vendredi, en vert.' },
  { k: 'reglages', demo: 'facon', nom: 'La nuit seulement', i: 'Crescent', im: 'dunes-nuit', n: 1, d: 'Le mode jour est retiré. Rien à faire : la nuit reste partout.' },
  { k: 'bienvenue', nom: 'Le chat expliqué', i: 'Chat', im: 'the', d: 'À la première ouverture. Touche la croix pour fermer.' },
  { k: 'moment', nom: 'Envoyer un moment', i: 'Extrait', im: 'route', d: 'Touche les trois points, Envoyer, puis Un petit passage.' },
  { k: 'reac', nom: 'Réagir en direct', i: 'Heart', im: 'maison', d: 'Touche le cœur ou les mains. Puis « Chez Mère » en haut.' },
  { k: 'reco', nom: 'Recommander', i: 'Heart', im: 'lampe', d: 'Sans ton nom, si tu n’oses pas le dire. Touche Recommander.' },
  { k: 'coran', nom: 'Coran', i: 'OpenBook', im: 'dunes-nuit', d: 'Un appui et ça joue. Tes passages sont juste dessous.' },
  { k: 'zikr', nom: 'Invocations', i: 'Crescent', im: 'lac', d: 'Matin et soir, dans l’ordre. Répéter et comprendre, si tu veux.' },
  { k: 'partout', nom: 'Écouter partout', i: 'Casque', im: 'route', d: 'Ça continue en bas. Recule de 15 s, ta place est gardée.' },
  { k: 'famille', nom: 'Famille', i: 'Gens', im: 'maison', d: 'Touche le haut-parleur : le message se lit tout haut.' },
  { k: 'explorer', nom: 'Explorer', i: 'Search', im: 'pierres', d: 'Une question, des Shorts, une Pause, ou un sujet.' },
  { k: 'carte', nom: 'Carte et vidéo', i: 'Link', im: 'livres', d: 'Chaque carte ramène à la seconde exacte de la vidéo.' },
  { k: 'raconte', nom: 'Raconte', i: 'Mic', im: 'the', d: 'Ta voix reste sur la leçon, et revient avec tes cartes.' },
  { k: 'aide', nom: 'Coup de main', i: 'Main', im: 'lampe', d: 'Envoie le passage exact. On te répond dessus.' },
];
/* les lots (lot-*.js) ajoutent leurs nouveautés en tête ; celles d'avant passent sous « Avant » */
if (window.NEUFS_LOTS?.length) { NEUFS.forEach(x => delete x.n); const l = window.NEUFS_LOTS; NEUFS.unshift(...l.filter(x => x.v === window.VERSION).map(x => ({ ...x, n: 1 })), ...l.filter(x => x.v !== window.VERSION)); }
let num = 0; for (const x of NEUFS) if (x.n) x.n = ++num;
const Q = [
  { k: 'liste', nom: 'Longues listes', q: 'Une longue liste ?', i: 'Layers', c: 'A', demo: 'liste', v: { A: ['Ligne par ligne', 'plume'], B: ['Tout d’un coup', 'livres'] } },
];
const DIT = { liste: { A: 'chaque ligne se découvre, seule l’oubliée revient', B: 'toutes les lignes en même temps' } };
const NOUV = 0, N = Q.length, MOI = N + 1;
const neuf = () => Date.now().toString(36) + '-' + Math.random().toString(36).slice(2, 10);
let E = { choix: {}, vus: [], pas: 0, envoi: null, moi: neuf(), fil: '' };
try { const x = JSON.parse(localStorage.getItem(CLE)); if (x && x.choix) E = { ...E, ...x }; } catch { /* stockage fermé */ }
for (const e of Q) if (!e.v[E.choix[e.k]]) delete E.choix[e.k];
if (!Array.isArray(E.vus)) E.vus = []; E.pas = Math.min(MOI, Math.max(0, E.pas | 0));
let garde = false;
const garder = () => { try { localStorage.setItem(CLE, JSON.stringify(E)); garde = true; } catch { garde = false; } };
garder();
const reste = () => Q.filter(e => !E.choix[e.k]), sig = c => Q.map(e => c[e.k] || '-').join('');
const quest = () => Q[E.pas - 1];
let vu = 'A', tiroir = null, sur = '', nid = -1, enCours = false, long = false, plein = false, indice = 0;

/* ---------- envoyer ---------- */
const auPlus = (p, ms, sinon) => { let t; return Promise.race([p, new Promise(ok => { t = setTimeout(ok, ms, sinon); })]).finally(() => clearTimeout(t)); };
const pause = ms => new Promise(ok => setTimeout(ok, ms));
let com = null, refus = '';
const chargeCom = Promise.resolve().then(() => window.claude?.use?.('comments')).then(c => { com = c || null; }).catch(() => {});
const base = async () => window.claude?.use ? auPlus(Promise.resolve(claude.use('db')).catch(() => null), 10000, null) : null;
const fiche = (type, choix, at, vus = []) => ({ type, choix: { ...choix }, vus: [...vus], texte: Q.map(e => `${e.nom} : ${choix[e.k] ? choix[e.k] + ' (' + e.v[choix[e.k]][0] + ', ' + DIT[e.k][choix[e.k]] + ')' : 'pas encore choisi'}`).concat('Changements regardés : ' + vus.filter(k => NEUFS.some(x => x.k === k)).length + ' sur ' + NEUFS.length).join('\n'), reste: Q.filter(e => !choix[e.k]).map(e => e.k), at, maquette: MAQUETTE, projet: 'Durus', de: 'choix' });
async function stocker(m) {
  const db = await base(); if (!db) return false;
  const f = fiche(m.type, m.choix, m.at, m.vus), d = db.doc('choix/' + m.id);
  await d.set(f);
  for (const ms of [0, 700, 2000]) { // relu dans la base : c'est là que Claude lit
    if (ms) await pause(ms);
    const s = await auPlus(Promise.resolve().then(() => d.get()).catch(() => null), 4000, null);
    if (s?.exists && !s.metadata?.fromCache && s.data()?.texte === f.texte) return true;
  }
  return false;
}
/* mêmes appels que « prevenir » de micro.js : ce commentaire réveille le fil qui a mis la maquette en ligne */
async function prevenir(m) {
  if (!com) await auPlus(chargeCom, 3000);
  if (!com) { refus = 'absent'; return false; }
  const f = fiche(m.type, m.choix, m.at, m.vus);
  const text = 'RETOUR DE MAQUETTE. ' + (m.type === 'validation' ? 'VISUEL VALIDÉ' : 'Choix pas encore complets') + ' dans « ' + MAQUETTE + ' » :\n' + f.texte + '\n'
    + 'Fiche : choix/' + m.id + ' dans la base de cette maquette (absente : son envoi n’a pas fini, il va réessayer).\n'
    + 'Fil qui tient cette maquette : lis tous les choix/ et retours/ sans « lu », écris {lu: heure UTC} dessus, puis continue. Règles : /channel_private/retour-micro.md. Tout autre fil ne fait rien.';
  const ici = async () => com.sendToClaude({ anchor: await com.anchorFor(document.querySelector('main') || document.body), text });
  try {
    const r = await (E.fil ? com.sendToClaude({ threadId: E.fil, text }).catch(x => { if (!/not_found|reply_limit/.test(x?.code)) throw x; E.fil = ''; return ici(); }) : ici());
    E.fil = r?.threadId || E.fil; refus = ''; return true;
  } catch (x) { refus = /consent|grant|denied|declin|permission/.test(x?.code || '') ? 'permission' : 'panne'; return false; }
}
async function envoyer(type) {
  if (enCours) return;
  let m = E.envoi;
  // réessayer le même choix garde la même fiche ; un choix changé en fait une neuve
  if (!m || m.type !== type || sig(m.choix) !== sig(E.choix) || m.db && m.dit) m = E.envoi = { id: neuf(), type, choix: { ...E.choix }, vus: [...E.vus], at: Date.now(), db: false, dit: false };
  enCours = true; long = false; garder(); bas();
  const tLong = setTimeout(() => { long = true; bas(); }, 4000);
  const note = k => v => { if (v && !m[k]) { m[k] = true; garder(); if (!enCours) bas(); } return v; };
  // les deux partent tout de suite : Claude n'accepte ce message que juste après son appui
  const p = [m.dit || prevenir(m).then(note('dit')), m.db || stocker(m).catch(() => false).then(note('db'))];
  await Promise.all([auPlus(p[0], 60000, false), auPlus(p[1], 30000, false)]);
  clearTimeout(tLong); enCours = false; garder(); bas();
}
/* à chaque « Je choisis » : une seule fiche « en cours », sans réveiller Claude. Rien n'est affiché : seul l'envoi compte. */
const auFur = async () => { try { const db = await base(); if (db) await db.doc('choix/encours-' + E.moi).set(fiche('en cours', E.choix, Date.now(), E.vus)); } catch { /* gardé ici */ } };

/* ---------- le micro : le texte s'écrit dans la barre du haut, entre « retour » et le micro ; l'appli garde sa taille ---------- */
const ombre = () => document.querySelector('retour-micro')?.shadowRoot;
const om = s => ombre()?.querySelector(s);
const ouvert = () => om('.barre')?.hidden === false;
const ouvrirMic = () => { if (!ouvert()) om('.rond')?.click(); };
/* le même bouton : ouvrir, reprendre après une pause, ou fermer (les mots restent) */
const parler = () => { if (!ouvert()) return ouvrirMic(); om(['pause', 'veille', 'geste', 'grand'].includes(om('.barre').dataset.e) ? '.bascule' : '.fermer')?.click(); };
/* la barre du micro se pose sur la place libre du haut */
function placer() {
  const h = document.querySelector('retour-micro'), e = document.body.classList.contains('dicte') ? $('#bande') : $('#haut');
  if (!h || !e) return;
  const r = e.getBoundingClientRect(), m = r === null || e.id === 'bande' ? 0 : 8;
  h.style.setProperty('--bx', r.left + m + 'px'); h.style.setProperty('--bw', r.width - 2 * m + 'px');
  h.style.setProperty('--by', (e.id === 'bande' ? r.top : r.bottom + 2) + 'px');
}
/* chaque écran ou menu ouvert pendant qu'il parle s'écrit entre crochets dans son texte */
let ecranApp = '', tLieu = 0;
const lieu = () => { const ici = E.pas === NOUV ? nid < 0 ? 'Ce qui a changé' : 'Nouveauté ' + NEUFS[nid].nom : quest() ? quest().nom + ', ' + quest().v[vu][0] : 'Mon appli';
  return ici + (E.pas === NOUV && nid < 0 && !plein || !ecranApp ? '' : ' · ' + ecranApp) + (plein ? ' · en grand' : ''); };
/* après un envoi raté, rien ne pousse ses mots hors de la vue */
const rate = () => om('.reessayer')?.hidden === false;
const noter = () => { clearTimeout(tLieu); tLieu = setTimeout(() => { if (ouvert() && !rate()) window.RetourMicro.contexte(lieu()); }, 120); };
(() => {
  const o = ombre(); if (!o) return;
  const s = document.createElement('style');
  s.textContent = `.tout{position:fixed!important;left:var(--bx)!important;top:var(--by)!important;right:auto!important;bottom:auto!important;width:var(--bw)!important;margin:0!important;gap:6px}
.rond,.mini,.croix,.encore,.tout .plein,.tout .reduire,.fermer{display:none!important}
.haut:not(:has(.etat[data-e=envoi],.etat[data-e=envoye],.etat[data-e=recu])){display:none!important}
.barre{order:-1;min-height:44px;padding:1px 1px 1px 11px;border-radius:22px;border-width:2px}
.barre textarea{font-size:13.5px;line-height:20px;min-width:0}
.barre[data-e=pause] .fermer{display:grid!important}
.barre .envoyer,.barre .fermer{width:36px;height:38px;flex:none}
.etat{min-height:40px;font-size:15px;font-weight:700}
.arrive{width:100%;justify-content:center}
.arrive:not(.non){background:#1e7a52;border-color:#7fe0b0;color:#fff;font-size:15px;min-height:46px;border-radius:23px;padding:6px 14px}
.arrive:not(.non) .petit{color:#fff;border-color:#ffffff66}`;
  o.append(s);
  const barre = o.querySelector('.barre');
  const suivre = () => { const d = !barre.hidden, avant = document.body.classList.contains('dicte'); document.body.classList.toggle('dicte', d); $('#haut .mic')?.classList.toggle('on', d); placer(); if (d && !avant) noter(); };
  new MutationObserver(suivre).observe(barre, { attributes: true, attributeFilter: ['hidden'] });
  new MutationObserver(() => $('#haut .mic')?.classList.toggle('garde', o.querySelector('.rond').classList.contains('garde'))).observe(o.querySelector('.rond'), { attributes: true, attributeFilter: ['class'] });
  addEventListener('resize', placer);
  // ce que dit le micro après un envoi se pose dans une place à lui, jamais sur le titre
  const tout1 = o.querySelector('.tout'), ecart = () => { const v = Math.ceil(tout1.getBoundingClientRect().bottom - $('#haut').getBoundingClientRect().bottom) + 6; document.body.style.setProperty('--avis', (tout1.offsetHeight && v > 12 ? v : 0) + 'px'); };
  new ResizeObserver(ecart).observe(tout1); new MutationObserver(() => requestAnimationFrame(ecart)).observe(tout1, { attributes: true, subtree: true, attributeFilter: ['hidden'] });
})();
document.addEventListener('ecran', ev => { if (ev.detail !== ecranApp) { ecranApp = ev.detail; noter(); } });

/* ---------- dessin ---------- */
const config = () => { const c = {}; Q.forEach((e, i) => { c[e.k] = i === E.pas - 1 ? vu : E.choix[e.k] || e.c; }); return c; };
const depart = () => quest() ? { demo: quest().demo } : E.pas === NOUV && nid >= 0 ? { demo: NEUFS[nid].demo || NEUFS[nid].k } : {};
const monter = d => MiniApp.monter($('#tel'), config(), { ...depart(), ...d });
const vus = () => NEUFS.filter(x => E.vus.includes(x.k)).length, vuTout = () => vus() >= NEUFS.length, CHOIX = N > 1 ? N + ' choix' : 'choix';
function haut() {
  $('#haut').innerHTML = plein ? `<button class="hic" data-c="menu" aria-label="Menu des essais">${ic('Grid')}</button><button class="hic pl-n" data-c="voisin:-1" aria-label="Essai d’avant">${ic('Back')}</button><button class="hic pl-n" data-c="voisin:1" aria-label="Essai suivant">${ic('Right')}</button>${micro()}${grand()}<button class="hic pl-cache" data-c="cacher" aria-label="Cacher ou montrer les boutons">${ic('Down')}</button><div id="bande"></div>`
    : `<button class="hic" data-c="avant" aria-label="Avant" ${E.pas || nid >= 0 ? '' : 'disabled'}>${ic('Back')}</button><nav class="noeuds" aria-label="Étapes"><button data-c="pas:0" class="ide ${E.pas === NOUV ? 'ici' : ''} ${vuTout() ? 'ok' : ''}" aria-label="Ce qui a changé">${ic(vuTout() ? 'Check' : 'Star')}</button>${Q.map((e, i) => `<button data-c="pas:${i + 1}" class="${i + 1 === E.pas ? 'ici' : ''} ${E.choix[e.k] ? 'ok' : ''}" aria-label="${e.nom}${E.choix[e.k] ? ', choisi ' + e.v[E.choix[e.k]][0] : ''}" ${i + 1 === E.pas ? 'aria-current="step"' : ''}>${E.choix[e.k] ? ic('Check') : i + 1}</button>`).join('')}<button data-c="pas:${MOI}" class="fin ${E.pas === MOI ? 'ici' : ''}" aria-label="Mon appli">${ic('Short')}</button></nav><div id="bande"></div>${micro()}${grand()}`;
  placer();
}
const grand = () => `<button class="hic grand" data-c="plein" aria-label="${plein ? 'Quitter le plein écran' : 'Plein écran'}"><svg class="ic" viewBox="0 0 24 24" aria-hidden="true"><path d="${plein ? 'M4 9h5V4M20 9h-5V4M4 15h5v5M20 15h-5v5' : 'M9 4H4v5M15 4h5v5M9 20H4v-5M15 20h5v-5'}"/></svg></button>`;
const micro = () => `<button class="hic mic ${ouvert() ? 'on ' : ''}${ombre()?.querySelector('.rond')?.classList.contains('garde') ? 'garde' : ''}" data-c="parler" aria-label="Parler à Claude">${ic('Mic')}</button>`;
function question() {
  const l = E.pas === NOUV && nid < 0;
  document.body.classList.toggle('enliste', l);
  $('#question').innerHTML = `<h1>${E.pas === NOUV ? l ? 'Version ' + window.VERSION : NEUFS[nid].nom : quest()?.q || 'Mon appli'}</h1>${l ? '' : `<button data-c="plein">${ic('SmallWindow')}En grand</button>`}`;
  $('#liste').innerHTML = l ? NEUFS.map((x, i) => `${!i ? '<h2>Nouveau</h2>' : !x.n && NEUFS[i - 1].n ? '<h2>Avant</h2>' : ''}<button data-c="neuf:${i}" class="${E.vus.includes(x.k) ? 'vu1' : ''} ${x.n ? 'neuf1' : ''}" style="background-image:${MiniApp.img(x.im)}"><i>${ic(E.vus.includes(x.k) ? 'Check' : x.i)}</i>${x.nom}${x.n ? `<em>Nouveau ${x.n}</em>` : ''}</button>`).join('') : '';
}
function basEcran() {
  const e = quest(), b = $('#bas');
  if (E.pas === NOUV) {
    const x = NEUFS[nid];
    b.innerHTML = !x ? `<button class="choisir" data-c="${vuTout() ? 'pas:1' : 'neuf:' + NEUFS.findIndex(y => !E.vus.includes(y.k))}">${ic('PlayFilled')}${vuTout() ? (N > 1 ? 'Voir mes ' : 'Voir le ') + CHOIX : vus() ? 'Continuer' : 'Me montrer'}</button>${vuTout() ? '' : `<button class="second" data-c="pas:1">${N > 1 ? 'Aller aux' : 'Aller au'} ${CHOIX}${ic('Right')}</button>`}`
      : `<div class="chg"><i>${ic(x.i)}</i><p>${x.d}</p></div><div class="rangb"><button class="second" data-c="liste">${ic('Grid')}Tout</button><button class="choisir" data-c="${nid + 1 < NEUFS.length ? 'neuf:' + (nid + 1) : 'pas:1'}">${nid + 1 < NEUFS.length ? 'Suivant' : (N > 1 ? 'Mes ' : 'Le ') + CHOIX}${ic('Right')}</button></div>`;
    return;
  }
  if (e) {
    const pris = E.choix[e.k] === vu;
    b.innerHTML = `<div class="variantes" role="group" aria-label="${e.q}">${Object.entries(e.v).map(([l, [t, im]]) => `<button data-c="var:${l}" style="background-image:${MiniApp.img(im)}" class="${l === vu ? 'on' : ''}" aria-pressed="${l === vu}"><span><b>${t}</b>${l === e.c ? `<small>${ic('Star')}Conseillé</small>` : ''}</span>${E.choix[e.k] === l ? `<span class="pris">${ic('Check')}</span>` : ''}</button>`).join('')}</div>
      <button class="choisir ${pris ? 'pris2' : ''}" data-c="choisir">${pris ? ic('Check') + 'Choisi · Suite' : 'Je choisis « ' + e.v[vu][0] + ' »'}</button>`;
    return;
  }
  const r = reste(), m = E.envoi, meme = m && sig(m.choix) === sig(E.choix), type = r.length ? 'partiel' : 'validation', rien = r.length === N;
  if (indice > Date.now()) { b.innerHTML = '<div class="indice" role="status">Dis ce qui manque, puis envoie.</div>'; return; }
  const ok = meme && m.db && m.dit, rate = meme && !ok && !enCours;
  // un envoi en cours ou raté s'ouvre tout seul : il ne doit pas se cacher
  if (!(tiroir ?? (enCours || rate))) { b.innerHTML = `<button class="fini ${ok ? 'ok' : ''}" data-c="ouvrir">${ic(ok ? 'Check' : rate ? 'Bell' : 'Check')}${ok ? m.type === 'validation' ? 'Visuel validé' : 'Choix envoyés' : rate ? 'Pas envoyé' : 'Fini'}</button>`; return; }
  let h = '';
  if (sur && !enCours && !meme) h = `<h2>${sur === 'validation' ? 'Valider ces choix ?' : 'Envoyer ces choix ?'}</h2><ul class="mes">${Q.map(x => `<li>${ic(x.i)}<span>${x.nom}</span><b>${E.choix[x.k] ? x.v[E.choix[x.k]][0] : 'Pas choisi'}</b></li>`).join('')}</ul>
    <button class="choisir" data-c="envoyer:${sur}">${ic('Send')}Confirmer</button><button class="second" data-c="retourt">Retour</button>`;
  else {
    if (r.length) h += `<div class="reste"><small>Reste</small>${r.map(x => `<button data-c="pas:${Q.indexOf(x) + 1}">${ic(x.i)}${x.nom}</button>`).join('')}</div>`;
    if (enCours) h += `<div class="avis" role="status"><i class="tourne"></i><span><b>J’envoie</b>${long ? '<small>Si une fenêtre s’ouvre, accepte.</small>' : ''}</span></div>`;
    else if (ok) h += `<div class="avis ok" role="status">${ic('Check')}<span><b>${m.type === 'validation' ? 'Visuel validé' : 'Choix envoyés'}</b><small>Claude est prévenu.</small></span></div>`;
    else if (meme) h += `<div class="avis non" role="alert">${ic('Bell')}<span><b>${m.db ? 'Claude n’est pas prévenu' : m.dit ? 'Envoi pas fini' : 'Pas envoyé'}</b><small>${!m.dit && refus === 'permission' ? 'Permission refusée. Réessaie, puis accepte.' : garde ? 'Tes choix sont gardés sur ce téléphone.' : 'Garde cette page ouverte.'}</small></span></div><button class="choisir" data-c="envoyer:${type}">${ic('Retry')}Réessayer</button>`;
    else if (!rien) h += `<button class="choisir" data-c="confirmer:${type}">${ic(r.length ? 'Send' : 'Check')}${r.length ? 'Envoyer mes choix' : 'Valider'}</button>`;
    h += `<div class="rangb"><button class="second" data-c="plein">${ic('PlayFilled')}L’essayer</button><button class="second" data-c="manque">${ic('Mic')}Il manque…</button></div><button class="second" data-c="fermer">Fermer</button>`;
  }
  b.innerHTML = `<button class="voilet" data-c="fermer" aria-label="Fermer"></button><div class="tiroir" role="dialog">${h}</div>`;
}
/* un second appui trop rapide ne doit pas répondre à la question qui vient d'arriver */
let libre = 0;
const verrou = () => document.querySelectorAll('#bas [data-c="choisir"], #bas [data-c^="envoyer:"]').forEach(x => { x.disabled = Date.now() < libre; });
const bloquer = () => { libre = Date.now() + 900; verrou(); setTimeout(verrou, 920); };
/* un message au micro resté sans « Claude est prévenu » : micro.js ne le redit plus après un rechargement */
const HISTO = 'retour-micro-envois:' + MAQUETTE;
const envois = () => { try { const l = JSON.parse(localStorage.getItem(HISTO)); return Array.isArray(l) ? l : []; } catch { return []; } };
const oublies = new Set(envois().filter(e => e.dit !== true && !e.lu).map(e => e.id));
const perdus = () => envois().filter(e => oublies.has(e.id) && e.dit !== true && !e.lu);
let redit = false;
async function redire() {
  if (redit) return;
  redit = true; bas();
  if (!com) await auPlus(chargeCom, 3000);
  for (const e of perdus()) {
    const text = 'RETOUR DE MAQUETTE. Le propriétaire a donné un retour au micro dans « ' + MAQUETTE + ' » : retours/' + e.id + ' dans la base.\nFil qui tient cette maquette : lis tous les retours/ sans « lu ». Règles : /channel_private/retour-micro.md. Tout autre fil ne fait rien.';
    try {
      await auPlus(Promise.resolve().then(async () => com.sendToClaude({ anchor: await com.anchorFor(document.querySelector('main')), text })).then(() => {
        localStorage.setItem(HISTO, JSON.stringify(envois().map(x => x.id === e.id ? { ...x, dit: true } : x)));
      }), 60000);
    } catch { /* la bannière reste */ }
  }
  redit = false; bas();
}
function bas() {
  basEcran();
  if (perdus().length) $('#bas').insertAdjacentHTML('afterbegin', `<div class="avis non perdu" role="alert">${ic('Bell')}<span><b>Claude n’est pas prévenu</b><small>de ton message au micro</small></span><button data-c="redire" ${redit ? 'disabled' : ''}>${ic('Retry')}Réessayer</button></div>`);
  verrou();
}
function tout(d) {
  document.body.classList.toggle('engrand', plein);
  haut(); question(); bas(); monter(d); placer(); noter();
  try { history.replaceState(history.state, '', '#' + (E.pas === NOUV ? nid < 0 ? 'change' : 'change-' + NEUFS[nid].k : quest() ? quest().k + '-' + vu : 'mon-appli')); } catch { /* cadre fermé */ }
}
function pas(n) {
  E.pas = n; nid = -1; tiroir = null; sur = ''; const e = quest(); if (e) vu = E.choix[e.k] || e.c;
  garder(); tout();
}
const suivant = () => { const s = Q.findIndex((x, i) => i + 1 > E.pas && !E.choix[x.k]), d = Q.findIndex(x => !E.choix[x.k]); return s >= 0 ? s + 1 : d >= 0 ? d + 1 : MOI; };
const C = {
  avant() { if (E.pas === NOUV && nid > 0) return C.neuf(nid - 1); pas(Math.max(0, E.pas - 1)); }, pas(n) { pas(+n); },
  var(l) { vu = l; tout(); }, liste() { nid = -1; tout(); },
  neuf(n) { if (plein) E.pas = NOUV; nid = +n; const k = NEUFS[nid].k; if (!E.vus.includes(k)) E.vus.push(k); garder(); tout(); },
  menu() { E.pas = NOUV; nid = -1; tiroir = null; sur = ''; garder(); tout(); },
  voisin(d) { const i = E.pas === NOUV && nid >= 0 ? nid + +d : +d > 0 ? 0 : NEUFS.length - 1; C.neuf((i + NEUFS.length) % NEUFS.length); if (E.pas !== NOUV) { E.pas = NOUV; tout(); } },
  cacher() { document.body.classList.toggle('pl-rien'); placer(); },
  plein() {
    plein = !plein; document.body.classList.remove('pl-rien'); if (plein) { tiroir = null; sur = ''; bas(); } document.body.classList.toggle('engrand', plein); haut();
    // comme dans la vraie appli : la mise à jour est proposée à chaque ouverture, tant qu'elle n'est pas faite
    question(); if (plein && E.pas === MOI && !MiniApp.aJour()) monter({ maj: true }); placer(); noter();
  },
  choisir() {
    const avant = E.pas; E.choix[quest().k] = vu; garder(); auFur();
    haut(); bas(); setTimeout(() => { if (E.pas === avant) { pas(suivant()); bloquer(); } }, 350);
  },
  envoyer, parler, redire,
  ouvrir() { tiroir = true; bas(); }, fermer() { tiroir = false; sur = ''; bas(); },
  confirmer(t) { sur = t; bas(); bloquer(); }, retourt() { sur = ''; bas(); },
  manque() { tiroir = false; sur = ''; indice = Date.now() + 9000; bas(); setTimeout(bas, 9100); ouvrirMic(); },
};
addEventListener('resize', () => plein && placer());
document.addEventListener('click', ev => { const b = ev.target.closest('[data-c]'); if (!b) return; const [f, a] = b.dataset.c.split(':'); C[f](a); });
pas(E.pas);
/* ---------- le nom de l'écran affiché, pour la page qui montre la maquette (QG). Rien quand elle est ouverte seule. ---------- */
(async () => {
  const embed = await window.claude?.use?.('embed').catch(() => null);
  if (!embed?.emit) return;
  // ouverte seule, embed existe aussi : notre micro ne se cache que si une page nous a vraiment passé quelque chose
  const recu = await Promise.resolve(embed.input?.()).catch(() => null);
  if (recu && Object.keys(recu).length) document.body.classList.add('embarque'); // la page qui montre la maquette a son propre micro
  let dernier = '', t = 0;
  const dire = () => { const ecran = lieu(); if (ecran === dernier) return; dernier = ecran; try { embed.emit({ ecran }); } catch (e) { /* page seule */ } };
  const bientot = () => { t ||= setTimeout(() => { t = 0; dire(); }, 150); }; /* les dessins animés changent sans arrêt : on n’attend pas le calme */
  new MutationObserver(bientot).observe(document.getElementById('page'), { childList: true, subtree: true });
  document.addEventListener('ecran', bientot);
  dire();
})();

})();

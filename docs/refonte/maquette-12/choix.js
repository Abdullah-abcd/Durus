/* Le comparateur : 4 questions, 5 idées à garder ou enlever, puis « Mon appli ». Garde ses choix ici, et les envoie : base (choix/<id>) ET commentaire qui réveille Claude. */
(() => {
'use strict';
const MAQUETTE = 'durus-look-v2', CLE = 'durus-look-2', $ = s => document.querySelector(s), ic = MiniApp.ic;
const Q = [
  { k: 'couleur', nom: 'Couleurs', q: 'Nuit ou jour ?', i: 'Crescent', c: 'A', v: { A: ['Nuit', 'dunes-nuit'], B: ['Jour', 'lac-jour'] } },
  { k: 'accueil', nom: 'Ouverture', q: 'Quand tu ouvres ?', i: 'Sun', c: 'A', v: { A: ['Un bouton', 'monts'], B: ['La radio', 'mer'] } },
  { k: 'sentier', nom: 'Sentier', q: 'Quel sentier ?', i: 'Path', c: 'A', v: { A: ['La montée', 'route'], B: ['Les livres', 'livres-4'] } },
  { k: 'menu', nom: 'Menu', q: 'Quel menu ?', i: 'Grid', c: 'A', v: { A: ['5 onglets', 'dunes'], B: ['3 gros', 'maison'] } },
];
const DIT = {
  couleur: { A: 'fond sombre, paysages de nuit', B: 'fond clair, couleurs de Durus essai' },
  accueil: { A: 'un seul gros bouton, la leçon du jour', B: 'la radio joue déjà, on tourne les chaînes' },
  sentier: { A: 'un chemin qui monte dans le paysage', B: 'une bibliothèque, la tranche se dore' },
  menu: { A: 'Aujourd’hui, Sentier, Coran, Shorts, Famille', B: 'Aujourd’hui, Coran, Famille ; Sentier et Shorts dans Aujourd’hui' },
};
const ID = MiniApp.IDEES, N = Q.length, IDE = N, MOI = N + 1;
const neuf = () => Date.now().toString(36) + '-' + Math.random().toString(36).slice(2, 10);
let E = { choix: {}, idees: {}, pas: 0, envoi: null, moi: neuf(), fil: '' };
try { const x = JSON.parse(localStorage.getItem(CLE)); if (x && x.choix) E = { ...E, ...x }; } catch { /* stockage fermé */ }
for (const e of Q) if (!e.v[E.choix[e.k]]) delete E.choix[e.k];
E.idees = E.idees || {}; E.pas = Math.min(MOI, Math.max(0, E.pas | 0));
let garde = false;
const garder = () => { try { localStorage.setItem(CLE, JSON.stringify(E)); garde = true; } catch { garde = false; } };
garder();
const reste = () => Q.filter(e => !E.choix[e.k]), sig = (c, i) => Q.map(e => c[e.k] || '-').join('') + ID.map(x => i?.[x.k] === undefined ? '-' : +i[x.k]).join('');
let vu = 'A', nid = 0, enCours = false, long = false, plein = false, indice = 0;

/* ---------- envoyer ---------- */
const auPlus = (p, ms, sinon) => { let t; return Promise.race([p, new Promise(ok => { t = setTimeout(ok, ms, sinon); })]).finally(() => clearTimeout(t)); };
const pause = ms => new Promise(ok => setTimeout(ok, ms));
let com = null, refus = '';
const chargeCom = Promise.resolve().then(() => window.claude?.use?.('comments')).then(c => { com = c || null; }).catch(() => {});
const base = async () => window.claude?.use ? auPlus(Promise.resolve(claude.use('db')).catch(() => null), 10000, null) : null;
const fiche = (type, choix, at, idees = {}) => ({ type, choix: { ...choix }, idees: { ...idees }, texte: Q.map(e => `${e.nom} : ${choix[e.k] ? choix[e.k] + ' (' + e.v[choix[e.k]][0] + ', ' + DIT[e.k][choix[e.k]] + ')' : 'pas encore choisi'}`).concat(ID.map(x => `Idée « ${x.nom} » : ${idees[x.k] === undefined ? 'pas répondu' : idees[x.k] ? 'garder' : 'enlever'}`)).join('\n'), reste: Q.filter(e => !choix[e.k]).map(e => e.k), at, maquette: MAQUETTE, projet: 'Durus', de: 'choix' });
async function stocker(m) {
  const db = await base(); if (!db) return false;
  const f = fiche(m.type, m.choix, m.at, m.idees), d = db.doc('choix/' + m.id);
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
  const f = fiche(m.type, m.choix, m.at, m.idees);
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
  if (!m || m.type !== type || sig(m.choix, m.idees) !== sig(E.choix, E.idees) || m.db && m.dit) m = E.envoi = { id: neuf(), type, choix: { ...E.choix }, idees: { ...E.idees }, at: Date.now(), db: false, dit: false };
  enCours = true; long = false; garder(); bas();
  const tLong = setTimeout(() => { long = true; bas(); }, 4000);
  const note = k => v => { if (v && !m[k]) { m[k] = true; garder(); if (!enCours) bas(); } return v; };
  // les deux partent tout de suite : Claude n'accepte ce message que juste après son appui
  const p = [m.dit || prevenir(m).then(note('dit')), m.db || stocker(m).catch(() => false).then(note('db'))];
  await Promise.all([auPlus(p[0], 60000, false), auPlus(p[1], 30000, false)]);
  clearTimeout(tLong); enCours = false; garder(); bas();
}
/* à chaque « Je choisis » : une seule fiche « en cours », sans réveiller Claude. Rien n'est affiché : seul l'envoi compte. */
const auFur = async () => { try { const db = await base(); if (db) await db.doc('choix/encours-' + E.moi).set(fiche('en cours', E.choix, Date.now(), E.idees)); } catch { /* gardé ici */ } };

/* ---------- le micro : dans la barre du haut, jamais posé sur un bouton ---------- */
const ombre = () => document.querySelector('retour-micro')?.shadowRoot;
const parler = () => { const r = ombre()?.querySelector('.rond'); if (r) r.click(); };
(() => {
  const o = ombre(); if (!o) return;
  const s = document.createElement('style'); s.textContent = '.rond,.tout:has(.rond:not([hidden])) .haut{display:none!important}.mini{left:auto!important;right:12px!important;top:var(--mini,53px)!important}'; o.append(s);
  // réduit, il prend la place de « Essayer en grand », sans rien couvrir
  const mini = o.querySelector('.mini'), suivre = () => document.body.classList.toggle('dicte', !mini.hidden);
  new MutationObserver(suivre).observe(mini, { attributes: true, attributeFilter: ['hidden'] });
  new MutationObserver(() => $('.mic')?.classList.toggle('garde', o.querySelector('.rond').classList.contains('garde'))).observe(o.querySelector('.rond'), { attributes: true, attributeFilter: ['class'] });
})();

/* ---------- dessin ---------- */
const config = () => { const c = { idees: { ...E.idees }, neuf: E.pas !== IDE }; Q.forEach((e, i) => { c[e.k] = i === E.pas ? vu : E.choix[e.k] || e.c; }); if (E.pas === IDE) delete c.idees[ID[nid].k]; return c; };
function depart() {
  const e = Q[E.pas];
  if (E.pas === IDE) return { idee: ID[nid].k };
  return e?.k === 'sentier' ? { vue: 'sentier' } : e?.k === 'menu' ? { eclair: '.onglets, .duo' } : {};
}
const monter = d => MiniApp.monter($('#tel'), config(), { ...depart(), ...d });
function haut() {
  const rep = ID.filter(x => E.idees[x.k] !== undefined).length;
  $('#haut').innerHTML = plein ? `<button class="hret" data-c="plein" aria-label="Revenir au choix">${ic('Back')}<b>Revenir</b></button>${micro()}`
    : `<button class="hic" data-c="avant" aria-label="Avant" ${E.pas ? '' : 'disabled'}>${ic('Back')}</button><nav class="noeuds" aria-label="Étapes">${Q.map((e, i) => `<button data-c="pas:${i}" class="${i === E.pas ? 'ici' : ''} ${E.choix[e.k] ? 'ok' : ''}" aria-label="${e.nom}${E.choix[e.k] ? ', choisi ' + e.v[E.choix[e.k]][0] : ''}" ${i === E.pas ? 'aria-current="step"' : ''}>${E.choix[e.k] ? ic('Check') : i + 1}</button>`).join('')}<button data-c="pas:${IDE}" class="ide ${E.pas === IDE ? 'ici' : ''} ${rep === ID.length ? 'ok' : ''}" aria-label="Idées">${ic(rep === ID.length ? 'Check' : 'Star')}</button><button data-c="pas:${MOI}" class="fin ${E.pas === MOI ? 'ici' : ''}" aria-label="Mon appli">${ic('Short')}</button></nav>${micro()}`;
}
const micro = () => `<button class="hic mic ${ombre()?.querySelector('.rond')?.classList.contains('garde') ? 'garde' : ''}" data-c="parler" aria-label="Parler à Claude">${ic('Mic')}</button>`;
function question() {
  $('#question').innerHTML = `<h1>${E.pas === IDE ? 'Idées pour toi' : Q[E.pas]?.q || 'Mon appli'}</h1><button data-c="plein">${ic('SmallWindow')}En grand</button>`;
}
function basEcran() {
  const e = Q[E.pas], b = $('#bas');
  if (e) {
    const pris = E.choix[e.k] === vu;
    b.innerHTML = `<div class="variantes" role="group" aria-label="${e.q}">${Object.entries(e.v).map(([l, [t, im]]) => `<button data-c="var:${l}" style="background-image:${MiniApp.img(im)}" class="${l === vu ? 'on' : ''} ${im === 'lac-jour' ? 'clairv' : ''}" aria-pressed="${l === vu}"><span><b>${t}</b>${l === e.c ? `<small>${ic('Star')}Conseillé</small>` : ''}</span>${E.choix[e.k] === l ? `<span class="pris">${ic('Check')}</span>` : ''}</button>`).join('')}</div>
      <button class="choisir ${pris ? 'pris2' : ''}" data-c="choisir">${pris ? ic('Check') + 'Choisi · Suite' : 'Je choisis « ' + e.v[vu][0] + ' »'}</button>`;
    return;
  }
  if (E.pas === IDE) {
    const x = ID[nid], r = E.idees[x.k];
    b.innerHTML = `<div class="idb"><span>${ic(x.i)}</span><div><b>${x.nom}</b><p>${x.d}</p></div></div>
      <div class="og"><button class="non ${r === false ? 'on' : ''}" data-c="idee:0" aria-pressed="${r === false}">${ic('Close')}Enlever</button><button class="oui ${r ? 'on' : ''}" data-c="idee:1" aria-pressed="${!!r}">${ic('Check')}Garder</button></div>
      <nav class="pts" aria-label="Les 5 idées">${ID.map((y, i) => `<button data-c="nid:${i}" class="${i === nid ? 'ici' : ''} ${E.idees[y.k] === undefined ? '' : E.idees[y.k] ? 'oui1' : 'non1'}" aria-label="${y.nom}"><i></i></button>`).join('')}</nav>`;
    return;
  }
  const r = reste(), ri = ID.filter(x => E.idees[x.k] === undefined).length, m = E.envoi, meme = m && sig(m.choix, m.idees) === sig(E.choix, E.idees), type = r.length ? 'partiel' : 'validation', rien = r.length === N && ri === ID.length;
  let h = '';
  if (r.length || ri) h += `<div class="reste"><small>${r.length ? 'Reste' : 'Facultatif'}</small>${r.map(x => `<button data-c="pas:${Q.indexOf(x)}">${ic(x.i)}${x.nom}</button>`).join('')}${ri ? `<button data-c="pas:${IDE}">${ic('Star')}${ri} idée${ri > 1 ? 's' : ''}${r.length ? ' (facultatif)' : ' à voir'}</button>` : ''}</div>`;
  if (enCours) h += `<div class="avis" role="status"><i class="tourne"></i><span><b>J’envoie</b>${long ? '<small>Si une fenêtre s’ouvre, accepte.</small>' : ''}</span></div>`;
  else if (meme && m.db && m.dit) h += `<div class="avis ok" role="status">${ic('Check')}<span><b>${m.type === 'validation' ? 'Visuel validé' : 'Choix envoyés'}</b><small>Claude est prévenu.</small></span></div>`;
  else if (meme) h += `<div class="avis non" role="alert">${ic('Bell')}<span><b>${m.db ? 'Claude n’est pas prévenu' : m.dit ? 'Envoi pas fini' : 'Pas envoyé'}</b><small>${!m.dit && refus === 'permission' ? 'Permission refusée. Réessaie, puis accepte.' : garde ? 'Tes choix sont gardés sur ce téléphone.' : 'Garde cette page ouverte.'}</small></span></div><button class="choisir" data-c="envoyer:${type}">${ic('Retry')}Réessayer</button>`;
  else if (!rien) h += r.length ? `<button class="choisir" data-c="envoyer:partiel">${ic('Send')}Envoyer mes choix</button>` : `<button class="choisir" data-c="envoyer:validation">${ic('Check')}Je valide ce visuel</button>`;
  b.innerHTML = h + (indice > Date.now() ? '<div class="indice" role="status">Dis ce qui manque, puis envoie.</div>' : `<div class="rangb"><button class="second" data-c="plein">${ic('PlayFilled')}L’essayer</button><button class="second" data-c="manque">${ic('Mic')}Il manque…</button></div>`);
}
/* un second appui trop rapide ne doit pas répondre à la question qui vient d'arriver */
let libre = 0;
const verrou = () => document.querySelectorAll('#bas [data-c="choisir"], #bas [data-c^="idee:"], #bas [data-c^="envoyer:"]').forEach(x => { x.disabled = Date.now() < libre; });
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
  haut(); question(); bas(); monter(d);
  try { history.replaceState(history.state, '', '#' + (E.pas === IDE ? 'idee-' + ID[nid].k : Q[E.pas] ? Q[E.pas].k + '-' + vu : 'mon-appli')); } catch { /* cadre fermé */ }
}
function pas(n) {
  E.pas = n; const e = Q[n]; if (e) vu = E.choix[e.k] || e.c;
  if (n === IDE) nid = Math.max(0, ID.findIndex(x => E.idees[x.k] === undefined));
  garder(); tout();
}
const suivant = () => { const s = Q.findIndex((x, i) => i > E.pas && !E.choix[x.k]), d = Q.findIndex(x => !E.choix[x.k]); return s >= 0 ? s : d >= 0 ? d : ID.some(x => E.idees[x.k] === undefined) ? IDE : MOI; };
const C = {
  avant() { pas(Math.max(0, E.pas - 1)); }, pas(n) { pas(+n); },
  var(l) { vu = l; tout(); }, nid(n) { nid = +n; tout(); },
  plein() {
    plein = !plein; document.body.classList.toggle('engrand', plein); haut();
    // comme dans la vraie appli : la mise à jour est proposée à chaque ouverture, tant qu'elle n'est pas faite
    if (plein && E.pas === MOI && !MiniApp.aJour()) monter({ maj: true });
  },
  choisir() {
    const avant = E.pas; E.choix[Q[avant].k] = vu; garder(); auFur();
    haut(); bas(); setTimeout(() => { if (E.pas === avant) { pas(suivant()); bloquer(); } }, 350);
  },
  idee(v) {
    const k = nid; E.idees[ID[k].k] = v === '1'; garder(); auFur(); haut(); bas();
    setTimeout(() => { if (E.pas !== IDE || nid !== k) return; const s = ID.findIndex((x, i) => i > k && E.idees[x.k] === undefined), d = ID.findIndex(x => E.idees[x.k] === undefined); if (s < 0 && d < 0) pas(suivant()); else { nid = s >= 0 ? s : d; tout(); } bloquer(); }, 450);
  },
  envoyer, parler, redire,
  manque() { indice = Date.now() + 9000; bas(); setTimeout(bas, 9100); parler(); },
};
// la couleur changée dans « Toi » : ce qui part doit être ce qu'il voit
$('#tel').addEventListener('couleur', ev => {
  if (Q[E.pas]?.k === 'couleur') vu = ev.detail; else { E.choix.couleur = ev.detail; garder(); auFur(); }
  haut(); bas();
});
document.addEventListener('click', ev => { const b = ev.target.closest('[data-c]'); if (!b) return; const [f, a] = b.dataset.c.split(':'); C[f](a); });
pas(E.pas);
})();

/* lot B « arriver et famille » : premier lancement, compte, proches, invitation, vidéos reçues, vote à la fin. Rien n'est envoyé. */
(window.LOTS = window.LOTS || []).push(api => {
const { E, F, A, DEMO, TICK, NOMF, NOMV, GENS, ic, esc, nb, img, min, moi, tete, bt, retour, sen, devant, recue } = api;
const S = () => api.S, va = () => api.dessine();

/* ---------- les trois langues du début ---------- */
const L = {
  fr: { ecoute: 'Écouter', lu: 'Lu à voix haute. Maquette, sans son', retour: 'Retour', suite: 'Continuer', langue: 'Choisis ta langue', qui: 'Homme ou femme ?', h: 'Un homme', f: 'Une femme', test: 'Quels mots arabes connais-tu ?', test2: 'Un petit jeu, très court.', jouer: 'Jouer', tard: 'Plus tard',
    garde: 'Garde ton chemin', trouve: 'Retrouver mon compte', partout: 'Sur n’importe quel téléphone.', nom: 'Prénom ou nom', mdp: 'Mot de passe', voirmdp: 'Voir le mot de passe', creer: 'Créer', chercher: 'Retrouver', google: 'Avec Google', deja: 'J’ai déjà un compte', nouveau: 'Créer un compte', gardeok: 'C’est gardé', icone: 'Choisis ton icône', revoila: 'Te revoilà', mots: 'Mots connus', etapes: 'Étapes', places: 'Place dans les vidéos', sim: 'Maquette : rien n’est envoyé', regle: '4 signes au moins',
    inviter: 'Invite quelqu’un', inviter2: 'Avec une courte vidéo.', inv: 'Inviter', passer: 'Passer', fin: 'Commencer', pour: 'Pour qui ?', famille: 'Ma famille', proche: 'Un proche', choisis: 'La vidéo à envoyer', msgf: 'Salam ! Regarde. Et rejoins-nous, on apprend en famille.', msgp: 'Salam ! Regarde. Et rejoins-moi sur Durus.', voir: 'Voir ce que la personne reçoit', wa: 'Envoyer par WhatsApp', ex: 'Exemple' },
  en: { ecoute: 'Listen', lu: 'Read aloud. Mockup, no sound', retour: 'Back', suite: 'Continue', langue: 'Choose your language', qui: 'Man or woman?', h: 'A man', f: 'A woman', test: 'Which Arabic words do you know?', test2: 'A very short game.', jouer: 'Play', tard: 'Later',
    garde: 'Keep your progress', trouve: 'Get my account back', partout: 'On any phone.', nom: 'First or last name', mdp: 'Password', voirmdp: 'Show the password', creer: 'Create', chercher: 'Find it', google: 'With Google', deja: 'I already have an account', nouveau: 'Create an account', gardeok: 'Saved', icone: 'Choose your icon', revoila: 'Welcome back', mots: 'Known words', etapes: 'Steps', places: 'Your place in videos', sim: 'Mockup: nothing is sent', regle: 'At least 4 signs',
    inviter: 'Invite someone', inviter2: 'With a short video.', inv: 'Invite', passer: 'Skip', fin: 'Start', pour: 'For whom?', famille: 'My family', proche: 'A friend', choisis: 'The video to send', msgf: 'Salam! Watch this. Join us, we learn as a family.', msgp: 'Salam! Watch this. Join me on Durus.', voir: 'See what they receive', wa: 'Send on WhatsApp', ex: 'Example' },
  ar: { ecoute: 'استمع', lu: 'يُقرأ بصوت. نموذج بلا صوت', retour: 'رجوع', suite: 'متابعة', langue: 'اختر لغتك', qui: 'رجل أم امرأة؟', h: 'رجل', f: 'امرأة', test: 'ما الكلمات العربية التي تعرفها؟', test2: 'لعبة قصيرة جدًا.', jouer: 'العب', tard: 'لاحقًا',
    garde: 'احفظ تقدمك', trouve: 'استعادة حسابي', partout: 'على أي هاتف.', nom: 'الاسم', mdp: 'كلمة السر', voirmdp: 'إظهار كلمة السر', creer: 'إنشاء', chercher: 'استعادة', google: 'باستخدام Google', deja: 'لدي حساب', nouveau: 'إنشاء حساب', gardeok: 'تم الحفظ', icone: 'اختر رمزك', revoila: 'أهلًا بعودتك', mots: 'كلمات معروفة', etapes: 'المراحل', places: 'موضعك في المقاطع', sim: 'نموذج: لا يُرسل شيء', regle: 'أربعة رموز على الأقل',
    inviter: 'ادعُ شخصًا', inviter2: 'بمقطع قصير.', inv: 'دعوة', passer: 'تخطَّ', fin: 'ابدأ', pour: 'لمن؟', famille: 'عائلتي', proche: 'قريب أو صديق', choisis: 'المقطع المُرسَل', msgf: 'السلام عليكم! شاهد. وانضم إلينا، نتعلم في العائلة.', msgp: 'السلام عليكم! شاهد. وانضم إليّ في Durus.', voir: 'ماذا يصل إليه', wa: 'أرسل عبر واتساب', ex: 'مثال' },
};
const lg = () => S().lang || 'fr', T = () => L[lg()];
const mn = d => lg() === 'ar' ? min(d).replace(' min', ' د').replace(' s', ' ث') : min(d);
const sens = () => `lang="${lg()}" dir="${lg() === 'ar' ? 'rtl' : 'ltr'}"`;
const deb = () => (S().deb ||= { pas: 0 });
const cpt = () => (S().cpt ||= { mode: 'creer', nom: '', mdp: '', voir: false, fait: null });
const fl = n => ic(n).replace('class="ic"', 'class="ic fl"');
const son = () => `<button class="icone verre bson ${S().parleB ? 'parle' : ''}" data-a="deb:ecoute" aria-label="${T().ecoute}">${ic('Sound')}<i></i><i></i></button>`;

/* vêtements sur un cintre : on comprend sans lire, et aucun être vivant n'est dessiné */
const cintre = '<path d="M50 14v-3a5 5 0 1 0-5-5" fill="none" stroke="#f0b95a" stroke-width="3" stroke-linecap="round"/><path d="M50 14L26 26h48z" fill="none" stroke="#f0b95a" stroke-width="3" stroke-linejoin="round"/>';
const HABIT = {
  h: `<svg viewBox="0 0 100 130" aria-hidden="true">${cintre}<path d="M39 24L20 36 9 74l12 4 9-24-4 68h48l-4-68 9 24 12-4-11-38-19-12-11 7z" fill="#f5f1e8"/><path d="M39 24l11 8 11-8M50 32v36" fill="none" stroke="#9aa8b6" stroke-width="2.500"/><g fill="#9aa8b6"><circle cx="50" cy="42" r="2"/><circle cx="50" cy="52" r="2"/><circle cx="50" cy="62" r="2"/></g></svg>`,
  f: `<svg viewBox="0 0 100 130" aria-hidden="true">${cintre}<path d="M40 25L27 40 6 86l15 7 11-22-14 53h64L68 71l11 22 15-7-21-46-13-15z" fill="#8a6bb4"/><path d="M30 46c-2-22 8-31 20-31s22 9 20 31c-6 8-13 11-20 11s-14-3-20-11z" fill="#c6aee6"/><path d="M50 57v67" stroke="#6d5197" stroke-width="2.500"/></svg>`,
};
const DESSIN = {
  0: () => `<div class="bulles3" aria-hidden="true"><i class="ar">ع</i><i>En</i><i>Fr</i></div>`,
  2: () => `<div class="cartes3" aria-hidden="true">${['ماء', 'باب', 'كتاب'].map(m => `<i><b class="ar" lang="ar">${m}</b><em>${ic('Check')}</em></i>`).join('')}</div>`,
  3: () => `<div class="voyage" aria-hidden="true"><i class="tel">${ic('Words')}</i><u></u><i class="nuage"><svg viewBox="0 0 24 24"><path d="M7 18a4.500 4.500 0 0 1-.5-9A6 6 0 0 1 18 10a4 4 0 0 1 0 8z"/></svg></i><u></u><i class="tel">${ic('Check')}</i></div>`,
  4: () => `<div class="envol" aria-hidden="true"><i class="tel">${ic('PlayFilled')}</i><span>${ic('Send')}</span><i class="tel t2">${ic('Gens')}</i></div>`,
};

/* ---------- le compte : un nom, un mot de passe ---------- */
const pretC = () => cpt().nom.trim().length >= 2 && cpt().mdp.length >= 4;
const gardes = () => { const s = S(), etapes = Object.values(s.faits).reduce((a, b) => a + b, 0); return [['Words', T().mots, s.sus.size + s.connus.size], ['Montee', T().etapes, etapes], ['Films', T().places, Object.keys(s.avance).length]]; };
function compteCorps() {
  const c = cpt(), t = T(), r = c.mode === 'trouver';
  if (c.fait) return `<button class="monico grand" data-a="feuille:icone">${moi('moi', 'tgd')}<b>${t.icone}</b></button><h1>${r ? t.revoila : t.gardeok}</h1>${c.fait === 'google' ? '<p class="qn">Google</p>' : c.nom.trim() ? `<p class="qn" dir="auto">${esc(c.nom.trim())}</p>` : ''}
    <ul class="gardes">${gardes().map((x, i) => `<li style="--d:${i * .25}s">${ic(x[0])}<span>${x[1]}</span><b>${x[2]}</b></li>`).join('')}</ul><p>${t.partout}</p><small>${r ? t.ex + ' · ' : ''}${t.sim}</small>`;
  return `${DESSIN[3]()}<h1>${r ? t.trouve : t.garde}</h1><p>${t.partout}</p>
    <label class="champ">${ic('Gens')}<input id="cnom" maxlength="60" placeholder="${t.nom}" aria-label="${t.nom}" autocomplete="username" value="${esc(c.nom)}" dir="auto"></label>
    <label class="champ">${ic('Cadenas')}<input id="cmdp" maxlength="40" type="${c.voir ? 'text' : 'password'}" placeholder="${t.mdp}" aria-label="${t.mdp}" autocomplete="${r ? 'current-password' : 'new-password'}" value="${esc(c.mdp)}" dir="auto"><button class="oeilm ${c.voir ? 'on' : ''}" data-a="cpt:voir" aria-label="${t.voirmdp}" aria-pressed="${c.voir}">${ic('Eye')}</button></label>
    <small>${t.regle}</small>`;
}
const comptePied = fin => { const c = cpt(), t = T(), r = c.mode === 'trouver';
  if (c.fait) return `<button class="plein" data-a="${fin}">${ic('Check')}${t.suite}</button>`;
  return `<button class="plein" id="cok" data-a="cpt:ok" ${pretC() ? '' : 'disabled'}>${ic('Check')}${r ? t.chercher : t.creer}</button><button class="pale goog" data-a="cpt:google"><b>G</b>${t.google}</button><button class="discret" data-a="cpt:mode:${r ? 'creer' : 'trouver'}">${r ? t.nouveau : t.deja}</button>`; };

/* ---------- premier lancement : une chose par écran ---------- */
const SCENES = ['dunes', 'maison', 'plume', 'eau', 'mer'];
E.debut = () => {
  const d = deb(), t = T(), p = d.pas;
  const tetec = `<header class="tete">${p ? bt('deb:recule', 'Back', t.retour, 'ret verre') : '<span class="icone"></span>'}<span class="pas5" role="img" aria-label="${p + 1} / 5">${SCENES.map((_, i) => `<i class="${i <= p ? 'on' : ''}"></i>`).join('')}</span>${son()}</header>`;
  let c, pied;
  if (p === 0) { c = `${DESSIN[0]()}<h1>${t.langue}</h1><div class="langues deb-choix">${[['ar', 'العربية'], ['en', 'English'], ['fr', 'Français']].map(([k, n]) => `<button data-a="deb:langue:${k}" class="${lg() === k ? 'on' : ''}" lang="${k}" aria-pressed="${lg() === k}"><b class="${k === 'ar' ? 'ar' : ''}">${n}</b>${lg() === k ? ic('Check') : ic('Sound')}</button>`).join('')}</div>`;
    pied = `<button class="plein" data-a="deb:pas:1">${t.suite}${fl('Right')}</button><button class="discret" data-a="deb:retrouve">${t.deja}</button>`; }
  else if (p === 1) { c = `<h1>${t.qui}</h1><div class="habits">${['h', 'f'].map(k => `<button data-a="deb:sexe:${k}" class="${S().sexe === k ? 'on' : ''}" aria-pressed="${S().sexe === k}">${HABIT[k]}<b>${t[k]}</b>${S().sexe === k ? `<em>${ic('Check')}</em>` : ''}</button>`).join('')}</div>`;
    pied = `<button class="plein" data-a="deb:pas:2" ${S().sexe ? '' : 'disabled'}>${t.suite}${fl('Right')}</button>`; }
  else if (p === 2) { c = `${DESSIN[2]()}<h1>${t.test}</h1><p>${t.test2}</p>`;
    pied = `<button class="plein brille" data-a="deb:test">${ic('PlayFilled')}${t.jouer}</button><button class="discret" data-a="deb:pas:3">${t.tard}</button>`; }
  else if (p === 3) { c = compteCorps(); pied = comptePied('deb:pas:4') + (cpt().fait ? '' : `<button class="discret" data-a="deb:pas:4">${t.tard}</button>`); }
  else { c = `${DESSIN[4]()}<h1>${t.inviter}</h1><p>${t.inviter2}</p>`;
    pied = S().invite ? `<button class="plein" data-a="deb:fin">${ic('PlayFilled')}${t.fin}</button>` : `<button class="plein" data-a="deb:inviter">${fl('Send')}${t.inv}</button><button class="discret" data-a="deb:fin">${t.passer}</button>`; }
  return { scene: SCENES[p], type: 'plein', cl: 'deb', seul: 1, corps: `<div class="debc p${p}" ${sens()}>${tetec}<div class="debm">${c}</div></div>`, pied: `<div class="debp" ${sens()}>${pied}</div>` };
};
let tSon = 0;
const parle = () => { S().parleB = true; va(); api.dire(T().lu); const st = S(); clearTimeout(tSon); tSon = setTimeout(() => { if (api.S !== st) return; st.parleB = false; api.q$('.bson')?.classList.remove('parle'); }, 2400); };
A.deb = (x, v) => {
  const d = deb();
  if (x === 'ouvre') { S().feuille = null; S().deb = { pas: 0 }; S().cpt = null; S().invite = false; api.pauseFilm(); return api.aller({ n: 'debut' }); }
  if (x === 'ecoute') return parle();
  if (x === 'langue') { S().lang = v; return va(); }
  if (x === 'sexe') { S().sexe = v; return va(); }
  if (x === 'pas') { d.pas = +v; return api.dessine(false); }
  if (x === 'recule') { d.pas = Math.max(0, d.pas - 1); return api.dessine(false); }
  if (x === 'retrouve') { cpt().mode = 'trouver'; cpt().fait = null; return api.aller({ n: 'compte', debut: 1 }); }
  if (x === 'test') {
    /* le test d'arabe est celui du lot A ; il revient ici par S.retourTest */
    S().retourTest = () => { const s = api.S; s.retourTest = null; s.deb = { pas: 3 }; s.pile = [{ n: 'jour' }, { n: 'debut' }]; api.dessine(false); };
    if (A.testarabe) return A.testarabe();
    S().retourTest(); return api.dire('Le test arrive bientôt');
  }
  if (x === 'inviter') { S().invite = true; return A.feuille('inviter'); }
  S().retourTest = null; S().pile = [{ n: 'jour' }]; api.dessine(false);
};
E.compte = v => {
  const t = T();
  return { scene: 'eau', type: 'plein', cl: 'deb', seul: 1, corps: `<div class="debc p3" ${sens()}><header class="tete">${bt('retour', 'Back', t.retour, 'ret verre')}<span class="pas5"></span>${son()}</header><div class="debm">${compteCorps()}</div></div>`, pied: `<div class="debp" ${sens()}>${comptePied(v.debut ? 'deb:fin' : 'retour')}</div>` };
};
A.cpt = (x, v) => {
  const c = cpt();
  if (x === 'ouvre') { S().feuille = null; return api.aller({ n: 'compte' }); }
  if (x === 'voir') c.voir = !c.voir;
  else if (x === 'mode') { c.mode = v; c.fait = null; }
  else { if (x === 'ok' && !pretC()) return; c.fait = x === 'google' ? 'google' : 'nom'; c.mdp = ''; }
  va();
};
document.addEventListener('input', e => { if (e.target.id !== 'cnom' && e.target.id !== 'cmdp') return; cpt()[e.target.id === 'cnom' ? 'nom' : 'mdp'] = e.target.value; const b = api.q$('#cok'); if (b) b.disabled = !pretC(); });
document.addEventListener('keydown', e => { if (e.key === 'Enter' && (e.target.id === 'cnom' || e.target.id === 'cmdp') && pretC()) A.cpt('ok'); });
const profil = F.profil;
F.profil = a => profil(a) + `<button class="ligne" data-a="cpt:ouvre">${ic('Cadenas')}<span><b>Mon compte</b><small>Ma progression, sur tout téléphone</small></span></button><button class="ligne" data-a="deb:ouvre">${ic('PlayFilled')}<span><b>Revoir le début</b><small>Langue, test, invitation</small></span></button>`;

/* ---------- les proches : amis et famille éloignée, jamais dans le fil de la famille ---------- */
const GENRES = { amis: ['Amis', 'Leaf'], loin: ['Famille éloignée', 'Montee'] };
Object.assign(GENS, { ami: ['Ami', 'Leaf', '#3f6e8a'], voisin: ['Voisin', 'Home', '#7c6a46'], cousin: ['Cousin', 'Montee', '#6d6a35'], cousine: ['Cousine', 'Star', '#a3506f'], oncle: ['Oncle', 'Sun', '#8a5a3a'], tante: ['Tante', 'Crescent', '#6b5a9e'], ecole: ['Ami d’école', 'OpenBook', '#2f6f68'], amie: ['Amie', 'Heart', '#9a4f62'],
  gamis: ['Les amis', 'Gens', '#2d5f86', 1], gcousins: ['Les cousins', 'Gens', '#5b5fa8', 1] });
const CONTACTS = ['oncle', 'tante', 'ecole', 'amie'];
const proches = () => {
  const s = S(); if (s.proches) return s.proches;
  Object.assign(s.msgs, { gamis: [{ de: 'ami', x: 'Salam ! Qui vient à la mosquée vendredi ?' }, { de: 'voisin', x: 'Moi, après le travail.' }], gcousins: [{ de: 'cousine', x: 'Salam les cousins !' }, { de: 'cousin', voix: '0:11' }], ami: [{ de: 'ami', x: 'On regarde la suite ce soir ?' }], voisin: [], cousin: [], cousine: [] });
  return s.proches = { amis: ['ami', 'voisin'], loin: ['cousin', 'cousine'], groupes: [{ k: 'gamis', g: 'amis', m: ['ami', 'voisin'] }, { k: 'gcousins', g: 'loin', m: ['cousin', 'cousine'] }], neuf: { nom: 0, m: new Set() } };
};
const dernier = k => { const l = S().msgs[k], d = l[l.length - 1]; return !d ? ['Chat', 'Dis salam'] : d.x ? ['Chat', esc(d.x)] : d.voix ? ['Mic', 'Message vocal'] : ['PlayFilled', 'Une vidéo']; };
const groupeRang = x => { const [i, t] = dernier(x.k); return `<button class="conv" data-a="va:conv:${x.k}">${moi(x.k, 'gd')}<span class="txt"><b>${esc(GENS[x.k][0])}</b><small>${ic(i)}<span>${t}</span></small></span><span class="tetes">${x.m.slice(0, 3).map(k => moi(k, 'mini1')).join('')}</span></button>`; };
const blocProches = () => { const p = proches(); return `<section class="prch"><h2>Mes proches</h2><p class="apart">${ic('Cadenas')}<span>À part : ils ne voient rien de la famille.</span></p>
  ${Object.entries(GENRES).map(([g, [n, i]]) => `<div class="bloc"><h3>${ic(i)}${n}</h3>${p.groupes.filter(x => x.g === g).map(groupeRang).join('')}<div class="visages">${p[g].map(k => `<button data-a="va:conv:${k}">${moi(k, 'gd')}<b>${GENS[k][0]}</b></button>`).join('')}</div></div>`).join('')}
  <div class="deux"><button class="pale" data-a="feuille:ajouter">${ic('Ajout')}Ajouter</button><button class="pale" data-a="feuille:groupe">${ic('Gens')}Nouveau groupe</button></div></section>`; };
F.ajouter = () => { const p = proches(), reste = CONTACTS.filter(k => !p.amis.includes(k) && !p.loin.includes(k));
  return `<h2>Ajouter un proche</h2><p class="apart">${ic('Cadenas')}<span>Hors de la famille.</span></p><small class="exlab">Exemple · tes contacts</small>
  ${reste.map(k => `<div class="contact">${moi(k, 'gd')}<b>${GENS[k][0]}</b><div><button data-a="proche:ajoute:${k}:amis">${ic('Leaf')}Ami</button><button data-a="proche:ajoute:${k}:loin">${ic('Montee')}Famille</button></div></div>`).join('') || `<p class="apart">${ic('Check')}<span>Ils sont tous ajoutés.</span></p>`}
  <button class="plein wav" data-a="proche:lien">${ic('Send')}Envoyer mon lien</button>`; };
const NOMSG = ['Les voisins', 'La mosquée', 'Les frères', 'La classe'];
F.groupe = () => { const p = proches(), n = p.neuf;
  return `<h2>Nouveau groupe</h2><div class="noms" role="group" aria-label="Nom du groupe">${NOMSG.map((x, i) => `<button data-a="proche:nom:${i}" class="${n.nom === i ? 'on' : ''}" aria-pressed="${n.nom === i}">${x}</button>`).join('')}</div>
  <div class="qui multi">${[...p.amis, ...p.loin].map(k => `<button data-a="proche:pick:${k}" class="${n.m.has(k) ? 'on' : ''}" aria-pressed="${n.m.has(k)}">${moi(k, 'gd')}<b>${GENS[k][0]}</b></button>`).join('')}</div>
  <div class="colle"><button class="plein" data-a="proche:cree" ${n.m.size > 1 ? '' : 'disabled'}>${ic('Check')}${n.m.size > 1 ? 'Créer le groupe' : 'Choisis 2 personnes'}</button></div>`; };
let ng = 0;
A.proche = (x, a, b) => {
  const s = S(), p = proches();
  if (x === 'ajoute') { p[b].push(a); s.msgs[a] ||= []; s.feuille = null; va(); return api.dire('Ajouté. Il reste hors de la famille'); }
  if (x === 'lien') { s.feuille = null; va(); return api.dire('Maquette : rien n’est envoyé'); }
  if (x === 'nom') p.neuf.nom = +a;
  else if (x === 'pick') p.neuf.m.has(a) ? p.neuf.m.delete(a) : p.neuf.m.add(a);
  else if (x === 'cree') { const m = [...p.neuf.m], k = 'gn' + ++ng, g = m.every(y => p.loin.includes(y)) ? 'loin' : 'amis'; GENS[k] = [NOMSG[p.neuf.nom], 'Gens', '#2f6f68', 1]; p.groupes.push({ k, g, m }); s.msgs[k] = []; p.neuf = { nom: 0, m: new Set() }; s.feuille = null; va(); return api.dire('Groupe créé'); }
  else if (x === 'rejoint') { s.duo = null; s.pile = [{ n: 'famille' }]; api.dessine(false); return api.dire('Dans ses proches, pas dans sa famille'); }
  va();
};

/* ---------- la semaine et les vidéos reçues, sur l'écran Famille ---------- */
const vusSem = () => [...(S().faits.fond > 2 || S().vuEns ? ['moi'] : []), 'pere', 'mere'];
const dejaVue = () => { const v = vusSem(); return `<div class="dejav" role="img" aria-label="Déjà vue par ${v.map(k => GENS[k][0]).join(', ')}">${['moi', 'pere', 'mere', 'frere'].map(k => `<span class="${v.includes(k) ? 'ok' : ''}">${moi(k)}${v.includes(k) ? `<em>${ic('Check')}</em>` : ''}<small>${v.includes(k) ? 'Vue' : 'Pas vue'}</small></span>`).join('')}</div>`; };
const tuiles = () => `<span class="parp">${devant().map(k => { const v = recue(k); return `<span><i ${img(v.im)}>${ic('PlayFilled')}</i>${moi(v.de[0], 'mini1')}<em>De ${GENS[v.de[0]][0]}</em></span>`; }).join('')}</span>`;
const famille = E.famille;
E.famille = v => {
  const r = famille(v); proches();
  r.corps = r.corps.replace('<div class="deux"><button class="plein" data-a="ensemble">', dejaVue() + '<div class="deux"><button class="plein" data-a="ensemble">');
  if (devant().length) r.corps = r.corps.replace(/<button class="recue1"[\s\S]*?<\/button>/, `<button class="recue1 parpb" data-a="va:recues"><span class="titrep"><b>Ils t’ont envoyé</b>${ic('Right')}</span>${tuiles()}</button>`);
  r.corps = r.corps.replace(/<\/div>$/, blocProches() + '</div>');
  return r;
};
const recues = E.recues;
E.recues = v => {
  const r = recues(v), l = devant(); if (!l.length) return r;
  const g = S().glis;
  r.corps = r.corps.replace('<div class="rec">', `<div class="rec"><h2 class="unepar">Qui t’a envoyé quoi ?</h2><div class="choixp" role="group" aria-label="Qui t’a envoyé une vidéo">${l.map((k, i) => { const q = recue(k).de[0]; return `<button data-a="glis:${i}" class="${i === g ? 'on' : ''}" aria-pressed="${i === g}">${moi(q, 'gd')}<b>De ${GENS[q][0]}</b></button>`; }).join('')}</div>`);
  return r;
};

/* ---------- inviter : une vidéo courte et forte part avec l'invitation ---------- */
/* le premier titre est son exemple ; les deux autres viennent des courtes vidéos déjà dans l'appli */
const INVS = () => [{ t0: 'Sauve-toi et ta famille de l’enfer', qui: '', d: 60, im: 'dunes', ex: 1 }, ...[COURTS[2], COURTS[1]].map(k => ({ t0: k[0], qui: k[1], d: k[2], im: k[3] }))];
const inv = () => (S().inv ||= { v: 0, pour: 'famille' });
F.inviter = () => { const i = inv(), t = T(), l = INVS(), v = l[i.v];
  return `<div class="invf" ${sens()}><h2>${t.inviter}</h2><div class="deux pourq" role="group" aria-label="${t.pour}">${[['famille', 'Home'], ['proche', 'Leaf']].map(([k, n]) => `<button data-a="inv:pour:${k}" class="${i.pour === k ? 'on' : ''}" aria-pressed="${i.pour === k}">${ic(n)}${t[k]}</button>`).join('')}</div>
  <b>${t.choisis}</b><div class="vids">${l.map((x, k) => `<button data-a="inv:v:${k}" class="${k === i.v ? 'on' : ''}" aria-pressed="${k === i.v}"><i ${img(x.im)}>${ic(k === i.v ? 'Check' : 'PlayFilled')}</i><span><b lang="fr" dir="ltr">${nb(x.t0)}</b><small>${x.ex ? `<em>${t.ex}</em>` : ''}${mn(x.d)}</small></span></button>`).join('')}</div>
  <div class="wam"><p>${i.pour === 'famille' ? t.msgf : t.msgp}</p><button class="walien" data-a="inv:voir" aria-label="${t.voir}"><i ${img(v.im)}>${ic('PlayFilled')}</i><span><b lang="fr" dir="ltr">${nb(v.t0)}</b><u>Durus · ${mn(v.d)}</u></span></button></div>
  <button class="discret" data-a="inv:voir">${t.voir}</button><div class="colle"><button class="plein wav" data-a="waenvoi">${fl('Send')}${t.wa}</button></div></div>`; };
A.inv = (x, a) => {
  const i = inv();
  if (x === 'v') i.v = +a; else if (x === 'pour') i.pour = a;
  else { const v = INVS()[i.v]; i.vu = true; S().duo = { envoi: { n: v.d, t0: v.t0, qui: v.qui || 'Exemple', im: v.im, d: v.d, a: 0 } }; return A.arr('debut'); }
  va();
};
const arrivee = E.arrivee;
E.arrivee = v => {
  const r = arrivee(v);
  if (S().inv?.vu && S().inv.pour === 'proche' && S().arr.pas === 0) {
    r.pied = `<button class="plein" data-a="proche:rejoint">${ic('Leaf')}Rejoindre ses proches</button>`;
    r.corps = r.corps.replace(/T(on fils|a fille) t’envoie/, S().sexe === 'f' ? 'Ton amie t’envoie' : 'Ton ami t’envoie').replace(/<p class="prive">[\s\S]*?<\/p>/, `<p class="prive">${ic('Cadenas')}<span>Tu seras un proche, pas la famille.</span></p>`).replace(/<div class="deja">[\s\S]*?<\/span><\/div>/, '');
  }
  return r;
};

/* ---------- la vidéo de la semaine finie : on voit qui l'a vue, on vote pour la suivante ---------- */
const ensemble = A.ensemble, lecon = A.lecon;
A.ensemble = () => { ensemble(); S().ensFin = true; };
A.lecon = (id, i) => { S().ensFin = false; lecon(id, i); };
TICK.push(() => { const s = S(); if (s.l?.ens && s.mots) s.vuEns = true; });
const fini = E.fini;
E.fini = v => {
  if (!(S().ensFin && v.s === 'fond' && +v.i === 2)) return fini(v);
  S().vuEns = true; const vote = S().vote.some(x => x[3].includes('moi'));
  return { scene: 'village', type: 'plein', cl: 'finsem', seul: 1, corps: `<header class="tete">${bt('retour', 'Close', 'Fermer', 'verre')}<h1>Vidéo finie</h1></header><div class="sem-vote"><h2>Qui l’a vue</h2>${dejaVue()}<h2>Et la semaine prochaine ?</h2>${S().vote.map((x, i) => { const q = sen(x[1]).pas[x[2]], m = x[3].includes('moi'); return `<button class="prop ${m ? 'on' : ''}" data-a="voter:${i}" aria-pressed="${m}"><i ${img(q[3])}></i><span><b>${nb(q[0])}</b>${x[3].length ? `<span class="tetes">${x[3].map(k => moi(k, 'mini1')).join('')}</span>` : ''}</span><em class="cr ${m ? 'on' : ''}">${ic('Heart')}</em></button>`; }).join('')}</div>`,
    pied: `<button class="${vote ? 'plein' : 'pale'}" data-a="sem:suite">${ic(vote ? 'Check' : 'Right')}${vote ? 'C’est voté' : 'Plus tard'}</button>` };
};
A.sem = () => { const vote = S().vote.some(x => x[3].includes('moi')); S().ensFin = false; A.onglet('famille'); api.dire(vote ? 'Merci, c’est voté' : 'Tu voteras plus tard'); };

/* ---------- la famille ne cache jamais les sous-titres ni l'image : messages et bulles se posent sur la barre du haut ---------- */
for (const n of ['lecteur', 'clip', 'shorts', 'lecteurcoran', 'cartes', 'zikr', 'oreille']) {
  const avant = E[n];
  E[n] = v => { const r = avant(v), re = /<div class="bulles" id="bulle" role="status">(?:<div class="bm[\s\S]*?<\/div>)?<\/div>/, b = r.corps.match(re);
    if (b) { r.corps = r.corps.replace(re, ''); r.barre = `${r.barre || ''}<div class="bsl">${b[0]}</div>`; }
    r.cl = (r.cl || '') + ' hn'; return r; };
}

document.addEventListener('scroll', e => { const z = e.target; if (z.classList?.contains('zone')) z.closest('.app')?.classList.toggle('defile1', z.scrollTop > 12); }, true);

/* ---------- en arabe : les cadres du test et de l'arrivée de l'invité (les titres des vidéos restent tels quels) ---------- */
const AR = {
  'Mots de tous les jours': 'كلمات الحياة اليومية', 'mots de tous les jours': 'كلمات الحياة اليومية', 'Mots des cours': 'كلمات الدروس', 'mots des cours': 'كلمات الدروس', 'Touche les mots de cette phrase que tu ne <span class="nc">connais pas</span>': 'المس في هذه الجملة الكلمات التي لا تعرفها', 'Écouter la phrase': 'استمع إلى الجملة', 'Je connais tout': 'أعرفها كلها', 'Je ne comprends rien': 'لا أفهم شيئًا', 'Et ce mot, ici ?': 'وهذه الكلمة هنا؟', 'Je ne sais plus': 'لم أعد أعرف', 'On connaît ton arabe': 'عرفنا مستواك في العربية', 'On part du début': 'نبدأ من البداية', 'Débutant': 'مبتدئ', 'Durus saute les mots que tu connais.': 'يتخطى Durus الكلمات التي تعرفها.', 'Une erreur ? Touche le mot, il revient.': 'أخطأت؟ المس الكلمة فتعود.', 'Estimation, chiffres d’exemple': 'تقدير، أرقام للمثال', 'C’est parti': 'لنبدأ', 'Passer le test': 'تخطي الاختبار', '>Suite<': '>التالي<', '</svg>Suite<': '</svg>التالي<', '>Exemple<': '>مثال<', ' sur ': ' من ',
  'Le téléphone de la personne invitée': 'هاتف الشخص المدعو', 'Salam !': 'السلام عليكم!', 'Ton fils t’envoie': 'ابنك يرسل إليك', 'Ta fille t’envoie': 'ابنتك ترسل إليك', 'Ton ami t’envoie': 'صديقك يرسل إليك', 'Ton amie t’envoie': 'صديقتك ترسل إليك', 'Juste ta famille. Aucun inconnu.': 'عائلتك فقط. لا غرباء.', 'Tu seras un proche, pas la famille.': 'ستكون من المقربين، لا من العائلة.', 'Père, Frère et ton fils sont là.': 'الأب والأخ وابنك هنا.', 'Père, Frère et ta fille sont là.': 'الأب والأخ وابنتك هنا.', 'Rejoindre ma famille': 'الانضمام إلى عائلتي', 'Rejoindre ses proches': 'الانضمام إلى المقربين',
  'Qui es-tu ?': 'من أنت؟', 'Ton prénom': 'اسمك', 'Juste ton prénom, sans chiffre.': 'اسمك فقط، بلا أرقام.', 'Ton vrai prénom, pour qu’on te reconnaisse.': 'اسمك الحقيقي لنعرفك.', 'Dans la famille, tu es': 'أنت في العائلة', 'Entrer': 'دخول', 'Grand-mère': 'جدة', 'Grand-père': 'جد', 'grand-mère': 'جدة', 'grand-père': 'جد', '>Mère<': '>أم<', '</span>Mère<': '</span>أم<', '</span>Père<': '</span>أب<', '</span>Sœur<': '</span>أخت<', '</span>Frère<': '</span>أخ<', ', mère,': '، أم،', ', père,': '، أب،', ', sœur,': '، أخت،', ', frère,': '، أخ،', ', جدة,': '، جدة،', ', جد,': '، جد،', ' est là': ' هنا',
  'Ta famille<small>': 'عائلتك<small>', 'Privé · 4 personnes': 'خاص · أربعة أشخاص', 'Bienvenue ': 'أهلًا ', 'de ton fils': 'من ابنك', 'de ta fille': 'من ابنتك', 'Merci !': 'شكرًا!', 'Je regarde': 'سأشاهد', 'Regarder la vidéo': 'شاهد المقطع', 'aria-label="Retour"': 'aria-label="رجوع"', 'aria-label="Fermer"': 'aria-label="إغلاق"',
};
const enAr = t => Object.keys(AR).reduce((s, k) => s.split(k).join(AR[k]), t);
for (const n of ['testarabe', 'arrivee']) { const avant = E[n]; E[n] = v => { const r = avant(v); if (lg() !== 'ar') return r; for (const k of ['corps', 'pied', 'barre']) if (r[k]) r[k] = enAr(r[k]); r.cl = (r.cl || '') + ' arx'; return r; }; }
document.addEventListener('input', e => { if (e.target.id === 'prenom' && lg() === 'ar') setTimeout(() => { const a = api.q$('#aidep'); if (a) a.textContent = enAr(a.textContent); }); });

NOMV.debut = 'Premier lancement'; NOMV.compte = 'Mon compte'; NOMF.ajouter = 'Ajouter un proche'; NOMF.groupe = 'Nouveau groupe';
DEMO.premier = ['.deb-choix', () => { S().pile = [{ n: 'jour' }, { n: 'debut' }]; }];
DEMO.compte = ['#cnom', () => { S().pile = [{ n: 'jour' }, { n: 'compte' }]; }];
DEMO.proches = ['', () => { S().pile = [{ n: 'famille' }]; setTimeout(() => api.q$('.prch')?.scrollIntoView({ block: 'start' }), 60); }];
DEMO.inviter = ['.vids', () => { S().pile = [{ n: 'famille' }]; S().feuille = 'inviter'; }];
DEMO.unepar = ['.choixp', () => { S().pile = [{ n: 'famille' }, { n: 'recues' }]; }];
DEMO.voteFin = ['.sem-vote .cr', () => { S().ensFin = true; S().faits.fond = 3; S().pile = [{ n: 'famille' }, { n: 'fini', s: 'fond', i: 2 }]; }];
DEMO.calme = ['.notif', () => { const s = S(); s.l = { joue: true, ...api.leconFilm('fond', 2), t: 150 }; s.son = 'film'; s.pile.push({ n: 'lecteur' }); s.notif = { qui: 'mere', t: 'Tu viens manger ?', a: 'va:conv:mere' }; }];
});
(window.NEUFS_LOTS = window.NEUFS_LOTS || []).push(
  { v: 14, k: 'unepar', nom: 'Ils t’ont envoyé', i: 'Films', im: 'pierres', d: '« De Père », « De Mère » : touche, et voici sa vidéo.' },
  { k: 'premier', nom: 'Le premier écran', i: 'Sun', im: 'dunes', d: 'Touche une langue : tout change. Puis Continuer.' },
  { k: 'compte', nom: 'Ton compte en 2 secondes', i: 'Cadenas', im: 'eau', d: 'Un nom, un mot de passe, et ta progression te suit.' },
  { k: 'proches', nom: 'Amis et cousins', i: 'Gens', im: 'village', d: 'À part de la famille. Touche un groupe ou Ajouter.' },
  { k: 'inviter', nom: 'Inviter avec une vidéo', i: 'Send', im: 'mer', d: 'Choisis la vidéo qui part, puis touche le lien.' },
  { k: 'voteFin', nom: 'Voter à la fin', i: 'Heart', im: 'monts', d: 'La vidéo finie, on voit qui l’a vue. Touche un cœur.' },
  { k: 'calme', nom: 'Sous-titres jamais cachés', i: 'Text', im: 'lampe', d: 'Le message de la famille reste tout en haut.' });

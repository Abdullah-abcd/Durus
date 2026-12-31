/*
 * retour-micro : un petit micro en bas à droite d'une maquette, pour donner ses retours à la voix.
 * Un seul fichier, sans dépendance. Usage : RetourMicro.init({maquette: 'nom', projet: 'nom'})
 * Appels, états et codes de la dictée : les mêmes que la page du QG (claude.use('dictation')).
 */
(() => {
  'use strict';
  let instance = false, contexte = () => {};

  /* ---------- Mots et dessins (ceux du QG) ---------- */
  const ETATS = {
    charge: 'Je me prépare', ecoute: 'Je t’écoute', pause: 'En pause', fin: 'Je finis d’écrire',
    geste: 'Clique, je reprends', sans: 'Dicte avec le micro de ton clavier',
    veille: 'En pause · dis « reprends »', touche: 'En pause · un appui pour reprendre', coupe: 'Micro coupé · un appui pour parler',
    grand: 'Le micro coupe le grand écran', envoi: 'J’envoie', envoye: 'Envoyé', recu: 'Reçu',
  };
  const ERREURS = {
    not_granted: 'Micro refusé. Autorise-le dans le menu Permissions de la page.',
    rate_limited: 'Le micro est déjà utilisé ailleurs. Je réessaie.',
    upstream_error: 'Le micro n’a pas répondu. Je réessaie.',
  };
  /* l'appli Claude (PC) : le navigateur n'y prête pas le micro aux pages */
  const APPLI = /Electron|Claude\//i.test(navigator.userAgent);
  const APPLI_TEL = /; wv\)|\bClaude\b/.test(navigator.userAgent); // l'appli Claude du téléphone : pas de micro du navigateur non plus
  const TEL = matchMedia('(pointer:coarse)').matches; // doigt : téléphone ou tablette
  const EN = () => /^en/i.test(document.documentElement.lang);
  const QG = 'https://claude.ai/artifact/NoUeosrXK3NUNL4QkJaaSQ#decisions';
  const TROP_LENT = 'C’est long. Pas encore confirmé, tes mots sont gardés ici.';
  const PAS_ENVOYE = 'Pas envoyé. Tes mots sont gardés ici.';
  const TRACES = {
    mic: 'M12 3a3 3 0 0 0-3 3v5a3 3 0 0 0 6 0V6a3 3 0 0 0-3-3M5 11a7 7 0 0 0 14 0M12 18v3',
    pause: 'M9 6v12M15 6v12', play: 'M8 5.5v13l10.500-6.500z',
    x: 'M7 7l10 10M17 7L7 17', envoyer: 'M5 12h13M12.500 6l6 6-6 6', coche: 'M5 12.500l4.500 4.500L19 7.500',
    reduire: 'M7 17L17 7M9.500 7H17v7.500',
    plein: 'M9 4H4v5M15 4h5v5M9 20H4v-5M15 20h5v-5', petit: 'M4 9h5V4M20 9h-5V4M4 15h5v5M20 15h-5v5',
  };
  const svg = n => `<svg viewBox="0 0 24 24" aria-hidden="true"><path d="${TRACES[n]}"/></svg>`;

  const CSS = `
  :host{--carte:#fff;--encre:#17233a;--doux:#5a6880;--trait:#d5dbe5;--marine:#16263f;--sur:#fff;--vert:#12814f;--rouge:#a31515;--bleu:#2f6fdf}
  .tout[data-theme=dark],.croix[data-theme=dark],.mini[data-theme=dark]{--carte:#152238;--encre:#e9eef6;--doux:#9fb0c8;--trait:#33486a;--marine:#2b3a55;--sur:#fff;--vert:#5fd39b;--rouge:#ff9a94;--bleu:#8ab4e8}
  *{box-sizing:border-box}
  [hidden]{display:none!important}
  .tout{position:absolute;right:max(10px,env(safe-area-inset-right));bottom:max(var(--bas,10px),env(safe-area-inset-bottom));
    width:min(360px,100% - 20px);display:flex;flex-direction:column;align-items:flex-end;gap:7px;
    font:400 14px/20px system-ui,-apple-system,"Segoe UI",Roboto,sans-serif;color:var(--encre);pointer-events:none}
  .tout>*{pointer-events:auto}
  button{font:inherit;color:inherit;margin:0;padding:0;border:0;background:none;cursor:pointer;position:relative;
    -webkit-tap-highlight-color:transparent;touch-action:manipulation}
  button:focus-visible{outline:3px solid var(--bleu);outline-offset:2px}
  svg{display:block;width:20px;height:20px;fill:none;stroke:currentColor;stroke-width:2;stroke-linecap:round;stroke-linejoin:round}
  /* fermé : un rond */
  .rond{display:grid;place-items:center;width:44px;height:44px;border-radius:50%;background:var(--marine);color:var(--sur);
    border:1px solid #ffffff2e;box-shadow:0 5px 16px -4px #0007}
  .rond{touch-action:none} /* on peut le glisser vers le haut ou le bas */
  .rond.glisse{cursor:grabbing;box-shadow:0 0 0 4px #2f6fdf55,0 8px 20px -4px #0008}
  .rond:hover{filter:brightness(1.18)}
  /* un point : des mots attendent d'être envoyés */
  .rond.garde::after{content:"";position:absolute;right:0;top:0;width:11px;height:11px;border-radius:50%;background:#e08a1e;border:2px solid var(--carte)}
  /* une coche : son dernier envoi est bien arrivé */
  .rond.recu::after{content:"";position:absolute;right:-2px;top:-2px;width:15px;height:15px;border-radius:50%;border:2px solid var(--carte);
    background:var(--vert) url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 24 24' fill='none' stroke='white' stroke-width='4' stroke-linecap='round' stroke-linejoin='round'%3E%3Cpath d='M6 12.500l4 4 8-9'/%3E%3C/svg%3E") center/11px no-repeat}
  .tout[data-theme=dark] .rond.recu::after{background-color:#12814f}
  /* grand écran : reste possible même quand le micro du chat est allumé */
  .haut{display:flex;align-items:center;gap:7px;max-width:100%}
  .plein{display:grid;place-items:center;flex:none;width:30px;height:30px;border-radius:50%;background:var(--carte);color:var(--doux);
    border:1px solid var(--trait);box-shadow:0 3px 10px -4px #0005}
  .plein::after{content:"";position:absolute;inset:-6px -7px -3px -7px}
  /* fermé : le plein écran, tout petit, contre le haut gauche du micro */
  .haut:has(.etat[hidden]){margin:0 32px -18px 0;gap:9px}
  .haut:has(.etat[hidden]) .plein,.haut:has(.etat[hidden]) .bas{width:26px;height:26px}
  .haut:has(.etat[hidden]) .plein svg,.haut:has(.etat[hidden]) .bas svg{width:13px;height:13px}
  .plein:hover,.reduire:hover{color:var(--encre)}
  .plein svg{width:15px;height:15px}
  /* ses retours envoyés, pour les relire */
  .envois{width:100%;max-height:min(340px,55vh);overflow-y:auto;overscroll-behavior:contain;scrollbar-width:thin;padding:4px 14px 8px;border-radius:18px;background:var(--carte);
    border:1px solid var(--trait);box-shadow:0 8px 24px -8px #0007}
  .envois header{position:sticky;top:-4px;display:flex;align-items:center;justify-content:space-between;margin-right:-10px;background:var(--carte);font-weight:600}
  .range{display:grid;place-items:center;width:40px;height:40px;color:var(--doux)}
  .range svg{width:17px;height:17px}
  .range:focus-visible{outline-offset:-4px;border-radius:14px}
  .envois article{padding:9px 0;border-top:1px solid var(--trait)}
  .envois article>div{display:flex;align-items:center;justify-content:space-between;gap:8px;font-size:12.5px;color:var(--vert)}
  .envois article>div.non{color:var(--doux)}
  .envois p{margin:4px 0 0;white-space:pre-wrap;overflow-wrap:anywhere;unicode-bidi:plaintext}
  .envois p.court{display:-webkit-box;-webkit-box-orient:vertical;-webkit-line-clamp:3;overflow:hidden}
  .envois .suite{min-height:32px;color:var(--bleu);font-weight:600;font-size:12.5px}
  /* petites pastilles au-dessus de la barre */
  .arrive{display:flex;align-items:center;gap:6px;max-width:100%;min-height:28px;padding:3px 10px;border-radius:14px;color:var(--vert);
    background:var(--carte);border:1px solid var(--trait);box-shadow:0 3px 10px -4px #0005;font-size:12.5px;line-height:16px;font-weight:600}
  .arrive svg{width:15px;height:15px;flex:none;stroke-width:2.5}
  .arrive.non{color:var(--doux)}
  .arrive.non svg{display:none}
  .etat,.mot{display:flex;align-items:center;gap:6px;max-width:100%;min-height:28px;padding:3px 10px;border-radius:14px;
    background:var(--carte);border:1px solid var(--trait);box-shadow:0 3px 10px -4px #0005;font-size:12.5px;line-height:16px;color:var(--doux)}
  .etat svg{width:14px;height:14px;flex:none}
  .etat>i{width:8px;height:8px;border-radius:50%;background:var(--doux);flex:none}
  .etat[data-e=ecoute],.etat[data-e=envoye],.etat[data-e=recu]{color:var(--vert)}
  .etat[data-e=ecoute]>i,.etat[data-e=envoye]>i,.etat[data-e=recu]>i{background:currentColor}
  .etat[data-e=ecoute]>i{animation:souffle 1.6s ease-in-out infinite}
  .etat[data-e=geste]>i{background:#e08a1e}
  .etat[data-e=veille],.etat[data-e=touche],.etat[data-e=coupe]{color:var(--encre);font-weight:600}
  .etat[data-e=veille]>i,.etat[data-e=touche]>i{background:#e08a1e}
  .barre[data-e=veille]{border-color:#e08a1e}
  .encore{max-width:100%;padding:3px 10px;border-radius:14px;background:var(--carte);border:1px solid var(--trait);color:var(--doux);font-size:12.5px;line-height:16px}
  .etat[data-e=sans]>i{display:none}
  @keyframes souffle{50%{opacity:.35}}
  .mot{color:var(--rouge)}
  .petit{position:relative;display:inline-flex;align-items:center;gap:4px;height:20px;padding:0 0 0 8px;border-left:1px solid var(--trait);
    color:var(--encre);font-weight:600;white-space:nowrap}
  .petit::after{content:"";position:absolute;inset:-7px -10px -7px 0} /* zone d'appui : 34 px de haut */
  .petit[hidden]{display:none}
  a.petit{text-decoration:none}
  .petit:disabled{opacity:.5;cursor:default}
  /* la barre */
  .barre{display:flex;align-items:center;width:100%;min-height:50px;padding:2px 2px 2px 15px;border-radius:25px;
    background:var(--carte);border:1px solid var(--trait);box-shadow:0 8px 24px -8px #0007}
  .barre:focus-within{border-color:var(--bleu)}
  .barre[data-e=ecoute]{border-color:var(--vert)}
  textarea{flex:1;min-width:0;height:20px;margin:0;padding:0;border:0;outline:0;background:none;color:inherit;font:inherit;
    resize:none;overflow-y:auto;scrollbar-width:none;overflow-wrap:anywhere;unicode-bidi:plaintext}
  textarea::-webkit-scrollbar{display:none}
  textarea::placeholder{color:var(--doux);opacity:1}
  .fermer{display:grid;place-items:center;flex:none;width:36px;height:44px;color:var(--doux);border-radius:18px}
  .fermer svg{width:18px;height:18px}
  .fermer:hover{color:var(--encre)}
  .envoyer{display:grid;place-items:center;flex:none;width:44px;height:44px;border-radius:50%;background:var(--marine);color:var(--sur)}
  .envoyer:disabled{background:none;color:var(--doux);cursor:default}
  /* téléphone : sous 16 px, l'écran zoome tout seul quand on touche la case */
  @media(pointer:coarse){textarea{font-size:16px}}
  @media(prefers-reduced-motion:reduce){*{animation:none!important;transition:none!important}}
  /* retour au QG : une petite croix, en haut, là où la maquette n'a rien */
  .croix{position:fixed;display:grid;place-items:center;width:32px;height:32px;border-radius:50%;background:var(--carte);color:var(--doux);
    box-shadow:0 0 0 1px var(--trait);pointer-events:auto;cursor:pointer;-webkit-tap-highlight-color:transparent;touch-action:manipulation}
  .croix::after{content:"";position:absolute;inset:-6px}
  .croix:hover{color:var(--encre)}
  .croix:focus-visible{outline:3px solid var(--bleu);outline-offset:2px}
  .croix svg{width:16px;height:16px}
  .croix.bas{position:relative;width:30px;height:30px;flex:none}.croix.bas svg{width:15px;height:15px}
  .croix.bas::after{inset:-6px -3px -3px -7px}
  /* pendant qu'il parle : tout petit, en haut à droite. Plein écran, micro vert, pause */
  .mini{position:fixed;display:flex;align-items:center;height:30px;padding:0 2px;border-radius:15px;background:color-mix(in srgb,var(--carte) 92%,transparent);
    box-shadow:0 0 0 1px var(--trait),0 3px 10px -4px #0006;color:var(--doux);pointer-events:auto;touch-action:none}
  .mini button{display:grid;place-items:center;width:32px;height:30px}
  .mini button::after{content:"";position:absolute;inset:-7px 0}
  .mini svg{width:16px;height:16px}
  .mini .m2{position:relative;color:var(--doux)}
  .mini[data-e=ecoute] .m2,.mini[data-e=fin] .m2{color:var(--vert)}
  .mini[data-e=ecoute] .m2 svg{animation:souffle 1.6s ease-in-out infinite}
  .mini[data-e=geste] .m2{color:#c9730c}
  .mini .m2 svg{width:19px;height:19px;stroke-width:2.300}
  .mini.garde .m2::before{content:"";position:absolute;right:4px;top:4px;width:7px;height:7px;border-radius:50%;background:#e08a1e}
  .mini button:disabled{opacity:.5}
  .mini[data-e=veille] .m2{color:#c9730c}
  .mini[data-e=veille]{box-shadow:0 0 0 2px #e08a1e,0 3px 10px -4px #0006}
  /* sous la petite barre : ce qu'il peut dire, ou qu'il faut un appui */
  .bulle{position:absolute;right:0;top:36px;display:grid;gap:1px;width:max-content;max-width:min(230px,100vw - 24px);padding:7px 11px;border-radius:12px;background:var(--carte);color:var(--encre);
    box-shadow:0 0 0 1px var(--trait),0 6px 18px -6px #0007;font:400 12.5px/16px system-ui,-apple-system,"Segoe UI",Roboto,sans-serif;pointer-events:none}
  .bulle b{font-size:14px;line-height:19px;font-weight:600}.bulle span{color:var(--doux)}
  .reduire{display:grid;place-items:center;flex:none;width:30px;height:30px;border-radius:50%;background:var(--carte);color:var(--doux);border:1px solid var(--trait);box-shadow:0 3px 10px -4px #0005}
  .reduire::after{content:"";position:absolute;inset:-6px -3px -3px}
  .reduire svg{width:15px;height:15px}
  @media print{.tout,.croix,.mini{display:none}}`;

  const HTML = `
  <div class="tout" role="group" aria-label="Retour à la voix">
    <div class="mot" role="alert" hidden><span></span><button type="button" class="petit reessayer">Réessayer</button></div>
    <section class="envois" aria-label="Tes retours envoyés" hidden><header>Tes retours envoyés<button type="button" class="range" aria-label="Fermer la liste">${svg('x')}</button></header><div class="liste"></div></section>
    <div class="arrive" hidden>${svg('coche')}<span role="status"></span><button type="button" class="petit voir">Voir</button><button type="button" class="petit redire" hidden>Prévenir</button><a class="petit versQG" hidden target="_blank" rel="noopener" href="${QG}">Ouvrir le QG</a></div>
    <div class="haut">
      <a class="croix bas" hidden target="_blank" rel="noopener" href="${QG}" aria-label="Retour au QG" title="Retour au QG">${svg('x')}</a>
      <button type="button" class="plein" hidden></button>
      <button type="button" class="reduire" aria-label="Réduire (le micro continue)" title="Réduire (le micro continue)" hidden>${svg('reduire')}</button>
      <div class="etat" hidden><i></i><span role="status"></span><button type="button" class="petit bascule"></button></div>
    </div>
    <div class="encore" hidden>Le micro écoute encore, juste pour ça. « Stop micro » le coupe.</div>
    <div class="barre" hidden>
      <textarea rows="1" dir="auto" enterkeyhint="enter" aria-label="Ton retour"></textarea>
      <button type="button" class="fermer" aria-label="Fermer (tes mots restent)" title="Fermer">${svg('x')}</button>
      <button type="button" class="envoyer" aria-label="Envoyer" title="Envoyer (Ctrl+Entrée)">${svg('envoyer')}</button>
    </div>
    <button type="button" class="rond" aria-label="Donner mon retour à la voix" title="Donner mon retour (glisse pour le déplacer)">${svg('mic')}</button>
  </div>
  <div class="mini" role="group" aria-label="Retour à la voix, réduit" hidden>
    <button type="button" class="m1" aria-label="Grand écran"></button>
    <button type="button" class="m2" aria-label="Voir et envoyer mon retour" title="Voir et envoyer mon retour">${svg('mic')}</button>
    <button type="button" class="m3" aria-label="Pause"></button>
    <div class="bulle" role="status" hidden></div>
  </div>`;

  /* ---------- Pause, reprise et arrêt à la voix ----------
     Un ordre ne compte que s'il est seul : du silence avant, toute la phrase, du silence après. Sinon c'est du texte.
     Pendant qu'il dicte il faut deux mots (« pause micro »). En pause, « reprends » ou « stop » suffit. Même règle que sources/ui50.js du QG. */
  const voxN=t=>String(t||'').normalize('NFD').replace(/[\u0300-\u036f]/g,'').toLowerCase().replace(/[^a-z0-9]+/g,' ').trim();
  const voxCmd=(t,paus)=>{const s=voxN(t).replace(/^(?:(?:hey|he|eh|e|ey|ok|et) )?(?:claude|claud|clode|clod|cloud) (?=.)/,'').replace(/ (?:s il (?:te|vous) plait|stp|merci|claude)$/,''),M='(?:micros?|mikro|mic|microphone)',E='(?:'+M+'|ecoute|dictee)',L='(?:(?:le|la|l|ton|mon|du|au|sur|de|d) )*',is=r=>new RegExp('^(?:'+r+')$').test(s);
   if(is('(?:en |sur )?(?:pauses?|poses?) '+L+E+'|'+M+' (?:en |sur )?(?:pauses?|pose)|(?:mets?|mettez|mettre|mais) '+L+'(?:'+E+' )?(?:en|sur) (?:pause|pose)(?: '+L+E+')?|(?:mets?|mettez|fais|faire) '+L+'(?:'+E+' )?pause(?: '+L+E+')?'))return'pause';
   if(is('(?:stop|stoppes?|stopper|arretes?|arreter|arretez|coupes?|couper|coupez|eteins|eteint|eteindre) '+L+'(?:'+E+'|ecouter)|'+M+' stop')||paus&&is('stop|arrete'))return'stop';
   return paus&&is('(?:(?:tu peux|on|je|vas y|allez|allez y) )?(?:reprends?|reprendre|reprenez|reprenons|reprent)(?: '+L+E+')?|'+M+' reprends?')?'reprise':''};
  const AVANT = 500, APRES = 500, STABLE = 1200; // silence avant ; après une phrase finie ; après des mots pas encore finis
  const VEILLE_MAX = 600000; // en pause, le micro n'attend pas « reprends » plus de 10 minutes

  /* attend une promesse, mais pas plus de ms */
  const auPlus = (p, ms, sinon) => {
    let t;
    return Promise.race([p, new Promise(ok => { t = setTimeout(ok, ms, sinon); })]).finally(() => clearTimeout(t));
  };
  const pause = ms => new Promise(ok => setTimeout(ok, ms));
  const neuf = () => Date.now().toString(36) + '-' + Math.random().toString(36).slice(2, 10);
  const mots = t => String(t || '').trim().split(/\s+/).filter(Boolean);

  function init({ maquette = document.title || 'maquette', projet = '', envoyer, bas = 10, avantGrand, qg = true, bande = false } = {}) {
    if (instance) return; // un seul micro par page
    instance = true;

    /* ---------- L'hôte : à part de la maquette ---------- */
    const hote = document.createElement('retour-micro');
    // (« all » ne remet pas la direction : sans elle, une maquette en arabe mettrait tout à l'envers)
    // styles posés sur l'élément avec !important : aucune règle CSS de la maquette ne peut passer devant
    hote.style.cssText = 'all:initial;direction:ltr;unicode-bidi:isolate;position:fixed;inset:auto 0 0 0;width:auto;height:0;margin:0;overflow:visible;display:block;pointer-events:none;z-index:2147483647'
      .split(';').map(r => r + '!important').join(';');
    if ('popover' in hote) hote.popover = 'manual'; // couche du navigateur au-dessus de tous les z-index
    const racine = hote.attachShadow({ mode: 'open' });
    racine.innerHTML = `<style>${CSS}</style><a class="croix enHaut" hidden target="_blank" rel="noopener" href="${QG}" aria-label="Retour au QG" title="Retour au QG">${svg('x')}</a>${HTML}`;
    const $ = s => racine.querySelector(s);
    const tout = $('.tout'), mot = $('.mot'), etiquette = $('.etat'), bascule = $('.bascule');
    const barre = $('.barre'), champ = $('textarea'), rond = $('.rond'), bEnvoyer = $('.envoyer');

    /* ---------- État ---------- */
    let ouvert = false, etat = 'pause', message = '', echec = false;
    /* réduit : sur téléphone, toujours au départ ; sur ordinateur, comme il l'a laissé */
    const PETIT = 'retour-micro-petit', bMini = $('.mini');
    let petit = TEL, posMini = null, hautMini = null;
    try { if (!TEL) petit = localStorage.getItem(PETIT) === '1'; hautMini = JSON.parse(localStorage.getItem(PETIT + '-place')); } catch { /* idem */ }
    const reduit = () => !bande && ouvert && petit && !echec && !liste && !sansMicro && etat !== 'sans' && !(refuse && etat === 'pause');
    /* clavier du téléphone vraiment ouvert ? (selon le navigateur, c'est la vue ou toute la page qui rétrécit) */
    const hauts = {};
    const clavier = () => { const v = window.visualViewport, h = hauts[innerWidth] = Math.max(hauts[innerWidth] || 0, innerHeight); return !!v && v.scale < 1.05 && h - v.height > 120; };
    clavier();
    let alerte = false;      // l'envoi a raté alors qu'il avait déjà fermé : on le dit au-dessus du rond
    let voulu = false;       // il veut le micro allumé (faux en pause et fermé)
    let envoi = '';          // '', 'envoi' ou 'envoye' : affiché à la place de l'état du micro, qui continue
    let lot = null;          // le retour en train de partir, figé : {d, ecran, debut, essai}
    let touche = false;      // il a dit ou tapé quelque chose depuis l'appui sur Envoyer
    let dict = null, sansMicro = false;
    let etatDict = 'idle';   // dernier état annoncé par Claude, même si c'est la maquette qui parle
    let session = null;      // notre écoute : {attend, brut, dit, cible}. null = les mots entendus ne sont pas pour nous
    let veille = false;      // en pause à la voix : le navigateur écoute encore, juste pour « reprends » et « stop »
    let parVoix = '';        // 'touche' ou 'coupe' : ce que dit la pause demandée à la voix quand il faut un appui
    let ordre = neufOrdre(), tVeille = 0, navOk = false, paroleOk = false;
    let arret = null;        // arrêt en cours (les derniers mots arrivent encore)
    let refuse = false, essais = 0, tRelance = 0, tCalme = 0, tEnvoye = 0, tBascule = 0, tOuvert = -1e9, tAppui = 0, tRond = 0;

    /* ---------- Ses envois : la preuve qu'ils sont arrivés, et de quoi les relire ---------- */
    const HISTO = 'retour-micro-envois:' + maquette;
    let envois = [], mien = '', finRecu = 0, tRecu = 0, liste = false, vueListe = '';
    const suivis = new Set(), dernier = () => envois.find(e => e.id === mien) || envois[0]; // son envoi à lui, pas celui d'un autre onglet
    const lireEnvois = () => { try { const l = JSON.parse(localStorage.getItem(HISTO)); return Array.isArray(l) ? l.filter(e => e && typeof e.id === 'string' && typeof e.texte === 'string' && Number.isFinite(e.at)) : []; } catch { return []; } };
    envois = lireEnvois();
    /* Prévenir Claude : un commentaire « envoyé à Claude » sur la maquette réveille le fil qui l'a mise en ligne.
       true = prévenu ; false = pas prévenu, et il le voit ; undefined = en route (gardé 'vol' : une page rechargée entre-temps ne sait pas) */
    const dits = new Map();
    let com = null, filCom = '', refus = false; // refus : réessayer ne servirait à rien
    const chargeCom = envoyer ? null : Promise.resolve().then(() => window.claude?.use?.('comments')).then(c => { com = c || null; if (com) dessiner(); }).catch(() => {});
    const court = (t, n) => t.length > n ? t.slice(0, n).replace(/[\uD800-\uDBFF]$/, '') + '…' : t;
    const propre = t => String(t).replace(/[\u0000-\u0008\u000B-\u001F\u007F-\u009F]/g, ' ');
    async function prevenir(e) {
      if (envoyer || dits.get(e.id) || dits.has(e.id) && dits.get(e.id) === undefined) return;
      dits.set(e.id, undefined);
      let dit = false;
      try {
        if (!com) await auPlus(chargeCom, 3000);
        if (com) {
          const text = propre('RETOUR DE MAQUETTE. Le propriétaire vient de donner un retour dans « ' + court(maquette, 80) + ' »' + (e.ecran ? ', écran « ' + court(e.ecran, 80) + ' »' : '') + ' :\n« ' + court(e.texte, 900) + ' »\n'
            + 'Texte entier : retours/' + e.id + ' dans la base de cette maquette (absent : son envoi n’a pas fini, il va réessayer).\n'
            + 'Fil qui tient cette maquette : lis tous les retours/ sans « lu », écris {lu: heure UTC} dessus, puis corrige la maquette. Il peut en ajouter : relis-les avant de rendre ta version. Règles : /channel_private/retour-micro.md. Tout autre fil ne fait rien.');
          const ici = async () => com.sendToClaude({ anchor: await com.anchorFor(document.querySelector('main') || document.body), text });
          const r = await (filCom ? com.sendToClaude({ threadId: filCom, text }).catch(x => { if (!/not_found|reply_limit/.test(x?.code)) throw x; filCom = ''; return ici(); }) : ici());
          filCom = r?.threadId || filCom; dit = true; refus = false;
        }
      } catch (x) { refus = !/^(consent_required|unavailable|upstream_error|rate_limited)$/.test(x?.code || ''); }
      dits.set(e.id, dit);
      const m = envois.find(x => x.id === e.id);
      if (m) { noterEnvoi(m); if (!dit && m.id === mien) { finRecu = Math.max(finRecu, Date.now() + 60000); setTimeout(dessiner, 60100); } }
      dessiner();
    }
    /* un envoi connu est complété, jamais raccourci : « reçu » et « lu » ne se perdent pas */
    function noterEnvoi(...l) {
      const m = new Map();
      for (const e of [...lireEnvois(), ...envois, ...l]) {
        const v = m.get(e.id);
        m.set(e.id, { id: e.id, texte: e.texte, at: e.at, ecran: e.ecran || v?.ecran || '', sur: !!(e.sur || v?.sur), lu: !!(e.lu || v?.lu), dit: dits.get(e.id) === true || e.dit === true || v?.dit === true || (dits.has(e.id) ? dits.get(e.id) ?? 'vol' : e.dit ?? v?.dit) });
      }
      envois = [...m.values()].sort((a, b) => b.at - a.at).slice(0, 10);
      for (let n = envois.length; n; n--) try { localStorage.setItem(HISTO, JSON.stringify(envois.slice(0, n))); return n; } catch { /* plein : on garde les plus récents */ }
      return 0;
    }
    const heure = at => {
      const t = new Date(at), jour = t.toDateString() === new Date().toDateString() ? '' : t.toLocaleDateString('fr-FR', { day: 'numeric', month: 'short' }) + ', ';
      return jour + t.toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' });
    };
    const compte = t => { const n = mots(t).filter(m => /[\p{L}\p{N}]/u.test(m)).length; return n.toLocaleString('fr-FR') + (n > 1 ? ' mots' : ' mot'); };
    const phrase = (e, tout) => !tout && e.dit === false && !e.lu && e.sur ? 'Claude n’est pas prévenu' : !tout && e.dit === 'vol' && !dits.has(e.id) && !e.lu && e.sur ? 'Claude n’est peut-être pas prévenu' : (e.lu ? 'Claude l’a lu' : e.sur ? e.dit === true ? 'Claude est prévenu' : 'Reçu' : 'Envoyé, pas encore confirmé') + ' · ' + heure(e.at) + ' · ' + compte(e.texte);
    /* relit dans la base : c'est là que Claude lit. Vrai seulement si le texte entier y est */
    const base = async () => window.claude?.use ? auPlus(Promise.resolve(claude.use('db')).catch(() => null), 10000, null) : null;
    async function verifier(db, id, t) {
      for (const ms of [0, 700, 2000]) {
        if (ms) await pause(ms);
        const s = await auPlus(Promise.resolve().then(() => db.doc('retours/' + id).get()).catch(() => null), 4000, null);
        if (s?.exists && !s.metadata?.fromCache && s.data()?.texte === t) return true;
      }
      return false;
    }
    /* Claude écrit « lu » sur le retour quand il le traite : la page le montre */
    async function suivre() {
      if (envoyer) return;
      const d0 = dernier();
      for (const e of envois.filter(e => !suivis.has(e.id) && (!e.sur || e === d0 && !e.lu))) {
        const { id } = e, moi = () => envois.find(x => x.id === id);
        suivis.add(id);
        try {
          const db = await base();
          if (!db) { suivis.delete(id); return; }
          let refait = false;
          const fin = db.doc('retours/' + id).onSnapshot(s => {
            const m = moi();
            if (!m || s?.metadata?.fromCache) return;
            if (!s?.exists) { // jamais arrivé : on le remet, avec le même id
              if (!m.sur && !refait) { refait = true; Promise.resolve(db.doc('retours/' + id).set({ texte: m.texte, at: m.at, maquette, projet, ecran: m.ecran, de: 'micro' })).catch(() => {}); }
              return;
            }
            const v = s.data();
            if (v.texte === m.texte && (!m.sur || v.lu && !m.lu)) { noterEnvoi({ ...m, sur: true, lu: !!v.lu }); dessiner(); }
            if (v.lu) queueMicrotask(() => typeof fin === 'function' && fin());
          }, () => { suivis.delete(id); });
        } catch { suivis.delete(id); }
      }
    }
    function dessinerListe() {
      const cle = JSON.stringify(envois.map(e => [e.id, e.texte.length, phrase(e)]));
      if (cle === vueListe) return; // rien de neuf : son curseur reste où il est
      vueListe = cle;
      const l = $('.liste'), ouvertes = new Set([...l.querySelectorAll('article[data-o]')].map(a => a.dataset.id));
      l.replaceChildren(...envois.map(e => {
        const a = document.createElement('article'), h = document.createElement('div'), p = document.createElement('p'), c = document.createElement('button');
        a.dataset.id = e.id; h.className = e.sur ? '' : 'non';
        h.append(Object.assign(document.createElement('span'), { textContent: phrase(e, true) }), c);
        c.type = 'button'; c.className = 'petit'; c.textContent = 'Copier';
        c.onclick = async () => { let ok = false; try { await navigator.clipboard.writeText(e.texte); ok = true; } catch { getSelection().selectAllChildren(p); } c.textContent = ok ? 'Copié' : 'Fais Ctrl+C'; setTimeout(() => { c.textContent = 'Copier'; }, 2500); };
        p.dir = 'auto'; p.textContent = e.texte; a.append(h, p);
        if (e.texte.length > 160 || e.texte.split('\n').length > 3) {
          const b = Object.assign(document.createElement('button'), { type: 'button', className: 'suite' });
          const va = o => { a.toggleAttribute('data-o', o); p.className = o ? '' : 'court'; b.textContent = o ? 'Réduire' : 'Tout lire'; };
          b.onclick = () => { va(!a.hasAttribute('data-o')); hauteur(); };
          va(ouvertes.has(e.id)); a.append(b);
        }
        return a;
      }));
    }
    async function voir() {
      liste = !liste; dessiner();
      if (!liste) return;
      $('.range').focus({ preventScroll: true });
      if (envoyer) return;
      try { // ceux de ses autres appareils aussi
        const db = await base(), r = db && await auPlus(db.collection('retours').orderBy('at', 'desc').limit(30).get(), 8000, null);
        if (!r || r.metadata?.fromCache) return;
        noterEnvoi(...r.docs.map(x => ({ id: x.id, ...x.data() })).filter(x => x.maquette === maquette && x.de === 'micro' && typeof x.texte === 'string' && Number.isFinite(x.at)).map(x => ({ ...x, sur: true })));
        dessiner();
      } catch { /* la liste de cet appareil suffit */ }
    }
    /* ---------- Grand écran ---------- */
    const racinePage = document.documentElement, enGrand = () => !!(document.fullscreenElement || document.webkitFullscreenElement);
    const toutLEcran = () => enGrand() || innerWidth >= screen.width - 2 && innerHeight >= screen.height - 2; // aussi le grand écran de l'appli
    let grandNon = !(document.fullscreenEnabled || document.webkitFullscreenEnabled);
    /* Pendant que Claude écoute, il garde son bouton « Stop » visible hors de la page : le grand écran ne peut pas rester.
       En grand écran, dans un navigateur, c'est donc le navigateur qui écoute (« nav »). Dans l'appli Claude, ce n'est pas possible : on le dit. */
    /* il écrit dans un champ de la maquette : ne jamais lui prendre le curseur */
    const champPage = () => { const a = document.activeElement; return !!a && (a.isContentEditable || a.matches('input, textarea, select, iframe')); };
    let forcer = false, insiste = false, tGrand = -1e9, sortieVoulue = false, tMicros = 0;
    const micros = () => { message = 'Grand écran quitté. Pas par toi ? Éteins le micro du chat.'; alerte = !ouvert; clearTimeout(tMicros); const m = message; tMicros = setTimeout(() => { if (message === m) { message = ''; alerte = false; dessiner(); } }, 12000); };
    let tDire = 0, colleMot = '';
    const dire2 = m => { if (echec) return; message = colleMot = m; alerte = !ouvert; dessiner(); clearTimeout(tDire); tDire = setTimeout(() => { colleMot = ''; if (message === m) { message = ''; alerte = false; dessiner(); } }, 6000); };
    async function grand(ecouter) {
      try {
        if (enGrand()) {
          sortieVoulue = true;
          const p = (document.exitFullscreen || document.webkitExitFullscreen).call(document);
          if (ecouter === true && ouvert) { forcer = true; reprendre(); forcer = false; } // même appui : start() l'exige
          return await p;
        }
        const parlait = ouvert && voulu && !veille;
        if (TEL && parlait && dict && navNon) { dire2('Ici, c’est le micro ou le plein écran. Mets pause, puis plein écran.'); return; } // il parle : on ne le coupe pas
        if ((session || arret) && !veille) await arreter(); // ses derniers mots d'abord, puis le grand écran
        if (avantGrand) await avantGrand(); // les micros de la maquette aussi
        sortieVoulue = false; if (!echec) message = '';
        await (racinePage.requestFullscreen || racinePage.webkitRequestFullscreen).call(racinePage);
        if (parlait && ouvert && !navNon) reprendre();
      } catch { grandNon = true; dessiner(); } // refusé ici : pas de bouton qui ne fait rien
    }
    for (const t of ['fullscreenchange', 'webkitfullscreenchange']) document.addEventListener(t, () => {
      placer(true);
      if (enGrand()) {
        tGrand = performance.now();
        if (ouvert) { if (session && moteur !== nav) arreter().then(() => { if (enGrand() && ouvert) navNon ? montrer('grand') : reprendre(); }); else if (dict && navNon) montrer('grand'); if (!champPage() && !TEL) champ.focus({ preventScroll: true }); }
      } else {
        if (etat === 'grand') { voulu = false; etat = 'pause'; }
        if (!sortieVoulue && performance.now() - tGrand < 1500 && !echec) micros(); // coupé aussitôt, pas par lui
        sortieVoulue = false;
      }
      dessiner();
    });

    /* ---------- Le texte et son brouillon ---------- */
    // un brouillon par onglet : deux onglets de la même maquette ne s'écrasent jamais
    const CLE = 'retour-micro:' + maquette, MIENNE = CLE + '|' + neuf();
    /* base = mots sûrs ; part = phrase en cours, remplacée d'un bloc à chaque nouvelle écoute ;
       apres = ce qu'il a tapé derrière la phrase en cours (vide s'il n'y a pas de phrase en cours) */
    const vide = () => ({ base: '', part: '', apres: '' }), entier = o => o.base + o.part + o.apres;
    let d = vide(), ecran = '', debut = 0;
    let essai = null;                               // dernier envoi tenté : {id, texte}
    let compose = false, attente = [];              // accent en cours de frappe : on ne touche pas à la case, la dictée attend
    let sel = null, vuApres = 0;                    // sel = curseur juste avant la frappe ; vuApres = longueur de « apres » dans vu
    let vu = '', tape = false, tDicte = 0, tTouche = 0; // vu = dernier texte de la case ; tape = le dernier à écrire, c'est lui

    function texte() {
      if (!compose) return entier(d);
      const o = fusion(champ.value).d;
      for (const [text, fini] of attente) entendre(o, text, fini);
      return entier(o);
    }
    const unir = (...l) => [...new Set(l.filter(Boolean))].join(' ; ');
    function garder() {
      const t = texte();
      if (t.trim()) { ecran ||= ouEstIl(); debut ||= Date.now(); } else { ecran = ''; debut = 0; essai = null; }
      // tant que l'envoi n'a pas réussi, ce qui part reste dans le brouillon, devant la suite
      const b = !lot ? { texte: t, ecran, at: debut, essai }
        : { texte: entier(lot.d) + (t.trim() ? '\n' + t : ''), ecran: unir(lot.ecran, ecran), at: lot.debut, essai: lot.essai };
      doubler(b);
      try {
        if (b.texte.trim()) localStorage.setItem(MIENNE, JSON.stringify(b));
        else localStorage.removeItem(MIENNE);
        return true;
      } catch { return false; /* stockage fermé : les mots restent en mémoire */ }
    }
    /* Le brouillon est aussi gardé dans la base de la page : une nouvelle version de la maquette ne l'efface pas.
       On ne l'écrit qu'après l'avoir relu, pour ne jamais effacer par une case vide. */
    let relu = false, tDouble = 0, doublure = '', aDoubler = null;
    function doubler(b) {
      /* sessionStorage : immédiat, et il reste quand la page se recharge toute seule */
      try { if (b.texte.trim()) sessionStorage.setItem(CLE, JSON.stringify(b)); else if (relu) sessionStorage.removeItem(CLE); } catch { /* fermé */ }
      if (envoyer || !relu) return;
      aDoubler = b;
      if (tDouble) return; // une écriture est prévue : elle prendra le dernier texte, sans jamais être repoussée
      tDouble = setTimeout(async () => {
        const v = aDoubler, t = v.texte.trim() ? v.texte : '';
        tDouble = 0;
        if (t === doublure) return;
        const db = await base();
        if (db) try { await db.doc('brouillons/' + NOM).set({ texte: t, ecran: v.ecran || '', at: v.at || Date.now() }); doublure = t; } catch { /* le brouillon local reste */ }
      }, 700);
    }
    const NOM = maquette.replace(/[^\w-]+/g, '-');
    /* micro ouvert : un signe de vie, lu avant de mettre la page à jour */
    setInterval(async () => {
      if (envoyer || !ouvert && !texte().trim()) return;
      const db = await base();
      db?.doc('brouillons/signe').set({ vu: Date.now(), maquette }).catch(() => {});
    }, 10000);
    /* des mots retrouvés : la case s'ouvre, pour qu'il les voie */
    const ouvrirCase = () => { if (texte().trim()) { ouvert = true; petit = false; dessiner(); ecrire(); } };
    async function relireDoublure() {
      if (envoyer) return;
      try {
        const db = await base();
        if (!db) return;
        /* le tour d'avant aussi : son texte non envoyé suit la nouvelle version */
        const noms = [maquette, maquette.replace(/\d+$/, n => n - 1)].map(n => n.replace(/[^\w-]+/g, '-'));
        for (const nom of noms) {
          const s = await auPlus(db.doc('brouillons/' + nom).get(), 8000, null), v = s?.exists && s.data();
          if (!v?.texte?.trim()) continue;
          doublure = nom === noms[0] ? v.texte : '';
          if (!texte().trim() && !lot && !envois.some(e => e.texte === v.texte.trim())) { remettre(v.texte, v.ecran, v.at); ecrire(); ouvrirCase(); }
          if (nom !== noms[0]) db.doc('brouillons/' + nom).set({ texte: '', ecran: '', at: Date.now() }).catch(() => {});
          break;
        }
        try { const b = JSON.parse(sessionStorage.getItem(CLE)); if (b?.texte?.trim() && !texte().trim() && !lot && !envois.some(e => e.texte === b.texte.trim())) remettre(b.texte, b.ecran, b.at); } catch { /* rien */ }
        relu = true; garder(); ouvrirCase();
      } catch { /* la page marche sans */ }
    }
    /* Chaque onglet tient un verrou à son nom, que le navigateur rend quand l'onglet se ferme.
       Verrou libre = brouillon abandonné : le premier onglet qui s'ouvre le reprend, et lui seul.
       Sans verrous (vieux navigateur), on reprend tout : un double vaut mieux qu'une perte. */
    navigator.locks?.request(MIENNE, () => new Promise(() => {})).catch(() => {});
    const lire = k => { try { const b = JSON.parse(localStorage.getItem(k)); return typeof b?.texte === 'string' && b.texte.trim() ? b : null; } catch { return null; } };
    async function reprendreBrouillons(tour = 0) {
      let cles = [], occupe = false;
      try { cles = Object.keys(localStorage).filter(k => k === CLE || k !== MIENNE && k.startsWith(CLE + '|') && /^[\w-]+$/.test(k.slice(CLE.length + 1))); } catch { return; }
      const age = k => lire(k)?.at || 0;
      for (const k of cles.sort((x, y) => age(y) - age(x))) { // le plus ancien finit en tête
        const prendre = async libre => {
          if (!libre) { occupe = true; return; }
          while (lot || compose) await pause(200); // un envoi ou un accent en cours : on attend
          adopter(k);
        };
        if (navigator.locks) await navigator.locks.request(k, { ifAvailable: true }, prendre).catch(() => prendre(true));
        else await prendre(true);
      }
      // la page d'avant rend parfois son verrou un peu après le rechargement
      if (occupe && tour < 3) setTimeout(reprendreBrouillons, 400 << tour, tour + 1);
    }
    function adopter(k) {
      const b = lire(k); // relu sous verrou : un autre onglet a pu le prendre
      if (!b) return;
      const decale = remettre(b.texte, b.ecran, b.at, b.essai || (b.id ? { id: b.id, texte: b.texte.trim() } : null));
      if (garder()) try { localStorage.removeItem(k); } catch { /* idem */ } // écrit ici d'abord, retiré là-bas ensuite
      ecrire(decale); dessiner();
      dejaArrive();
    }
    /* page rechargée avant la réponse : son texte est peut-être déjà dans la base */
    async function dejaArrive() {
      const e = essai;
      if (!e?.id) return;
      const db = !envoyer && await base(), s = db && await auPlus(Promise.resolve().then(() => db.doc('retours/' + e.id).get()).catch(() => null), 8000, null), v = s?.exists && !s.metadata?.fromCache && s.data();
      if (v && v.texte === e.texte) arriveTard({ id: e.id, texte: v.texte, at: v.at, ecran: v.ecran }, true);
      else if (essai === e && !lot && texte().trim()) { echec = true; alerte = !ouvert; message = bande ? 'Pas envoyé' : PAS_ENVOYE; dessiner(); } // page rouverte après un envoi raté : il le voit, avec ses mots
    }
    /* remet un ancien texte devant celui de la case ; rend la longueur ajoutée */
    function remettre(t, ou, quand, e) {
      const devant = t + (texte().trim() ? '\n' : '');
      d.base = devant + d.base;
      ecran = unir(ou, ecran);
      debut = quand || debut;
      essai ||= e;
      return devant.length;
    }
    /* où il était quand il a commencé à parler : adresse interne + premier titre vraiment visible */
    function ouEstIl() {
      const vus = [...document.querySelectorAll('h1,h2,h3,[role=heading]')].filter(h => h.textContent.trim() && h.getClientRects().length && getComputedStyle(h).visibility === 'visible');
      const devant = vus.find(h => {
        const r = h.getClientRects()[0], e = document.elementFromPoint(r.left + r.width / 2, r.top + r.height / 2);
        return e && (h.contains(e) || e.contains(h));
      });
      const titre = (devant || vus[0])?.textContent.trim().replace(/\s+/g, ' ').slice(0, 120) || document.title;
      return [location.hash, titre].filter(Boolean).join(' · ');
    }
    /* son curseur est posé quelque part (il corrige, ou il vient de taper) : il ne bouge pas, les mots dictés vont à la fin */
    const curseurPose = () => racine.activeElement === champ && (tape || champ.selectionStart < champ.value.length);
    /* recopie le texte dans la case ; decale = longueur ajoutée au début. Rend vrai si la case a changé */
    function ecrire(decale = 0) {
      const t = entier(d), change = !compose && champ.value !== t;
      if (change) {
        const { selectionStart: a, selectionEnd: b } = champ, pose = curseurPose(), n = champ.value.length;
        // curseur derrière la phrase en cours : il reste à la même distance de la fin
        const ou = c => vuApres && n - c <= vuApres ? t.length - n + c : c + decale;
        champ.value = vu = t;
        if (pose) champ.setSelectionRange(ou(a), ou(b));
        tape = pose && ou(a) >= t.length; // il était en train de taper au bout : la dictée suivante n'emporte pas son curseur
      }
      if (!compose) vuApres = d.apres.length;
      taille();
      return change;
    }
    /* une ou deux lignes (trois s'il a sauté des lignes), toujours sur les derniers mots */
    function taille() {
      if (!ouvert) return;
      const haut = champ.scrollTop, vides = (champ.value.match(/\s*$/)[0].match(/\n/g) || []).length;
      champ.style.height = '20px';
      const h = !champ.value || champ.scrollHeight <= 30 ? 20 : vides > 1 ? 60 : 40;
      champ.style.height = h + 'px';
      // il corrige au milieu : on ne bouge pas la vue. Quelques secondes après, on revient aux derniers mots
      const corrige = racine.activeElement === champ && champ.selectionStart < champ.value.length && Date.now() - tTouche < 4000;
      champ.scrollTop = corrige ? haut : champ.scrollHeight - h - Math.max(0, vides + 1 - h / 20) * 20;
      bEnvoyer.disabled = !texte().trim() || !!lot;
      hauteur();
    }
    const change = () => { garder(); const c = ecrire(); arriver(); return c; };

    /* Mots de la dictée. Une phrase commencée avant l'envoi : ce qui est déjà parti ne revient pas.
       Au premier mot différent on garde tout : mieux vaut un mot en double qu'un mot perdu */
    const nu = m => m.normalize('NFD').toLowerCase().replace(/[^\p{L}\p{N}]/gu, '');
    function reste(text) {
      if (!session?.dit) return text || '';
      const a = mots(session.dit), b = mots(text);
      let i = 0;
      while (i < a.length && i < b.length && nu(a[i]) === nu(b[i])) i++;
      const suite = b.slice(i).join(' ');
      return nu(suite) ? suite : '';
    }
    // curseur posé juste avant : toujours un espace, pour que la suite de sa frappe ne se colle pas aux mots dictés
    const coller = (t, o) => !o.base || /^ /.test(t) && /[^\S\n]$/.test(o.base) ? t.trimStart()
      : t && !/^\s/.test(t) && (!/\s$/.test(o.base) || o === d && curseurPose() && champ.selectionStart <= o.base.length) ? ' ' + t : t;
    /* la phrase en cours est remplacée d'un bloc ; finie, elle rejoint les mots sûrs avec ce qu'il a tapé derrière */
    function entendre(o, text, fini) {
      o.part = coller(text, o);
      if (fini || !o.part) sceller(o);
    }
    function sceller(o) { o.base += o.base || o.part ? o.part + o.apres : o.apres.trimStart(); o.part = o.apres = ''; }
    const couper = () => { if (moteur === nav && nav) nav.couper(); else session.dit = session.brut; };
    function recevoir(text, fini) {
      if (!session || session.attend) return;
      if (session.muet) return;
      const garde = ecouterOrdre(text, fini);
      if (veille) return;
      const t = garde ? '' : reste(text), o = session.cible || d;
      session.brut = fini ? '' : text || '';
      if (fini) session.dit = '';
      if (garde) { d.part = ''; change(); return; }
      if (o === d && t.trim()) touche = true;
      if (compose && o === d) attente.push([t, fini]); else entendre(o, t, fini);
      if (change()) tDicte = Date.now();
    }
    const surPartiel = ({ text }) => recevoir(text, false), surFinal = ({ text }) => recevoir(text, true);

    /* Sa frappe : on cherche ce qui a changé entre vu et v. Elle ne touche jamais la phrase en cours,
       que la dictée réécrit : tapé dedans ou derrière, ça va juste après elle */
    const MOT = /^[\p{L}\p{N}]/u, FINMOT = /[\p{L}\p{N}]$/u;
    function fusion(v) {
      const o = { ...d };
      if (v === vu) return { d: o, curseur: champ.selectionStart };
      let s = sel?.s, e = sel?.e;
      const juste = sel && v.length >= s + vu.length - e && v.startsWith(vu.slice(0, s)) && v.endsWith(vu.slice(e));
      if (!juste) { // effacé, annulé, corrigé par le clavier : on compare
        const c = champ.selectionEnd, max = Math.min(vu.length, v.length);
        let f = v.length - c; // ce qui suit le curseur n'a pas changé
        if (f > max || !vu.endsWith(v.slice(c))) for (f = 0; f < max && v.at(-1 - f) === vu.at(-1 - f);) f++;
        for (s = 0; s < max - f && v[s] === vu[s];) s++;
        e = vu.length - f;
      }
      let ins = v.slice(s, v.length - (vu.length - e));
      const B = o.base.length, P = B + o.part.length;
      if (!o.part) {
        // il se met à taper juste derrière un mot dicté : c'est un nouveau mot
        if (sel?.neuf && s === vu.length && /\S$/.test(vu) && MOT.test(ins)) ins = ' ' + ins;
        o.base = vu.slice(0, s) + ins + vu.slice(e);
        return { d: o, curseur: s + ins.length };
      }
      const queue = o.apres.slice(Math.max(0, e - P));
      if (s <= B + o.part.match(/^\s*/)[0].length) { // devant la phrase en cours
        o.base = vu.slice(0, s) + ins + o.base.slice(e);
        o.apres = queue;
        const p = o.part.trimStart();
        o.part = o.base && !/\s$/.test(o.base) ? ' ' + p : p;
        return { d: o, curseur: s + ins.length };
      }
      const tete = o.apres.slice(0, Math.max(0, s - P));
      if (!tete && MOT.test(ins)) ins = ' ' + ins;
      if (s < P && FINMOT.test(ins) && MOT.test(queue)) ins += ' ';
      o.apres = tete + ins + queue;
      return { d: o, curseur: P + tete.length + ins.length };
    }
    function saisie() {
      if (compose) { touche = true; change(); return; }
      const v = champ.value;
      if (v !== vu) {
        const f = fusion(v), t = entier(d = f.d);
        touche = true;
        if (v !== t) { champ.value = t; champ.setSelectionRange(f.curseur, f.curseur); }
        vu = t;
        // après un retour à la ligne, le curseur suit la dictée ; après un mot, il reste au bout de ce mot
        tape = (!d.part || !!d.apres) && !t.endsWith('\n');
      }
      sel = null;
      if (echec) { echec = false; message = ''; dessiner(); }
      change();
    }
    const noter = () => { if (!compose) sel = { s: champ.selectionStart, e: champ.selectionEnd, neuf: !tape && Date.now() - tDicte < 3000 }; };
    function finCompose() {
      if (!compose) return;
      const suite = attente;
      compose = false; attente = [];
      saisie();
      for (const [text, fini] of suite) { entendre(d, text, fini); change(); }
    }
    /* un accent (ou le mot en cours d'un clavier de téléphone) n'est pas encore validé : on le valide */
    function finirAccent() {
      if (!compose) return;
      const dedans = racine.activeElement === champ;
      champ.blur(); finCompose();
      if (dedans) champ.focus({ preventScroll: true });
    }
    champ.addEventListener('compositionstart', () => { noter(); compose = true; });
    champ.addEventListener('compositionend', finCompose);
    champ.addEventListener('beforeinput', e => {
      noter();
      // deux lignes vides au plus à la fin : ses mots ne sortent pas de la vue
      if (/^insert(LineBreak|Paragraph)$/.test(e.inputType) && !champ.value.slice(champ.selectionEnd).trim()
        && (champ.value.slice(0, champ.selectionStart).match(/\s*$/)[0] + champ.value.slice(champ.selectionEnd)).split('\n').length > 2) e.preventDefault();
    });
    champ.addEventListener('input', saisie);
    for (const t of ['keydown', 'pointerdown', 'input']) champ.addEventListener(t, () => { tTouche = Date.now(); }, true);
    /* Entrée va à la ligne, Ctrl+Entrée envoie */
    champ.addEventListener('keydown', e => {
      if (e.key !== 'Enter' || e.isComposing || compose || e.keyCode === 229) return;
      if (e.repeat) return e.preventDefault(); // touche restée enfoncée (par exemple en ouvrant)
      if (e.ctrlKey || e.metaKey) { e.preventDefault(); partir(); }
    });

    /* ---------- Les ordres à la voix ---------- */
    function neufOrdre() { return { n: '', at: 0, t0: 0, avant: 0, fini: false, garde: null, t: 0, muet: false }; }
    /* vrai = la phrase est peut-être un ordre : on la garde de côté au lieu de l'écrire */
    function ecouterOrdre(text, fini) {
      const n = voxN(text), v = ordre, tot = Date.now();
      if (!n || !session || session.cible || arret) return false;
      if (v.fini) { rendreOrdre(); v.avant = v.at; v.t0 = tot; v.n = ''; v.fini = false; }
      if (!v.t0) v.t0 = tot;
      if (n !== v.n) { v.n = n; v.at = tot; clearTimeout(v.t); v.t = 0; }
      v.fini = fini;
      // il a tapé derrière la phrase, un accent est en cours, ou le début est déjà parti : c'est du texte
      const k = !veille && (compose || d.apres || session.dit) ? '' : voxCmd(n, veille);
      if (!k || k === 'pause' && veille || v.avant && v.t0 - v.avant < AVANT) { clearTimeout(v.t); v.t = 0; return false; }
      if (fini) { clearTimeout(v.t); if (!veille) v.garde = text; v.t = setTimeout(obeir, veille ? 0 : APRES, k, session); return true; }
      if (!v.t) v.t = setTimeout(obeir, veille ? 700 : STABLE, k, session);
      return false;
    }
    /* il a continué à parler : ce n'était pas un ordre, ses mots reviennent */
    function rendreOrdre() {
      const t = ordre.garde;
      if (t === null) return;
      ordre.garde = null; clearTimeout(ordre.t); ordre.t = 0;
      entendre(d, t, true); change();
    }
    async function obeir(k, s) {
      if (!ouvert || arret || session && session !== s && moteur !== nav) return;
      ordre.t = 0;
      if (!veille && (d.apres || compose)) { rendreOrdre(); return; } // il vient de taper dedans
      ordre.garde = null;
      if (!veille) { d.part = ''; change(); }
      try { navigator.vibrate?.(40); } catch { /* idem */ }
      if (k === 'reprise') return finVeille();
      if (k === 'pause' && moteur === nav && nav) { if (session) couper(); ordre = neufOrdre(); return enVeille(); }
      if (session) session.muet = true; // les derniers mots qui arrivent encore sont l'ordre lui-même
      const m = message;
      parVoix = k === 'stop' ? 'coupe' : 'touche';
      await arreter();
      if (k !== 'pause' || !ouvert || voulu || session || document.hidden || echec || message !== m) return dessiner();
      // la dictée de Claude ne repart que d'un appui. Si le navigateur a déjà le droit d'écouter, c'est lui qui attend « reprends »
      if (nav && !navNon && !APPLI_TEL && (navOk || paroleOk)) { parVoix = ''; insiste = false; colle = voulu = true; enVeille(); demarrer(); }
    }
    function enVeille() {
      veille = true; clearTimeout(tVeille);
      tVeille = setTimeout(() => { if (veille) { parVoix = 'touche'; arreter(); } }, VEILLE_MAX);
      if (session && !session.attend) montrer('veille');
    }
    /* reprendre, à la voix ou d'un appui : la même case, la même écoute. Ce qu'elle a entendu en pause n'est pas écrit */
    function finVeille() {
      veille = false; clearTimeout(tVeille); clearTimeout(ordre.t); ordre = neufOrdre();
      if (session && !session.attend) { couper(); return montrer('ecoute'); }
      montrer('charge'); if (!session) demarrer();
    }

    /* ---------- Le micro ---------- */
    const Reco = !APPLI && (window.SpeechRecognition || window.webkitSpeechRecognition);
    let navNon = !Reco, colle = false, moteur = null; // colle : une écoute commencée avec le navigateur continue avec lui
    const nav = Reco && (() => {
      let r = null, fini = null, tFin = 0, veutStop = false, rapides = 0, entendu = false, dits = [], cles = 0, pris = '', des = 0; // morceaux entendus, combien sont finis ; ce qui est déjà rangé ailleurs, et depuis quel morceau
      /* Le navigateur réécrit ses morceaux (« quatre vingt » devient « 80 »). Ce qui est déjà rangé est retrouvé à la ressemblance ;
         si rien ne ressemble, on garde tout : mieux vaut un mot en double qu'un mot perdu */
      const ecart = (a, b) => {
        let l = [...Array(b.length + 1).keys()];
        for (let i = 1; i <= a.length; i++) { const m = [i]; for (let j = 1; j <= b.length; j++) m[j] = Math.min(m[j - 1] + 1, l[j] + 1, l[j - 1] + (a[i - 1] !== b[j - 1])); l = m; }
        return l[b.length];
      };
      /* combien de mots de b disent déjà a ? mot à mot : un chiffre vaut jusqu'à 4 mots, deux mots collés en valent un */
      const deja = (a, b) => {
        const A = mots(a).map(nu).filter(Boolean), B = mots(b).map(nu), n = B.length, m = A.length;
        const c = Array.from({ length: m + 1 }, () => Array(n + 1).fill(Infinity)); c[0][0] = 0;
        const mieux = (x, y, v) => { if (x <= m && y <= n && v < c[x][y]) c[x][y] = v; };
        for (let x = 0; x <= m; x++) for (let y = 0; y <= n; y++) {
          const v = c[x][y], p = A[x], q = B[y];
          if (q !== undefined) mieux(x, y + 1, v + (q ? .6 : 0));
          if (p !== undefined) mieux(x + 1, y, v + .7);
          if (!p || !q) continue;
          mieux(x + 1, y + 1, v + ecart(p, q) / Math.max(p.length, q.length));
          if (/\d/.test(q) && !/\d/.test(p)) for (let k = 1; k < 5; k++) mieux(x + k, y + 1, v + .2 + k * .1);
          if (p + A[x + 1] === q) mieux(x + 2, y + 1, v);
          if (q + B[y + 1] === p) mieux(x + 1, y + 2, v);
        }
        let k = 0, bas = m * .5 + 1e-9;
        for (let y = 1; y <= n; y++) if (c[m][y] < bas) { bas = c[m][y]; k = y; }
        while (k && k < n && !B[k]) k++;
        return k;
      };
      const suite = i => {
        const t = dits[i];
        if (!pris) return t;
        const k = deja(pris, dits.slice(des).join(' ')) - mots(dits.slice(des, i).join(' ')).length;
        if (k <= 0) return t;
        const s = mots(t).slice(k).join(' ');
        return nu(s) ? ' ' + s : '';
      };
      const clore = raison => { const f = fini; if (!r) return; r = null; fini = null; clearTimeout(tFin); f?.(); if (moteur === nav) surEtat({ state: 'idle', reason: raison }); };
      /* Android s'arrête après chaque phrase et répète la phrase entière à chaque mot : on relance aussitôt, et on ne garde que la dernière version */
      function telephone(x) {
        const ici = f => e => { if (r === x) f(e); };
        let raison = 'stopped', t0 = Date.now();
        x.continuous = false; x.interimResults = true; x.lang = 'fr-FR';
        x.onstart = ici(() => { t0 = Date.now(); surEtat({ state: 'listening' }); });
        x.onresult = ici(e => {
          let t = '';
          for (const m of e.results) {
            const n = m[0].transcript.trim(), a = nu(t), b = nu(n);
            if (!b) continue;
            t = !a || b.length >= a.length && ecart(a, b.slice(0, a.length)) <= a.length * .3 ? n : t + ' ' + n;
          }
          if (!t) return;
          entendu = true; rapides = 0; dits = [t];
          surPartiel({ text: suite(0) });
        });
        x.onerror = ici(e => { raison = { 'not-allowed': 'nav_refus', 'service-not-allowed': 'nav_refus', 'language-not-supported': 'nav_refus', 'audio-capture': 'nav_refus', network: entendu ? 'upstream_error' : 'nav_refus' }[e.error] || 'stopped'; });
        x.onend = ici(() => {
          if (dits.length) { const t = suite(0); dits = []; pris = ''; des = 0; surFinal({ text: t }); }
          if (raison === 'stopped' && !veutStop && !document.hidden) {
            rapides = Date.now() - t0 < 600 ? rapides + 1 : 0;
            if (rapides < 5) { const y = r = new Reco(); telephone(y); try { y.start(); return; } catch { /* on passe par la relance normale */ } }
            else if (!entendu) raison = 'nav_refus';
          }
          clore(raison);
        });
      }
      return {
        start() {
          if (r) return Promise.resolve();
          let raison = 'stopped';
          dits = []; pris = ''; cles = 0; des = 0; veutStop = false;
          const x = r = new Reco();
          if (TEL) { telephone(x); surEtat({ state: 'starting' }); x.start(); return Promise.resolve(); }
          x.continuous = x.interimResults = true; x.lang = 'fr-FR';
          const ici = f => e => { if (r === x) f(e); };
          x.onstart = ici(() => surEtat({ state: 'listening' }));
          x.onresult = ici(e => {
            let part = '';
            dits = [...e.results].map(x => x[0].transcript);
            for (let i = cles; i < dits.length; i++) {
              if (e.results[i].isFinal && i === cles) { cles++; surFinal({ text: suite(i) }); } else part += suite(i);
            }
            if (part) surPartiel({ text: part });
          });
          x.onerror = ici(e => { raison = { 'not-allowed': 'nav_refus', 'service-not-allowed': 'nav_refus', 'language-not-supported': 'nav_refus', 'audio-capture': 'upstream_error', network: 'upstream_error' }[e.error] || 'stopped'; });
          x.onend = ici(() => clore(raison));
          surEtat({ state: 'starting' });
          x.start();
          return Promise.resolve();
        },
        couper() { const t = dits.slice(cles).join(' '); if (t.trim()) { pris = t; des = cles; } },
        stop() {
          veutStop = true;
          if (!r) return Promise.resolve();
          const x = r;
          return new Promise(ok => { fini = ok; tFin = setTimeout(() => { if (r === x) { try { x.abort(); } catch { /* idem */ } clore('stopped'); } }, 2200); try { x.stop(); } catch { clore('stopped'); } });
        },
      };
    })();
    /* start() doit partir du geste même : rien n'est attendu avant */
    function demarrer() {
      clearTimeout(tRelance);
      if (!voulu || session || arret) return;
      const force = forcer || insiste, auNav = !navNon && !force && (enGrand() || colle);
      // F11 dans un navigateur : c'est son grand écran à lui, Claude peut écouter
      if (!auNav && !force && dict && (enGrand() || APPLI && toutLEcran())) return montrer('grand');
      // téléphone : la dictée n'y existe pas, inutile de faire attendre la réponse de Claude
      if (!dict && !auNav) return montrer(sansMicro || TEL ? 'sans' : 'charge');
      if (dict && etatDict !== 'idle') dict.stop().catch(() => {}); // la maquette avait le micro : on le reprend proprement
      moteur = auNav ? nav : dict; colle = auNav;
      const s = session = { attend: true, brut: '', dit: '', cible: null, muet: false };
      parVoix = ''; if (moteur !== nav || !nav) { clearTimeout(ordre.t); ordre = neufOrdre(); }
      if (etat !== 'geste' && etat !== 'veille') montrer('charge');
      let p;
      try { p = Promise.resolve(moteur.start()); } catch (e) { p = Promise.reject(e); }
      p.catch(e => {
        const code = e?.code || 'upstream_error';
        // « stopped » : la vraie raison arrive par onState, on lui laisse un instant
        if (code === 'stopped') setTimeout(() => { if (session === s) finie(code); }, 80);
        else if (session === s) finie(code);
      });
    }
    function surEtat({ state, reason }) {
      if (moteur !== nav || !nav) etatDict = state;
      if (!session) return; // en pause : c'est le micro de la maquette
      if (state === 'idle') { if (!session.attend) finie(reason || 'stopped'); return; }
      if (state === 'finishing') { if (!session.attend) montrer('fin'); return; }
      session.attend = false;
      if (state !== 'listening') { if (etat !== 'veille') montrer('charge'); return; }
      refuse = false; if (moteur === nav) navOk = true;
      if (!echec && message !== colleMot) message = '';
      clearTimeout(tCalme); tCalme = setTimeout(() => { essais = 0; }, 5000);
      montrer(veille ? 'veille' : 'ecoute');
    }
    const poser = () => {
      const o = session?.cible || d;
      if (ordre.t && !veille && !session?.muet) { clearTimeout(ordre.t); ordre.t = 0; if (voulu && !d.apres && !compose) { d.part = ''; ordre.garde = null; ordre.fin = voxCmd(ordre.n); } } // l'écoute se coupe juste après l'ordre : c'est aussi un silence
      if (o !== d || !compose) sceller(o);
      else if (attente.length) attente.at(-1)[1] = true; // un accent est en cours : la phrase sera rangée juste après
      else attente.push([d.part, true]);
      session = null; clearTimeout(tCalme); change();
    };
    /* une écoute se termine. S'il n'a pas demandé la pause, on relance */
    function finie(raison) {
      poser();
      if (ordre.fin) { const k = ordre.fin; ordre.fin = ''; obeir(k, null); if (k === 'stop' || !veille) return; }
      if (!voulu) return;
      if (veille && raison !== 'stopped' && raison !== 'upstream_error') { // le navigateur ne peut pas attendre « reprends » : un appui suffira
        if (raison === 'nav_refus') { navNon = true; navOk = paroleOk = false; }
        parVoix = 'touche'; arreter(); return montrer('pause');
      }
      const dire = m => { if (!echec) message = m; }; // « Pas envoyé » passe avant
      const arreterLa = m => { voulu = false; dire(m); montrer('pause'); };
      if (raison === 'not_granted') { refuse = true; return arreterLa(ERREURS.not_granted); }
      if (raison === 'nav_refus') { // première fois : la page demande, puis se recharge. Sinon, pas de micro du navigateur ici
        navNon = true; colle = false;
        if (TEL && enGrand() && dict) { grand(true); dire2('Plein écran quitté : ici, il coupe le micro.'); return; } // le micro passe d'abord
        if (enGrand() && dict) { voulu = false; dire('Autorise le micro, puis remets le grand écran.'); return montrer('grand'); }
        return demarrer();
      }
      if (raison === 'viewer_stopped' || raison === 'dismissed') return arreterLa(''); // c'est lui qui a dit stop
      if (raison === 'unavailable') { dict = null; sansMicro = true; return montrer('sans'); }
      if (raison === 'no_gesture') return montrer('geste'); // Claude exige un appui : le prochain, n'importe où, relance
      if (!['stopped', 'hidden', 'time_limit'].includes(raison)) dire(ERREURS[raison] || ERREURS.upstream_error);
      if (!veille) montrer('charge');
      if (document.hidden) return; // relancé au retour sur la page
      tRelance = setTimeout(demarrer, [300, 1000, 3000, 8000, 15000][Math.min(essais++, 4)]);
    }
    /* libère vraiment le micro, après les derniers mots (2,5 s au plus, comme le QG) */
    function arreter() {
      voulu = colle = veille = false;
      clearTimeout(tRelance); clearTimeout(tVeille); clearTimeout(ordre.t); ordre = neufOrdre();
      if (arret) return arret;
      if (!session) { if (['charge', 'geste', 'ecoute', 'veille'].includes(etat)) montrer('pause'); return Promise.resolve(); }
      const s = session;
      montrer('fin');
      return arret = auPlus(Promise.resolve(moteur?.stop()).catch(() => {}), 2500).then(() => {
        if (session === s) poser();
        arret = null;
        if (etat === 'fin') montrer('pause');
        if (voulu) demarrer(); // il a rouvert entre-temps
      });
    }
    const reprendre = expres => { voulu = true; parVoix = ''; insiste = expres === true || insiste && etat === 'geste'; if (!echec && message !== colleMot) message = ''; essais = 0; demarrer(); };

    /* relance au premier geste, où qu'il soit : sans prendre la main sur ce qu'il fait */
    const geste = e => {
      if (!e.isTrusted || !voulu || session || arret || e.key === 'Escape') return;
      if (e.composedPath().some(n => n.localName === 'button' && racine.contains(n))) return; // nos boutons ont leur propre rôle
      demarrer();
    };
    addEventListener('click', geste, true);
    addEventListener('click', () => setTimeout(() => {
      if (!ouvert || etat !== 'grand' || racine.activeElement) return;
      if (!champPage() && !TEL) champ.focus({ preventScroll: true });
    }, 0), true);
    addEventListener('keydown', geste, true);
    document.addEventListener('visibilitychange', () => {
      if (!document.hidden) return demarrer();
      // page cachée : tout se coupe. La dictée de Claude le fait d'elle-même ; le navigateur, non
      if (veille) { parVoix = 'touche'; arreter(); } else if (session && nav && moteur === nav) nav.stop();
    });
    if (nav && !APPLI_TEL) Promise.resolve(window.claude?.use?.('permissions')).then(p => p?.state?.('speech')).then(e => { paroleOk = (e?.state ?? e) === 'granted'; }).catch(() => {});

    (async () => {
      const lent = setTimeout(() => { sansMicro = true; if (ouvert && voulu) montrer('sans'); }, 10000);
      const d = window.claude?.use ? await Promise.resolve(claude.use('dictation')).catch(() => null) : null;
      clearTimeout(lent);
      sansMicro = !d;
      if (d) { dict = d; const deClaude = f => e => {
        if (moteur !== nav || !nav) return f(e);
        if (e.state) etatDict = e.state;
        if (session && (e.state === 'starting' || e.state === 'listening')) arreter(); // la maquette prend le micro de Claude : jamais les deux à la fois
      }; d.onPartial(deClaude(surPartiel)); d.onFinal(deClaude(surFinal)); d.onState(deClaude(surEtat)); }
      if (ouvert) demarrer();
    })();

    /* ---------- Ouvrir, fermer, envoyer ---------- */
    function ouvrir() {
      clearTimeout(tEnvoye); clearTimeout(tRond);
      tOuvert = performance.now();
      { const r = rond.getBoundingClientRect(); ouRond = r.width ? { x: r.x + r.width / 2, y: r.y + r.height / 2 } : null; }
      ouvert = true; alerte = false; etat = 'pause';
      if (envoi === 'envoye') envoi = '';
      if (refuse && !echec && !toutLEcran()) { message = ERREURS.not_granted; } // il a dit non : on ne redemande pas tout seul
      if (TEL) { petit = true; if (!sansMicro && champPage()) document.activeElement.blur(); } // sinon son clavier reste ouvert
      dessiner(); ecrire();
      if (!reduit() && !(TEL && dict)) champ.focus({ preventScroll: true }); // téléphone : le clavier ne s'ouvre que s'il touche la case
      if (TEL && enGrand() && navNon && dict && !refuse) return grand(true); // ici le plein écran coupe le micro : il veut parler
      if (!refuse || toutLEcran()) reprendre();
    }
    function fermer() {
      clearTimeout(tEnvoye);
      const dedans = !!racine.activeElement;
      ouvert = alerte = liste = false; parVoix = '';
      if (envoi === 'envoye') envoi = '';
      if (!echec) message = '';
      arreter();
      dessiner();
      if (dedans) rond.focus({ preventScroll: true });
    }
    /* sans « envoyer » : un document retours/<id> dans la base de l'artifact */
    async function versBase({ id: cle, ...retour }) {
      const db = await base();
      if (!db) return false;
      await db.doc('retours/' + cle).set(retour);
      return await verifier(db, cle, retour.texte) ? true : 'pas sûr';
    }
    /* la réponse est arrivée après 30 secondes : si la case n'a pas changé, c'est fini */
    function arriveTard(r, sur) {
      noterEnvoi({ id: r.id, texte: r.texte, at: r.at, ecran: r.ecran, sur });
      const plein = d.base.trimStart();
      if (!lot && !compose && essai?.id === r.id && plein.startsWith(r.texte)) { // ce qui est arrivé sort de la case, la suite reste
        const suite = plein.slice(r.texte.length).trimStart(), ote = d.base.length - suite.length;
        d.base = suite; if (!suite) d.part = d.part.trimStart();
        mien = r.id; essai = null; ecran = ''; debut = 0; echec = alerte = false; message = ''; finRecu = Date.now() + 16000;
        setTimeout(dessiner, 16100); garder(); ecrire(-ote);
      }
      suivre(); dessiner();
    }
    /* Un repère posé là où il en est de sa phrase : ce qui est déjà dit reste devant, la suite vient derrière */
    contexte = t => {
      t = String(t || '').trim().replace(/\s+/g, ' ');
      if (!t) return;
      finirAccent();
      const repere = '[' + t + ']';
      if (arret) { arret.then(() => contexte(t)); return; } // en pause à l'instant : ses derniers mots d'abord
      if (!entier(d).trimEnd().endsWith(repere)) {
        if (session && !session.cible) couper();
        sceller(d);
        d.base = d.base.trimEnd() + (d.base.trim() ? '\n' : '') + repere + ' ';
        touche = true; tape = false; change();
        champ.setSelectionRange(champ.value.length, champ.value.length); taille();
      }
      if (!ouvert) ouvrir(); else dessiner();
    };
    addEventListener('click', e => {
      const b = e.target.closest?.('[data-retour-contexte]');
      if (!b) return;
      contexte(b.dataset.retourContexte);
      clearTimeout(b.tRepere); b.dataset.retourMis = ''; b.tRepere = setTimeout(() => { delete b.dataset.retourMis; }, 1600);
    });
    /* Le texte part figé ; le micro reste allumé et tout ce qui vient après l'appui commence un nouveau retour */
    async function partir() {
      if (lot) return;
      if (ordre.garde !== null) ordre.garde = null; // l'ordre qu'il vient de dire n'est pas dans son retour
      finirAccent();
      if (!texte().trim()) return;
      clearTimeout(tEnvoye);
      const l = lot = { d, ecran, debut, essai };
      if (session) {
        if (arret) session.cible = d;     // déjà en pause : les derniers mots qui arrivent encore sont à ce retour
        else couper();  // la phrase continue : seule la suite ira au nouveau
      }
      d = vide(); ecran = ''; debut = 0; essai = null;
      message = ''; echec = alerte = touche = tape = false;
      envoi = 'envoi';
      change(); dessiner();
      if (arret) await arret;
      const t = entier(l.d).trim().replace(/[ \t]{2,}/g, ' ');
      // réessayer le même texte garde le même id (pas de doublon) ; un autre texte a toujours un id neuf (rien d'écrasé)
      if (l.essai?.texte !== t) l.essai = { id: neuf(), texte: t };
      garder();
      const retour = { id: l.essai.id, texte: t, at: Date.now(), maquette, projet, ecran: l.ecran, de: 'micro' };
      let ok = false, tard = false;
      prevenir(retour); // tout de suite : Claude n'accepte ce message que juste après son appui
      const bon = v => v === true || !envoyer && v;
      try {
        const p = Promise.resolve((envoyer || versBase)(retour));
        ok = await auPlus(p, 30000, 'attente');
        if (ok === 'attente') { ok = false; tard = true; p.then(v => bon(v) && arriveTard(retour, v === true), () => {}); } else ok = bon(ok);
      } catch { /* gardé */ }
      // pas relu dans la base, et pas de place pour en garder une copie : il reste dans la case
      const fiche = { id: retour.id, texte: t, at: retour.at, ecran: l.ecran, sur: ok === true };
      if (ok) {
        const suite = texte();
        try { localStorage.removeItem(MIENNE); } catch { /* idem */ } // le brouillon laisse sa place à la copie
        const n = noterEnvoi(fiche);
        if (ok !== true && envois.findIndex(e => e.id === fiche.id) >= n) { ok = false; envois = envois.filter(e => e.id !== fiche.id); }
        if (suite !== null) garder();
      }
      if (!ok) { // ses mots reviennent dans la case, devant ce qu'il a ajouté depuis
        finirAccent();
        lot = null; envoi = '';
        const decale = remettre(entier(l.d), l.ecran, l.debut, l.essai);
        garder(); ecrire(decale);
        echec = true; alerte = !ouvert; message = tard ? TROP_LENT : bande ? 'Pas envoyé' : PAS_ENVOYE;
        return dessiner();
      }
      mien = retour.id;
      lot = null; garder(); suivre();
      envoi = 'envoye'; finRecu = Date.now() + (dits.get(retour.id) === false ? 60000 : 16000); dessiner();
      clearTimeout(tRecu); tRecu = setTimeout(dessiner, finRecu - Date.now() + 100);
      tEnvoye = setTimeout(() => {
        envoi = '';
        // on ne ferme que s'il a vraiment fini : rien dit, rien tapé, micro en pause ou absent
        if (ouvert && !touche && !texte().trim() && etat !== 'grand' && (!voulu || veille || etat === 'sans')) fermer(); else dessiner();
      }, 1600);
    }

    /* « Reçu » parle de l'envoi d'avant : jamais au-dessus d'un texte qui n'est pas parti */
    function arriver() {
      const der = dernier(), arrive = $('.arrive'), dit = der ? phrase(der) : '', tard = Date.now() > finRecu;
      arrive.hidden = liste || !der || !!envoi || echec || !!essai || tard && (!ouvert || !!texte().trim());
      const vol = !!der && dits.has(der.id) && dits.get(der.id) === undefined, pas = !!der?.sur && !der.lu && (der.dit === false || der.dit === 'vol' && (!vol || $('.redire').disabled)), redire = !!com && !refus;
      arrive.classList.toggle('non', !der?.sur || pas);
      $('.redire').hidden = !pas || !redire && !$('.redire').disabled;  $('.versQG').hidden = !pas || !$('.redire').hidden; $('.voir').hidden = pas && !ouvert;
      if (arrive.querySelector('span').textContent !== dit) arrive.querySelector('span').textContent = dit;
    }

    /* ---------- Dessin ---------- */
    const montrer = e => { if (e === 'ecoute' && etat !== e) astuce(); etat = e; dessiner(); };
    /* téléphone : les trois premières fois, il apprend ce qu'il peut dire */
    let finAstuce = 0;
    function astuce() {
      if (!TEL || finAstuce) return;
      finAstuce = 1;
      try { const n = +localStorage.getItem(PETIT + '-astuce') || 0; if (n > 2) return; localStorage.setItem(PETIT + '-astuce', n + 1); } catch { /* idem */ }
      finAstuce = Date.now() + 6000; setTimeout(dessiner, 6100);
    }
    const BULLE = {
      veille: ['En pause · dis « reprends »', 'Le micro écoute encore, juste pour ça. « Stop micro » le coupe.'],
      touche: ['En pause', 'Touche ▶ pour reprendre.'], coupe: ['Micro coupé', 'Touche ▶ pour parler.'],
      astuce: ['Dis « pause micro »', 'ou « stop micro »'],
    };
    function dessiner() {
      rond.hidden = ouvert;
      const der = dernier(), garde = !!lot || !!texte().trim(), frais = !!der && Date.now() - der.at < 864e5;
      rond.classList.toggle('garde', garde);
      rond.classList.toggle('recu', !garde && frais && der.sur && (der.lu || der.dit !== false && (der.dit !== 'vol' || dits.has(der.id))));
      arriver();
      $('.envois').hidden = !liste;
      if (liste) dessinerListe();
      const plein = $('.plein'), sens = enGrand() ? 'petit' : 'plein';
      if (plein.dataset.s !== sens) { plein.dataset.s = sens; plein.innerHTML = svg(sens); plein.title = enGrand() ? 'Quitter le grand écran' : 'Grand écran'; plein.setAttribute('aria-label', plein.title); }
      const mini = reduit();
      bMini.hidden = !mini;
      if (mini) {
        const [m1, , m3] = bMini.children, joue = etat === 'pause' || etat === 'veille' || etat === 'geste' || etat === 'grand';
        m1.hidden = grandNon;
        if (m1.dataset.s !== sens) { m1.dataset.s = sens; m1.innerHTML = svg(sens); m1.title = plein.title; m1.setAttribute('aria-label', plein.title); }
        const nom = joue ? 'Reprendre' : 'Pause';
        if (m3.title !== nom) { m3.innerHTML = svg(joue ? 'play' : 'pause'); m3.title = nom; m3.setAttribute('aria-label', nom); tBascule = Date.now(); }
        m3.disabled = etat === 'fin';
        bMini.dataset.e = etat; bMini.classList.toggle('garde', garde);
        bMini.children[1].title = ETATS[etat === 'pause' && parVoix || etat] + '. Voir et envoyer mon retour';
        rangerMini();
        const b = $('.bulle'), v = etat === 'veille' ? 'veille' : etat === 'pause' ? parVoix : etat === 'ecoute' && Date.now() < finAstuce ? 'astuce' : '';
        b.hidden = !v;
        if (v && b.dataset.v !== v) { b.dataset.v = v; b.replaceChildren(...BULLE[v].map((t, i) => Object.assign(document.createElement(i ? 'span' : 'b'), { textContent: t }))); }
      } else posMini = null;
      plein.hidden = grandNon || mini || !ouvert && !!envoi;
      $('.reduire').hidden = !ouvert || mini || sansMicro || etat === 'sans';
      barre.hidden = !ouvert || mini;
      etiquette.hidden = (!ouvert || mini) && !envoi; // fermé pendant l'envoi : il voit la suite
      mot.hidden = !message || !ouvert && !alerte;
      if (mot.firstChild.textContent !== message) mot.firstChild.textContent = message;
      $('.reessayer').hidden = !echec;
      const voix = etat === 'pause' && parVoix || etat, vue = envoi === 'envoye' && der?.sur ? 'recu' : envoi || voix;
      $('.encore').hidden = !ouvert || mini || etat !== 'veille';
      barre.dataset.e = etat; etiquette.dataset.e = vue;
      const l = etiquette.querySelector('span');
      if (l.textContent !== ETATS[vue]) l.textContent = ETATS[vue];
      const joue = etat === 'pause' || etat === 'veille' || etat === 'geste' || etat === 'grand';
      bascule.hidden = !ouvert || etat === 'sans'; // reste là pendant l'envoi : le micro aussi
      bascule.disabled = etat === 'fin';
      const nom = etat === 'grand' ? 'Parler' : joue ? 'Reprendre' : 'Pause';
      bascule.title = etat === 'grand' ? 'Quitte le grand écran, puis écoute' : '';
      if (etat === 'ecoute') bascule.title = 'Ou dis « pause micro » ou « stop micro »';
      if (bascule.textContent !== nom) { bascule.innerHTML = svg(joue ? 'play' : 'pause') + nom; if (!mini) tBascule = Date.now(); }
      champ.placeholder = bande ? etat === 'ecoute' ? 'Je t’écoute' : 'Ton retour' : etat === 'ecoute' ? 'Parle, ou « pause micro »' : 'Ton retour';
      taille(); hauteur();
    }
    function theme() {
      const t = document.documentElement?.dataset.theme;
      tout.dataset.theme = t === 'dark' || t === 'light' ? t : matchMedia('(prefers-color-scheme:dark)').matches ? 'dark' : 'light';
    }

    /* ---------- Sa hauteur : il glisse le rond le long du bord droit ---------- */
    const PLACE = 'retour-micro-place:' + maquette;
    let place = null, prise = null, aGlisse = false;
    try { const v = localStorage.getItem(PLACE); if (v !== null && Number.isFinite(+v)) place = +v; } catch { /* idem */ }
    const entre = (v, a, b) => Math.max(a, Math.min(v, Math.max(a, b)));
    /* distance au bas de l'écran, sans jamais sortir par le haut. Clavier du téléphone ouvert : juste au-dessus de lui */
    function hauteur() {
      const vv = window.visualViewport, k = vv && vv.scale < 1.05 ? innerHeight - vv.height - vv.offsetTop : 0, clavier = k > 60;
      const v = clavier ? 10 : entre(place ?? (Number(bas) || 0), 10, innerHeight - tout.offsetHeight - 10);
      tout.style.setProperty('--bas', v + 'px');
      tout.style.marginBottom = clavier ? k + 'px' : '';
    }
    function deplacer(v) {
      place = Math.round(entre(v, 10, innerHeight - 54));
      try { localStorage.setItem(PLACE, place); } catch { /* idem */ }
      hauteur();
    }
    const auBas = () => innerHeight - rond.getBoundingClientRect().bottom;
    rond.addEventListener('pointerdown', e => {
      aGlisse = false;
      if (!e.isPrimary || e.button) return;
      prise = { x: e.clientX, y: e.clientY, bas: auBas() };
      try { rond.setPointerCapture(e.pointerId); } catch { /* idem */ } // un geste rapide sort du rond : on le suit quand même
    });
    rond.addEventListener('pointermove', e => {
      if (!prise || !e.isPrimary) return;
      const dy = prise.y - e.clientY;
      if (!aGlisse && Math.hypot(dy, e.clientX - prise.x) <= 12) return; // un doigt tremble : c'est encore un appui
      aGlisse = true; rond.classList.add('glisse');
      deplacer(prise.bas + dy);
    });
    // sans cela, le navigateur croit à un défilement et avale l'appui qui suit de près
    rond.addEventListener('touchmove', e => { if (aGlisse) e.preventDefault(); }, { passive: false });
    // certains téléphones ne font pas de clic si le doigt a bougé de quelques pixels : on ouvre quand même
    rond.addEventListener('pointerup', e => { if (prise && !aGlisse && e.pointerType === 'touch') { clearTimeout(tRond); tRond = setTimeout(() => { if (!ouvert) ouvrir(); }, 120); } });
    const lacher = () => { prise = null; rond.classList.remove('glisse'); };
    for (const t of ['pointerup', 'pointercancel', 'lostpointercapture']) rond.addEventListener(t, lacher);
    rond.addEventListener('keydown', e => {
      const sens = { ArrowUp: 24, ArrowDown: -24 }[e.key];
      if (sens) { e.preventDefault(); deplacer(auBas() + sens); }
    });

    /* téléphone, double appui : le rond n'est plus là, le deuxième ne doit pas toucher la maquette */
    let ouRond = null;
    if (TEL) for (const t of ['click', 'mousedown']) addEventListener(t, e => {
      if (e.isTrusted && ouRond && ouvert && e.target !== hote && performance.now() - tOuvert < 500 && Math.hypot(e.clientX - ouRond.x, e.clientY - ouRond.y) < 30) { e.preventDefault(); e.stopImmediatePropagation(); }
    }, true);
    rond.onclick = e => { if (aGlisse && e.detail) { aGlisse = false; return; } ouvrir(); }; // fin de glissé : pas un appui
    /* double appui sur le rond : la barre vient d'arriver sous le doigt, ses boutons attendent 600 ms */
    racine.addEventListener('pointerdown', () => { tAppui = performance.now(); }, true);
    racine.addEventListener('click', e => {
      const b = e.target.closest('button');
      if (b && b !== rond && !b.matches('.plein,.m1') && (e.detail ? tAppui : performance.now()) - tOuvert < 600) { e.stopPropagation(); e.preventDefault(); }
    }, true);
    $('.fermer').onclick = fermer;
    $('.voir').onclick = $('.range').onclick = voir;
    $('.redire').onclick = async () => {
      const d = dernier(), b = $('.redire'); if (!d || b.disabled) return;
      b.disabled = true; // il reste à sa place pendant l'envoi : un deuxième appui n'ouvre pas le QG
      const p = prevenir(d); noterEnvoi(d); dessiner(); await p; b.disabled = false; dessiner();
      $('.versQG').style.pointerEvents = 'none'; setTimeout(() => { $('.versQG').style.pointerEvents = ''; }, 600);
      if (!racine.activeElement) $(b.hidden ? $('.versQG').hidden ? '.voir' : '.versQG' : '.redire').focus({ preventScroll: true });
    };
    $('.plein').onclick = bMini.children[0].onclick = grand;
    bMini.children[1].onclick = () => { if (glisseMini) return; petit = false; if (!TEL) try { localStorage.setItem(PETIT, '0'); } catch { /* idem */ } tOuvert = performance.now(); dessiner(); ecrire(); if (!TEL) champ.focus({ preventScroll: true }); };
    $('.reduire').onclick = () => { petit = true; try { localStorage.setItem(PETIT, '1'); } catch { /* idem */ } champ.blur(); dessiner(); };
    /* il peut le glisser plus bas ou plus haut */
    let priseMini = null, glisseMini = false;
    bMini.addEventListener('pointerdown', e => { glisseMini = false; if (e.isPrimary && !e.button) priseMini = { y: e.clientY, haut: posMini?.y ?? 4 }; });
    addEventListener('pointermove', e => {
      if (!priseMini || !e.isPrimary || !glisseMini && Math.abs(e.clientY - priseMini.y) < 12) return;
      glisseMini = true; hautMini = Math.round(entre(priseMini.haut + e.clientY - priseMini.y, 2, innerHeight - 34)); rangerMini();
    }, true);
    for (const t of ['pointerup', 'pointercancel']) addEventListener(t, () => { if (priseMini && glisseMini) try { localStorage.setItem(PETIT + '-place', hautMini); } catch { /* idem */ } priseMini = null; setTimeout(() => { glisseMini = false; }, 0); }, true);
    bEnvoyer.onclick = $('.reessayer').onclick = partir;
    bascule.onclick = bMini.children[2].onclick = () => {
      if (glisseMini) return;
      if (Date.now() - tBascule < 450) return; // double appui : ne pas annuler ce qu'il vient de faire
      if (etat === 'veille') finVeille(); else if (etat === 'grand') { if (enGrand()) grand(true); else { reprendre(true); } } else if (etat === 'pause' || etat === 'geste') reprendre(); else arreter();
    };
    /* nos boutons ne prennent pas le curseur à la maquette (ni à la case) */
    racine.addEventListener('mousedown', e => { if (e.target.closest('button')) e.preventDefault(); });
    racine.addEventListener('keydown', e => { if (e.key !== 'Escape' || e.isComposing || !ouvert && !liste) return;
      e.preventDefault();
      if (liste) voir(); else fermer(); });
    /* ce qu'il fait ici ne déclenche rien dans la maquette (raccourcis, « clic dehors = fermer ») */
    for (const t of ['click', 'mousedown', 'mouseup', 'pointerdown', 'pointerup', 'touchstart', 'touchend', 'keydown', 'keyup', 'keypress', 'input', 'focusin', 'focusout'])
      hote.addEventListener(t, e => e.stopPropagation(), { passive: true });

    /* ---------- Rester là, et devant ---------- */
    let rates = 0, obstacle = null;
    function placer(monter) {
      const but = [...document.querySelectorAll('dialog[open]')].filter(d => d.matches(':modal')).pop() || document.documentElement;
      if (!but) return;
      const bouge = hote.parentNode !== but;
      if (!bouge && !monter && (!hote.popover || hote.matches(':popover-open'))) return;
      // changer de place enlève le curseur de la case : on le remet
      const f = racine.activeElement || aCurseur;
      if (bouge) but.append(hote); // fenêtre modale : tout ce qui est dehors est bloqué, donc on va dedans
      if (hote.popover) {
        if (hote.matches(':popover-open')) hote.hidePopover();
        hote.showPopover();
      } else if (monter) but.append(hote);
      if (f && !(TEL && f === champ && !clavier()) && [null, document.body, hote].includes(document.activeElement)) f.focus({ preventScroll: true });
      taille();
    }
    /* ---------- La croix : retour aux Décisions du QG ----------
       Un vrai lien : c'est la seule sortie permise à une page. Elle ne déplace rien : posée au-dessus, dans un coin vide.
       Dans le QG lui-même, sa barre a déjà « QG » : pas de croix. */
    const croix = $('.croix.enHaut'), croixBas = $('.croix.bas'), PRIS = 'a,button,input,textarea,select,summary,label,img,svg,video,canvas,iframe,[role=button],[role=tab],[role=link],[onclick]';
    let coin = null, dansQG = !qg, defile = 0, tCroix = 0;
    if (qg) Promise.resolve(window.claude?.use?.('embed')).then(e => { if (e?.input?.()) { dansQG = true; ranger(); } }, () => {});
    function libre(x, y) { // 32 px, et un peu d'air
      for (const px of [x - 3, x + 16, x + 35]) for (const py of [y - 3, y + 16, y + 35]) {
        const e = document.elementsFromPoint(Math.min(Math.max(px, 0), innerWidth - 1), Math.max(py, 0)).find(e => e !== hote);
        if (!e || e === document.documentElement) continue;
        if (e.closest(PRIS)) return false;
        for (const n of e.childNodes) if (n.nodeType === 3 && n.data.trim()) {
          const r = document.createRange(); r.selectNodeContents(n);
          for (const q of r.getClientRects()) if (q.right > x - 4 && q.left < x + 36 && q.bottom > y - 2 && q.top < y + 34) return false;
        }
      }
      return true;
    }
    function ranger(neuve) {
      const fentes = [...document.querySelectorAll('[data-retour-qg]')]; // la maquette lui a gardé une place dans sa barre
      if (dansQG) { croix.hidden = croixBas.hidden = true; for (const f of fentes) if (f.firstChild) f.replaceChildren(); return; }
      for (const fente of fentes) if (!fente.querySelector('a')) {
          const a = document.createElement('a');
          Object.assign(a, { href: QG, target: '_blank', rel: 'noopener', title: EN() ? 'Back to the QG' : 'Retour au QG', innerHTML: svg('x') });
          a.setAttribute('aria-label', a.title);
          a.style.cssText = 'display:grid;place-items:center;width:44px;height:44px;border-radius:50%;color:inherit;text-decoration:none';
          a.firstChild.style.cssText = 'width:18px;height:18px;fill:none;stroke:currentColor;stroke-width:2;stroke-linecap:round';
          fente.replaceChildren(a);
      }
      if (fentes.some(f => f.getClientRects().length)) { croix.hidden = croixBas.hidden = true; return; } // une place cachée ne compte pas
      const d = innerWidth - 40;
      if (neuve) coin = null;
      if (coin && !libre(coin.x, coin.y)) { if (!defile) coin = null; else return enBas(true); }
      if (!coin && !defile) { // un coin, ou juste dessous contre un bord. Jamais au milieu : elle aurait l'air de fermer autre chose
        const essais = [[d, 8], [8, 8]];
        for (const x of [d, 8]) for (let y = 20; y < 120; y += 12) essais.push([x, y]);
        const e = essais.find(e => libre(...e));
        if (e) coin = { x: e[0], y: e[1] };
      }
      if (!coin) return enBas(true);
      enBas(false);
      croix.dataset.theme = fond(coin.x + 16, coin.y + 16);
      croix.style.cssText = `top:max(${coin.y}px,env(safe-area-inset-top));left:${coin.x}px`;
      croix.hidden = false;
    }
    /* rien de vide en haut, ou un texte qui passe dessous : elle descend à côté de « Grand écran », où rien n'est caché */
    function enBas(oui) { croixBas.hidden = !oui; if (oui) croix.hidden = true; }
    /* la petite barre du micro : tout en haut à droite, sinon juste dessous. Jamais sur un bouton si une place existe */
    function rangerMini(neuve) {
      if (bMini.hidden) return;
      const L = grandNon ? 68 : 100, D = innerWidth - L - 4;
      const surCroix = (x, y) => !croix.hidden && coin && coin.x + 36 > x && coin.x - 4 < x + L && y < coin.y + 38 && y + 34 > coin.y;
      const bon = (x, y) => !surCroix(x, y) && [0, 34, L - 32].every(k => libre(x + k, y - 1));
      if (hautMini !== null) posMini = { x: D, y: entre(hautMini, 2, innerHeight - 34) };
      else if (neuve || !posMini || !defile && !bon(posMini.x, posMini.y)) {
        let p = null; // contre le bord droit, ou juste à gauche de la croix
        for (let y = 4; y < Math.max(150, innerHeight * .5) && !p; y += 6) p = [D, D - 40].map(x => ({ x, y })).find(p => bon(p.x, p.y));
        posMini = p || posMini || { x: D, y: surCroix(D, 4) ? coin.y + 42 : 4 };
      }
      const { x } = posMini;
      bMini.style.cssText = `left:min(${x}px,100vw - ${L + 4}px - env(safe-area-inset-right));top:max(${posMini.y}px,env(safe-area-inset-top))`;
      bMini.dataset.theme = fond(x + 40, posMini.y + 15);
    }
    function fond(x, y) { // clair ou sombre, d'après ce qu'il y a vraiment dessous
      for (let e = document.elementsFromPoint(x, y).find(e => e !== hote); e; e = e.parentElement) {
        const c = getComputedStyle(e).backgroundColor.match(/^rgba?\(([\d.]+), ([\d.]+), ([\d.]+)(?:, ([\d.]+))?/);
        if (c && +(c[4] ?? 1) > .5) return c[1] * .3 + c[2] * .59 + c[3] * .11 < 128 ? 'dark' : 'light';
      }
      return tout.dataset.theme;
    }
    addEventListener('scroll', e => {
      const c = e.target === document ? document.scrollingElement : e.target;
      if (!c || c.clientHeight < innerHeight * .5) return; // une petite liste qui défile ne compte pas
      defile = c.scrollTop > 4 ? 1 : 0; clearTimeout(tCroix); tCroix = setTimeout(ranger, 60);
    }, true);
    addEventListener('mousedown', e => {
      if (racine.activeElement !== champ || !TEL || e.composedPath()[0]?.closest?.('input,textarea,select,iframe,[contenteditable]')) return;
      if (e.target === hote) return;
      if (!clavier() || etat === 'ecoute' || etat === 'charge') { champ.blur(); return; } // Claude écoute, ou clavier déjà fermé : il ne doit pas revenir
      { e.preventDefault(); garde = Date.now(); } // le clic a lieu quand même, seul le curseur ne bouge pas
    }, true);
    let garde = 0;
    addEventListener('focusin', e => {
      if (Date.now() - garde > 1200 || e.target === hote || barre.hidden || e.target.matches?.('input,textarea,select,iframe,[contenteditable]') || e.target.closest?.('dialog,[role=dialog]')) return;
      champ.focus({ preventScroll: true });
    }, true);
    let aCurseur = null;
    racine.addEventListener('focusin', e => { aCurseur = e.target; });
    racine.addEventListener('focusout', () => queueMicrotask(() => { if (hote.isConnected) aCurseur = null; }));
    /* quelque chose est passé devant nous ? on remonte (3 essais, puis on attend que ça change) */
    function veiller() {
      placer();
      if (document.hidden) return;
      ranger(); rangerMini();
      const r = (reduit() ? bMini : ouvert ? barre : rond).getBoundingClientRect();
      const x = r.left + r.width / 2, y = r.top + r.height / 2;
      if (!r.width || x < 0 || y < 0 || x > innerWidth || y > innerHeight) return;
      const devant = document.elementFromPoint(x, y);
      if (devant === hote || devant !== obstacle) rates = 0;
      obstacle = devant;
      if (devant === hote) return;
      if (rates++ < 3) placer(true);
    }
    new MutationObserver(() => { placer(); theme(); if (!dansQG && document.querySelector('[data-retour-qg]:empty')) ranger(); })
      .observe(document, { childList: true, subtree: true, attributes: true, attributeFilter: ['open', 'data-theme'] });
    setInterval(veiller, 500);
    matchMedia('(prefers-color-scheme:dark)').addEventListener('change', theme);
    /* clavier du téléphone : la barre monte juste au-dessus */
    const vv = window.visualViewport;
    if (vv) { vv.addEventListener('resize', hauteur); vv.addEventListener('scroll', hauteur); }
    addEventListener('resize', () => { clavier(); ranger(true); rangerMini(true); taille(); hauteur(); if (etat === 'grand' && !toutLEcran()) { voulu = false; montrer('pause'); } });

    theme(); placer(); ranger(); dessiner(); reprendreBrouillons().then(() => setTimeout(relireDoublure, 300)); suivre();
  }

  window.RetourMicro = { init, contexte: t => contexte(t) };
})();

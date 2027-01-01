/* Toucher un élément du paysage : un verset qui le nomme (texte, traduction publiée et récitation, jamais écrits par nous),
   « Mes versets » pour revoir et réciter, les sons de la nature, le mode écoute et l'heure réelle. */
window.Apprendre = (() => {
  'use strict';
  const V = window.VERSETS, CLE = 'durus-versets';
  let vus = []; try { vus = JSON.parse(localStorage.getItem(CLE)) || []; } catch { /* sans mémoire */ }
  const noter = k => { if (!vus.includes(k)) { vus.push(k); try { localStorage.setItem(CLE, JSON.stringify(vus)); } catch { /* sans mémoire */ } } compter(); };
  const el = (h) => { const d = document.createElement('div'); d.innerHTML = h.trim(); return d.firstChild; };
  const nu = s => s.replace(/[\u0640\u064B-\u065F\u0670\u06D6-\u06ED\u08D3-\u08FF]/g, '').replace(/[ٱأإآ]/g, 'ا');
  const arabe = v => v.ar.split(' ').map(m => nu(m).includes(v.mot) ? `<b>${m}</b>` : m).join(' ');

  const fiche = el('<div class="fiche" hidden><button class="x" aria-label="Fermer">✕</button><p class="ar" lang="ar" dir="rtl"></p><p class="fr"></p><p class="ref"></p><div><button class="ecouter">▶ Écouter</button><button class="cacher">Cacher pour réciter</button></div></div>');
  const liste = el('<div class="fiche liste" hidden><button class="x" aria-label="Fermer">✕</button><h3>Mes versets</h3><div class="l"></div><p class="ref"></p></div>');
  document.body.append(fiche, liste);
  const voix = new Audio(); let courant = null;
  const doux = q => { for (const k in sons) if (sons[k].gain) sons[k].gain.gain.setTargetAtTime(sons[k].voulu * q, audio.currentTime, .4); };
  voix.onended = voix.onpause = () => { attenue = 1; if (audio) doux(1); fiche.querySelector('.ecouter').textContent = '▶ Écouter'; };
  function ecouter() { voix.currentTime = 0; attenue = .2; if (audio) doux(.2); voix.play().then(() => { fiche.querySelector('.ecouter').textContent = '↻ Réécouter'; }).catch(() => { /* pas de son sans geste */ }); }
  function montrer(k) {
    const v = V[k]; courant = k; noter(k);
    fiche.querySelector('.ar').innerHTML = arabe(v); fiche.querySelector('.fr').textContent = v.fr;
    fiche.querySelector('.ref').textContent = `Coran, sourate ${v.nom} (${v.s}), verset ${v.a} · traduction Rachid Maach (QuranEnc) · récitation Al-Husary`;
    fiche.classList.remove('cache'); fiche.querySelector('.cacher').textContent = 'Cacher pour réciter';
    fiche.hidden = false; liste.hidden = true; document.body.classList.add('lit');
    voix.src = `${k}.mp3`; ecouter();
  }
  function fermer() { fiche.hidden = liste.hidden = true; voix.pause(); document.body.classList.remove('lit'); }
  for (const b of document.querySelectorAll('.fiche .x')) b.onclick = fermer;
  fiche.querySelector('.ecouter').onclick = ecouter;
  fiche.querySelector('.cacher').onclick = e => { const c = fiche.classList.toggle('cache'); e.target.textContent = c ? 'Montrer le verset' : 'Cacher pour réciter'; };
  function ouvrirListe() {
    const l = liste.querySelector('.l'); l.textContent = '';
    for (const k of vus) if (V[k]) { const b = el('<button class="item"><span lang="ar" dir="rtl"></span><small></small></button>'); b.firstChild.innerHTML = arabe(V[k]); b.lastChild.textContent = `${V[k].nom} ${V[k].s}:${V[k].a}`; b.onclick = () => montrer(k); l.appendChild(b); }
    liste.querySelector('p.ref').textContent = vus.length ? 'Touche un verset pour l’écouter et le réciter.' : 'Touche le ciel, l’eau, la montagne, un arbre…';
    fiche.hidden = true; liste.hidden = false; document.body.classList.add('lit');
  }
  function compter() { for (const b of document.querySelectorAll('.carnet')) b.textContent = vus.length ? `Mes versets · ${vus.length}` : 'Mes versets'; }

  /* sons : de vrais enregistrements, fondus d'un lieu à l'autre */
  let audio = null, actif = false, lieu = 'vent', pluie = false, fort = false, attenue = 1; const sons = {};
  async function charger(nom) {
    if (sons[nom]) return; sons[nom] = { voulu: 0 };
    const b = await audio.decodeAudioData(await (await fetch(`son-${nom}.mp3`)).arrayBuffer()), src = audio.createBufferSource(), gain = audio.createGain();
    src.buffer = b; src.loop = true; gain.gain.value = 0; src.connect(gain); gain.connect(audio.destination); src.start(); sons[nom].gain = gain; doser();
  }
  function doser() {
    if (!audio) return;
    const voulus = { [lieu]: actif ? (fort ? .9 : .5) : 0 }; if (pluie && actif) voulus.pluie = .7;
    for (const n in voulus) charger(n).catch(() => { delete sons[n]; });
    for (const n in sons) { sons[n].voulu = voulus[n] || 0; if (sons[n].gain) sons[n].gain.gain.setTargetAtTime(sons[n].voulu * attenue, audio.currentTime, .9); }
  }
  const son = (l, p, f) => { if (l === lieu && p === pluie && f === fort) return; lieu = l; pluie = p; fort = f; doser(); };
  function basculerSon() {
    actif = !actif;
    const A = window.AudioContext || window.webkitAudioContext; if (!audio && A) audio = new A();
    if (audio) audio.resume(); doser();
    for (const b of document.querySelectorAll('.son')) { b.setAttribute('aria-pressed', actif); b.textContent = actif ? 'Son ✓' : 'Son'; }
  }

  /* mode écoute : plus rien que le paysage ; un doigt fait revenir les boutons */
  const micro = cache => { for (const e of document.querySelectorAll('retour-micro')) cache ? e.style.setProperty('display', 'none', 'important') : e.style.removeProperty('display'); };
  function calme() { fermer(); document.body.classList.add('calme'); micro(true); if (!actif) basculerSon(); }
  addEventListener('click', e => { if (document.body.classList.contains('calme') && !e.target.closest('.ecoute')) { document.body.classList.remove('calme'); micro(false); e.stopPropagation(); e.preventDefault(); } }, true);

  return { montrer, ouvrirListe, compter, son, basculerSon, calme, fermer };
})();

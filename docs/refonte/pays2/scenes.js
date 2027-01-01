/* Version 2 : d'abord la palmeraie animée, puis une scène par style, avec l'original à un toucher. */
const STYLES = [
  { f: 'chefchaouen', nom: 'Style A : lisse', lieu: 'La ruelle bleue', traits: 'Couleurs lisses, sans traits, grain léger. S’animerait bien.' },
  { f: 'chefchaouen', img: 'chatgpt', nom: 'Image ChatGPT : net à contours', lieu: 'La ruelle bleue', traits: 'Traits fins autour des formes, couleurs pleines. S’animerait très bien.' },
  { f: 'oasis', nom: 'Style B : affiche ancienne', lieu: 'La palmeraie', traits: 'Peu de couleurs, chaudes, papier ancien. S’animerait bien.' },
  { f: 'sidibou', nom: 'Style C : film d’animation', lieu: 'Vers la mer', traits: 'Très détaillé, lumière et gros nuages. Le plus dur à animer.' },
  { f: 'riad', nom: 'Style D : nuit', lieu: 'La cour au bassin', traits: 'Net, ciel violet, lune et lanterne. S’animerait bien.' },
];
const main = document.querySelector('main');
function section(html) { const s = document.createElement('section'); s.innerHTML = html; main.appendChild(s); return s; }
section(`<div class="flou" style="background-image:url(oasis.webp)"></div><div class="plan"><img src="oasis.webp" alt="La palmeraie animée"><canvas class="gl"></canvas><canvas class="pluie"></canvas></div><div class="pied"><button id="pluie" aria-pressed="false">Pluie</button><h2>Peinture animée<small>Nuages, vent, eau, pluie au choix</small></h2></div>`).id = 'vivant';
for (const p of STYLES) {
  const s = section(`<div class="flou" style="background-image:url(${p.img || p.f + '-b'}.webp)"></div><div class="plan"><img src="${p.img || p.f + '-b'}.webp" alt="${p.lieu}, ${p.nom}"><img class="orig" src="${p.f}.webp" alt="${p.lieu}, peinture"></div><div class="pied"><button aria-pressed="false">Voir la peinture</button><h2>${p.nom}<small>${p.lieu}. ${p.traits}</small></h2></div>`);
  const b = s.querySelector('button');
  b.onclick = () => { const on = s.classList.toggle('avant'); b.setAttribute('aria-pressed', on); b.textContent = on ? 'Revenir au nouveau style' : 'Voir la peinture'; };
}
function cadrer() {
  for (const s of main.children) {
    const W = s.clientWidth, H = s.clientHeight, r = 512 / 912, large = W / H > .8;
    const k = large ? Math.min(W / r, H) : Math.max(W / r, H), l = k * r;
    Object.assign(s.querySelector('.plan').style, { width: l + 'px', height: k + 'px', left: (W - l) / 2 + 'px', top: (H - k) / 2 + 'px' });
    s.querySelector('.flou').style.display = large ? 'block' : 'none';
  }
}
addEventListener('resize', cadrer); cadrer();

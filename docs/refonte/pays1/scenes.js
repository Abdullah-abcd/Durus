/* Chaque plan : l'image, puis la vie par-dessus (pétales, reflets sur l'eau, lumière qui respire).
   eau : contour de l'eau, en points de l'image d'origine (512 x 912). */
const PLANS = [
  { f: 'chefchaouen', nom: 'La ruelle bleue', lieu: 'Chefchaouen, Maroc', petales: '#ff6f98' },
  { f: 'oasis', nom: 'La palmeraie', lieu: 'Forteresse de terre, style du sud marocain', petales: null, eau: [[222,608],[296,608],[402,912],[96,912]] },
  { f: 'sidibou', nom: 'Vers la mer', lieu: 'Sidi Bou Saïd, Tunisie', petales: '#f25e8a', eau: [[212,486],[322,486],[318,590],[308,660],[212,660]] },
  { f: 'riad', nom: 'La cour au bassin', lieu: 'Un riad, Maroc', petales: null, eau: [[197,684],[316,684],[370,776],[142,776]] },
];
const calme = matchMedia('(prefers-reduced-motion: reduce)').matches;
const main = document.querySelector('main');
const vus = PLANS.map(p => {
  const s = document.createElement('section');
  s.innerHTML = `<div class="flou" style="background-image:url(${p.f}.webp)"></div><div class="plan"><img src="${p.f}.webp" alt="${p.nom}, ${p.lieu}"><canvas></canvas></div><h2>${p.nom}<small>${p.lieu}</small></h2>`;
  main.appendChild(s);
  const img = s.querySelector('img'), cv = s.querySelector('canvas'), plan = s.querySelector('.plan');
  const v = { p, s, cv, plan, img, actif: false, petales: [], reflets: [] };
  for (let i = 0; i < 14; i++) v.petales.push({ x: Math.random(), y: Math.random(), v: .018 + Math.random() * .02, a: Math.random() * 6.3, r: .006 + Math.random() * .006 });
  for (let i = 0; i < 90; i++) v.reflets.push({ x: Math.random(), y: Math.random(), l: .02 + Math.random() * .09, a: Math.random() * 6.3, v: .4 + Math.random() * .8, z: Math.random() });
  return v;
});
/* vertical : l'image remplit l'écran ; large : l'image entière au centre, prolongée par elle-même floutée */
function cadrer() {
  for (const v of vus) {
    const W = v.s.clientWidth, H = v.s.clientHeight, r = 512 / 912, large = W / H > .8;
    const k = large ? Math.min(W / r, H) : Math.max(W / r, H), l = k * r;
    Object.assign(v.plan.style, { width: l + 'px', height: k + 'px', left: (W - l) / 2 + 'px', top: (H - k) / 2 + 'px', right: 'auto', bottom: 'auto', margin: 0 });
    v.s.querySelector('.flou').style.display = large ? 'block' : 'none';
    const d = Math.min(devicePixelRatio || 1, 2);
    v.cv.width = l * d; v.cv.height = k * d;
  }
}
addEventListener('resize', cadrer); cadrer();
const io = new IntersectionObserver(es => es.forEach(e => { vus.find(x => x.s === e.target).actif = e.isIntersecting; }), { threshold: .1 });
vus.forEach(v => io.observe(v.s));
function dessine(ms) {
  const t = ms / 1000;
  for (const v of vus) if (v.actif) {
    const c = v.cv.getContext('2d'), W = v.cv.width, H = v.cv.height;
    c.clearRect(0, 0, W, H);
    const g = c.createRadialGradient(W * .8, H * .1, 0, W * .8, H * .1, H * .8);
    g.addColorStop(0, `rgba(255,236,190,${.10 + .07 * Math.sin(t * .35)})`); g.addColorStop(1, 'rgba(255,236,190,0)');
    c.fillStyle = g; c.fillRect(0, 0, W, H);
    const P = v.p.eau;
    if (P) {
      const xs = P.map(q => q[0]), ys = P.map(q => q[1]), ex = Math.min(...xs) / 512, ey = Math.min(...ys) / 912, el = Math.max(...xs) / 512 - ex, eh = Math.max(...ys) / 912 - ey;
      c.save(); c.beginPath(); P.forEach(([x, y]) => c.lineTo(x / 512 * W, y / 912 * H)); c.clip(); c.strokeStyle = '#fffaf0'; c.lineCap = 'round';
      for (const q of v.reflets) {
        c.globalAlpha = Math.max(0, Math.sin(t * q.v + q.a)) * (.3 + .5 * q.z); c.lineWidth = (.001 + .0012 * q.z) * H;
        const x = (ex + q.x * el) * W + Math.sin(t * .5 + q.a) * W * .008, y = (ey + q.y * eh) * H, l = q.l * el * W;
        c.beginPath(); c.moveTo(x - l / 2, y); c.lineTo(x + l / 2, y); c.stroke();
      }
      c.restore(); c.globalAlpha = 1;
    }
    if (v.p.petales) {
      c.fillStyle = v.p.petales;
      for (const q of v.petales) {
        const y = ((q.y + t * q.v) % 1.1) - .05, x = q.x + Math.sin(t * .6 + q.a) * .04;
        c.save(); c.translate(x * W, y * H); c.rotate(q.a + Math.sin(t + q.a)); c.globalAlpha = .9;
        c.beginPath(); c.ellipse(0, 0, q.r * W * 1.5, q.r * W * (.6 + .4 * Math.abs(Math.sin(t * 1.3 + q.a))), 0, 0, 6.3); c.fill(); c.restore();
      }
    }
  }
  if (!calme) requestAnimationFrame(dessine);
}
requestAnimationFrame(dessine);

/* L'écran d'écoute de la maquette 12, inchangé, devant les paysages. Voix et sous-titres : la même horloge et le même liquide que lot-e.js. */
(() => {
const $ = (s, e = document) => e.querySelector(s), app = $('.app'), reduit = matchMedia('(prefers-reduced-motion:reduce)');
const E = { t: 280, d: 726, joue: true, trad: false };

/* ---------- le paysage ---------- */
const L = Paysages.LISTE, toile = $('#toile'), voile = $('#voile'), fixe = $('#image'); let gl = null, prg = {}, ici = '', veut = '', T = Math.random() * 600, V = 1, av = 0, der = 0, ech = 1, moy = 33, lents = 0, pas = 30, logiciel = false, fige = '', fonduA = 0;
const ouvre = () => {
  try { gl = toile.getContext('webgl', { alpha: false, antialias: false, depth: false, stencil: false, powerPreference: 'low-power', preserveDrawingBuffer: true }); } catch { gl = null; }
  if (gl && !(gl.getShaderPrecisionFormat(gl.FRAGMENT_SHADER, gl.HIGH_FLOAT)?.precision >= 23)) gl = null; if (!gl) return;
  const i = gl.getExtension('WEBGL_debug_renderer_info'); if (/swiftshader|llvmpipe|software/i.test(i ? gl.getParameter(i.UNMASKED_RENDERER_WEBGL) : '')) { logiciel = true; ech = .5; pas = 90; }
  prepare();
};
const prepare = () => { prg = {}; gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer()); gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 3, -1, -1, 3]), gl.STATIC_DRAW); gl.enableVertexAttribArray(0); gl.vertexAttribPointer(0, 2, gl.FLOAT, false, 0, 0); };
/* le dessin suivant se prépare à côté ; l'image d'avant reste tant qu'il n'est pas prêt */
const programme = k => {
  let x = prg[k]; const para = gl.getExtension('KHR_parallel_shader_compile');
  if (!x) { x = prg[k] = { p: gl.createProgram() }; for (const [t, s] of [[gl.VERTEX_SHADER, 'attribute vec2 a;void main(){gl_Position=vec4(a,0.,1.);}'], [gl.FRAGMENT_SHADER, Paysages.code(k)]]) { const h = gl.createShader(t); gl.shaderSource(h, s); gl.compileShader(h); gl.attachShader(x.p, h); } gl.bindAttribLocation(x.p, 0, 'a'); gl.linkProgram(x.p); return null; }
  if (x.u || x.rate) return x; if (para && !gl.getProgramParameter(x.p, para.COMPLETION_STATUS_KHR)) return null;
  if (!gl.getProgramParameter(x.p, gl.LINK_STATUS)) { x.rate = !gl.isContextLost(); return x; }
  x.u = {}; for (const n of ['R', 'T', 'G', 'V']) x.u[n] = gl.getUniformLocation(x.p, n); return x;
};
const peins = k => { const x = programme(k); if (!x?.u) return false; const w = toile.clientWidth, h = toile.clientHeight, q = Math.min(2, devicePixelRatio || 1) * ech, W = Math.round(w * q), H = Math.round(h * q); if (!W || !H) return false;
  if (toile.width !== W || toile.height !== H) { toile.width = W; toile.height = H; } gl.viewport(0, 0, W, H); gl.useProgram(x.p); gl.uniform2f(x.u.R, W, H); gl.uniform1f(x.u.T, T); gl.uniform1f(x.u.G, L.indexOf(k) + 3); gl.uniform1f(x.u.V, V); gl.drawArrays(gl.TRIANGLES, 0, 3); return true; };
const boucle = ms => {
  requestAnimationFrame(boucle); if (document.hidden || !gl || gl.isContextLost()) { av = ms; return; } const neuf = veut !== ici, r = reduit.matches, cle = veut + toile.clientWidth + 'x' + toile.clientHeight;
  const vv = app.classList.contains('nu') ? 0 : 1; if (!neuf && (ms - der < pas - 4 || r && fige === cle && V === vv)) return; const x = programme(veut); if (!x) return; if (x.rate) { repli(true); ici = veut; return; }
  const dt = Math.min(.12, Math.max(0, (ms - av) / 1000)); av = ms; if (!r) { T += dt; V += (vv - V) * Math.min(1, dt * 5); } else V = vv;
  if (neuf && ici && toile.classList.contains('vu')) { voile.width = toile.width; voile.height = toile.height; voile.getContext('2d').drawImage(toile, 0, 0); voile.classList.remove('part'); void voile.offsetWidth; voile.classList.add('part'); fonduA = ms; }
  if (!peins(veut)) return; der = ms; fige = cle; if (neuf) { ici = veut; lents = -12; moy = pas; toile.classList.add('vu'); }
  /* trop lent : un peu moins de points, jamais moins de mouvement */
  if (!neuf && dt) { moy += (dt * 1000 - moy) * .08; if (++lents > 14 && !logiciel && moy > pas + 13 && ech > .4) { ech = Math.max(.4, ech * .82); lents = 0; moy = pas; } }
  if (ms - fonduA > 1500 && !logiciel) { const n = L[(L.indexOf(ici) + 1) % L.length]; if (!prg[n]) programme(n); }
};
const repli = oui => { fixe.style.backgroundImage = `url(${VIGNETTES[veut]})`; if (oui) toile.classList.remove('vu'); };
toile.addEventListener('webglcontextlost', e => { e.preventDefault(); repli(true); }); toile.addEventListener('webglcontextrestored', () => { prepare(); ici = ''; });

/* ---------- choisir : glisser, ou toucher une vignette ---------- */
const rang = $('#rang'), nom = $('#nom'); let tNom = 0;
rang.innerHTML = L.map(k => `<button data-k="${k}" aria-label="${Paysages.NOMS[k]}"><i style="background-image:url(${VIGNETTES[k]})"></i></button>`).join('');
const va = (k, dis = true) => { if (!L.includes(k)) k = L[0]; veut = k; if (!gl) repli(true); else if (!toile.classList.contains('vu')) repli();
  rang.querySelectorAll('button').forEach(b => { const on = b.dataset.k === k; b.classList.toggle('on', on); b.setAttribute('aria-pressed', on); if (on) rang.scrollTo({ left: b.offsetLeft - rang.clientWidth / 2 + b.offsetWidth / 2, behavior: dis && !reduit.matches ? 'smooth' : 'auto' }); });
try { localStorage.setItem('ocean-paysage', k); } catch { /* rien */ }
  if (dis) { nom.textContent = Paysages.NOMS[k]; nom.classList.add('la'); clearTimeout(tNom); tNom = setTimeout(() => nom.classList.remove('la'), 1700); } };
const tourne = d => va(L[(L.indexOf(veut) + d + L.length) % L.length]);
rang.addEventListener('click', e => { const b = e.target.closest('button'); if (b) va(b.dataset.k); });
let gx = 0, gy = 0, suit = false, glisse = 0; const tel = $('#tel');
tel.addEventListener('pointerdown', e => { suit = e.isPrimary && !e.target.closest('.pistel'); gx = e.clientX; gy = e.clientY; });
const lache = e => { if (!suit) return; suit = false; const x = e.clientX - gx, y = e.clientY - gy; if (Math.abs(x) > 44 && Math.abs(x) > Math.abs(y) * 1.3) { glisse = performance.now(); tourne(x < 0 ? 1 : -1); } };
tel.addEventListener('pointerup', lache); tel.addEventListener('pointercancel', () => { suit = false; });
addEventListener('keydown', e => { if (e.key === 'ArrowRight') tourne(1); if (e.key === 'ArrowLeft') tourne(-1); });

/* ---------- les sous-titres ---------- */
/* les mots verts : trois au plus, un par page, les plus fréquents encore inconnus (même règle que la maquette) */
const NOUVEAU = new Set(PAGES.map(P => P.m.filter(m => m.n > 1 && m.n < 9).sort((a, b) => a.n - b.n)[0]).filter(Boolean).sort((a, b) => a.n - b.n).slice(0, 3).map(m => m.ar)), sansV = /[\u064b-\u0670]/g, duree = m => .34 + m.ar.replace(sansV, '').length * .07;
const LIGNE = (() => { let t = 0; const l = PAGES.map((P, p) => { const s = { p, t, v: t + .55, D: [] }; let x = s.v; for (const m of P.m) { s.D.push(x); x += duree(m); } s.f = x; t = x + .25; return s; }); return { l, tot: t }; })();
const pos = t => { const z = (t % LIGNE.tot + LIGNE.tot) % LIGNE.tot; let i = LIGNE.l.length - 1; while (i && LIGNE.l[i].t > z) i--; const s = LIGNE.l[i]; let k = -1; if (z >= s.v) while (k < s.D.length - 1 && s.D[k + 1] <= z) k++; return { i, p: s.p, k, parle: z >= s.v && z < s.f, x: k < 0 ? 0 : (z - s.D[k]) / duree(PAGES[s.p].m[k]) }; };
E.t = 23 * LIGNE.tot + .6; while (E.t > 300) E.t -= LIGNE.tot;
const stl = $('.stl'), strad = $('.strad'); let page = -1;
const segs = p => PAGES[p].fr.split(/(\[[^\]]*\])/).map(x => { const m = x.match(/^\[(.*)\|(\d+)\]$/); return m ? `<i data-k="${m[2]}" class="${NOUVEAU.has(PAGES[p].m[m[2]].ar) ? 'v' : ''}">${m[1]}</i>` : x; }).join('');
const vient = (e, h) => { e.innerHTML = h; e.classList.remove('vient'); void e.offsetWidth; e.classList.add('vient'); };
const taille = () => { const c = $('.stc'), z = $('.zone'), m = $('.vmil'), r = $('.vsav'); r.style.width = r.style.height = ''; for (let i = 0; i < 16 && Math.max(z.scrollHeight - z.clientHeight, m.scrollHeight - m.clientHeight) > 1 && r.offsetHeight > 60; i++) r.style.width = r.style.height = Math.max(60, r.offsetHeight - 8) + 'px'; stl.style.removeProperty('font-size'); let g = parseFloat(getComputedStyle(stl).fontSize); for (let i = 0; i < 12 && stl.offsetHeight > c.clientHeight + 3; i++) stl.style.setProperty('font-size', (g *= .94) + 'px', 'important'); };
const francais = () => { strad.innerHTML = E.trad ? `<p class="stf">${segs(page)}</p>` : ''; };
const allume = () => { const o = pos(E.t); if (o.p !== page) { page = o.p; vient(stl, PAGES[page].m.map(m => `<button tabindex="-1" class="${NOUVEAU.has(m.ar) ? 'foc' : ''}">${m.ar}</button>`).join(' ')); taille(); francais(); if (E.trad) { strad.classList.remove('vient'); void strad.offsetWidth; strad.classList.add('vient'); } }
  [...stl.children].forEach((b, k) => { b.classList.toggle('lu1', k <= o.k); b.classList.toggle('ici1', k === o.k); }); strad.querySelectorAll('i[data-k]').forEach(b => { const k = +b.dataset.k; b.classList.toggle('dit1', k <= o.k); b.classList.toggle('la1', k === o.k); }); };
const mmss = t => Math.floor(t / 60) + ':' + String(Math.floor(t % 60)).padStart(2, '0');
const avance = () => { $('#av').style.width = E.t / E.d * 100 + '%'; $('#tps').textContent = mmss(E.t); allume(); };
let top = performance.now(); setInterval(() => { const m = performance.now(), dt = Math.min(1, (m - top) / 1000); top = m; if (document.hidden || !E.joue) return; E.t += dt; if (E.t >= E.d) E.t = 0; avance(); }, 100);
const heure = () => { const d = new Date(); $('.etat span').textContent = String(d.getHours()).padStart(2, '0') + ':' + String(d.getMinutes()).padStart(2, '0'); }; heure(); setInterval(heure, 5000);

/* ---------- les boutons ---------- */
let tDit = 0; const dire = x => { const e = $('.dit'); e.textContent = x; e.hidden = false; clearTimeout(tDit); tDit = setTimeout(() => { e.hidden = true; }, 1900); };
const F = { film(x) { if (x === 'joue') { E.joue = !E.joue; $('.disque').innerHTML = E.joue ? PAUSE : JOUE; $('.disque').setAttribute('aria-label', E.joue ? 'Pause' : 'Lecture'); $('.vr').classList.toggle('va', E.joue); return; } E.t = Math.max(0, Math.min(E.d - 1, E.t + +x)); avance(); },
  trad() { E.trad = !E.trad; const b = $('.tradb'); b.classList.toggle('on', E.trad); b.setAttribute('aria-pressed', E.trad); b.innerHTML = (E.trad ? COCHE : '') + 'Français'; francais(); allume(); },
  piste(_, e) { const r = $('.piste').getBoundingClientRect(); E.t = Math.max(0, Math.min(E.d - 1, (e.clientX - r.left) / r.width * E.d)); avance(); } };
app.addEventListener('click', e => { if (performance.now() - glisse < 350) return; if (app.classList.contains('nu')) return document.body.classList.remove('nuv'), app.classList.remove('nu');
  const b = e.target.closest('[data-a]'); if (b) { const [f, x] = b.dataset.a.split(':'); return F[f] ? F[f](x, e) : dire('Ici, on choisit le paysage'); }
  if (e.target.closest('button')) return; app.classList.add('nu'); document.body.classList.add('nuv'); });
let tire = false; $('.pistel').addEventListener('pointerdown', e => { tire = !!e.target.closest('.piste'); }); addEventListener('pointermove', e => { if (tire) F.piste(0, e); }); for (const t of ['pointerup', 'pointercancel']) addEventListener(t, () => { tire = false; });

/* ---------- la voix autour du savant : repris tel quel de lot-e.js ---------- */
const alea = n => { const x = Math.sin(n * 127.1) * 43758.5; return x - Math.floor(x); }, bruit = x => { const i = Math.floor(x), f = x - i, u = f * f * (3 - 2 * f); return alea(i) * (1 - u) + alea(i + 1) * u; };
const joue = () => E.joue, calme = reduit.matches, temps0 = () => E.t, q = s => $(s);
/*VOIX*/

ouvre(); let dep = location.hash.slice(1); if (!dep) try { dep = localStorage.getItem('ocean-paysage'); } catch { /* rien */ } va(dep || L[0], false); avance();
if (document.fonts) document.fonts.ready.then(taille); addEventListener('resize', taille); addEventListener('hashchange', () => va(location.hash.slice(1)));
requestAnimationFrame(boucle); requestAnimationFrame(voix);
window.Essai = { E, va, tourne, temps: x => { T = x; fige = ''; }, qualite: x => { ech = x; logiciel = true; }, etat: () => ({ ici, veut, ech, moy, gl: !!gl, rates: L.filter(k => prg[k]?.rate) }) };
})();

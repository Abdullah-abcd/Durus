/* La ruelle vivante : les nuages de l'image qui glissent, fleurs et feuilles au vent, pétales, pluie avec son. */
(() => {
  'use strict';
  const SCENES = [
    { n: 1, nom: 'Aux pétales', detail: 'La première : nuages crème, ton doré.' },
    { n: 3, nom: 'Pastel', detail: 'La troisième : un peu beige, nuages bleutés.' },
  ];
  const main = document.querySelector('main');
  let pluie = false, son = null, audio = null;
  const boutons = [];
  function preparerSon() {
    const A = window.AudioContext || window.webkitAudioContext; if (!A) return;
    audio = new A();
    const n = audio.sampleRate * 4, tampon = audio.createBuffer(1, n, audio.sampleRate), d = tampon.getChannelData(0);
    let b = 0;
    for (let i = 0; i < n; i++) { const blanc = Math.random() * 2 - 1; b = .96 * b + .04 * blanc; d[i] = b * 2.2 + blanc * .12 + (Math.random() < .0009 ? blanc * .9 : 0); }
    const src = audio.createBufferSource(); src.buffer = tampon; src.loop = true;
    const filtre = audio.createBiquadFilter(); filtre.type = 'lowpass'; filtre.frequency.value = 3200;
    son = audio.createGain(); son.gain.value = 0;
    src.connect(filtre); filtre.connect(son); son.connect(audio.destination); src.start();
  }
  function basculer() {
    pluie = !pluie;
    try { if (!audio) preparerSon(); audio && audio[pluie ? 'resume' : 'suspend'](); } catch { /* sans son */ }
    for (const b of boutons) { b.setAttribute('aria-pressed', pluie); b.textContent = pluie ? 'Arrêter la pluie' : 'Pluie'; }
  }
    for (const scene of SCENES) monter(scene);
  function cadrer() {
    for (const s of main.children) {
      const W = s.clientWidth, H = s.clientHeight, r = 941 / 1672, large = W / H > .8;
      const k = large ? Math.min(W / r, H) : Math.max(W / r, H), l = k * r;
      Object.assign(s.querySelector('.plan').style, { width: l + 'px', height: k + 'px', left: (W - l) / 2 + 'px', top: (H - k) / 2 + 'px' });
      s.querySelector('.flou').style.display = large ? 'block' : 'none';
    }
  }
  addEventListener('resize', cadrer); cadrer();

  function monter(scene) {
  const n = scene.n, s = document.createElement('section');
  s.innerHTML = `<div class="flou" style="background-image:url(fond${n}.webp)"></div><div class="plan"><img src="fond${n}.webp" alt="La ruelle fleurie"><canvas class="gl"></canvas><canvas class="pluie"></canvas></div><div class="pied"><button aria-pressed="false">Pluie</button><h2>${scene.nom}<small>${scene.detail}</small></h2></div>`;
  main.appendChild(s);
  const plan = s.querySelector('.plan'), cv = plan.querySelector('canvas.gl'), dessus = plan.querySelector('canvas.pluie'), bouton = s.querySelector('button');
  boutons.push(bouton); bouton.onclick = basculer;
  let vu = false;
  const gl = cv.getContext('webgl', { antialias: false, preserveDrawingBuffer: true });
  // sans WebGL : l'image reste fixe, mais pétales et pluie bougent quand même
  let images_ok = !!gl, nb = 0;
  const VS = 'attribute vec2 p;varying vec2 u;void main(){u=vec2(p.x+1.,1.-p.y)*.5;gl_Position=vec4(p,0,1);}';
  const FS = `precision highp float;varying vec2 u;uniform float t,pl;uniform sampler2D img,masque,nu;
    void main(){
      float w=texture2D(masque,u).r;
      float vent=sin(t*1.5+u.x*9.+u.y*5.)+.45*sin(t*3.7+u.y*31.+u.x*17.);
      float raf=(.75+.25*sin(t*.37))*(1.+pl);
      vec2 d=vec2(vent*13./941.,sin(t*2.1+u.x*23.)*7./1672.)*w*raf;
      vec3 c=texture2D(img,u-d).rgb;
      float cielm=texture2D(masque,u-d).g;
      /* nuages : ceux de l'image, qui glissent doucement d'un côté puis de l'autre (60 px, environ 10 px par seconde) */
      if(cielm>0.){ float dx=60.*sin(t*.17)/941.; c=mix(c,texture2D(nu,vec2(clamp(u.x-dx,0.,1.),u.y)).rgb,cielm); }
      c=mix(c,c*vec3(.68,.71,.86),pl);
      gl_FragColor=vec4(c,1.);
    }`;
  let prog;
  if (gl) {
  prog = gl.createProgram();
  for (const [type, src] of [[gl.VERTEX_SHADER, VS], [gl.FRAGMENT_SHADER, FS]]) { const o = gl.createShader(type); gl.shaderSource(o, src); gl.compileShader(o); if (!gl.getShaderParameter(o, gl.COMPILE_STATUS)) console.error(gl.getShaderInfoLog(o)); gl.attachShader(prog, o); }
  gl.linkProgram(prog); gl.useProgram(prog);
  gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer()); gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 1, -1, -1, 1, 1, 1]), gl.STATIC_DRAW);
  const pos = gl.getAttribLocation(prog, 'p'); gl.enableVertexAttribArray(pos); gl.vertexAttribPointer(pos, 2, gl.FLOAT, false, 0, 0);
  }
  const T = [`fond${n}.webp`, `masque${n}.png`, `nuage${n}.webp`], noms = ['img', 'masque', 'nu'];
  const charger = f => new Promise((ok, non) => { const i = new Image(); i.onload = () => ok(i); i.onerror = non; i.src = f; });
  const petales = Array.from({ length: 30 }, (_, i) => ({ x: Math.random(), y: Math.random(), v: .035 + Math.random() * .035, a: Math.random() * 6.3, r: .009 + Math.random() * .008, z: i % 2 }));
  const gouttes = Array.from({ length: 300 }, () => ({ x: Math.random() * 1.2, y: Math.random(), v: .9 + Math.random() * .6, z: Math.random() }));
  const eclats = Array.from({ length: 46 }, () => ({ d: Math.random(), x: Math.random(), y: Math.random() }));
  const ronds = Array.from({ length: 26 }, () => ({ d: Math.random(), x: Math.random(), y: Math.random() }));
  Promise.all(gl ? T.map(charger) : []).catch(() => { images_ok = false; return []; }).then(images => {
    images.forEach((im, i) => {
      gl.activeTexture(gl.TEXTURE0 + i); gl.bindTexture(gl.TEXTURE_2D, gl.createTexture());
      for (const [k, v] of [[gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE], [gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE], [gl.TEXTURE_MIN_FILTER, gl.LINEAR], [gl.TEXTURE_MAG_FILTER, gl.LINEAR]]) gl.texParameteri(gl.TEXTURE_2D, k, v);
      gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, im); gl.uniform1i(gl.getUniformLocation(prog, noms[i]), i);
    });
    const ut = gl && gl.getUniformLocation(prog, 't'), up = gl && gl.getUniformLocation(prog, 'pl');
    new IntersectionObserver(es => es.forEach(e => { vu = e.isIntersecting; }), { threshold: .1 }).observe(s);
    let force = 0, avant = 0;
    const image = ms => {
      requestAnimationFrame(image);
      const t = ms / 1000, dt = Math.min(.05, t - avant); avant = t;
      if (!vu) return;
      force += ((pluie ? 1 : 0) - force) * Math.min(1, dt * 1.5);
      const r = plan.getBoundingClientRect(), d = Math.min(devicePixelRatio || 1, 2), W = Math.round(r.width * d), H = Math.round(r.height * d);
      if (cv.width !== W || cv.height !== H) { cv.width = dessus.width = W; cv.height = dessus.height = H; }
      nb++;
      if (images.length) { gl.viewport(0, 0, W, H); gl.uniform1f(ut, t); gl.uniform1f(up, force); gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4); }
      const c = dessus.getContext('2d'); c.clearRect(0, 0, W, H);
      if (son && vu) son.gain.value = force * .22;
      for (const q of petales) {
        const y = ((q.y + t * q.v) % 1.15) - .08, x = q.x + Math.sin(t * .6 + q.a) * .05 + ((t * q.v * .35) % 1);
        c.save(); c.translate((x % 1) * W, y * H); c.rotate(q.a + Math.sin(t + q.a));
        c.fillStyle = q.z ? '#f58aa0' : '#ffabb8'; c.globalAlpha = .95;
        c.beginPath(); c.ellipse(0, 0, q.r * W * 1.4, q.r * W * (.45 + .45 * Math.abs(Math.sin(t * 1.3 + q.a))), 0, 0, 6.3); c.fill(); c.restore();
      }
      c.globalAlpha = 1;
      if (force < .02) return;
      c.strokeStyle = '#e8f2ff'; c.lineCap = 'round';
      /* trois profondeurs : fine et lente au loin, longue et rapide devant */
      for (const g of gouttes) {
        const prof = g.z < .55 ? 0 : g.z < .88 ? 1 : 2, vit = [.75, 1.15, 1.7][prof], l = [.014, .028, .05][prof];
        const y = ((g.y + t * g.v * vit) % 1.1) - .05, x = g.x - y * .12;
        c.globalAlpha = [.25, .42, .55][prof] * force; c.lineWidth = d * [.6, 1.1, 1.9][prof];
        c.beginPath(); c.moveTo(x * W, y * H); c.lineTo(x * W - l * .12 * H, (y + l) * H); c.stroke();
      }
      c.strokeStyle = '#eef4ff';
      for (const o of ronds) { /* gouttes qui s'écrasent sur les marches */
        const a = (t * 1.6 + o.d) % 1, yy = .63 + o.y * .36, x = .5 + (o.x - .5) * (.3 + (yy - .63) * 1.9), taille = .5 + (yy - .63) * 2;
        c.globalAlpha = (1 - a) * .7 * force; c.lineWidth = d; c.beginPath(); c.ellipse(x * W, yy * H, a * .028 * taille * W, a * .008 * taille * W, 0, 0, 6.3); c.stroke();
      }
      c.fillStyle = '#eef6ff';
      for (const o of eclats) {
        const a = (t * 2.2 + o.d) % 1; if (a > .5) continue;
        const k = a * 2, yy = .64 + o.y * .35, x = .5 + (o.x - .5) * (.35 + (yy - .64) * 1.9);
        c.globalAlpha = (1 - k) * .75 * force;
        for (const q of [-1, 0, 1]) { c.beginPath(); c.arc(x * W + q * k * .012 * W, yy * H - Math.sin(k * 3.14) * (q ? .006 : .011) * H, d * 1.1, 0, 6.3); c.fill(); }
      }
      c.globalAlpha = 1;
    };
    requestAnimationFrame(image);
    // note ce que le téléphone sait faire, pour vérifier l'animation chez lui sans lui demander
    if (n === 1) setTimeout(async () => {
      try {
        const db = await window.claude?.use?.('db');
        await db?.doc('diag/dernier').set({ at: Date.now(), webgl: !!gl, images: images_ok, dessins: nb, reduit: matchMedia('(prefers-reduced-motion: reduce)').matches, ecran: innerWidth + 'x' + innerHeight, appareil: navigator.userAgent.slice(0, 120) });
      } catch { /* sans base */ }
    }, 6000);
  });
  }
})();

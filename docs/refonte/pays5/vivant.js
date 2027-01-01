/* La ruelle vivante : chaque fleur, tige et feuille est une pièce qui tourne sur son attache (rien n'est déformé),
   les nuages de l'image glissent, les pétales tombent jusqu'au sol, la pluie frappe les marches et coule sur les murs. */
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
      vec3 c=texture2D(img,u).rgb;
      float cielm=texture2D(masque,u).g;
      /* nuages : ceux de l'image, qui glissent doucement d'un côté puis de l'autre (60 px, environ 10 px par seconde) */
      if(cielm>0.){ float dx=60.*sin(t*.17)/941.; c=mix(c,texture2D(nu,vec2(1.-abs(1.-abs(u.x-dx)),u.y)).rgb,cielm); }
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
  const T = [`base${n}.webp`, `masque${n}.png`, `nuage${n}.webp`], noms = ['img', 'masque', 'nu'];
  const charger = f => new Promise((ok, non) => { const i = new Image(); i.onload = () => ok(i); i.onerror = non; i.src = f; });
  const scn = window.SCENE[n];
  const hasard = (a, b) => a + Math.random() * (b - a), pris = l => l[Math.random() * l.length | 0];
  const prof = y => .45 + Math.max(0, y - 1088) / 600; /* plus gros devant */
  /* un pétale naît sur une fleur, descend, se pose sur une marche, puis s'efface */
  const naitre = (q, t) => {
    const [x0, y0] = pris(scn.fleurs); let but = pris(scn.sols);
    for (let i = 0; i < 12 && Math.abs(but[0] - x0) > 260; i++) but = pris(scn.sols);
    Object.assign(q, { x0, y0, x1: but[0], y1: but[1], t0: t, duree: (but[1] - y0) / hasard(75, 120), a: hasard(0, 6.3), r: hasard(9, 14), ton: Math.random() < .5 ? '#f58aa0' : '#ffabb8' });
  };
  const petales = Array.from({ length: 26 }, () => { const q = {}; naitre(q, 0); q.t0 = -hasard(0, q.duree + 3); return q; });
  const gouttes = Array.from({ length: 230 }, () => { const [x, y] = pris(scn.sols); return { x, y, p: Math.random(), v: hasard(1500, 2300) }; });
  const filets = scn.murs.map(([x, y0, y1]) => ({ x, y0, y1, p: Math.random(), v: hasard(45, 90) }));
  let atlas = null;
  const charges = charger(`pieces${n}.webp`).then(im => { atlas = im; }).catch(() => { images_ok = false; });
  Promise.all([Promise.all(gl ? T.map(charger) : []).catch(() => { images_ok = false; return []; }), charges]).then(([images]) => {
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
      const c = dessus.getContext('2d'); c.setTransform(1, 0, 0, 1, 0, 0); c.clearRect(0, 0, W, H);
      if (son && vu) son.gain.value = force * .22;
      /* tout se dessine aux mesures de l'image (941 × 1672) */
      const e = W / 941; c.setTransform(e, 0, 0, H / 1672, 0, 0);
      /* les pièces : sans WebGL l'image entière est déjà dessous, on ne les redouble pas */
      if (atlas && images.length) for (const [ax, ay, w, h, x, y, px, py, amp, vit, ph, bob] of scn.pieces) {
        const rafale = .72 + .28 * Math.sin(t * .55 - px * .007) + force * .3;
        const angle = amp * (Math.sin(t * vit + ph) + .35 * Math.sin(t * vit * 2.3 + ph * 1.7)) / 1.2 * rafale;
        c.save(); c.translate(px, py + bob * Math.sin(t * vit * 1.3 + ph)); c.rotate(angle);
        c.drawImage(atlas, ax, ay, w, h, x - px, y - py, w, h);
        c.restore();
      }
      /* sous la pluie, les pièces s'assombrissent comme le décor */
      if (force > .02) { c.globalCompositeOperation = 'source-atop'; c.globalAlpha = .38 * force; c.fillStyle = 'rgb(40,55,130)'; c.fillRect(0, 0, 941, 1672); c.globalCompositeOperation = 'source-over'; c.globalAlpha = 1; }
      for (const q of petales) {
        let age = t - q.t0;
        if (age > q.duree + 4.5) { naitre(q, t); age = 0; }
        const k = Math.min(1, age / q.duree), vol = 1 - k;
        const x = q.x0 + (q.x1 - q.x0) * k + Math.sin(age * 1.7 + q.a) * 34 * Math.sin(k * 3.14), y = q.y0 + (q.y1 - q.y0) * k;
        const taille = q.r * (k < 1 ? 1 : Math.min(1.2, prof(y)));
        c.save(); c.translate(x, y); c.rotate(vol > 0 ? q.a + Math.sin(age * 1.4 + q.a) : q.a * .2);
        c.globalAlpha = .95 * Math.min(1, age * 3) * Math.min(1, Math.max(0, (q.duree + 4.5 - age) / 1.5));
        c.fillStyle = q.ton; c.beginPath(); c.ellipse(0, 0, taille, taille * (vol > 0 ? .35 + .35 * Math.abs(Math.sin(age * 2.1 + q.a)) : .34), 0, 0, 6.3); c.fill(); c.restore();
      }
      c.globalAlpha = 1;
      if (son && vu) son.gain.value = force * .22;
      if (force < .02) return;
      c.lineCap = 'round';
      /* chaque goutte vise un point d'une marche : elle s'arrête là et éclabousse là */
      for (const g of gouttes) {
        const k = prof(g.y), chute = (g.y + 120) / (g.v * Math.sqrt(k)), splash = .28, cycle = chute + splash;
        const a = (t + g.p * cycle) % cycle;
        if (a < chute) {
          const y = -120 + (g.y + 120) * a / chute, l = 62 * k, x = g.x + (g.y - y) * .1;
          c.strokeStyle = '#e8f2ff'; c.globalAlpha = (.22 + .26 * k) * force; c.lineWidth = .9 + 1.7 * k;
          c.beginPath(); c.moveTo(x + Math.min(l, g.y - y) * .1, y - l); c.lineTo(x, y); c.stroke();
        } else {
          const s = (a - chute) / splash;
          c.strokeStyle = '#ffffff'; c.globalAlpha = (1 - s) * .85 * force; c.lineWidth = 1.6 * k;
          c.beginPath(); c.ellipse(g.x, g.y, (4 + 20 * s) * k, (1.2 + 5 * s) * k, 0, 0, 6.3); c.stroke();
          c.fillStyle = '#ffffff';
          for (const d of [-1, 0, 1]) { c.beginPath(); c.arc(g.x + d * s * 15 * k, g.y - Math.sin(s * 3.14) * (d ? 9 : 16) * k, 1.8 * k, 0, 6.3); c.fill(); }
        }
      }
      /* filets d'eau qui descendent sur les murs */
      for (const f of filets) {
        const long = f.y1 - f.y0, a = (t * f.v + f.p * (long + 120)) % (long + 120), y = f.y0 + Math.min(a, long);
        const fin = a > long ? 1 - (a - long) / 120 : 1, traine = Math.min(55, y - f.y0);
        const deg = c.createLinearGradient(0, y - traine, 0, y); deg.addColorStop(0, 'rgba(120,140,190,0)'); deg.addColorStop(1, 'rgba(120,140,190,.75)');
        c.globalAlpha = force * fin; c.strokeStyle = deg; c.lineWidth = 3.2;
        c.beginPath(); c.moveTo(f.x, y - traine); c.lineTo(f.x, y); c.stroke();
        c.fillStyle = '#f4f8ff'; c.beginPath(); c.ellipse(f.x, y, 3.2, 4.6, 0, 0, 6.3); c.fill();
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

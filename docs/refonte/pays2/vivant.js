/* La palmeraie animée : ciel repeint, deux rangées de nuages qui glissent, plantes au vent, reflets, pluie au choix. */
(() => {
  'use strict';
  const s = document.querySelector('#vivant'); if (!s) return;
  const plan = s.querySelector('.plan'), cv = plan.querySelector('canvas.gl'), dessus = plan.querySelector('canvas.pluie'), bouton = s.querySelector('#pluie');
  let pluie = false, vu = false, son = null, audio = null;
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
  bouton.onclick = () => { pluie = !pluie; try { if (!audio) preparerSon(); audio && audio[pluie ? 'resume' : 'suspend'](); } catch { /* sans son */ } bouton.setAttribute('aria-pressed', pluie); bouton.textContent = pluie ? 'Arrêter la pluie' : 'Pluie'; };
  const gl = cv.getContext('webgl', { antialias: false, preserveDrawingBuffer: true });
  if (!gl) return; // l'image fixe reste visible dessous
  const VS = 'attribute vec2 p;varying vec2 u;void main(){u=vec2(p.x+1.,1.-p.y)*.5;gl_Position=vec4(p,0,1);}';
  const FS = `precision highp float;varying vec2 u;uniform float t,pl;uniform sampler2D img,masque,ciel,pres,loin;
    vec3 nuage(vec3 c,sampler2D n,float vit){ if(u.y>.5614)return c; vec4 k=texture2D(n,vec2(fract((u.x*512.+t*vit)/1024.),u.y*912./512.)); return mix(c,k.rgb,k.a); }
    void main(){
      float w=texture2D(masque,u).r;
      float vent=sin(t*1.5+u.x*9.+u.y*5.)+.45*sin(t*3.7+u.y*31.+u.x*17.);
      float raf=(.75+.25*sin(t*.37))*(1.+pl);
      vec2 d=vec2(vent*5.5/512.,sin(t*2.1+u.x*23.)*2./912.)*w*raf;
      vec3 c=texture2D(img,u-d).rgb;
      float cielm=texture2D(masque,u).g;
      if(cielm>0.){ vec3 f=texture2D(ciel,vec2(.5,u.y)).rgb; f=nuage(f,loin,3.5); f=nuage(f,pres,8.); c=mix(c,f,cielm); }
      float eau=texture2D(masque,u).b;
      if(eau>0.){ vec2 o=vec2(sin(u.y*240.-t*2.2)*.004+sin(u.y*90.+t*1.3)*.003,0.)*(1.+pl*.8); c=mix(c,texture2D(img,u+o).rgb,eau); }
      c=mix(c,c*vec3(.66,.72,.85),pl);
      gl_FragColor=vec4(c,1.);
    }`;
  const prog = gl.createProgram();
  for (const [type, src] of [[gl.VERTEX_SHADER, VS], [gl.FRAGMENT_SHADER, FS]]) { const o = gl.createShader(type); gl.shaderSource(o, src); gl.compileShader(o); if (!gl.getShaderParameter(o, gl.COMPILE_STATUS)) console.error(gl.getShaderInfoLog(o)); gl.attachShader(prog, o); }
  gl.linkProgram(prog); gl.useProgram(prog);
  gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer()); gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 1, -1, -1, 1, 1, 1]), gl.STATIC_DRAW);
  const pos = gl.getAttribLocation(prog, 'p'); gl.enableVertexAttribArray(pos); gl.vertexAttribPointer(pos, 2, gl.FLOAT, false, 0, 0);
  const T = ['oasis.webp', 'masque.png', 'ciel.png', 'nuages-pres.png', 'nuages-loin.png'], noms = ['img', 'masque', 'ciel', 'pres', 'loin'];
  const charger = f => new Promise((ok, non) => { const i = new Image(); i.onload = () => ok(i); i.onerror = non; i.src = f; });
  const gouttes = Array.from({ length: 300 }, () => ({ x: Math.random() * 1.2, y: Math.random(), v: .9 + Math.random() * .6, z: Math.random() }));
  const eclats = Array.from({ length: 46 }, () => ({ d: Math.random(), x: Math.random(), y: Math.random() }));
  const ronds = Array.from({ length: 26 }, () => ({ d: Math.random(), x: Math.random(), y: Math.random() }));
  Promise.all(T.map(charger)).then(images => {
    images.forEach((im, i) => {
      gl.activeTexture(gl.TEXTURE0 + i); gl.bindTexture(gl.TEXTURE_2D, gl.createTexture());
      for (const [k, v] of [[gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE], [gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE], [gl.TEXTURE_MIN_FILTER, gl.LINEAR], [gl.TEXTURE_MAG_FILTER, gl.LINEAR]]) gl.texParameteri(gl.TEXTURE_2D, k, v);
      gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, im); gl.uniform1i(gl.getUniformLocation(prog, noms[i]), i);
    });
    const ut = gl.getUniformLocation(prog, 't'), up = gl.getUniformLocation(prog, 'pl');
    new IntersectionObserver(es => es.forEach(e => { vu = e.isIntersecting; }), { threshold: .1 }).observe(s);
    let force = 0, avant = 0;
    const image = ms => {
      requestAnimationFrame(image);
      const t = ms / 1000, dt = Math.min(.05, t - avant); avant = t;
      if (son && !vu) son.gain.value = 0;
      if (!vu) return;
      force += ((pluie ? 1 : 0) - force) * Math.min(1, dt * 1.5);
      const r = plan.getBoundingClientRect(), d = Math.min(devicePixelRatio || 1, 2), W = Math.round(r.width * d), H = Math.round(r.height * d);
      if (cv.width !== W || cv.height !== H) { cv.width = dessus.width = W; cv.height = dessus.height = H; }
      gl.viewport(0, 0, W, H); gl.uniform1f(ut, t); gl.uniform1f(up, force); gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4);
      const c = dessus.getContext('2d'); c.clearRect(0, 0, W, H);
      if (son) son.gain.value = force * .22;
      if (force < .02) return;
      c.strokeStyle = '#e8f2ff'; c.lineCap = 'round';
      /* trois profondeurs : fine et lente au loin, longue et rapide devant */
      for (const g of gouttes) {
        const prof = g.z < .55 ? 0 : g.z < .88 ? 1 : 2, vit = [.75, 1.15, 1.7][prof], l = [.014, .028, .05][prof];
        const y = ((g.y + t * g.v * vit) % 1.1) - .05, x = g.x - y * .12;
        c.globalAlpha = [.25, .42, .55][prof] * force; c.lineWidth = d * [.6, 1.1, 1.9][prof];
        c.beginPath(); c.moveTo(x * W, y * H); c.lineTo(x * W - l * .12 * H, (y + l) * H); c.stroke();
      }
      const bord = yy => (37 + (yy * 912 - 608) / 304 * 116) / 512;
      for (const o of ronds) { /* ronds dans l'eau */
        const a = (t * 1.1 + o.d) % 1, yy = .68 + o.y * .31, x = .5 + (o.x - .5) * 1.7 * bord(yy), taille = .4 + (yy - .68) * 2.4;
        for (const k of [1, .55]) { c.globalAlpha = (1 - a) * .65 * force * k; c.lineWidth = d; c.beginPath(); c.ellipse(x * W, yy * H, a * k * .045 * taille * W, a * k * .014 * taille * W, 0, 0, 6.3); c.stroke(); }
      }
      c.fillStyle = '#eef6ff';
      for (const o of eclats) { /* petites éclaboussures sur les margelles et le sol */
        const a = (t * 2.2 + o.d) % 1; if (a > .5) continue;
        const k = a * 2, yy = .69 + o.y * .29, x = .5 + (o.x < .5 ? -1 : 1) * (bord(yy) + .015 + Math.abs(o.x - .5) * .5);
        c.globalAlpha = (1 - k) * .7 * force;
        for (const s of [-1, 0, 1]) { c.beginPath(); c.arc(x * W + s * k * .012 * W, yy * H - Math.sin(k * 3.14) * (s ? .007 : .012) * H, d * 1.1, 0, 6.3); c.fill(); }
      }
      c.globalAlpha = 1;
    };
    requestAnimationFrame(image);
  });
})();

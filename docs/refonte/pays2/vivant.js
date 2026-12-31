/* La palmeraie animée : ciel repeint, deux rangées de nuages qui glissent, plantes au vent, reflets, pluie au choix. */
(() => {
  'use strict';
  const s = document.querySelector('#vivant'); if (!s) return;
  const plan = s.querySelector('.plan'), cv = plan.querySelector('canvas.gl'), dessus = plan.querySelector('canvas.pluie'), bouton = s.querySelector('#pluie');
  let pluie = false, vu = false;
  bouton.onclick = () => { pluie = !pluie; bouton.setAttribute('aria-pressed', pluie); bouton.textContent = pluie ? 'Arrêter la pluie' : 'Pluie'; };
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
  const gouttes = Array.from({ length: 170 }, () => ({ x: Math.random() * 1.2, y: Math.random(), v: .9 + Math.random() * .6, z: Math.random() }));
  const ronds = Array.from({ length: 16 }, () => ({ d: Math.random(), x: Math.random(), y: Math.random() }));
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
      if (!vu) return;
      force += ((pluie ? 1 : 0) - force) * Math.min(1, dt * 1.5);
      const r = plan.getBoundingClientRect(), d = Math.min(devicePixelRatio || 1, 2), W = Math.round(r.width * d), H = Math.round(r.height * d);
      if (cv.width !== W || cv.height !== H) { cv.width = dessus.width = W; cv.height = dessus.height = H; }
      gl.viewport(0, 0, W, H); gl.uniform1f(ut, t); gl.uniform1f(up, force); gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4);
      const c = dessus.getContext('2d'); c.clearRect(0, 0, W, H);
      if (force < .02) return;
      c.strokeStyle = '#e8f2ff'; c.lineCap = 'round';
      for (const g of gouttes) {
        const y = ((g.y + t * g.v) % 1.1) - .05, x = g.x - y * .12, l = .018 + .022 * g.z;
        c.globalAlpha = (.2 + .35 * g.z) * force; c.lineWidth = d * (.7 + g.z);
        c.beginPath(); c.moveTo(x * W, y * H); c.lineTo(x * W - l * .12 * H, (y + l) * H); c.stroke();
      }
      for (const o of ronds) {
        const a = (t * .9 + o.d) % 1, yy = .68 + o.y * .31, demi = (37 + (yy * 912 - 608) / 304 * 116) / 512, x = .5 + (o.x - .5) * 1.7 * demi;
        c.globalAlpha = (1 - a) * .6 * force; c.lineWidth = d; c.beginPath(); c.ellipse(x * W, yy * H, a * .035 * W, a * .011 * W, 0, 0, 6.3); c.stroke();
      }
      c.globalAlpha = 1;
    };
    requestAnimationFrame(image);
  });
})();

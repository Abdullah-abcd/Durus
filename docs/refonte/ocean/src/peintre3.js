/* Le peintre : pose l'image peinte, puis la fait respirer (neige, brume, lucioles, vent). */
window.Peintre = gl => {
const FRAG = l => `precision highp float;varying vec2 u;uniform sampler2D A,F;uniform vec2 R;uniform float T,V;
float h(float n){n=fract(n*.1031);n*=n+33.33;n*=n+n;return fract(n);}float h(vec2 p){vec3 q=fract(p.xyx*.1031);q+=dot(q,q.yzx+33.33);return fract((q.x+q.y)*q.z);}
float n(vec2 p){vec2 i=floor(p),f=p-i;f=f*f*f*(f*(f*6.-15.)+10.);return mix(mix(h(i),h(i+vec2(1,0)),f.x),mix(h(i+vec2(0,1)),h(i+vec2(1,1)),f.x),f.y);}
float fbm(vec2 p){float s=.53*n(p);p=mat2(1.6,1.2,-1.2,1.6)*p+7.3;s+=.27*n(p);p=mat2(1.6,1.2,-1.2,1.6)*p+3.1;return s+.20*n(p);}
/* un rond de lumière hors foyer : plein, le bord un peu plus vif */
float rond(vec2 d,float r,float b){float m=length(d)/r;return smoothstep(1.,.80,m)*mix(1.,.72+.42*m*m,b);}
vec3 ecran(vec3 c,vec3 l){return 1.-(1.-min(c,1.))*(1.-min(l,1.));}
/* étoiles : des points francs qui respirent */
float scint(vec2 p){vec2 q=p*15.,i=floor(q);float e=h(i+3.);if(e>.34)return 0.;vec2 o=.2+.6*vec2(h(i+11.3),h(i+27.9));float r=.013+.022*h(i+5.);return smoothstep(r+.012,r-.004,length(q-i-o))*(.45+.55*sin(T*(.4+.9*h(i+3.7))+e*90.))*smoothstep(.62,.80,p.y);}
/* un trait plein aux bouts ronds, qui passe très lentement */
float trait(vec2 p,float y,float l,float e,float v,float s){float x=fract(T*v+h(s))*1.5-.75;vec2 d=vec2(max(abs(p.x-x)-l,0.),p.y-y);vec2 g=vec2(max(abs(p.x-x-l*.55)-l*.7,0.),p.y-y+e*2.6);float w=1.2/R.y;return max(smoothstep(e+w,e-w,length(d)),smoothstep(e*.8+w,e*.8-w,length(g)));}
void main(){float a=R.x/R.y;vec2 z=a<.5?vec2(a*2.,1.):vec2(1.,.5/a);vec2 t=vec2(.5+(u.x-.5)*z.x,mix(.5,.46,step(.5,a))+(u.y-.5)*z.y);vec2 p=vec2((t.x-.5)*.5,t.y);vec3 f=texture2D(F,t).rgb;vec2 g=t;
${l.vent ? 'float w=fbm(vec2(p.x*2.2-T*.22,p.y*2.2+T*.05));g+=vec2(1.,.45)*f.r*(sin(T*1.1+n(p*34.)*6.28+p.x*9.)*.0011*(.3+1.4*w)+(w-.5)*.0040);' : l.s === 'lavis' ? 'g+=(vec2(fbm(p*5.+T*.020),fbm(p*5.+9.-T*.017))-.5)*.0085*f.b;' : ''}
vec3 c=texture2D(A,g).rgb;${l.code}
float o=smoothstep(.36,.46,u.y)*smoothstep(.66,.56,u.y);{float k=V*o*${l.voile.toFixed(2)};c=mix(c,pow(max(c,.0001),vec3(1.45))*vec3(${l.teinte.map(x => x.toFixed(2))}),k);}c+=(h(gl_FragCoord.xy+fract(T)*61.)-.5)*1.4/255.;gl_FragColor=vec4(c,1.);}`;
const SOM = 'attribute vec2 a;varying vec2 u;void main(){u=a*.5+.5;gl_Position=vec4(a,0.,1.);}', para = gl.getExtension('KHR_parallel_shader_compile'), prg = {}, tex = {};
gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer()); gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 3, -1, -1, 3]), gl.STATIC_DRAW); gl.enableVertexAttribArray(0); gl.vertexAttribPointer(0, 2, gl.FLOAT, false, 0, 0);
const programme = k => { let x = prg[k]; if (!x) { x = prg[k] = { p: gl.createProgram(), h: [] }; for (const [t, s] of [[gl.VERTEX_SHADER, SOM], [gl.FRAGMENT_SHADER, FRAG(Styles.lieu[k])]]) { const h = gl.createShader(t); gl.shaderSource(h, s); gl.compileShader(h); gl.attachShader(x.p, h); x.h.push(h); } gl.bindAttribLocation(x.p, 0, 'a'); gl.linkProgram(x.p); if (para) return null; }
  if (x.u || x.rate) return x; if (para && !gl.getProgramParameter(x.p, para.COMPLETION_STATUS_KHR)) return null; if (!gl.getProgramParameter(x.p, gl.LINK_STATUS)) { x.rate = !gl.isContextLost(); x.err = gl.getShaderInfoLog(x.h[1]); return x; }
  x.u = {}; for (const n of 'A,F,R,T,V'.split(',')) x.u[n] = gl.getUniformLocation(x.p, n); return x; };
/* les images : décodées à côté, on garde les quatre dernières */
const images = k => { let x = tex[k]; if (x) { delete tex[k]; tex[k] = x; return x.t ? x : x.rate ? x : null; } x = tex[k] = {}; const ks = Object.keys(tex); if (ks.length > 4) { tex[ks[0]].t?.forEach(t => gl.deleteTexture(t)); tex[ks[0]].jete = true; delete tex[ks[0]]; }
  Promise.all(Styles.lieu[k].img.map(async s => { const i = new Image(); i.src = s; await i.decode(); return i; })).then(L => { if (x.jete || gl.isContextLost()) return; gl.pixelStorei(gl.UNPACK_FLIP_Y_WEBGL, true); x.t = L.map(i => { const t = gl.createTexture(); gl.activeTexture(gl.TEXTURE0); gl.bindTexture(gl.TEXTURE_2D, t); gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGB, gl.RGB, gl.UNSIGNED_BYTE, i); for (const [a, b] of [[gl.TEXTURE_MIN_FILTER, gl.LINEAR], [gl.TEXTURE_MAG_FILTER, gl.LINEAR], [gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE], [gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE]]) gl.texParameteri(gl.TEXTURE_2D, a, b); return t; }); }).catch(() => { x.rate = true; }); return null; };
const pret = k => { const a = programme(k), b = images(k); if (a?.rate || b?.rate) return { rate: true, err: a?.err || 'image' }; return a && b ? { a, b } : null; };
const peins = (k, W, H, T, V) => { const x = pret(k); if (!x?.a) return false; const { u, p } = x.a; gl.viewport(0, 0, W, H); gl.useProgram(p); x.b.t.forEach((t, i) => { gl.activeTexture(gl.TEXTURE0 + i); gl.bindTexture(gl.TEXTURE_2D, t); }); gl.uniform1i(u.A, 0); gl.uniform1i(u.F, 1); gl.uniform2f(u.R, W, H); gl.uniform1f(u.T, T); gl.uniform1f(u.V, V); gl.drawArrays(gl.TRIANGLES, 0, 3); return true; };
return { pret, peins, prg };
};

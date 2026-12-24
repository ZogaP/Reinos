// Desenha uma ou duas cenas lado a lado. As matrizes vêm do Python e são as mesmas que o cliente do jogo aplica.
const rad = Math.PI / 180, m34 = a => [a[0], a[4], a[8], 0, a[1], a[5], a[9], 0, a[2], a[6], a[10], 0, a[3], a[7], a[11], 1];
const mul = (a, b) => { const o = new Array(16); for (let c = 0; c < 4; c++) for (let r = 0; r < 4; r++) o[c * 4 + r] = a[r] * b[c * 4] + a[4 + r] * b[c * 4 + 1] + a[8 + r] * b[c * 4 + 2] + a[12 + r] * b[c * 4 + 3]; return o; };
const giro = (p, y) => { const cp = Math.cos(p * rad), sp = Math.sin(p * rad), cy = Math.cos(y * rad), sy = Math.sin(y * rad); return [cy, sp * sy, -cp * sy, 0, 0, cp, sp, 0, sy, -sp * cy, cp * cy, 0, 0, 0, 0, 1]; };
const desloca = (x, y, z) => [1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, x, y, z, 1];
const proj = (fov, asp, n, f) => { const k = 1 / Math.tan(fov * rad / 2); return [k / asp, 0, 0, 0, 0, k, 0, 0, 0, 0, (f + n) / (n - f), -1, 0, 0, 2 * f * n / (n - f), 0]; };
const VS = `attribute vec3 p,n;attribute vec2 u;attribute float b;uniform mat4 P,V,M;uniform vec2 T;varying vec2 q;varying float l;
void main(){vec3 k=normalize(mat3(V)*mat3(M)*n);float d=.54+.36*max(0.,dot(k,normalize(vec3(-.35,.8,.55))))+.24*max(0.,dot(k,normalize(vec3(.45,.15,.85))));l=b>0.?1.:min(1.1,d);q=u/T;gl_Position=P*V*M*vec4(p,1.);}`;
const FS = `precision mediump float;uniform sampler2D S;varying vec2 q;varying float l;void main(){vec4 c=texture2D(S,q);if(c.a<.5)discard;gl_FragColor=vec4(c.rgb*l,1.);}`;
const lim = (v, a, b) => Math.max(a, Math.min(b, v));

export class Visor {
  constructor(cv) {
    this.cv = cv; this.gl = cv.getContext('webgl', {antialias: true}); this.cam = {yaw: -35, pitch: 18, zoom: 1, pan: [0, 0]}; this.cenas = []; this.sujo = true;
    if (!this.gl) return; const gl = this.gl, p = this.prog = gl.createProgram();
    for (const [t, s] of [[gl.VERTEX_SHADER, VS], [gl.FRAGMENT_SHADER, FS]]) { const h = gl.createShader(t); gl.shaderSource(h, s); gl.compileShader(h); gl.attachShader(p, h); }
    gl.linkProgram(p); gl.enable(gl.DEPTH_TEST); this.eventos(); new ResizeObserver(() => this.sujo = true).observe(cv); const q = () => { if (this.sujo) this.quadro(); requestAnimationFrame(q); }; q();
  }
  malha(a) {
    const gl = this.gl, o = [], pts = [];
    for (let i = 0; i < a.length; i += 14) {
      const [ox, oy, oz, ux, uy, uz, wx, wy, wz, u0, v0, u1, v1, b] = a.slice(i, i + 14), n = [wy * uz - wz * uy, wz * ux - wx * uz, wx * uy - wy * ux], P = (s, t) => [ox + ux * s + wx * t, oy + uy * s + wy * t, oz + uz * s + wz * t], e = 1e-3;
      for (const [s, t] of [[0, 0], [1, 0], [0, 1], [1, 0], [1, 1], [0, 1]]) o.push(...P(s, t), ...n, u0 + (u1 - u0) * (s ? 1 - e : e), v0 + (v1 - v0) * (t ? 1 - e : e), b);
      for (const [s, t] of [[0, 0], [1, 0], [0, 1], [1, 1]]) pts.push(P(s, t));
    }
    const buf = gl.createBuffer(); gl.bindBuffer(gl.ARRAY_BUFFER, buf); gl.bufferData(gl.ARRAY_BUFFER, new Float32Array(o), gl.STATIC_DRAW); return {buf, n: o.length / 9, pts};
  }
  textura([w, h, src], troca) {
    const gl = this.gl, t = {t: gl.createTexture(), w, h, ok: false}, im = new Image();
    im.onload = () => {
      let fonte = im;
      if (troca) { const c = Object.assign(document.createElement('canvas'), {width: w, height: h}), x = c.getContext('2d'); x.drawImage(im, 0, 0); const d = x.getImageData(0, 0, w, h); for (let i = 0; i < d.data.length; i += 4) { const k = troca[(d.data[i] << 16 | d.data[i + 1] << 8 | d.data[i + 2]).toString(16).padStart(6, '0')]; if (k && d.data[i + 3]) [0, 2, 4].forEach((o, j) => d.data[i + j] = parseInt(k.slice(o, o + 2), 16)); } fonte = d; }
      gl.bindTexture(gl.TEXTURE_2D, t.t); gl.pixelStorei(gl.UNPACK_PREMULTIPLY_ALPHA_WEBGL, false); gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, fonte);
      for (const [a, b] of [[gl.TEXTURE_MIN_FILTER, gl.NEAREST], [gl.TEXTURE_MAG_FILTER, gl.NEAREST], [gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE], [gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE]]) gl.texParameteri(gl.TEXTURE_2D, a, b); t.ok = this.sujo = true;
    }; im.src = src; return t;
  }
  /** lados: [{item, cena, troca}] — `troca` recolore a textura do item só na tela. */
  mostrar(lados, manter) {
    if (!this.gl) return;
    for (const c of this.cenas) { for (const m of c.partes) { this.gl.deleteBuffer(m.malha.buf); this.gl.deleteTexture(m.tex.t); } }
    this.cenas = lados.map(({item, cena, troca}) => {
      const c = item.cenas[cena] || Object.values(item.cenas)[0], partes = c.partes.map(([q, t, M]) => ({malha: this.malha(item.malhas[q]), tex: this.textura(item.texturas[t], t === 'item' ? troca : null), M: m34(M)})), lo = [1e9, 1e9, 1e9], hi = [-1e9, -1e9, -1e9], pts = [];
      for (const {malha, M} of partes) for (const p of malha.pts) { const w = [0, 1, 2].map(i => M[i] * p[0] + M[4 + i] * p[1] + M[8 + i] * p[2] + M[12 + i]); pts.push(w); w.forEach((x, j) => { lo[j] = Math.min(lo[j], x); hi[j] = Math.max(hi[j], x); }); }
      const meio = lo.map((x, i) => (x + hi[i]) / 2); return {partes, fp: c.fp, meio, r: Math.max(...pts.map(p => Math.hypot(...p.map((x, i) => x - meio[i]))))};
    });
    if (!manter) this.vista(lados[0].item.cenas[lados[0].cena]?.yaw ?? -35, 18); this.sujo = true;
  }
  vista(yaw, pitch) { this.cam = {yaw, pitch, zoom: 1, pan: [0, 0]}; this.sujo = true; }
  quadro() {
    this.sujo = false; const {gl, cv, cam, prog} = this, k = Math.min(devicePixelRatio || 1, 2), W = cv.clientWidth * k | 0, H = cv.clientHeight * k | 0; if (cv.width !== W || cv.height !== H) { cv.width = W; cv.height = H; }
    gl.viewport(0, 0, W, H); gl.clearColor(0, 0, 0, 0); gl.clear(gl.COLOR_BUFFER_BIT | gl.DEPTH_BUFFER_BIT); gl.useProgram(prog); const u = n => gl.getUniformLocation(prog, n), w = W / (this.cenas.length || 1), maior = Math.max(...this.cenas.map(c => c.r));
    this.cenas.forEach((c, i) => {
      gl.viewport(w * i, 0, w, H); const asp = w / H, fov = 32, r = maior, d = r / Math.sin(fov * rad / 2) / Math.min(1, asp) * 1.14 / cam.zoom;
      const P = c.fp ? proj(70, asp, .05, 100) : proj(fov, asp, Math.max(.1, d - r * 4), d + r * 12), V = c.fp ? desloca(0, 0, 0) : mul(desloca(cam.pan[0] * r, cam.pan[1] * r, -d), mul(giro(cam.pitch, cam.yaw), desloca(...c.meio.map(x => -x))));
      gl.uniformMatrix4fv(u('P'), false, P); gl.uniformMatrix4fv(u('V'), false, V);
      for (const {malha, tex, M} of c.partes) { if (!tex.ok) continue; gl.bindBuffer(gl.ARRAY_BUFFER, malha.buf); for (const [n, s, o] of [['p', 3, 0], ['n', 3, 12], ['u', 2, 24], ['b', 1, 32]]) { const l = gl.getAttribLocation(prog, n); gl.enableVertexAttribArray(l); gl.vertexAttribPointer(l, s, gl.FLOAT, false, 36, o); } gl.uniformMatrix4fv(u('M'), false, M); gl.uniform2f(u('T'), tex.w, tex.h); gl.bindTexture(gl.TEXTURE_2D, tex.t); gl.drawArrays(gl.TRIANGLES, 0, malha.n); }
    });
  }
  eventos() {
    const cv = this.cv, dedos = new Map(); let dist = 0; const zoom = f => { this.cam.zoom = lim(this.cam.zoom * f, .4, 8); this.sujo = true; }, gira = (x, y) => { this.cam.yaw += x; this.cam.pitch = lim(this.cam.pitch + y, -89, 89); this.sujo = true; };
    cv.onpointerdown = e => { cv.setPointerCapture(e.pointerId); dedos.set(e.pointerId, [e.clientX, e.clientY]); dist = 0; }; cv.onpointerup = cv.onpointercancel = e => { dedos.delete(e.pointerId); dist = 0; };
    cv.onpointermove = e => { const a = dedos.get(e.pointerId); if (!a) return; const dx = e.clientX - a[0], dy = e.clientY - a[1]; dedos.set(e.pointerId, [e.clientX, e.clientY]);
      if (dedos.size > 1) { const [p, q] = [...dedos.values()], n = Math.hypot(p[0] - q[0], p[1] - q[1]); if (dist) zoom(n / dist); dist = n; } else if (e.shiftKey || e.buttons & 4) { const c = this.cam; c.pan = [c.pan[0] + dx / cv.clientHeight * 2 / c.zoom, c.pan[1] - dy / cv.clientHeight * 2 / c.zoom]; this.sujo = true; } else gira(dx * .5, dy * .5); };
    cv.addEventListener('wheel', e => { e.preventDefault(); zoom(Math.exp(-e.deltaY * .0012)); }, {passive: false});
    cv.onkeydown = e => { const k = {ArrowLeft: [-10, 0], ArrowRight: [10, 0], ArrowUp: [0, -8], ArrowDown: [0, 8]}[e.key]; if (k) gira(...k); else if ('+='.includes(e.key)) zoom(1.2); else if (e.key === '-') zoom(1 / 1.2); else return; e.preventDefault(); };
  }
}

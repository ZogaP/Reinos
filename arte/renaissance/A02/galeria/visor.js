// Visor WebGL sem dependências. Desenha as faces dos arquivos exportados, com as matrizes que o cliente do jogo aplica.
const D = window.REINOS, $ = i => document.getElementById(i), cv = $('c'), gl = cv.getContext('webgl', {antialias: true, alpha: true, premultipliedAlpha: false});
const RACA = {humano: 'Humanos', anao: 'Anões', elfo: 'Elfos', tritao: 'Tritões', mundo: 'Mundo'}, COR = {humano: '#4d6480', anao: '#66564a', elfo: '#4f6d55', tritao: '#2c6675', mundo: '#5c5f73'};
const RAR = {comum: 'Comum', incomum: 'Incomum', raro: 'Raro', epico: 'Épico', lendario: 'Lendário'}, SING = {humano: 'humana', anao: 'anã', elfo: 'élfica', tritao: 'tritã', mundo: 'do mundo'};
const limpa = s => (s || '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase();
let item, cena, yaw = -35, pitch = 18, zoom = 1, pan = [0, 0], comparar = false, t0 = performance.now(), sujo = true;

/* ---- matrizes (linha-maior 3x4 vindas do Python; 4x4 coluna-maior para o GL) ---- */
const rad = Math.PI / 180, m34 = a => [a[0], a[4], a[8], 0, a[1], a[5], a[9], 0, a[2], a[6], a[10], 0, a[3], a[7], a[11], 1];
const mul = (a, b) => { const o = new Array(16); for (let c = 0; c < 4; c++) for (let r = 0; r < 4; r++) o[c * 4 + r] = a[r] * b[c * 4] + a[4 + r] * b[c * 4 + 1] + a[8 + r] * b[c * 4 + 2] + a[12 + r] * b[c * 4 + 3]; return o; };
const giro = (p, y) => { const cp = Math.cos(p * rad), sp = Math.sin(p * rad), cy = Math.cos(y * rad), sy = Math.sin(y * rad); return [cy, sp * sy, -cp * sy, 0, 0, cp, sp, 0, sy, -sp * cy, cp * cy, 0, 0, 0, 0, 1]; };
const desloca = (x, y, z) => [1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, x, y, z, 1];
const proj = (fov, asp, n, f) => { const k = 1 / Math.tan(fov * rad / 2); return [k / asp, 0, 0, 0, 0, k, 0, 0, 0, 0, (f + n) / (n - f), -1, 0, 0, 2 * f * n / (n - f), 0]; };
const ponto = (m, p) => [0, 1, 2].map(i => m[i] * p[0] + m[4 + i] * p[1] + m[8 + i] * p[2] + m[12 + i]);

/* ---- GL ---- */
let prog, plin, L = {};
if (gl) {
  const comp = (v, f) => { const p = gl.createProgram(); for (const [t, s] of [[gl.VERTEX_SHADER, v], [gl.FRAGMENT_SHADER, f]]) { const h = gl.createShader(t); gl.shaderSource(h, s); gl.compileShader(h); if (!gl.getShaderParameter(h, gl.COMPILE_STATUS)) throw Error(gl.getShaderInfoLog(h)); gl.attachShader(p, h); } gl.linkProgram(p); return p; };
  prog = comp(`attribute vec3 p,n;attribute vec2 u;attribute float b;uniform mat4 P,V,M;uniform vec2 T;varying vec2 q;varying float l;
  void main(){vec3 k=normalize(mat3(V)*mat3(M)*n);float d=.54+.36*max(0.,dot(k,normalize(vec3(-.35,.8,.55))))+.24*max(0.,dot(k,normalize(vec3(.45,.15,.85))));l=b>0.?1.:min(1.1,d);q=u/T;gl_Position=P*V*M*vec4(p,1.);}`,
  `precision mediump float;uniform sampler2D S;varying vec2 q;varying float l;void main(){vec4 c=texture2D(S,q);if(c.a<.5)discard;gl_FragColor=vec4(c.rgb*l,1.);}`);
  plin = comp(`attribute vec3 p;uniform mat4 P,V;varying float d;void main(){d=length(p.xz);gl_Position=P*V*vec4(p,1.);}`, `precision mediump float;varying float d;uniform float R;void main(){gl_FragColor=vec4(1.,1.,1.,.3*max(0.,1.-d/R));}`);
  gl.enable(gl.DEPTH_TEST); gl.enable(gl.BLEND); gl.blendFuncSeparate(gl.SRC_ALPHA, gl.ONE_MINUS_SRC_ALPHA, gl.ONE, gl.ONE_MINUS_SRC_ALPHA);
}
const malhas = {}, texs = {};
function malha(k) {
  if (malhas[k]) return malhas[k];
  const a = D.malhas[k], o = [], lo = [1e9, 1e9, 1e9], hi = [-1e9, -1e9, -1e9], pts = [];
  for (let i = 0; i < a.length; i += 14) {
    const O = a.slice(i, i + 3), U = a.slice(i + 3, i + 6), W = a.slice(i + 6, i + 9), [u0, v0, u1, v1] = a.slice(i + 9, i + 13), b = a[i + 13];
    const n = [W[1] * U[2] - W[2] * U[1], W[2] * U[0] - W[0] * U[2], W[0] * U[1] - W[1] * U[0]], P = (s, t) => [O[0] + U[0] * s + W[0] * t, O[1] + U[1] * s + W[1] * t, O[2] + U[2] * s + W[2] * t], e = 1e-3;
    const V = (s, t) => o.push(...P(s, t), ...n, u0 + (u1 - u0) * (s ? 1 - e : e), v0 + (v1 - v0) * (t ? 1 - e : e), b);
    V(0, 0); V(1, 0); V(0, 1); V(1, 0); V(1, 1); V(0, 1); for (const [s, t] of [[0, 0], [1, 0], [0, 1], [1, 1]]) { const q = P(s, t); pts.push(q); q.forEach((x, j) => { lo[j] = Math.min(lo[j], x); hi[j] = Math.max(hi[j], x); }); }
  }
  const buf = gl.createBuffer(); gl.bindBuffer(gl.ARRAY_BUFFER, buf); gl.bufferData(gl.ARRAY_BUFFER, new Float32Array(o), gl.STATIC_DRAW); return malhas[k] = {buf, n: o.length / 9, pts};
}
function textura(k) {
  if (texs[k]) return texs[k];
  const [w, h, src] = D.texturas[k], t = texs[k] = {t: gl.createTexture(), w, h, ok: false}, im = new Image();
  im.onload = () => { gl.bindTexture(gl.TEXTURE_2D, t.t); gl.pixelStorei(gl.UNPACK_PREMULTIPLY_ALPHA_WEBGL, false); gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, im); for (const [a, b] of [[gl.TEXTURE_MIN_FILTER, gl.NEAREST], [gl.TEXTURE_MAG_FILTER, gl.NEAREST], [gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE], [gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE]]) gl.texParameteri(gl.TEXTURE_2D, a, b); t.ok = sujo = true; }; im.src = src; return t;
}
function enquadre(partes) {
  const lo = [1e9, 1e9, 1e9], hi = [-1e9, -1e9, -1e9]; let r = 0; const pts = [];
  for (const [q, , M] of partes) { const m = m34(M); for (const p of malha(q).pts) { const w = ponto(m, p); pts.push(w); w.forEach((x, j) => { lo[j] = Math.min(lo[j], x); hi[j] = Math.max(hi[j], x); }); } }
  const c = lo.map((x, i) => (x + hi[i]) / 2); for (const p of pts) r = Math.max(r, Math.hypot(p[0] - c[0], p[1] - c[1], p[2] - c[2])); return {c, r, chao: lo[1]};
}
function pintar(partes, P, V, mats) {
  gl.useProgram(prog); const u = n => gl.getUniformLocation(prog, n); gl.uniformMatrix4fv(u('P'), false, P); gl.uniformMatrix4fv(u('V'), false, V);
  partes.forEach(([q, t, M], i) => {
    const m = malha(q), x = textura(t); if (!x.ok) return; gl.bindBuffer(gl.ARRAY_BUFFER, m.buf);
    [['p', 3, 0], ['n', 3, 12], ['u', 2, 24], ['b', 1, 32]].forEach(([n, s, o]) => { const l = gl.getAttribLocation(prog, n); gl.enableVertexAttribArray(l); gl.vertexAttribPointer(l, s, gl.FLOAT, false, 36, o); });
    gl.uniformMatrix4fv(u('M'), false, m34(mats ? mats[i] : M)); gl.uniform2f(u('T'), x.w, x.h); gl.bindTexture(gl.TEXTURE_2D, x.t); gl.drawArrays(gl.TRIANGLES, 0, m.n);
  });
}
let gradeBuf;
function grade(P, V, y, passo, c) {
  const o = [], n = 5; for (let i = -n; i <= n; i++) o.push(i * passo, y, -n * passo, i * passo, y, n * passo, -n * passo, y, i * passo, n * passo, y, i * passo);
  gradeBuf ||= gl.createBuffer(); gl.bindBuffer(gl.ARRAY_BUFFER, gradeBuf); gl.bufferData(gl.ARRAY_BUFFER, new Float32Array(o), gl.DYNAMIC_DRAW); gl.useProgram(plin);
  for (let i = 0; i < 8; i++) gl.disableVertexAttribArray(i); const l = gl.getAttribLocation(plin, 'p'); gl.enableVertexAttribArray(l); gl.vertexAttribPointer(l, 3, gl.FLOAT, false, 0, 0);
  gl.uniformMatrix4fv(gl.getUniformLocation(plin, 'P'), false, P); gl.uniformMatrix4fv(gl.getUniformLocation(plin, 'V'), false, V); gl.uniform1f(gl.getUniformLocation(plin, 'R'), passo * n); gl.drawArrays(gl.LINES, 0, o.length / 3);
}
const enq = new WeakMap();
function quadro(agora) {
  const c = item && item.cenas[cena], anda = c && c.anim && !comparar;
  if (sujo || anda) {
    sujo = false; const k = Math.min(devicePixelRatio || 1, 2), W = cv.clientWidth * k | 0, H = cv.clientHeight * k | 0; if (cv.width !== W || cv.height !== H) { cv.width = W; cv.height = H; }
    gl.viewport(0, 0, W, H); gl.clearColor(0, 0, 0, 0); gl.clear(gl.COLOR_BUFFER_BIT | gl.DEPTH_BUFFER_BIT);
    if (c && c.fp && !comparar) pintar(c.p, proj(70, W / H, .05, 100), desloca(0, 0, 0));
    else if (c) {
      const lados = comparar ? [...Object.keys(item.antes).map(v => ({p: item.antes[v]})), Object.values(item.cenas)[0]] : [c], w = W / lados.length;
      lados.forEach((s, i) => {
        gl.viewport(w * i, 0, w, H); if (!enq.has(s)) enq.set(s, enquadre(s.p)); const e = enq.get(s), asp = w / H, fov = 32, d = e.r / Math.sin(fov * rad / 2) / Math.min(1, asp) * (comparar ? 1.12 : 1.16) / zoom, lado = !comparar && cv.clientWidth > 760 ? .12 : 0;
        const V = mul(desloca(pan[0] * e.r, pan[1] * e.r + e.r * .07, -d), mul(giro(pitch, yaw), desloca(-e.c[0], -e.c[1], -e.c[2]))), P = proj(fov, asp, Math.max(.1, d - e.r * 4), d + e.r * 12); P[8] = -lado; let mats;
        if (s.anim) { const f = parado ? 0 : ((agora - t0) / 1000 / s.dur % 1) * s.anim.length, a = s.anim[f | 0], b = s.anim[((f | 0) + 1) % s.anim.length], q = f % 1; mats = a.map((m, j) => m.map((x, n) => x + (b[j][n] - x) * q)); }
        pintar(s.p, P, V, mats); if (e.chao > -3 && e.chao < 3 && (item.categoria !== 'Armas' || s.p.length > 1) && !comparar && s.p.length > 1) grade(P, V, 0, 16 / (item.escala || .9375));
      });
    }
  }
  requestAnimationFrame(quadro);
}
let parado = matchMedia('(prefers-reduced-motion:reduce)').matches;

/* ---- interface ---- */
const botao = (txt, on, fn) => { const b = document.createElement('button'); b.className = 'bt'; b.type = 'button'; b.textContent = txt; b.setAttribute('aria-pressed', on); b.onclick = fn; return b; };
function barra() {
  const c = item.cenas[cena], antes = Object.keys(item.antes || {});
  $('cenas').replaceChildren(...Object.keys(item.cenas).map(n => botao(n, n === cena && !comparar, () => { cena = n; comparar = false; if (item.cenas[n].anim) parado = false; vista(); })), ...(antes.length ? [botao('Comparar com ' + antes.join(' e '), comparar, () => { comparar = !comparar; vista(); })] : []));
  const v = c.fp && !comparar ? [] : [['Frente', c.yaw > 100 ? 180 : 0, 0], ['Lado', c.yaw > 100 ? 90 : -90, 0], ['Costas', c.yaw > 100 ? 0 : 180, 0], ['Em ângulo', c.yaw ?? -35, 18]].map(([n, y, p]) => botao(n, false, () => { yaw = y; pitch = p; pan = [0, 0]; zoom = 1; sujo = true; }));
  if (c.anim && !comparar) v.unshift(botao(parado ? 'Animar' : 'Pausar', false, () => { parado = !parado; t0 = performance.now(); sujo = true; barra(); }));
  $('vistas').replaceChildren(...v); $('mira').hidden = !c.fp || comparar; $('rot').hidden = !comparar; $('rot').replaceChildren(...[...antes.map(a => a + ', rejeitada'), 'A02, atual'].map(t => Object.assign(document.createElement('span'), {textContent: t})));
}
function vista() { const c = item.cenas[cena]; yaw = comparar ? -35 : c.yaw ?? -35; pitch = c.p.length > 1 && !c.anim ? 10 : 18; zoom = 1; pan = [0, 0]; t0 = performance.now(); sujo = true; barra(); }
const el = (t, a = {}, ...f) => { const e = document.createElement(t); for (const k in a) k === 'style' || k.startsWith('aria') ? e.setAttribute(k, a[k]) : e[k] = a[k]; e.append(...f); return e; };
function ficha() {
  const t = item.tecnico, dl = el('dl'), par = (a, b) => b && dl.append(el('dt', {}, a), el('dd', {}, String(b)));
  par('Raridade', RAR[item.raridade]); par('Elementos', t.elementos); par('Faces', t.faces); par('Ossos', t.ossos); par('Textura', t.textura && t.textura + ' px'); par('Arma racial do plugin', item.oficial && 'sim'); par('Situação', item.estado);
  const prova = (ok, s) => el('li', {className: 'prova'}, el('i', {className: ok ? '' : 'nao'}), el('span', {}, s)), n = item.nota;
  const a = el('div', {}, el('h2', {}, 'Ficha técnica'), dl); if (item.pecas) a.append(el('div', {className: 'pecas'}, ...item.pecas.map(p => el('img', {src: p, alt: ''}))));
  const b = el('div', {}, el('h2', {}, 'O que foi conferido'), el('ul', {}, prova(item.estrutura, item.estrutura ? 'Estrutura: sem erros de limite, UV, conexão ou textura' : 'Estrutura com erros'), prova(item.blockbench, 'Blockbench: ' + (item.blockbench || 'ainda não aberto na interface')), prova(item.minecraft.length, 'Minecraft 26.3: ' + (item.minecraft.join(', ') || 'ainda não testado')), prova(false, 'Aprovação humana: pendente')));
  const nt = [['Silhueta', n.silhueta, 20], ['Proporções', n.proporcao, 15], ['Geometria', n.geometria, 20], ['Texturas', n.textura, 20], ['Identidade racial', n.identidade, 15], ['Técnica', n.tecnico, 10]];
  const c = el('div', {}, el('h2', {}, `Triagem interna: ${n.total} de 100`), ...nt.map(([k, v, m]) => el('div', {style: 'margin-bottom:6px'}, el('div', {style: 'display:flex;justify-content:space-between'}, el('span', {}, k), el('span', {}, `${v}/${m}`)), el('div', {className: 'medida'}, el('b', {style: `width:${v / m * 100}%`})))), el('p', {className: 'nota'}, n.observacao + ' Autoavaliação, não substitui a sua.'));
  const d = el('div', {}, el('h2', {}, 'Arquivos'), el('ul', {}, ...Object.entries(item.arquivos).map(([k, v]) => el('li', {}, el('a', {href: v, target: '_blank'}, k)))), el('p', {className: 'nota'}, item.licenca + '.'));
  $('ficha').replaceChildren(a, b, c, d); if (item.refs.length) $('ficha').append(el('div', {}, el('h2', {}, 'Referências estudadas'), el('ul', {}, ...item.refs.map(r => el('li', {}, el('a', {href: r.fonte, target: '_blank', rel: 'noreferrer'}, r.titulo), ` ${r.cultura}, ${r.data}. ${r.licenca}. ${r.justificativa}`)))));
}
function abrir(id) {
  item = D.itens.find(i => i.id === id) || D.itens[2]; cena = Object.keys(item.cenas)[0]; comparar = false; history.replaceState(null, '', '#' + item.id);
  document.querySelector('.palco').style.backgroundColor = COR[item.raca]; $('nome').textContent = item.nome;
  $('sub').textContent = item.categoria === 'Armas' ? `Arma ${SING[item.raca]}, ${{comum: 'comum', incomum: 'incomum', raro: 'rara', epico: 'épica', lendario: 'lendária'}[limpa(item.raridade)]}` : item.categoria === 'Armaduras' ? `Conjunto de armadura ${SING[item.raca]}` : item.categoria === 'Criaturas' ? 'Criatura do mundo' : `Ofício com roupa ${SING[item.raca]}`;
  item.raridade = limpa(item.raridade); document.querySelectorAll('.slot').forEach(s => s.setAttribute('aria-pressed', s.dataset.id === item.id)); vista(); ficha();
}
function listar() {
  const q = limpa($('busca').value), v = $('fv').value, ok = i => (!q || limpa(i.nome).includes(q)) && (!$('fr').value || i.raca === $('fr').value) && (!$('fc').value || i.categoria === $('fc').value) && (!$('fx').value || limpa(i.raridade) === $('fx').value) && (!v || (v === 'm' ? i.minecraft.includes('primeira pessoa') : v === 'b' ? i.blockbench : Object.keys(i.antes || {}).length));
  const L = D.itens.filter(ok), g = {}; for (const i of L) (g[i.categoria === 'Armas' ? 'Armas, ' + RACA[i.raca].toLowerCase() : i.categoria] ||= []).push(i);
  $('lista').replaceChildren(...Object.entries(g).map(([k, x]) => el('section', {}, el('h3', {}, k), el('div', {className: 'slots'}, ...x.map(i => { const b = el('button', {className: 'slot ' + limpa(i.raridade), type: 'button', title: i.nome, onclick: () => abrir(i.id), 'aria-label': i.nome, 'aria-pressed': item && i.id === item.id}, el('img', {src: i.icone, alt: ''})); b.dataset.id = i.id; return b; })))));
  if (!L.length) $('lista').append(el('p', {}, 'Nenhum item com esses filtros. '), botao('Limpar filtros', false, () => { for (const f of ['busca', 'fr', 'fc', 'fx', 'fv']) $(f).value = ''; listar(); }));
}
const opc = (s, t, o) => s.append(new Option(t, ''), ...o.map(([v, n]) => new Option(n, v)));
opc($('fr'), 'Raça', Object.entries(RACA)); opc($('fc'), 'Categoria', [...new Set(D.itens.map(i => i.categoria))].map(c => [c, c])); opc($('fx'), 'Raridade', Object.entries(RAR));
for (const f of ['busca', 'fr', 'fc', 'fx', 'fv']) $(f).oninput = listar;
/* ---- câmera ---- */
const dedos = new Map(); let dist = 0;
cv.onpointerdown = e => { cv.setPointerCapture(e.pointerId); dedos.set(e.pointerId, [e.clientX, e.clientY]); dist = 0; };
cv.onpointerup = cv.onpointercancel = e => { dedos.delete(e.pointerId); dist = 0; };
cv.onpointermove = e => { const a = dedos.get(e.pointerId); if (!a) return; const dx = e.clientX - a[0], dy = e.clientY - a[1]; dedos.set(e.pointerId, [e.clientX, e.clientY]);
  if (dedos.size > 1) { const [p, q] = [...dedos.values()], n = Math.hypot(p[0] - q[0], p[1] - q[1]); if (dist) zoom = Math.min(6, Math.max(.4, zoom * n / dist)); dist = n; }
  else if (e.shiftKey || e.buttons & 4) pan = [pan[0] + dx / cv.clientHeight * 2 / zoom, pan[1] - dy / cv.clientHeight * 2 / zoom]; else { yaw += dx * .5; pitch = Math.max(-89, Math.min(89, pitch + dy * .5)); } sujo = true; };
cv.addEventListener('wheel', e => { e.preventDefault(); zoom = Math.min(6, Math.max(.4, zoom * Math.exp(-e.deltaY * .0012))); sujo = true; }, {passive: false});
cv.onkeydown = e => { const k = {ArrowLeft: [-10, 0], ArrowRight: [10, 0], ArrowUp: [0, -8], ArrowDown: [0, 8]}[e.key]; if (k) { yaw += k[0]; pitch = Math.max(-89, Math.min(89, pitch + k[1])); } else if (e.key === '+' || e.key === '=') zoom = Math.min(6, zoom * 1.2); else if (e.key === '-') zoom = Math.max(.4, zoom / 1.2); else return; e.preventDefault(); sujo = true; };
new ResizeObserver(() => sujo = true).observe(cv); addEventListener('hashchange', () => abrir(location.hash.slice(1)));
listar(); abrir(location.hash.slice(1) || 'humano_espada_legado');
if (gl) requestAnimationFrame(quadro); else $('sub').textContent = 'Este navegador está sem WebGL. As fichas funcionam; para ver em 3D, abra em um navegador com aceleração gráfica.';

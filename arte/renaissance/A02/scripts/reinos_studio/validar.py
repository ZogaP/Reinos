"""Validação sobre os ARQUIVOS exportados: geometria, UV, texturas, z-fighting, conexão, limites."""
import json, math
from pathlib import Path
import numpy as np
from PIL import Image
from .nucleo import rot, BASE

def _els(j):
    for e in j['elements']:
        a, b = np.array(e['from'], float), np.array(e['to'], float); R = np.eye(3); o = (a + b) / 2
        if 'rotation' in e:
            r = e['rotation']; o = np.array(r['origin'], float)
            R = rot(*[r['angle'] if x == r['axis'] else 0 for x in 'xyz']) if 'axis' in r else rot(r['x'], r['y'], r['z'])
        yield e, o + R @ ((a + b) / 2 - o), b - a, R

def _toca(A, B, folga=.05):
    """SAT entre duas caixas orientadas."""
    (c1, d1, R1), (c2, d2, R2) = A, B; t = c2 - c1
    eixos = [R1[:, i] for i in range(3)] + [R2[:, i] for i in range(3)] + [np.cross(R1[:, i], R2[:, k]) for i in range(3) for k in range(3)]
    for x in eixos:
        n = np.linalg.norm(x)
        if n < 1e-6: continue
        x = x / n
        if abs(t @ x) > np.abs(R1.T @ x) @ d1 / 2 + np.abs(R2.T @ x) @ d2 / 2 + folga: return False
    return True

def soltos(j):
    """Nomes dos elementos que não tocam o corpo principal."""
    E = list(_els(j)); C = [(c, d, R) for _, c, d, R in E]; vis, fila = {0}, [0]
    while fila:
        a = fila.pop()
        for b in range(len(C)):
            if b not in vis and _toca(C[a], C[b]): vis.add(b); fila.append(b)
    return [E[i][0]['name'] for i in range(len(C)) if i not in vis]

def validar(jp, tp, max_el=60, conexao=True):
    erros, avisos = [], []
    j = json.load(open(jp, encoding='utf8')); im = np.array(Image.open(tp).convert('RGBA')); T = im.shape[0]
    if im.shape[0] != im.shape[1] or T & (T - 1): erros.append(f'textura {im.shape[:2]} não é quadrada em potência de 2')
    E = list(_els(j)); dens = []
    if len(E) > max_el: avisos.append(f'{len(E)} elementos (orçamento {max_el})')
    F = []
    for e, c, d, R in E:
        n = e['name']
        if min(e['from'] + e['to']) < -16 or max(e['from'] + e['to']) > 32: erros.append(f'{n}: fora de -16..32')
        if not e['faces']: erros.append(f'{n}: sem faces')
        for f, q in e['faces'].items():
            u = [v * T / 16 for v in q['uv']]
            if min(u) < -1e-3 or max(u) > T + 1e-3: erros.append(f'{n}.{f}: UV fora do atlas'); continue
            w, h = {'n': (d[0], d[1]), 's': (d[0], d[1]), 'e': (d[2], d[1]), 'w': (d[2], d[1]), 'u': (d[0], d[2]), 'd': (d[0], d[2])}[f[0]]
            if w > 0 and h > 0: dens += [abs(u[2] - u[0]) / w, abs(u[3] - u[1]) / h]
            r = im[int(u[1]):max(int(u[1]) + 1, math.ceil(u[3] - 1e-3)), int(u[0]):max(int(u[0]) + 1, math.ceil(u[2] - 1e-3))]
            if r.size == 0 or r[..., 3].max() == 0: erros.append(f'{n}.{f}: aponta para área vazia')
            o, U, V, N = (np.array(k, float) for k in BASE[f]); F.append((n, f, c + R @ (o * d / 2), R @ (U * d), R @ (V * d), R @ N))
    # faces coplanares sobrepostas e voltadas para o mesmo lado
    zf = 0
    for i in range(len(F)):
        n1, f1, O1, U1, V1, N1 = F[i]; k = np.linspace(.1, .9, 6); P = (O1 + k[:, None, None] * U1 + k[None, :, None] * V1).reshape(-1, 3)
        for n2, f2, O2, U2, V2, N2 in F[i + 1:]:
            if n1 == n2 and f1 == f2 and np.allclose(O1, O2): continue
            if N1 @ N2 > .9995 and abs((O2 - O1) @ N1) < .006:
                D = P - O2; s = D @ U2 / (U2 @ U2); t = D @ V2 / (V2 @ V2)
                if ((s > .02) & (s < .98) & (t > .02) & (t < .98)).mean() > .08: zf += 1; avisos.append(f'faces coplanares: {n1}.{f1} x {n2}.{f2}')
    solto = soltos(j) if conexao else []
    if solto: erros.append('elementos desconectados: ' + ', '.join(solto))
    if dens and (min(dens) < .98 or max(dens) > 1.02): avisos.append(f'densidade de texel {min(dens):.2f}..{max(dens):.2f}')
    for k, v in j.get('display', {}).items():
        if any(abs(x) > 80 for x in v.get('translation', [])) or any(x > 4 for x in v.get('scale', [])): erros.append(f'display {k} acima do limite do cliente')
    lo, hi = np.array(j['elements'][0]['from']), np.array(j['elements'][0]['to'])
    return {'ok': not erros, 'erros': erros, 'avisos': avisos, 'elementos': len(E), 'faces': len(F), 'rotacionados': sum(1 for e, *_ in E if 'rotation' in e), 'textura': T, 'coplanares': zf,
            'cores': int(len(np.unique(im[im[..., 3] > 0].reshape(-1, 4), axis=0)))}

"""Transformações de exibição. O ponto de pegada do modelo é levado ao mesmo ponto da mão usado pelos itens vanilla."""
import math
import numpy as np

def Rxyz(rx, ry, rz):
    """Quaternion rotationXYZ do cliente: Rx·Ry·Rz (Z aplicado primeiro)."""
    a, b, c = (math.radians(v) for v in (rx, ry, rz))
    X = np.array([[1, 0, 0], [0, math.cos(a), -math.sin(a)], [0, math.sin(a), math.cos(a)]])
    Y = np.array([[math.cos(b), 0, math.sin(b)], [0, 1, 0], [-math.sin(b), 0, math.cos(b)]])
    Z = np.array([[math.cos(c), -math.sin(c), 0], [math.sin(c), math.cos(c), 0], [0, 0, 1]])
    return X @ Y @ Z

# pose vanilla: rotação, translação, escala, ponto de pegada no sprite (relativo ao centro)
VAN = {
    'arma': {'tp': ((0, -90, 55), (0, 4, .5), .85, (-4, -4, 0)), 'fp': ((0, -90, 25), (1.13, 3.2, 1.13), .68, (-4, -4, 0))},
    'arco': {'tp': ((-80, 260, -40), (-1, -2, 2.5), .9, (-3, 2.5, 0)), 'fp': ((0, -90, 25), (1.13, 3.2, 1.13), .68, (-3, 2.5, 0))},
}
FAM = {  # família: (vanilla, pegada, giro Z extra, escala 3ª, escala 1ª)
    'espada': ('arma', (8, -3, 8), -45, .5, .34), 'adaga': ('arma', (8, 1, 8), -45, .5, .38),
    'picareta_martelo': ('arma', (8, -4, 8), -45, .54, .36), 'picareta': ('arma', (8, -4, 8), -45, .54, .36),
    'machado': ('arma', (8, -4, 8), -45, .54, .36), 'martelo': ('arma', (8, -4, 8), -45, .54, .36),
    'lanca': ('arma', (8, 1, 8), -45, .62, .4), 'tridente': ('arma', (8, 1, 8), -45, .6, .4), 'cajado': ('arma', (8, 1, 8), -45, .6, .4),
    'arco': ('arco', (4, 8, 8), -45, .6, .36),
}

EM_PE = ('tridente', 'lanca', 'cajado')
GIRO_PE = -74  # 3ª pessoa, quase vertical (A02). A A03 usa -10: em pé, a ponta passa na frente do rosto quando o corpo gira

def _alvo(v):
    r, t, s, g = v
    return np.array(t) + Rxyz(*r) @ (s * np.array(g, float))

ESCUDO = {'': {'thirdperson_righthand': ((0, 90, 0), (10, 6, -4), 1), 'thirdperson_lefthand': ((0, 90, 0), (10, 6, 12), 1), 'firstperson_righthand': ((0, 180, 5), (-10, 1.75, -10), 1.25), 'firstperson_lefthand': ((0, 180, 5), (10, 0, -10), 1.25)},
          'bloqueando': {'thirdperson_righthand': ((45, 155, 0), (-3.49, 11, -2), 1), 'thirdperson_lefthand': ((45, 155, 0), (11.51, 7, 2.5), 1), 'firstperson_righthand': ((0, 180, -5), (-15, 3.25, -11), 1.25), 'firstperson_lefthand': ((0, 180, -5), (5, 5, -11), 1.25)}}

def _carga_1p(g, s):
    """Tridente carregado em 1ª pessoa: inverte a cadeia do cliente para a ponta mirar o centro da tela."""
    from .nucleo import rot
    C = rot(-55) @ rot(0, 35.3) @ rot(0, 0, -9.785); o = np.array([.06, .18, -.62]) + C @ np.array([0, 0, .2]); C = C @ np.diag([1, 1, 1.2]) @ rot(0, -45)
    alvo, y = np.array([.40, -.20, -.80]), np.array([-.30, .30, -1.]); y /= np.linalg.norm(y)
    z = np.array([0, 1., .35]); z -= y * (z @ y); z /= np.linalg.norm(z); T = np.stack([np.cross(y, z), y, z], 1)
    U, _, Vt = np.linalg.svd(np.linalg.inv(C) @ T); R = U @ Vt
    r = [math.degrees(math.atan2(-R[1, 2], R[2, 2])), math.degrees(math.asin(R[0, 2])), math.degrees(math.atan2(-R[0, 1], R[0, 0]))]
    return r, 16 * np.linalg.inv(C) @ (alvo - o)

ESC_1P = .82  # escudos maiores que o vanilla: reduzidos na 1ª pessoa, topo mantido abaixo da mira

def _escudo(uso):
    """O escudo vanilla é desenhado em torno da origem; o nosso, em torno de (8,8,8)."""
    d = {}
    for k, (r, t, s) in ESCUDO[uso or ''].items():
        q = r if 'right' in k else (r[0], -r[1], -r[2])
        t = np.array(t, float)
        if 'first' in k: t = t + (np.array([2.6 if 'right' in k else -2.6, .2, 0]) if not uso else np.array([.6 if 'right' in k else -.6, .2, 0])); s = ESC_1P
        v = t * ([1, 1, 1] if 'right' in k else [-1, 1, 1]) - Rxyz(*q) @ (s * np.full(3, 8.))
        if 'left' in k: v[0] *= -1
        d[k] = {'rotation': list(r), 'translation': [round(float(x), 3) for x in v], 'scale': [s] * 3}
    return d

def _pose(R, s, g, h):
    t = np.array(h) - Rxyz(*R) @ (s * (np.array(g, float) - 8))
    return {'rotation': [round(x, 2) for x in R], 'translation': [round(float(np.clip(x, -80, 80)), 3) for x in t], 'scale': [round(s, 3)] * 3}

def exibicao(m, uso=None):
    fam = m.meta['familia']; lo, hi = m.limites(); c = (lo + hi) / 2; ext = max(hi - lo)
    d = {}
    if fam == 'elmo':
        # contexto 'head' do cliente: escala 0,625. Nosso cubo de cabeça (10 un.) x 1,36 x 0,625 = 8,5 px, folga de 0,25 px por lado
        d['head'] = {'rotation': [0, 180, 0], 'translation': [0, 0, 0], 'scale': [1.36] * 3}
        for k in ('thirdperson_righthand', 'thirdperson_lefthand'): d[k] = {'rotation': [0, 0, 0], 'translation': [0, 3, 1], 'scale': [.5] * 3}
        for k in ('firstperson_righthand', 'firstperson_lefthand'): d[k] = {'rotation': [0, 200, 0], 'translation': [1.13, 3.2, 1.13], 'scale': [.6] * 3}
    elif fam == 'escudo':
        d.update(_escudo(uso))
    else:
        v, g, z, st, sf = FAM[fam]
        g = m.meta.get('pegada', g); st = m.meta.get('esc3', st); sf = m.meta.get('esc1', sf)
        for modo, s in (('tp', st), ('fp', sf)):
            r = list(VAN[v][modo][0]); h = _alvo(VAN[v][modo]); r[2] += z
            if fam in EM_PE: r[2] = GIRO_PE if modo == 'tp' else 6
            if uso == 'carregando': r = [0, 90, 145] if modo == 'tp' else [0, 90, 25]
            if uso == 'carregando' and modo == 'fp': r, h = _carga_1p(g, s)
            if m.meta.get('virada') in (True, modo): r = [r[0], r[1] + 180, -r[2]]  # meia-volta em torno do cabo: o fio olha para baixo, como nos machados do jogo
            if modo == 'fp': r[2] += m.meta.get('inclina1', 0)  # lâmina curva virada: inclina para a frente, senão a ponta sai da tela
            nome = {'tp': 'thirdperson', 'fp': 'firstperson'}[modo]
            d[nome + '_righthand'] = _pose(r, s, g, h)
            l = [r[0], -r[1], -r[2]]
            d[nome + '_lefthand'] = {**d[nome + '_righthand'], 'rotation': l}
            # mão esquerda: resolve a translação com a rotação espelhada que o cliente aplica
            gx = np.array(g, float) - 8
            t = np.array([-h[0], h[1], h[2]]) - Rxyz(r[0], r[1], r[2]) @ (s * gx)
            d[nome + '_lefthand']['translation'] = [round(float(-t[0]), 3), round(float(t[1]), 3), round(float(t[2]), 3)]
    s = 15.2 / ext
    centro = lambda R, s_: [round(float(x), 3) for x in -(Rxyz(*R) @ (s_ * (c - 8)))]
    diag = fam not in ('escudo', 'elmo')
    rg = [0, 0, -45] if diag else [12, -20, 0]
    sg = min(s * 1.28, .62) if diag else s * .92
    d['gui'] = {'rotation': rg, 'translation': centro(rg, sg), 'scale': [round(sg, 3)] * 3}
    d['fixed'] = {'rotation': [0, 180, -45 if diag else 0], 'translation': centro([0, 180, -45 if diag else 0], sg), 'scale': [round(sg, 3)] * 3}
    d['ground'] = {'rotation': [0, 0, -45 if diag else 0], 'translation': [a + b for a, b in zip(centro([0, 0, -45 if diag else 0], .34), (0, 3, 0))], 'scale': [.34] * 3}
    return d

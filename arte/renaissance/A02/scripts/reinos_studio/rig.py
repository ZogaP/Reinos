"""Animação do rig: reproduz em Python a matemática de Esqueleto.java e gera as chaves de idle/andar/atacar do .bbmodel."""
import math
import numpy as np
from .nucleo import rot

def pose(papel, seg, fase, amp, t, atacando):
    """(rx, ry, rz) em radianos, iguais às do switch de papéis em Esqueleto.posar."""
    s, a, rx, ry, rz = math.sin(fase), amp * .8, 0, 0, 0
    if papel in ('perna_fe', 'perna_td'): rx = s * a
    elif papel in ('perna_fd', 'perna_te'): rx = -s * a
    elif papel == 'braco_e': rx = -1.35 + math.sin(t * .5) * .15 if atacando else -s * a * .8
    elif papel == 'braco_d': rx = -1.35 - math.sin(t * .5) * .15 if atacando else s * a * .8
    elif papel == 'cabeca': rx = math.sin(t * .05) * .03
    elif papel == 'cauda': ry, rx = math.sin(t * .12) * .28, -.12 - a * .1
    elif papel == 'mandibula': rx = -abs(math.sin(t * .5)) * .35 if atacando else 0
    elif papel == 'segmento': rz, rx = math.sin(t * .1 + seg * .9) * .1, math.cos(t * .08 + seg) * .08
    return rx, ry, rz

def recolher(u):
    """Defesa do caracol (só arte): a cabeça entra na concha, espera e volta."""
    k = min(1, max(0, min(u / .25, (1 - u) / .35))); k = k * k * (3 - 2 * k); return [0, -.6 * k, -9 * k]

def matrizes(m, fase=0, amp=0, t=0, atacando=False, rec=None):
    M, seg = {}, 0
    for o in m.ossos:
        rx, ry, rz = pose(o.papel, seg, fase, amp, t, atacando); seg += o.papel == 'segmento'
        R = rot(0, math.degrees(ry), 0) @ rot(math.degrees(rx), 0, 0) @ rot(0, 0, math.degrees(rz)); pv = np.array(o.pivo)
        L = np.eye(4); L[:3, :3] = R; L[:3, 3] = pv - R @ pv + (recolher(rec) if rec is not None and o.papel == 'cabeca' else 0)
        M[o.nome] = (M[o.pai] @ L) if o.pai else L
    return M

def animar(m):
    """Três animações em laço perfeito, amostradas da mesma matemática (graus, ordem do Blockbench)."""
    def faixa(nome, dur, f, n=8):
        A = {}; seg = 0
        for o in m.ossos:
            K = [(round(dur * i / n, 4), [round(math.degrees(v), 3) for v in pose(o.papel, seg, *f(i / n))]) for i in range(n + 1)]; seg += o.papel == 'segmento'
            if any(abs(x) > 1e-3 for _, v in K for x in v): A[o.nome] = {'rotation': K}
        m.animacoes[nome] = {'dur': dur, 'ossos': A}
    P = 2 * math.pi
    # t escolhido para fechar o ciclo do termo mais visível de cada animação
    faixa('idle', 2.6, lambda u: (0, 0, u * P / .12, False)); faixa('andar', .9, lambda u: (u * P, 1, u * P / .12, False))
    if m.meta.get('passivo'): m.animacoes['recolher'] = {'dur': 2.4, 'ossos': {'cabeca': {'position': [(round(2.4 * i / 12, 4), [round(float(v), 3) + 0.0 for v in recolher(i / 12)]) for i in range(13)]}}}
    else: faixa('atacar', .63, lambda u: (0, 0, u * P / .5, True))
    return m

def catalogo(m):
    return [{'nome': o.nome, 'pivo': o.pivo, 'pai': o.pai, 'papel': o.papel, 'rot': [0, 0, 0], 'fator': 1.0} for o in m.ossos]

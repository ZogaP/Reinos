"""Figuras da Art Bible, renderizadas dos arquivos exportados (nada desenhado à parte)."""
import json
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw
from . import bichos as Z, galeria as Y, render as R, rig as G
from .nucleo import Modelo
from .paleta import RAMPAS

LINHAS = {'humano': ['humano_adaga_batedor', 'humano_espada_milicia', 'humano_espada_cavaleiro', 'humano_espada_legado', 'humano_lanca_vigia', 'humano_machado_estandarte', 'humano_martelo_juramento', 'humano_escudo_guarnicao'],
 'anao': ['anao_picareta_mineiro', 'anao_picareta_martelo_aprendiz', 'anao_picareta_martelo_veio', 'anao_picareta_martelo_forja', 'anao_machado_quebra_rocha', 'anao_martelo_salao', 'anao_escudo_bastiao'],
 'elfo': ['elfo_adaga_espinho', 'elfo_espada_folha_prata', 'elfo_arco_galho', 'elfo_arco_luar', 'elfo_arco_madeira_viva', 'elfo_lanca_alvorada', 'elfo_cajado_raiz'],
 'tritao': ['tritao_espada_coral', 'tritao_lanca_baixio', 'tritao_tridente_pescador', 'tritao_tridente_coral', 'tritao_tridente_mares', 'tritao_cajado_correnteza', 'tritao_escudo_concha']}
RARIDADE = {'espada': ['humano_espada_milicia', 'humano_espada_cavaleiro', 'humano_espada_legado'], 'picareta': ['anao_picareta_martelo_aprendiz', 'anao_picareta_martelo_veio', 'anao_picareta_martelo_forja'],
 'arco': ['elfo_arco_galho', 'elfo_arco_luar', 'elfo_arco_madeira_viva'], 'tridente': ['tritao_tridente_pescador', 'tritao_tridente_coral', 'tritao_tridente_mares']}
COMP = {'espada': ('weapon_sword', 'humano_espada_legado'), 'martelo': ('tool_hammer', 'anao_martelo_salao'), 'cajado': ('weapon_staff', 'elfo_cajado_raiz'), 'lanca': ('weapon_spear', 'humano_lanca_vigia')}
MAT = ['aco', 'ferro', 'bronze', 'ouro', 'prata', 'mare', 'couro', 'carvalho', 'ancestral', 'casca', 'pano_azul', 'pedra', 'basalto', 'musgo', 'folha', 'coral', 'concha', 'perola', 'safira', 'rubi', 'cristal', 'brasa']

def _q(A, i): return R.carregar(A / 'models' / f'{i}.json', A / 'textures' / f'{i}.png')
def _r(q, tam, yaw=-30, pit=16, **k): return R.desenhar(q, tam, R.camera(yaw, pit), ss=2, **{'persp': .006, **k}).convert('RGBA')

def _linha(a):
    """Alinhamento em escala única: 9 px por texel, base comum."""
    A, nome, ids, esc, yaw = a; I = []
    for i in ids:
        im = _r(_q(A, i), (520, 560), yaw, 12, persp=0, escala=esc); I.append(im.crop(im.getbbox()))
    H = max(i.height for i in I); S = Image.new('RGBA', (sum(i.width for i in I) + 46 * (len(I) - 1), H))
    x = 0
    for i in I: S.alpha_composite(i, (x, H - i.height)); x += i.width + 46
    S.save(A / 'art-bible/img' / f'{nome}.png'); return nome

def _silhuetas(A):
    I = []
    for r, ids in LINHAS.items():
        for i in ids:
            im = Image.open(A / 'icons' / f'{i}.png').convert('RGBA'); a = im.getchannel('A').point(lambda v: 255 if v > 90 else 0)
            s = Image.new('RGBA', im.size); s.paste((18, 24, 32, 255), (0, 0), a); I.append((im, s))
    for n, k in (('sprites', 0), ('silhuetas', 1)):
        S = Image.new('RGBA', (15 * 34, 2 * 34))
        for j, p in enumerate(I): S.alpha_composite(p[k], (j % 15 * 34 + 1, j // 15 * 34 + 1))
        S.resize((S.width * 3, S.height * 3), 0).save(A / 'art-bible/img' / f'{n}.png')
    return 'silhuetas'

class _Cru:
    def quads(s, k, q): return q
    def textura(s, k, a): return None

def _comparar(a):
    A, nome, velho, novo = a; V = Y.antigos(_Cru(), A.parent).get(velho, {})
    for ver, P in V.items(): _r([q for p in P for q in p[0]], (420, 560)).save(A / 'art-bible/img' / f'comp_{nome}_{ver}.png')
    _r(_q(A, novo), (420, 560)).save(A / 'art-bible/img' / f'comp_{nome}_A02.png'); return nome, list(V)

def _materiais(A):
    for n in MAT:
        m = Modelo('mat_' + n); m.caixa('cubo', (2, 2, 2), (14, 14, 14), n); m.fechar()
        from . import exportar as X
        _r(R.quads_mc(X.mcjson(m, 'x:x'), m.tex), (180, 180), -35, 24, persp=0).save(A / 'art-bible/img' / f'mat_{n}.png')
    return 'materiais'

def _tira(a):
    A, i, anim, n = a; f = Z.ITENS[i]; m = Z.fazer(f); fn = Z.MEDIDA[anim][1]; I = []
    for u in range(n):
        I.append(R.desenhar(Z.quads(m, **Z._kw(fn(u / n))), (300, 300), R.camera(-38, 14), foco=(0, m.limites()[1][1] / 2, 0), escala=300 / (m.limites()[1] - m.limites()[0]).max() * .72, ss=2).convert('RGBA'))
    S = Image.new('RGBA', (300 * n, 300))
    for k, im in enumerate(I): S.alpha_composite(im, (300 * k, 0))
    S.save(A / 'art-bible/img' / f'tira_{f.__name__}_{anim}.png'); return f.__name__, anim

def _atlas(A):
    t = Image.open(A / 'textures/humano_espada_legado.png').convert('RGBA'); t = t.crop(t.getbbox()); t.resize((t.width * 8, t.height * 8), 0).save(A / 'art-bible/img/atlas_legado.png')
    j = _q(A, 'humano_espada_legado'); R.desenhar(j, (640, 520), R.camera(-28, 14), foco=(8, 6, 8), escala=20, persp=.004, ss=2).convert('RGBA').save(A / 'art-bible/img/detalhe_legado.png')
    return 'atlas'

def _faz(t): return t[0](t[1])
def gerar(A):
    (A / 'art-bible/img').mkdir(parents=True, exist_ok=True)
    T = [(_linha, (A, 'linha_' + r, ids, 8, -30)) for r, ids in LINHAS.items()] + [(_linha, (A, 'raridade_' + r, ids, 9, -30)) for r, ids in RARIDADE.items()]
    T += [(_comparar, (A, n, v, k)) for n, (v, k) in COMP.items()] + [(_silhuetas, A), (_materiais, A), (_atlas, A)]
    T += [(_tira, (A, i, an, 6)) for i, f in enumerate(Z.ITENS) for an in (('andar', 'atacar') if f.__name__ != 'caracol_musgo' else ('andar', 'recolher'))]
    with ProcessPoolExecutor(8) as ex: return list(ex.map(_faz, T))

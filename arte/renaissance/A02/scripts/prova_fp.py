"""Simula a primeira pessoa do cliente (campo de visão da mão 70°). uso: prova_fp.py saida.png modelo[:uso] ..."""
import json, sys; sys.path.insert(0, '.')
import numpy as np
from PIL import Image
from reinos_studio import render as R
from reinos_studio.nucleo import rot
from reinos_studio.exibicao import Rxyz
from reinos_studio.boneco import _t, _r, _s
W, H = 582, 327
def ver(d, j, t, uso=''):
    M = _t(.56, -.52, -.72)
    if uso == 'tridente': M = M @ _t(-.5, .7, .1) @ _r(rot(-55)) @ _r(rot(0, 35.3)) @ _r(rot(0, 0, -9.785)) @ _t(0, 0, .2) @ _s((1, 1, 1.2)) @ _r(rot(0, -45))
    M = M @ _t(*[x / 16 for x in d['translation']]) @ _r(Rxyz(*d['rotation'])) @ _s([x / 16 for x in d['scale']]) @ _t(-8, -8, -8)
    q = R.quads_mc(j, t, M); q = [x for x in q if min((x[0] + a * x[1] + b * x[2])[2] * -1 for a in (0, 1) for b in (0, 1)) > .05]
    return R.desenhar(q, (W, H), np.eye(3), foco=(0, 0, -1), escala=H / 2 / np.tan(np.radians(35)), persp=1, ss=1, fundo=('8fb4e8', '5c8a3a')).convert('RGB')
def carregar(i, tex=None): return json.load(open(f'../models/{i}.json', encoding='utf8')), np.array(Image.open(f'../textures/{tex or i}.png').convert('RGBA'))
if __name__ == '__main__':
    L = []
    for a in sys.argv[2:]:
        i, _, u = a.partition(':'); j, t = carregar(i, i.replace('_carregando', '').replace('_bloqueando', '')); L.append(ver(j['display']['firstperson_righthand'], j, t, u))
    o = Image.new('RGB', (W * 3, H * ((len(L) + 2) // 3)))
    for k, im in enumerate(L): o.paste(im, (W * (k % 3), H * (k // 3)))
    o.save(sys.argv[1])

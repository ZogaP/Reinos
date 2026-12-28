"""Folhas para aprovação: python folha_provas.py <pasta>. Antes e depois com a arma racial, variações e encaixe do equipamento."""
import sys
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path
import numpy as np
from PIL import Image
import visor as V, gerar_skins as G
sys.path.insert(0, str(V.RAIZ / 'scripts'))
import aplicar_renaissance as AP  # noqa: E402  (só funções; nada é gravado)
NOMES = {'draconiano': 'Draconiano', 'orc': 'Orc', 'fada': 'Fada'}
VISTAS = ((205, 9), (30, 9), (270, 6))


def antes(r, s, v=1): return V.do_pack(f'assets/reinos/textures/entity/raca/reinos_{r}_{s}_v0{v}.png')


def fila(k, s, r, tam=(260, 400), **o):
    q = V.boneco(k, s == 'f', f'armas/{r}_3', **o); return V.lado([V.foto(q, y, tam, 10.4, p) for y, p in VISTAS])


def antes_depois(r):
    L = [V.lado([V.titulo(fila(k, s, r), f'{NOMES[r]} · {"masculino" if s == "m" else "feminino"} · {t}', 20) for t, k in (('antes', antes(r, s)), ('depois', G.skin(r, s, 0)))], 10) for s in 'mf']
    return r, V.pilha(L, 6)


def variacoes(r):
    fs = []
    for s in 'mf':
        for v in range(4): fs.append(V.titulo(V.foto(V.boneco(G.skin(r, s, v), s == 'f'), 205, (190, 330), 8.6), f'{s.upper()} v0{v + 1}', 16))
    return r, V.titulo(V.lado(fs, 2), NOMES[r], 20)


def vestida(r, s, of):
    f = next(p for p in (AP.FONTE, AP.A03) if (p / f'roupas/roupa_{of}.png').exists())
    im = Image.fromarray(G.skin(r, s, 0)); p = Image.open(f / f'roupas/roupa_{of}.png').convert('RGBA'); p = AP.braco_fino(p) if s == 'f' else p
    im.paste(p, (0, 0), p.getchannel('A').point(lambda a: 255 if a else 0)); return np.array(im)


def encaixe(r):
    ac = {'draconiano': 'chifres_draconiano', 'orc': 'presas_orc', 'fada': 'halo_fada'}[r]; fs = []
    for s in 'mf':
        k = G.skin(r, s, 0); f = s == 'f'
        casos = [('acessório', V.boneco(k, f, cabeca='acessorios/' + ac)), ('escudo', V.boneco(k, f, f'armas/{r}_2', f'visual/{r}_escudo')),
                 ('ferreiro', V.boneco(vestida(r, s, 'ferreiro'), f, cabeca='acessorios/' + ac)), ('coletor', V.boneco(vestida(r, s, 'coletor'), f, cabeca='acessorios/' + ac)),
                 ('guarda', V.boneco(k, f, None, f'visual/{r}_escudo', 'acessorios/' + ac, 'guarda')), ('elite + elmo', V.boneco(k, f, None, f'visual/{r}_escudo', 'visual/humano_elmo_guarda_real', 'guarda_elite'))]
        fs.append(V.lado([V.titulo(V.pilha([V.foto(q, y, (230, 330), 8.4) for y in (205, 30)]), f'{s.upper()} {n}', 16) for n, q in casos], 2))
    return r, V.titulo(V.lado(fs, 8), NOMES[r], 20)


if __name__ == '__main__':
    p = Path(sys.argv[1]); p.mkdir(parents=True, exist_ok=True)
    with ProcessPoolExecutor(8) as ex:
        T = {f.__name__: [ex.submit(f, r) for r in NOMES] for f in (antes_depois, variacoes, encaixe)}
        for n, L in T.items():
            ims = [x.result()[1] for x in L]
            if n == 'antes_depois':
                for r, i in zip(NOMES, ims): i.save(p / f'antes_depois_{r}.jpg', quality=92)
            V.pilha(ims, 14).save(p / f'{n}.jpg', quality=90)

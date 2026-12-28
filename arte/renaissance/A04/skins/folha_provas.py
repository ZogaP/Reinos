"""Folhas do PR, lidas dos packs prontos: python folha_provas.py <pasta> <pack antigo.zip> [folha ...]
O pack antigo sai de `git show 8058ccf:src/main/resources/REINOS-pack.zip`, o último antes da A04."""
import functools, io, os, sys, zipfile
os.environ.setdefault('OPENBLAS_NUM_THREADS', '1')  # muitos processos com BLAS cheio esgotam a memória
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path
import numpy as np
from PIL import Image
import visor as V
from folha_atual import RACAS
import racas5

OFICIOS = ('lenhador', 'fazendeiro', 'minerador', 'cacador', 'ferreiro', 'coletor', 'mercador')
ACESSORIOS = {'anao': 'barba_anao', 'tritao': 'barbatanas_tritao', 'draconiano': 'chifres_draconiano', 'meio_gigante': 'faixa_meio_gigante', 'mumia': 'faixas_mumia', 'morto_vivo': 'flecha_morto_vivo', 'vampiro': 'gola_vampiro',
              'fada': 'halo_fada', 'elfo': 'orelhas_elfo', 'elfo_sombrio': 'orelhas_elfo_sombrio', 'goblin': 'orelhas_goblin', 'licantropo': 'orelhas_licantropo', 'orc': 'presas_orc', 'gnomo': 'touca_gnomo'}
ESCUDOS = {'humano': 'humano_escudo_guarnicao', 'anao': 'anao_escudo_bastiao', 'tritao': 'tritao_escudo_concha'}
T = 'assets/reinos/textures/entity/'


@functools.lru_cache(None)
def velho(): return zipfile.ZipFile(sys.argv[2] if len(sys.argv) > 2 else os.environ['PACK_ANTIGO'])
def antiga(n): return np.array(Image.open(io.BytesIO(velho().read(f'{T}raca/reinos_{n}.png'))).convert('RGBA'))
def nova(n, d='raca'): return V.do_pack(f'{T}{d}/reinos_{n}.png')
def nome(r): return r.replace('_', ' ').capitalize()
def acessorio(r): return 'acessorios/' + ACESSORIOS[r] if r in ACESSORIOS else None


def antes_depois(r):
    fs = []
    for s in 'mf':
        for t, k in (('antes', antiga), ('depois', nova)):
            q = V.boneco(k(f'{r}_{s}_v01'), s == 'f', f'armas/{r}_3'); fs.append(V.titulo(V.lado([V.foto(q, y, (150, 235), 6.1, 9) for y in (205, 30)]), f'{nome(r)} {s.upper()} · {t}', 14))
    return V.lado(fs, 3)


def reis(r):
    fs = []
    for t, k in (('antes', antiga), ('depois', nova)):
        q = V.boneco(k('rei_' + r), cabeca='acessorios/coroa_real'); fs.append(V.titulo(V.lado([V.foto(q, y, (150, 245), 6.1, 9) for y in (205, 30)]), f'Rei {nome(r)} · {t}', 14))
    return V.lado(fs, 3)


def especiais(n):
    return V.lado([V.titulo(V.lado([V.foto(V.boneco(k(n), '_f_' in n), y, (150, 235), 6.1, 9) for y in (205, 30)]), f'{n} · {t}', 14) for t, k in (('antes', antiga), ('depois', nova))], 3)


def variacoes(r):
    n = [f'{r}_{s}_{v}' for s in 'mf' for v in ('v01', 'v02', 'v03', 'v04', 'anciao') if v != 'anciao' or r not in ('mumia', 'vampiro')]
    return V.lado([V.titulo(V.foto(V.boneco(nova(i), '_f_' in i), 205, (140, 230), 6), i[len(r) + 1:], 13) for i in n], 2)


def roupas(r):
    fs = []
    for s in 'mf':
        for o in OFICIOS:
            q = V.boneco(nova(f'{r}_{s}_v01_{o}', 'oficio'), s == 'f', cabeca=acessorio(r)); fs.append(V.titulo(V.pilha([V.foto(q, y, (120, 196), 5.1) for y in (205, 30)]), o[:9], 12))
    return V.titulo(V.lado(fs, 2), nome(r), 15)


def equipamento(r):
    fs = []
    for s in 'mf':
        k = nova(f'{r}_{s}_v01'); f = s == 'f'; e = 'visual/' + ESCUDOS.get(r, r + '_escudo')
        casos = [('acessório', V.boneco(k, f, cabeca=acessorio(r))), ('arma e escudo', V.boneco(k, f, f'armas/{r}_2', e)), ('guarda', V.boneco(k, f, f'armas/{r}_1', e, acessorio(r), 'guarda')), ('elite', V.boneco(k, f, None, e, 'visual/humano_elmo_guarda_real' if r == 'humano' else acessorio(r), 'guarda_elite'))]
        fs += [V.titulo(V.lado([V.foto(q, y, (120, 196), 5.1) for y in (205, 30)]), f'{s.upper()} {n}', 12) for n, q in casos]
    return V.titulo(V.lado(fs, 2), nome(r), 15)


FOLHAS = {'antes_depois': (antes_depois, RACAS, 2), 'reis': (reis, RACAS, 3), 'variacoes': (variacoes, RACAS, 1), 'roupas': (roupas, RACAS, 1), 'equipamento': (equipamento, RACAS, 1),
          'especiais': (especiais, list(racas5.ESPECIAIS) + [f'licantropo_{s}_fera_v0{v}' for s in 'mf' for v in (1, 2)], 3)}

if __name__ == '__main__':
    p = Path(sys.argv[1]); p.mkdir(parents=True, exist_ok=True); os.environ['PACK_ANTIGO'] = sys.argv[2]
    with ProcessPoolExecutor(6) as ex:
        for n in sys.argv[3:] or FOLHAS:
            f, L, c = FOLHAS[n]; q = list(ex.map(f, L)); V.pilha([V.lado(q[i:i + c], 8) for i in range(0, len(q), c)], 8).save(p / f'{n}.jpg', quality=88)

"""Gera as skins A04. Uso: python gerar_skins.py [--so raca ...] [--saida pasta]"""
import argparse, sys
from pathlib import Path
import visor  # noqa: F401  (liga ao estúdio da A02/A03)
import atelier as AT
import racas1
import racas2
import racas3
import racas4
import racas5
from PIL import Image

GRUPOS = (racas1, racas2, racas3, racas4)
DESENHOS = {k: v for g in GRUPOS for k, v in g.DESENHOS.items()}; VARIACOES = {k: v for g in GRUPOS for k, v in g.VARIACOES.items()}
ESCAMAS = {'draconiano': ('pele',)}


def skin(raca, sexo, v):
    mats, olho = VARIACOES[raca][v]
    return AT.Skin(mats, olho, sexo == 'f', ESCAMAS.get(raca, ())).montar(DESENHOS[raca][sexo])


def fera(sexo, v):
    mats, olho = racas3.FERAS[v]
    return AT.Skin(mats, olho, sexo == 'f').montar(racas3.FERA[sexo])


def nomes():
    """Os 236 nomes que o jogo já usa: nenhum a mais, nenhum a menos."""
    N = [f'{r}_{s}_v0{v + 1}' for r in DESENHOS for s in 'mf' for v in range(4)] + [f'licantropo_{s}_fera_v0{v + 1}' for s in 'mf' for v in range(4)]
    return N + [f'{r}_{s}_anciao' for r in racas5.ANCIOES for s in 'mf'] + [f'rei_{r}' for r in racas5.REIS] + list(racas5.ESPECIAIS)


def uma(n):
    if n.startswith('rei_'): return racas5.rei(n[4:])
    if n in racas5.ESPECIAIS: return racas5.especial(n)
    if n.endswith('_anciao'): r, s = n[:-7].rsplit('_', 1); return racas5.anciao(r, s)
    r, v = n.rsplit('_v0', 1); v = int(v) - 1
    if r.endswith('_fera'): return fera(r[-6], v)
    r, s = r.rsplit('_', 1); return skin(r, s, v)


def todas(so=None):
    return {f'reinos_{n}': uma(n) for n in nomes() if not so or any(r in n for r in so)}


if __name__ == '__main__':
    a = argparse.ArgumentParser(); a.add_argument('--so', nargs='*'); a.add_argument('--saida', default=str(Path(__file__).resolve().parent / 'png')); a = a.parse_args()
    T = todas(a.so); E = [e for n, i in T.items() for e in AT.conferir(i, n) if not ('saci' in n and 'perna_e' in e)]  # o saci tem uma perna só
    if E: sys.exit('\n'.join(E))
    p = Path(a.saida); p.mkdir(parents=True, exist_ok=True)
    for n, i in T.items(): Image.fromarray(i).save(p / f'{n}.png', optimize=True)
    print(len(T), 'skins')

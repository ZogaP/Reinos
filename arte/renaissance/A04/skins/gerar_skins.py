"""Gera as skins A04. Uso: python gerar_skins.py [--so raca ...] [--saida pasta]"""
import argparse, sys
from pathlib import Path
import visor  # noqa: F401  (liga ao estúdio da A02/A03)
import atelier as AT
import racas1
from PIL import Image

DESENHOS = {**racas1.DESENHOS}; VARIACOES = {**racas1.VARIACOES}
ESCAMAS = {'draconiano': ('pele',)}


def skin(raca, sexo, v):
    mats, olho = VARIACOES[raca][v]
    return AT.Skin(mats, olho, sexo == 'f', ESCAMAS.get(raca, ())).montar(DESENHOS[raca][sexo])


def todas(so=None):
    return {f'reinos_{r}_{s}_v0{v + 1}': skin(r, s, v) for r in DESENHOS if not so or r in so for s in 'mf' for v in range(4)}


if __name__ == '__main__':
    a = argparse.ArgumentParser(); a.add_argument('--so', nargs='*'); a.add_argument('--saida', default=str(Path(__file__).resolve().parent / 'png')); a = a.parse_args()
    T = todas(a.so); E = [e for n, i in T.items() for e in AT.conferir(i, n)]
    if E: sys.exit('\n'.join(E))
    p = Path(a.saida); p.mkdir(parents=True, exist_ok=True)
    for n, i in T.items(): Image.fromarray(i).save(p / f'{n}.png', optimize=True)
    print(len(T), 'skins')

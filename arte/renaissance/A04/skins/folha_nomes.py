"""Folha de skins prontas pelo nome: python folha_nomes.py <saida.jpg> <colunas> <nome sem reinos_> [...]. Mostra frente e costas."""
import os, sys
os.environ.setdefault("OPENBLAS_NUM_THREADS", "1")  # muitos processos com BLAS cheio esgotam a memória
from concurrent.futures import ProcessPoolExecutor
import visor as V, gerar_skins as G


def um(n):
    q = V.boneco(G.uma(n), '_f_' in n); q2 = V.lado([V.foto(q, y, (170, 300), 8, pitch=p) for y, p in ((206, 10), (28, 12))])
    return V.titulo(q2, n, 14)


if __name__ == '__main__':
    c = int(sys.argv[2])
    with ProcessPoolExecutor(6) as ex: q = list(ex.map(um, sys.argv[3:]))
    V.pilha([V.lado(q[i:i + c], 4) for i in range(0, len(q), c)], 4).save(sys.argv[1], quality=91)

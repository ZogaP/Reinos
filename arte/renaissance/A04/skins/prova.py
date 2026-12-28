"""Prova de várias raças numa folha: python prova.py <saida.jpg> <raça> [raça ...]. Homem e mulher, frente, três quartos e costas."""
import os, sys
os.environ.setdefault("OPENBLAS_NUM_THREADS", "1")  # muitos processos com BLAS cheio esgotam a memória
from concurrent.futures import ProcessPoolExecutor
import visor as V, gerar_skins as G


def raca(r):
    L = []
    for s in 'mf':
        q = V.boneco((G.fera(s, 0) if r == 'fera' else G.skin(r, s, 0)), s == 'f'); L.append(V.lado([V.foto(q, y, (190, 370), 9.8, pitch=p) for y, p in ((180, 4), (212, 14), (30, 12))]))
    return V.titulo(V.pilha(L, 2), r, 16)


if __name__ == '__main__':
    with ProcessPoolExecutor(6) as ex: q = list(ex.map(raca, sys.argv[2:]))
    n = 4 if len(q) > 3 else len(q); V.pilha([V.lado(q[i:i + n], 4) for i in range(0, len(q), n)], 4).save(sys.argv[1], quality=92)

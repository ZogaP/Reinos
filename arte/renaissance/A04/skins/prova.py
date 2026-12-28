"""Prova grande de uma raça: python prova.py <raca> <saida.jpg>"""
import sys
import visor as V, gerar_skins as G
r = sys.argv[1]; L = []
for s in 'mf':
    k = G.skin(r, s, 0); q = V.boneco(k, s == 'f')
    L.append(V.lado([V.foto(q, y, (300, 560), 15, pitch=p) for y, p in ((180, 4), (212, 14), (30, 12), (270, 4))]))
V.pilha(L, 4).save(sys.argv[2], quality=92)

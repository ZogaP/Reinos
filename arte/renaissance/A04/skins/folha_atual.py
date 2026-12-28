"""Folha das skins como estão no pack: python folha_atual.py <saida.jpg>. Uma linha por raça: homem e mulher, frente, costas e perfil."""
import sys
from concurrent.futures import ProcessPoolExecutor
import visor as V
RACAS = ('humano', 'anao', 'gnomo', 'elfo', 'elfo_sombrio', 'goblin', 'orc', 'meio_gigante', 'draconiano', 'morto_vivo', 'tritao', 'licantropo', 'fada', 'mumia', 'vampiro', 'saci', 'anansi', 'kitsune', 'valhalla', 'arboreo')


def quadro(r):
    fs = []
    for s in 'mf':
        q = V.boneco(V.do_pack(f'assets/reinos/textures/entity/raca/reinos_{r}_{s}_v01.png'), s == 'f')
        fs += [V.foto(q, y, (150, 262)) for y in V.VISTAS.values()]
    return V.titulo(V.lado(fs), r.replace('_', ' ').title(), 18)


if __name__ == '__main__':
    with ProcessPoolExecutor(8) as ex: q = list(ex.map(quadro, RACAS))
    V.lado([V.pilha(q[i::2], 6) for i in (0, 1)], 10).save(sys.argv[1], quality=90)

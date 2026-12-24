import sys, importlib; sys.path.insert(0, '.')
from PIL import Image
from reinos_studio import exportar as X, render as R, boneco as B, exibicao as D
SK = {'humano': 'humano_m_v01', 'anao': 'anao_m_v01', 'elfo': 'elfo_f_v01', 'tritao': 'tritao_m_v01'}
o = Image.new('RGBA', (330 * 6, 380 * 2)); i = 0
for c in ('humanos', 'anoes', 'elfos', 'tritoes'):
    for f in importlib.import_module('reinos_studio.colecao.' + c).ITENS[:3]:
        arco = c == 'elfos'
        m = f(2) if arco else f(); m.fechar(); j = X.mcjson(m, 'x', D.exibicao(m))
        q = B.jogador(f"../../../skins/reinos_{SK[m.meta['raca']]}.png", 'arco' if arco else 'segurar', (j, m.tex))
        o.paste(R.desenhar(q, (330, 380), R.camera(180 + 35 if not arco else 180 - 50, 12), foco=(1, 18, -3), escala=7.6 if not arco else 7.2, ss=2, fundo=('4a5a6c', '222831')), (330 * (i % 6), 380 * (i // 6))); i += 1
o.convert('RGB').save(sys.argv[1])

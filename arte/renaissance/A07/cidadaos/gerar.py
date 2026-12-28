"""Cidadãos A07: roupa do pescador e insígnias de experiência. Uso: python gerar.py [--previa arquivo.png]

A roupa segue o pipeline da A02/A03: uma camada transparente 64x64 que scripts/aplicar_renaissance.py veste em toda raça.
A insígnia é uma camada de equipamento 64x32, como a farda da guarda: três texturas servem às 20 raças e a todos os ofícios."""
import io, json, sys, zipfile
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw, ImageFont
AQUI = Path(__file__).resolve().parent; RAIZ = AQUI.parents[3]
sys.path.insert(0, str(AQUI.parents[1] / 'A03/equipamentos'))
import base  # noqa: E402,F401
from reinos_studio import armadura as AR, boneco as B, oficios as OF, render as R, exportar as X  # noqa: E402
V = ['....']
PESCADOR = dict(nome='Pescador', plugin=None, rampas=('ambar', 'pano_azul', 'pano_cru'),
    corpo=dict(frente=['DD....DD', '2DD..DD2', '2223d222', '3223c223', '3223c223', '3223d223', '3223c223', 'BBBBBBBB', '32231223', '2cc21cc2', '2bb21bb2', '11111111'],
               costas=['DDDDDDDD', '2DDDDDD2', '22233222', '32233223', '32233223', '32233223', '32222223', 'BBBBBBBB', '32222223', '22222222', '22211222', '11111111'],
               lado=['2222', '3223', '3223', '3223', '3223', '2222', '2222', 'BBBB', '2222', '2222', '2112', '1111']),
    braco=dict(frente=['3333', '3223', '3223', '2222', '2222', '1221', 'EDDE', 'CDDC'] + V * 4, lado=['3333', '3223', '3223', '2222', '2222', '1221', 'EDDE', 'CDDC'] + V * 4),
    perna=dict(frente=['cddc', 'cddc', 'cccc', 'bccb', 'bccb', 'DEED', 'bccb', 'bccb', 'bbbb', 'bbbb', 'abba', 'aaaa'], lado=['cddc', 'cccc', 'cccc', 'bccb', 'bccb', 'DEED', 'bbbb', 'bbbb', 'bbbb', 'abba', 'aaaa', 'aaaa']))
# A forma muda junto com a cor: uma faixa, duas faixas, faixas com gola e fecho.
_v = lambda n: V * n
_b = lambda *l: dict(frente=list(l), lado=list(l))
INSIGNIAS = {
    'aprendiz': dict(nome='Aprendiz', rampas=('pano_cru', 'couro', 'ferro'), partes=dict(braco=_b(*_v(3), '4554', *_v(8)))),
    'oficial': dict(nome='Oficial', rampas=('pano_azul', 'prata', 'ferro'), partes=dict(braco=_b(*_v(2), '4554', 'cddc', '4554', *_v(7)))),
    'mestre': dict(nome='Mestre', rampas=('pano_verm', 'ouro', 'ferro'), partes=dict(
        braco=_b(*_v(2), 'deed', '3443', 'deed', *_v(7)),
        corpo=dict(frente=['cddddddc', '3cd..dc3', '.3cddc3.', '..3ee3..', '...dd...'] + ['........'] * 7, costas=['cddddddc', '33333333'] + ['........'] * 10, lado=['cddc', '3333'] + _v(10)))),
}

def gerar():
    X.gravar(AQUI / 'roupa_pescador.png', X.png(OF.roupa(PESCADOR)))
    for k, o in INSIGNIAS.items(): X.gravar(AQUI / f'insignia_{k}.png', X.png(AR.camada(o['partes'], o['rampas'])))
    for k in INSIGNIAS: X.gravar(AQUI / f'insignia_{k}.json', json.dumps({'layers': {'humanoid': [{'texture': f'reinos:insignia_{k}'}]}}) + '\n')

def previa(saida):
    z = zipfile.ZipFile(RAIZ / 'src/main/resources/REINOS-pack.zip'); F = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', 14)
    ler = lambda n: np.array(Image.open(io.BytesIO(z.read(f'assets/reinos/textures/entity/{n}.png'))).convert('RGBA')); P = B.poses('segurar')
    def quadro(s, texto, ins=None, yaw=205):
        q = B.jogador(s, 'segurar', None)
        if ins: AR.vestir(q, P, np.array(Image.open(AQUI / f'insignia_{ins}.png')), pecas=('peito',))
        im = R.desenhar(q, (200, 320), R.camera(yaw, 8), foco=(0, 16, 0), escala=8.4, ss=2, fundo=('46566a', '1d232c'), sombra=True).convert('RGB'); ImageDraw.Draw(im).text((8, 298), texto, font=F, fill='white'); return np.array(im)
    L1 = []
    for r in ('humano', 'tritao', 'anao', 'orc', 'elfo'):
        s = ler(f'raca/reinos_{r}_m_v01'); c = OF.roupa(PESCADOR); s[c[..., 3] > 0] = c[c[..., 3] > 0]; L1.append(quadro(s, f'Pescador, {r}'))
    L2 = [quadro(ler('oficio/reinos_humano_m_v01_lenhador'), 'Lenhador, sem'), *[quadro(ler('oficio/reinos_humano_m_v01_lenhador'), f'Lenhador, {k}', k) for k in INSIGNIAS], quadro(ler('oficio/reinos_tritao_m_v01_minerador'), 'Minerador, mestre', 'mestre')]
    corpo = np.vstack([np.hstack(L1), np.hstack(L2)]); im = Image.new('RGB', (corpo.shape[1], corpo.shape[0] + 34), (38, 32, 28)); im.paste(Image.fromarray(corpo), (0, 34))
    ImageDraw.Draw(im).text((10, 9), 'Cidadãos A07. Renderização, não é captura do Minecraft.', font=F, fill=(240, 206, 130)); im.save(saida)

if __name__ == '__main__':
    gerar()
    if '--previa' in sys.argv: previa(sys.argv[sys.argv.index('--previa') + 1])

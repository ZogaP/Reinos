"""Roupas de ofício e armadura da guarda da A03. Uso: python roupas.py [--previa pasta]
Cada face é um desenho em texto: 0-5 usa a primeira rampa, a-f a segunda, A-F a terceira e '.' deixa ver a skin.
Quatro colunas são espelhadas; oito colunas são desenhadas inteiras."""
import json, sys
from pathlib import Path
import numpy as np
from PIL import Image
AQUI = Path(__file__).resolve().parent; sys.path.insert(0, str(AQUI.parent / 'equipamentos'))
import base  # noqa: E402,F401
from reinos_studio import armadura as AR, boneco as B, oficios as OF, render as R, exportar as X  # noqa: E402
V = ['....']; V8 = ['........']

OFICIOS = {
 'coletor': dict(nome='Coletor', plugin='COLETOR', rampas=('folha', 'pano_cru', 'couro'),
  corpo=dict(frente=['22DDDD22', '322DD223', '3322D233', '3222D233', '32222D33', '322222DD', '3222223D', 'BCCDDCCB', 'cddcCEDC', 'bccbCDDC', '2222BCCB', '12211221'],
             costas=['2D2222D2', '2D2222D2', 'CDCDCDCD', 'DCDCDCDC', 'BCBCBCBC', 'CDCDCDCD', 'DCDCDCDC', 'BCBCBCBC', 'CDCDCDCD', 'BBBBBBBB', '22222222', '12211221'], lado=['3223', '3223', '2222', '2222', '2222', '2222', '1221', 'BCCB', 'cddc', 'bccb', '2222', '1111']),
  braco=dict(frente=['3333', '2332', '2222', '1221', 'cddc', 'cccc', 'bccb', 'BCCB'] + V * 4, lado=['3333', '2332', '2222', '1221', 'cddc', 'cccc', 'bccb', 'BCCB'] + V * 4),
  perna=dict(frente=['cddc', 'cccc', 'cccc', 'DccD', 'EccE', 'bccb', 'bbbb', 'CDDC', 'CCCC', 'BCCB', 'BBBB', 'AAAA'], lado=['cddc', 'cccc', 'cccc', 'bccb', 'bccb', 'bccb', 'bbbb', 'CDDC', 'CCCC', 'BCCB', 'BBBB', 'AAAA'])),
 'mercador': dict(nome='Mercador', plugin='papel mercador', rampas=('violeta', 'ouro', 'pano_cru'),
  corpo=dict(frente=['cDEEEEDc', '1cDEEDc1', '21cDDc12', '21cDDc12', '21cCDc12', '21cbbc12', '21cDDc12', 'bbccccbb', '2dedc122', '2cddb122', '21bbc112', '11cbbc11'],
             costas=['cccccccc', '12222221', '12222221', '12211221', '122cc221', '12c11c21', '122cc221', 'bbbbbbbb', '12222221', '12211221', '12211221', 'cccccccc'], lado=['c22c', '2222', '1221', '1221', '1221', '1221', '1111', 'bbbb', '1221', '1221', '1111', 'cccc']),
  braco=dict(frente=['cddc', '2222', '2112', '2c12', '21c2', '2c12', '2112', 'cddc', 'DEED', 'CDDC'] + V * 2, lado=['cddc', '2222', '2112', '2112', '2112', '2112', '1111', 'cddc', 'DEED', 'CDDC'] + V * 2),
  perna=dict(frente=['12c1', '12c1', '11c1', '1111', 'CDDC', 'CDDC', 'CCCC', 'CCCC', 'bccb', '0110', '0000', '0000'], lado=['1221', '1221', '1111', '0110', 'CDDC', 'CCCC', 'CCCC', 'BCCB', 'bccb', '0110', '0000', '0000'])),
 'pedreiro': dict(nome='Pedreiro', plugin=None, rampas=('pano_azul', 'couro', 'pedra'),
  corpo=dict(frente=['.2c..c2.', '22c..c22', '22cccc22', '1cddddc1', '1cdEDdc1', '1cddddc1', '1cdddEc1', 'bbbBBbbb', 'cDcddccc', 'cCcddDcb', 'bccddccb', 'abbccbba'], costas=['.2c..c2.', '222cc222', '22cbbc22', '2c2222c2', '21222212', '21222212', '11222211', 'bbbbbbbb', '1c1221c1', '1b1221b1', '11111111', '01100110'], lado=['2222', '2112', '2112', '1221', '1221', '1221', '1111', 'bccb', 'BDDB', '1CC1', '1111', '0110']),
  braco=dict(frente=['2332', '2222', '1221', '0110'] + V * 4 + ['cddc', 'cccc', 'bccb', 'EbbE'], lado=['2332', '2222', '1221', '0110'] + V * 4 + ['cddc', 'cccc', 'bccb', 'bbbb']),
  perna=dict(frente=['cddc', 'cccc', 'bccb', 'abba', 'DEED', 'CDDC', '1221', '1111', 'CDDC', 'bccb', 'bbbb', 'aaaa'], lado=['bccb', 'bbbb', '1221', '1221', 'CDDC', '1221', '1111', '1111', 'cccc', 'bccb', 'bbbb', 'aaaa'])),
 'armazenista': dict(nome='Armazenista', plugin=None, rampas=('couro_verde', 'latao', 'pano_cru'),
  corpo=dict(frente=['33DEED33', '332DD233', '322EE223', '322DD223', '3c2EE223', '322DD2c3', '222EE222', '111bb111', '22cd2222', '21dE2112', '2cc21112', '11111111'], costas=['33333333', '32222223', '32222223', '22211222', '222cc222', '22211222', '22222222', '11111111', '22222222', '21111112', '21111112', '11111111'], lado=['3223', '3223', '2222', '2222', '2222', '2222', '1221', '1111', 'cddc', 'c22c', 'bccb', '1111']),
  braco=dict(frente=['DEED', 'DDDD', 'CDDC', 'CDDC', 'CCCC', '2332', '2222', '1221', 'DEED', 'CDDC'] + V * 2, lado=['DEED', 'DDDD', 'CDDC', 'CDDC', 'CCCC', '2332', '2222', '1221', 'DEED', 'CDDC'] + V * 2),
  perna=dict(frente=V * 8 + ['2332', '1221', '1111', '0000'], lado=V * 8 + ['2332', '1221', '1111', '0000'])),
}

# textura de equipamento: cobre a armadura de ferro ou diamante que o plugin já põe no guarda
_malha = ['3232', '2323', '3232', '2323', '1212', '2121', '1212', '2121', '3232', '2323', '1212', '1111']
GUARDAS = {
 'guarda': dict(nome='Guarda do Reino', rampas=('ferro', 'pano_azul', 'ouro'),
  c1=dict(corpo=dict(frente=['32cddc23', '23cddc32', '3cdddDc2', '2cdDDDc3', '3cDDDDc2', '2cdDDDc3', '1cddDdc2', 'BBCEECBB', '3cdddcc2', '2cddccb3', '1bcccbb2', '.bb..bb.'], costas=['32cddc23', '23cddc32', '3cddddc2', '2cddddc3', '3ccddcc2', '2ccddcc3', '1cccccc2', 'BBBBBBBB', '3cddccb2', '2ccccbb3', '1bbbbbb2', '.bb..bb.'], lado=_malha[:7] + ['BBBB'] + _malha[8:]),
          braco=dict(frente=['4554', '4444', '3443', '2332', '3232', '2323', '....', '....', '4554', '3443', '3333', '2222'], lado=['4554', '4444', '3443', '2332', '3232', '2323', '....', '....', '4554', '3443', '3333', '2222'], topo=['3443', '4554', '4554', '3443']),
          perna=dict(frente=V * 6 + ['4554', '3443', '3443', '2332', '3443', '1221'], lado=V * 6 + ['3443', '3333', '2332', '2222', '3443', '1221'], base=['1111', '1221', '1221', '1111'])),
  c2=dict(corpo=dict(frente=V * 8 + ['3232', '2323', '1212', '1111'], lado=V * 8 + ['3232', '2323', '1212', '1111']), perna=dict(frente=['cddc', 'cddc', 'bccb', 'bccb', '3232', '4554', '3443', '3232', '2323', '1212', '2121', '1111'], lado=['3232', '2323', '3232', '2323', '1212', '3443', '2332', '3232', '2323', '1212', '2121', '1111']))),
 'guarda_elite': dict(nome='Guarda de Elite', rampas=('aco', 'ouro', 'pano_verm'),
  c1=dict(corpo=dict(frente=['deddd4dd', '44455444', '345cc543', '34cedc43', '34cddc43', '334cc433', '23344332', 'bccddccb', '3CDDDDC3', '2CDccDC2', '2BCDDCB2', '1BBCCBB1'], costas=['dCDDDDCd', '4CDDDDC4', '3CDDDDC3', '3CDCCDC3', '3CDDDDC3', '3CDCCDC3', '3CDDDDC3', '2CDCCDC2', '2CDDDDC2', '2CCDDCC2', '2BCCCCB2', '1BBBBBB1'], lado=['4334', '3443', '4334', '3333', '3443', '2332', '2222', 'bccb', '3443', '2332', '2222', '1221']),
          braco=dict(frente=['deed', 'dccd', '4554', '3443', 'cddc', '2332', '....', '....', 'cddc', '4554', '3443', '2222'], lado=['deed', 'dccd', '4554', '3443', 'cddc', '2332', '....', '....', 'cddc', '4554', '3443', '2222'], topo=['deed', 'e55e', 'e55e', 'deed']),
          perna=dict(frente=V * 6 + ['cddc', '4554', '3443', '2332', '4554', '1221'], lado=V * 6 + ['cddc', '3443', '3333', '2222', '3443', '1221'], base=['1111', '1221', '1221', '1111'])),
  c2=dict(corpo=dict(frente=V * 8 + ['4334', '3443', '2332', '1221'], lado=V * 8 + ['3443', '3333', '2222', '1111']), perna=dict(frente=['4554', '3443', 'cddc', '3443', '2332', 'deed', '4ee4', 'cddc', '3443', '3443', '2332', '1221'], lado=['3443', '3333', 'bccb', '3333', '2222', 'cddc', '3443', 'bccb', '3333', '2222', '2222', '1111']))),
}

def camadas(g): return AR.camada(g['c1'], g['rampas']), AR.camada(g['c2'], g['rampas'])

def gerar():
    for k, o in OFICIOS.items(): X.gravar(AQUI / f'roupa_{k}.png', X.png(OF.roupa(o)))
    for k, g in GUARDAS.items():
        for l, t in zip(('humanoid', 'humanoid_leggings'), camadas(g)): X.gravar(AQUI / 'equipment' / l / f'{k}.png', X.png(t))
    X.gravar(AQUI / 'cidadaos.json', json.dumps({'versao': 'A03', 'oficios': {k: {'nome': o['nome'], 'no_plugin': o['plugin'], 'roupa': f'roupa_{k}.png', 'chapeu': f'reinos_a03:oficio_{k}'} for k, o in OFICIOS.items()},
        'guardas': {k: {'nome': g['nome'], 'equipamento': k, 'chapeu': 'reinos_a03:oficio_guarda' if k == 'guarda' else 'reinos_a02:humano_elmo_guarda_real'} for k, g in GUARDAS.items()}}, ensure_ascii=False, indent=1) + '\n')

def previa(saida):
    E = AQUI.parent / 'equipamentos'; A2 = AQUI.parents[1] / 'A02'
    def D(i): r = E if (E / f'models/{i}.json').exists() else A2; return json.loads((r / f'models/{i}.json').read_text(encoding='utf8')), np.array(Image.open(r / f'textures/{i}.png').convert('RGBA'))
    P = B.poses('segurar'); L = []
    for k, r in (('coletor', 'humano_m_v01'), ('mercador', 'humano_m_v03'), ('pedreiro', 'anao_m_v02'), ('armazenista', 'humano_m_v02'), ('guarda', 'humano_m_v04'), ('guarda_elite', 'humano_m_v02')):
        s = np.array(Image.open(E.parents[2] / f'skins/reinos_{r}.png').convert('RGBA')); g = k in GUARDAS
        if not g: q = OF.roupa(OFICIOS[k]); s[q[..., 3] > 0] = q[q[..., 3] > 0]
        q = B.jogador(s, 'escudo' if g else 'segurar', D('kitsune_escudo' if 0 else 'humano_escudo_guarnicao') if g else None, 'e'); P = B.poses('escudo' if g else 'segurar')
        if g: AR.vestir(q, P, *camadas(GUARDAS[k]))
        if 'anao' not in r: q += B.item_na_cabeca(D('humano_elmo_guarda_real' if k == 'guarda_elite' else 'oficio_' + k), P)
        L.append(np.vstack([np.array(R.desenhar(q, (330, 440), R.camera(y, 10), foco=(0, 18, 0), escala=10.4, ss=2, fundo=('46566a', '1d232c'), sombra=True).convert('RGB')) for y in (205, 30)]))
    Image.fromarray(np.hstack(L)).save(saida)

if __name__ == '__main__':
    gerar()
    if '--previa' in sys.argv: previa(sys.argv[sys.argv.index('--previa') + 1])

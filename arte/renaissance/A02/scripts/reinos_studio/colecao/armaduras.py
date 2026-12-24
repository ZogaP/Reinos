"""Quatro conjuntos piloto. Peitoral/calça/botas = textura de equipamento vanilla; elmo = modelo 3D de cabeça."""
from ..nucleo import Modelo
from ..componentes import *

# cabeça do modelo de item: centro (8,8,8); a cabeça do jogador ocupa 8 unidades reais = cubo 3..13 com a escala usada
def _elmo(id, nome, raca, rar):
    return Modelo(id, nome=nome, raca=raca, familia='elmo', raridade=rar, base='iron_helmet')

def elmo_humano():
    m = _elmo('humano_elmo_guarda_real', 'Elmo da Guarda Real', 'humano', 'raro')
    m.grupo('casco')
    m.caixa('casco', (3, 9, 3), (13, 14, 13), 'aco'); m.caixa('topo', (4.4, 13.8, 4.4), (11.6, 15.2, 11.6), 'aco')
    m.caixa('nuca', (3, 3, 2.6), (13, 9, 4.6), 'aco')
    for l in (-1, 1): m.caixa('face', (8 + l * 5.2 - .8, 3, 4), (8 + l * 5.2 + .8, 9, 12), 'aco', sem_id='fc'); m.caixa('faceira', (8 + l * 4 - 1.2, 3, 11.6), (8 + l * 4 + 1.2, 8, 13.2), 'aco', sem_id='fr')
    m.caixa('testeira', (2.6, 8.4, 2.6), (13.4, 10.2, 13.6), 'ouro'); m.caixa('nasal', (7.2, 5.6, 12.8), (8.8, 12.6, 14), 'ouro')
    m.grupo('crista')
    for i, (z, h) in enumerate(((11, 2.6), (8.2, 3.6), (5.4, 3.4), (2.8, 2.4))): m.caixa('pluma', (7.2, 15 - i * .5, z - 1.5), (8.8, 15 + h - i * .5, z + 1.5), 'pano_azul:pelo@3', sem_id=f'pl{i}')
    return m

def elmo_anao():
    m = _elmo('anao_elmo_forjador', 'Elmo do Mestre Forjador', 'anao', 'raro')
    m.grupo('casco')
    m.caixa('casco', (2.8, 9, 2.8), (13.2, 14.4, 13.2), 'ferro'); m.caixa('topo', (4.6, 14.2, 4.6), (11.4, 15.8, 11.4), 'ferro')
    m.caixa('aro', (2.2, 8, 2.2), (13.8, 10.2, 13.8), 'bronze')
    m.caixa('nuca', (3, 3.4, 2.4), (13, 8.2, 4), 'ferro')
    for l in (-1, 1): m.caixa('bochecha', (8 + l * 5.4 - .8, 3, 5), (8 + l * 5.4 + .8, 8.4, 12.6), 'ferro', sem_id='bo')
    m.caixa('arco_f', (7, 9.8, 2.4), (9, 16.6, 13.6), 'bronze')
    m.losango('runa_aro', (8, 11.6, 13.6), 3, 1.6, 'bronze'); m.losango('runa', (8, 11.6, 13.8), 1.7, 2, 'brasa', brilho=12)
    m.grupo('chifres')
    for l in (-1, 1): m.curva('chifre_' + ('e' if l < 0 else 'd'), [(8 + l * 5, 11.6), (8 + l * 8, 12.2), (8 + l * 9.2, 15), (8 + l * 8.4, 17.6)], [3, 2.4, 1.6], [3, 2.4, 1.6], 'pano_cru:madeira@3', sobra=.3)
    return m

def elmo_elfo():
    m = _elmo('elfo_elmo_sentinela', 'Diadema da Sentinela', 'elfo', 'raro')
    m.grupo('aro')
    m.caixa('aro', (2.7, 10, 2.7), (13.3, 12, 13.3), 'prata')
    m.caixa('capuz', (3, 11.8, 3), (13, 14, 13), 'folha:pelo@2.4'); m.caixa('capuz_nuca', (3, 3.4, 2.6), (13, 10.2, 4), 'folha:pelo@2.4')
    for l in (-1, 1): m.caixa('capuz_lado', (8 + l * 5.2 - .5, 5, 3.4), (8 + l * 5.2 + .5, 10.2, 8.6), 'folha:pelo@2.4', sem_id='cl')
    m.losango('joia_aro', (8, 11.6, 13.4), 3.2, 1.4, 'prata'); m.losango('joia', (8, 11.6, 13.6), 1.9, 1.8, 'cristal', brilho=12)
    m.grupo('galhos')
    for l in (-1, 1):
        k = 'e' if l < 0 else 'd'; X = lambda v: 8 + l * v
        m.curva('galho_' + k, [(X(4.4), 12), (X(6.8), 15), (X(6.4), 18.6), (X(8.2), 21)], [1.8, 1.5, 1.2], [1.8, 1.5, 1.2], 'ancestral', z=10, sobra=.2)
        m.curva('ramo_' + k, [(X(6.7), 15.6), (X(9.2), 17)], 1.2, 1.2, 'ancestral', z=10, sobra=.2)
        folha(m, X(9), 16.8, 10, -l * 60, 20 * l, px=FOLHINHA); folha(m, X(6.4), 18, 10, l * 35, -20 * l, px=FOLHINHA)
    return m

def elmo_tritao():
    m = _elmo('tritao_elmo_mares', 'Elmo do Guardião das Marés', 'tritao', 'raro')
    m.grupo('casco')
    m.caixa('casco', (3, 9, 3), (13, 14, 13), 'mare'); m.caixa('topo', (4.6, 13.8, 4.2), (11.4, 15.2, 11.8), 'mare')
    m.caixa('nuca', (3, 3, 2.6), (13, 9, 4.4), 'mare:escama@3')
    for l in (-1, 1): m.caixa('face', (8 + l * 5.2 - .8, 3.4, 4), (8 + l * 5.2 + .8, 9, 12.4), 'mare', sem_id='fc')
    m.caixa('testeira', (2.6, 8.6, 2.6), (13.4, 10.2, 13.6), 'concha:metal@3')
    m.losango('concha', (8, 11.4, 13.4), 3.6, 1.4, 'concha:ponta@3'); perola(m, (8, 11.4, 13.4), 3, 2.8)
    m.grupo('barbatanas')
    B = ['4   ', '34  ', '334 ', '2334', '2333', '1233']  # raiz à esquerda, ponta à direita
    I = [x[::-1] for x in B]
    for l in (-1, 1):
        with m.giro(0, l * 25, 0, em=(8 + l * 5.8, 9, 8)):
            m.caixa('barbatana', (8 + l * 5.8, 7, 8), (8 + l * 9.8, 13, 8), 'coral', vazado=True, px={'south': (B if l > 0 else I, {}), 'north': (I if l > 0 else B, {})})
    m.caixa('crista', (8, 13.6, 3), (8, 19.6, 12), 'coral', vazado=True, px={'east': (['   44    ', '  4334   ', ' 433334  ', '43323334 ', '332232334', '221222233'], {}), 'west': (['    44   ', '   4334  ', '  433334 ', ' 43332334', '433232233', '332222122'], {})})
    return m

ITENS = [elmo_humano, elmo_anao, elmo_elfo, elmo_tritao]

CONJUNTOS = {
 'humano_guarda_real': dict(raca='humano', nome='Guarda Real', elmo='humano_elmo_guarda_real', rampas=('aco', 'ouro', 'pano_azul'), base='iron',
  c1=dict(corpo=dict(frente=['43..', '4433', '3bcC', '34CD', '34CD', '33CD', '23CC', '22BC', 'bccd', '34CD', '23BC', '12BC'], costas=['4443', '3444', '3334', '3344', '2334', '2333', '2233', '1222', 'bccc', '3433', '2322', '1211'],
                          lado=['3223', '3223', '4334', '3333', '3223', '3223', '2222', '1221', 'cbbc', '3443', '2332', '1221']),
          braco=dict(frente=['ddcc', '4443', '4333', '3332', 'cccb', '2221', '....', '....', '3443', '3332', '2332', '1221'], lado=['cddc', '4554', '4443', '3333', 'bccb', '2222', '....', '....', '3443', '3443', '2332', '1221'], topo=['cddc', 'd44d', 'd44d', 'cddc'], base=None),
          perna=dict(frente=['....'] * 6 + ['cddc', '3443', '3343', '2332', '3443', '1221'], lado=['....'] * 6 + ['bccb', '3333', '2332', '2222', '3443', '1221'], base=['1111', '1221', '1221', '1111'])),
  c2=dict(corpo=dict(frente=['....'] * 8 + ['BCCD', '3443', '2333', '1222'], lado=['....'] * 8 + ['BBBB', '3333', '2222', '1111']),
          perna=dict(frente=['3443', '3443', '2332', '2332', '1221', 'cddc', '4554', '3443', '1221', '2332', '2332', '1221'], lado=['3333', '3BB3', '2CC2', '2BB2', '1221', 'bccb', '3443', '2332', '1221', '2222', '2222', '1111']))),
 'anao_forjador': dict(raca='anao', nome='Mestre Forjador', elmo='anao_elmo_forjador', rampas=('ferro', 'bronze', 'brasa'), base='iron',
  c1=dict(corpo=dict(frente=['de..', '4444', '4344', '3334', '333d', '33dD', '23cD', '222c', 'bcdd', '1343', '2332', '1221'], costas=['cddd', '4444', '3443', '3334', '3333', '2333', '2222', '1222', 'bccc', '2333', '2222', '1111'],
                          lado=['cddc', '3443', '3333', '2332', '3333', '2332', '2222', '1221', 'bccb', '3333', '2222', '1111']),
          braco=dict(frente=['4443', '4433', '3332', 'dccb', '3332', '2221', '....', '....', 'cddc', '3343', '2332', '1221'], lado=['4554', '4de4', '3cd3', 'cddc', '3443', '2222', '....', '....', 'cddc', '3443', '2332', '1221'], topo=['3443', '4554', '4554', '3443']),
          perna=dict(frente=['....'] * 6 + ['cddc', 'c33c', '2332', '2222', 'cddc', 'bccb'], lado=['....'] * 6 + ['cddc', '3333', '2332', '2222', 'cddc', 'bccb'], base=['1111', '1221', '1221', '1111'])),
  c2=dict(corpo=dict(frente=['....'] * 8 + ['ccde', '2233', '2222', '1111'], lado=['....'] * 8 + ['bccb', '2332', '2222', '1111']),
          perna=dict(frente=['3333', '2332', '3333', '2222', 'cddc', 'd44d', 'cddc', '3333', '2332', '2222', '1221', '1111'], lado=['3333', '2332', '2222', '1221', 'bccb', 'cddc', 'bccb', '2332', '2222', '2222', '1111', '1111']))),
 'elfo_sentinela': dict(raca='elfo', nome='Sentinela da Clareira', elmo='elfo_elmo_sentinela', rampas=('folha', 'prata', 'ancestral'), base='iron',
  c1=dict(corpo=dict(frente=['ed..', '4ed.', '44ed', '344d', '3344', '3334', '2333', '1223', 'CDEe', '3443', '2332', '1221'], costas=['deee', '4444', '3444', '3344', '3334', '2333', '2233', '1222', 'CDDD', '3443', '2332', '1221'],
                          lado=['4444', '3443', '3333', '3333', '2332', '2222', '2222', '1111', 'CDDC', '3443', '2332', '1221']),
          braco=dict(frente=['deed', '4443', '3333', '2332', '1221', '....', '....', 'CDDC', 'deed', '3443', '2332', 'CDDC'], lado=['deed', '4334', '3443', '2332', '1.21', '....', '....', 'CDDC', 'deed', '4de4', '3dd3', 'CDDC'], topo=['deed', 'e44e', 'e44e', 'deed']),
          perna=dict(frente=['....'] * 5 + ['4..4', 'deed', 'DEED', 'CDDC', 'CDDC', 'deed', 'BCCB'], lado=['....'] * 5 + ['.44.', 'cddc', 'DDDD', 'CDDC', 'CCCC', 'cddc', 'BCCB'], base=['BBBB', 'BCCB', 'BCCB', 'BBBB'])),
  c2=dict(corpo=dict(frente=['....'] * 8 + ['CDDe', '3343', '2332', '1221'], lado=['....'] * 8 + ['CDDC', '3223', '2222', '1111']),
          perna=dict(frente=['4334', '3443', '3333', '2332', 'deed', '3333', '2332', '2332', '2222', '1221', '1221', '1111'], lado=['3443', '3dd3', '2de2', '2dd2', 'cddc', '3333', '2332', '2222', '2222', '1111', '1111', '1111']))),
 'tritao_mares': dict(raca='tritao', nome='Guardião das Marés', elmo='tritao_elmo_mares', rampas=('mare', 'concha', 'coral'), base='iron',
  c1=dict(corpo=dict(frente=['ed..', '4ee.', '34ee', '334d', '4443', '3344', '3433', '2333', 'cdde', '3DDD', '2CCD', '1B.C'], costas=['deee', '4444', '4344', '3443', '3334', '2433', '2333', '2223', 'cddd', 'DDCD', 'CCBC', 'B.B.'],
                          lado=['4334', '3443', '3433', '3343', '2333', '2322', '2232', '1221', 'cddc', 'DCCD', 'CBBC', 'B..B']),
          braco=dict(frente=['deed', 'edde', 'cddc', '4443', '2332', '....', '....', 'cddc', '4443', '3432', '2322', 'cddc'], lado=['efee', 'eded', 'dcdc', '4443', '2332', '....', '....', 'cddc', 'D443', 'DC33', 'CB22', 'cddc'], topo=['deed', 'effe', 'effe', 'deed']),
          perna=dict(frente=['....'] * 6 + ['deed', '4443', '3433', '2322', 'DDCD', 'CBBC'], lado=['....'] * 6 + ['cddc', '4433', '3343', '2322', 'DDCD', 'CBBC'], base=['1111', '1221', '1221', '1111'])),
  c2=dict(corpo=dict(frente=['....'] * 8 + ['cdde', '4433', '3343', '2222'], lado=['....'] * 8 + ['cddc', '3433', '2322', '1221']),
          perna=dict(frente=['4433', '3443', '3334', '2333', '2232', 'deed', 'cddc', '3433', '2332', '2223', '1222', '1111'], lado=['D443', 'DC34', 'CB33', 'B233', '2232', 'cddc', 'bccb', '3332', '2332', '2222', '1221', '1111']))),
}

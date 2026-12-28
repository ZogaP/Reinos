"""Cidadãos: roupa de ofício pintada na camada externa da skin 64x64 + chapéu 3D (item de cabeça). Só arte; nenhuma IA tocada."""
import math
from ..nucleo import Modelo
from ..componentes import *

def _c(id, nome, raca='humano'): return Modelo('oficio_' + id, nome=nome, raca=raca, familia='elmo', raridade='oficio', base='leather_helmet')
def _aba(m, y, r, mat, h=1.2):
    m.caixa('aba_a', (8 - r, y, 8 - r + 2), (8 + r, y + h, 8 + r - 2), mat); m.caixa('aba_b', (8 - r + 2, y + .02, 8 - r), (8 + r - 2, y + h - .02, 8 + r), mat)

def chapeu_palha():
    m = _c('agricultor', 'Chapéu de Palha'); m.grupo('chapeu')
    _aba(m, 10.6, 10.4, 'pano_cru:pelo@2.8'); m.caixa('copa', (3.4, 11.4, 3.4), (12.6, 15.2, 12.6), 'pano_cru:pelo@3'); m.caixa('topo', (4.6, 15, 4.6), (11.4, 16.2, 11.4), 'pano_cru:pelo@3')
    m.caixa('fita', (3, 11.7, 3), (13, 13.1, 13), 'pano_verm'); m.cx('espiga', (13.4, 13.6, 7), (.9, 5, 1.6), 'ouro:pelo@3', (24, 0, -10)); m.cx('folha_e', (13.2, 13.2, 8.6), (.7, 3.4, 1.4), 'folha:chapado@3', (-24, 0, -8)); return m

def gorro_lenhador():
    m = _c('lenhador', 'Gorro do Lenhador'); m.grupo('gorro')
    m.caixa('gorro', (3, 11, 3), (13, 15, 13), 'pano_verm:pelo@2.8'); m.caixa('topo', (4.4, 14.8, 4.4), (11.6, 16.4, 11.6), 'pano_verm:pelo@3'); m.caixa('dobra', (2.5, 10, 2.5), (13.5, 12.4, 13.5), 'pano_cru:pelo@3')
    m.cx('pompom', (8, 17, 8), (3, 2.6, 3), 'pano_cru:pelo@4', (0, 20, 0)); m.cx('lapis', (13.6, 11.4, 10), (.9, .9, 6), 'carvalho', (12, 0, 0)); return m

def capacete_minerador():
    m = _c('minerador', 'Capacete com Lamparina', 'anao'); m.grupo('capacete')
    m.caixa('casco', (2.9, 10, 2.9), (13.1, 14.4, 13.1), 'bronze'); m.caixa('topo', (4.4, 14.2, 4.4), (11.6, 15.8, 11.6), 'bronze'); m.caixa('aba', (2.3, 9.6, 2.3), (13.7, 10.9, 15), 'ferro'); m.caixa('nervura', (7.1, 10.6, 2.6), (8.9, 16.5, 13.4), 'ferro')
    m.caixa('lamparina', (6, 10.8, 13), (10, 14.4, 15), 'ferro'); m.caixa('luz', (6.8, 11.5, 14.4), (9.2, 13.7, 15.5), 'brasa:chapado@4', brilho=15); m.caixa('tampa', (6.4, 14.2, 13.2), (9.6, 15.2, 14.8), 'bronze'); return m

def capuz_cacador():
    m = _c('cacador', 'Capuz do Caçador', 'elfo'); m.grupo('capuz')
    m.caixa('topo', (2.8, 12.6, 2.8), (13.2, 14.4, 13.4), 'folha:pelo@2.4'); m.caixa('nuca', (2.8, 3, 2.4), (13.2, 13, 4.2), 'folha:pelo@2.4'); m.cx('ponta', (8, 13.6, 2.6), (6, 3, 4), 'folha:pelo@2.4', (28, 0, 0))
    for l in (-1, 1): m.caixa('lado', (8 + l * 5.2 - .7, 3, 3.4), (8 + l * 5.2 + .7, 13, 11.4), 'folha:pelo@2.4', sem_id='ld')
    m.caixa('fita', (2.5, 11.4, 2.2), (13.5, 12.8, 13.8), 'couro'); m.cx('pena', (13.8, 15, 7.6), (.8, 6.4, 1.8), 'pano_verm:chapado@3', (-26, 0, -8)); m.cx('pena_ponta', (14.2, 17.6, 6.2), (.7, 2, 1.3), 'pano_cru:chapado@4', (-26, 0, -8)); return m

def oculos_ferreiro():
    m = _c('ferreiro', 'Óculos da Forja', 'anao'); m.grupo('oculos')
    m.caixa('tira', (2.7, 10.4, 2.7), (13.3, 12.4, 13.3), 'couro')
    for l in (-1, 1): m.cx('aro', (8 + l * 2.5, 11.4, 13.8), (4, 4, 1.6), 'bronze', sem_id='aro'); m.cx('lente', (8 + l * 2.5, 11.4, 14.6), (2.4, 2.4, .8), 'brasa:chapado@3', brilho=5, sem_id='len'); m.caixa('rebite', (8 + l * 5.3 - .5, 10.6, 9), (8 + l * 5.3 + .5, 12.2, 10.6), 'bronze', sem_id='rb')
    m.caixa('ponte', (7.2, 10.9, 13), (8.8, 11.9, 14.3), 'ferro'); return m

def boina_construtor():
    m = _c('construtor', 'Boina do Construtor'); m.grupo('boina')
    m.caixa('faixa', (2.8, 10.6, 2.8), (13.2, 12.2, 13.2), 'couro'); m.cx('boina', (8, 13.4, 7.6), (12.4, 3, 12), 'pano_azul', (0, 0, 5)); m.cx('aba', (8, 11.4, 14), (8, 1.1, 3.6), 'couro', (14, 0, 0)); m.cx('botao', (7.8, 15.2, 7.6), (1.8, 1, 1.8), 'bronze:chapado@3', (0, 0, 5))
    m.cx('regua', (2.4, 11.8, 8.4), (.9, 1.6, 9), 'carvalho', (10, 0, 0)); return m

def lenco_transportador():
    m = _c('transportador', 'Lenço do Transportador'); m.grupo('lenco')
    m.caixa('lenco', (2.8, 11, 2.8), (13.2, 14.2, 13.2), 'ouro:pano@2'); m.caixa('dobra', (2.5, 10.2, 2.5), (13.5, 11.8, 13.5), 'couro'); m.cx('no', (8, 11, 2), (3, 2.4, 1.8), 'ouro:pano@2')
    for l in (-1, 1): m.cx('ponta', (8 + l * 1.8, 8.4, 1.8), (2, 5, .9), 'ouro:pano@2', (8, 0, l * 16), sem_id='pt')
    m.cx('rolo', (8, 15, 8), (10.4, 1.8, 6), 'pano_cru:pelo@2.8'); return m

def chapeu_mares():
    m = _c('cultivador_mares', 'Chapéu de Concha', 'tritao'); m.grupo('concha')
    _aba(m, 11, 8.6, 'concha', 1.3); m.caixa('copa', (3.4, 12, 3.4), (12.6, 14.4, 12.6), 'concha:pelo@3'); m.caixa('copa2', (5, 14.2, 5), (11, 16, 11), 'concha:pelo@3'); m.caixa('ponta', (6.6, 15.8, 6.6), (9.4, 17.2, 9.4), 'coral')
    for x, z, h in ((13.6, 10, 5), (14.2, 7, 7), (13.4, 4.4, 4)): m.cx('alga', (x, 12 - h / 2, z), (.8, h, 2), 'folha:pelo@2.4', (0, 0, 6))
    perola(m, (8, 12.4, 13), 2.4, 2.4); return m

ITENS = [chapeu_palha, gorro_lenhador, capacete_minerador, capuz_cacador, oculos_ferreiro, boina_construtor, lenco_transportador, chapeu_mares]

V = ['....']
OFICIOS = {
 'agricultor': dict(nome='Agricultor', plugin='FAZENDEIRO', raca='humano', rampas=('carvalho', 'pano_cru', 'folha'),
  corpo=dict(frente=['.3..', '.3..', '.3..', '.333', '3444', '3343', '3322', '3234', '2333', '3332', '2332', '1222'], costas=['.3..', '..3.', '...3', '..33', '3333', '3333', '2222', '2222', '3333', '2222', '2222', '1111'], lado=V * 5 + ['3..3', '3333', '2222', '3333', '2222', '2222', '1111']),
  braco=dict(frente=V * 4 + ['cddc', 'bccb'] + V * 6, lado=V * 4 + ['cddc', 'bccb'] + V * 6), perna=dict(frente=['3333', '3332', '2332', '2222', '3443', '3333', '2222', '1221'] + V * 4, lado=['3333', '2222', '2222', '2222', '2222', '2222', '1111', '1111'] + V * 4)),
 'lenhador': dict(nome='Lenhador', plugin='LENHADOR', raca='humano', rampas=('pano_verm', 'couro', 'ferro'),
  corpo=dict(frente=['31c.', '3231', '32c1', '21b1', '32c1', '32c1', '21b1', '32c1', 'bbcD', 'bccC', '2121', '3231'], costas=['3231', '3231', '3231', '2121', '3231', '3231', '2121', '3231', 'bbbb', 'cccc', '2121', '3231'], lado=['3231', '3231', '3231', '2121', '3231', '3231', '2121', '3231', 'bbbb', 'cccc', '2121', '3231']),
  braco=dict(frente=['3231', '3231', '3231', '2121', '3231', '3231', '2121', '3231', 'cddc', 'bccb', 'bccb', 'abba'], lado=['3231', '3231', '3231', '2121', '3231', '3231', '2121', '3231', 'cddc', 'bccb', 'bccb', 'abba']), perna=dict(frente=V * 7 + ['cddc', 'bccb', 'bccb', 'bccb', 'abba'], lado=V * 7 + ['cddc', 'bccb', 'bbbb', 'bccb', 'aaaa'])),
 'minerador': dict(nome='Minerador', plugin='MINERADOR', raca='anao', rampas=('couro', 'ferro', 'brasa'),
  corpo=dict(frente=['.4..', '.34.', '..34', '...3', '33..', '3333', '4333', '2222', 'ccdd', 'c3cE', '2233', '1222'], costas=['.4..', '.34.', '..34', '..34', '.34.', '34..', '3333', '2222', 'cccc', '3333', '2222', '1111'], lado=V * 6 + ['3333', '2222', 'cccc', 'E33c', '2222', '1111']),
  braco=dict(frente=['cddc', 'bccb', 'abba'] + V * 4 + ['3443', '2332', '3333', '2222', '1111'], lado=['cddc', 'cddc', 'bccb'] + V * 4 + ['3443', '2332', '3333', '2222', '1111']), perna=dict(frente=V * 3 + ['cddc', 'cddc', 'bccb'] + V * 2 + ['3443', '3333', '2222', 'bbbb'], lado=V * 3 + ['3333'] + V * 4 + ['3333', '2222', '2222', 'bbbb'])),
 'cacador': dict(nome='Caçador', plugin='CACADOR', raca='elfo', rampas=('folha', 'couro', 'pano_cru'),
  corpo=dict(frente=['3332', '2333', '.233', '..2c', '...d', '..dc', '.dc.', 'dc..', 'bbcD', 'b.bc', '2.22', '1..2'], costas=['3332', '3333', '2332', '2333', '2233', '2222', '1222', '.222', 'bbbb', '2222', '1222', '.1.1'], lado=['3333', '2332', '2222', '.22.'] + V * 4 + ['bccb', 'cddc', 'bccb', '....']),
  braco=dict(frente=['3333', '2222'] + V * 5 + ['cddc', 'bccb', 'cddc', 'bccb', '....'], lado=['3333', '2332', '1221'] + V * 4 + ['cddc', 'bccb', 'cddc', 'bccb', '....']), perna=dict(frente=V * 6 + ['cddc', 'bccb', 'cccc', 'bccb', 'bbbb', 'aaaa'], lado=V * 6 + ['cddc', 'bccb', 'cccc', 'bccb', 'bbbb', 'aaaa'])),
 'ferreiro': dict(nome='Ferreiro', plugin='FERREIRO', raca='anao', rampas=('couro', 'bronze', 'vazio'),
  corpo=dict(frente=['.c..', '.c..', '.343', '.333', '3333', '3233', '3333', '2333', 'dddd', '3323', '2333', '2222'], costas=['.c..', '..c.', '...c', '..c.', '.c..', 'c...', '....', '....', 'cccc', '2...', '2...', '1...'], lado=V * 4 + ['3..3', '3..3', '3..3', '2..2', 'dccd', '3..3', '3..3', '2..2']),
  braco=dict(frente=V * 6 + ['cddc', 'CDDC', 'CCCC', 'CDDC', 'BCCB', 'BBBB'], lado=V * 6 + ['cddc', 'CDDC', 'CCCC', 'CDDC', 'BCCB', 'BBBB']), perna=dict(frente=['3333', '3332', '3233', '2333', '2222', '1221'] + V * 4 + ['CCCC', 'BBBB'], lado=['3...', '3...', '3...', '2...', '2...', '1...'] + V * 4 + ['CCCC', 'BBBB'])),
 'construtor': dict(nome='Construtor', plugin=None, raca='humano', rampas=('pano_cru', 'couro', 'aco'),
  corpo=dict(frente=['33..', '333.', '2333', '2333', '2333', '2C33', '2D33', '2333', 'bccd', 'CcDc', 'Cb.b', 'D...'], costas=['3333', '3333', '2333', '2333', '2332', '2333', '2233', '1222', 'cccc', 'bbbb', '....', '....'], lado=['3333', '2332', '2222', '2222', '2222', '2222', '1221', '1111', 'cccc', 'bddb', 'bccb', 'abba']),
  braco=dict(frente=V * 8 + ['cddc', 'cccc', 'bccb', 'bbbb'], lado=V * 8 + ['cddc', 'cccc', 'bccb', 'bbbb']), perna=dict(frente=V * 4 + ['bccb', 'cddc', 'bccb'] + V * 3 + ['cccc', 'bbbb'], lado=V * 10 + ['cccc', 'bbbb'])),
 'transportador': dict(nome='Transportador', plugin=None, raca='humano', rampas=('couro', 'pano_cru', 'ouro'),
  corpo=dict(frente=['.4..', '.4..', '.3..', '.3..', '.D33', '.3..', '.3..', '.2..', '3344', '233D', '....', '....'], costas=['.ddd', 'cddd', 'cccc', '3333', 'cddd', 'cddd', 'cccc', '3D33', 'cddd', 'bccc', 'bbbb', '.aaa'], lado=V * 2 + ['cc..', '33..', 'cc..', 'cc..', 'bb..', '33..', '3333', '2222', 'aa..', '....']),
  braco=dict(frente=V * 7 + ['3443', '2332', '2222'] + V * 2, lado=V * 7 + ['3443', '2332', '2222'] + V * 2), perna=dict(frente=V * 5 + ['cddc', 'bccb', '3333', '2332', '3333', '2222', '1111'], lado=V * 5 + ['cddc', 'bccb', '3333', '2222', '3333', '2222', '1111'])),
 'cultivador_mares': dict(nome='Cultivador das Marés', plugin=None, raca='tritao', rampas=('mare', 'folha', 'coral'),
  corpo=dict(frente=['.d..', '.cd.', '..cd', '...c', '..cb', '.cb.', '4b..', '3343', 'DDEE', '3433', '2322', '1.21'], costas=['.d..', '..d.', '...d', '..d.', '.d..', 'c...', '3...', '3333', 'DDDD', '3322', '2221', '1.1.'], lado=V * 7 + ['3333', 'DDDD', '3232', '2121', '1.1.']),
  braco=dict(frente=['cddc', 'bccb', '.b.b'] + V * 5 + ['DEED', '3443', '2332', 'CDDC'], lado=['cddc', 'bccb', 'b.b.'] + V * 5 + ['DEED', '3443', '2332', 'CDDC']), perna=dict(frente=['3433', '2322', '1.21'] + V * 6 + ['DEED', '2332', '1221'], lado=['3232', '2121', '1.1.'] + V * 6 + ['DDDD', '2222', '1111'])),
}

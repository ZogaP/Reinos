"""Chapéus dos ofícios (item de cabeça). Dizem a profissão de longe; a roupa vem de ../cidadaos."""
from base import *

def _c(id, nome, raca='humano'): return Modelo('oficio_' + id, nome=nome, raca=raca, familia='elmo', raridade='oficio', base='leather_helmet')

def _aba(m, y, r, mat, h=1.2):
    m.caixa('aba_a', (8 - r, y, 8 - r + 2), (8 + r, y + h, 8 + r - 2), mat); m.caixa('aba_b', (8 - r + 2, y + .02, 8 - r), (8 + r - 2, y + h - .02, 8 + r), mat)

def oficio_coletor():
    m = _c('coletor', 'Cesto do Coletor'); m.grupo('lenco'); m.caixa('rodilha', (2.8, 10.8, 2.8), (13.2, 12.8, 13.2), 'pano_verm:pano@3'); m.caixa('faixa', (2.6, 9.4, 2.6), (13.4, 11, 13.4), 'pano_cru')
    m.grupo('cesto'); m.caixa('fundo', (3, 12.8, 3), (13, 14, 13), 'carvalho:cinta@3'); m.caixa('cesto', (2, 13.8, 2), (14, 17, 14), 'ouro:cinta@1.8'); m.caixa('borda', (1.4, 16.4, 1.4), (14.6, 17.8, 14.6), 'carvalho:cinta@3.4')
    m.caixa('folhas', (2.6, 17.4, 2.6), (13.4, 18.4, 13.4), 'folha:musgo@2.6')
    for i, (x, z, s, mt) in enumerate(((5, 5, 4, 'rubi'), (10.6, 4.6, 3.6, 'rubi'), (8.4, 9, 4.4, 'ambar:musgo@3'), (4.6, 10.8, 3.4, 'violeta:gema@2.2'), (12, 10.6, 3.2, 'rubi'))): m.cx(f'fruta_{i + 1}', (x, 18.8, z), (s, s, s), mt, (0, 18 * i, 0))
    m.caixa('talo', (10, 18, 11), (11.4, 20.4, 12.4), 'osso:chapado@4'); m.caixa('chapeu_cogumelo', (8.8, 20, 9.8), (12.6, 21.8, 13.6), 'pano_verm', px={'up': (['5333', '3353', '3533', '3335'], {'5': ('osso', 5), '3': ('pano_verm', 3)})})
    return m

def oficio_mercador():
    m = _c('mercador', 'Boina do Mercador'); m.grupo('boina')
    m.caixa('faixa', (2.7, 10.4, 2.7), (13.3, 12.2, 13.3), 'ouro'); m.cx('boina', (8.6, 13.4, 7.6), (14.4, 2.8, 14), 'violeta:pano@1.8', (0, 0, -7)); m.cx('boina_topo', (9, 15, 7.4), (11, 1.6, 10.6), 'violeta:pano@2.2', (0, 0, -7)); m.losango('broche', (4.4, 12.4, 13.6), 3, 1.4, 'ouro'); m.losango('broche_gema', (4.4, 12.4, 13.9), 1.8, 1.5, 'cristal', brilho=6)
    m.cx('pena', (2, 16.4, 9.6), (1, 8, 2.4), 'pano_cru:pelo@4', (-34, 0, 14)); m.cx('pena_ponta', (.8, 20, 6.4), (.9, 3.4, 1.8), 'pano_cru:pelo@4', (-60, 0, 14)); return m

def oficio_pedreiro():
    m = _c('pedreiro', 'Lenço do Pedreiro'); m.grupo('lenco')
    m.caixa('lenco', (2.7, 10.6, 2.7), (13.3, 14, 13.3), 'pano_azul:pano@2.4'); m.caixa('topo', (4, 13.8, 4), (12, 15, 12), 'pano_azul:pano@2.8'); m.caixa('dobra', (2.4, 9.8, 2.4), (13.6, 11.4, 13.6), 'pano_cru'); m.cx('no', (8, 11, 2), (3.2, 2.6, 2), 'pano_azul:pano@2.4')
    for l in (-1, 1): m.cx('ponta', (8 + l * 2, 8.4, 1.8), (2.2, 5, .9), 'pano_azul:pano@2.4', (8, 0, l * 18), sem_id='pt')
    m.grupo('cinzel'); m.cx('cinzel', (13.9, 12.2, 9), (1.2, 1.6, 8), 'aco', (14, 0, 0)); m.cx('cinzel_cabo', (13.9, 11, 4.4), (1.6, 2, 3.4), 'carvalho', (14, 0, 0)); m.caixa('poeira', (4.6, 14.9, 5), (9, 15.3, 10), 'pedra:chapado@4'); return m

def oficio_armazenista():
    m = _c('armazenista', 'Viseira do Armazenista'); m.grupo('gorro')
    m.caixa('copa', (2.8, 11, 2.8), (13.2, 14, 13.2), 'couro_verde:pano@2.8'); m.caixa('topo', (3.8, 13.8, 3.8), (12.2, 15.2, 12.2), 'couro_verde:pano@3.2'); m.caixa('faixa', (2.5, 10, 2.5), (13.5, 11.6, 13.5), 'couro'); m.cx('viseira', (8, 10.6, 15), (10, 1, 5), 'couro', (12, 0, 0))
    m.grupo('pena'); m.cx('pena', (13.8, 14.4, 7.4), (.9, 8, 2.4), 'pano_cru:pelo@4', (-30, 0, -8)); m.cx('bico', (13.5, 10, 10), (.8, 2.4, .9), 'vazio:chapado@2', (-30, 0, -8)); m.losango('ficha', (3.2, 10.8, 13.4), 2.4, 1.2, 'latao'); return m

def oficio_guarda():
    m = _c('guarda', 'Chapel de Ferro da Guarda'); m.grupo('chapel')
    m.caixa('casco', (3, 10, 3), (13, 14, 13), 'aco'); m.caixa('topo', (4.6, 13.8, 4.6), (11.4, 15.6, 11.4), 'aco'); _aba(m, 9.4, 7.6, 'aco:metal@2.6'); m.caixa('nervura', (7.2, 10.4, 2.6), (8.8, 16.2, 13.4), 'aco:metal@4'); m.caixa('faixa', (2.7, 10.4, 2.7), (13.3, 11.6, 13.3), 'pano_azul:chapado@2')
    m.grupo('malha'); m.caixa('nuca', (2.8, 3.4, 2.4), (13.2, 9.6, 4.2), 'ferro:cinta@2.8')
    for l in (-1, 1): m.caixa('lado', (8 + l * 5.3 - .7, 3.4, 4), (8 + l * 5.3 + .7, 9.6, 11), 'ferro:cinta@2.8', sem_id='ld')
    for x, z in ((2.4, 14.6), (13.6, 14.6), (2.4, 1.4), (13.6, 1.4)): m.caixa('rebite', (x - .6, 10.5, z - .6), (x + .6, 11.1, z + .6), 'ouro', sem_id='rb')
    return m

ITENS = [oficio_coletor, oficio_mercador, oficio_pedreiro, oficio_armazenista, oficio_guarda]

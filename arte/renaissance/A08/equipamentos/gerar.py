"""Equipamentos A08 para transportador e ofícios futuros. Uso: python gerar.py [--previa arquivo.png]

O que o cidadão segura é item comum na mão; o que ele veste é camada de equipamento 64x32. Nenhuma entidade a mais.
Roupas e chapéus destes ofícios já existem na A02, na A03 e na A07 e não mudam."""
import io, json, sys, zipfile
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw, ImageFont
A = Path(__file__).resolve().parent; RAIZ = A.parents[3]
sys.path.insert(0, str(A.parents[1] / 'A03/equipamentos'))
from base import *  # noqa: E402,F401,F403
from reinos_studio import armadura as AR, boneco as B, exibicao as EX, exportar as X, oficios as OF, paleta as PAL, render as R, validar as VA  # noqa: E402

ofi = lambda id, nome, fam, **k: Modelo('oficio_' + id, nome=nome, raca='reino', familia=fam, raridade='oficio', **k)


def caixa_carga():
    m = ofi('caixa_carga', 'Caixa de carga', 'carga'); m.grupo('caixa')
    m.caixa('miolo', (2, 1, 2), (14, 10.6, 14), 'ancestral:madeira@1.8')
    for i in range(3):
        y = .4 + i * 3.6
        for z in (1, 13.6): m.caixa('ripa', (1, y, z), (15, y + 3, z + 1.4), 'carvalho', sem_id=f'r{i}')
        for x in (1, 13.6): m.caixa('ripa_l', (x, y + .02, 1.2), (x + 1.4, y + 2.98, 14.8), 'carvalho', sem_id=f'l{i}')
    for x in (.4, 13.2):
        for z in (.4, 13.2): m.caixa('canto', (x, 0, z), (x + 2.4, 11.2, z + 2.4), 'ancestral', sem_id='cn')
    for i in range(3): m.caixa('tampa', (.8 + i * 4.9, 10.6, .8), (5.4 + i * 4.9, 12, 15.2), 'carvalho:madeira@' + ('3.2', '2.7', '3')[i], sem_id=f't{i}')
    m.caixa('corda', (7, -.2, .2), (9, 12.4, 15.8), 'linho:cinta@3'); m.caixa('corda_b', (.2, -.24, 7), (15.8, 12.44, 9), 'linho:cinta@3'); m.cx('no', (8, 13, 8), (3, 1.6, 3), 'linho:chapado@4', (0, 45, 0)); return m


def saco_carga():
    m = ofi('saco_carga', 'Saco de grãos', 'carga'); m.grupo('saco')
    m.caixa('corpo', (2, 0, 3), (14, 9, 13), 'linho'); m.caixa('ombro', (3.4, 8.8, 4), (12.6, 11.4, 12), 'linho:cinta@3.4'); m.caixa('amarra', (5.4, 11.2, 5.4), (10.6, 12.6, 10.6), 'couro'); m.caixa('boca', (4.8, 12.4, 4.8), (11.2, 14.4, 11.2), 'linho:chapado@4')
    m.caixa('grao', (5.8, 14.2, 5.8), (10.2, 15, 10.2), 'latao:pelo@4'); m.caixa('remendo', (4, 2.4, 12.6), (7, 5.4, 13.5), 'pano_verm:chapado@3'); return m


def vara_pesca():
    m = ofi('vara_pesca', 'Vara de pescador', 'cajado', pegada=(8, 0, 8), esc3=.62); m.grupo('vara')
    m.caixa('punho', (7, -6, 7), (9, 2, 9), 'couro'); m.caixa('cana', (7.3, 2, 7.3), (8.7, 14, 8.7), 'bambu')
    m.segmento('cana_alta', (8, 13.6), (9.4, 22), 1.1, 1.1, 'bambu', sobra=.3); m.segmento('ponta', (9.4, 21.6), (12, 28), .9, .9, 'bambu:metal@3.8', sobra=.3)
    m.caixa('carretel', (8.4, 2.4, 6.8), (11, 5, 9.2), 'carvalho'); m.caixa('eixo', (10.8, 3.2, 7.5), (11.8, 4.2, 8.5), 'ferro')
    m.segmento('linha', (12, 28), (13.4, 13), .5, .5, 'seda:chapado@4'); m.caixa('boia', (12.6, 11, 7.2), (14.2, 12.6, 8.8), 'pano_verm:chapado@3'); m.caixa('boia_topo', (12.7, 12.5, 7.3), (14.1, 13.4, 8.7), 'pano_cru:chapado@4'); return m


def sambura():
    m = ofi('sambura', 'Samburá com peixes', 'carga'); m.grupo('cesto')
    m.caixa('fundo', (3, 0, 4), (13, 1.6, 12), 'carvalho:cinta@3'); m.caixa('cesto', (2, 1.4, 3), (14, 7.6, 13), 'latao:cinta@1.8'); m.caixa('borda', (1.4, 7.2, 2.4), (14.6, 8.8, 13.6), 'carvalho:cinta@3.4')
    for i, (x, a, c) in enumerate(((5, 14, 'agua'), (8.4, -10, 'coral'), (11.4, 8, 'mare'))):
        with m.giro(0, 0, a, em=(x, 8, 8)): m.caixa('peixe', (x - 1.4, 7, 6 + i * .4), (x + 1.4, 11.6, 8.4 + i * .4), c + ':chapado@3', sem_id=f'p{i}'); m.caixa('cauda', (x - 1.8, 11.4, 6.6 + i * .4), (x + 1.8, 13, 7.8 + i * .4), c + ':chapado@2', sem_id=f'c{i}')
    for x in (1.2, 13.6): m.caixa('alca', (x, 8, 7.2), (x + 1.2, 15, 8.8), 'couro', sem_id='al')
    m.caixa('alca_topo', (1.2, 14.6, 7.1), (14.8, 16, 8.9), 'couro'); return m


def trolha():
    m = ofi('trolha', 'Colher de pedreiro', 'espada', pegada=(8, 1, 8), esc3=.6); m.grupo('trolha')
    m.caixa('punho', (7, -3, 7), (9, 4, 9), 'carvalho'); m.caixa('virola', (6.8, 3.6, 6.8), (9.2, 5, 9.2), 'latao'); m.caixa('haste', (7.4, 4.8, 7.4), (8.6, 8, 8.6), 'ferro')
    for i, (w, y0, y1, t) in enumerate(((3, 7.6, 9.4, 3), (4, 9.2, 12, 3.4), (3, 11.8, 14, 3.8), (1.8, 13.8, 15.8, 4.4), (.8, 15.6, 17, 5))): m.caixa('pa', (8 - w, y0, 7.6), (8 + w, y1, 8.4), f'aco:chapado@{t}', sem_id=f'pa{i}')
    m.caixa('massa', (5.4, 10, 8.3), (10, 13, 9.6), 'pedra:chapado@4'); return m


def prancheta():
    m = ofi('prancheta', 'Prancheta do armazenista', 'carga'); m.grupo('prancheta')
    m.caixa('tabua', (2, 0, 7), (14, 15, 8.4), 'carvalho'); m.caixa('folha', (3, 1, 8.2), (13, 13, 9), 'papel:chapado@4'); m.caixa('presilha', (5.6, 12.4, 6.8), (10.4, 15.4, 9.8), 'latao')
    for i, y in enumerate((10.4, 8, 5.6, 3.2)): m.caixa('marca', (4, y, 8.8), (5.4, y + 1.2, 9.3), 'pano_verm:chapado@3' if i == 2 else 'folha:chapado@3', sem_id=f'm{i > 1}'); m.caixa('linha', (6.2, y + .2, 8.8), (11.6 - i % 2 * 1.4, y + .9, 9.25), 'vazio:chapado@2', sem_id='ln')
    m.cx('pena', (14.6, 9, 8.6), (1, 9, 1.8), 'pano_cru:pelo@4', (0, 0, -8)); m.cx('bico', (14, 4, 8.6), (.8, 1.8, .9), 'vazio:chapado@2', (0, 0, -8)); return m


def concha():
    m = ofi('concha', 'Concha do cozinheiro', 'cajado', pegada=(8, 1, 8), esc3=.58); m.grupo('concha')
    m.caixa('gancho', (6.4, -5, 7.4), (8.6, -4, 8.6), 'carvalho'); m.caixa('cabo', (7.3, -4.2, 7.3), (8.7, 14, 8.7), 'carvalho'); m.caixa('virola', (7, 10.6, 7), (9, 12, 9), 'cobre')
    m.caixa('copo', (5, 13.8, 5), (11, 18, 11), 'ancestral'); m.caixa('borda', (4.6, 17.4, 4.6), (11.4, 18.8, 11.4), 'carvalho:cinta@3.4'); m.caixa('caldo', (5.6, 18.4, 5.6), (10.4, 19.2, 10.4), 'ambar:chapado@3'); m.caixa('cenoura', (6.4, 19, 6.4), (8, 19.9, 8), 'brasa:chapado@3'); m.caixa('salsa', (8.6, 19, 8.4), (9.8, 19.8, 9.6), 'folha:chapado@4'); return m


def cajado_pastor():
    m = ofi('cajado_pastor', 'Cajado de pastor', 'cajado', pegada=(8, 4, 8), esc3=.62); m.grupo('cajado')
    m.caixa('haste', (7.2, -8, 7.2), (8.8, 20, 8.8), 'freixo'); m.caixa('ponteira', (7, -9.4, 7), (9, -7.4, 9), 'ferro')
    P = arco(11, 20, 3, 180, -30, 5)
    for i, (p, q) in enumerate(zip(P, P[1:])): m.segmento(f'volta_{i}', p, q, 1.6, 1.6 - (.04 if i % 2 else 0), 'freixo', sobra=.35, sem_id='vo')
    m.caixa('faixa', (6.9, 14, 6.9), (9.1, 16.4, 9.1), 'pano_verm'); m.caixa('fita', (5.6, 10.6, 8.6), (7.2, 15, 9.2), 'pano_verm:chapado@3'); m.caixa('sino', (12.6, 13.6, 7), (14.6, 15.8, 9), 'latao'); m.caixa('cordel', (13.3, 15.6, 7.7), (13.9, 18.8, 8.3), 'couro:chapado@3'); return m


PECAS = {'transportador': (caixa_carga, saco_carga), 'pescador': (vara_pesca, sambura), 'construtor': (trolha,), 'armazenista': (prancheta,), 'cozinheiro': (concha,), 'pastor': (cajado_pastor,)}
VZ = ['........']
CAMADAS = {  # camada de peito: alças na frente e a mochila pintada nas costas
    'mochila_vazia': dict(nome='Mochila', rampas=('couro', 'carvalho', 'latao'), partes=dict(corpo=dict(
        frente=['.4....4.', '.4....4.', '.3....3.', '.3....3.', '.3D..D3.', '.3....3.', '.33333 3.'.replace(' ', '')[:8], '........'] + VZ * 4,
        costas=['33333333', '2cccccc2', '34444443', '34444443', '33333333', '22D22D22', '34444443', '34333343', '33333333', '12222221'] + VZ * 2, lado=['3..3', '3..3', '2..2', '2..2', '2..2', '2..2', '3333', '2222'] + ['....'] * 4))),
    'mochila_cheia': dict(nome='Mochila carregada', rampas=('couro', 'pano_cru', 'latao'), partes=dict(corpo=dict(
        frente=['.4....4.', '.4....4.', '.3....3.', '.3....3.', '.3D..D3.', '.3....3.', '.333333.', '..2222..'] + VZ * 4,
        costas=['deeeeeed', 'cdeeeedc', '3c3cc3c3', '34444443', '34444443', '33333333', '22D22D22', '34444443', '34433443', '33333333', 'cddccddc', 'bccbbccb'], lado=['3ddd', '3ccd', '2ccc', '2333', '2333', '2222', '3333', '2333', '2222'] + ['....'] * 3))),
    'cinto_obra': dict(nome='Cinto de obra', rampas=('couro', 'aco', 'latao'), partes=dict(corpo=dict(frente=VZ * 8 + ['3333333D'[::1], '34d33d43', '2.c..c.2', '...  ...'.replace(' ', '.')], costas=VZ * 8 + ['33333333', '34433443', '22.22.22', '........'], lado=['....'] * 8 + ['3333', '4dd4', '3cc3', '2222']))),
}


def exibir(m):
    if m.meta['familia'] != 'carga': return EX.exibicao(m)
    lo, hi = m.limites(); c = (lo + hi) / 2; e = .5 if m.id != 'oficio_prancheta' else .46; d = {}
    r = (72, 0, 0); g = np.array([8, hi[1] - 1.5 if m.id == 'oficio_sambura' else (lo[1] + hi[1]) / 2, 8.]); alvo = np.array([1.5, 1.4 if m.id == 'oficio_sambura' else 2.6, -1.6 if m.id == 'oficio_sambura' else 2.4])
    for k in ('thirdperson_righthand', 'thirdperson_lefthand'): d[k] = EX._pose(r, e, g, alvo if 'right' in k else alvo * (-1, 1, 1)); d[k]['translation'][0] = d['thirdperson_righthand']['translation'][0]
    for k in ('firstperson_righthand', 'firstperson_lefthand'): d[k] = {'rotation': [0, 20, 0], 'translation': [0, 2, 0], 'scale': [.4] * 3}
    s = min(.62, 14.5 / (max(hi - lo) * 1.35)); z = lambda R_, s_: [round(float(v), 3) for v in -(EX.Rxyz(*R_) @ (s_ * (c - 8)))]
    d['gui'] = {'rotation': [28, 205, 0], 'translation': z((28, 205, 0), s), 'scale': [round(s, 3)] * 3}; d['fixed'] = {'rotation': [0, 180, 0], 'translation': z((0, 180, 0), s), 'scale': [round(s, 3)] * 3}; d['ground'] = {'rotation': [0, 0, 0], 'translation': [a + b for a, b in zip(z((0, 0, 0), .34), (0, 3, 0))], 'scale': [.34] * 3}; return d


a08 = lambda o: json.loads(json.dumps(o, ensure_ascii=False).replace('reinos_a02', 'reinos').replace('Renaissance A02', 'Renaissance A08').replace('item/a02', 'item/oficios'))


def gerar():
    F = []
    for of, fs in PECAS.items():
        for f in fs:
            m = f(); m.fechar(); d = exibir(m); n = m.id.removeprefix('oficio_')
            X.gravar(A / f'models/{n}.json', a08(X.mcjson(m, f'reinos:item/oficios/{n}', d))); X.gravar(A / f'textures/{n}.png', X.png(m.tex)); X.gravar(A / f'sources/{n}.bbmodel', a08(X.bbmodel(m, d)))
            v = VA.validar(A / f'models/{n}.json', A / f'textures/{n}.png'); F.append({'id': f'reinos:oficios/{n}', 'nome': m.meta['nome'], 'oficio': of, 'ok': v['ok'], 'erros': v['erros'], 'elementos': v['elementos'], 'coplanares': v['coplanares']})
    for k, o in CAMADAS.items(): X.gravar(A / f'camadas/{k}.png', X.png(AR.camada(o['partes'], o['rampas'])))
    X.gravar(A / 'manifest.json', {'versao': 'A08', 'origem': 'autoral, REINOS', 'pecas': F, 'camadas': {k: o['nome'] for k, o in CAMADAS.items()}})
    print(len(F), 'peças,', sum(not f['ok'] for f in F), 'com erro, coplanares', sum(f['coplanares'] for f in F), '; camadas', len(CAMADAS)); [print(f['id'], f['erros']) for f in F if not f['ok']]


def previa(saida):
    z = zipfile.ZipFile(RAIZ / 'src/main/resources/REINOS-pack.zip'); T = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', 14); P = B.poses('segurar')
    pele = lambda r: np.array(Image.open(io.BytesIO(z.read(f'assets/reinos/textures/entity/raca/reinos_{r}_m_v01.png'))).convert('RGBA'))
    it = lambda n: (json.loads((A / f'models/{n}.json').read_text('utf-8')), np.array(Image.open(A / f'textures/{n}.png').convert('RGBA'))) if n else None
    def roupa(r, n):
        s = pele(r); arq = next(p for p in (A.parents[1] / f'A03/cidadaos/roupa_{n}.png', A.parents[1] / f'A02/textures/cidadaos/roupa_{n}.png', A.parents[1] / f'A07/cidadaos/roupa_{n}.png') if p.exists()); c = np.array(Image.open(arq).convert('RGBA')); s[c[..., 3] > 0] = c[c[..., 3] > 0]; return s
    def q(txt, s, d=None, e=None, cam=None, yaw=205):
        k = B.jogador(s, 'segurar', it(d)); k += B.item_na_mao(it(e), P, 'e') if e else []
        if cam: AR.vestir(k, P, np.array(Image.open(A / f'camadas/{cam}.png')), pecas=('peito',))
        im = R.desenhar(k, (230, 330), R.camera(yaw, 8), foco=(0, 15, 0), escala=8.2, ss=2, fundo=('46566a', '1d232c'), sombra=True).convert('RGB'); ImageDraw.Draw(im).text((8, 308), txt, font=T, fill='white'); return np.array(im)
    t = roupa('humano', 'transportador'); L = [[q('Transportador, caixa', t, 'caixa_carga', cam='mochila_vazia'), q('Transportador, grãos', t, 'saco_carga', cam='mochila_cheia'), q('Mochila vazia', t, cam='mochila_vazia', yaw=30), q('Mochila carregada', t, 'saco_carga', cam='mochila_cheia', yaw=30), q('Construtor', roupa('anao', 'construtor'), 'trolha', cam='cinto_obra')],
         [q('Pescador', roupa('tritao', 'pescador'), 'vara_pesca', 'sambura'), q('Armazenista', roupa('elfo', 'armazenista'), None, 'prancheta'), q('Cozinheiro', pele('anao'), 'concha'), q('Pastor', pele('humano'), 'cajado_pastor')]]
    def so(n):
        qd = R.carregar(A / f'models/{n}.json', A / f'textures/{n}.png'); lo = np.min([v[0] for v in qd], 0); return None
    L[1].append(np.full((330, 230, 3), (38, 32, 28), np.uint8)); c = np.vstack([np.hstack(l) for l in L]); im = Image.new('RGB', (c.shape[1], c.shape[0] + 34), (38, 32, 28)); im.paste(Image.fromarray(c), (0, 34)); ImageDraw.Draw(im).text((10, 9), 'Equipamentos A08. Renderização, não é captura do Minecraft.', font=T, fill=(240, 206, 130)); im.save(saida)


if __name__ == '__main__':
    gerar()
    if '--previa' in sys.argv: previa(sys.argv[sys.argv.index('--previa') + 1])

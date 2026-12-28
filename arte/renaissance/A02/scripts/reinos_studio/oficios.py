"""Compõe roupa de ofício sobre as skins raciais existentes, sem alterar os arquivos originais."""
import hashlib, json
import numpy as np
from PIL import Image
from . import armadura as AR, boneco as B, render as R, exportar as X
from .conjuntos import AUTORIA
from .colecao.cidadaos import OFICIOS
RACAS = ('humano', 'anao', 'elfo', 'tritao'); FERR = {'agricultor': None, 'lenhador': 'anao_machado_quebra_rocha', 'minerador': 'anao_picareta_mineiro', 'cacador': 'elfo_arco_galho', 'ferreiro': 'anao_martelo_salao', 'construtor': None, 'transportador': None, 'cultivador_mares': 'tritao_lanca_baixio'}

def roupa(o):
    """Camada 64x64 transparente só com a roupa, já nas posições da camada externa."""
    a = AR.camada({k: o[k] for k in ('corpo', 'braco', 'perna')}, o['rampas']); L = np.zeros((64, 64, 4), np.uint8)
    L[32:48, 16:40] = a[16:32, 16:40]
    for x, y in ((40, 32), (48, 48)): L[y:y + 16, x:x + 16] = a[16:32, 40:56]
    for x, y in ((0, 32), (0, 48)): L[y:y + 16, x:x + 16] = a[16:32, 0:16]
    return L

def base(A, r): return np.array(Image.open(A.parents[1] / 'skins' / f'reinos_{r}_m_v01.png').convert('RGBA'))

def gerar(A, fil=''):
    for k, o in OFICIOS.items():
        if fil and fil not in 'oficio_' + k: continue
        L = roupa(o); X.gravar(A / 'textures/cidadaos' / f'roupa_{k}.png', X.png(L)); arqs = [f'textures/cidadaos/roupa_{k}.png']
        for r in (RACAS if k != 'cultivador_mares' else ('tritao',)):
            s = base(A, r); s[L[..., 3] > 0] = L[L[..., 3] > 0]; p = f'textures/cidadaos/{r}_{k}.png'; X.gravar(A / p, X.png(s)); arqs.append(p)
        X.gravar(A / 'manifests/cidadaos' / f'{k}.json', {'id': 'cidadao_' + k, 'nome': o['nome'], 'familia': 'cidadao', 'raca': o['raca'], 'versao': 'A02', 'chapeu': f'reinos_a02:oficio_{k}', 'ferramenta_sugerida': FERR[k],
            'profissao_no_plugin': o['plugin'], 'estado': f'profissão {o["plugin"]} existe no plugin' if o['plugin'] else 'profissão NÃO existe no plugin; arte pronta, sem função no jogo', 'modelo': 'clássico (braço de 4 px); skins _f_ usam braço de 3 px e precisam de variante própria',
            'base': 'skins raciais do próprio repositório (arte/skins); originais intactos', 'arquivos': {a: hashlib.sha256((A / a).read_bytes()).hexdigest() for a in arqs}, 'previas': [f'previews/cidadaos/{k}.png'], **AUTORIA})

def previa(A, k):
    o = OFICIOS[k]; P = B.poses('segurar'); D = lambda i: (json.load(open(A / 'models' / f'{i}.json', encoding='utf8')), np.array(Image.open(A / 'textures' / f'{i}.png').convert('RGBA')))
    s = np.array(Image.open(A / 'textures/cidadaos' / f"{o['raca']}_{k}.png")); q = B.jogador(s, 'segurar', D(FERR[k]) if FERR[k] else None) + B.item_na_cabeca(D('oficio_' + k), P); im = Image.new('RGB', (900, 560))
    for i, y in enumerate((205, 30)): im.paste(R.desenhar(q, (450, 560), R.camera(y, 10), foco=(0, 18, 0), escala=12.6, ss=2, fundo=('46566a', '1d232c'), sombra=True).convert('RGB'), (450 * i, 0))
    (A / 'previews/cidadaos').mkdir(parents=True, exist_ok=True); im.save(A / 'previews/cidadaos' / f'{k}.png'); return k

def no_pack(A, N):
    for p in (A / 'textures/cidadaos').glob('*.png'):
        if not p.name.startswith('roupa_'): X.gravar(N / 'textures/entity/cidadao' / p.name, p.read_bytes())
    for r in RACAS: X.gravar(N / 'textures/entity' / f'{r}.png', X.png(base(A, r)))

def funcoes():
    L = ['kill @e[tag=reinos_a02_cid]']
    for n, (k, o) in enumerate(OFICIOS.items()):
        t = 'a02_cid_' + k; L.append(f'summon mannequin ~{-(n - 3.5) * 1.5:.2f} ~ ~5 {{Tags:["reinos_a02_cid","{t}"],Rotation:[180f,0f],immovable:true,hide_description:true,profile:{{texture:"reinos_a02:entity/cidadao/{o["raca"]}_{k}"}}}}')
        L.append(f'item replace entity @e[tag={t},limit=1] armor.head with leather_helmet[item_model="reinos_a02:oficio_{k}",equippable={{slot:"head"}}]')
        if FERR[k]: L.append(f'item replace entity @e[tag={t},limit=1] weapon.mainhand with iron_axe[item_model="reinos_a02:{FERR[k]}"]')
    return {'mostruario_cidadaos': L}
